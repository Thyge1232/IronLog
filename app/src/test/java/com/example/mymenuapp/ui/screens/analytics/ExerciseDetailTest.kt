package com.example.mymenuapp.ui.screens.analytics

import com.example.mymenuapp.data.local.RawPrSet
import com.example.mymenuapp.data.models.ExerciseSlot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ExerciseDetailTest {

    private val today = LocalDate.of(2026, 10, 20)

    private fun set(date: LocalDate, weight: Double, reps: Int, rpe: Float? = null, id: Long = 1L) =
        RawPrSet(exerciseId = id, exerciseName = "Bench Press", weight = weight, reps = reps, rpe = rpe, date = date)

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
}
