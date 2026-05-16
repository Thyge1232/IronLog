package com.example.mymenuapp.domain

data class WeekConfig(
    val volumeMultiplier: Float,
    val baseRpe: Float,
    val backoffPercent: Float,
    val backoffSets: Int
)

enum class BlockType(val displayName: String) {
    ACCUMULATION("Accumulation") {
        override fun weekConfig(week: Int): WeekConfig = when (week) {
            1 -> WeekConfig(1.00f, 7.5f, 0.85f, 2)
            2 -> WeekConfig(1.10f, 8.0f, 0.85f, 2)
            3 -> WeekConfig(1.20f, 8.5f, 0.85f, 3)
            4 -> WeekConfig(0.70f, 7.0f, 0.0f, 0)
            else -> WeekConfig(1.00f, 7.5f, 0.85f, 2)
        }
    },
    INTENSIFICATION("Intensification") {
        override fun weekConfig(week: Int): WeekConfig = when (week) {
            1 -> WeekConfig(0.90f, 8.5f, 0.80f, 1)
            2 -> WeekConfig(0.85f, 9.0f, 0.80f, 1)
            3 -> WeekConfig(0.80f, 9.2f, 0.80f, 0)
            else -> WeekConfig(0.90f, 8.5f, 0.80f, 1)
        }
    },
    PEAK("Peak") {
        override fun weekConfig(week: Int): WeekConfig = when (week) {
            1 -> WeekConfig(0.70f, 8.8f, 0.90f, 1)
            2 -> WeekConfig(0.60f, 9.0f, 0.90f, 0)
            3 -> WeekConfig(0.50f, 9.2f, 0.0f, 0)
            else -> WeekConfig(0.70f, 8.8f, 0.90f, 1)
        }
    },
    DELOAD("Deload") {
        override fun weekConfig(week: Int): WeekConfig =
            WeekConfig(0.50f, 7.0f, 0.0f, 0)
    };

    abstract fun weekConfig(week: Int): WeekConfig

    companion object {
        fun fromString(value: String?): BlockType =
            entries.find { it.name.equals(value, ignoreCase = true) } ?: INTENSIFICATION
    }
}