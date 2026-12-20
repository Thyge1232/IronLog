package com.example.ironlog.domain

import androidx.compose.runtime.Immutable

@Immutable
data class WeekConfig(
    val volumeMultiplier: Float,
    val baseRpe: Float,
    val backoffPercent: Float,
    val backoffSets: Int
)

// Weekly multipliers scale the baseline target and must average 1.0 across a full cycle.
enum class BlockType(val displayName: String) {
    ACCUMULATION("Accumulation") {
        override val maxWeeks = 4
        override fun weekConfig(week: Int): WeekConfig = when (week) {
            // Week 1: Intro. Conservative start to build momentum.
            1 -> WeekConfig(1.10f, 7.0f, 0.85f, 2)

            // Week 2: Base.
            2 -> WeekConfig(1.25f, 7.5f, 0.85f, 2)

            // Week 3: Push. Volume rises, back-offs increase to 3, and RPE stays in the hypertrophy zone.
            3 -> WeekConfig(1.40f, 7.5f, 0.85f, 3)

            // Week 4: Overreach (heaviest week); a 1.50 multiplier on a baseline of 14 gives 21 sets/week, near MRV for one week before intensification cuts volume.
            4 -> WeekConfig(1.50f, 8.0f, 0.85f, 3)

            else -> WeekConfig(1.25f, 7.0f, 0.85f, 2)
        }
    },
    INTENSIFICATION("Intensification") {
        override val maxWeeks = 3
        override fun weekConfig(week: Int): WeekConfig = when (week) {
            // Week 1: Volume falls below Accumulation's peak, but intensity rises.
            1 -> WeekConfig(1.20f, 8.0f, 0.85f, 2)
            // Week 2: RPE rises, back-offs are cut to 1.
            2 -> WeekConfig(1.05f, 8.5f, 0.85f, 1)
            // Week 3: High CNS load (RPE 9.0), main sets only (0 back-offs).
            3 -> WeekConfig(0.90f, 9.0f, 0.00f, 0)
            else -> WeekConfig(1.20f, 8.0f, 0.85f, 1)
        }
    },
    PEAK("Peak") {
        // Two weeks, not three: taper literature points to 8-14 days with volume cut 40-60% and intensity held; three weeks down to 0.30 would be longer and deeper, and detraining risk rises after about two weeks at very low volume.
        override val maxWeeks = 2
        override fun weekConfig(week: Int): WeekConfig = when (week) {
            // The cut is measured from where the lifter came from (Intensification week 3 = 0.90), not from baseline: 0.55 is -39% and 0.40 is -56%, both within the 40-60% the evidence points to.
            1 -> WeekConfig(0.55f, 8.5f, 0.00f, 0)
            // RPE stops at 9.0 so the lowest-volume week never asks for maximal effort when the lifter should be freshest.
            2 -> WeekConfig(0.40f, 9.0f, 0.00f, 0)
            else -> WeekConfig(0.55f, 8.5f, 0.00f, 0)
        }
    },
    DELOAD("Deload") {
        override val maxWeeks = 1
        override fun weekConfig(week: Int): WeekConfig = WeekConfig(0.50f, 6.5f, 0.00f, 0)
    };


    abstract val maxWeeks: Int
    abstract fun weekConfig(week: Int): WeekConfig

    // Whether this block is meant to lower volume, so a lighter session is the plan working rather than a shortfall; Accumulation is the exception because its multiplier climbs from 1.10 to 1.50.
    val expectsLowerVolume: Boolean
        get() = this != ACCUMULATION
    // Next block after last-week rollover; single source for both advanceToNextWeek and the presentation layer.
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
