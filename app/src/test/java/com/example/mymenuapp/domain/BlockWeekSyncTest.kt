package com.example.mymenuapp.domain

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class BlockWeekSyncTest {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private fun rpeAuto(
        targetRpe: Float,
        backoffSets: Int,
        backoffPercent: Float,
        increment: Float = 4.0f
    ) = json.encodeToString(
        ProgressionStrategy.serializer(),
        ProgressionStrategy.RpeAuto(
            targetRpe = targetRpe,
            targetReps = 8,
            backoffPercentage = backoffPercent,
            backoffSetCount = backoffSets,
            smallestIncrementKg = increment
        )
    )

    private fun parsed(targets: BlockWeekSync.Targets) =
        json.decodeFromString<ProgressionStrategy>(targets.strategyJson)
            as ProgressionStrategy.RpeAuto

    @Test
    fun `Accumulation week 1 to Intensification week 3 keeps the total sets and drops the back-offs`() {
        val accWeek1 = BlockType.ACCUMULATION.weekConfig(1)

        val targets = BlockWeekSync.targetsFor(
            currentSets = 1,
            currentStrategyJson = rpeAuto(
                accWeek1.baseRpe, accWeek1.backoffSets, accWeek1.backoffPercent
            ),
            targetReps = 8,
            config = BlockType.INTENSIFICATION.weekConfig(3),
            json = json
        )

        assertEquals("1 top set + 2 back-offs must become 3 straight sets", 3, targets.targetSets)
        assertEquals(9.0f, targets.targetRpe, 0f)
        assertEquals(9.0f, parsed(targets).targetRpe, 0f)
        assertEquals(0, parsed(targets).backoffSetCount)
        assertEquals(0f, parsed(targets).backoffPercentage, 0f)
    }

    @Test
    fun `a week with back-offs collapses the declared sets to one top set`() {
        val targets = BlockWeekSync.targetsFor(
            currentSets = 4,
            currentStrategyJson = rpeAuto(8.0f, 0, 0f),
            targetReps = 6,
            config = BlockType.INTENSIFICATION.weekConfig(2),
            json = json
        )

        assertEquals(1, targets.targetSets)
        assertEquals(8.5f, targets.targetRpe, 0f)
        assertEquals(1, parsed(targets).backoffSetCount)
        assertEquals(6, parsed(targets).targetReps)
    }

    @Test
    fun `two straight-set weeks leave the declared sets alone`() {
        val targets = BlockWeekSync.targetsFor(
            currentSets = 4,
            currentStrategyJson = rpeAuto(8.0f, 0, 0f),
            targetReps = 10,
            config = BlockType.PEAK.weekConfig(1),
            json = json
        )

        assertEquals(4, targets.targetSets)
        assertEquals(8.5f, targets.targetRpe, 0f)
        assertEquals(0, parsed(targets).backoffSetCount)
    }

    @Test
    fun `one declared set without back-offs stays one set in Peak week 1`() {
        val targets = BlockWeekSync.targetsFor(
            currentSets = 1,
            currentStrategyJson = rpeAuto(8.0f, 0, 0f),
            targetReps = 8,
            config = BlockType.PEAK.weekConfig(1),
            json = json
        )

        assertEquals(1, targets.targetSets)
        assertEquals(0, parsed(targets).backoffSetCount)
    }

    @Test
    fun `reapplying the same week changes nothing`() {
        val accWeek1 = BlockType.ACCUMULATION.weekConfig(1)
        val first = BlockWeekSync.targetsFor(
            currentSets = 1,
            currentStrategyJson = rpeAuto(
                accWeek1.baseRpe, accWeek1.backoffSets, accWeek1.backoffPercent
            ),
            targetReps = 8,
            config = BlockType.INTENSIFICATION.weekConfig(3),
            json = json
        )

        val second = BlockWeekSync.targetsFor(
            currentSets = first.targetSets,
            currentStrategyJson = first.strategyJson,
            targetReps = 8,
            config = BlockType.INTENSIFICATION.weekConfig(3),
            json = json
        )

        assertEquals("a second pass must not scale the sets again", first, second)
    }

    @Test
    fun `the slot's increment survives the week change`() {
        val targets = BlockWeekSync.targetsFor(
            currentSets = 1,
            currentStrategyJson = rpeAuto(7.0f, 2, 0.85f, increment = 4.0f),
            targetReps = 8,
            config = BlockType.INTENSIFICATION.weekConfig(3),
            json = json
        )

        assertEquals(4.0f, parsed(targets).smallestIncrementKg, 0f)
    }

    // K3:DATA-10
    @Test
    fun `a legacy strategy row keeps its increment`() {
        val legacy = """{"targetRpe":7.0,"targetReps":8,"backoffPercentage":0.85,""" +
            """"backoffSetCount":2,"smallestIncrementKg":4.0}"""

        val targets = BlockWeekSync.targetsFor(
            currentSets = 1,
            currentStrategyJson = legacy,
            targetReps = 8,
            config = BlockType.INTENSIFICATION.weekConfig(3),
            json = json
        )

        assertEquals(4.0f, parsed(targets).smallestIncrementKg, 0f)
    }

    // K3:DATA-11
    @Test
    fun `a double progression slot keeps its own increment`() {
        val strategy = json.encodeToString(
            ProgressionStrategy.serializer(),
            ProgressionStrategy.DoubleProgression(
                minReps = 8,
                maxReps = 12,
                targetRpe = 8.0f,
                smallestIncrementKg = 4.0f
            )
        )

        val targets = BlockWeekSync.targetsFor(
            currentSets = 4,
            currentStrategyJson = strategy,
            targetReps = 8,
            config = BlockType.INTENSIFICATION.weekConfig(3),
            json = json
        )

        assertEquals(4.0f, parsed(targets).smallestIncrementKg, 0f)
    }
}
