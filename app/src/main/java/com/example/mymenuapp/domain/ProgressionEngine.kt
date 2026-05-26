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

    private const val MAX_TOTAL_SETS = 3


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
        // Tillad 0.25 tolerance over target RPE før vi blokerer progression
        val overTargetEffort = rpe > strategy.targetRpe + 0.25f
        val hitTargetRpeOrLower = rpe <= strategy.targetRpe
        val hitTargetReps = reps >= strategy.targetReps

        // Ekstremt overshoot: Ramte reps, men gravede alt for dybt (RPE 9.5+ eller >1.0 over target)
        val severeOvershoot = hitTargetReps && (rpe >= 9.5f || rpe > strategy.targetRpe + 1.0f)

        val rawWeight = when {
            // 1. Fiasko: Missede reps OG for høj RPE (Allerede eksisterende logik)
            underTargetReps && overTargetEffort -> {
                if (failureStreak >= 1) {
                    weight - strategy.smallestIncrementKg.toDouble()
                } else {
                    weight // Hold ved første fiasko
                }
            }
            // 2. Farligt overshoot: Ramte reps, men RPE er ekstremt høj.
            // Sænk vægten for at beskytte CNS og genoprette RPE-styring.
            severeOvershoot -> {
                weight - strategy.smallestIncrementKg.toDouble()
            }
            // 3. Mildt overshoot: Ramte reps, men RPE er over tolerance.
            // Hold vægten (bloker progression, indtil løfteren adapterer).
            hitTargetReps && overTargetEffort -> {
                weight
            }
            // 4. Success: Ramte reps OG holdt RPE inden for target (eller lavere). Øg vægten.
            hitTargetReps && hitTargetRpeOrLower -> {
                weight + strategy.smallestIncrementKg.toDouble()
            }
            // 5. Fallback (f.eks. missede reps, men RPE er lav - teknisk fejl eller pacing problem).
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