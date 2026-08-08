package com.example.mymenuapp.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressionEngineTest {

    private val defaultStrategy = ProgressionStrategy.RpeAuto(
        targetRpe = 8.0f,
        targetReps = 8,
        backoffPercentage = 0.85f,
        backoffSetCount = 2,
        smallestIncrementKg = 2.5f
    )

    @Test
    fun `no lifting history returns a zero target`() {
        val target = ProgressionEngine.calculateNextSessionTarget(
            strategy = defaultStrategy,
            lastTopSet = null
        )

        assertEquals(0.0, target.weight, 0.0)
    }

    @Test
    fun `hitting target reps at or under target RPE progresses the weight up`() {
        val lastTopSet = TopSetData(weight = 100.0, reps = 8, rpe = 7.5f)

        val target = ProgressionEngine.calculateNextSessionTarget(
            strategy = defaultStrategy,
            lastTopSet = lastTopSet
        )

        assertEquals(102.5, target.weight, 0.0)
    }

    @Test
    fun `missing target reps at high effort holds weight on a first failure`() {
        val lastTopSet = TopSetData(weight = 100.0, reps = 5, rpe = 9.5f)

        val target = ProgressionEngine.calculateNextSessionTarget(
            strategy = defaultStrategy,
            lastTopSet = lastTopSet,
            failureStreak = 0
        )

        assertEquals(100.0, target.weight, 0.0)
    }

    @Test
    fun `missing target reps at high effort drops weight after a repeated failure`() {
        val lastTopSet = TopSetData(weight = 100.0, reps = 5, rpe = 9.5f)

        val target = ProgressionEngine.calculateNextSessionTarget(
            strategy = defaultStrategy,
            lastTopSet = lastTopSet,
            failureStreak = 1
        )

        assertEquals(97.5, target.weight, 0.0)
    }

    @Test
    fun `hitting target reps but grinding at high RPE holds the weight`() {
        val lastTopSet = TopSetData(weight = 100.0, reps = 8, rpe = 9.0f)

        val target = ProgressionEngine.calculateNextSessionTarget(
            strategy = defaultStrategy,
            lastTopSet = lastTopSet
        )

        assertEquals(100.0, target.weight, 0.0)
    }

    @Test
    fun `floorToIncrement rounds down to the nearest increment`() {
        assertEquals(100.0, ProgressionEngine.floorToIncrement(101.3, 2.5f), 0.0)
        assertEquals(102.5, ProgressionEngine.floorToIncrement(102.5, 2.5f), 0.0)
    }

    // ── who owns the set count ──────────────────────────────────────────────

    @Test
    fun `a strategy with back-offs owns the set count and ignores the column`() {
        val strategy = defaultStrategy.copy(backoffSetCount = 2)
        assertTrue(ProgressionEngine.producesBackoffs(strategy))
        // 1 top set plus two back-offs, whatever the builder's column happens to say.
        assertEquals(3, ProgressionEngine.generatedSetCount(strategy, targetSets = 1))
        assertEquals(3, ProgressionEngine.generatedSetCount(strategy, targetSets = 12))
    }

    @Test
    fun `zero back-off sets hands the count back to the column`() {
        val strategy = defaultStrategy.copy(backoffSetCount = 0)
        assertFalse(ProgressionEngine.producesBackoffs(strategy))
        assertEquals(4, ProgressionEngine.generatedSetCount(strategy, targetSets = 4))
    }

    @Test
    fun `a zero back-off percentage also hands the count back`() {
        // Both halves of the condition matter: Intensification week 3 zeroes percentage and count
        // together, and Peak zeroes them for every week.
        val strategy = defaultStrategy.copy(backoffPercentage = 0f)
        assertFalse(ProgressionEngine.producesBackoffs(strategy))
        assertEquals(4, ProgressionEngine.generatedSetCount(strategy, targetSets = 4))
    }

    @Test
    fun `no strategy at all leaves the column in charge`() {
        assertFalse(ProgressionEngine.producesBackoffs(null))
        assertEquals(5, ProgressionEngine.generatedSetCount(null, targetSets = 5))
    }

    // ── the block reaching the plan, not just the target ────────────────────

    @Test
    fun `a taper week actually removes accessory sets`() {
        // The failure this closes: the multiplier moved the goal while the program delivered the
        // same work every week. Peak week 2 asking for 40% of baseline while the lifter trains
        // 100% of it is not a taper — the fatigue it exists to shed is still there on test day.
        val peak = BlockType.PEAK.weekConfig(2).volumeMultiplier // 0.40
        assertEquals(1, ProgressionEngine.scaleAccessorySets(3, peak))
        assertEquals(2, ProgressionEngine.scaleAccessorySets(4, peak))
    }

    @Test
    fun `an overreach week adds sets in the same proportion`() {
        val overreach = BlockType.ACCUMULATION.weekConfig(4).volumeMultiplier // 1.50
        assertEquals(3, ProgressionEngine.scaleAccessorySets(2, overreach))
        assertEquals(6, ProgressionEngine.scaleAccessorySets(4, overreach))
    }

    @Test
    fun `scaling never removes an exercise the lifter programmed`() {
        // Reducing an exercise is the block's business; deleting one is not. Deload at 0.50 on a
        // single programmed set rounds to zero without the floor.
        assertEquals(1, ProgressionEngine.scaleAccessorySets(1, 0.40f))
        assertEquals(1, ProgressionEngine.scaleAccessorySets(1, 0.50f))
        // A slot with nothing programmed stays at nothing.
        assertEquals(0, ProgressionEngine.scaleAccessorySets(0, 1.50f))
    }

    @Test
    fun `a neutral multiplier leaves the programmed count exactly as authored`() {
        (1..12).forEach { assertEquals(it, ProgressionEngine.scaleAccessorySets(it, 1.0f)) }
    }

    // ── telling a main lift from an accessory ───────────────────────────────

    @Test
    fun `a main lift is still recognised in the weeks that carry no back-offs`() {
        // The whole reason this reads the preset. Intensification week 3, both Peak weeks and
        // Deload all zero the back-off count, so producesBackoffs cannot separate a deadlift from
        // a lateral raise in exactly the stretch where the taper depends on the difference.
        val strippedOfBackoffs = defaultStrategy.copy(backoffSetCount = 0, backoffPercentage = 0f)
        assertFalse(ProgressionEngine.producesBackoffs(strippedOfBackoffs))

        assertTrue(ProgressionEngine.isMainLift(ProgressionPreset.BLOCK_DEFAULT, strippedOfBackoffs))
        assertFalse(ProgressionEngine.isMainLift(ProgressionPreset.STRAIGHT_SETS, strippedOfBackoffs))
    }

    @Test
    fun `every progression except straight sets and none counts as a main lift`() {
        assertTrue(ProgressionEngine.isMainLift(ProgressionPreset.BLOCK_DEFAULT, null))
        assertTrue(ProgressionEngine.isMainLift(ProgressionPreset.HIT_STANDARD, null))
        assertTrue(ProgressionEngine.isMainLift(ProgressionPreset.CUSTOM, null))
        assertFalse(ProgressionEngine.isMainLift(ProgressionPreset.STRAIGHT_SETS, null))
        assertFalse(ProgressionEngine.isMainLift(ProgressionPreset.NONE, null))
    }

    @Test
    fun `a slot saved before the preset column existed falls back to the old inference`() {
        assertTrue(ProgressionEngine.isMainLift(null, defaultStrategy))
        assertFalse(ProgressionEngine.isMainLift(null, defaultStrategy.copy(backoffSetCount = 0)))
        assertFalse(ProgressionEngine.isMainLift(null, null))
    }

    @Test
    fun `the Intensification week two to three transition drops a set rather than reviving one`() {
        // The concrete case this guards: week 2 plans one top set plus one back-off, week 3 is
        // "kun hovedsæt". The builder's stored column follows the strategy across that edge, so
        // the number the logging side generates and the number the builder shows stay equal.
        val week2 = BlockType.INTENSIFICATION.weekConfig(2)
        val week3 = BlockType.INTENSIFICATION.weekConfig(3)

        val atWeek2 = defaultStrategy.copy(
            targetRpe = week2.baseRpe,
            backoffPercentage = week2.backoffPercent,
            backoffSetCount = week2.backoffSets
        )
        val atWeek3 = defaultStrategy.copy(
            targetRpe = week3.baseRpe,
            backoffPercentage = week3.backoffPercent,
            backoffSetCount = week3.backoffSets
        )

        assertEquals(2, ProgressionEngine.generatedSetCount(atWeek2, targetSets = 1))
        assertFalse("week 3 is main sets only", ProgressionEngine.producesBackoffs(atWeek3))
    }
}
