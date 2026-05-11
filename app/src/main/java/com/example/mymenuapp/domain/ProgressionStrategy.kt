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
        val smallestIncrementKg: Float = 2.5f
    ) : ProgressionStrategy
}
