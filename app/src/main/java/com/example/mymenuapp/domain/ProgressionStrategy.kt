package com.example.mymenuapp.domain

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

/**
 * Which progression a slot was set up with. Stored per slot and, unlike the back-off count inside
 * the strategy, NOT rewritten when the block week changes — which is what makes it the durable
 * answer to "is this a main lift".
 *
 * Lives in domain rather than in the builder package because the logging side needs it too: it
 * decides whether a slot's volume is the block's business or the multiplier's.
 */
enum class ProgressionPreset {
    BLOCK_DEFAULT,
    HIT_STANDARD,
    STRAIGHT_SETS,
    NONE,
    CUSTOM,
    DOUBLE_PROGRESSION
}