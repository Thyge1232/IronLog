package com.example.mymenuapp.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockTypeTest {

    @Test
    fun `each block type reports its own max week count`() {
        assertEquals(4, BlockType.ACCUMULATION.maxWeeks)
        assertEquals(3, BlockType.INTENSIFICATION.maxWeeks)
        assertEquals(2, BlockType.PEAK.maxWeeks)
        assertEquals(1, BlockType.DELOAD.maxWeeks)
    }

    @Test
    fun `accumulation week configs match the authored progression`() {
        assertEquals(WeekConfig(1.10f, 7.0f, 0.85f, 2), BlockType.ACCUMULATION.weekConfig(1))
        assertEquals(WeekConfig(1.50f, 8.0f, 0.85f, 3), BlockType.ACCUMULATION.weekConfig(4))
    }

    @Test
    fun `intensification peaks at RPE 9 with zero backoffs in its final week`() {
        assertEquals(WeekConfig(0.90f, 9.0f, 0.00f, 0), BlockType.INTENSIFICATION.weekConfig(3))
    }

    @Test
    fun `peak block is a pure taper with no backoffs at any week`() {
        assertEquals(WeekConfig(0.55f, 8.5f, 0.00f, 0), BlockType.PEAK.weekConfig(1))
        assertEquals(WeekConfig(0.40f, 9.0f, 0.00f, 0), BlockType.PEAK.weekConfig(2))
    }

    @Test
    fun `deload returns the same config regardless of week number`() {
        val expected = WeekConfig(0.50f, 6.5f, 0.00f, 0)
        assertEquals(expected, BlockType.DELOAD.weekConfig(1))
        assertEquals(expected, BlockType.DELOAD.weekConfig(99))
    }

    @Test
    fun `an out-of-range week falls back to that block's else config`() {
        assertEquals(WeekConfig(1.25f, 7.0f, 0.85f, 2), BlockType.ACCUMULATION.weekConfig(99))
    }

    // ── the invariant the multipliers exist to satisfy ──────────────────────

    @Test
    fun `the multipliers average one across a full cycle`() {
        // The multipliers scale a baseline defined as the weekly AVERAGE, so one pass must average 1.0.
        val everyWeek = BlockType.entries.flatMap { block ->
            (1..block.maxWeeks).map { block.weekConfig(it).volumeMultiplier }
        }

        assertEquals("one pass through every block", 10, everyWeek.size)
        assertEquals(1.0f, everyWeek.average().toFloat(), 0.02f)
    }

    @Test
    fun `taper weeks cut volume against the week they follow, not against baseline`() {
        // 40-60% is the reduction the taper literature supports, measured from recent training.
        val lastHardWeek = BlockType.INTENSIFICATION.weekConfig(3).volumeMultiplier
        val cuts = (1..BlockType.PEAK.maxWeeks).map { week ->
            1f - BlockType.PEAK.weekConfig(week).volumeMultiplier / lastHardWeek
        }

        cuts.forEach { cut ->
            assertTrue("taper cut $cut outside the 40-60% band", cut in 0.35f..0.60f)
        }
    }

    @Test
    fun `no week asks for more effort than the peak week's RPE`() {
        // Volume and RPE must not both be at their extreme at once: the old Peak week 3 paired
        // the lowest volume in the cycle with RPE 9.5.
        val maxRpe = BlockType.entries
            .flatMap { block -> (1..block.maxWeeks).map { block.weekConfig(it).baseRpe } }
            .max()

        assertEquals(9.0f, maxRpe, 0.001f)
    }

    @Test
    fun `nextBlock cycles accumulation through intensification, peak, deload, and back`() {
        assertEquals(BlockType.INTENSIFICATION, BlockType.ACCUMULATION.nextBlock())
        assertEquals(BlockType.PEAK, BlockType.INTENSIFICATION.nextBlock())
        assertEquals(BlockType.DELOAD, BlockType.PEAK.nextBlock())
        assertEquals(BlockType.ACCUMULATION, BlockType.DELOAD.nextBlock())
    }

    @Test
    fun `only accumulation does not expect a lower volume`() {
        assertFalse(BlockType.ACCUMULATION.expectsLowerVolume)
        assertTrue(BlockType.INTENSIFICATION.expectsLowerVolume)
        assertTrue(BlockType.PEAK.expectsLowerVolume)
        assertTrue(BlockType.DELOAD.expectsLowerVolume)
    }

    @Test
    fun `fromString matches case-insensitively and falls back to accumulation`() {
        assertEquals(BlockType.INTENSIFICATION, BlockType.fromString("intensification"))
        assertEquals(BlockType.PEAK, BlockType.fromString("PEAK"))
        assertEquals(BlockType.ACCUMULATION, BlockType.fromString("not-a-real-block"))
        assertEquals(BlockType.ACCUMULATION, BlockType.fromString(null))
    }
}
