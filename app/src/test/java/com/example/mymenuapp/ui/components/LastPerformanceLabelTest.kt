package com.example.mymenuapp.ui.components

import com.example.mymenuapp.data.local.ExerciseDao.ExerciseWithMeta
import com.example.mymenuapp.data.models.Exercise
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

/** The swap list's secondary line: the latest set from the query, and no line at all without history (P-07). */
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
        assertEquals("Last: 100 kg × 5 · 1w ago", lastPerformanceLabel(meta(), today))
    }

    @Test
    fun `an exercise with no history gets no line`() {
        assertNull(lastPerformanceLabel(meta(lastWeight = null, lastReps = null, lastPerformedAt = null), today))
    }

    @Test
    fun `a missing rep count is not half a line`() {
        // hasLastPerformance needs both columns; one alone would print "Last: 100 kg × null".
        assertNull(lastPerformanceLabel(meta(lastReps = null), today))
    }

    @Test
    fun `a set logged today reads as today`() {
        assertEquals("Last: 100 kg × 5 · today", lastPerformanceLabel(meta(lastPerformedAt = atDaysAgo(0)), today))
    }

    @Test
    fun `a fractional weight keeps its decimal and a whole one loses it`() {
        // formatWeight's contract, reused rather than restated: 102.5 stays, 100.0 becomes "100".
        assertEquals("Last: 102.5 kg × 3 · 1d ago", lastPerformanceLabel(meta(lastWeight = 102.5, lastReps = 3, lastPerformedAt = atDaysAgo(1)), today))
    }

    @Test
    fun `the separator and order match the log screen`() {
        // "100 kg × 5" — the spelling formatSetSummary gives every surface (UI-005). It used to be
        // "100×5" here, without a unit, two screens away from the same number in kg.
        val label = lastPerformanceLabel(meta(), today)!!

        assertEquals("Last: ", label.substringBefore("100"))
        assertEquals("100 kg × 5", label.substringAfter("Last: ").substringBefore(" · "))
    }
}
