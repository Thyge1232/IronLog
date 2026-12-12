package com.example.mymenuapp.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PostPeakStraightSetResetTest {

    @Test
    fun `shouldApplyPostPeakReset triggers only on Peak to Deload or Accumulation with positive dropPct`() {
        assertTrue(PostPeakStraightSetReset.shouldApplyPostPeakReset(BlockType.PEAK, BlockType.DELOAD, 10))
        assertTrue(PostPeakStraightSetReset.shouldApplyPostPeakReset(BlockType.PEAK, BlockType.ACCUMULATION, 5))
        assertTrue(PostPeakStraightSetReset.shouldApplyPostPeakReset(BlockType.PEAK, BlockType.ACCUMULATION, 15))

        // Deload -> Accumulation must never trigger a second drop.
        assertFalse(PostPeakStraightSetReset.shouldApplyPostPeakReset(BlockType.DELOAD, BlockType.ACCUMULATION, 10))
        assertFalse(PostPeakStraightSetReset.shouldApplyPostPeakReset(BlockType.ACCUMULATION, BlockType.PEAK, 10))
        assertFalse(PostPeakStraightSetReset.shouldApplyPostPeakReset(BlockType.INTENSIFICATION, BlockType.PEAK, 10))
        assertFalse(PostPeakStraightSetReset.shouldApplyPostPeakReset(BlockType.PEAK, BlockType.PEAK, 10))
        assertFalse(PostPeakStraightSetReset.shouldApplyPostPeakReset(BlockType.PEAK, BlockType.INTENSIFICATION, 10))
        assertFalse(PostPeakStraightSetReset.shouldApplyPostPeakReset(BlockType.PEAK, BlockType.DELOAD, 0))
        assertFalse(PostPeakStraightSetReset.shouldApplyPostPeakReset(BlockType.PEAK, BlockType.ACCUMULATION, -5))
    }

    @Test
    fun `resetWeightForStraightSet floors to increment across 5 10 and 15 pct and ignores invalid inputs`() {
        assertEquals(90.0, PostPeakStraightSetReset.resetWeightForStraightSet(100.0, 2.5, 10)!!, 1e-9)
        assertEquals(90.0, PostPeakStraightSetReset.resetWeightForStraightSet(102.5, 2.5, 10)!!, 1e-9)
        assertEquals(75.0, PostPeakStraightSetReset.resetWeightForStraightSet(80.0, 2.5, 5)!!, 1e-9)
        assertEquals(67.5, PostPeakStraightSetReset.resetWeightForStraightSet(80.0, 2.5, 15)!!, 1e-9)
        assertEquals(18.0, PostPeakStraightSetReset.resetWeightForStraightSet(22.0, 2.0, 10)!!, 1e-9)
        assertEquals(90.0, PostPeakStraightSetReset.resetWeightForStraightSet(102.5, 0.0, 10)!!, 1e-9)
        assertEquals(90.0, PostPeakStraightSetReset.resetWeightForStraightSet(102.5, Double.NaN, 10)!!, 1e-9)

        assertNull(PostPeakStraightSetReset.resetWeightForStraightSet(null, 2.5, 10))
        assertNull(PostPeakStraightSetReset.resetWeightForStraightSet(0.0, 2.5, 10))
        assertNull(PostPeakStraightSetReset.resetWeightForStraightSet(-50.0, 2.5, 10))
        assertNull(PostPeakStraightSetReset.resetWeightForStraightSet(Double.NaN, 2.5, 10))
        assertNull(PostPeakStraightSetReset.resetWeightForStraightSet(Double.POSITIVE_INFINITY, 2.5, 10))
        assertNull(PostPeakStraightSetReset.resetWeightForStraightSet(100.0, 2.5, 0))
        assertNull(PostPeakStraightSetReset.resetWeightForStraightSet(100.0, 2.5, -10))
        assertNull(PostPeakStraightSetReset.resetWeightForStraightSet(2.5, 2.5, 10))
    }

    @Test
    fun `computeAdjustments affects only STRAIGHT_SETS with positive weights and never double-drops on Deload to Accumulation`() {
        val slots = listOf(
            PostPeakStraightSetReset.SlotWeightInput(1L, ProgressionPreset.STRAIGHT_SETS, 100.0, 2.5),
            PostPeakStraightSetReset.SlotWeightInput(2L, ProgressionPreset.HIT_STANDARD, 100.0, 2.5),
            PostPeakStraightSetReset.SlotWeightInput(3L, ProgressionPreset.DOUBLE_PROGRESSION, 80.0, 2.5),
            PostPeakStraightSetReset.SlotWeightInput(4L, ProgressionPreset.BLOCK_DEFAULT, 120.0, 2.5),
            PostPeakStraightSetReset.SlotWeightInput(5L, ProgressionPreset.CUSTOM, 90.0, 2.5),
            PostPeakStraightSetReset.SlotWeightInput(6L, ProgressionPreset.NONE, 60.0, 2.5),
            PostPeakStraightSetReset.SlotWeightInput(7L, ProgressionPreset.STRAIGHT_SETS, null, 2.5),
            PostPeakStraightSetReset.SlotWeightInput(8L, ProgressionPreset.STRAIGHT_SETS, 0.0, 2.5),
            PostPeakStraightSetReset.SlotWeightInput(9L, ProgressionPreset.STRAIGHT_SETS, 22.0, 2.0)
        )

        val peakToDeload = PostPeakStraightSetReset.computeAdjustments(
            previousBlock = BlockType.PEAK,
            newBlock = BlockType.DELOAD,
            dropPct = 10,
            slots = slots
        )
        assertEquals(
            listOf(
                ResetSlotAdjustment(slotId = 1L, oldWeight = 100.0, newWeight = 90.0),
                ResetSlotAdjustment(slotId = 9L, oldWeight = 22.0, newWeight = 18.0)
            ),
            peakToDeload
        )

        val deloadToAcc = PostPeakStraightSetReset.computeAdjustments(
            previousBlock = BlockType.DELOAD,
            newBlock = BlockType.ACCUMULATION,
            dropPct = 10,
            slots = slots
        )
        assertTrue(deloadToAcc.isEmpty())

        val peakSkippedDeloadToAcc = PostPeakStraightSetReset.computeAdjustments(
            previousBlock = BlockType.PEAK,
            newBlock = BlockType.ACCUMULATION,
            dropPct = 10,
            slots = slots
        )
        assertEquals(peakToDeload, peakSkippedDeloadToAcc)
    }

    @Test
    fun `isAffectedStoredPreset matches only STRAIGHT_SETS`() {
        assertTrue(PostPeakStraightSetReset.isAffectedStoredPreset(ProgressionPreset.STRAIGHT_SETS.name))
        assertFalse(PostPeakStraightSetReset.isAffectedStoredPreset(null))
        assertFalse(PostPeakStraightSetReset.isAffectedStoredPreset(ProgressionPreset.HIT_STANDARD.name))
        assertFalse(PostPeakStraightSetReset.isAffectedStoredPreset(ProgressionPreset.DOUBLE_PROGRESSION.name))
        assertFalse(PostPeakStraightSetReset.isAffectedStoredPreset(ProgressionPreset.BLOCK_DEFAULT.name))
        assertFalse(PostPeakStraightSetReset.isAffectedStoredPreset(ProgressionPreset.CUSTOM.name))
        assertFalse(PostPeakStraightSetReset.isAffectedStoredPreset(ProgressionPreset.NONE.name))
    }
}
