package com.example.mymenuapp.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** B9 — whole-body RPE adherence, scored against the target the set was programmed at. */
class RpeAdherenceCalculatorTest {

    // ── compute ─────────────────────────────────────────────────────────────

    @Test
    fun `only rated sets sit in the denominator`() {
        // A lifter who logs RPE on half their sets and hits target on every one of them is 100%
        // adherent with 50% coverage — not 50% adherent.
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
    fun `on target uses the same band as the analytics report`() {
        // 0.2 off is inside AnalyticsCalculator.RPE_ON_PLAN_BAND (0.25); 0.5 off is outside.
        val inside = RpeAdherenceCalculator.compute(listOf(8.2f to 8f))!!
        val outside = RpeAdherenceCalculator.compute(listOf(8.5f to 8f))!!

        assertEquals(100, inside.percent)
        assertEquals(0, outside.percent)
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

    // ── the target rule the samples are built with ──────────────────────────

    private val backoffStrategy = ProgressionStrategy.RpeAuto(
        targetReps = 5, targetRpe = 9f, backoffPercentage = 0.85f,
        backoffSetCount = 2, smallestIncrementKg = 2.5f
    )

    @Test
    fun `a back-off is scored against the back-off RPE, not the top set's`() {
        // A lifter who does 9.0 on the top set and 7.0 on both programmed back-offs followed the
        // plan exactly; against the top set's target they would read two points under plan.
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
        // A top set programmed at RPE 8 gives back-offs at 6 by raw arithmetic; the floor has to
        // survive going through targetRpeForSet.
        assertEquals(
            HardSetConstants.RPE_THRESHOLD,
            ProgressionEngine.targetRpeForSet(backoffStrategy, 8f, 2),
            0.001f
        )
    }
}
