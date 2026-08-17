package com.example.mymenuapp.domain

import kotlin.math.roundToInt

/**
 * How long a session took, averaged over the sessions in a window that were actually timed.
 *
 * [totalSessions] is every completed session in the window; [timedSessions] is the subset carrying
 * a duration. Both are kept because the mean is only worth printing when the second is a large
 * enough share of the first: `durationMinutes` arrived with MIGRATION_32_33 and was never
 * backfilled, so on the owner's own export of 2026-08-17 it is filled on 10 of 455 sessions
 * overall and on 10 of the 18 most recent. A mean over 10 of 455 set in the same type as a
 * measurement is an extrapolation, which is what [TrainingFrequency.tooShortToRate] already exists
 * to stop one card down.
 */
data class SessionDuration(
    val averageMinutes: Int,
    val timedSessions: Int,
    val totalSessions: Int
) {
    /**
     * Whether the mean rests on enough of the window to be stated at all (OC-04).
     *
     * Two conditions and the first is not implied by the second: a window of zero completed
     * sessions divides nothing by nothing, and `0 * 100 >= 0 * 50` is true.
     */
    val reliable: Boolean
        get() = timedSessions > 0 &&
            timedSessions * 100 >=
            totalSessions * SessionDurationCalculator.COVERAGE_THRESHOLD_PERCENT
}

object SessionDurationCalculator {

    /**
     * The share of a window's sessions that must carry a duration before the mean is shown.
     *
     * **A GUESS, not a measurement**, and marked `[AUTO-BESLUTTET - Kræver ejer-review]` in
     * `docs/analytics/owner_decisions.md` — the same reservation `WellnessSignal.ELEVATED_THRESHOLD`
     * carried until the owner measured it. What IS measured is what it does to today's data: 56 %
     * over the last four weeks clears it, 2 % over the full history does not, so the row appears at
     * 4 weeks and is absent at 3 months and 1 year.
     *
     * Deliberately NOT `WellnessSignal.RELIABLE_THRESHOLD_PERCENT`, which holds the same number.
     * Sharing the constant would tie "enough sessions were timed" to "enough sessions were rated
     * for fatigue" so that moving either moves both, and they are answers to different questions
     * over different populations. CLAUDE.md rule 14 is about the opposite mistake and cuts the same
     * way: two figures are one definition only when they differ on nothing.
     */
    const val COVERAGE_THRESHOLD_PERCENT = 50

    /**
     * @param durations one entry per COMPLETED session in the window, null where the session has
     *   no recorded duration. Null is the normal case for anything logged before the column
     *   existed, so an absent entry and a zero are not the same thing and must not be conflated.
     * @return null when the window holds no completed session at all — no figure and no
     *   placeholder, the same rule [BlockOutcome.line] follows.
     */
    fun compute(durations: List<Long?>): SessionDuration? {
        if (durations.isEmpty()) return null
        // `> 0` as well as non-null: the log stores `durationMinutes.takeIf { it > 0L }`, so a zero
        // should not exist — but a zero-minute session averaged in would drag the mean towards a
        // value no session ever had, and reading the guard off the writer is cheaper than trusting
        // it.
        val timed = durations.filterNotNull().filter { it > 0L }
        if (timed.isEmpty()) return SessionDuration(0, 0, durations.size)
        return SessionDuration(
            averageMinutes = (timed.sum().toDouble() / timed.size).roundToInt(),
            timedSessions = timed.size,
            totalSessions = durations.size
        )
    }
}
