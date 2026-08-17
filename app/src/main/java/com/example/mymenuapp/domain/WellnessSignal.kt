package com.example.mymenuapp.domain

import java.time.LocalDate

/**
 * What the lifter reported about their own recovery, distilled to two flags.
 *
 * [elevated] means nothing while [reliable] is false: too few of the recent sessions carried an
 * answer for the mean to stand for anything. The claim is then withheld rather than reported as
 * freshness — the same rule `fatigueReliable` already follows for the Form Gap.
 */
data class WellnessReading(
    val elevated: Boolean = false,
    val reliable: Boolean = false
)

/**
 * Turns the three measured wellness channels into one signal [ReadinessAdvisor] can act on.
 *
 * Sleep, life stress and session RPE are the only channels the lifter ANSWERS; everything else on
 * the analytics screen infers fatigue from performance. Since the Form Gap card was removed
 * (2026-08-14) they are also the only channel that can say "I feel bad" at all — Form Gap stayed
 * behind as an internal safety net, not as the app's fatigue reading.
 *
 * The normalisation to the shared 0–10 scale lives in [ReadinessTrendCalculator] and is called
 * from here, not copied.
 */
object WellnessSignal {

    /** Same trailing window as [FormGapCalculator.COMPLIANCE_TRAILING_SESSIONS], same reason. */
    const val TRAILING_SESSIONS = 8

    /** Below this share of answered sessions there is nothing honest to average. Owner D4. */
    const val RELIABLE_THRESHOLD_PERCENT = 50

    /**
     * A floor under the share, and the requirement that actually bites — **both must hold.**
     *
     * The share alone is inert here: `AnalyticsDao.getSessionReadinessInRange` (`:642-644`) already
     * drops every row where all three answers are null, so the sessions this function is handed
     * carry an answer by construction and the share is always 100 %. One bad evening logged in an
     * otherwise empty period would then have been "reliable" on its own — enough to block
     * `fatigueContradicted` and change the verdict.
     *
     * **Three is the owner's number (2026-08-17), not a measurement** — no more checked against
     * this lifter's data than the four it replaces. Four was 50 % of [TRAILING_SESSIONS], so the
     * two conditions coincided and the share could not fail alone; at three they come apart, and
     * three answered sessions out of eight now fail on the share while clearing this floor.
     */
    const val MIN_ANSWERED_SESSIONS = 3

    /**
     * A GUESS, not a measurement (owner D2, 2026-08-14): chosen to match
     * [FormGapCalculator.RPE_HARD_THRESHOLD] on the same 0–10 scale, never checked against this
     * lifter's data. Do not read it back later as a finding.
     */
    const val ELEVATED_THRESHOLD = 6.5f

    fun compute(sessions: List<SessionReadiness>, today: LocalDate): WellnessReading {
        // Trailing by date and never past `today`: a session dated ahead of the window's end
        // would otherwise push a real one out of the eight.
        val trailing = sessions
            .filter { !it.date.isAfter(today) }
            .sortedBy { it.date }
            .takeLast(TRAILING_SESSIONS)
        if (trailing.isEmpty()) return WellnessReading()

        // Mean of the channels that were ANSWERED, then the mean over sessions (owner D1). A
        // skipped question drags nothing down — it is silence, not a good score.
        val sessionMeans = trailing.mapNotNull { session ->
            val answers = listOfNotNull(
                session.sessionFatigue,
                session.lifeStress?.let(ReadinessTrendCalculator::stressOnScale),
                session.sleepQuality?.let(ReadinessTrendCalculator::sleepDebtOnScale)
            )
            if (answers.isEmpty()) null else answers.average().toFloat()
        }

        // Two conditions, and the second is the load-bearing one — see MIN_ANSWERED_SESSIONS for
        // why the share cannot carry the gate on its own. The share's denominator is the sessions
        // handed in, not a fixed eight, as in FormGapCalculator's compliance.
        val reliable = sessionMeans.size * 100 >= trailing.size * RELIABLE_THRESHOLD_PERCENT &&
                sessionMeans.size >= MIN_ANSWERED_SESSIONS
        if (!reliable) return WellnessReading(reliable = false)

        return WellnessReading(
            elevated = sessionMeans.average().toFloat() >= ELEVATED_THRESHOLD,
            reliable = true
        )
    }
}
