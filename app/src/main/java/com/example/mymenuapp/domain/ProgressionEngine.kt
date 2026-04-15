// File: com/example/mymenuapp/domain/ProgressionEngine.kt
package com.example.mymenuapp.domain

import com.example.mymenuapp.data.models.RpeTrend
import com.example.mymenuapp.data.models.SetInput
import java.time.LocalDate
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

    fun calculateNextSessionTarget(
        strategy: ProgressionStrategy.RpeAuto,
        lastTopSet: TopSetData?,
        failureStreak: Int = 0
    ): NextSessionTarget {
        if (lastTopSet == null) {
            return NextSessionTarget(
                weight = 0.0,
                reps = strategy.targetReps,
                rpe = strategy.targetRpe
            )
        }

        val (weight, reps, rpe) = lastTopSet

        val newWeight = when {
            reps < strategy.targetReps && rpe >= 9.5f -> {
                if (failureStreak >= 1) {
                    floorToIncrement(weight - strategy.smallestIncrementKg, strategy.smallestIncrementKg)
                } else {
                    weight
                }
            }
            rpe <= strategy.targetRpe - 0.5f && reps >= strategy.targetReps -> {
                floorToIncrement(weight + strategy.smallestIncrementKg, strategy.smallestIncrementKg)
            }
            else -> weight
        }

        val backoffRpe = (strategy.targetRpe - 0.5f).coerceAtLeast(6.0f)
        val backoffSets = if (strategy.backoffSetCount > 0 && strategy.backoffPercentage > 0) {
            (1..strategy.backoffSetCount).map {
                BackoffSet(
                    weight = floorToIncrement(newWeight * strategy.backoffPercentage, strategy.smallestIncrementKg),
                    reps = strategy.targetReps,
                    rpe = backoffRpe
                )
            }
        } else emptyList()

        return NextSessionTarget(
            weight = newWeight,
            reps = strategy.targetReps,
            rpe = strategy.targetRpe,
            backoffSets = backoffSets
        )
    }

    fun shouldSuggestDeload(rpeTrend: List<RpeTrend>): Boolean {
        if (rpeTrend.size < 3) return false
        val lastThree = rpeTrend.takeLast(3)
        val firstAvg = lastThree.first().avgRpe
        val lastAvg = lastThree.last().avgRpe
        return (lastAvg - firstAvg) > 0.5f
    }

    /**
     * Afrund nedad til nærmeste multiplum af increment.
     * increment forventes som Float (f.eks. 1.25f, 2.5f).
     */
    fun floorToIncrement(value: Double, increment: Float): Double {
        if (increment <= 0f) return value
        val inc = increment.toDouble()
        return floor(value / inc) * inc
    }

    fun calculateRpeTrendForExercise(
        exerciseId: Long,
        date: LocalDate,
        sets: List<SetInput>
    ): RpeTrend {
        val completedSets = sets.filter { it.isCompleted && it.rpe != null }
        val avgRpe = if (completedSets.isNotEmpty()) {
            completedSets.map { it.rpe!! }.average().toFloat()
        } else 0f
        val volumeLoad = completedSets.sumOf { it.volume }.toFloat()   // ✅ Double → Float
        return RpeTrend(date, exerciseId, avgRpe, volumeLoad)
    }
}