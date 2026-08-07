package com.example.mymenuapp.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * Tests for the Form Gap engine: an acute window measured against a chronic one that ends
 * where the acute window begins.
 *
 * The case that matters most is [a sustained drop keeps its depth instead of fading]. The
 * previous EMA implementation folded each dip back into its own baseline, so a lifter who
 * dropped 5% and stayed there watched the reading decay 5.0 → 4.1 → 3.4 → 2.8 → 2.3 and fall
 * under the 3% line while nothing had actually recovered.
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

    /** Sessions every three days — roughly a twice-weekly lift — over a span of day offsets. */
    private fun block(
        fromDay: Long,
        toDay: Long,
        e1rm: Float,
        rpe: Float? = null
    ): List<Session1RMPoint> = generateSequence(fromDay) { it + 3L }
        .takeWhile { it <= toDay }
        .map { point(start.plusDays(it), e1rm, rpe = rpe) }
        .toList()

    /** `count` weekly sessions of identical work — enough for compliance, not for a baseline. */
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
    fun `a lift with no baseline behind it plots nothing at all`() {
        // Four sessions over twelve days: plenty to draw a line from, nothing to compare
        // against. An absent point is honest; a zero would read as "measured, and you're fine".
        val result = FormGapCalculator.compute(
            points = block(0, 9, 100f), startDate = start, periodWeeks = 4
        )

        assertFalse(result.hasData)
    }

    @Test
    fun `a sustained drop keeps its depth instead of fading`() {
        // Twenty sessions at 100, then a drop to 95 that never recovers.
        val history = block(0, 57, 100f)
        val dropped = block(60, 90, 95f)

        val result = FormGapCalculator.compute(
            points = history + dropped, startDate = start, periodWeeks = 16
        )

        // Twelve days into the drop. Acute = the four sessions at 95; chronic = the 42 days
        // ending ten days back, thirteen of them at 100 and one at 95 -> 99.64.
        val twelveDaysIn = result.ys[result.xs.indexOf(72f)]
        assertEquals(4.66f, twelveDaysIn, 0.05f)

        // The point of the rewrite: still clearly above the 3% line. The EMA it replaced read
        // about 2.3% by this stage and had already dropped the lifter below the threshold.
        assertTrue(
            "a 5% drop must still register above the 3% threshold two weeks in",
            twelveDaysIn > 3f
        )
    }

    @Test
    fun `beating the baseline clamps to zero rather than going negative`() {
        val history = block(0, 57, 100f)
        val improved = block(60, 75, 110f)

        val result = FormGapCalculator.compute(
            points = history + improved, startDate = start, periodWeeks = 16
        )

        assertEquals(0f, result.ys[result.xs.indexOf(72f)], 0.001f)
    }

    @Test
    fun `history before the window feeds the baseline without being plotted`() {
        val history = block(0, 57, 100f)
        val dropped = block(60, 90, 95f)
        val windowStart = start.plusDays(60)

        val result = FormGapCalculator.compute(
            points = history + dropped, startDate = windowStart, periodWeeks = 8
        )

        // Nothing before the window is plotted — x is measured from windowStart — but the
        // sessions there are what the plotted points are measured against.
        assertTrue(result.hasData)
        assertTrue("x is relative to the window start", result.xs.all { it >= 0f })
        assertTrue("without the earlier baseline this would be zero", result.ys.any { it > 3f })
    }

    @Test
    fun `a light day without RPE is hidden rather than read as fatigue`() {
        // A 80kg top set against a ~100kg working weight, with no RPE to say it was hard.
        val result = FormGapCalculator.compute(
            points = block(0, 57, 100f) + point(start.plusDays(60), 80f, weight = 80f),
            startDate = start,
            periodWeeks = 16
        )

        assertFalse("the light day must not be plotted", result.xs.contains(60f))
    }

    @Test
    fun `a light day logged as a hard effort is kept`() {
        val result = FormGapCalculator.compute(
            points = block(0, 57, 100f) +
                    point(start.plusDays(60), 80f, weight = 80f, rpe = 7f),
            startDate = start,
            periodWeeks = 16
        )

        // Same session, same weight — the RPE is the only difference, and it makes the dip real.
        assertTrue("the hard light day must be plotted", result.xs.contains(60f))
        assertTrue(result.ys[result.xs.indexOf(60f)] > 0f)
    }

    @Test
    fun `compliance looks at the trailing sessions, not the whole window`() {
        // Judged over the whole window this would be 67%; over the trailing eight it is 100%.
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
    fun `compliance is measured even when there is no baseline to plot against`() {
        // Whether RPE is being logged is a fact about recent training; it does not stop being
        // true for sessions too early in the history to have a baseline behind them.
        val result = FormGapCalculator.compute(
            points = steadySessions(4, rpe = 8f), startDate = start, periodWeeks = 8
        )

        assertFalse(result.hasData)
        assertEquals(100, result.rpeCompliancePercent)
    }

    @Test
    fun `yearly view takes each month's mean, not its worst session`() {
        val yearStart = LocalDate.of(2025, 1, 1)
        // Baseline through February, then an uneven March: some sessions down, some fine.
        val baseline = generateSequence(LocalDate.of(2024, 11, 1)) { it.plusDays(3) }
            .takeWhile { it < LocalDate.of(2025, 3, 1) }
            .map { point(it, 100f) }
            .toList()
        val march = listOf(
            point(LocalDate.of(2025, 3, 4), 90f),
            point(LocalDate.of(2025, 3, 10), 100f),
            point(LocalDate.of(2025, 3, 18), 92f),
            point(LocalDate.of(2025, 3, 26), 100f)
        )
        val points = baseline + march

        val perSession = FormGapCalculator.compute(
            points = points,
            startDate = LocalDate.of(2025, 3, 1),
            periodWeeks = 5,
            today = LocalDate.of(2025, 3, 31)
        )
        val yearly = FormGapCalculator.compute(
            points = points,
            startDate = yearStart,
            periodWeeks = 52,
            today = LocalDate.of(2025, 3, 31)
        )

        val marchValue = yearly.ys[yearly.xs.indexOf(2f)]
        assertEquals(
            "March must be the mean of its sessions",
            perSession.ys.average().toFloat(), marchValue, 0.01f
        )
        assertTrue(
            "and strictly below the worst one, or it is still a max in disguise",
            marchValue < perSession.ys.max()
        )
    }
}
