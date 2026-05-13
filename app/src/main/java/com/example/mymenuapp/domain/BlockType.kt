package com.example.mymenuapp.domain

enum class BlockType(
    val displayName: String,
    val baseRpe: Float,
    val backoffPercent: Float,
    val backoffSets: Int,
    val volumeMultiplier: Float
) {
    ACCUMULATION("Accumulation", 8.0f, 0.85f, 3, 1.2f),
    INTENSIFICATION("Intensification", 9.0f, 0.80f, 2, 0.9f),
    PEAK("Peak", 9.5f, 0.90f, 1, 0.6f),
    DELOAD("Deload", 7.0f, 0.0f, 0, 0.5f);

    companion object {
        fun fromString(value: String?): BlockType =
            entries.find { it.name.equals(value, ignoreCase = true) } ?: INTENSIFICATION
    }
}