package com.example.mymenuapp.domain

import kotlin.math.ceil
import kotlin.math.floor

data class TopSetData(
    val weight: Double,
    val reps: Int,
    val rpe: Float
)

data class NextSessionTarget(
    val weight: Double,
    val reps: Int,
    val rpe: Float,
    val backoffSets: List<BackoffSet> = emptyList()
)

data class BackoffSet(
    val weight: Double,
    val reps: Int,
    val rpe: Float
)

object ProgressionEngine {

    data class BackoffMetrics(val weight: Double, val reps: Int, val rpe: Float)

    fun calculateNextSessionTarget(
        strategy: ProgressionStrategy.RpeAuto,
        lastTopSet: TopSetData?,
        failureStreak: Int = 0,
        volumeMultiplier: Double = 1.0
    ): NextSessionTarget {
        val targetWeight = calculateTargetWeight(strategy, lastTopSet, failureStreak)
        val backoffSets = buildBackoffSets(targetWeight, strategy, strategy.targetRpe, volumeMultiplier)

        return NextSessionTarget(
            weight = targetWeight,
            reps = strategy.targetReps,
            rpe = strategy.targetRpe,
            backoffSets = backoffSets
        )
    }

    fun calculatePreviewBackoffs(
        topWeight: Double,
        topRpe: Float,
        strategy: ProgressionStrategy.RpeAuto,
        volumeMultiplier: Double = 1.0
    ): List<BackoffMetrics> {
        if (strategy.backoffSetCount <= 0 || strategy.backoffPercentage <= 0f) return emptyList()

        // TECH LEAD FIX #1: ceil() for Accumulation-effekt!
        val adjustedCount = ceil(strategy.backoffSetCount * volumeMultiplier).toInt().coerceAtLeast(0)
        val backoffWeight = floorToIncrement(topWeight * strategy.backoffPercentage, strategy.smallestIncrementKg)
        val backoffRpe = (topRpe - 2.0f).coerceAtLeast(7.0f)

        return (0 until adjustedCount).map {
            BackoffMetrics(weight = backoffWeight, reps = strategy.targetReps, rpe = backoffRpe)
        }
    }

    private fun calculateTargetWeight(
        strategy: ProgressionStrategy.RpeAuto,
        lastTopSet: TopSetData?,
        failureStreak: Int
    ): Double {
        if (lastTopSet == null) return 0.0

        val (weight, reps, rpe) = lastTopSet
        val underTargetReps = reps < strategy.targetReps
        val overTargetEffort = rpe >= strategy.targetRpe
        val clearlyEasy = rpe <= strategy.targetRpe - 0.25f
        val hitTargetReps = reps >= strategy.targetReps

        val rawWeight = when {
            underTargetReps && overTargetEffort && failureStreak >= 1 -> {
                weight - strategy.smallestIncrementKg.toDouble()  // ← .toDouble()
            }
            clearlyEasy && hitTargetReps -> {
                weight + strategy.smallestIncrementKg.toDouble()  // ← .toDouble()
            }
            else -> weight
        }

        return floorToIncrement(
            rawWeight.coerceAtLeast(strategy.smallestIncrementKg.toDouble()),
            strategy.smallestIncrementKg
        )
    }

    private fun buildBackoffSets(
        topWeight: Double,
        strategy: ProgressionStrategy.RpeAuto,
        topRpe: Float,
        volumeMultiplier: Double
    ): List<BackoffSet> {
        if (strategy.backoffSetCount <= 0 || strategy.backoffPercentage <= 0f) return emptyList()

        // TECH LEAD FIX #1: ceil() sikrer Accumulation-effekt!
        val adjustedCount = ceil(strategy.backoffSetCount * volumeMultiplier).toInt().coerceAtLeast(0)        // VÆGT UÆNDRET - kun sæt-count!
        val backoffWeight = floorToIncrement(topWeight * strategy.backoffPercentage, strategy.smallestIncrementKg)
        val backoffRpe = (topRpe - 0.5f).coerceAtLeast(6.0f)

        // TECH LEAD FIX #4: Deload guard (min 1 sæt hvis base > 0)
        return (0 until adjustedCount.coerceAtLeast(if (strategy.backoffSetCount > 0) 1 else 0)).map {
            BackoffSet(
                weight = backoffWeight,
                reps = strategy.targetReps,
                rpe = backoffRpe
            )
        }
    }

    fun floorToIncrement(value: Double, increment: Float): Double {
        if (increment <= 0f) return value
        val inc = increment.toDouble()
        return floor((value + 1e-9) / inc) * inc  // ✅ Precision OK
    }
}