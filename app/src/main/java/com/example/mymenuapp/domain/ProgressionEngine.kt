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

    private const val MAX_TOTAL_SETS = 3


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
    private fun computeBackoffCount(
        strategy: ProgressionStrategy.RpeAuto,
        volumeMultiplier: Double,
        maxTotalSets: Int
    ): Int {
        val rawCount = if (volumeMultiplier < 1.0)
            floor(strategy.backoffSetCount * volumeMultiplier).toInt()
        else
            ceil(strategy.backoffSetCount * volumeMultiplier).toInt()
        return rawCount.coerceIn(0, maxTotalSets - 1)
    }

    fun calculatePreviewBackoffs(
        topWeight: Double,
        topRpe: Float,
        strategy: ProgressionStrategy.RpeAuto,
        volumeMultiplier: Double = 1.0,
        maxTotalSets: Int = 20
    ): List<BackoffMetrics> {
        if (topWeight <= 0.0 || strategy.backoffSetCount <= 0 || strategy.backoffPercentage <= 0f)
            return emptyList()
        val safePercentage = strategy.backoffPercentage.coerceIn(0.0f, 1.0f)
        val adjustedCount = computeBackoffCount(strategy, volumeMultiplier, maxTotalSets)
        val backoffWeight = floorToIncrement(topWeight * safePercentage, strategy.smallestIncrementKg)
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
            overTargetEffort && underTargetReps -> {
                if (failureStreak >= 1) {
                    weight - strategy.smallestIncrementKg.toDouble()
                } else {
                    weight // Hold ved første fiasko
                }
            }
            clearlyEasy && hitTargetReps -> {
                weight + strategy.smallestIncrementKg.toDouble()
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
        volumeMultiplier: Double,
        maxTotalSets: Int = 20
    ): List<BackoffSet> {
        if (topWeight <= 0.0 || strategy.backoffSetCount <= 0 || strategy.backoffPercentage <= 0f)
            return emptyList()
        val safePercentage = strategy.backoffPercentage.coerceIn(0.0f, 1.0f)
        val adjustedCount = computeBackoffCount(strategy, volumeMultiplier, maxTotalSets)
        val backoffWeight = floorToIncrement(topWeight * safePercentage, strategy.smallestIncrementKg)
        val backoffRpe = (topRpe - 2.0f).coerceAtLeast(7.0f)
        return (0 until adjustedCount).map {
            BackoffSet(weight = backoffWeight, reps = strategy.targetReps, rpe = backoffRpe)
        }
    }

    fun floorToIncrement(value: Double, increment: Float): Double {
        if (increment <= 0f) return value
        val inc = increment.toDouble()
        return floor((value + 1e-9) / inc) * inc
    }
}