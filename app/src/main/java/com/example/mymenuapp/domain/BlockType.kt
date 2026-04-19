package com.example.mymenuapp.domain

enum class BlockType(
    val displayName: String,
    val baseRpe: Float,
    val backoffPercent: Float,
    val backoffSets: Int
) {
    ACCUMULATION("Accumulation", 8.0f, 0.85f, 3),
    INTENSIFICATION("Intensification", 9.0f, 0.80f, 2),
    PEAK("Peak", 9.5f, 0.90f, 1),
    DELOAD("Deload", 7.0f, 0.0f, 0);

    companion object {
        fun fromString(value: String?): BlockType {
            return entries.find { it.name.equals(value, ignoreCase = true) }
                ?: INTENSIFICATION
        }
    }
}