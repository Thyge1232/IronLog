package com.example.mymenuapp.domain

enum class BlockType(
    val displayName: String,
    val baseRpe: Float,
    val backoffPercent: Float,
    val backoffSets: Int,
    val volumeMultiplier: Float       // ← NY
) {
    ACCUMULATION("Accumulation", 8.0f, 0.85f, 3, 1.2f),
    INTENSIFICATION("Intensification", 9.0f, 0.80f, 2, 1.0f),
    PEAK("Peak", 9.5f, 0.90f, 1, 0.7f),
    DELOAD("Deload", 7.0f, 0.0f, 0, 0.4f);

    companion object {
        fun fromString(value: String?): BlockType =
            entries.find { it.name.equals(value, ignoreCase = true) } ?: INTENSIFICATION
    }
}