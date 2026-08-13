package com.example.mymenuapp.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * One training session's top set for a single exercise, already reduced to the numbers the
 * charts care about.
 *
 * Lives in `domain/` rather than on the repository because two calculators here consume it
 * and neither should have to reach into the data layer to name its own input.
 */
data class Session1RMPoint(
    val date: LocalDate,
    val raw1RM: Float,
    val topWeight: Float,
    val hasRpe: Boolean,
    val topRpe: Float? = null,
    /**
     * Reps in that top set. Carried so the session list under the chart can show the lift that
     * produced each dot — an e1RM without its reps is an estimate with its workings hidden, and
     * B6's whole complaint was that the curve could not be clicked into.
     */
    val topReps: Int = 0
)

/** Plot-ready output of [OneRmTrendCalculator]: raw session dots plus the smoothed trend. */
data class OneRmTrend(
    val scatterX: List<Float>,
    val scatterY: List<Float>,
    val trendX: List<Float>,
    val trendY: List<Float>,
    val hasData: Boolean,
    val historicalPR: Double? = null,
    /**
     * The sessions inside the plotted window, newest first — B6's list.
     *
     * Derived here rather than in the ViewModel so it cannot disagree with the scatter about
     * where the window starts. That exact disagreement shipped once: `VolumeCard.getMaxX` and the
     * ViewModel computed the right edge separately and a whole month's bar stopped rendering
     * (CLAUDE.md rule 12).
     *
     * On the yearly view the scatter aggregates to one dot per month while this stays one row per
     * session. The two are different granularities of the same window, not two answers — and the
     * finer one is the one worth listing.
     */
    val sessions: List<Session1RMPoint> = emptyList()
)

/**
 * Turns a lift's session history into the Strength chart's two series.
 *
 * Extracted from `AnalyticsViewModel` unchanged. It is deterministic arithmetic over a list
 * and a date, so it belongs where it can be tested directly rather than through a ViewModel
 * that needs five repositories to construct — the same reasoning that moved [ReadinessAdvisor]
 * out. `today` is a parameter for exactly that reason: the yearly branch measures against the
 * current month, and a test cannot pin `LocalDate.now()`.
 */
object OneRmTrendCalculator {

    /**
     * One alpha for every period. The old yearly 0.10 was the "pancake": on 12 monthly peaks
     * alpha 0.10 has a ~6.6-month half-life (memory N = 2/0.10 - 1 = 19 months, longer than the
     * 12-point window), so the trend sat permanently ~6 months behind the scatter and read as a
     * flat line. 0.30 -> N ~ 5.7 months ~ half the yearly window, the same RELATIVE
     * responsiveness the 4w/3m views already have on sessions. Tune here if the yearly line
     * feels too jagged (try 0.25) or still too laggy (try 0.35).
     */
    const val ALPHA = 0.30f

    /** Sessions of pre-window history the EMA wants before the first plotted point. */
    private const val MIN_WARMUP_SESSIONS = 8

    fun compute(
        points: List<Session1RMPoint>,
        startDate: LocalDate,
        periodWeeks: Int,
        actualPR: Double? = null,
        today: LocalDate = LocalDate.now()
    ): OneRmTrend {
        val isYearly = periodWeeks >= 52

        // R1: the span of the window we were GIVEN, not the span its name implies.
        //
        // `startDate` arrives snapped back to the previous Monday, so a "4 weeks" period is 28
        // days only when today is a Monday — on a Thursday it is 31. Recomputing the bound as
        // `periodWeeks * 7` therefore clipped the tail of the window, and the guard below dropped
        // every session in it. On 2026-08-13 that silently removed 11, 12 and 13 August from the
        // curve and from the session list, for every exercise: a real session with three logged
        // sets simply did not exist on screen, while `getActualPR` — which has no window at all —
        // still reported that same session's set as the PR to compare against. "19.8 kg from PR"
        // was the difference between a session the screen excluded and one it kept.
        //
        // The hole is 0 to 6 days wide depending on the weekday, which is why it survived: on a
        // Monday the two expressions agree and everything looks right.
        val periodDays = ChronoUnit.DAYS.between(startDate, today).toFloat()

        // Adaptive warm-up: seed the EMA from history BEFORE the visible window, so the first
        // plotted point is already on a settled trend instead of being its own baseline.
        val prePeriodPoints = points.filter { it.date < startDate }.sortedBy { it.date }
        val effectiveWarmupStart = if (prePeriodPoints.size >= MIN_WARMUP_SESSIONS) {
            prePeriodPoints.takeLast(MIN_WARMUP_SESSIONS).first().date
        } else {
            val extendedStart = startDate.minusWeeks(26)
            points.filter { it.date >= extendedStart && it.date < startDate }
                .sortedBy { it.date }
                .let { extended ->
                    if (extended.size >= MIN_WARMUP_SESSIONS)
                        extended.takeLast(MIN_WARMUP_SESSIONS).first().date
                    else extended.firstOrNull()?.date ?: startDate.minusWeeks(4)
                }
        }

        var ema: Float? = null
        points.filter { it.date >= effectiveWarmupStart && it.date < startDate }
            .sortedBy { it.date }
            .forEach { point ->
                val previous = ema
                ema = if (previous == null) point.raw1RM
                else ALPHA * point.raw1RM + (1f - ALPHA) * previous
            }

        val scatterX = mutableListOf<Float>()
        val scatterY = mutableListOf<Float>()
        val trendX = mutableListOf<Float>()
        val trendY = mutableListOf<Float>()

        if (isYearly) {
            // Aggregate to whole-month indices so xStep == 1 and the screen's aligned(spacing = 1)
            // yields one tick per month — parity with the Fatigue and Volume charts, which both
            // plot on integer-month x. Holes (a month with no training) skip the dot but NOT the
            // axis tick. Aggregating also resolves the yearly overplot clumps.
            // The right edge is the CURRENT month and must stay identical to StrengthCard.getMaxX.
            val monthCount = ChronoUnit.MONTHS.between(startDate, today.withDayOfMonth(1)).toInt()
            val monthlyPeak = points.filter { it.date >= startDate }
                .groupBy { ChronoUnit.MONTHS.between(startDate, it.date).toInt() }
                .mapValues { (_, monthPoints) -> monthPoints.maxOf { it.raw1RM } }
            var monthlyEma: Float? = ema  // continue smoothing from the warm-up value
            for (month in 0..monthCount) {
                val peak = monthlyPeak[month] ?: continue
                scatterX.add(month.toFloat())
                scatterY.add(peak)
                val previous = monthlyEma
                val updated = if (previous == null) peak else ALPHA * peak + (1f - ALPHA) * previous
                monthlyEma = updated
                trendX.add(month.toFloat())
                trendY.add(updated)
            }
        } else {
            points.filter { it.date >= startDate }.sortedBy { it.date }.forEach { point ->
                val dayIndex = ChronoUnit.DAYS.between(startDate, point.date).toFloat()
                if (dayIndex !in 0f..periodDays) return@forEach
                scatterX.add(dayIndex)
                scatterY.add(point.raw1RM)
                val previous = ema
                val updated = if (previous == null) point.raw1RM
                else ALPHA * point.raw1RM + (1f - ALPHA) * previous
                ema = updated
                trendX.add(dayIndex)
                trendY.add(updated)
            }
        }

        // The same window the scatter was built from, at session granularity. The yearly branch
        // filters on `date >= startDate` alone because its x is a month index with no upper day
        // bound; the weekly branch bounds both ends, exactly as the loop above does.
        val windowSessions = points
            .filter { point ->
                point.date >= startDate && (
                    isYearly ||
                        ChronoUnit.DAYS.between(startDate, point.date).toFloat() in 0f..periodDays
                    )
            }
            .sortedByDescending { it.date }

        // R5: the LARGER of the two, not `actualPR ?: plotted max`. The rep ceiling applies to only
        // one side of this comparison — `getActualPR` takes a measured single or a 2..12-rep set,
        // while the scatter plots every session's best regardless of reps — so for a lift trained
        // above twelve the curve can climb past a PR that is not allowed to follow it. Hip
        // Abduction did: 82.5 x 13 plots at 135.1 while the PR could reach only 123.8, which made
        // `gap = pr - latest` negative and `atPr` (gap <= 0.05) true. The card read "At PR" with
        // the dot sitting visibly above the dashed line — two claims that cannot both hold.
        //
        // Taking the max means the line is "the highest thing on this chart", which is true of
        // what the chart draws, and `gap` can no longer go negative. The owner accepted the price
        // on 2026-08-13: for such a lift this number and the one on Recent PRs are different, each
        // correct inside its own card. The rejected alternative was extra prose on a card that
        // already carries three lines.
        //
        // The fallback for a null PR is unchanged and is now just the degenerate case of the same
        // rule.
        val effectivePR = listOfNotNull(actualPR, scatterY.maxOrNull()?.toDouble())
            .maxOrNull()
            ?.takeIf { it > 0.0 }
        return OneRmTrend(
            scatterX = scatterX,
            scatterY = scatterY,
            trendX = trendX,
            trendY = trendY,
            hasData = scatterY.any { it > 0f },
            historicalPR = effectivePR,
            sessions = windowSessions
        )
    }
}
