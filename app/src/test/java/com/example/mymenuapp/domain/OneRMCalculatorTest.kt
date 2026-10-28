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
    fun `a true max single with no RPE returns the weight unchanged`() {
        assertEquals(140.0, OneRMCalculator.estimate1RM(weight = 140.0, reps = 1, rpe = null), 0.0)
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
    fun `multi-rep set with no RPE uses reps directly as effective reps`() {
        // reps=5, rpe=null: effectiveReps=5, denom=1.0278-0.139=0.8888.
        // 88.88 / 0.8888 == 100.0 exactly.
        val result = OneRMCalculator.estimate1RM(weight = 88.88, reps = 5, rpe = null)
        assertEquals(100.0, result, 0.001)
    }

    @Test
    fun `effective reps are capped at 15 even for very high rep counts`() {
        // reps=20, rpe=null would give effectiveReps=20 uncapped; capped at 15:
        // denom=1.0278-0.417=0.6108. 61.08 / 0.6108 == 100.0 exactly.
        val result = OneRMCalculator.estimate1RM(weight = 61.08, reps = 20, rpe = null)
        assertEquals(100.0, result, 0.001)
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
}
