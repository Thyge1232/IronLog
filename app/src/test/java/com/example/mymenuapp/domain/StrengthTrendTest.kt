package com.example.mymenuapp.domain

import com.example.mymenuapp.data.local.AnalyticsDao
import com.example.mymenuapp.data.local.AppDatabase
import com.example.mymenuapp.data.local.DailyRawSet
import com.example.mymenuapp.data.local.WorkoutDao
import com.example.mymenuapp.data.repository.AnalyticsRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class StrengthTrendTest {

    private val analyticsDao = mockk<AnalyticsDao>()
    private val workoutDao = mockk<WorkoutDao>(relaxed = true)
    private val db = mockk<AppDatabase>(relaxed = true)
    private val testDispatcher = UnconfinedTestDispatcher()
    private val today = LocalDate.of(2026, 10, 31)
    private val timeSource = object : TimeSource {
        override fun elapsedRealtimeMs(): Long = 0L
        override fun wallClockMs(): Long =
            today.atTime(12, 0).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
    }
    private val repository = AnalyticsRepository(analyticsDao, workoutDao, db, testDispatcher, timeSource)

    @Test
    fun `session1RMPoint default constructor values`() {
        val point = Session1RMPoint(
            date = today,
            raw1RM = 100f,
            topWeight = 90f,
            hasRpe = false
        )
        assertEquals(0, point.topReps)
        assertNull(point.topRpe)
        assertFalse(point.hasRpe)
        assertEquals(today, point.date)
        assertEquals(100f, point.raw1RM, 0.0f)
        assertEquals(90f, point.topWeight, 0.0f)
    }

    @Test
    fun `empty raw sets produce empty trend progression`() = runTest {
        every { analyticsDao.getCompletedSetsSince(any(), any(), any()) } returns flowOf(emptyList())

        val points = repository.getSession1RMProgression(1L, 4).first()
        assertTrue(points.isEmpty())
    }

    @Test
    fun `filters out invalid sets where weight or reps are zero or negative`() = runTest {
        val invalidSets = listOf(
            DailyRawSet(date = today, weight = 0.0, reps = 10, rpe = 8.0f),
            DailyRawSet(date = today, weight = -5.0, reps = 5, rpe = 8.0f),
            DailyRawSet(date = today, weight = 100.0, reps = 0, rpe = 8.0f),
            DailyRawSet(date = today, weight = 100.0, reps = -1, rpe = 8.0f)
        )
        every { analyticsDao.getCompletedSetsSince(any(), any(), any()) } returns flowOf(invalidSets)

        val points = repository.getSession1RMProgression(1L, 4).first()
        assertTrue(points.isEmpty())
    }

    @Test
    fun `estimates 1RM and preserves set details with RPE`() = runTest {
        val rawSet = DailyRawSet(date = today, weight = 100.0, reps = 5, rpe = 8.0f)
        val expected1RM = OneRMCalculator.estimate1RM(100.0, 5, 8.0f).toFloat()
        every { analyticsDao.getCompletedSetsSince(any(), any(), any()) } returns flowOf(listOf(rawSet))

        val points = repository.getSession1RMProgression(1L, 4).first()
        assertEquals(1, points.size)

        val point = points.single()
        assertEquals(today, point.date)
        assertEquals(expected1RM, point.raw1RM, 0.001f)
        assertEquals(100f, point.topWeight, 0.001f)
        assertEquals(5, point.topReps)
        assertTrue(point.hasRpe)
        assertEquals(8.0f, point.topRpe)
    }

    @Test
    fun `set with null RPE maps to hasRpe false and null topRpe`() = runTest {
        val rawSet = DailyRawSet(date = today, weight = 120.0, reps = 3, rpe = null)
        every { analyticsDao.getCompletedSetsSince(any(), any(), any()) } returns flowOf(listOf(rawSet))

        val points = repository.getSession1RMProgression(1L, 4).first()
        val point = points.single()
        assertFalse(point.hasRpe)
        assertNull(point.topRpe)
        assertEquals(120f, point.topWeight, 0.001f)
        assertEquals(3, point.topReps)
    }

    @Test
    fun `selects best set of the day by highest estimated 1RM`() = runTest {
        // 80kg x 10 @ RPE 8 produces higher e1RM than 100kg x 1 @ RPE 8
        val lowerWeightHigher1RM = DailyRawSet(date = today, weight = 80.0, reps = 10, rpe = 8.0f)
        val higherWeightLower1RM = DailyRawSet(date = today, weight = 100.0, reps = 1, rpe = 8.0f)

        val expected1RM = OneRMCalculator.estimate1RM(80.0, 10, 8.0f).toFloat()

        every { analyticsDao.getCompletedSetsSince(any(), any(), any()) } returns flowOf(
            listOf(higherWeightLower1RM, lowerWeightHigher1RM)
        )

        val points = repository.getSession1RMProgression(1L, 4).first()
        assertEquals(1, points.size)
        val point = points.single()
        assertEquals(expected1RM, point.raw1RM, 0.001f)
        assertEquals(80f, point.topWeight, 0.001f)
        assertEquals(10, point.topReps)
    }

    @Test
    fun `sorts points chronologically by date ascending`() = runTest {
        val day1 = today.minusDays(5)
        val day2 = today.minusDays(3)
        val day3 = today.minusDays(1)

        val unorderedSets = listOf(
            DailyRawSet(date = day3, weight = 100.0, reps = 5, rpe = 8.0f),
            DailyRawSet(date = day1, weight = 90.0, reps = 5, rpe = 8.0f),
            DailyRawSet(date = day2, weight = 95.0, reps = 5, rpe = 8.0f)
        )
        every { analyticsDao.getCompletedSetsSince(any(), any(), any()) } returns flowOf(unorderedSets)

        val points = repository.getSession1RMProgression(1L, 4).first()
        assertEquals(3, points.size)
        assertEquals(day1, points[0].date)
        assertEquals(day2, points[1].date)
        assertEquals(day3, points[2].date)
    }
    @Test
    fun `warmup sets are filtered out before calculating day's best 1RM`() = runTest {
        val warmupSet = DailyRawSet(date = today, weight = 35.0, reps = 10, rpe = 10.0f)
        val workingSet = DailyRawSet(date = today, weight = 100.0, reps = 5, rpe = 8.0f)

        every { analyticsDao.getCompletedSetsSince(any(), any(), any()) } returns flowOf(
            listOf(warmupSet, workingSet)
        )

        val points = repository.getSession1RMProgression(1L, 4).first()
        assertEquals(1, points.size)
        assertEquals(100f, points.single().topWeight, 0.001f)
    }
}
