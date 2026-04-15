// File: com/example/mymenuapp/domain/ProgressionStrategy.kt
package com.example.mymenuapp.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
sealed interface ProgressionStrategy {

    @Serializable
    @SerialName("rpe_auto")
    data class RpeAuto(
        val targetRpe: Float,           // e.g., 8.0
        val targetReps: Int,            // e.g., 8
        val backoffPercentage: Float,   // e.g., 0.85
        val backoffSetCount: Int,       // e.g., 2
        val smallestIncrementKg: Float  // from Exercise.preferredIncrement
    ) : ProgressionStrategy

    // Flere strategier kan tilføjes her (Linear, 5/3/1, DUP)
    @Serializable
    @SerialName("linear")
    data class Linear(
        val incrementKg: Float,
        val targetReps: Int,
        val deloadEveryNWeeks: Int = 4
    ) : ProgressionStrategy

    // ... (andre presets som FiveThreeOne, Dup kan udelades i V1)
}