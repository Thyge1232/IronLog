package com.example.ironlog.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

// How often the lifter trained and rested in a window; rates use days elapsed rather than whole calendar weeks so a partial week has one denominator and no special case.
data class TrainingFrequency(
    val sessionsPerWeek: Float,
    val restDaysPerWeek: Float,
    // Completed sessions in the window. Two-a-days count twice.
    val sessions: Int,
    // Days on which at least one session was completed. Two-a-days count once.
    val trainingDays: Int,
    val restDays: Int,
    val daysElapsed: Int
) {
    val hasData: Boolean get() = sessions > 0

    // True when the window holds fewer days than a per-week rate can honestly be stated over; one session in two days reads as 3.5 sessions/week, an extrapolation dressed as a measurement.
    val tooShortToRate: Boolean get() = daysElapsed < MIN_DAYS_FOR_RATE

    private companion object {
        const val MIN_DAYS_FOR_RATE = 7
    }
}

object TrainingFrequencyCalculator {

    // @param sessionsByDay one entry per day with at least one completed session and its count (untrained days are absent, not zero); @param start first day included; @param today last day included (days not yet happened are not rest days).
    fun compute(
        sessionsByDay: Map<LocalDate, Int>,
        start: LocalDate,
        today: LocalDate
    ): TrainingFrequency {
        // Inclusive of both ends: Monday to Monday is one day of training opportunity, not zero; an end before start is nonsense rather than an empty window, and coercing it to zero days would divide by zero.
        val daysElapsed = (ChronoUnit.DAYS.between(start, today) + 1).coerceAtLeast(0L).toInt()
        val inWindow = sessionsByDay.filterKeys { it in start..today }

        val trainingDays = inWindow.size
        val sessions = inWindow.values.sum()
        val restDays = (daysElapsed - trainingDays).coerceAtLeast(0)

        if (daysElapsed == 0) {
            return TrainingFrequency(0f, 0f, 0, 0, 0, 0)
        }

        val perWeek = 7f / daysElapsed
        return TrainingFrequency(
            sessionsPerWeek = sessions * perWeek,
            restDaysPerWeek = restDays * perWeek,
            sessions = sessions,
            trainingDays = trainingDays,
            restDays = restDays,
            daysElapsed = daysElapsed
        )
    }
}
