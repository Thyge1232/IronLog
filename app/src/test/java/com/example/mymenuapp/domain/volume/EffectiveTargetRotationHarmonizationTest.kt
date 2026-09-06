package com.example.mymenuapp.domain.volume

import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.computeEffectiveTarget
import com.example.mymenuapp.data.models.getDefaultTarget
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.RotationCalculator
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Verificerer harmoniseringen af target-beregninger på tværs af Planned Volume (VolumeCockpit),
 * Analytics (Muscle Balance heatmap) og WorkoutSession (RotationVolumeBar).
 *
 * Fjerner to-trins afrundingsfejlen (pre-round to Int -> scaleWeeklyTarget), som gav 1 sæt for lidt
 * i rotationer længere end 7 dage (f.eks. 8 dages rotation i Peak uge 2).
 */
class EffectiveTargetRotationHarmonizationTest {

    private val peakWeek2Multiplier = BlockType.PEAK.weekConfig(2).volumeMultiplier // 0.40f

    @Test
    fun `peak week 2 with 8-day rotation produces harmonized targets without shortfall`() {
        // Peak Wk 2 (0.40f) over 8 dages rotation (faktor 1.14f):
        // Back (10): 10 * 0.40 * 1.14 = 4.56 -> 5
        // Chest/Shoulders/Quads/Hamstrings (8): 8 * 0.40 * 1.14 = 3.648 -> 4
        // Glutes/Biceps/Triceps (6): 6 * 0.40 * 1.14 = 2.736 -> 3
        // Calves/Core (5): 5 * 0.40 * 1.14 = 2.28 -> 2

        assertEquals(5, computeEffectiveTarget(MuscleGroup.BACK, baseline = null, volumeMultiplier = peakWeek2Multiplier, rotationDays = 8))
        assertEquals(4, computeEffectiveTarget(MuscleGroup.CHEST, baseline = null, volumeMultiplier = peakWeek2Multiplier, rotationDays = 8))
        assertEquals(4, computeEffectiveTarget(MuscleGroup.SHOULDERS, baseline = null, volumeMultiplier = peakWeek2Multiplier, rotationDays = 8))
        assertEquals(4, computeEffectiveTarget(MuscleGroup.QUADS, baseline = null, volumeMultiplier = peakWeek2Multiplier, rotationDays = 8))
        assertEquals(4, computeEffectiveTarget(MuscleGroup.HAMSTRINGS, baseline = null, volumeMultiplier = peakWeek2Multiplier, rotationDays = 8))
        assertEquals(3, computeEffectiveTarget(MuscleGroup.GLUTES, baseline = null, volumeMultiplier = peakWeek2Multiplier, rotationDays = 8))
        assertEquals(3, computeEffectiveTarget(MuscleGroup.BICEPS, baseline = null, volumeMultiplier = peakWeek2Multiplier, rotationDays = 8))
        assertEquals(3, computeEffectiveTarget(MuscleGroup.TRICEPS, baseline = null, volumeMultiplier = peakWeek2Multiplier, rotationDays = 8))
        assertEquals(2, computeEffectiveTarget(MuscleGroup.CALVES, baseline = null, volumeMultiplier = peakWeek2Multiplier, rotationDays = 8))
        assertEquals(2, computeEffectiveTarget(MuscleGroup.CORE, baseline = null, volumeMultiplier = peakWeek2Multiplier, rotationDays = 8))
    }

    @Test
    fun `counterfactual proof - legacy two-step rounding causes one set shortfall`() {
        // Bevis på den fejl der blev fjernet:
        // Tidligere regnede Analytics og WorkoutSession:
        // 1) weekly = computeEffectiveTarget(muscle, baseline, 0.40f) [afrundet til Int med 1.0f]
        // 2) scaled = RotationCalculator.scaleWeeklyTarget(weekly, 8)
        val chestPreRounded = computeEffectiveTarget(MuscleGroup.CHEST, baseline = null, volumeMultiplier = peakWeek2Multiplier)
        assertEquals(3, chestPreRounded) // 8 * 0.40 = 3.2 -> 3
        val chestLegacyScaled = RotationCalculator.scaleWeeklyTarget(chestPreRounded, lengthDays = 8)
        assertEquals(3, chestLegacyScaled) // 3 * 8/7 = 3.43 -> 3 (1 sæt for lidt! Harmoniseret er 4)

        val glutesPreRounded = computeEffectiveTarget(MuscleGroup.GLUTES, baseline = null, volumeMultiplier = peakWeek2Multiplier)
        assertEquals(2, glutesPreRounded) // 6 * 0.40 = 2.4 -> 2
        val glutesLegacyScaled = RotationCalculator.scaleWeeklyTarget(glutesPreRounded, lengthDays = 8)
        assertEquals(2, glutesLegacyScaled) // 2 * 8/7 = 2.29 -> 2 (1 sæt for lidt! Harmoniseret er 3)
    }

    @Test
    fun `harmonized targets are 100 percent consistent with PlannedVolumeCalculator computeLedger and EffectiveWeeklyTarget`() {
        val days = (0 until 6).map { DayInput(it.toLong(), "Day $it", it, isRestDay = false) } +
                listOf(
                    DayInput(6L, "Rest 1", 6, isRestDay = true),
                    DayInput(7L, "Rest 2", 7, isRestDay = true)
                )
        val inputs = ProgramVolumeInputs(
            days = days,
            slots = emptyList(),
            restDaysPerRotation = 2,
            blockType = BlockType.PEAK,
            weekInBlock = 2,
            hiddenMuscles = emptySet()
        )
        val customBaselines = mapOf(
            MuscleGroup.BACK to 14,
            MuscleGroup.CHEST to 12,
            MuscleGroup.GLUTES to 9
        )
        val cycleWeek = CyclePlan.cycle.first { it.block == BlockType.PEAK && it.weekInBlock == 2 }
        val ledger = PlannedVolumeCalculator.computeLedger(inputs, customBaselines, cycleWeek)

        for (row in ledger) {
            val muscle = row.muscle
            val baseline = customBaselines[muscle]
            val fromComputeEffectiveTarget = computeEffectiveTarget(
                muscle = muscle,
                baseline = baseline,
                volumeMultiplier = cycleWeek.multiplier,
                rotationDays = 8
            )
            val fromEffectiveWeeklyTarget = EffectiveWeeklyTarget.effective(
                rawBaseline = baseline,
                defaultBaseline = getDefaultTarget(muscle),
                volumeMultiplier = cycleWeek.multiplier,
                rotationFactor = RotationFactor.of(8)
            ).target

            assertEquals("Consistency for $muscle (EffectiveWeeklyTarget vs computeEffectiveTarget)",
                fromEffectiveWeeklyTarget, fromComputeEffectiveTarget)
            assertEquals("Consistency for $muscle (LedgerRow.chain.target vs computeEffectiveTarget)",
                row.chain.target, fromComputeEffectiveTarget)
        }
    }

    @Test
    fun `standard 7-day rotation and auto remain byte-identical with legacy formula`() {
        val baselines = listOf<Int?>(null, 0, 2, 4, 6, 8, 10, 14, 25)
        val multipliers = listOf<Float?>(null, 0.40f, 0.55f, 1.0f, 1.25f)

        for (muscle in MuscleGroup.entries) {
            for (baseline in baselines) {
                for (multiplier in multipliers) {
                    val legacy = Math.round((baseline ?: getDefaultTarget(muscle)) * (multiplier ?: 1.0f))
                        .coerceIn(2, 36)

                    // 1. computeEffectiveTarget uden rotation (default AUTO)
                    assertEquals(
                        "$muscle baseline=$baseline mult=$multiplier default AUTO",
                        legacy,
                        computeEffectiveTarget(muscle, baseline, multiplier)
                    )

                    // 2. computeEffectiveTarget med rotationDays = 7
                    assertEquals(
                        "$muscle baseline=$baseline mult=$multiplier rotationDays=7",
                        legacy,
                        computeEffectiveTarget(muscle, baseline, multiplier, rotationDays = 7)
                    )

                    // 3. computeEffectiveTarget med RotationFactor.AUTO
                    assertEquals(
                        "$muscle baseline=$baseline mult=$multiplier RotationFactor.AUTO",
                        legacy,
                        computeEffectiveTarget(muscle, baseline, multiplier, rotationFactor = RotationFactor.AUTO)
                    )

                    // 4. computeEffectiveTarget med RotationFactor.of(7)
                    assertEquals(
                        "$muscle baseline=$baseline mult=$multiplier RotationFactor.of(7)",
                        legacy,
                        computeEffectiveTarget(muscle, baseline, multiplier, rotationFactor = RotationFactor.of(7))
                    )
                }
            }
        }
    }
}
