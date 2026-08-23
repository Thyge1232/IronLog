package com.example.mymenuapp.data.models

import com.example.mymenuapp.domain.BlockType
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * `computeEffectiveTarget` was lifted out of `WorkoutSessionViewModel` when the settings screen
 * needed the same figure (AC3/AC4).
 *
 * Two screens deriving "the effective target" separately is the exact shape of CLAUDE.md rule
 * 12's yearly-axis bug — one number computed twice, agreeing until it quietly does not. These
 * tests pin the shared function so the extraction cannot be undone by a well-meaning inline.
 */
class MuscleGroupTargetTest {

    @Test
    fun `no saved baseline falls back to the default rather than to zero`() {
        assertEquals(
            "a muscle the lifter never edited must use its default, not nothing",
            getDefaultTarget(MuscleGroup.BACK),
            computeEffectiveTarget(MuscleGroup.BACK, baseline = null, volumeMultiplier = null)
        )
    }

    @Test
    fun `a saved baseline of zero is honoured and not mistaken for absent`() {
        // Distinct from the case above on purpose: `baseline ?: default` would be wrong if it
        // were written `if (baseline == 0)`, and a lifter who parks a muscle at its floor is
        // saying something different from one who never touched it.
        assertEquals(2, computeEffectiveTarget(MuscleGroup.BACK, baseline = 0, volumeMultiplier = null))
    }

    @Test
    fun `no active block leaves the baseline unscaled`() {
        assertEquals(9, computeEffectiveTarget(MuscleGroup.CHEST, baseline = 9, volumeMultiplier = null))
    }

    @Test
    fun `the block multiplier scales the baseline`() {
        // Accumulation week 4 is the heaviest week in the cycle.
        val overreach = BlockType.ACCUMULATION.weekConfig(4).volumeMultiplier
        assertEquals(
            Math.round(10 * overreach),
            computeEffectiveTarget(MuscleGroup.BACK, baseline = 10, volumeMultiplier = overreach)
        )
    }

    @Test
    fun `a deload week asks for less than the baseline`() {
        val deload = BlockType.DELOAD.weekConfig(1).volumeMultiplier
        val effective = computeEffectiveTarget(MuscleGroup.BACK, baseline = 10, volumeMultiplier = deload)

        assert(effective < 10) { "a deload multiplier of $deload produced $effective from 10" }
    }

    @Test
    fun `the result never drops below two sets`() {
        // The floor is what stops a light week from printing a target of one or zero for a
        // small muscle — a number that reads as "skip it" rather than "do a little".
        assertEquals(2, computeEffectiveTarget(MuscleGroup.FOREARMS, baseline = 4, volumeMultiplier = 0.1f))
    }

    @Test
    fun `the result never exceeds thirty-six sets`() {
        assertEquals(36, computeEffectiveTarget(MuscleGroup.BACK, baseline = 30, volumeMultiplier = 4.0f))
    }

    @Test
    fun `rounding is to nearest, so a half set does not silently disappear`() {
        // 7 * 1.5 = 10.5 -> 11. Truncation would give 10, which is how a whole set goes missing
        // from a week's plan without anything looking wrong.
        assertEquals(11, computeEffectiveTarget(MuscleGroup.CHEST, baseline = 7, volumeMultiplier = 1.5f))
    }

    @Test
    fun `every muscle group has a default`() {
        // A `when` over an enum that gains a branch-less entry fails to compile, but only if it
        // stays exhaustive; this catches an `else ->` being added to silence that.
        MuscleGroup.entries.forEach { muscle ->
            assert(getDefaultTarget(muscle) > 0) { "$muscle has no sensible default" }
        }
    }

    @Test
    fun `delegation is byte-identical with the legacy formula under auto`() {
        // T8 (D1): kroppen er delegeret til EffectiveWeeklyTarget med RotationFactor.AUTO.
        // Legacy-formlen står inline som orakel — under auto (faktor præcis 1.00f, IEEE-eksakt)
        // må delegationen aldrig flytte et tal, uanset muskel, baseline eller multiplikator.
        val baselines = listOf<Int?>(null, 0, 2, 4, 7, 10, 14, 30)
        val multipliers = listOf<Float?>(null, 0.1f, 0.45f, 1.0f, 1.4f, 4.0f)
        for (muscle in MuscleGroup.entries) {
            for (baseline in baselines) {
                for (multiplier in multipliers) {
                    val legacy = Math.round((baseline ?: getDefaultTarget(muscle)) * (multiplier ?: 1.0f))
                        .coerceIn(2, 36)
                    assertEquals(
                        "$muscle baseline=$baseline multiplier=$multiplier",
                        legacy,
                        computeEffectiveTarget(muscle, baseline, multiplier)
                    )
                }
            }
        }
    }
}
