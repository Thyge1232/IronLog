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
 * Measures how far a lift's recent performance sits below its own established baseline — the
 * signal the Analytics screen shows as "Form Gap".
 *
 * This is a fatigue LEVEL, not a change detector. It compares an acute window against a chronic
 * one that ENDS WHERE THE ACUTE WINDOW BEGINS, so the baseline cannot absorb the dip it is
 * meant to measure.
 *
 * That distinction is the whole point. The previous implementation compared each session
 * against a rolling EMA that was then updated *with* that session, so a lifter who dropped 5%
 * and stayed there saw 5.0 → 4.1 → 3.4 → 2.8 → 2.3: the reading fell below the 3% line by the
 * fourth session while the lifter was still 5% down. Sustained fatigue — the exact state a
 * deload decision turns on — erased itself, and it did so fastest on the long views where it
 * was least visible. Splitting the windows fixes it: a sustained drop now reads its true depth
 * until it rolls out of the chronic window and genuinely becomes the new normal.
 *
 * `today` is a parameter so the yearly branch's month window can be pinned in a test. See
 * [ReadinessAdvisor] for the same split applied to the coaching verdict, and
 * [ReadinessTrendCalculator] for the measured — rather than inferred — companion signal.
 */
object FormGapCalculator {

    /**
     * "Recent form": the window whose mean is tested against the baseline. Ten days is roughly
     * three sessions on a twice-weekly lift, so one bad day moves it by about a third rather
     * than swinging the whole reading — this is a level, and it should not twitch.
     */
    const val ACUTE_WINDOW_DAYS = 10L

    /**
     * The baseline, measured over the six weeks BEFORE the acute window. It never overlaps the
     * acute window, which is what stops it absorbing a dip.
     */
    const val CHRONIC_WINDOW_DAYS = 42L

    /** Below this many baseline sessions there is nothing honest to compare against. */
    const val MIN_CHRONIC_SESSIONS = 3

    /** At or above this top-set RPE, a light day was still a hard effort and stays visible. */
    const val RPE_HARD_THRESHOLD = 6.5f

    /** Below this share of RPE-carrying sessions, Form Gap cannot carry fatigue semantics. */
    const val RPE_RELIABLE_THRESHOLD = 50

    /**
     * The two lines drawn on the chart, and the only thresholds anything should compare a gap
     * against. With Brzycki one rep is worth ~3% of e1RM across the working rep range, so these
     * are literally "one rep below form" and "two reps below form".
     *
     * SSOT: these were previously three separate literals — the chart's threshold series in
     * AnalyticsViewModel, the KPI tint in CoachCornerCard, and the verdict wording. Three copies
     * of one number is three chances for the screen to disagree with itself.
     */
    const val NOTABLE_GAP_PERCENT = 3f
    const val HIGH_GAP_PERCENT = 7f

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

        // R1: same window-length bug as StrengthTrend, same fix. `startDate` is snapped back to
        // the previous Monday, so `periodWeeks * 7` is short by however far the snap reached —
        // 0 to 6 days — and the day-index guard below then dropped the tail of the window. Derive
        // the span from the window itself.
        val periodDays = ChronoUnit.DAYS.between(startDate, today).toFloat()

        // ── light-day RPE disambiguation ─────────────────────────────────────────────────
        // A low-weight day is hidden ONLY when it was not a hard effort:
        //   low weight + RPE >= 6.5      -> hard light day    -> KEPT (a real shortfall)
        //   low weight + RPE < 6.5 / none -> technique or easy -> HIDDEN
        // On RPE-less history topRpe is null, so light days hide on weight alone — the honest
        // default, since without RPE there is no way to tell technique work from fatigue.
        // Hidden sessions count towards neither window: a deliberate easy day must not drag the
        // baseline down and then be read back as fatigue.
        var seriousTopWeight: Float? = null
        var seriousCount = 0
        val surviving = mutableListOf<Session1RMPoint>()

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
            surviving.add(point)
        }

        // ── acute vs chronic ─────────────────────────────────────────────────────────────
        // For each session, how far its recent form sits below the baseline that PRECEDED that
        // form. The two windows never overlap, so the baseline is fixed while a dip plays out.
        // Clamped at 0: outperforming the baseline is not negative fatigue, it is just not
        // fatigue. Sessions without enough baseline behind them are not plotted at all — an
        // absent point is honest, a zero would read as "measured, and you are fine".
        val anchored = mutableListOf<Pair<Session1RMPoint, Float>>()
        surviving.forEach { point ->
            val acuteFrom = point.date.minusDays(ACUTE_WINDOW_DAYS)
            val chronicFrom = acuteFrom.minusDays(CHRONIC_WINDOW_DAYS)

            val acute = surviving.filter { it.date > acuteFrom && it.date <= point.date }
            val chronic = surviving.filter { it.date > chronicFrom && it.date <= acuteFrom }
            if (acute.isEmpty() || chronic.size < MIN_CHRONIC_SESSIONS) return@forEach

            val chronicMean = chronic.map { it.raw1RM.toDouble() }.average()
            if (chronicMean <= 0.0) return@forEach
            val acuteMean = acute.map { it.raw1RM.toDouble() }.average()

            val gap = ((chronicMean - acuteMean) / chronicMean * 100.0)
                .coerceAtLeast(0.0)
                .toFloat()
            anchored.add(point to gap)
        }

        // Compliance over the TRAILING sessions, not the whole plot window. Whole-window
        // punished the 1-year view forever (48 points, ~12 with RPE = 24% < 50% -> the KPI greyed
        // out) even when the lifter's CURRENT form is fully RPE-measured. Trailing answers the
        // honest question: "are you logging RPE now?" Measured over `surviving` rather than
        // `anchored`: whether RPE is being logged is a fact about recent training, and it does
        // not stop being true for sessions too early in the history to have a baseline yet.
        val trailing = surviving.takeLast(COMPLIANCE_TRAILING_SESSIONS)
        val rpeCompliancePercent: Int? =
            if (trailing.isNotEmpty()) (trailing.count { it.hasRpe } * 100) / trailing.size
            else null

        val xs = mutableListOf<Float>()
        val ys = mutableListOf<Float>()
        val inWindow = anchored.filter { (point, _) -> !point.date.isBefore(startDate) }

        if (isYearly) {
            // Month indices relative to startDate — the SAME x-space the screen's FatigueCard axis
            // and value formatter use (x -> startDate.plusMonths(x)).
            // MEAN per month, not the worst session. Taking the maximum made one hard day paint
            // a whole month as a bad patch, so the yearly view read as a row of unrelated spikes
            // rather than as periods of fatigue — which is the one thing a year of data should
            // be able to show. Matches ReadinessTrendCalculator, which is plotted beside it.
            val monthCount = ChronoUnit.MONTHS.between(startDate, today.withDayOfMonth(1)).toInt()
            val monthlyMean = inWindow
                .groupBy { (point, _) -> ChronoUnit.MONTHS.between(startDate, point.date).toInt() }
                .mapValues { (_, monthPoints) ->
                    monthPoints.map { it.second.toDouble() }.average().toFloat()
                }
            for (month in 0..monthCount) {
                monthlyMean[month]?.let { mean ->
                    xs.add(month.toFloat())
                    ys.add(mean)
                }
            }
        } else {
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
