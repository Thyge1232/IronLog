package com.example.mymenuapp.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * B9 — frequency and rest days on the Whole Body tab.
 *
 * The rate is per DAY ELAPSED, not an average over calendar weeks. Every test here that pins a
 * partial window is pinning that choice: the AI export computes the same two numbers by grouping
 * into ISO weeks, and it needed a comment explaining that its per-week lines and its average had
 * ended up defining a rest day two different ways in the same section.
 */
class TrainingFrequencyCalculatorTest {

    private val monday = LocalDate.of(2026, 8, 3)

    private fun daysAfterMonday(vararg offsets: Int): Map<LocalDate, Int> =
        offsets.associate { monday.plusDays(it.toLong()) to 1 }

    @Test
    fun `a full week of four sessions rates as four per week`() {
        val result = TrainingFrequencyCalculator.compute(
            sessionsByDay = daysAfterMonday(0, 1, 3, 5),
            start = monday,
            today = monday.plusDays(6)
        )

        assertEquals(7, result.daysElapsed)
        assertEquals(4f, result.sessionsPerWeek, 0.01f)
        assertEquals(3f, result.restDaysPerWeek, 0.01f)
    }

    @Test
    fun `sessions and rest days per week sum to seven when nobody trains twice in a day`() {
        // The property that makes the pair readable side by side. It holds for any window
        // length, which is the point of dividing by days rather than by weeks.
        val result = TrainingFrequencyCalculator.compute(
            sessionsByDay = daysAfterMonday(0, 2, 4, 6, 8, 10),
            start = monday,
            today = monday.plusDays(12)
        )

        assertEquals(7f, result.sessionsPerWeek + result.restDaysPerWeek, 0.01f)
    }

    @Test
    fun `a half-finished week is not scaled up to a whole one`() {
        // Two sessions in the first four days of a window is 3.5/week, not 2. The window ends at
        // `today`, so the three days that have not happened are neither training nor rest.
        val result = TrainingFrequencyCalculator.compute(
            sessionsByDay = daysAfterMonday(0, 2),
            start = monday,
            today = monday.plusDays(3)
        )

        assertEquals(4, result.daysElapsed)
        assertEquals(3.5f, result.sessionsPerWeek, 0.01f)
        assertEquals(3.5f, result.restDaysPerWeek, 0.01f)
    }

    @Test
    fun `two sessions on one day count twice for frequency and once for rest`() {
        // The reason the query groups and counts rather than selecting DISTINCT dates. A double
        // day is two sessions of training and does not create a rest day.
        val result = TrainingFrequencyCalculator.compute(
            sessionsByDay = mapOf(monday to 2, monday.plusDays(2) to 1),
            start = monday,
            today = monday.plusDays(6)
        )

        assertEquals(3, result.sessions)
        assertEquals(2, result.trainingDays)
        assertEquals(5, result.restDays)
        assertEquals(3f, result.sessionsPerWeek, 0.01f)
        assertEquals(5f, result.restDaysPerWeek, 0.01f)
    }

    @Test
    fun `days outside the window are ignored rather than counted`() {
        // The query is bounded, but the calculator is the thing under test and a fetch that
        // over-reaches (the RPE flow does exactly that, on purpose) must not leak in.
        val result = TrainingFrequencyCalculator.compute(
            sessionsByDay = mapOf(
                monday.minusDays(1) to 1,
                monday.plusDays(1) to 1,
                monday.plusDays(30) to 1
            ),
            start = monday,
            today = monday.plusDays(6)
        )

        assertEquals(1, result.sessions)
        assertEquals(1, result.trainingDays)
    }

    @Test
    fun `a single day window is one day, not zero`() {
        // Both ends inclusive. Off by one here divides every rate by zero on the day a lifter
        // opens the screen having just started a program.
        val result = TrainingFrequencyCalculator.compute(
            sessionsByDay = mapOf(monday to 1),
            start = monday,
            today = monday
        )

        assertEquals(1, result.daysElapsed)
        assertEquals(1, result.sessions)
        assertEquals(0, result.restDays)
    }

    @Test
    fun `a window under a week is flagged rather than extrapolated`() {
        val short = TrainingFrequencyCalculator.compute(
            sessionsByDay = mapOf(monday to 1),
            start = monday,
            today = monday.plusDays(1)
        )
        val full = TrainingFrequencyCalculator.compute(
            sessionsByDay = daysAfterMonday(0, 2),
            start = monday,
            today = monday.plusDays(6)
        )

        // 1 session in 2 days really is 3.5/week arithmetically. The flag is what stops the
        // screen printing it in the same type as a measured rate.
        assertTrue(short.tooShortToRate)
        assertEquals(3.5f, short.sessionsPerWeek, 0.01f)
        assertFalse(full.tooShortToRate)
    }

    @Test
    fun `an empty window reports no data instead of dividing by zero`() {
        val result = TrainingFrequencyCalculator.compute(
            sessionsByDay = emptyMap(),
            start = monday,
            today = monday.plusDays(6)
        )

        assertFalse(result.hasData)
        assertEquals(0, result.sessions)
        assertEquals(7, result.restDays)
        assertEquals(7f, result.restDaysPerWeek, 0.01f)
    }

    @Test
    fun `a today before the start yields zeroes rather than a negative rate`() {
        // Cannot happen from the ViewModel, which derives both from the same period. It can
        // happen from a test or a future caller, and a negative sessions-per-week rendered in
        // the KPI tile would be indistinguishable from a real regression.
        val result = TrainingFrequencyCalculator.compute(
            sessionsByDay = mapOf(monday to 1),
            start = monday,
            today = monday.minusDays(5)
        )

        assertEquals(0, result.daysElapsed)
        assertEquals(0f, result.sessionsPerWeek, 0.001f)
        assertEquals(0f, result.restDaysPerWeek, 0.001f)
    }
}
