package com.example.mymenuapp.domain

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

/**
 * Chosen label steps for the analytics y-axes.
 *
 * This lives in domain rather than beside the charts for the same reason the three trend
 * calculators do: a step the screen computes privately can only be checked by looking at a
 * screenshot, and an axis whose labels are subtly wrong looks exactly like one that is right.
 *
 * The rule the whole file exists to enforce: **the range provider and the item placer must derive
 * the step from the same call.** When they disagree, Vico subdivides a range the placer was not
 * told about and the labels stop landing on round numbers — which is how the Form Gap axis once
 * produced evenly spaced gridlines reading 0\1\2\4\5\7.
 */
object AxisScale {

    /** Steps that keep a label readable. No 2.5 — see [niceKgStep]. */
    private val INTEGER_LADDER = listOf(1.0, 2.0, 5.0, 10.0)

    /** Volume tolerates 2.5 because it is formatted to one decimal in tonnes. */
    private val VOLUME_LADDER = listOf(1.0, 2.0, 2.5, 5.0, 10.0)

    /** Roughly how many gaps to aim for between the bottom and top label. */
    private const val TARGET_GAPS = 4.0

    private fun ladderStep(target: Double, ladder: List<Double>): Double {
        if (!target.isFinite() || target <= 0.0) return ladder.first()
        val pow = 10.0.pow(floor(log10(target)))
        return (ladder.firstOrNull { it * pow >= target } ?: 10.0) * pow
    }

    /**
     * Label step in kilos for the e1RM axis.
     *
     * Deliberately restricted to steps that are whole numbers at every magnitude: the axis is
     * formatted with no decimals, so a 2.5 step would render 137.5 and 142.5 as "138 kg" and
     * "143 kg" — labels that are evenly spaced on screen but two apart in one gap and three in the
     * next. 2.5 kg is a real plate, but it is not a readable axis.
     *
     * A span of zero is not a degenerate input to guard against, it is the ordinary case: one
     * session in the period, or several at the same estimated 1RM, and the trend and PR lines all
     * sitting on that one value. It returns the smallest step so the caller still gets a range with
     * height, which is the whole reason this function is consulted before the range is built.
     */
    fun niceKgStep(span: Double): Double {
        if (!span.isFinite() || span <= 0.0) return 1.0
        // Floored at a whole kilo. A span of 0.4 kg asks for a 0.1 step, and the axis prints no
        // decimals — five gridlines would all have read "140 kg". Below four kilos of movement the
        // honest axis is a coarse one, not a precise one that cannot be displayed.
        return ladderStep(span / TARGET_GAPS, INTEGER_LADDER).coerceAtLeast(1.0)
    }

    /**
     * Label step for the relative-strength axis, which is a multiple of bodyweight.
     *
     * Floored at 0.05 because the axis prints two decimals: a finer step would put two labels on
     * the same rendered number, the same failure [niceKgStep] is floored at a whole kilo to avoid.
     */
    fun niceRatioStep(span: Double): Double {
        if (!span.isFinite() || span <= 0.0) return 0.05
        return ladderStep(span / TARGET_GAPS, INTEGER_LADDER).coerceAtLeast(0.05)
    }

    /** Label step in kilos for the weekly-tonnage axis, which is displayed in tonnes. */
    fun niceVolumeStep(max: Double): Double {
        if (!max.isFinite() || max <= 0.0) return 1000.0
        return ladderStep(max * 1.15 / 6.0, VOLUME_LADDER)
    }

    /**
     * The plotted window for a series, snapped outwards to whole multiples of [step].
     *
     * One step of padding on each side rather than a percentage of the span. The e1RM axis used
     * 15% below and 25% above, which is zero padding on both sides when the span is zero — the
     * range collapsed to a single value and the axis could only ever place one label. Padding
     * measured in steps cannot vanish, so the axis always has at least three labels.
     *
     * [floorAtZero] for series that cannot go negative, so a low first bar does not buy headroom
     * below the baseline that nothing can ever occupy.
     */
    fun snapRange(
        min: Double,
        max: Double,
        step: Double,
        floorAtZero: Boolean = false,
    ): ClosedFloatingPointRange<Double> {
        if (step <= 0.0 || !step.isFinite()) return min..max
        val lo = (floor(min / step) - 1) * step
        val hi = (ceil(max / step) + 1) * step
        val bottom = if (floorAtZero) lo.coerceAtLeast(0.0) else lo
        // A range with no height still has to be plottable, whatever the inputs did.
        return if (abs(hi - bottom) < step) bottom..(bottom + step) else bottom..hi
    }
}
