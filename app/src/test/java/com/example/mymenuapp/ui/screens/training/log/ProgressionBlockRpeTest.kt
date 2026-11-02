package com.example.mymenuapp.ui.screens.training.log

import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.ProgressionStrategy
import org.junit.Assert.assertEquals
import org.junit.Test

/** A NULL preset is the column's BLOCK_DEFAULT; the week must be what the lifter is judged against. */
class ProgressionBlockRpeTest {

    private val accWeek1 = BlockType.ACCUMULATION.weekConfig(1)
    private val storedAtAccWeek1 = ProgressionStrategy.RpeAuto(
        targetReps = 8,
        targetRpe = accWeek1.baseRpe,
        backoffPercentage = accWeek1.backoffPercent,
        backoffSetCount = accWeek1.backoffSets,
        smallestIncrementKg = 2.5f,
    )

    private val intensificationWeek3 = ProgramPeriodization(
        programId = 1L,
        programName = "PPL",
        blockType = BlockType.INTENSIFICATION,
        weekInBlock = 3,
        currentWeek = 2,
        progressionScheme = "RPE",
    )

    @Test
    fun `a null preset reads the new week's RPE, not the stale strategy's`() {
        val adjusted = adjustStrategyForBlock(storedAtAccWeek1, intensificationWeek3, preset = null)

        assertEquals(9.0f, adjusted.targetRpe, 0f)
        assertEquals(0, adjusted.backoffSetCount)
        assertEquals(0f, adjusted.backoffPercentage, 0f)
        assertEquals("reps are the exercise's job, not the week's", 8, adjusted.targetReps)
    }
}
