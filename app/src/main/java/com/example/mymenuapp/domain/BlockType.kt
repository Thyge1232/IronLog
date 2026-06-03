package com.example.mymenuapp.domain

data class WeekConfig(
    val volumeMultiplier: Float,
    val baseRpe: Float,
    val backoffPercent: Float,
    val backoffSets: Int
)

enum class BlockType(val displayName: String) {
    ACCUMULATION("Accumulation") {
        override val maxWeeks = 4
        override fun weekConfig(week: Int): WeekConfig = when (week) {
            1 -> WeekConfig(1.00f, 7.0f, 0.80f, 2)
            2 -> WeekConfig(1.15f, 7.5f, 0.80f, 2)
            3 -> WeekConfig(1.25f, 8.5f, 0.80f, 3)  // RPE tilbage til 8.5 for "effective reps"
            4 -> WeekConfig(0.60f, 7.0f, 0.0f, 0)   // Deload
            else -> WeekConfig(1.00f, 7.0f, 0.80f, 2)
        }
    },
    INTENSIFICATION("Intensification") {
        override val maxWeeks = 3
        override fun weekConfig(week: Int): WeekConfig = when (week) {
            1 -> WeekConfig(0.85f, 8.0f, 0.75f, 1)
            2 -> WeekConfig(0.80f, 8.5f, 0.75f, 1)
            3 -> WeekConfig(0.75f, 9.0f, 0.0f, 0)   // Fjernet backoff for ren Overreach
            else -> WeekConfig(0.85f, 8.0f, 0.75f, 1)
        }
    },
    PEAK("Peak") {
        override val maxWeeks = 3
        override fun weekConfig(week: Int): WeekConfig = when (week) {
            1 -> WeekConfig(0.60f, 8.5f, 0.0f, 0)
            2 -> WeekConfig(0.50f, 9.0f, 0.0f, 0)   // Monotont fald i volumen
            3 -> WeekConfig(0.35f, 9.5f, 0.0f, 0)   // Absolut minimum volumen til test
            else -> WeekConfig(0.60f, 8.5f, 0.0f, 0)
        }
    },
    DELOAD("Deload") {
        override val maxWeeks = 1
        override fun weekConfig(week: Int): WeekConfig = WeekConfig(0.50f, 7.0f, 0.0f, 0)
    };

    abstract val maxWeeks: Int
    abstract fun weekConfig(week: Int): WeekConfig

    companion object {
        fun fromString(value: String?): BlockType =
            entries.find { it.name.equals(value, ignoreCase = true) } ?: INTENSIFICATION
    }
}