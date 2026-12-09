package com.example.mymenuapp.ui.screens.analytics

import com.example.mymenuapp.data.local.ProgramDao
import com.example.mymenuapp.data.local.RawPrSet
import com.example.mymenuapp.data.models.ExerciseSlot
import com.example.mymenuapp.data.models.WorkoutDayTemplate
import com.example.mymenuapp.domain.BodyweightReading
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ExerciseDetailTest {

    private val today = LocalDate.of(2026, 10, 20)

    private fun set(
        date: LocalDate,
        weight: Double,
        reps: Int,
        rpe: Float? = null,
        id: Long = 1L,
        setNumber: Int = 0
    ) = RawPrSet(
        exerciseId = id,
        exerciseName = "Bench Press",
        weight = weight,
        reps = reps,
        rpe = rpe,
        date = date,
        setNumber = setNumber
    )

    @Test
    fun `last session is every set of the newest day, even outside the window`() {
        val detail = buildExerciseDetail(
            exerciseId = 1L,
            exerciseName = "Bench Press",
            sets = listOf(
                set(today.minusWeeks(30), 90.0, 5),
                set(today.minusWeeks(20), 100.0, 5, 8f),
                set(today.minusWeeks(20), 100.0, 4, 9f)
            ),
            since = today.minusWeeks(12),
            slot = null
        )

        assertEquals(today.minusWeeks(20), detail.lastDate)
        assertEquals(2, detail.lastSets.size)
        assertTrue("nothing inside the window gives no curve", detail.e1rmSeries.isEmpty())
        assertEquals(false, detail.isLoading)
    }

    // R7:LOGIC-014 / R8:LOGIC-003
    @Test
    fun `the last session lists its sets in the logged order`() {
        val detail = buildExerciseDetail(
            exerciseId = 1L,
            exerciseName = "Bench Press",
            sets = listOf(
                set(today.minusDays(1), 90.0, 5, setNumber = 3),
                set(today.minusDays(1), 100.0, 5, setNumber = 1),
                set(today.minusDays(1), 95.0, 5, setNumber = 2)
            ),
            since = today.minusWeeks(4),
            slot = null
        )

        assertEquals(listOf(100.0, 95.0, 90.0), detail.lastSets.map { it.weightKg })
    }

    @Test
    fun `e1RM curve has one point per training day, oldest first, and skips other lifts`() {
        val detail = buildExerciseDetail(
            exerciseId = 1L,
            exerciseName = "Bench Press",
            sets = listOf(
                set(today.minusDays(7), 100.0, 5),
                set(today.minusDays(7), 80.0, 5),
                set(today.minusDays(14), 90.0, 5),
                set(today.minusDays(1), 500.0, 5, id = 2L),
                set(today.minusDays(3), 100.0, 15)
            ),
            since = today.minusWeeks(4),
            slot = null
        )

        assertEquals(2, detail.e1rmSeries.size)
        assertTrue(detail.e1rmSeries[0] < detail.e1rmSeries[1])
    }

    @Test
    fun `relative series resolves bodyweight per training day, not one latest weigh-in`() {
        val detail = buildExerciseDetail(
            exerciseId = 1L,
            exerciseName = "Bench Press",
            sets = listOf(
                set(today.minusDays(14), 100.0, 5),
                set(today.minusDays(2), 120.0, 5)
            ),
            since = today.minusWeeks(4),
            slot = null,
            weighIns = listOf(
                BodyweightReading(today.minusDays(14), 80f),
                BodyweightReading(today.minusDays(2), 90f)
            )
        )

        assertEquals(detail.e1rmSeries[0] / 80f, detail.relativeSeries!![0], 0.0001f)
        assertEquals(detail.e1rmSeries[1] / 90f, detail.relativeSeries!![1], 0.0001f)
        // Dividing the whole window by the newest weigh-in gives a different first point.
        assertTrue(detail.relativeSeries != detail.e1rmSeries.map { it / 90f })
    }

    @Test
    fun `a day outside the carry-forward window gets no relative point`() {
        val detail = buildExerciseDetail(
            exerciseId = 1L,
            exerciseName = "Bench Press",
            sets = listOf(
                set(today.minusDays(14), 100.0, 5),
                set(today.minusDays(2), 120.0, 5)
            ),
            since = today.minusWeeks(4),
            slot = null,
            weighIns = listOf(BodyweightReading(today.minusDays(14), 80f))
        )

        assertEquals(1, detail.relativeSeries!!.size)
    }

    @Test
    fun `without weigh-ins the sheet gets no relative series instead of one divisor`() {
        val detail = buildExerciseDetail(
            exerciseId = 1L,
            exerciseName = "Bench Press",
            sets = listOf(set(today.minusDays(2), 120.0, 5)),
            since = today.minusWeeks(4),
            slot = null
        )

        assertNull(detail.relativeSeries)
    }

    @Test
    fun `next target comes from the program slot and a zero weight means none yet`() {
        val withWeight = buildExerciseDetail(
            1L, "Bench Press", emptyList(), today,
            ExerciseSlot(workoutDayId = 1L, exerciseId = 1L, orderIndex = 0, targetReps = 6, targetWeight = 102.5, targetRpe = 8f)
        )
        assertEquals(ExerciseNextTarget(102.5, 6, 8f), withWeight.nextTarget)

        val noWeight = buildExerciseDetail(
            1L, "Bench Press", emptyList(), today,
            ExerciseSlot(workoutDayId = 1L, exerciseId = 1L, orderIndex = 0, targetWeight = 0.0)
        )
        assertNull(noWeight.nextTarget!!.weightKg)

        assertNull(buildExerciseDetail(1L, "Bench Press", emptyList(), today, null).nextTarget)
        assertNull(buildExerciseDetail(1L, "Bench Press", emptyList(), today, null).lastDate)
    }

    @Test
    fun `weigh-in confirmation names the day only when it is not today`() {
        assertEquals("Logged 81.0 kg", bodyweightConfirmationText(today, today, 81.0))
        assertEquals("Logged 81.0 kg for 19/10", bodyweightConfirmationText(today.minusDays(1), today, 81.0))
    }

    private fun day(id: Long, order: Int, vararg weights: Pair<Long, Double>, rest: Boolean = false) =
        ProgramDao.WorkoutDayWithSlots(
            WorkoutDayTemplate(id = id, programId = 1L, name = "D$id", orderIndex = order, isRestDay = rest),
            weights.mapIndexed { i, (ex, w) ->
                ExerciseSlot(workoutDayId = id, exerciseId = ex, orderIndex = i, targetWeight = w)
            }
        )

    @Test
    fun `next slot is on the next day in the rotation, not the first day that has the lift`() {
        val days = listOf(day(1, 0, 1L to 100.0), day(2, 1, 2L to 50.0), day(3, 2, 1L to 90.0))
        assertEquals(90.0, nextRotationSlot(days, nextDayId = 3L, exerciseId = 1L)!!.targetWeight)
        assertEquals(100.0, nextRotationSlot(days, nextDayId = 1L, exerciseId = 1L)!!.targetWeight)
    }

    @Test
    fun `next slot wraps round the rotation and skips rest days`() {
        val days = listOf(day(1, 0, 1L to 100.0), day(2, 1, 2L to 50.0), day(3, 2, 1L to 90.0, rest = true))
        assertEquals(100.0, nextRotationSlot(days, nextDayId = 2L, exerciseId = 1L)!!.targetWeight)
        assertNull(nextRotationSlot(days, nextDayId = 1L, exerciseId = 9L))
        assertEquals(100.0, nextRotationSlot(days, nextDayId = null, exerciseId = 1L)!!.targetWeight)
    }

    @Test
    fun `coach button names the chosen period`() {
        assertEquals("Ask the coach · 4 weeks", coachCtaLabel(ChartPeriod.LAST_4_WEEKS))
        assertEquals("Ask the coach · 12 weeks", coachCtaLabel(ChartPeriod.LAST_12_WEEKS))
        assertEquals("Ask the coach · 6 months", coachCtaLabel(ChartPeriod.LAST_6_MONTHS))
        assertEquals("Ask the coach · 1 year", coachCtaLabel(ChartPeriod.LAST_YEAR))
        assertEquals("Ask the coach · all time", coachCtaLabel(ChartPeriod.ALL))
    }

    @Test
    fun `buildExerciseDetail computes chartPoints, repPrs, and descending sessions across all history`() {
        val olderDate = today.minusWeeks(20)
        val recentDate = today.minusDays(2)
        val detail = buildExerciseDetail(
            exerciseId = 1L,
            exerciseName = "Bench Press",
            sets = listOf(
                set(olderDate, 120.0, 1, 10f, setNumber = 1),
                set(olderDate, 100.0, 5, 8f, setNumber = 2),
                set(recentDate, 105.0, 5, 8f, setNumber = 1),
                set(recentDate, 90.0, 8, 8f, setNumber = 2),
                set(recentDate, 500.0, 1, 10f, id = 2L, setNumber = 1)
            ),
            since = today.minusWeeks(4),
            slot = null
        )

        assertEquals(1, detail.chartPoints.size)
        val pt = detail.chartPoints.single()
        assertEquals(recentDate, pt.date)
        assertEquals(105f, pt.maxWeightKg, 0.001f)
        assertEquals(105.0 * 5 + 90.0 * 8, pt.volumeKg.toDouble(), 0.001)
        assertEquals(90.0, pt.bestSetWeightKg, 0.001)
        assertEquals(8, pt.bestSetReps)

        val repMap = detail.repPrs.associateBy { it.targetReps }
        assertEquals(120.0, repMap.getValue(1).weightKg ?: 0.0, 0.001)
        assertNull(repMap.getValue(3).weightKg)
        assertEquals(105.0, repMap.getValue(5).weightKg ?: 0.0, 0.001)
        assertEquals(90.0, repMap.getValue(8).weightKg ?: 0.0, 0.001)
        assertNull(repMap.getValue(10).weightKg)

        assertEquals(listOf(recentDate, olderDate), detail.sessions.map { it.date })
        assertEquals(105.0 * 5 + 90.0 * 8, detail.sessions.first().totalVolumeKg, 0.001)
    }

    @Test
    fun `buildBodyweightTrendPoints averages trailing 7 days and handles same-day duplicates`() {
        val trend = buildBodyweightTrendPoints(
            listOf(
                BodyweightReading(today.minusDays(10), 80.0f),
                BodyweightReading(today.minusDays(10), 82.0f),
                BodyweightReading(today.minusDays(2), 84.0f),
                BodyweightReading(today, 82.0f)
            )
        )

        assertEquals(3, trend.size)
        assertEquals(81.0f, trend[0].rawKg, 0.001f)
        assertEquals(81.0f, trend[0].trendKg, 0.001f)
        assertEquals(84.0f, trend[1].trendKg, 0.001f)
        assertEquals(83.0f, trend[2].trendKg, 0.001f)
    }

    @Test
    fun `nearestChartPointIndex clamps to valid point indices`() {
        assertEquals(0, nearestChartPointIndex(x = 0f, widthPx = 100f, padPx = 8f, count = 5))
        assertEquals(2, nearestChartPointIndex(x = 50f, widthPx = 100f, padPx = 8f, count = 5))
        assertEquals(4, nearestChartPointIndex(x = 999f, widthPx = 100f, padPx = 8f, count = 5))
        assertEquals(0, nearestChartPointIndex(x = 50f, widthPx = 100f, padPx = 8f, count = 1))
    }
}
