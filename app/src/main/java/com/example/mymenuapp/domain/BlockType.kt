package com.example.mymenuapp.domain

import androidx.compose.runtime.Immutable

@Immutable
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
            // Uge 1: Intro. Konservativ start for at bygge momentum.
            1 -> WeekConfig(0.90f, 7.0f, 0.85f, 2)

            // Uge 2: Base. Normal volumen.
            2 -> WeekConfig(1.00f, 7.5f, 0.85f, 2)

            // Uge 3: Push. Volumen øges, back-offs stiger til 3. RPE holdes i hypertrofi-zonen.
            3 -> WeekConfig(1.10f, 7.5f, 0.85f, 3)

            // Uge 4: Overreach (Tungeste uge). Max volumen og RPE peak for denne blok.
            4 -> WeekConfig(1.20f, 8.0f, 0.85f, 3)

            else -> WeekConfig(1.00f, 7.0f, 0.85f, 2)
        }
    },
    INTENSIFICATION("Intensification") {
        override val maxWeeks = 3
        override fun weekConfig(week: Int): WeekConfig = when (week) {
            // Uge 1: Volumen falder under base (0.80x), men intensitet skrues op.
            1 -> WeekConfig(0.80f, 8.0f, 0.85f, 2)
            // Uge 2: RPE presses, back-offs skæres til 1.
            2 -> WeekConfig(0.70f, 8.5f, 0.85f, 1)
            // Uge 3: Høj CNS-belastning (RPE 9.0), kun hovedsæt (0 back-offs).
            3 -> WeekConfig(0.60f, 9.0f, 0.00f, 0)
            else -> WeekConfig(0.80f, 8.0f, 0.85f, 1)
        }
    },
    PEAK("Peak") {
        override val maxWeeks = 3
        override fun weekConfig(week: Int): WeekConfig = when (week) {
            // Ren taper-protokol. Linært fald i volumen (0.5->0.3) for CNS superkompensation.
            1 -> WeekConfig(0.50f, 8.5f, 0.00f, 0)
            2 -> WeekConfig(0.40f, 9.0f, 0.00f, 0)
            3 -> WeekConfig(0.30f, 9.5f, 0.00f, 0)
            else -> WeekConfig(0.50f, 8.5f, 0.00f, 0)
        }
    },
    DELOAD("Deload") {
        override val maxWeeks = 1
        override fun weekConfig(week: Int): WeekConfig = WeekConfig(0.40f, 6.5f, 0.00f, 0)
    };


    abstract val maxWeeks: Int
    abstract fun weekConfig(week: Int): WeekConfig
    // ADV-01 SSOT: block that follows this one on last-week rollover. Single source for
    // both the mutation (advanceToNextWeek) and the presentation layer.
    fun nextBlock(): BlockType = when (this) {
        ACCUMULATION -> INTENSIFICATION
        INTENSIFICATION -> PEAK
        PEAK -> DELOAD
        DELOAD -> ACCUMULATION
    }
    companion object {
        fun fromString(value: String?): BlockType =
            entries.find { it.name.equals(value, ignoreCase = true) } ?: ACCUMULATION
    }
}
