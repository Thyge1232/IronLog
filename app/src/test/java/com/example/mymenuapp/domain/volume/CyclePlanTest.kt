package com.example.mymenuapp.domain.volume

import com.example.mymenuapp.domain.BlockType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * BLOCK_ORDER afledt af nextBlock (ADV-01 SSOT); currentWeekIndex opløser (block, weekInBlock) til et stop eller null.
 */
class CyclePlanTest {

    @Test
    fun `block order follows nextBlock and covers all four blocks`() {
        assertEquals(
            listOf(
                BlockType.ACCUMULATION,
                BlockType.INTENSIFICATION,
                BlockType.PEAK,
                BlockType.DELOAD
            ),
            CyclePlan.BLOCK_ORDER
        )
    }

    @Test
    fun `cycle has ten weeks with consecutive indices`() {
        assertEquals(10, CyclePlan.cycle.size)
        assertEquals((0..9).toList(), CyclePlan.cycle.map { it.index })
    }

    @Test
    fun `every week resolves back through currentWeekIndex`() {
        CyclePlan.cycle.forEach { week ->
            assertEquals(
                "uge ${week.index} (${week.block} u.${week.weekInBlock}) skal være sit eget stop",
                week.index,
                CyclePlan.currentWeekIndex(week.block, week.weekInBlock)
            )
        }
    }

    @Test
    fun `weekInBlock counts from one within the block's maxWeeks`() {
        CyclePlan.cycle.forEach { week ->
            assertTrue(
                "uge ${week.index}: weekInBlock ${week.weekInBlock} uden for 1..${week.block.maxWeeks}",
                week.weekInBlock in 1..week.block.maxWeeks
            )
        }
    }

    @Test
    fun `currentWeekIndex resolves the first week and the deload stop`() {
        assertEquals(0, CyclePlan.currentWeekIndex(BlockType.ACCUMULATION, 1))
        assertEquals(9, CyclePlan.currentWeekIndex(BlockType.DELOAD, 1))
    }

    @Test
    fun `currentWeekIndex returns null outside the schema`() {
        assertNull(CyclePlan.currentWeekIndex(BlockType.ACCUMULATION, 5))
        assertNull(CyclePlan.currentWeekIndex(BlockType.DELOAD, 2))
        assertNull(CyclePlan.currentWeekIndex(BlockType.INTENSIFICATION, 0))
    }
}
