package com.example.mymenuapp.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OneRMCalculatorTest {

    @Test
    fun `non-positive weight or reps yields zero`() {
        assertEquals(0.0, OneRMCalculator.estimate1RM(weight = 0.0, reps = 5), 0.0)
        assertEquals(0.0, OneRMCalculator.estimate1RM(weight = -10.0, reps = 5), 0.0)
        assertEquals(0.0, OneRMCalculator.estimate1RM(weight = 100.0, reps = 0), 0.0)
    }

    @Test
    fun `a single without RPE runs the RPE-8 formula instead of returning the weight`() {
        // 94.44 / (1.0278 - 0.0278 * 3) == 100.0; only an explicit RPE 10 single is the weight.
        val result = OneRMCalculator.estimate1RM(weight = 94.44, reps = 1, rpe = null)
        assertEquals(100.0, result, 0.001)
    }

    @Test
    fun `a single at RPE 10 returns the weight unchanged`() {
        assertEquals(140.0, OneRMCalculator.estimate1RM(weight = 140.0, reps = 1, rpe = 10f), 0.0)
    }

    @Test
    fun `a submaximal single still runs through the Brzycki formula`() {
        // RPE 9 single: rpeAdjustment=1, effectiveReps=2, denom=1.0278-0.0556=0.9722.
        // 97.22 / 0.9722 == 100.0 exactly, so this also implicitly checks the formula
        // constants haven't drifted.
        val result = OneRMCalculator.estimate1RM(weight = 97.22, reps = 1, rpe = 9f)
        assertEquals(100.0, result, 0.001)
    }

    @Test
    fun `a hard set without RPE estimates the same e1RM as RPE 8`() {
        // R1-DATA-06: a missing RPE is a working set at 8.0 in HardSetConstants, so five reps are
        // 7 effective reps here too: 83.32 / (1.0278 - 0.0278 * 7) == 100.0.
        val withoutRpe = OneRMCalculator.estimate1RM(weight = 83.32, reps = 5, rpe = null)
        val atRpe8 = OneRMCalculator.estimate1RM(weight = 83.32, reps = 5, rpe = 8f)

        assertTrue(HardSetConstants.isHardSet(rpe = null))
        assertEquals(atRpe8, withoutRpe, 1e-9)
        assertEquals(100.0, withoutRpe, 0.001)
    }

    @Test
    fun `effective reps are capped at 15 and damped above 10 even for very high rep counts`() {
        // 20 reps with the RPE-8 default is 22 effective reps, capped at 15 and damped above 10 to 12.5:
        // denom=1.0278-0.0278*12.5=0.6803. 68.03 / 0.6803 == 100.0 exactly.
        val result = OneRMCalculator.estimate1RM(weight = 68.03, reps = 20, rpe = null)
        assertEquals(100.0, result, 0.001)
    }

    @Test
    fun `high-rep damping above 10 applies to effective reps including 8 reps at RPE 7`() {
        // 8 reps @ RPE 7 gives 11 effective reps; damping above 10 reduces effectiveReps to 10.5:
        // denom = 1.0278 - 0.0278 * 10.5 = 0.7359. 73.59 / 0.7359 == 100.0.
        val e1rm = OneRMCalculator.estimate1RM(weight = 73.59, reps = 8, rpe = 7f)
        assertEquals(100.0, e1rm, 0.001)

        // Inverse round-trip at 8 reps @ RPE 7:
        val load = OneRMCalculator.estimateLoad(target1RM = 100.0, targetReps = 8, targetRpe = 7f)
        assertEquals(73.59, load, 0.001)
    }

    @Test
    fun `only loaded sets inside the 1-12 rep range are reliable`() {
        assertTrue(OneRMCalculator.isReliableSet(weight = 100.0, reps = 1))
        assertTrue(OneRMCalculator.isReliableSet(weight = 100.0, reps = 12))
        assertFalse(OneRMCalculator.isReliableSet(weight = 100.0, reps = 13))
        assertFalse(OneRMCalculator.isReliableSet(weight = 100.0, reps = 0))
        assertFalse(OneRMCalculator.isReliableSet(weight = 0.0, reps = 5))
    }

    @Test
    fun `non-positive 1RM or reps yields a zero suggested load`() {
        assertEquals(0.0, OneRMCalculator.estimateLoad(target1RM = 0.0, targetReps = 5), 0.0)
        assertEquals(0.0, OneRMCalculator.estimateLoad(target1RM = 100.0, targetReps = 0), 0.0)
    }

    @Test
    fun `estimateLoad is the inverse of estimate1RM for the same inputs`() {
        // Mirrors the RPE-9-single case above: target1RM=100, targetReps=1, targetRpe=9
        // should round-trip back to 97.22.
        val load = OneRMCalculator.estimateLoad(target1RM = 100.0, targetReps = 1, targetRpe = 9f)
        assertEquals(97.22, load, 0.001)
    }

    @Test
    fun `estimateLoad keeps null RPE as a max-effort set`() {
        // estimate1RM treats null as @8; the inverse keeps its old null == @10 meaning (R1-DATA-06).
        val load = OneRMCalculator.estimateLoad(target1RM = 100.0, targetReps = 5, targetRpe = null)
        assertEquals(88.88, load, 0.001)
    }

    @Test
    fun `non-finite inputs are rejected cleanly`() {
        assertFalse(OneRMCalculator.isReliableSet(Double.NaN, 5))
        assertFalse(OneRMCalculator.isReliableSet(Double.POSITIVE_INFINITY, 5))
        assertEquals(0.0, OneRMCalculator.estimate1RM(Double.NaN, 5), 0.0)
        assertEquals(0.0, OneRMCalculator.estimate1RM(Double.POSITIVE_INFINITY, 5), 0.0)
        assertEquals(0.0, OneRMCalculator.estimateLoad(Double.NaN, 5), 0.0)
        assertEquals(0.0, OneRMCalculator.estimateLoad(Double.POSITIVE_INFINITY, 5), 0.0)
    }
}
