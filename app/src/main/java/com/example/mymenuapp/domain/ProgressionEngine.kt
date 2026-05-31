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
        volumeMultiplier: Double = 1.0  // Beholdes i signaturen for backwards compat, bruges ikke
    ): NextSessionTarget {
        val targetWeight = calculateTargetWeight(strategy, lastTopSet, failureStreak)
        return NextSessionTarget(
            weight = targetWeight,
            reps = strategy.targetReps,
            rpe = strategy.targetRpe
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
        return rawCount.coerceIn(
            if (strategy.backoffSetCount > 0) 1 else 0,
            maxTotalSets - 1
        )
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
        val overTargetEffort = rpe > strategy.targetRpe + 0.25f
        val hitTargetRpeOrLower = rpe <= strategy.targetRpe
        val hitTargetReps = reps >= strategy.targetReps

        val rawWeight = when {
            underTargetReps && overTargetEffort -> {
                if (failureStreak >= 1) {
                    weight - strategy.smallestIncrementKg.toDouble()
                } else {
                    weight
                }
            }

            hitTargetReps && hitTargetRpeOrLower -> {
                weight + strategy.smallestIncrementKg.toDouble()
            }


            hitTargetReps && overTargetEffort -> {
                weight
            }

            else -> weight
        }

        return floorToIncrement(
            rawWeight.coerceAtLeast(strategy.smallestIncrementKg.toDouble()),
            strategy.smallestIncrementKg
        )
    }


    fun floorToIncrement(value: Double, increment: Float): Double {
        if (increment <= 0f) return value
        val inc = increment.toDouble()
        return floor((value + 1e-9) / inc) * inc
    }
}