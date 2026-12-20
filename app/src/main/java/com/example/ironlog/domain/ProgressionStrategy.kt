package com.example.ironlog.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
sealed interface ProgressionStrategy {

    @Serializable
    @SerialName("RpeAuto")
    data class RpeAuto(
        val targetRpe: Float = 8.0f,
        val targetReps: Int = 8,
        val backoffPercentage: Float = 0.85f,
        val backoffSetCount: Int = 2,
        val smallestIncrementKg: Float = 2.5f
    ) : ProgressionStrategy

    @Serializable
    @SerialName("DoubleProgression")
    data class DoubleProgression(
        val minReps: Int = 8,
        val maxReps: Int = 12,
        val targetRpe: Float = 8.0f,
        val smallestIncrementKg: Float = 2.5f
    ) : ProgressionStrategy
}

// Stored per slot and not rewritten when the block week changes, unlike the strategy JSON; lives in domain because logging needs the same answer.
enum class ProgressionPreset {
    BLOCK_DEFAULT,
    HIT_STANDARD,
    STRAIGHT_SETS,
    NONE,
    CUSTOM,
    DOUBLE_PROGRESSION;

    companion object {
        // Null and unknown values read as BLOCK_DEFAULT, not CUSTOM, so an unmatched slot follows the week.
        fun fromStored(raw: String?): ProgressionPreset =
            entries.firstOrNull { it.name == raw?.trim() } ?: BLOCK_DEFAULT
    }
}

// Block default follows the selected week; CUSTOM and named presets keep their own numbers.
internal fun ProgressionStrategy.applyWeekConfig(config: WeekConfig): ProgressionStrategy =
    if (this is ProgressionStrategy.RpeAuto) {
        copy(
            targetRpe = config.baseRpe,
            backoffSetCount = config.backoffSets,
            backoffPercentage = config.backoffPercent
        )
    } else this
