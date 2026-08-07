package com.example.mymenuapp.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Plot-ready output of [FormGapCalculator]. */
data class FormGap(
    val xs: List<Float>,
    val ys: List<Float>,
    val hasData: Boolean,
    /**
     * Share of the trailing sessions that carried an RPE, or null when nothing survived the
     * light-day filter. Drives whether the Form Gap number can be presented as fatigue at all.
     */
    val rpeCompliancePercent: Int? = null,
    val reliable: Boolean = true
)

/**
 * Measures how far a lift's session performance falls below its own recent trend — the signal
 * the Analytics screen shows as "Form Gap".
 *
 * Extracted from `AnalyticsViewModel` unchanged. This is the arithmetic that decides whether a
 * lifter is told they are fatigued, so it is worth testing on its own terms rather than through
 * a ViewModel; `today` is a parameter so the yearly branch's month window can be pinned in a
 * test. See [ReadinessAdvisor] for the same split applied to the coaching verdict.
 */
object FormGapCalculator {

    /**
     * Trend EMA weight. 0.18 ~ half-life 3.5 sessions: a stable baseline that does NOT absorb a
     * real dip, yet smooths single-session rep noise. 0.15 = more sensitive, 0.20 = more tolerant.
     */
    const val TREND_ALPHA = 0.18f

    /** At or above this top-set RPE, a light day was still a hard effort and stays visible. */
    const val RPE_HARD_THRESHOLD = 6.5f

    /** Below this share of RPE-carrying sessions, Form Gap cannot carry fatigue semantics. */
    const val RPE_RELIABLE_THRESHOLD = 50

    /** Compliance is judged over this many trailing sessions, not the whole window. */
    const val COMPLIANCE_TRAILING_SESSIONS = 8

    /** A top set under this fraction of the running serious-weight average is a light day. */
    private const val LIGHT_DAY_WEIGHT_FRACTION = 0.85f

    /** Sessions of real weight needed before the light-day filter is allowed to hide anything. */
    private const val MIN_SERIOUS_SESSIONS = 3

    fun compute(
        points: List<Session1RMPoint>,
        startDate: LocalDate,
        periodWeeks: Int,
        today: LocalDate = LocalDate.now()
    ): FormGap {
        val isYearly = periodWeeks >= 52
        val periodDays = (periodWeeks * 7).toFloat()

        // ── trend-deviation + light-day RPE disambiguation (single pass) ──────────────────
        // trend  = rolling EMA of session-max e1RM = recent form.
        // rawGap = one-step-ahead deviation BELOW that trend (clamped at 0 when above it).
        // A low-weight day is hidden ONLY when it was not a hard effort:
        //   low weight + RPE >= 6.5      -> hard light day    -> KEPT (real deviation)
        //   low weight + RPE < 6.5 / none -> technique or easy -> HIDDEN
        // On RPE-less history topRpe is null, so light days hide on weight alone — the honest
        // default, since without RPE there is no way to tell technique work from fatigue.
        var trend: Float? = null
        var seriousTopWeight: Float? = null
        var seriousCount = 0
        val anchored = mutableListOf<Pair<Session1RMPoint, Float>>()

        points.sortedBy { it.date }.forEach { point ->
            val weight = point.topWeight
            val runningSerious = seriousTopWeight
            val isLightDay = seriousCount >= MIN_SERIOUS_SESSIONS &&
                    runningSerious != null && runningSerious > 0f &&
                    weight > 0f && weight < LIGHT_DAY_WEIGHT_FRACTION * runningSerious
            val wasHardEffort = (point.topRpe ?: 0f) >= RPE_HARD_THRESHOLD
            if (isLightDay && !wasHardEffort) return@forEach

            if (weight > 0f) {
                seriousCount++
                if (!isLightDay) {
                    seriousTopWeight =
                        if (runningSerious == null) weight else 0.2f * weight + 0.8f * runningSerious
                }
            }

            val currentTrend = trend
            val rawGap = if (currentTrend != null && currentTrend > 0f)
                ((currentTrend - point.raw1RM) / currentTrend * 100f).coerceAtLeast(0f) else 0f
            trend = if (currentTrend == null) point.raw1RM
            else TREND_ALPHA * point.raw1RM + (1f - TREND_ALPHA) * currentTrend
            anchored.add(point to rawGap)
        }

        // Compliance over the TRAILING sessions, not the whole plot window. Whole-window
        // punished the 1-year view forever (48 points, ~12 with RPE = 24% < 50% -> the KPI greyed
        // out) even when the lifter's CURRENT form is fully RPE-measured. Trailing answers the
        // honest question: "are you logging RPE now?" `anchored` is chronological over surviving
        // sessions, so takeLast is the most recent genuinely trained ones.
        val trailing = anchored.takeLast(COMPLIANCE_TRAILING_SESSIONS)
        val rpeCompliancePercent: Int? =
            if (trailing.isNotEmpty()) (trailing.count { it.first.hasRpe } * 100) / trailing.size
            else null

        val xs = mutableListOf<Float>()
        val ys = mutableListOf<Float>()
        val inWindow = anchored.filter { (point, _) -> !point.date.isBefore(startDate) }

        if (isYearly) {
            // Month indices relative to startDate — the SAME x-space the screen's FatigueCard axis
            // and value formatter use (x -> startDate.plusMonths(x)). Worst gap per month wins,
            // because a month is summarised by its worst session, not its average one.
            val monthCount = ChronoUnit.MONTHS.between(startDate, today.withDayOfMonth(1)).toInt()
            val monthlyWorst = inWindow
                .groupBy { (point, _) -> ChronoUnit.MONTHS.between(startDate, point.date).toInt() }
                .mapValues { (_, monthPoints) -> monthPoints.maxOf { it.second } }
            for (month in 0..monthCount) {
                monthlyWorst[month]?.let { worst ->
                    xs.add(month.toFloat())
                    ys.add(worst)
                }
            }
        } else {
            // Raw trend-deviation — the same signal the yearly branch plots. A real dip reaches
            // the 3%/7% thresholds in the session it happens, rather than being attenuated by a
            // second smoothing pass over the deviation itself.
            inWindow.forEach { (point, rawGap) ->
                val dayIndex = ChronoUnit.DAYS.between(startDate, point.date).toFloat()
                if (dayIndex in 0f..periodDays) {
                    xs.add(dayIndex)
                    ys.add(rawGap)
                }
            }
        }

        return FormGap(
            xs = xs,
            ys = ys,
            hasData = ys.isNotEmpty(),
            rpeCompliancePercent = rpeCompliancePercent,
            reliable = rpeCompliancePercent == null || rpeCompliancePercent >= RPE_RELIABLE_THRESHOLD
        )
    }
}
