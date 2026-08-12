package com.example.mymenuapp.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * How often the lifter trained in a window, and how much of it was rest.
 *
 * [sessionsPerWeek] and [restDaysPerWeek] are rates over the DAYS ELAPSED, not averages over
 * whole calendar weeks. That choice is the whole point of this class.
 *
 * The AI export computes the same two numbers by grouping into ISO weeks, and needed a comment
 * explaining that the per-week lines and the average had ended up using two different definitions
 * of a rest day — one counting `7 - daysTrained`, the other `daysElapsed - daysTrained` — so an
 * in-progress week was counted two ways inside one section. Counting days instead of weeks makes
 * a partial week impossible to get wrong: there is one denominator, it is the number of days that
 * actually happened, and the current week needs no special case at all.
 */
data class TrainingFrequency(
    val sessionsPerWeek: Float,
    val restDaysPerWeek: Float,
    /** Completed sessions in the window. Two-a-days count twice. */
    val sessions: Int,
    /** Days on which at least one session was completed. Two-a-days count once. */
    val trainingDays: Int,
    val restDays: Int,
    val daysElapsed: Int
) {
    val hasData: Boolean get() = sessions > 0

    /**
     * True when the window holds fewer days than a rate per week can honestly be stated over.
     *
     * One session in the first two days of a window reads as 3.5 sessions/week, which is an
     * extrapolation dressed as a measurement.
     */
    val tooShortToRate: Boolean get() = daysElapsed < MIN_DAYS_FOR_RATE

    private companion object {
        const val MIN_DAYS_FOR_RATE = 7
    }
}

object TrainingFrequencyCalculator {

    /**
     * @param sessionsByDay one entry per day that had at least one completed session, with the
     *   number that ran on it. Days with no training are absent, not zero.
     * @param start first day of the window, inclusive.
     * @param today last day of the window, inclusive — the window ends now, not at the period's
     *   nominal end, because days that have not happened are not rest days.
     */
    fun compute(
        sessionsByDay: Map<LocalDate, Int>,
        start: LocalDate,
        today: LocalDate
    ): TrainingFrequency {
        // Inclusive of both ends: a window from Monday to Monday is one day of training
        // opportunity, not zero. An `end` before `start` is nonsense rather than an empty
        // window, and coercing it to zero days would make every rate divide by zero.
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
