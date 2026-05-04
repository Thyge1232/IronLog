package com.example.mymenuapp.domain

import com.example.mymenuapp.data.repository.WorkoutRepository
import javax.inject.Inject
import kotlin.math.floor
import kotlin.math.roundToInt



class SuggestLoadUseCase @Inject constructor(
    private val workoutRepository: WorkoutRepository
) {
    enum class Confidence { HIGH, MEDIUM, LOW }

    data class Result(
        val suggestedWeight: Double,
        val baseWeight: Double,
        val readinessAdjustmentPercent: Double,
        val confidence: Confidence,
        val reason: String
    )

    suspend operator fun invoke(
        exerciseId: Long,
        targetReps: Int,
        targetRpe: Float,
        readinessScore: Int? = null,
        incrementKg: Float = 2.5f
    ): Result? {
        require(targetReps > 0) { "targetReps must be > 0" }
        require(targetRpe in 1f..10f) { "targetRpe must be in 1..10" }
        require(incrementKg > 0f) { "incrementKg must be > 0" }

        val pr = workoutRepository.getPersonalRecordForExercise(exerciseId) ?: return null
        if (pr <= 0.0) return null

        // Maks-progression cap: 10% over PR
        val maxWeight = pr * 1.10

        val targetRir = (10f - targetRpe).roundToInt().coerceAtLeast(0)
        val effectiveReps = (targetReps + targetRir).coerceIn(1, 10)

        // Én afrunding — på den cappede basevægt
        val baseWeightRaw = OneRMCalculator.estimateLoad(pr, effectiveReps).coerceAtMost(maxWeight)
        val baseWeight = ProgressionEngine.floorToIncrement(baseWeightRaw, incrementKg)

        // Asymmetrisk readiness-justering
        val score = (readinessScore ?: 7).coerceIn(1, 10)
        val adjustmentFactor = when {
            score > 7 -> (score - 7) * 0.01   // max +3% ved score 10
            score < 7 -> (score - 7) * 0.02   // max -6% ved score 4
            else      -> 0.0
        }

        // Én afrunding på den justerede vægt
        val adjustedWeight = ProgressionEngine.floorToIncrement(
            baseWeight * (1.0 + adjustmentFactor), incrementKg
        )

        // Recency-baseret confidence (12 uger)
        val recentSessions = workoutRepository.getSessionCountForExerciseSince(
            exerciseId, java.time.LocalDate.now().minusWeeks(12)
        )
        val confidence = when {
            recentSessions >= 5 -> Confidence.HIGH
            recentSessions >= 2 -> Confidence.MEDIUM
            else                -> Confidence.LOW
        }

        val reason = when (confidence) {
            Confidence.HIGH   -> "Stærk algoritme baseret på $recentSessions seneste sessioner."
            Confidence.MEDIUM -> "Baseret på $recentSessions sessioner inden for 3 måneder. Føl efter."
            Confidence.LOW    -> "Kun $recentSessions sessioner fundet. Start konservativt."
        }

        return Result(
            suggestedWeight = adjustedWeight,
            baseWeight = baseWeight,
            readinessAdjustmentPercent = (adjustmentFactor * 1000.0).roundToInt() / 10.0,
            confidence = confidence,
            reason = reason
        )
    }
}