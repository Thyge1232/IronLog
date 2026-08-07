package com.example.mymenuapp.data.repository

import com.example.mymenuapp.data.local.AnalyticsDao
import com.example.mymenuapp.data.local.PeriodSummaryStats
import com.example.mymenuapp.data.local.StagnationMetrics
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AnalyticsRepositoryTest {

    private val analyticsDao = mockk<AnalyticsDao>()
    private val testDispatcher = UnconfinedTestDispatcher()
    private val repository = AnalyticsRepository(analyticsDao, testDispatcher)

    private fun stats(
        workoutCount: Int = 1,
        totalVolume: Double = 1000.0,
        peak1RM: Double? = 100.0,
        highIntensitySets: Int = 5
    ) = PeriodSummaryStats(
        workoutCount = workoutCount,
        totalSets = 10,
        totalVolume = totalVolume,
        avgVolumePerSet = if (workoutCount > 0) totalVolume / 10 else 0.0,
        peak1RM = peak1RM,
        avgWorking1RM = peak1RM,
        avgRpe = 8.0,
        highIntensitySets = highIntensitySets
    )

    // ── comparePeriods / evaluateStagnationStatus ──────────────────

    @Test
    fun `no data in either period reports NO_DATA`() = runTest {
        coEvery { analyticsDao.getPeriodSummary(any(), any()) } returns null

        val result = repository.comparePeriods(currentWeeks = 4)

        assertEquals(StagnationStatus.NO_DATA, result.stagnationLevel)
    }

    @Test
    fun `data present in only one period reports INSUFFICIENT_DATA`() = runTest {
        coEvery { analyticsDao.getPeriodSummary(any(), any()) } returnsMany listOf(
            stats(workoutCount = 3),   // current has data
            PeriodSummaryStats.zero()  // previous has none
        )

        val result = repository.comparePeriods(currentWeeks = 4)

        assertEquals(StagnationStatus.INSUFFICIENT_DATA, result.stagnationLevel)
    }

    @Test
    fun `a volume drop past the regressing threshold reports REGRESSING`() = runTest {
        coEvery { analyticsDao.getPeriodSummary(any(), any()) } returnsMany listOf(
            stats(workoutCount = 4, totalVolume = 800.0, peak1RM = 100.0),
            stats(workoutCount = 4, totalVolume = 1000.0, peak1RM = 100.0) // -20% volume
        )

        val result = repository.comparePeriods(currentWeeks = 4)

        assertEquals(StagnationStatus.REGRESSING, result.stagnationLevel)
        assertEquals(-20.0f, result.volumeChange, 0.01f)
    }

    @Test
    fun `a strong 1RM gain reports PROGRESSING even with flat volume`() = runTest {
        coEvery { analyticsDao.getPeriodSummary(any(), any()) } returnsMany listOf(
            stats(workoutCount = 4, totalVolume = 1000.0, peak1RM = 105.0),
            stats(workoutCount = 4, totalVolume = 1000.0, peak1RM = 100.0) // +5% 1RM, flat volume
        )

        val result = repository.comparePeriods(currentWeeks = 4)

        assertEquals(StagnationStatus.PROGRESSING, result.stagnationLevel)
    }

    @Test
    fun `small changes within all thresholds report PLATEAU`() = runTest {
        coEvery { analyticsDao.getPeriodSummary(any(), any()) } returnsMany listOf(
            stats(workoutCount = 4, totalVolume = 1010.0, peak1RM = 100.5),
            stats(workoutCount = 4, totalVolume = 1000.0, peak1RM = 100.0) // +1% volume, +0.5% 1RM
        )

        val result = repository.comparePeriods(currentWeeks = 4)

        assertEquals(StagnationStatus.PLATEAU, result.stagnationLevel)
    }

    @Test
    fun `a zero previous volume does not crash the percent-change calculation`() = runTest {
        coEvery { analyticsDao.getPeriodSummary(any(), any()) } returnsMany listOf(
            stats(workoutCount = 2, totalVolume = 500.0, peak1RM = null),
            stats(workoutCount = 2, totalVolume = 0.0, peak1RM = null)
        )

        val result = repository.comparePeriods(currentWeeks = 4)

        assertEquals(0f, result.volumeChange, 0.0f)
        assertEquals(StagnationStatus.PLATEAU, result.stagnationLevel)
    }

    // ── getActualPR ─────────────────────────────────────────────────

    @Test
    fun `no rep-max candidates returns null`() = runTest {
        coEvery { analyticsDao.getRepMaxCandidates(1L) } returns emptyList()

        assertNull(repository.getActualPR(1L))
    }

    @Test
    fun `a true 1-rep-max candidate with real weight is used directly, not the e1RM formula`() = runTest {
        coEvery { analyticsDao.getRepMaxCandidates(1L) } returns listOf(
            AnalyticsDao.RepMaxCandidate(reps = 1, maxWeight = 150.0, rpe = 9.5f, maxE1RM = 0.0)
        )

        assertEquals(150.0, repository.getActualPR(1L)!!, 0.0)
    }

    @Test
    fun `a 1-rep candidate with no real weight falls through to the e1RM calculation`() = runTest {
        coEvery { analyticsDao.getRepMaxCandidates(1L) } returns listOf(
            AnalyticsDao.RepMaxCandidate(reps = 1, maxWeight = 0.0, rpe = null, maxE1RM = 0.0),
            // 94.44kg @ 3 reps, no RPE -> Brzycki e1RM == 100.0 exactly.
            AnalyticsDao.RepMaxCandidate(reps = 3, maxWeight = 94.44, rpe = null, maxE1RM = 0.0)
        )

        assertEquals(100.0, repository.getActualPR(1L)!!, 0.001)
    }

    @Test
    fun `the best e1RM among 2-to-5 rep candidates wins`() = runTest {
        coEvery { analyticsDao.getRepMaxCandidates(1L) } returns listOf(
            AnalyticsDao.RepMaxCandidate(reps = 2, maxWeight = 50.0, rpe = null, maxE1RM = 0.0),  // low e1RM
            AnalyticsDao.RepMaxCandidate(reps = 5, maxWeight = 88.88, rpe = null, maxE1RM = 0.0)  // -> 100.0
        )

        assertEquals(100.0, repository.getActualPR(1L)!!, 0.001)
    }

    @Test
    fun `falls back to the stored e1RM column when no 1-to-5 rep candidate is usable`() = runTest {
        coEvery { analyticsDao.getRepMaxCandidates(1L) } returns listOf(
            AnalyticsDao.RepMaxCandidate(reps = 8, maxWeight = 80.0, rpe = null, maxE1RM = 0.0) // outside 1..5
        )
        coEvery { analyticsDao.getMaxEstimated1RM(1L) } returns 123.4

        assertEquals(123.4, repository.getActualPR(1L)!!, 0.0)
    }

    // ── detectStagnation ────────────────────────────────────────────

    @Test
    fun `no recent performance data reports INSUFFICIENT_DATA`() = runTest {
        coEvery { analyticsDao.getRecentPerformance(1L, any()) } returns null

        assertEquals(StagnationStatus.INSUFFICIENT_DATA, repository.detectStagnation(1L))
    }

    @Test
    fun `fewer than 2 recent sessions reports INSUFFICIENT_DATA`() = runTest {
        coEvery { analyticsDao.getRecentPerformance(1L, any()) } returns
            StagnationMetrics(recentAvg = 100.0, avgFatigueIndicator = null, sessionCount = 1)

        assertEquals(StagnationStatus.INSUFFICIENT_DATA, repository.detectStagnation(1L))
    }

    @Test
    fun `no older performance to compare against reports INSUFFICIENT_DATA`() = runTest {
        coEvery { analyticsDao.getRecentPerformance(1L, any()) } returns
            StagnationMetrics(recentAvg = 100.0, avgFatigueIndicator = null, sessionCount = 3)
        coEvery { analyticsDao.getOlderPerformance(1L, any(), any()) } returns null

        assertEquals(StagnationStatus.INSUFFICIENT_DATA, repository.detectStagnation(1L))
    }

    @Test
    fun `a clear e1RM regression against older performance is detected`() = runTest {
        coEvery { analyticsDao.getRecentPerformance(1L, any()) } returns
            StagnationMetrics(recentAvg = 90.0, avgFatigueIndicator = null, sessionCount = 3)
        coEvery { analyticsDao.getOlderPerformance(1L, any(), any()) } returns 100.0 // -10%
        coEvery { analyticsDao.getVolumeForExerciseInRange(1L, any(), any()) } returns 1000.0

        assertEquals(StagnationStatus.REGRESSING, repository.detectStagnation(1L))
    }
}
