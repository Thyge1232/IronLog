package com.example.mymenuapp.domain.ai

import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.ExerciseSlot
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.WorkoutDayTemplate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AiPatchValidatorTest {

    private val bench = Exercise(id = 1L, name = "Bench Press", primaryMuscles = emptyList(), secondaryMuscles = emptyList())
    private val jmPress = Exercise(id = 2L, name = "JM Press Smith", primaryMuscles = emptyList(), secondaryMuscles = emptyList())
    private val squat = Exercise(id = 3L, name = "Back Squat", primaryMuscles = emptyList(), secondaryMuscles = emptyList())
    private val ssbSquat = Exercise(id = 4L, name = "Safety Bar Squat", primaryMuscles = emptyList(), secondaryMuscles = emptyList())

    private val activeProgram = ProgramTemplate(id = 10L, name = "Upper/Lower")
    private val day1 = WorkoutDayTemplate(id = 101L, programId = 10L, name = "Day 1 - Upper", orderIndex = 1)
    private val day2 = WorkoutDayTemplate(id = 102L, programId = 10L, name = "Day 2 - Lower", orderIndex = 2)

    private val slotBench = ExerciseSlot(id = 1001L, workoutDayId = 101L, exerciseId = 1L, orderIndex = 1, targetSets = 3, targetReps = 5)
    private val slotJm = ExerciseSlot(id = 1002L, workoutDayId = 101L, exerciseId = 2L, orderIndex = 2, targetSets = 4, targetReps = 8)
    private val slotSquat = ExerciseSlot(id = 1003L, workoutDayId = 102L, exerciseId = 3L, orderIndex = 1, targetSets = 3, targetReps = 5)
    private val slotBenchDay2 = ExerciseSlot(id = 1004L, workoutDayId = 102L, exerciseId = 1L, orderIndex = 2, targetSets = 3, targetReps = 5)

    private val latestPlannedBench = PlannedExercise(id = 201L, exerciseId = 1L, workoutId = 50L, order = 1, targetSets = 3, targetReps = 5, targetWeight = 100.0, targetRpe = 8.5f)
    private val latestPlannedBenchUpper = latestPlannedBench.copy(id = 202L, targetWeight = 95.0)
    private val latestPlannedBenchLower = latestPlannedBench.copy(id = 203L, workoutId = 60L, targetWeight = 80.0)

    private val context = AiPatchValidator.ValidationContext(
        activeProgram = activeProgram,
        dayTemplates = listOf(day1, day2),
        exerciseSlots = listOf(slotBench, slotJm, slotSquat, slotBenchDay2),
        exercises = listOf(bench, jmPress, squat, ssbSquat),
        latestPlannedExercises = mapOf(1L to latestPlannedBench),
        latestPlannedByDay = mapOf(
            (101L to 1L) to latestPlannedBenchUpper,
            (102L to 1L) to latestPlannedBenchLower
        )
    )

    @Test
    fun validate_adjustTarget_resolvesCorrectly() {
        val patchRaw = AiPatchRaw(
            summary = "Adjust bench target",
            actions = listOf(
                AiActionRaw(
                    type = "ADJUST_TARGET",
                    exercise = "bench press",
                    targetWeightKg = 97.5,
                    targetRpe = 8.0f,
                    reason = "Deload"
                )
            )
        )

        val result = AiPatchValidator.validate(patchRaw, context)
        assertEquals(0, result.unresolvableErrors.size)
        assertEquals(1, result.actions.size)

        val action = result.actions[0] as ValidatedAiAction.AdjustTarget
        assertEquals(1L, action.exerciseId)
        assertEquals("Bench Press", action.exerciseName)
        assertEquals(100.0, action.currentTargetWeight!!, 0.01)
        assertEquals(97.5, action.newTargetWeight!!, 0.01)
        assertEquals(8.0f, action.newTargetRpe!!, 0.01f)
        assertNull(action.slotId)
        assertNull(action.dayId)
    }

    @Test
    fun validate_adjustTargetWithDay_resolvesThatDaysSlot() {
        val patchRaw = AiPatchRaw(
            summary = "Deload bench on lower day",
            actions = listOf(
                AiActionRaw(
                    type = "ADJUST_TARGET",
                    exercise = "Bench Press",
                    day = "Day 2 - Lower",
                    targetWeightKg = 90.0
                )
            )
        )

        val result = AiPatchValidator.validate(patchRaw, context)

        assertEquals(0, result.unresolvableErrors.size)
        val action = result.actions[0] as ValidatedAiAction.AdjustTarget
        assertEquals(1004L, action.slotId)
        assertEquals(102L, action.dayId)
    }

    @Test
    fun validate_adjustTargetWithDay_showsThatDaysPlanAsBeforeValue() {
        val patchRaw = AiPatchRaw(
            summary = "Different bench targets per day",
            actions = listOf(
                AiActionRaw(
                    type = "ADJUST_TARGET",
                    exercise = "Bench Press",
                    day = "Day 1 - Upper",
                    targetWeightKg = 97.5
                ),
                AiActionRaw(
                    type = "ADJUST_TARGET",
                    exercise = "Bench Press",
                    day = "Day 2 - Lower",
                    targetWeightKg = 90.0
                )
            )
        )

        val result = AiPatchValidator.validate(patchRaw, context)

        assertEquals(0, result.unresolvableErrors.size)
        val (upper, lower) = result.actions.map { it as ValidatedAiAction.AdjustTarget }
        assertEquals(95.0, upper.currentTargetWeight!!, 0.01)
        assertEquals(80.0, lower.currentTargetWeight!!, 0.01)
    }

    @Test
    fun validate_adjustTargetUnknownDay_recordsError() {
        val patchRaw = AiPatchRaw(
            summary = "Unknown day",
            actions = listOf(
                AiActionRaw(
                    type = "ADJUST_TARGET",
                    exercise = "Bench Press",
                    day = "Push Day",
                    targetWeightKg = 90.0
                )
            )
        )

        val result = AiPatchValidator.validate(patchRaw, context)

        assertEquals(0, result.actions.size)
        assertEquals(1, result.unresolvableErrors.size)
        assertTrue(result.unresolvableErrors[0].contains("Push Day"))
    }

    @Test
    fun validate_adjustTargetWithDayButNoSlot_recordsError() {
        val patchRaw = AiPatchRaw(
            summary = "Squat on upper day",
            actions = listOf(
                AiActionRaw(
                    type = "ADJUST_TARGET",
                    exercise = "Back Squat",
                    day = "Day 1 - Upper",
                    targetWeightKg = 90.0
                )
            )
        )

        val result = AiPatchValidator.validate(patchRaw, context)

        assertEquals(0, result.actions.size)
        assertEquals(1, result.unresolvableErrors.size)
    }

    @Test
    fun validate_adjustSets_resolvesCorrectly() {
        val patchRaw = AiPatchRaw(
            summary = "Adjust JM Press sets",
            actions = listOf(
                AiActionRaw(
                    type = "ADJUST_SETS",
                    exercise = "JM Press Smith",
                    day = "Upper",
                    targetSets = 3
                )
            )
        )

        val result = AiPatchValidator.validate(patchRaw, context)
        assertEquals(0, result.unresolvableErrors.size)
        assertEquals(1, result.actions.size)

        val action = result.actions[0] as ValidatedAiAction.AdjustSets
        assertEquals(1002L, action.slotId)
        assertEquals("Day 1 - Upper", action.dayName)
        assertEquals(4, action.currentSets)
        assertEquals(3, action.newSets)
    }

    @Test
    fun validate_adjustSetsUnknownDay_recordsError() {
        val patchRaw = AiPatchRaw(
            summary = "Unknown day",
            actions = listOf(
                AiActionRaw(
                    type = "ADJUST_SETS",
                    exercise = "JM Press Smith",
                    day = "Push Day",
                    targetSets = 3
                )
            )
        )

        val result = AiPatchValidator.validate(patchRaw, context)

        assertEquals(0, result.actions.size)
        assertEquals(1, result.unresolvableErrors.size)
        assertTrue(result.unresolvableErrors[0].contains("Push Day"))
    }

    @Test
    fun validate_swapExercise_resolvesCorrectly() {
        val patchRaw = AiPatchRaw(
            summary = "Swap squat for SSB",
            actions = listOf(
                AiActionRaw(
                    type = "SWAP_EXERCISE",
                    currentExercise = "Back Squat",
                    replacementExercise = "Safety Bar Squat",
                    day = "Day 2"
                )
            )
        )

        val result = AiPatchValidator.validate(patchRaw, context)
        assertEquals(0, result.unresolvableErrors.size)
        assertEquals(1, result.actions.size)

        val action = result.actions[0] as ValidatedAiAction.SwapExercise
        assertEquals(1003L, action.slotId)
        assertEquals(3L, action.currentExerciseId)
        assertEquals(4L, action.replacementExerciseId)
        assertEquals("Safety Bar Squat", action.replacementExerciseName)
    }

    @Test
    fun validate_swapExerciseUnknownDay_recordsError() {
        val patchRaw = AiPatchRaw(
            summary = "Unknown day",
            actions = listOf(
                AiActionRaw(
                    type = "SWAP_EXERCISE",
                    currentExercise = "Bench Press",
                    replacementExercise = "JM Press Smith",
                    day = "Push Day"
                )
            )
        )

        val result = AiPatchValidator.validate(patchRaw, context)

        assertEquals(0, result.actions.size)
        assertEquals(1, result.unresolvableErrors.size)
        assertTrue(result.unresolvableErrors[0].contains("Push Day"))
    }

    @Test
    fun validate_unknownExercise_recordsError() {
        val patchRaw = AiPatchRaw(
            summary = "Unknown exercise",
            actions = listOf(
                AiActionRaw(
                    type = "ADJUST_TARGET",
                    exercise = "Super Pec Dec 3000",
                    targetWeightKg = 50.0
                )
            )
        )

        val result = AiPatchValidator.validate(patchRaw, context)
        assertEquals(0, result.actions.size)
        assertEquals(1, result.unresolvableErrors.size)
        assertTrue(result.unresolvableErrors[0].contains("Super Pec Dec 3000"))
    }
}
