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
    }
}
