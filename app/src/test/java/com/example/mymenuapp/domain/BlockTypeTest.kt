package com.example.mymenuapp.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class BlockTypeTest {

    @Test
    fun `each block type reports its own max week count`() {
        assertEquals(4, BlockType.ACCUMULATION.maxWeeks)
        assertEquals(3, BlockType.INTENSIFICATION.maxWeeks)
        assertEquals(3, BlockType.PEAK.maxWeeks)
        assertEquals(1, BlockType.DELOAD.maxWeeks)
    }

    @Test
    fun `accumulation week configs match the authored progression`() {
        assertEquals(WeekConfig(0.90f, 7.0f, 0.85f, 2), BlockType.ACCUMULATION.weekConfig(1))
        assertEquals(WeekConfig(1.20f, 8.0f, 0.85f, 3), BlockType.ACCUMULATION.weekConfig(4))
    }

    @Test
    fun `intensification peaks at RPE 9 with zero backoffs in its final week`() {
        assertEquals(WeekConfig(0.60f, 9.0f, 0.00f, 0), BlockType.INTENSIFICATION.weekConfig(3))
    }

    @Test
    fun `peak block is a pure taper with no backoffs at any week`() {
        assertEquals(WeekConfig(0.50f, 8.5f, 0.00f, 0), BlockType.PEAK.weekConfig(1))
        assertEquals(WeekConfig(0.30f, 9.5f, 0.00f, 0), BlockType.PEAK.weekConfig(3))
    }

    @Test
    fun `deload returns the same config regardless of week number`() {
        val expected = WeekConfig(0.40f, 6.5f, 0.00f, 0)
        assertEquals(expected, BlockType.DELOAD.weekConfig(1))
        assertEquals(expected, BlockType.DELOAD.weekConfig(99))
    }

    @Test
    fun `an out-of-range week falls back to that block's else config`() {
        assertEquals(WeekConfig(1.00f, 7.0f, 0.85f, 2), BlockType.ACCUMULATION.weekConfig(99))
    }

    @Test
    fun `nextBlock cycles accumulation through intensification, peak, deload, and back`() {
        assertEquals(BlockType.INTENSIFICATION, BlockType.ACCUMULATION.nextBlock())
        assertEquals(BlockType.PEAK, BlockType.INTENSIFICATION.nextBlock())
        assertEquals(BlockType.DELOAD, BlockType.PEAK.nextBlock())
        assertEquals(BlockType.ACCUMULATION, BlockType.DELOAD.nextBlock())
    }

    @Test
    fun `fromString matches case-insensitively and falls back to accumulation`() {
        assertEquals(BlockType.INTENSIFICATION, BlockType.fromString("intensification"))
        assertEquals(BlockType.PEAK, BlockType.fromString("PEAK"))
        assertEquals(BlockType.ACCUMULATION, BlockType.fromString("not-a-real-block"))
        assertEquals(BlockType.ACCUMULATION, BlockType.fromString(null))
    }
}
