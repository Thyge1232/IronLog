// File: com/example/mymenuapp/domain/ProgressionStrategy.kt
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
        val smallestIncrementKg: Float = 2.5f   // Float, ikke Double  // from Exercise.preferredIncrement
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