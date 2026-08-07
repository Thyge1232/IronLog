package com.example.mymenuapp.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * Characterisation tests for the Form Gap engine, extracted from `AnalyticsViewModel`.
 *
 * This is the arithmetic that decides whether a lifter is told they are fatigued, so the cases
 * below pin the behaviour that is easy to break silently: the light-day filter, the trailing
 * compliance window, and the clamp that keeps an above-trend session from reading as a dip.
 */
class FormGapCalculatorTest {

    private val start: LocalDate = LocalDate.of(2025, 6, 2) // a Monday

    private fun point(
        date: LocalDate,
        e1rm: Float,
        weight: Float = 100f,
        rpe: Float? = null
    ) = Session1RMPoint(
        date = date,
        raw1RM = e1rm,
        topWeight = weight,
        hasRpe = rpe != null,
        topRpe = rpe
    )

    /** `count` weekly sessions of identical, unremarkable work — a flat baseline to perturb. */
    private fun steadySessions(count: Int, rpe: Float? = null) =
        (0 until count).map { point(start.plusWeeks(it.toLong()), 100f, rpe = rpe) }

    @Test
    fun `no sessions yields no data and no compliance figure`() {
        val result = FormGapCalculator.compute(
            points = emptyList(), startDate = start, periodWeeks = 4
        )

        assertFalse(result.hasData)
        assertTrue(result.ys.isEmpty())
        assertNull(result.rpeCompliancePercent)
        // Nothing measured is not the same as measured-and-untrustworthy.
        assertTrue(result.reliable)
    }

    @Test
    fun `first session has no gap because there is no trend to fall below yet`() {
        val result = FormGapCalculator.compute(
            points = listOf(point(start, 100f)), startDate = start, periodWeeks = 4
        )

        assertEquals(listOf(0f), result.ys)
    }

    @Test
    fun `a drop below the trend becomes a positive gap`() {
        val result = FormGapCalculator.compute(
            points = listOf(
                point(start, 100f),
                point(start.plusWeeks(1), 100f),
                point(start.plusWeeks(2), 90f)
            ),
            startDate = start,
            periodWeeks = 4
        )

        assertEquals(3, result.ys.size)
        assertEquals(0f, result.ys[0], 0.001f)
        assertEquals(0f, result.ys[1], 0.001f)
        // Trend still sits at 100, so 90 is a 10% shortfall.
        assertEquals(10f, result.ys[2], 0.01f)
    }

    @Test
    fun `beating the trend clamps to zero rather than going negative`() {
        val result = FormGapCalculator.compute(
            points = listOf(point(start, 100f), point(start.plusWeeks(1), 110f)),
            startDate = start,
            periodWeeks = 4
        )

        assertEquals(0f, result.ys[1], 0.001f)
    }

    @Test
    fun `a light day without RPE is hidden rather than read as fatigue`() {
        // Four sessions establish a ~100kg working weight; the fifth at 80kg is under the 85%
        // line. With no RPE there is no way to tell deload from technique work, so it is dropped.
        val result = FormGapCalculator.compute(
            points = steadySessions(4) + point(start.plusWeeks(4), 80f, weight = 80f),
            startDate = start,
            periodWeeks = 8
        )

        assertEquals(4, result.ys.size)
    }

    @Test
    fun `a light day logged as a hard effort is kept`() {
        val result = FormGapCalculator.compute(
            points = steadySessions(4) +
                    point(start.plusWeeks(4), 80f, weight = 80f, rpe = 7f),
            startDate = start,
            periodWeeks = 8
        )

        // Same session, same weight — the RPE is the only difference, and it makes the dip real.
        assertEquals(5, result.ys.size)
        assertTrue("a hard light day should register a gap", result.ys.last() > 0f)
    }

    @Test
    fun `compliance looks at the trailing sessions, not the whole window`() {
        // Four RPE-less sessions of history followed by eight RPE-logged ones. Judged over the
        // whole window this would be 67% and drifting; judged over the trailing eight it is 100%.
        // The distinction is why a lifter who starts logging RPE is not punished for their past.
        val history = (0 until 4).map { point(start.plusWeeks(it.toLong()), 100f) }
        val recent = (4 until 12).map { point(start.plusWeeks(it.toLong()), 100f, rpe = 8f) }

        val result = FormGapCalculator.compute(
            points = history + recent, startDate = start, periodWeeks = 16
        )

        assertEquals(100, result.rpeCompliancePercent)
        assertTrue(result.reliable)
    }

    @Test
    fun `compliance at the threshold still counts as reliable`() {
        val withRpe = (0 until 4).map { point(start.plusWeeks(it.toLong()), 100f, rpe = 8f) }
        val without = (4 until 8).map { point(start.plusWeeks(it.toLong()), 100f) }

        val result = FormGapCalculator.compute(
            points = withRpe + without, startDate = start, periodWeeks = 12
        )

        assertEquals(50, result.rpeCompliancePercent)
        assertTrue(result.reliable)
    }

    @Test
    fun `mostly RPE-less trailing sessions are flagged unreliable`() {
        val without = (0 until 5).map { point(start.plusWeeks(it.toLong()), 100f) }
        val withRpe = (5 until 8).map { point(start.plusWeeks(it.toLong()), 100f, rpe = 8f) }

        val result = FormGapCalculator.compute(
            points = without + withRpe, startDate = start, periodWeeks = 12
        )

        assertEquals(37, result.rpeCompliancePercent)
        assertFalse(result.reliable)
    }

    @Test
    fun `yearly view keeps the worst session of each month`() {
        val yearStart = LocalDate.of(2025, 1, 1)

        val result = FormGapCalculator.compute(
            points = listOf(
                point(LocalDate.of(2025, 1, 10), 100f),
                point(LocalDate.of(2025, 1, 20), 90f),  // January's worst
                point(LocalDate.of(2025, 3, 10), 95f)   // nothing in February
            ),
            startDate = yearStart,
            periodWeeks = 52,
            today = LocalDate.of(2025, 12, 15)
        )

        assertEquals(listOf(0f, 2f), result.xs)
        assertEquals(2, result.ys.size)
        assertEquals(10f, result.ys[0], 0.01f)
        // Trend has decayed to 98.2 by March, so 95 is a 3.26% shortfall.
        assertEquals(3.26f, result.ys[1], 0.01f)
    }

    @Test
    fun `sessions before the window seed the trend without being plotted`() {
        val result = FormGapCalculator.compute(
            points = listOf(
                point(start.minusWeeks(2), 100f),
                point(start.minusWeeks(1), 100f),
                point(start, 90f)
            ),
            startDate = start,
            periodWeeks = 4
        )

        // Only the in-window session is plotted, but it is measured against the trend the two
        // earlier ones built — a first point with no history would have read as a flat zero.
        assertEquals(1, result.ys.size)
        assertEquals(10f, result.ys[0], 0.01f)
    }
}
