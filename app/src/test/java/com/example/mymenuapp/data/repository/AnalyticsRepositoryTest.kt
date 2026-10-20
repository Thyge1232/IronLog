package com.example.mymenuapp.data.repository

import com.example.mymenuapp.data.local.AnalyticsDao
import com.example.mymenuapp.data.local.WorkoutDao
import com.example.mymenuapp.data.local.DailyRawSet
import com.example.mymenuapp.data.models.DayLabel
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.domain.OneRMCalculator
import com.example.mymenuapp.data.local.PeriodSummaryStats
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class AnalyticsRepositoryTest {

    private val analyticsDao = mockk<AnalyticsDao>()
    private val workoutDao = mockk<WorkoutDao>(relaxed = true)
    private val testDispatcher = UnconfinedTestDispatcher()
    private val repository = AnalyticsRepository(analyticsDao, workoutDao, testDispatcher)

    private fun stats(
        workoutCount: Int = 1,
        totalVolume: Double = 1000.0,
        highIntensitySets: Int = 5
    ) = PeriodSummaryStats(
        workoutCount = workoutCount,
        totalVolume = totalVolume,
        highIntensitySets = highIntensitySets
    )

    /** Brzycki at 3 reps with no RPE divides by 0.9444, so this weight yields exactly [e1rm]. */
    private fun weightFor(e1rm: Double) = e1rm * 0.9444

    /** A peak candidate whose recomputed e1RM is exactly [e1rm]. */
    private fun peak(e1rm: Double) =
        AnalyticsDao.PeakCandidate(reps = 3, rpe = null, maxWeight = weightFor(e1rm))

    @Test
    fun `day labels in one range keep planned and completed status`() = runTest {
        val start = LocalDate.of(2026, 10, 20)
        val end = LocalDate.of(2026, 10, 22)
        val plannedDate = LocalDate.of(2026, 10, 21)
        val completedDate = LocalDate.of(2026, 10, 20)
        coEvery { workoutDao.getDayTypesInRange(start, end) } returns listOf(
            WorkoutDao.DayTypeStatusEntry(plannedDate, "Upper 3 - Speed", isCompleted = false),
            WorkoutDao.DayTypeStatusEntry(completedDate, "Lower 1", isCompleted = true)
        )

        val labels = repository.getDayLabelsInRange(start, end)

        assertEquals("Upper 3 - Speed", labels.getValue(plannedDate).dayType)
        assertFalse(labels.getValue(plannedDate).isCompleted)
        assertTrue(labels.getValue(completedDate).isCompleted)
    }

    @Test
    fun `completed row wins when two planned workouts share a date`() = runTest {
        val date = LocalDate.of(2026, 10, 21)
        coEvery { workoutDao.getDayTypesInRange(date, date) } returns listOf(
            WorkoutDao.DayTypeStatusEntry(date, "Lower 1", isCompleted = true),
            WorkoutDao.DayTypeStatusEntry(date, "Upper 3 - Speed", isCompleted = false)
        )

        val labels = repository.getDayLabelsInRange(date, date)

        assertEquals(DayLabel("Lower 1", isCompleted = true), labels.getValue(date))
    }

    /**
     * A daily top set whose recomputed e1RM is exactly [e1rm]. `estimated1RM` is left at zero on
     * purpose — if the repository ever reads the stored column again instead of recomputing,
     * every stagnation test here collapses to INSUFFICIENT_DATA.
     *
     * R2 made that trap structural instead: `DailyRawSet` no longer carries the stored column at
     * all, so this path cannot read it even by accident.
     */
    private fun topSet(daysAgo: Long, e1rm: Double) = DailyRawSet(
        date = LocalDate.now().minusDays(daysAgo),
        weight = weightFor(e1rm),
        reps = 3,
        rpe = null
    )

    // ── comparePeriods / evaluateStagnationStatus ──────────────────

    @Test
    fun `no data in either period reports NO_DATA`() = runTest {
        coEvery { analyticsDao.getPeriodSummary(any(), any()) } returns null
        coEvery { analyticsDao.getPeakCandidatesInRange(any(), any(), any(), any()) } returns emptyList()

        val result = repository.comparePeriods(currentWeeks = 4)

        assertEquals(StagnationStatus.NO_DATA, result.stagnationLevel)
    }

    @Test
    fun `data present in only one period reports INSUFFICIENT_DATA`() = runTest {
        coEvery { analyticsDao.getPeriodSummary(any(), any()) } returnsMany listOf(
            stats(workoutCount = 3),   // current has data
            PeriodSummaryStats.zero()  // previous has none
        )
        coEvery { analyticsDao.getPeakCandidatesInRange(any(), any(), any(), any()) } returns emptyList()

        val result = repository.comparePeriods(currentWeeks = 4)

        assertEquals(StagnationStatus.INSUFFICIENT_DATA, result.stagnationLevel)
    }

    @Test
    fun `a volume drop past the regressing threshold reports REGRESSING`() = runTest {
        coEvery { analyticsDao.getPeriodSummary(any(), any()) } returnsMany listOf(
            stats(workoutCount = 4, totalVolume = 800.0),
            stats(workoutCount = 4, totalVolume = 1000.0) // -20% volume
        )
        coEvery { analyticsDao.getPeakCandidatesInRange(any(), any(), any(), any()) } returnsMany
            listOf(listOf(peak(100.0)), listOf(peak(100.0))) // flat 1RM

        val result = repository.comparePeriods(currentWeeks = 4)

        assertEquals(StagnationStatus.REGRESSING, result.stagnationLevel)
        assertEquals(-20.0f, result.volumeChange, 0.01f)
    }

    @Test
    fun `a strong 1RM gain reports PROGRESSING even with flat volume`() = runTest {
        coEvery { analyticsDao.getPeriodSummary(any(), any()) } returnsMany listOf(
            stats(workoutCount = 4, totalVolume = 1000.0),
            stats(workoutCount = 4, totalVolume = 1000.0)
        )
        coEvery { analyticsDao.getPeakCandidatesInRange(any(), any(), any(), any()) } returnsMany
            listOf(listOf(peak(105.0)), listOf(peak(100.0))) // +5% 1RM

        val result = repository.comparePeriods(currentWeeks = 4)

        assertEquals(StagnationStatus.PROGRESSING, result.stagnationLevel)
        assertEquals(5.0f, result.oneRMChange, 0.01f)
    }

    @Test
    fun `the period peak is recomputed, never read from the stored column`() = runTest {
        // PeriodSummaryStats no longer carries a peak at all — the stored-column aggregate was
        // removed with it. The delta below can only come from the recomputed candidates.
        coEvery { analyticsDao.getPeriodSummary(any(), any()) } returnsMany listOf(
            stats(workoutCount = 4, totalVolume = 1000.0),
            stats(workoutCount = 4, totalVolume = 1000.0)
        )
        coEvery { analyticsDao.getPeakCandidatesInRange(any(), any(), any(), any()) } returnsMany
            listOf(listOf(peak(90.0)), listOf(peak(100.0))) // -10 kg, -10%

        val result = repository.comparePeriods(currentWeeks = 4)

        assertEquals(-10.0f, result.oneRMChange, 0.01f)
        assertEquals(StagnationStatus.REGRESSING, result.stagnationLevel)
    }

    @Test
    fun `sets above the reliable rep ceiling never reach the peak calculation`() = runTest {
        coEvery { analyticsDao.getPeriodSummary(any(), any()) } returnsMany listOf(
            stats(workoutCount = 4), stats(workoutCount = 4)
        )
        coEvery { analyticsDao.getPeakCandidatesInRange(any(), any(), any(), any()) } returns emptyList()

        repository.comparePeriods(currentWeeks = 4)

        // The ceiling is applied in SQL, so the guarantee worth pinning is that the repository
        // asks for it — a high-rep back-off set must not be able to set a phantom period peak.
        io.mockk.coVerify {
            analyticsDao.getPeakCandidatesInRange(any(), any(), any(), repCeiling = 12)
        }
    }

    @Test
    fun `small changes within all thresholds report PLATEAU`() = runTest {
        coEvery { analyticsDao.getPeriodSummary(any(), any()) } returnsMany listOf(
            stats(workoutCount = 4, totalVolume = 1010.0),
            stats(workoutCount = 4, totalVolume = 1000.0) // +1% volume
        )
        coEvery { analyticsDao.getPeakCandidatesInRange(any(), any(), any(), any()) } returnsMany
            listOf(listOf(peak(100.5)), listOf(peak(100.0))) // +0.5% 1RM

        val result = repository.comparePeriods(currentWeeks = 4)

        assertEquals(StagnationStatus.PLATEAU, result.stagnationLevel)
    }

    @Test
    fun `a zero previous volume does not crash the percent-change calculation`() = runTest {
        coEvery { analyticsDao.getPeriodSummary(any(), any()) } returnsMany listOf(
            stats(workoutCount = 2, totalVolume = 500.0),
            stats(workoutCount = 2, totalVolume = 0.0)
        )
        coEvery { analyticsDao.getPeakCandidatesInRange(any(), any(), any(), any()) } returns emptyList()

        val result = repository.comparePeriods(currentWeeks = 4)

        assertEquals(0f, result.volumeChange, 0.0f)
        assertEquals(StagnationStatus.PLATEAU, result.stagnationLevel)
    }

    @Test
    fun `a deload's planned volume drop is not read as regression`() = runTest {
        // A 30% volume drop alone clears the -10% regression threshold, and the thresholds are
        // OR'd — so during a deload block the app diagnosed the deload and recommended a
        // deload. Strength is flat here, which is what a deload is supposed to preserve.
        coEvery { analyticsDao.getPeriodSummary(any(), any()) } returnsMany listOf(
            stats(workoutCount = 3, totalVolume = 700.0),
            stats(workoutCount = 4, totalVolume = 1000.0) // -30% volume
        )
        coEvery { analyticsDao.getPeakCandidatesInRange(any(), any(), any(), any()) } returnsMany
            listOf(listOf(peak(100.0)), listOf(peak(100.0)))

        val duringDeload = repository.comparePeriods(currentWeeks = 4, expectVolumeDrop = true)

        assertEquals(StagnationStatus.PLATEAU, duringDeload.stagnationLevel)
    }

    @Test
    fun `the same volume drop outside a deload still reports REGRESSING`() = runTest {
        coEvery { analyticsDao.getPeriodSummary(any(), any()) } returnsMany listOf(
            stats(workoutCount = 3, totalVolume = 700.0),
            stats(workoutCount = 4, totalVolume = 1000.0)
        )
        coEvery { analyticsDao.getPeakCandidatesInRange(any(), any(), any(), any()) } returnsMany
            listOf(listOf(peak(100.0)), listOf(peak(100.0)))

        val normal = repository.comparePeriods(currentWeeks = 4, expectVolumeDrop = false)

        assertEquals(StagnationStatus.REGRESSING, normal.stagnationLevel)
    }

    @Test
    fun `a deload does not silence a real strength drop`() = runTest {
        // Suppressing the volume signal must not suppress the one that matters.
        coEvery { analyticsDao.getPeriodSummary(any(), any()) } returnsMany listOf(
            stats(workoutCount = 3, totalVolume = 700.0),
            stats(workoutCount = 4, totalVolume = 1000.0)
        )
        coEvery { analyticsDao.getPeakCandidatesInRange(any(), any(), any(), any()) } returnsMany
            listOf(listOf(peak(90.0)), listOf(peak(100.0))) // -10% strength

        val result = repository.comparePeriods(currentWeeks = 4, expectVolumeDrop = true)

        assertEquals(StagnationStatus.REGRESSING, result.stagnationLevel)
    }

    @Test
    fun `an absent previous period is flagged rather than reported as zero change`() = runTest {
        coEvery { analyticsDao.getPeriodSummary(any(), any()) } returnsMany listOf(
            stats(workoutCount = 3, totalVolume = 500.0),
            PeriodSummaryStats.zero()
        )
        coEvery { analyticsDao.getPeakCandidatesInRange(any(), any(), any(), any()) } returns emptyList()

        val result = repository.comparePeriods(currentWeeks = 4)

        // Every delta is 0f here because the denominator was zero, not because nothing changed.
        assertEquals(0f, result.volumeChange, 0.0f)
        assertFalse(result.hasPreviousBaseline)
    }

    // ── getActualPR ─────────────────────────────────────────────────

    @Test
    fun `a rep count logged at several RPEs contributes its best e1RM, not its first row`() = runTest {
        // getRepMaxCandidates groups by reps AND rpe now, so one rep count can return several
        // rows. The old `find` took whichever came first.
        coEvery { analyticsDao.getRepMaxCandidates(1L) } returns listOf(
            AnalyticsDao.RepMaxCandidate(reps = 3, maxWeight = 80.0, rpe = null, maxE1RM = 0.0),
            AnalyticsDao.RepMaxCandidate(reps = 3, maxWeight = 94.44, rpe = null, maxE1RM = 0.0)
        )

        assertEquals(100.0, repository.getActualPR(1L)!!, 0.001)
    }

    @Test
    fun `the heaviest single wins across RPE variants of one rep`() = runTest {
        coEvery { analyticsDao.getRepMaxCandidates(1L) } returns listOf(
            AnalyticsDao.RepMaxCandidate(reps = 1, maxWeight = 140.0, rpe = 8f, maxE1RM = 0.0),
            AnalyticsDao.RepMaxCandidate(reps = 1, maxWeight = 150.0, rpe = 10f, maxE1RM = 0.0)
        )

        assertEquals(150.0, repository.getActualPR(1L)!!, 0.0)
    }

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
    fun `an eight-rep set counts towards the PR, because the ceiling is twelve`() = runTest {
        // R2: the window was 2..5, which made this a fourth definition of "PR" on one screen —
        // Recent PRs counted 1..12, the curve counted anything. A set at eight reps is inside the
        // range the app calls reliable, so it is a PR candidate like any other.
        coEvery { analyticsDao.getRepMaxCandidates(1L) } returns listOf(
            AnalyticsDao.RepMaxCandidate(reps = 8, maxWeight = 80.0, rpe = null, maxE1RM = 0.0)
        )

        assertEquals(
            OneRMCalculator.estimate1RM(80.0, 8, null),
            repository.getActualPR(1L)!!,
            0.001
        )
    }

    @Test
    fun `no set inside the ceiling means no PR, not the stored column`() = runTest {
        // R2's guard. This used to fall back to `getMaxEstimated1RM` — the stored column, with
        // neither a rep ceiling nor a date window — and that is how a 13-rep set became the
        // "135.1 kg" PR the strength curve was measured against while refusing to plot the
        // session it came from. The stub below is deliberately generous: if anyone reinstates
        // the fallback, this test fails. The DAO query it used, `getMaxEstimated1RM`, was deleted
        // with it — a guard in the type system beats a guard in a test.
        coEvery { analyticsDao.getRepMaxCandidates(1L) } returns listOf(
            AnalyticsDao.RepMaxCandidate(reps = 15, maxWeight = 80.0, rpe = null, maxE1RM = 0.0)
        )

        assertNull(repository.getActualPR(1L))
    }

    // ── getMeasuredSingle ───────────────────────────────────────────
    // R7. The Strength card's dashed line is drawn from this and nothing else: it states a 1RM
    // max or it is not drawn. `getActualPR` above may still estimate, because Recent PRs asks
    // "what is this lift's best, however it was reached" — a different question.

    @Test
    fun `the measured single is the heaviest one-rep set`() = runTest {
        coEvery { analyticsDao.getRepMaxCandidates(1L) } returns listOf(
            AnalyticsDao.RepMaxCandidate(reps = 1, maxWeight = 140.0, rpe = 8f, maxE1RM = 0.0),
            AnalyticsDao.RepMaxCandidate(reps = 1, maxWeight = 150.0, rpe = 10f, maxE1RM = 0.0)
        )

        assertEquals(150.0, repository.getMeasuredSingle(1L)!!, 0.0)
    }

    @Test
    fun `a lift never taken to a single has no measured single, however heavy its sets`() = runTest {
        // Verified on the owner's device 2026-08-13: Hip Abduction and Lat Pulldown are in exactly
        // this state and draw no line, while Bench Press does have a single at 150 kg and keeps
        // one. getActualPR would estimate a PR from these rows; the dashed line must not.
        coEvery { analyticsDao.getRepMaxCandidates(1L) } returns listOf(
            AnalyticsDao.RepMaxCandidate(reps = 3, maxWeight = 135.0, rpe = 8.5f, maxE1RM = 0.0),
            AnalyticsDao.RepMaxCandidate(reps = 5, maxWeight = 125.0, rpe = 8.5f, maxE1RM = 0.0)
        )

        assertNull(repository.getMeasuredSingle(1L))
        // Same rows, other question: the estimating path still answers.
        assertTrue(repository.getActualPR(1L)!! > 0.0)
    }

    @Test
    fun `a one-rep row logged without a weight is not a measured single`() = runTest {
        coEvery { analyticsDao.getRepMaxCandidates(1L) } returns listOf(
            AnalyticsDao.RepMaxCandidate(reps = 1, maxWeight = 0.0, rpe = null, maxE1RM = 0.0)
        )

        assertNull(repository.getMeasuredSingle(1L))
    }

    @Test
    fun `no candidates at all means no measured single`() = runTest {
        coEvery { analyticsDao.getRepMaxCandidates(1L) } returns emptyList()

        assertNull(repository.getMeasuredSingle(1L))
    }

    // ── detectStagnation ────────────────────────────────────────────
    // Now driven by daily top sets with e1RM recomputed from weight/reps/rpe — the same basis
    // as the strength chart and Form Gap — rather than by an AVG over the stored column.

    @Test
    fun `no sessions at all reports INSUFFICIENT_DATA`() = runTest {
        every { analyticsDao.getCompletedSetsSince(1L, any()) } returns flowOf(emptyList())

        assertEquals(StagnationStatus.INSUFFICIENT_DATA, repository.detectStagnation(1L).status)
    }

    @Test
    fun `fewer than 2 recent sessions reports INSUFFICIENT_DATA`() = runTest {
        every { analyticsDao.getCompletedSetsSince(1L, any()) } returns flowOf(
            listOf(topSet(daysAgo = 3, e1rm = 100.0)) // one recent session, nothing older
        )

        assertEquals(StagnationStatus.INSUFFICIENT_DATA, repository.detectStagnation(1L).status)
    }

    @Test
    fun `no older sessions to compare against reports INSUFFICIENT_DATA`() = runTest {
        every { analyticsDao.getCompletedSetsSince(1L, any()) } returns flowOf(
            listOf(
                topSet(daysAgo = 3, e1rm = 100.0),
                topSet(daysAgo = 10, e1rm = 100.0),
                topSet(daysAgo = 20, e1rm = 100.0)
            ) // all inside the recent 28-day window
        )

        assertEquals(StagnationStatus.INSUFFICIENT_DATA, repository.detectStagnation(1L).status)
    }

    @Test
    fun `a clear e1RM regression against older sessions is detected`() = runTest {
        every { analyticsDao.getCompletedSetsSince(1L, any()) } returns flowOf(
            listOf(
                topSet(daysAgo = 3, e1rm = 90.0),    // recent window: mean 90
                topSet(daysAgo = 14, e1rm = 90.0),
                topSet(daysAgo = 35, e1rm = 100.0),  // older window: mean 100
                topSet(daysAgo = 45, e1rm = 100.0)
            )
        )
        coEvery { analyticsDao.getVolumeForExerciseInRange(1L, any(), any()) } returns 1000.0

        // -10% on the recomputed scale. Every stored estimated1RM above is 0.0, so this can
        // only pass if the repository recomputed.
        assertEquals(StagnationStatus.REGRESSING, repository.detectStagnation(1L).status)
    }

    @Test
    fun `a session on the window boundary is counted once, not twice`() = runTest {
        // The session at exactly recentStart belongs to the RECENT window and to that window
        // only. The SQL this replaced used `>= recentStart` for one window and an inclusive
        // BETWEEN ending on the same date for the other, so a boundary session landed in both
        // and quietly pulled the two averages towards each other.
        every { analyticsDao.getCompletedSetsSince(1L, any()) } returns flowOf(
            listOf(
                topSet(daysAgo = 3, e1rm = 94.0),
                topSet(daysAgo = 28, e1rm = 94.0),  // exactly on recentStart
                topSet(daysAgo = 40, e1rm = 100.0),
                topSet(daysAgo = 50, e1rm = 100.0)
            )
        )
        coEvery { analyticsDao.getVolumeForExerciseInRange(1L, any(), any()) } returns 1000.0

        // Recent 94 against older 100 is -6%, past the -5% regression threshold. Were the
        // boundary session double-counted into the older window too, older would be 98 and the
        // change only -4.08% — SLOWING, a materially softer verdict.
        assertEquals(StagnationStatus.REGRESSING, repository.detectStagnation(1L).status)
    }

    // ── the reading carries the numbers the verdict was computed from ──────────────
    // It used to return the status alone. The screen then printed a kilo figure from a PEAK
    // comparison over different windows inside the sentence this status chose, and the two
    // disagreed in sign: "PROGRESSING" above "-8.1kg" on a real four-week window.

    @Test
    fun `the reading reports the same two averages the verdict used, in kilos`() = runTest {
        every { analyticsDao.getCompletedSetsSince(1L, any()) } returns flowOf(
            listOf(
                topSet(daysAgo = 3, e1rm = 90.0),    // recent mean 90
                topSet(daysAgo = 14, e1rm = 90.0),
                topSet(daysAgo = 35, e1rm = 100.0),  // older mean 100
                topSet(daysAgo = 45, e1rm = 100.0)
            )
        )
        coEvery { analyticsDao.getVolumeForExerciseInRange(1L, any(), any()) } returns 1000.0

        val reading = repository.detectStagnation(1L)

        // -10 kg, not a percent and not a peak difference.
        assertEquals(-10.0f, reading.oneRMChangeKg, 0.001f)
        assertTrue(reading.hasBaseline)
    }

    @Test
    fun `a reading without a baseline reports no numbers rather than zeroes it invented`() = runTest {
        every { analyticsDao.getCompletedSetsSince(1L, any()) } returns flowOf(emptyList())

        val reading = repository.detectStagnation(1L)

        assertEquals(StagnationStatus.INSUFFICIENT_DATA, reading.status)
        assertEquals(StagnationTrigger.NONE, reading.trigger)
        assertFalse("the caller must be able to show \"—\" instead of +0.0kg", reading.hasBaseline)
    }

    @Test
    fun `a regression driven by volume alone is labelled as such`() = runTest {
        // Strength flat, volume halved. The classification ORs the two, so this reaches
        // REGRESSING on the volume side — and the coach text must be able to say which.
        every { analyticsDao.getCompletedSetsSince(1L, any()) } returns flowOf(
            listOf(
                topSet(daysAgo = 3, e1rm = 100.0),
                topSet(daysAgo = 14, e1rm = 100.0),
                topSet(daysAgo = 35, e1rm = 100.0),
                topSet(daysAgo = 45, e1rm = 100.0)
            )
        )
        coEvery { analyticsDao.getVolumeForExerciseInRange(1L, any(), any()) } returnsMany
                listOf(400.0, 1000.0) // recent window first, then older

        val reading = repository.detectStagnation(1L)

        assertEquals(StagnationStatus.REGRESSING, reading.status)
        assertEquals(StagnationTrigger.VOLUME, reading.trigger)
        assertEquals("strength did not move", 0.0f, reading.oneRMChangeKg, 0.001f)
    }

    @Test
    fun `a deload's planned volume drop triggers nothing`() = runTest {
        // expectVolumeDrop neutralises the volume signal, so the same collapse as above must
        // not fire the volume side — otherwise the app diagnoses a deload as a regression and
        // prescribes a deload.
        every { analyticsDao.getCompletedSetsSince(1L, any()) } returns flowOf(
            listOf(
                topSet(daysAgo = 3, e1rm = 100.0),
                topSet(daysAgo = 14, e1rm = 100.0),
                topSet(daysAgo = 35, e1rm = 100.0),
                topSet(daysAgo = 45, e1rm = 100.0)
            )
        )
        coEvery { analyticsDao.getVolumeForExerciseInRange(1L, any(), any()) } returnsMany
                listOf(400.0, 1000.0)

        val reading = repository.detectStagnation(1L, expectVolumeDrop = true)

        assertEquals(StagnationTrigger.NONE, reading.trigger)
        assertEquals(StagnationStatus.PLATEAU, reading.status)
    }

    @Test
    fun `logBodyweight updates existing workout when found`() = runTest {
        val testDate = LocalDate.of(2026, 8, 28)
        val existingWorkout = PlannedWorkout(
            id = 42L,
            scheduledDate = testDate,
            programId = 1L,
            dayId = 2L,
            dayType = "LEGS",
            isCompleted = false
        )
        coEvery { workoutDao.getAnyWorkoutForDate(testDate) } returns existingWorkout

        repository.logBodyweight(testDate, 82.5)

        coVerify(exactly = 1) { workoutDao.updateBodyweight(42L, 82.5) }
        coVerify(exactly = 0) { workoutDao.insertWorkout(any()) }
    }

    @Test
    fun `logBodyweight inserts rest workout when no workout exists for date`() = runTest {
        val testDate = LocalDate.of(2026, 8, 28)
        coEvery { workoutDao.getAnyWorkoutForDate(testDate) } returns null
        val workoutSlot = slot<PlannedWorkout>()
        coEvery { workoutDao.insertWorkout(capture(workoutSlot)) } returns 99L

        repository.logBodyweight(testDate, 79.2)

        coVerify(exactly = 1) { workoutDao.insertWorkout(any()) }
        coVerify(exactly = 0) { workoutDao.updateBodyweight(any(), any()) }

        val inserted = workoutSlot.captured
        assertEquals(testDate, inserted.scheduledDate)
        assertEquals(79.2, inserted.bodyweightKg ?: 0.0, 0.001)
        assertFalse(inserted.isCompleted)
        assertEquals("REST", inserted.dayType)
    }
}
