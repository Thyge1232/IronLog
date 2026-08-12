package com.example.mymenuapp.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

/**
 * B9 — whole-body RPE adherence on the analytics screen.
 *
 * The arithmetic came from `AiReportEngine.computeRpeAdherence`, which called itself the SSOT for
 * this figure while both of its callers built their samples differently from
 * `AnalyticsCalculator`. Sharing the arithmetic shared nothing that mattered; the disagreement was
 * entirely in the pairs. [RpeAdherenceCalculator.trend] and
 * [ProgressionEngine.targetRpeForSet] are the two halves that were missing.
 */
class RpeAdherenceCalculatorTest {

    private val start = LocalDate.of(2026, 8, 3)
    private val today = LocalDate.of(2026, 8, 30)

    private fun sample(dayOffset: Long, actual: Float?, target: Float = 8f) =
        RpeSample(start.plusDays(dayOffset), actual, target)

    // ── compute ─────────────────────────────────────────────────────────────

    @Test
    fun `only rated sets sit in the denominator`() {
        // A lifter who logs RPE on half their sets and hits target on every one of them is 100%
        // adherent with 50% coverage — not 50% adherent. The prompt used to report the second,
        // which told a language model that partial logging was poor execution.
        val result = RpeAdherenceCalculator.compute(
            listOf(8f to 8f, 8f to 8f, null to 8f, null to 8f)
        )!!

        assertEquals(100, result.percent)
        assertEquals(2, result.rated)
        assertEquals(4, result.total)
    }

    @Test
    fun `no sets at all is null, not zero percent`() {
        assertNull(RpeAdherenceCalculator.compute(emptyList()))
    }

    @Test
    fun `sets logged without any RPE report zero rated rather than zero adherence`() {
        val result = RpeAdherenceCalculator.compute(listOf(null to 8f, null to 8f))!!

        assertEquals(0, result.rated)
        assertEquals(2, result.total)
        assertNull("nothing to average", result.avgDeviation)
    }

    @Test
    fun `the average deviation keeps its sign`() {
        // Overshooting by one and undershooting by one is not the same as hitting target twice,
        // and an unsigned average would report both as 0.0.
        val over = RpeAdherenceCalculator.compute(listOf(9f to 8f, 9f to 8f))!!
        val mixed = RpeAdherenceCalculator.compute(listOf(9f to 8f, 7f to 8f))!!

        assertEquals(1.0f, over.avgDeviation!!, 0.001f)
        assertEquals(0.0f, mixed.avgDeviation!!, 0.001f)
        assertEquals("neither hit target", 0, mixed.percent)
    }

    // ── trend ───────────────────────────────────────────────────────────────

    @Test
    fun `the previous window is the same length again, immediately before`() {
        // 28 days between start and today inclusive of both ends -> the previous window is the
        // 28 days before start. The day before `start` belongs to the previous window; `start`
        // itself belongs to the current one.
        val samples = listOf(
            RpeSample(start, 8f, 8f),
            RpeSample(start.minusDays(1), 9f, 8f)
        )

        val trend = RpeAdherenceCalculator.trend(samples, start, today)

        assertEquals(1, trend.current!!.rated)
        assertEquals(100, trend.current!!.percent)
        assertEquals(1, trend.previous!!.rated)
        assertEquals(0, trend.previous!!.percent)
    }

    @Test
    fun `a set older than both windows counts in neither`() {
        val trend = RpeAdherenceCalculator.trend(
            samples = listOf(
                RpeSample(start, 8f, 8f),
                RpeSample(start.minusYears(1), 8f, 8f)
            ),
            currentStart = start,
            today = today
        )

        assertEquals(1, trend.current!!.total)
        assertNull("nothing in the previous window", trend.previous)
    }

    @Test
    fun `a set after today counts in neither`() {
        // The fetch is bounded at today, but a future-dated planned session that got marked
        // complete would otherwise land in the current window and move the figure.
        val trend = RpeAdherenceCalculator.trend(
            samples = listOf(sample(0, 8f), RpeSample(today.plusDays(3), 5f, 8f)),
            currentStart = start,
            today = today
        )

        assertEquals(1, trend.current!!.total)
        assertEquals(100, trend.current!!.percent)
    }

    @Test
    fun `the delta is null when there is no previous window to compare against`() {
        // "+0 pp" reads as "unchanged" when it means "cannot be known" — the same trap
        // AnalyticsKpiData.hasPreviousBaseline exists to stop the KPI tiles falling into.
        val trend = RpeAdherenceCalculator.trend(
            samples = listOf(sample(0, 8f)),
            currentStart = start,
            today = today
        )

        assertNull(trend.deltaPercentagePoints)
    }

    @Test
    fun `the delta is null when the previous window held sets but none were rated`() {
        val trend = RpeAdherenceCalculator.trend(
            samples = listOf(
                RpeSample(start, 8f, 8f),
                RpeSample(start.minusDays(2), null, 8f)
            ),
            currentStart = start,
            today = today
        )

        assertEquals(1, trend.previous!!.total)
        assertEquals(0, trend.previous!!.rated)
        assertNull(trend.deltaPercentagePoints)
    }

    @Test
    fun `the delta is in percentage points and signed`() {
        val trend = RpeAdherenceCalculator.trend(
            samples = listOf(
                RpeSample(start, 8f, 8f),
                RpeSample(start.plusDays(1), 8f, 8f),
                RpeSample(start.minusDays(1), 8f, 8f),
                RpeSample(start.minusDays(2), 9f, 8f)
            ),
            currentStart = start,
            today = today
        )

        assertEquals(100, trend.current!!.percent)
        assertEquals(50, trend.previous!!.percent)
        assertEquals(50, trend.deltaPercentagePoints)
    }

    // ── the target rule the samples are built with ──────────────────────────

    private val backoffStrategy = ProgressionStrategy.RpeAuto(
        targetReps = 5, targetRpe = 9f, backoffPercentage = 0.85f,
        backoffSetCount = 2, smallestIncrementKg = 2.5f
    )

    @Test
    fun `a back-off is scored against the back-off RPE, not the top set's`() {
        // The bug this whole change is about. A lifter who does 9.0 on the top set and 7.0 on
        // both programmed back-offs followed the plan exactly. Against the top set's target of 9
        // the two back-offs read as two full RPE points under plan — and the AI export reported
        // that as poor execution, in the document a language model reads as fact.
        val target = { setNumber: Int ->
            ProgressionEngine.targetRpeForSet(backoffStrategy, 9f, setNumber)
        }

        val perfect = RpeAdherenceCalculator.compute(
            listOf(9f to target(1), 7f to target(2), 7f to target(3))
        )!!

        assertEquals(100, perfect.percent)
        assertEquals(0.0f, perfect.avgDeviation!!, 0.001f)
    }

    @Test
    fun `a straight-sets slot scores every set against the same target`() {
        val straight = ProgressionStrategy.RpeAuto(
            targetReps = 10, targetRpe = 8f, backoffPercentage = 0f,
            backoffSetCount = 0, smallestIncrementKg = 2.5f
        )

        assertEquals(8f, ProgressionEngine.targetRpeForSet(straight, 8f, 1), 0.001f)
        assertEquals(8f, ProgressionEngine.targetRpeForSet(straight, 8f, 3), 0.001f)
    }

    @Test
    fun `a null strategy cannot produce back-offs and takes the plain target`() {
        assertEquals(8f, ProgressionEngine.targetRpeForSet(null, 8f, 4), 0.001f)
    }

    @Test
    fun `the back-off target is floored at the hard-set threshold`() {
        // A top set programmed at RPE 8 gives back-offs at 6 by the raw arithmetic, which is
        // below the threshold at which a set counts as work at all. ProgressionEngine.backoffRpe
        // floors it; the floor has to survive going through targetRpeForSet.
        assertEquals(
            HardSetConstants.RPE_THRESHOLD,
            ProgressionEngine.targetRpeForSet(backoffStrategy, 8f, 2),
            0.001f
        )
    }
}
