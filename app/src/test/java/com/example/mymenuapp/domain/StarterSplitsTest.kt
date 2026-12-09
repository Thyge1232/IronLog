package com.example.mymenuapp.domain

import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.seed.ExerciseSeedData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StarterSplitsTest {

    private fun resolve(
        spec: StarterSplitSpec,
        exercises: List<Exercise> = ExerciseSeedData.allTemplates,
        blockType: BlockType = BlockType.ACCUMULATION,
        weekInBlock: Int = 1
    ) = StarterSplits.resolveSplitDays(
        spec = spec,
        exercises = exercises,
        nameOf = { it.name },
        incrementOf = { it.preferredIncrementKg },
        isUnbranded = { it.brand == null },
        idOf = { it.id },
        blockType = blockType,
        weekInBlock = weekInBlock
    )

    @Test
    fun `all three starter splits have expected day counts and non-empty slots`() {
        assertEquals(
            listOf(StarterSplitId.FULL_BODY_3D, StarterSplitId.UPPER_LOWER_4D, StarterSplitId.PPL_6D),
            StarterSplits.all.map { it.id }
        )
        assertEquals(3, StarterSplits.fullBody3d.days.size)
        assertEquals(4, StarterSplits.upperLower4d.days.size)
        assertEquals(6, StarterSplits.ppl6d.days.size)
        StarterSplits.all.forEach { split ->
            assertEquals(split.daysPerWeek, split.days.size)
            split.days.forEach { day ->
                assertTrue("${split.id} ${day.name} has slots", day.slots.isNotEmpty())
            }
        }
    }

    @Test
    fun `every exercise name in all starter splits exists in ExerciseSeedData`() {
        val seedNames = ExerciseSeedData.allTemplates
            .map { StarterSplits.normalizeExerciseName(it.name) }
            .toSet()

        StarterSplits.all.forEach { split ->
            split.days.forEach { day ->
                day.slots.forEach { slot ->
                    val normalized = StarterSplits.normalizeExerciseName(slot.exerciseName)
                    assertTrue(
                        "Missing from ExerciseSeedData: '${slot.exerciseName}' in ${split.id}/${day.name}",
                        normalized in seedNames
                    )
                }
            }
        }
    }

    @Test
    fun `resolveSplitDays uses block baseRpe and backoff top-set count for BLOCK_DEFAULT`() {
        val week2Config = BlockType.ACCUMULATION.weekConfig(2)
        val resolved = resolve(
            spec = StarterSplits.fullBody3d,
            blockType = BlockType.ACCUMULATION,
            weekInBlock = 2
        )

        assertEquals(3, resolved.size)
        resolved.forEach { day ->
            assertTrue(day.slots.isNotEmpty())
            day.slots.forEach { slot ->
                assertEquals(week2Config.baseRpe, slot.strategy.targetRpe, 0.001f)
                assertEquals(week2Config.backoffSets, slot.strategy.backoffSetCount)
                assertEquals(week2Config.backoffPercent, slot.strategy.backoffPercentage, 0.001f)
                assertEquals(1, slot.resolvedTargetSets)
                assertEquals(slot.exercise.preferredIncrementKg, slot.strategy.smallestIncrementKg, 0.001f)
            }
        }
    }

    @Test
    fun `resolveSplitDays keeps targetSets when block week has no backoffs`() {
        val deloadConfig = BlockType.DELOAD.weekConfig(1)
        val resolved = resolve(
            spec = StarterSplits.upperLower4d,
            blockType = BlockType.DELOAD,
            weekInBlock = 1
        )

        resolved.flatMap { it.slots }.forEach { slot ->
            assertEquals(deloadConfig.baseRpe, slot.strategy.targetRpe, 0.001f)
            assertEquals(0, slot.strategy.backoffSetCount)
            assertEquals(slot.targetSets, slot.resolvedTargetSets)
        }
    }

    @Test
    fun `resolveSplitDays skips deleted or missing exercises without failing`() {
        val onlyBenchAndSquat = listOf(ExerciseSeedData.benchPress, ExerciseSeedData.barbellSquat)

        val resolved = resolve(
            spec = StarterSplits.fullBody3d,
            exercises = onlyBenchAndSquat
        )

        assertEquals(listOf("Full Body A", "Full Body B", "Full Body C"), resolved.map { it.name })
        assertEquals(
            listOf("Barbell Back Squat", "Flat Barbell Bench Press"),
            resolved[0].slots.map { it.exercise.name }
        )
        assertTrue(resolved[1].slots.isEmpty())
        assertTrue(resolved[2].slots.isEmpty())
    }

    @Test
    fun `resolveSplitDays prefers unbranded exercise when multiple share a name`() {
        val brandedFirst = Exercise(
            id = 5L,
            name = "Seated Shoulder Press",
            primaryMuscles = listOf(MuscleGroup.SHOULDERS),
            equipment = EquipmentType.MACHINE,
            brand = "PRECOR"
        )
        val unbrandedSecond = Exercise(
            id = 23L,
            name = "Seated Shoulder Press",
            primaryMuscles = listOf(MuscleGroup.SHOULDERS),
            equipment = EquipmentType.MACHINE,
            brand = null
        )

        val resolved = resolve(
            spec = StarterSplits.ppl6d,
            exercises = listOf(brandedFirst, unbrandedSecond)
        )
        val pushBSlots = resolved.first { it.name == "Push B" }.slots

        assertEquals(23L, pushBSlots.single().exercise.id)
    }
}
