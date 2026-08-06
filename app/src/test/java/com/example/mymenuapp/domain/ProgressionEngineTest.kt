package com.example.mymenuapp.domain

import org.junit.Assert.assertEquals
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
}
