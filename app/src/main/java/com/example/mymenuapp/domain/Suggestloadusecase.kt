package com.example.mymenuapp.domain

import com.example.mymenuapp.data.repository.WorkoutRepository
import javax.inject.Inject
import kotlin.math.floor
import kotlin.math.roundToInt



class SuggestLoadUseCase @Inject constructor(
    private val workoutRepository: WorkoutRepository
) {
    enum class Confidence {
        HIGH,   // ≥5 sessioner
        MEDIUM, // 2–4 sessioner
        LOW     // 0–1 session
    }

    data class Result(
        val suggestedWeight: Double,
        val baseWeight: Double, // Uden readiness justering (til UI transparens)
        val readinessAdjustmentPercent: Double, // F.eks. -3.0
        val confidence: Confidence,
        val reason: String
    )

    suspend operator fun invoke(
        exerciseId: Long,
        targetReps: Int,
        targetRpe: Float,
        readinessScore: Int? = null,
        incrementKg: Float = 2.5f   // Tilføj denne parameter
    ): Result? {
        val pr = workoutRepository.getPersonalRecordForExercise(exerciseId) ?: return null
        if (pr <= 0.0) return null

        val targetRir = (10f - targetRpe).roundToInt().coerceAtLeast(0)
        val effectiveReps = (targetReps + targetRir).coerceIn(1, 10)

        // Brug centraliseret load-estimering
        val baseWeightUnrounded = OneRMCalculator.estimateLoad(pr, effectiveReps)
        val baseWeight = floor(baseWeightUnrounded / incrementKg) * incrementKg

        // Readiness justering (same logic)
        val score = readinessScore ?: 7
        val adjustmentFactor = (score - 7) * 0.015
        val adjustedWeightUnrounded = baseWeight * (1 + adjustmentFactor)
        val adjustedWeight = floor(adjustedWeightUnrounded / incrementKg) * incrementKg
        // 4. Beregn Confidence
        val sessionCount = workoutRepository.getSessionCountForExercise(exerciseId)
        val confidence = when {
            sessionCount >= 5 -> Confidence.HIGH
            sessionCount >= 2 -> Confidence.MEDIUM
            else              -> Confidence.LOW
        }

        val reason = when (confidence) {
            Confidence.HIGH   -> "Stærk algoritme baseret på $sessionCount sessioner."
            Confidence.MEDIUM -> "Baseret på $sessionCount sessioner. Føl efter."
            Confidence.LOW    -> "Næsten ingen historik fundet. Start konservativt."
        }

        return Result(
            suggestedWeight = adjustedWeight,
            baseWeight = baseWeight,
            readinessAdjustmentPercent = adjustmentFactor * 100,
            confidence = confidence,
            reason = reason
        )
    }
}