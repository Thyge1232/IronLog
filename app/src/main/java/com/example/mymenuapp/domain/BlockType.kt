package com.example.mymenuapp.domain

import androidx.compose.runtime.Immutable

@Immutable
data class WeekConfig(
    val volumeMultiplier: Float,
    val baseRpe: Float,
    val backoffPercent: Float,
    val backoffSets: Int
)

/**
 * The multipliers scale the user's weekly baseline target, which is defined as the volume they
 * should average. That only holds if the multipliers themselves average 1.0 across a full cycle —
 * and they did not: the old set summed to 7.90 over eleven weeks, a mean of 0.72, so a baseline of
 * 12 was really asking for 8.6 sets a week. Baseline was in practice the top of Accumulation
 * rather than the average of anything.
 *
 * Correcting that forces the working weeks above 1.0, because three of the ten weeks are taper or
 * deload and pull hard on the mean. The current set sums to 9.85 over ten weeks (0.985), pinned by
 * BlockTypeTest so it cannot drift back.
 */
enum class BlockType(val displayName: String) {
    ACCUMULATION("Accumulation") {
        override val maxWeeks = 4
        override fun weekConfig(week: Int): WeekConfig = when (week) {
            // Uge 1: Intro. Konservativ start for at bygge momentum.
            1 -> WeekConfig(1.10f, 7.0f, 0.85f, 2)

            // Uge 2: Base.
            2 -> WeekConfig(1.25f, 7.5f, 0.85f, 2)

            // Uge 3: Push. Volumen øges, back-offs stiger til 3. RPE holdes i hypertrofi-zonen.
            3 -> WeekConfig(1.40f, 7.5f, 0.85f, 3)

            // Uge 4: Overreach (tungeste uge). På baseline 14 giver 1.50 21 sæt/uge — MRV-enden,
            // hvilket er hensigten for præcis én uge før intensiveringen skærer volumen.
            4 -> WeekConfig(1.50f, 8.0f, 0.85f, 3)

            else -> WeekConfig(1.25f, 7.0f, 0.85f, 2)
        }
    },
    INTENSIFICATION("Intensification") {
        override val maxWeeks = 3
        override fun weekConfig(week: Int): WeekConfig = when (week) {
            // Uge 1: Volumen falder under Accumulations top, men intensitet skrues op.
            1 -> WeekConfig(1.20f, 8.0f, 0.85f, 2)
            // Uge 2: RPE presses, back-offs skæres til 1.
            2 -> WeekConfig(1.05f, 8.5f, 0.85f, 1)
            // Uge 3: Høj CNS-belastning (RPE 9.0), kun hovedsæt (0 back-offs).
            3 -> WeekConfig(0.90f, 9.0f, 0.00f, 0)
            else -> WeekConfig(1.20f, 8.0f, 0.85f, 1)
        }
    },
    PEAK("Peak") {
        // To uger, ikke tre. Taper-litteraturen peger på 8-14 dage med volumen skåret 40-60 % og
        // intensiteten holdt; tre uger ned til 0.30 var både længere og dybere end det, og
        // detræningsrisikoen stiger efter ca. to uger på meget lav volumen.
        override val maxWeeks = 2
        override fun weekConfig(week: Int): WeekConfig = when (week) {
            // Skæringen måles mod det man kom fra (INT uge 3 = 0.90), ikke mod baseline:
            // 0.55 er -39 %, 0.40 er -56 %. Begge inden for de 40-60 % evidensen peger på.
            1 -> WeekConfig(0.55f, 8.5f, 0.00f, 0)
            // RPE stopper ved 9.0. Den gamle uge 3 lagde RPE 9.5 oven i den laveste volumen —
            // maksimal indsats præcis når man helst skal være friskest.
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

    /**
     * Whether this block is meant to take volume down, and a session coming in lighter than the
     * last one is therefore the plan working rather than a shortfall.
     *
     * Accumulation is the exception: its multiplier climbs 1.10 → 1.50, so a drop there is a
     * signal, not an expectation. The post-session screen used to say "Lower volume = expected
     * here" across Accumulation and Intensification alike — reassuring the lifter in the one
     * block where the fall meant something was wrong, and staying silent through Peak and
     * Deload, where it is most expected of all.
     */
    val expectsLowerVolume: Boolean
        get() = this != ACCUMULATION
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
