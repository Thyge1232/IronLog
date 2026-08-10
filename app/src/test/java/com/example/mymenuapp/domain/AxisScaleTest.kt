package com.example.mymenuapp.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AxisScaleTest {

    /** How many labels a step placer will put in a range, endpoints included. */
    private fun labelCount(range: ClosedFloatingPointRange<Double>, step: Double): Int =
        Math.floor((range.endInclusive - range.start) / step + 1e-9).toInt() + 1

    // ── the reported symptom ────────────────────────────────────────────────

    @Test
    fun `a flat series still gets a range with height`() {
        // One session in the period, or several at the same e1RM: min == max. The old percentage
        // padding was 15% and 25% OF ZERO, so the range collapsed and the axis had one label.
        val step = AxisScale.niceKgStep(span = 0.0)
        val range = AxisScale.snapRange(min = 140.0, max = 140.0, step = step, floorAtZero = true)

        assertTrue("range must have height", range.endInclusive > range.start)
        assertTrue("needs at least three labels", labelCount(range, step) >= 3)
    }

    @Test
    fun `a single kilo of movement is not squeezed into one label`() {
        val step = AxisScale.niceKgStep(span = 1.0)
        val range = AxisScale.snapRange(139.0, 140.0, step, floorAtZero = true)

        assertTrue(labelCount(range, step) >= 3)
    }

    // ── labels stay whole kilos ─────────────────────────────────────────────

    @Test
    fun `every kg step is a whole number so no label is rounded into a neighbour`() {
        // The axis prints no decimals. A 2.5 step would render 137.5 and 142.5 as 138 and 143 —
        // evenly spaced on screen, unevenly spaced as numbers.
        val spans = listOf(0.0, 0.4, 1.0, 3.0, 7.5, 12.0, 40.0, 95.0, 260.0, 800.0)
        spans.forEach { span ->
            val step = AxisScale.niceKgStep(span)
            assertEquals(
                "step for span $span must be a whole number of kg",
                step, Math.floor(step), 0.0
            )
            assertTrue("step for span $span must be positive", step > 0.0)
        }
    }

    @Test
    fun `a snapped range starts and ends on a multiple of the step`() {
        val step = AxisScale.niceKgStep(span = 40.0)
        val range = AxisScale.snapRange(102.3, 141.8, step, floorAtZero = true)

        assertEquals(0.0, range.start % step, 1e-9)
        assertEquals(0.0, range.endInclusive % step, 1e-9)
    }

    @Test
    fun `the step grows with the span so a wide axis does not crowd`() {
        val narrow = AxisScale.niceKgStep(span = 5.0)
        val wide = AxisScale.niceKgStep(span = 200.0)

        assertTrue("wide span must use a coarser step", wide > narrow)
        // Roughly four gaps either way — the axis reads the same at both magnitudes, which is the
        // consistency this pass was about.
        assertTrue(labelCount(AxisScale.snapRange(100.0, 105.0, narrow), narrow) in 3..9)
        assertTrue(labelCount(AxisScale.snapRange(100.0, 300.0, wide), wide) in 3..9)
    }

    // ── the series that cannot go negative ──────────────────────────────────

    @Test
    fun `floorAtZero does not reserve plot area below the baseline`() {
        val step = AxisScale.niceKgStep(span = 20.0)
        val range = AxisScale.snapRange(2.0, 22.0, step, floorAtZero = true)

        assertTrue("must not dip below zero", range.start >= 0.0)
    }

    // ── volume ──────────────────────────────────────────────────────────────

    @Test
    fun `volume steps stay coarse enough to survive one-decimal tonnes`() {
        // Labels are formatted as "%.1ft", so a step under 100 kg would print two identical
        // labels in a row.
        listOf(4_000.0, 12_500.0, 31_000.0, 88_000.0, 250_000.0).forEach { max ->
            assertTrue(
                "step for $max kg must be at least 0.1t",
                AxisScale.niceVolumeStep(max) >= 100.0
            )
        }
    }

    @Test
    fun `an empty volume period still produces a usable step`() {
        assertTrue(AxisScale.niceVolumeStep(0.0) > 0.0)
        assertTrue(AxisScale.niceVolumeStep(-1.0) > 0.0)
    }

    // ── nothing degenerate gets through ─────────────────────────────────────

    @Test
    fun `non-finite input does not produce a non-finite step`() {
        assertTrue(AxisScale.niceKgStep(Double.NaN).isFinite())
        assertTrue(AxisScale.niceKgStep(Double.POSITIVE_INFINITY).isFinite())
        assertTrue(AxisScale.niceVolumeStep(Double.NaN).isFinite())
    }

    @Test
    fun `a zero step is handed back untouched rather than dividing by it`() {
        val range = AxisScale.snapRange(10.0, 20.0, step = 0.0)
        assertEquals(10.0, range.start, 0.0)
        assertEquals(20.0, range.endInclusive, 0.0)
    }
}
