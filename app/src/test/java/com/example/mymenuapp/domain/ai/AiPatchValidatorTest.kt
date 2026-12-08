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
    private val legPressMatrix = Exercise(id = 5L, name = "Leg Press", brand = "MATRIX")
    private val legPressGym80 = Exercise(id = 6L, name = "Leg Press", brand = "GYM80")

    private val activeProgram = ProgramTemplate(id = 10L, name = "Upper/Lower")
    private val day1 = WorkoutDayTemplate(id = 101L, programId = 10L, name = "Day 1 - Upper", orderIndex = 1)
    private val day2 = WorkoutDayTemplate(id = 102L, programId = 10L, name = "Day 2 - Lower", orderIndex = 2)

    private val slotBench = ExerciseSlot(id = 1001L, workoutDayId = 101L, exerciseId = 1L, orderIndex = 1, targetSets = 3, targetReps = 5)
    private val slotJm = ExerciseSlot(id = 1002L, workoutDayId = 101L, exerciseId = 2L, orderIndex = 2, targetSets = 4, targetReps = 8, progressionPreset = "CUSTOM")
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
        latestPlannedByDay = mapOf(
            (101L to 1L) to latestPlannedBenchUpper,
            (102L to 1L) to latestPlannedBenchLower
        )
    )

    @Test
    fun validate_adjustTargetWithoutDay_isRejectedWithAReason() {
        val patchRaw = AiPatchRaw(
            summary = "Adjust bench target",
            actions = listOf(
                AiActionRaw(
                    type = "ADJUST_TARGET",
                    exercise = "bench press",
                    targetWeightKg = 97.5
                )
            )
        )

        val result = AiPatchValidator.validate(patchRaw, context)

        assertEquals("a day-less target would rewrite every day", 0, result.actions.size)
        val error = result.unresolvableErrors.single()
        assertTrue(error, error.contains("ADJUST_TARGET"))
        assertTrue(error, error.contains("day"))
        assertTrue(error, error.contains("every day"))
    }

    @Test
    fun validate_adjustTarget_resolvesCorrectly() {
        val patchRaw = AiPatchRaw(
            summary = "Adjust bench target",
            actions = listOf(
                AiActionRaw(
                    type = "ADJUST_TARGET",
                    exercise = "bench press",
                    day = "Day 1 - Upper",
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
        assertEquals(95.0, action.currentTargetWeight!!, 0.01)
        assertEquals(97.5, action.newTargetWeight!!, 0.01)
        assertEquals(8.0f, action.newTargetRpe!!, 0.01f)
        assertEquals(1001L, action.slotId)
        assertEquals(101L, action.dayId)
        assertEquals("Day 1 - Upper", action.dayName)
    }

    @Test
    fun validate_adjustTargetWithoutCompletedPlan_showsTheDaySlotAsBeforeValue() {
        val withSlotTarget = context.copy(
            exerciseSlots = context.exerciseSlots.map {
                if (it.id == 1001L) it.copy(targetWeight = 90.0, targetRpe = 7.5f) else it
            },
            latestPlannedByDay = emptyMap()
        )
        val patchRaw = AiPatchRaw(
            actions = listOf(
                AiActionRaw(
                    type = "ADJUST_TARGET",
                    exercise = "Bench Press",
                    day = "Day 1 - Upper",
                    targetWeightKg = 95.0
                )
            )
        )

        val result = AiPatchValidator.validate(patchRaw, withSlotTarget)

        // "Before −" made an unchanged field look like an unknown one.
        val action = result.actions.single() as ValidatedAiAction.AdjustTarget
        assertEquals(90.0, action.currentTargetWeight!!, 0.01)
        assertEquals(slotBench.targetReps, action.currentTargetReps)
        assertEquals(7.5f, action.currentTargetRpe!!, 0.01f)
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
    fun validate_adjustSets_whenSetsAreLockedByBlockDefault_isRejected() {
        val lockedSlot = slotBench.copy(progressionPreset = "BLOCK_DEFAULT", progressionStrategyJson = """{"type":"RpeAuto","targetRpe":8.0,"targetReps":8,"backoffPercentage":0.85,"backoffSetCount":2,"smallestIncrementKg":2.5}""")
        val lockedContext = context.copy(
            exerciseSlots = listOf(lockedSlot, slotJm, slotSquat, slotBenchDay2)
        )
        val patchRaw = AiPatchRaw(
            summary = "Adjust locked bench sets",
            actions = listOf(
                AiActionRaw(
                    type = "ADJUST_SETS",
                    exercise = "Bench Press",
                    day = "Day 1 - Upper",
                    targetSets = 4
                )
            )
        )

        val result = AiPatchValidator.validate(patchRaw, lockedContext)
        assertEquals(0, result.actions.size)
        assertEquals(1, result.unresolvableErrors.size)
        assertTrue(result.unresolvableErrors[0].contains("sets are locked by the back-off strategy"))
    }

    @Test
    fun validate_adjustSets_whenSetsAreLockedByBackoffStrategy_isRejected() {
        val strategyWithBackoffs = """{"type":"RpeAuto","targetRpe":8.0,"targetReps":8,"backoffPercentage":0.85,"backoffSetCount":2,"smallestIncrementKg":2.5}"""
        val lockedSlot = slotBench.copy(
            progressionPreset = "CUSTOM",
            progressionStrategyJson = strategyWithBackoffs
        )
        val lockedContext = context.copy(
            exerciseSlots = listOf(lockedSlot, slotJm, slotSquat, slotBenchDay2)
        )
        val patchRaw = AiPatchRaw(
            summary = "Adjust locked bench sets",
            actions = listOf(
                AiActionRaw(
                    type = "ADJUST_SETS",
                    exercise = "Bench Press",
                    day = "Day 1 - Upper",
                    targetSets = 4
                )
            )
        )

        val result = AiPatchValidator.validate(patchRaw, lockedContext)
        assertEquals(0, result.actions.size)
        assertEquals(1, result.unresolvableErrors.size)
        assertTrue(result.unresolvableErrors[0].contains("sets are locked by the back-off strategy"))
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
                    day = "Day 1 - Upper",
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
                    day = "Day 2 - Lower"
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

    // ── numeric guards: a patch may not write a number outside the app's ranges ──

    @Test
    fun validate_adjustTargetNumbersOutsideRanges_recordsError() {
        val invalid = listOf(
            AiActionRaw(type = "ADJUST_TARGET", exercise = "Bench Press", day = "Day 1 - Upper", targetWeightKg = 0.4),
            AiActionRaw(type = "ADJUST_TARGET", exercise = "Bench Press", day = "Day 1 - Upper", targetWeightKg = 500.5),
            AiActionRaw(type = "ADJUST_TARGET", exercise = "Bench Press", day = "Day 1 - Upper", targetReps = 0),
            AiActionRaw(type = "ADJUST_TARGET", exercise = "Bench Press", day = "Day 1 - Upper", targetReps = 101),
            AiActionRaw(type = "ADJUST_TARGET", exercise = "Bench Press", day = "Day 1 - Upper", targetRpe = 0.9f),
            AiActionRaw(type = "ADJUST_TARGET", exercise = "Bench Press", day = "Day 1 - Upper", targetRpe = 10.1f)
        )

        invalid.forEach { action ->
            val result = AiPatchValidator.validate(AiPatchRaw(actions = listOf(action)), context)
            assertEquals("accepted $action", 0, result.actions.size)
            assertEquals("no error for $action", 1, result.unresolvableErrors.size)
        }
    }

    @Test
    fun validate_adjustTargetNumbersAtRangeEdges_areAccepted() {
        val edges = listOf(
            AiActionRaw(type = "ADJUST_TARGET", exercise = "Bench Press", day = "Day 1 - Upper", targetWeightKg = 0.5),
            AiActionRaw(type = "ADJUST_TARGET", exercise = "Bench Press", day = "Day 1 - Upper", targetWeightKg = 500.0),
            AiActionRaw(type = "ADJUST_TARGET", exercise = "Bench Press", day = "Day 1 - Upper", targetReps = 1),
            AiActionRaw(type = "ADJUST_TARGET", exercise = "Bench Press", day = "Day 1 - Upper", targetReps = 100),
            AiActionRaw(type = "ADJUST_TARGET", exercise = "Bench Press", day = "Day 1 - Upper", targetRpe = 1.0f),
            AiActionRaw(type = "ADJUST_TARGET", exercise = "Bench Press", day = "Day 1 - Upper", targetRpe = 10.0f)
        )

        val result = AiPatchValidator.validate(AiPatchRaw(actions = edges), context)

        assertEquals(0, result.unresolvableErrors.size)
        assertEquals(edges.size, result.actions.size)
    }

    @Test
    fun validate_adjustTargetWithoutWeight_isAcceptedAsNoChange() {
        val patchRaw = AiPatchRaw(
            actions = listOf(
                AiActionRaw(
                    type = "ADJUST_TARGET",
                    exercise = "Bench Press",
                    day = "Day 1 - Upper",
                    targetReps = 6
                )
            )
        )

        val result = AiPatchValidator.validate(patchRaw, context)

        assertEquals(0, result.unresolvableErrors.size)
        val action = result.actions.single() as ValidatedAiAction.AdjustTarget
        assertNull("null kg must mean 'leave the weight alone', not zero", action.newTargetWeight)
        assertEquals(6, action.newTargetReps)
    }

    @Test
    fun validate_adjustSetsMissingTargetSets_recordsError() {
        val patchRaw = AiPatchRaw(
            actions = listOf(
                AiActionRaw(type = "ADJUST_SETS", exercise = "Bench Press", day = "Day 1 - Upper")
            )
        )

        val result = AiPatchValidator.validate(patchRaw, context)

        assertEquals(0, result.actions.size)
        assertEquals(1, result.unresolvableErrors.size)
        assertTrue(result.unresolvableErrors[0].contains("targetSets"))
    }

    @Test
    fun validate_adjustSetsOutsideRange_recordsError() {
        listOf(0, 21).forEach { sets ->
            val patchRaw = AiPatchRaw(
                actions = listOf(
                    AiActionRaw(
                        type = "ADJUST_SETS",
                        exercise = "Bench Press",
                        day = "Day 1 - Upper",
                        targetSets = sets
                    )
                )
            )

            val result = AiPatchValidator.validate(patchRaw, context)

            assertEquals("accepted $sets sets", 0, result.actions.size)
            assertEquals("no error for $sets sets", 1, result.unresolvableErrors.size)
        }
    }

    @Test
    fun validate_adjustSetsBlankDay_recordsError() {
        val patchRaw = AiPatchRaw(
            actions = listOf(
                AiActionRaw(type = "ADJUST_SETS", exercise = "Bench Press", day = " ", targetSets = 4)
            )
        )

        val result = AiPatchValidator.validate(patchRaw, context)

        assertEquals(0, result.actions.size)
        assertEquals(1, result.unresolvableErrors.size)
        assertTrue(result.unresolvableErrors[0].contains("day"))
    }

    // ── identity: exact normalized brand and day, never a contains match ─────

    @Test
    fun validate_partialDayName_doesNotFuzzyMatch() {
        val patchRaw = AiPatchRaw(
            actions = listOf(
                AiActionRaw(type = "ADJUST_SETS", exercise = "JM Press Smith", day = "Upper", targetSets = 3)
            )
        )

        val result = AiPatchValidator.validate(patchRaw, context)

        assertEquals(0, result.actions.size)
        assertEquals(1, result.unresolvableErrors.size)
    }

    @Test
    fun validate_brandedExercise_matchesExactDisplayName() {
        val brandedContext = context.copy(
            exercises = context.exercises + legPressMatrix + legPressGym80,
            exerciseSlots = context.exerciseSlots + ExerciseSlot(
                id = 1005L,
                workoutDayId = day1.id,
                exerciseId = legPressMatrix.id,
                orderIndex = 3
            )
        )
        val patchRaw = AiPatchRaw(
            actions = listOf(
                AiActionRaw(
                    type = "ADJUST_TARGET",
                    exercise = "Leg Press · MATRIX",
                    day = "Day 1 - Upper",
                    targetWeightKg = 100.0
                )
            )
        )

        val result = AiPatchValidator.validate(patchRaw, brandedContext)

        assertEquals(0, result.unresolvableErrors.size)
        assertEquals(5L, (result.actions.single() as ValidatedAiAction.AdjustTarget).exerciseId)
    }

    @Test
    fun validate_bareNameWithTwoBrands_recordsError() {
        val brandedContext = context.copy(exercises = context.exercises + legPressMatrix + legPressGym80)
        val patchRaw = AiPatchRaw(
            actions = listOf(
                AiActionRaw(
                    type = "ADJUST_TARGET",
                    exercise = "Leg Press",
                    day = "Day 1 - Upper",
                    targetWeightKg = 100.0
                )
            )
        )

        val result = AiPatchValidator.validate(patchRaw, brandedContext)

        assertEquals(0, result.actions.size)
        assertEquals(1, result.unresolvableErrors.size)
        assertTrue(result.unresolvableErrors[0].contains("Leg Press"))
    }

    @Test
    fun validate_oneInvalidAndOneValidAction_keepsTheValidAction() {
        val patchRaw = AiPatchRaw(
            actions = listOf(
                AiActionRaw(type = "ADJUST_SETS", exercise = "Bench Press", day = "Day 1 - Upper", targetSets = 0),
                AiActionRaw(type = "ADJUST_TARGET", exercise = "Bench Press", day = "Day 1 - Upper", targetWeightKg = 97.5)
            )
        )

        val result = AiPatchValidator.validate(patchRaw, context)

        assertEquals(1, result.actions.size)
        assertEquals(97.5, (result.actions.single() as ValidatedAiAction.AdjustTarget).newTargetWeight!!, 0.01)
        assertEquals(1, result.unresolvableErrors.size)
    }

    // ── the "before" column is the number Today shows ────────────────────────

    @Test
    fun validate_adjustTargetWithACompleteNextTarget_showsTheNumberTodayShows() {
        // Today shows the next-session triple when it is complete (ExerciseGridCard.kt:145), even
        // when the slot still prescribes an older weight; the preview must not name a third number.
        val withNextTarget = context.copy(
            exerciseSlots = context.exerciseSlots.map {
                if (it.id == 1001L) it.copy(targetWeight = 90.0, targetRpe = 7.5f) else it
            },
            latestPlannedByDay = mapOf(
                (101L to 1L) to latestPlannedBenchUpper.copy(
                    targetWeight = 90.0,
                    targetRpe = 7.5f,
                    nextSessionTargetWeight = 102.5,
                    nextSessionTargetReps = 5,
                    nextSessionTargetRpe = 8f,
                )
            )
        )
        val patchRaw = AiPatchRaw(
            actions = listOf(
                AiActionRaw(
                    type = "ADJUST_TARGET",
                    exercise = "Bench Press",
                    day = "Day 1 - Upper",
                    targetWeightKg = 100.0
                )
            )
        )

        val action = AiPatchValidator.validate(patchRaw, withNextTarget)
            .actions.single() as ValidatedAiAction.AdjustTarget

        assertEquals("Today prints the computed target, not the slot's old 90.0", 102.5, action.currentTargetWeight!!, 0.01)
        assertEquals(5, action.currentTargetReps)
        assertEquals(8f, action.currentTargetRpe!!, 0.01f)
    }

    @Test
    fun validate_adjustTargetWithAHalfNextTarget_keepsTheStoredPlanAsBeforeValue() {
        // A half triple is not a number Today can print (WorkoutPageBuilders.kt:40); treating the
        // weight alone as "today" would show a target that no screen shows.
        val withPartial = context.copy(
            latestPlannedByDay = mapOf(
                (101L to 1L) to latestPlannedBenchUpper.copy(nextSessionTargetWeight = 102.5)
            )
        )
        val patchRaw = AiPatchRaw(
            actions = listOf(
                AiActionRaw(
                    type = "ADJUST_TARGET",
                    exercise = "Bench Press",
                    day = "Day 1 - Upper",
                    targetWeightKg = 100.0
                )
            )
        )

        val action = AiPatchValidator.validate(patchRaw, withPartial)
            .actions.single() as ValidatedAiAction.AdjustTarget

        assertEquals(95.0, action.currentTargetWeight!!, 0.01)
        assertEquals(5, action.currentTargetReps)
        assertEquals(8.5f, action.currentTargetRpe!!, 0.01f)
    }

    // K3:DATA-10 / K3:DATA-09
    @Test
    fun `a legacy strategy row still locks the sets`() {
        val legacy = """{"targetRpe":8.0,"targetReps":8,"backoffPercentage":0.85,""" +
            """"backoffSetCount":2,"smallestIncrementKg":2.5}"""
        val legacySlot = slotJm.copy(progressionStrategyJson = legacy)
        val patchRaw = AiPatchRaw(
            actions = listOf(
                AiActionRaw(
                    type = "ADJUST_SETS",
                    exercise = "JM Press Smith",
                    day = "Day 1 - Upper",
                    targetSets = 3
                )
            )
        )

        val result = AiPatchValidator.validate(
            patchRaw,
            context.copy(exerciseSlots = listOf(legacySlot))
        )

        assertEquals(0, result.actions.size)
        assertTrue(result.unresolvableErrors.single().contains("locked"))
    }

    // K3:DATA-09 + kandidat #11 (setsLocked ensrettet med ProgramBuilderExerciseCard.kt:395)
    @Test
    fun `a block default slot without back-offs allows adjusting sets to match the builder card`() {
        val blockSlot = slotJm.copy(
            progressionPreset = "BLOCK_DEFAULT",
            progressionStrategyJson = """{"type":"RpeAuto","targetReps":8,"targetRpe":8.5,"backoffPercentage":0.0,"backoffSetCount":0}"""
        )
        val patchRaw = AiPatchRaw(
            actions = listOf(
                AiActionRaw(
                    type = "ADJUST_SETS",
                    exercise = "JM Press Smith",
                    day = "Day 1 - Upper",
                    targetSets = 3
                )
            )
        )

        val result = AiPatchValidator.validate(
            patchRaw,
            context.copy(exerciseSlots = listOf(blockSlot))
        )

        assertEquals(0, result.unresolvableErrors.size)
        assertEquals(1, result.actions.size)
    }

    // R8:LOGIC-021
    @Test
    fun `a target that changes nothing is rejected`() {
        val patchRaw = AiPatchRaw(
            actions = listOf(
                AiActionRaw(
                    type = "ADJUST_TARGET",
                    exercise = "Bench Press",
                    day = "Day 1 - Upper",
                    targetWeightKg = 95.0,
                    targetReps = 5,
                    targetRpe = 8.5f
                )
            )
        )

        val result = AiPatchValidator.validate(patchRaw, context)

        assertEquals(0, result.actions.size)
        assertTrue(result.unresolvableErrors.single().contains("changes nothing"))
    }

    @Test
    fun `an adjust target with all target fields null is explicitly rejected`() {
        val patchRaw = AiPatchRaw(
            actions = listOf(
                AiActionRaw(
                    type = "ADJUST_TARGET",
                    exercise = "Bench Press",
                    day = "Day 1 - Upper",
                    targetWeightKg = null,
                    targetReps = null,
                    targetRpe = null
                )
            )
        )

        val result = AiPatchValidator.validate(patchRaw, context)

        assertEquals(0, result.actions.size)
        assertTrue(result.unresolvableErrors.single().contains("specifies no targets"))
    }

    // R8:LOGIC-021
    @Test
    fun `a set adjustment that changes nothing is rejected`() {
        val patchRaw = AiPatchRaw(
            actions = listOf(
                AiActionRaw(
                    type = "ADJUST_SETS",
                    exercise = "JM Press Smith",
                    day = "Day 1 - Upper",
                    targetSets = 4
                )
            )
        )

        val result = AiPatchValidator.validate(patchRaw, context)

        assertEquals(0, result.actions.size)
        assertTrue(result.unresolvableErrors.single().contains("changes nothing"))
    }

    // R8:LOGIC-021
    @Test
    fun `a swap to the same exercise is rejected`() {
        val patchRaw = AiPatchRaw(
            actions = listOf(
                AiActionRaw(
                    type = "SWAP_EXERCISE",
                    currentExercise = "Back Squat",
                    replacementExercise = "back squat",
                    day = "Day 2 - Lower"
                )
            )
        )

        val result = AiPatchValidator.validate(patchRaw, context)

        assertEquals(0, result.actions.size)
        assertTrue(result.unresolvableErrors.single().contains("same exercise"))
    }

    // R8:LOGIC-021
    @Test
    fun `the validated action carries the branded display name`() {
        val brandedContext = context.copy(
            exercises = context.exercises + legPressMatrix,
            exerciseSlots = context.exerciseSlots + ExerciseSlot(
                id = 1005L,
                workoutDayId = day1.id,
                exerciseId = legPressMatrix.id,
                orderIndex = 3,
                progressionPreset = "CUSTOM"
            )
        )
        val patchRaw = AiPatchRaw(
            actions = listOf(
                AiActionRaw(
                    type = "ADJUST_TARGET",
                    exercise = "Leg Press · MATRIX",
                    day = "Day 1 - Upper",
                    targetWeightKg = 100.0
                )
            )
        )

        val action = AiPatchValidator.validate(patchRaw, brandedContext)
            .actions.single() as ValidatedAiAction.AdjustTarget

        assertEquals("Leg Press · MATRIX", action.exerciseName)
    }

    @Test
    fun `non-ascii exercise names stay distinct during normalization`() {
        val danish = Exercise(id = 20L, name = "Bænkpres", primaryMuscles = emptyList(), secondaryMuscles = emptyList())
        val ascii = Exercise(id = 21L, name = "Bnkpres", primaryMuscles = emptyList(), secondaryMuscles = emptyList())
        val unicodeContext = context.copy(
            exercises = context.exercises + danish + ascii,
            exerciseSlots = context.exerciseSlots + ExerciseSlot(
                id = 1006L,
                workoutDayId = day1.id,
                exerciseId = danish.id,
                orderIndex = 4,
                progressionPreset = "CUSTOM"
            )
        )
        val patchRaw = AiPatchRaw(
            actions = listOf(
                AiActionRaw(
                    type = "ADJUST_TARGET",
                    exercise = "bænkpres",
                    day = "Day 1 - Upper",
                    targetWeightKg = 90.0
                )
            )
        )

        val action = AiPatchValidator.validate(patchRaw, unicodeContext)
            .actions.single() as ValidatedAiAction.AdjustTarget

        assertEquals(20L, action.exerciseId)
    }
}
