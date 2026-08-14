package com.example.mymenuapp.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** One weigh-in. Bodyweight is captured with a session, so the date is a session day. */
data class BodyweightReading(val date: LocalDate, val kg: Float)

/** A run of plotted points with no break in it. Vico cannot draw a hole inside one series. */
data class TrendSegment(val x: List<Float>, val y: List<Float>)

data class RelativeStrengthTrend(
    /** Measured weigh-ins, drawn as dots. */
    val weighInX: List<Float> = emptyList(),
    val weighInY: List<Float> = emptyList(),
    /** The kg line. Between two weigh-ins it is interpolation; it breaks over a long gap. */
    val bodyweightSegments: List<TrendSegment> = emptyList(),
    /** e1RM / bodyweight, split on the same breaks as the kg line. */
    val ratioSegments: List<TrendSegment> = emptyList(),
    /**
     * True only when BOTH layers have something to draw.
     *
     * One flag, not two, because the card and the ViewModel must agree: the card skips the chart
     * host on false, and the ViewModel skips the Vico transaction on false. Vico throws
     * `IllegalArgumentException: At least one series should be added` from its own coroutine if a
     * layer's partial is empty, and that killed the app on device 2026-08-14.
     */
    val hasData: Boolean = false,
    val latestRatio: Float? = null,
    /** False when the latest ratio rests on an interpolated weight. Gates the headline number. */
    val latestRatioMeasured: Boolean = false,
    /** The weight [latestRatio] was divided by — not the last weigh-in, which can be a later day. */
    val latestBodyweight: Float? = null,
    val kgRange: Pair<Float, Float>? = null,
    val ratioRange: Pair<Float, Float>? = null
) {
    /**
     * A2: a single ratio point draws nothing — a one-point line has no extent. Below two points
     * the card drops the ratio layer, its axis and its legend entry, and the ViewModel drops the
     * matching series, rather than showing an axis for an invisible curve.
     */
    val hasRatioLine: Boolean
        get() = ratioSegments.sumOf { it.x.size } >= 2
}

/**
 * Bodyweight and relative strength in one x-space, for one lift.
 *
 * Three rules make the interpolation compatible with a codebase that otherwise refuses to invent
 * datapoints (`PrEvent.bodyweightMultiple` returns null rather than 1.0, `FormGapCalculator`
 * plots nothing without a baseline):
 *
 * 1. Only BETWEEN two weigh-ins. Never past the last one — after it there is no bound on drift.
 * 2. A gap wider than [MAX_GAP_DAYS] is not filled, and the line breaks there.
 * 3. Measured and filled stay distinguishable: weigh-ins are dots, the fill is line only.
 *
 * `today` is a parameter for the same reason as in [OneRmTrendCalculator]: the yearly branch
 * measures against the current month and a test cannot pin `LocalDate.now()`.
 */
object RelativeStrengthCalculator {

    /** Owner's number. Longer holes are left empty rather than guessed across. */
    const val MAX_GAP_DAYS = 21L

    private data class Anchor(val x: Float, val kg: Float, val date: LocalDate)
    private data class RatioPoint(
        val x: Float,
        val value: Float,
        val kg: Float,
        val measured: Boolean
    )
    private data class Weight(val kg: Float, val measured: Boolean)

    fun compute(
        points: List<Session1RMPoint>,
        weighIns: List<BodyweightReading>,
        startDate: LocalDate,
        periodWeeks: Int,
        today: LocalDate = LocalDate.now(),
        maxGapDays: Long = MAX_GAP_DAYS
    ): RelativeStrengthTrend {
        val isYearly = periodWeeks >= 52

        // Same right edge as StrengthCard's range provider, or points fall outside the plot.
        val maxX = if (isYearly) {
            ChronoUnit.MONTHS.between(startDate, today.withDayOfMonth(1)).toFloat()
        } else {
            ChronoUnit.DAYS.between(startDate, today).toFloat()
        }

        fun xOf(date: LocalDate): Float =
            if (isYearly) ChronoUnit.MONTHS.between(startDate, date).toFloat()
            else ChronoUnit.DAYS.between(startDate, date).toFloat()

        fun inWindow(date: LocalDate): Boolean = xOf(date) in 0f..maxX

        // One reading per day. Two sessions on one day are two weigh-ins of the same body.
        val measured = weighIns
            .filter { it.kg > 0f }
            .groupBy { it.date }
            .map { (date, readings) ->
                BodyweightReading(date, readings.map { it.kg }.average().toFloat())
            }
            .sortedBy { it.date }
        if (measured.isEmpty()) return RelativeStrengthTrend()

        fun weightOn(date: LocalDate): Weight? {
            measured.firstOrNull { it.date == date }?.let { return Weight(it.kg, true) }
            val before = measured.lastOrNull { it.date < date } ?: return null
            val after = measured.firstOrNull { it.date > date } ?: return null
            val span = ChronoUnit.DAYS.between(before.date, after.date)
            if (span <= 0L || span > maxGapDays) return null
            val t = ChronoUnit.DAYS.between(before.date, date).toFloat() / span.toFloat()
            return Weight(before.kg + (after.kg - before.kg) * t, false)
        }

        // The window, plus one reading on each side so a session near the edge can still be
        // interpolated and the line reaches the frame instead of stopping short of it.
        val windowMeasured = measured.filter { inWindow(it.date) }
        val context = buildList {
            measured.lastOrNull { xOf(it.date) < 0f }?.let { add(it) }
            addAll(windowMeasured)
            measured.firstOrNull { xOf(it.date) > maxX }?.let { add(it) }
        }
        if (context.isEmpty()) return RelativeStrengthTrend()

        // Yearly plots a month index, so a month's readings collapse to their mean.
        val anchors: List<Anchor> = if (isYearly) {
            context.groupBy { xOf(it.date) }
                .map { (x, readings) ->
                    Anchor(x, readings.map { it.kg }.average().toFloat(), readings.first().date)
                }
                .sortedBy { it.x }
        } else {
            context.map { Anchor(xOf(it.date), it.kg, it.date) }
        }

        fun breaksBefore(previous: Anchor, current: Anchor): Boolean =
            if (isYearly) current.x - previous.x > 1f
            else ChronoUnit.DAYS.between(previous.date, current.date) > maxGapDays

        val runs = mutableListOf<MutableList<Anchor>>()
        anchors.forEach { anchor ->
            val open = runs.lastOrNull()
            if (open == null || breaksBefore(open.last(), anchor)) runs.add(mutableListOf(anchor))
            else open.add(anchor)
        }

        val sessionRatios = points
            .filter { inWindow(it.date) && it.raw1RM > 0f }
            .sortedBy { it.date }
            .mapNotNull { point ->
                val weight = weightOn(point.date) ?: return@mapNotNull null
                RatioPoint(
                    xOf(point.date), point.raw1RM / weight.kg, weight.kg, weight.measured
                )
            }

        // Yearly keeps the month's best ratio, matching StrengthCard's monthly peak.
        val ratioPoints = if (isYearly) {
            sessionRatios.groupBy { it.x }
                .map { (_, monthPoints) -> monthPoints.maxBy { it.value } }
                .sortedBy { it.x }
        } else {
            sessionRatios
        }

        val bodyweightSegments = mutableListOf<TrendSegment>()
        val ratioSegments = mutableListOf<TrendSegment>()
        runs.forEach { run ->
            val span = run.first().x..run.last().x
            if (run.size > 1) {
                bodyweightSegments.add(TrendSegment(run.map { it.x }, run.map { it.kg }))
            }
            val inRun = ratioPoints.filter { it.x in span }
            if (inRun.isNotEmpty()) {
                ratioSegments.add(TrendSegment(inRun.map { it.x }, inRun.map { it.value }))
            }
        }

        val visible = anchors.filter { it.x in 0f..maxX }
        val latest = ratioPoints.lastOrNull()
        val ratioValues = ratioPoints.map { it.value }

        return RelativeStrengthTrend(
            weighInX = visible.map { it.x },
            weighInY = visible.map { it.kg },
            bodyweightSegments = bodyweightSegments,
            ratioSegments = ratioSegments,
            hasData = ratioSegments.isNotEmpty() &&
                (visible.isNotEmpty() || bodyweightSegments.isNotEmpty()),
            latestRatio = latest?.value,
            latestRatioMeasured = latest?.measured ?: false,
            latestBodyweight = latest?.kg,
            kgRange = visible.takeIf { it.isNotEmpty() }
                ?.let { it.minOf { a -> a.kg } to it.maxOf { a -> a.kg } },
            ratioRange = ratioValues.takeIf { it.isNotEmpty() }
                ?.let { it.min() to it.max() }
        )
    }
}
