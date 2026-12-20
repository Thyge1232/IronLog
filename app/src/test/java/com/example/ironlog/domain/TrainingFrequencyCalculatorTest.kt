package com.example.ironlog.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

// Frequency and rest days use a rate per day elapsed, not an average over calendar weeks.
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
        // Sessions and rest days per week sum to seven for any window length because the rate divides by days, not weeks.
        val result = TrainingFrequencyCalculator.compute(
            sessionsByDay = daysAfterMonday(0, 2, 4, 6, 8, 10),
            start = monday,
            today = monday.plusDays(12)
        )

        assertEquals(7f, result.sessionsPerWeek + result.restDaysPerWeek, 0.01f)
    }

    @Test
    fun `a half-finished week is not scaled up to a whole one`() {
        // Two sessions in the first four days of a window is 3.5/week, not 2; the window ends at `today`, so future days are neither training nor rest.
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
        // The query groups and counts rather than selecting DISTINCT dates: a double day is two training sessions and does not create a rest day.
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
        // The query is bounded, but an over-reaching fetch must not leak into the calculator under test.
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
        // Both ends are inclusive; off by one here divides every rate by zero on a lifter's first day.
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

        // 1 session in 2 days is arithmetically 3.5/week; tooShortToRate stops the screen printing it like a measured rate.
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
        // A ViewModel cannot produce today before the start, but a caller can; a negative sessions-per-week would look like a real regression in the KPI tile.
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
