package com.example.mymenuapp.ui.screens.training.exercises.library

import com.example.mymenuapp.data.local.ExerciseDao.ExerciseWithMeta
import com.example.mymenuapp.data.models.Exercise
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

/**
 * The swap list's secondary line. The numbers were already in the query and were dropped on the
 * floor; these pin what reaches the screen now that they are not.
 *
 * The line says one set, because that is what the query returns — the log screen's "Last: 3 × 100×5"
 * aggregates a whole session and this cannot. An exercise with no history gets no line at all
 * rather than a placeholder; the placeholder was already tried on the program list (P-07) and it
 * only repeated the absence of data down five rows.
 */
class LastPerformanceLabelTest {

    private val today: LocalDate = LocalDate.of(2026, 8, 14)

    private fun atDaysAgo(days: Long): Long =
        today.minusDays(days).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private fun meta(
        lastWeight: Double? = 100.0,
        lastReps: Int? = 5,
        lastPerformedAt: Long? = atDaysAgo(12)
    ) = ExerciseWithMeta(
        exercise = Exercise(id = 1L, name = "Bench Press"),
        lastWeight = lastWeight,
        lastReps = lastReps,
        lastPerformedAt = lastPerformedAt
    )

    @Test
    fun `an exercise that has been performed carries both the set and the recency`() {
        assertEquals("Last: 100×5 · 1w ago", lastPerformanceLabel(meta(), today))
    }

    @Test
    fun `an exercise with no history gets no line`() {
        assertNull(lastPerformanceLabel(meta(lastWeight = null, lastReps = null, lastPerformedAt = null), today))
    }

    @Test
    fun `a missing rep count is not half a line`() {
        // hasLastPerformance needs both columns; one alone would print "Last: 100×null".
        assertNull(lastPerformanceLabel(meta(lastReps = null), today))
    }

    @Test
    fun `a set logged today reads as today`() {
        assertEquals("Last: 100×5 · today", lastPerformanceLabel(meta(lastPerformedAt = atDaysAgo(0)), today))
    }

    @Test
    fun `a fractional weight keeps its decimal and a whole one loses it`() {
        // formatWeight's contract, reused rather than restated: 102.5 stays, 100.0 becomes "100".
        assertEquals("Last: 102.5×3 · 1d ago", lastPerformanceLabel(meta(lastWeight = 102.5, lastReps = 3, lastPerformedAt = atDaysAgo(1)), today))
    }

    @Test
    fun `the separator and order match the log screen`() {
        // weight×reps with no spaces around the multiplication sign, exactly as
        // WorkoutSessionComponents writes it. Two conventions for one number, two screens apart,
        // is what rule 14 exists for.
        val label = lastPerformanceLabel(meta(), today)!!

        assertEquals("Last: ", label.substringBefore("100"))
        assertEquals("100×5", label.substringAfter("Last: ").substringBefore(" · "))
    }
}
