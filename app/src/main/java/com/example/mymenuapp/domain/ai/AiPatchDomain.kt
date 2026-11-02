package com.example.mymenuapp.domain.ai

import kotlinx.serialization.Serializable

/**
 * Raw data structures matching the JSON produced by LLMs in `ironlog-patch` code blocks.
 */
@Serializable
data class AiPatchRaw(
    val version: Int = 1,
    val summary: String? = null,
    val actions: List<AiActionRaw> = emptyList()
)

@Serializable
data class AiActionRaw(
    val type: String, // "ADJUST_TARGET", "ADJUST_SETS", "SWAP_EXERCISE"
    val exercise: String? = null,
    val currentExercise: String? = null,
    val replacementExercise: String? = null,
    val day: String? = null,
    val targetWeightKg: Double? = null,
    val targetReps: Int? = null,
    val targetRpe: Float? = null,
    val targetSets: Int? = null,
    val reason: String? = null
)

/**
 * Strongly-typed and resolved actions bound to actual IDs in the database.
 */
sealed interface ValidatedAiAction {
    val id: String
    val reason: String?

    data class AdjustTarget(
        override val id: String,
        val slotId: Long? = null,
        val dayId: Long? = null,
        val dayName: String? = null,
        val exerciseId: Long,
        val exerciseName: String,
        val currentTargetWeight: Double?,
        val newTargetWeight: Double?,
        val currentTargetReps: Int?,
        val newTargetReps: Int?,
        val currentTargetRpe: Float?,
        val newTargetRpe: Float?,
        override val reason: String?
    ) : ValidatedAiAction

    data class AdjustSets(
        override val id: String,
        val slotId: Long,
        val dayId: Long,
        val dayName: String,
        val exerciseId: Long,
        val exerciseName: String,
        val currentSets: Int,
        val newSets: Int,
        override val reason: String?
    ) : ValidatedAiAction

    data class SwapExercise(
        override val id: String,
        val slotId: Long,
        val dayId: Long,
        val dayName: String,
        val currentExerciseId: Long,
        val currentExerciseName: String,
        val replacementExerciseId: Long,
        val replacementExerciseName: String,
        override val reason: String?
    ) : ValidatedAiAction
}

data class ValidatedAiPatch(
    val summary: String,
    val actions: List<ValidatedAiAction>,
    val unresolvableErrors: List<String> = emptyList()
)
