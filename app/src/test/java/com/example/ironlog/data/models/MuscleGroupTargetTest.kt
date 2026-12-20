package com.example.ironlog.data.models

import com.example.ironlog.domain.BlockType
import org.junit.Assert.assertEquals
import org.junit.Test

// Shared computation of the effective target extracted from WorkoutSessionViewModel so two screens agree on one number instead of deriving it separately.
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
        // Distinct from the case above on purpose: baseline ?: default would be wrong if written as if (baseline == 0), since parking a muscle at its floor differs from never touching it.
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
        // The floor stops a light week from printing a target of one or zero for a small muscle, which reads as "skip it".
        assertEquals(2, computeEffectiveTarget(MuscleGroup.CALVES, baseline = 4, volumeMultiplier = 0.1f))
    }

    @Test
    fun `the result never exceeds thirty-six sets`() {
        assertEquals(36, computeEffectiveTarget(MuscleGroup.BACK, baseline = 30, volumeMultiplier = 4.0f))
    }

    @Test
    fun `rounding is to nearest, so a half set does not silently disappear`() {
        // 7 * 1.5 = 10.5 -> 11; truncation would give 10 and silently drop a set from the week's plan.
        assertEquals(11, computeEffectiveTarget(MuscleGroup.CHEST, baseline = 7, volumeMultiplier = 1.5f))
    }

    @Test
    fun `every muscle group has a default`() {
        // An enum `when` that gains a branch-less entry fails to compile only if exhaustive; this catches an added `else ->` silencing that.
        MuscleGroup.entries.forEach { muscle ->
            assert(getDefaultTarget(muscle) > 0) { "$muscle has no sensible default" }
        }
    }

    @Test
    fun `delegation is byte-identical with the legacy formula under auto`() {
        // Body is delegated to EffectiveWeeklyTarget with RotationFactor.AUTO; the legacy formula is an inline oracle under auto (factor exactly 1.00f), so delegation must never move a number for any muscle, baseline or multiplier.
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
