package com.example.mymenuapp.domain

import com.example.mymenuapp.data.repository.WorkoutRepository
import javax.inject.Inject
import kotlin.math.floor
import kotlin.math.roundToInt

// FASE 3.2 & 3.3: Suggestion Engine med Readiness og Confidence
// Formel: weight = e1RM * (1.0278 - 0.0278 * (targetReps + targetRir))
// Readiness Justering: Baseline 7/10. ±1.5% pr point (Max ±4.5%)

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
        targetRpe: Float,                     // ✅ parameteren er her
        readinessScore: Int? = null
    ): Result? {
        val pr = workoutRepository.getPersonalRecordForExercise(exerciseId)
            ?: return null

        if (pr <= 0.0) return null

        // 1. Konvertér targetRpe (Float) til targetRir (Int)
        val targetRir = (10f - targetRpe).roundToInt().coerceAtLeast(0)

        // 2. Beregn Base Suggestion
        val effectiveReps = (targetReps + targetRir).coerceIn(1, 30)
        val baseWeightUnrounded = pr * (1.0278 - 0.0278 * effectiveReps)
        val baseWeight = floor(baseWeightUnrounded / 2.5) * 2.5

        // 3. Beregn Readiness Justering
        val score = readinessScore ?: 7
        val adjustmentFactor = (score - 7) * 0.015
        val adjustedWeightUnrounded = baseWeight * (1 + adjustmentFactor)
        val adjustedWeight = floor(adjustedWeightUnrounded / 2.5) * 2.5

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