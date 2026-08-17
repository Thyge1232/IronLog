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
     * Measured, and it stays at 6.5 (owner, 2026-08-17).
     *
     * It began as a guess (owner D2, 2026-08-14) — picked to match
     * [FormGapCalculator.RPE_HARD_THRESHOLD] on the same 0–10 scale and never checked against this
     * lifter's data. The measurement below is what retires that caveat. The number did not move;
     * what changed is that it is now a decision instead of a placeholder, so nobody has to measure
     * it a second time.
     *
     * Owner's own export (`ironlog-backup-2026-08-13-REPARERET.json`, 453 completed sessions),
     * replayed exactly as [compute] does it — mean of the ANSWERED channels per session, then the
     * mean over eight trailing sessions, counting only windows that clear the `reliable` gate:
     *
     * ```
     * reliable 8-windows: n = 68
     * min 4.77 · median 5.25 · mean 5.32 · max 6.04
     * p75 5.70 · p90 5.92 · p95 6.00
     * threshold 6.5 -> 0 of 68 fire
     * ```
     *
     * **Zero firings is not an argument for lowering it.** The survey sheet only offers session
     * RPE 6–10 (`SESSION_RPE_WHOLE`/`SESSION_RPE_HALF` in `WorkoutSessionComponents.kt:236-237`),
     * and the programme keeps the answers near 8. With all three channels answered a session means
     * `(rpe + stress * 2 + (6 - sleep) * 2) / 3`, so at rpe 8 the 6.5 line reduces to
     * `stress + (6 - sleep) >= 5.75`: life stress 3 AND sleep 3 at the same time, sustained across
     * eight sessions. This lifter's window maxima are about 2.5 and 3.5 and never coincide — the
     * worst window reached 6.04. **It has not fired because the state has not occurred**, not
     * because the line sits too high.
     *
     * One gap in that derivation, since it assumes all three channels were answered: a session
     * answered on RPE alone contributes its RPE unmodified, so a window of RPE-only 7s would clear
     * 6.5 with nothing said about sleep or stress at all. It has not happened in this data, but it
     * is the one route to [WellnessReading.elevated] the argument above does not cover.
     *
     * **p95 (6.00) was considered and rejected.** A threshold fitted to this lifter's own
     * distribution measures "worse than you usually are" rather than load, and would by
     * construction fire ~5 % of the time forever. The sample is skewed on top of that: only 72 of
     * the 453 completed sessions carry a wellness answer at all — 16 % — and a survey gets filled
     * in when something already feels worth reporting.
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
