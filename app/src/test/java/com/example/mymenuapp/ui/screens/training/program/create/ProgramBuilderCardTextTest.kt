package com.example.mymenuapp.ui.screens.training.program.create

import com.example.mymenuapp.domain.ProgressionEngine
import com.example.mymenuapp.domain.ProgressionPreset
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProgramBuilderCardTextTest {

    @Test
    fun `straight sets read as sets reps rpe and load`() {
        val slot = ExerciseSlotDraft(
            exerciseId = 1L,
            sets = "3",
            reps = "10",
            rpe = "8",
            weight = "26"
        )

        assertEquals("3 × 10 · 26 kg @8", prescriptionText(slot, backoffCount = null))
    }

    @Test
    fun `back-off strategy reads as one top set plus back-offs`() {
        val slot = ExerciseSlotDraft(
            exerciseId = 1L,
            sets = "3",
            reps = "5",
            rpe = "7.5",
            weight = "100"
        )

        assertEquals("1 × 5 + 2 back-off · 100 kg @7.5", prescriptionText(slot, backoffCount = 2))
    }

    @Test
    fun `the locked sets cell shows the same back-off text as the card`() {
        val slot = ExerciseSlotDraft(
            exerciseId = 1L,
            sets = "3",
            reps = "5",
            rpe = "7.5",
            weight = "100"
        )

        assertEquals("1 × 5 + 2 back-off", backoffSetsText(slot.reps, backoffCount = 2))
    }

    // R7:LOGIC-009: Sets-cellen beskriver slottets reps, ikke næste pas' reps.
    @Test
    fun `the locked sets text keeps the slot reps`() {
        val slot = ExerciseSlotDraft(
            exerciseId = 1L,
            sets = "1",
            reps = "6",
            rpe = "8.0"
        )

        assertEquals("1 × 6 + 2 back-off", lockedSetsText(slot, backoffCount = 2))
        assertEquals("1", lockedSetsText(slot, backoffCount = null))
    }

    @Test
    fun `a single back-off keeps the same wording as the card`() {
        val slot = ExerciseSlotDraft(
            exerciseId = 1L,
            sets = "1",
            reps = "5",
            rpe = "8.5",
            weight = "130"
        )

        assertEquals("1 × 5 + 1 back-off · 130 kg @8.5", prescriptionText(slot, backoffCount = 1))
    }

    @Test
    fun `empty weight leaves the load out`() {
        val slot = ExerciseSlotDraft(
            exerciseId = 1L,
            sets = "3",
            reps = "8",
            rpe = "8",
            weight = ""
        )

        assertEquals("3 × 8 @8", prescriptionText(slot, backoffCount = null))
    }

    @Test
    fun `a stored one-decimal RPE renders as the same rule`() {
        val slot = ExerciseSlotDraft(
            exerciseId = 1L,
            sets = "3",
            reps = "5",
            rpe = "8.0",
            weight = ""
        )

        assertEquals("3 × 5 @8", prescriptionText(slot, backoffCount = null))
    }

    @Test
    fun `a blank RPE leaves the at-sign out`() {
        val slot = ExerciseSlotDraft(
            exerciseId = 1L,
            sets = "3",
            reps = "8",
            rpe = "",
            weight = ""
        )

        assertEquals("3 × 8", prescriptionText(slot, backoffCount = null))
    }

    @Test
    fun `the progression sheet names the weight increment`() {
        assertEquals("Increment +2.5 kg", incrementLabel(2.5f))
        assertEquals("Increment +5 kg", incrementLabel(5f))
    }

    @Test
    fun `the back-off percent line floors to one decimal before the weight step`() {
        assertEquals(
            "85% of 102.5 kg = 87.1 kg",
            backoffPercentLine(topWeight = 102.5, percentage = 0.85f)
        )
        // Rammer trinnet et helt tal, vises hverken ".0" eller en pil (IL-140, LOGIC-017c).
        assertEquals(
            "80% of 102.5 kg = 82 kg",
            backoffPercentLine(topWeight = 102.5, percentage = 0.8f)
        )
    }

    @Test
    fun `the shared back-off line drops the redundant zero but keeps a real decimal`() {
        val originalLocale = Locale.getDefault()
        Locale.setDefault(Locale.forLanguageTag("da-DK"))
        try {
            val whole = ProgressionEngine.BackoffMetrics(weight = 85.0, reps = 6, rpe = 7.0f)
            val fractional = ProgressionEngine.BackoffMetrics(weight = 87.1, reps = 6, rpe = 7.0f)

            assertEquals("2 × 6 · 85 kg @7", logBackoffLine(whole, count = 2))
            assertEquals("2 × 6 · 87.1 kg @7", logBackoffLine(fractional, count = 2))
        } finally {
            Locale.setDefault(originalLocale)
        }
    }

    @Test
    fun `brand replaces Machine and follows Cable, other equipment hides it`() {
        val machine = ExerciseSlotDraft(
            exerciseId = 1L,
            equipment = "MACHINE",
            brand = "Hammer Strength"
        )
        assertEquals("Hammer Strength", equipmentText(machine))

        val cable = ExerciseSlotDraft(exerciseId = 1L, equipment = "CABLE", brand = "LIFE_FITNESS")
        assertEquals("Cable · Life Fitness", equipmentText(cable))

        val barbell = ExerciseSlotDraft(
            exerciseId = 1L,
            equipment = "BARBELL",
            brand = "Eleiko"
        )
        assertEquals("Barbell", equipmentText(barbell))

        assertNull(equipmentText(ExerciseSlotDraft(exerciseId = 1L)))
    }

    @Test
    fun `the back-off percent line names rounding only when the step changes the weight`() {
        assertEquals("85% of 100 kg = 85 kg", backoffPercentLine(topWeight = 100.0, percentage = 0.85f))
        assertEquals("85% of 102.5 kg = 87.1 kg", backoffPercentLine(topWeight = 102.5, percentage = 0.85f))
    }

    // R8:LOGIC-007: trinnet er strategiens smallestIncrementKg, ikke en fast 0,1 kg.
    @Test
    fun `the back-off percent line floors to the strategy's smallest increment`() {
        assertEquals(
            "85% of 102.5 kg = 87.1 → 85 kg",
            backoffPercentLine(topWeight = 102.5, percentage = 0.85f, smallestIncrementKg = 2.5f)
        )
        assertEquals(
            "85% of 102.5 kg = 87.1 → 87 kg",
            backoffPercentLine(topWeight = 102.5, percentage = 0.85f, smallestIncrementKg = 0.5f)
        )
        assertEquals(
            "85% of 100 kg = 85 kg",
            backoffPercentLine(topWeight = 100.0, percentage = 0.85f, smallestIncrementKg = 2.5f)
        )
    }

    @Test
    fun `sets text names the block only for the block default`() {
        assertEquals(
            "Sets follow the block (Peak, Week 2 of 4): 2 back-offs. Change Progression to Custom to set them yourself.",
            setsFollowText(ProgressionPreset.BLOCK_DEFAULT, "Peak, Week 2 of 4", 2)
        )
        assertEquals(
            "Sets follow the block: 1 back-off. Change Progression to Custom to set them yourself.",
            setsFollowText(ProgressionPreset.BLOCK_DEFAULT, null, 1)
        )
        assertEquals(
            "Sets follow the progression: 2 back-offs. Change Progression to Custom to set them yourself.",
            setsFollowText(ProgressionPreset.HIT_STANDARD, "Peak, Week 2 of 4", 2)
        )
    }

    // R9:UX-039: feltet bærer overleveringen, så felt, top-sæt og back-off ikke giver tre tal.
    @Test
    fun `the reps cell carries the next session's reps over`() {
        val slot = ExerciseSlotDraft(exerciseId = 1L, reps = "6", rpe = "8.0")

        assertEquals("6→8", repsCellText(slot, nextSessionReps = 8))
        assertEquals("6", repsCellText(slot, nextSessionReps = 6))
        assertEquals("6", repsCellText(slot, nextSessionReps = null))
    }

    @Test
    fun `top set line uses the next session rpe over the slot rpe`() {
        val slot = ExerciseSlotDraft(exerciseId = 1L, reps = "6", rpe = "8.0")

        assertEquals("1 × 6 · 100 kg @8", logTopSetLine(slot, 100.0, "6"))
        assertEquals("1 × 6 · 100 kg @9", logTopSetLine(slot, 100.0, "6", nextRpe = 9.0f))
    }

    @Test
    fun `the updated-by-workout line names the replaced weight and trims a bare decimal`() {
        assertEquals("Updated by workout · was 80 kg", updatedByWorkoutLine(80.0, 82.5))
        assertEquals("Updated by workout · was 77.5 kg", updatedByWorkoutLine(77.5, 80.0))
    }

    @Test
    fun `the updated-by-workout line is absent without a marker or when the weight is back`() {
        assertNull(updatedByWorkoutLine(null, 82.5))
        assertNull(updatedByWorkoutLine(80.0, 80.0))
        assertNull(updatedByWorkoutLine(80.0, null))
    }

    @Test
    fun `a stored marker survives a builder save, and only a weight edit of that slot clears it`() {
        val stored = com.example.mymenuapp.data.local.ProgramDao.WorkoutDayWithSlots(
            com.example.mymenuapp.data.models.WorkoutDayTemplate(id = 10L, programId = 7L, name = "Day 1", orderIndex = 0),
            listOf(
                com.example.mymenuapp.data.models.ExerciseSlot(
                    id = 5L, workoutDayId = 10L, exerciseId = 3L, orderIndex = 0,
                    targetWeight = 82.5, previousTargetWeight = 80.0,
                    progressionPreset = ProgressionPreset.NONE.name
                )
            )
        )

        val draft = buildDayDrafts(listOf(stored), emptyMap(), com.example.mymenuapp.domain.BlockType.ACCUMULATION, 1)
            .first().exercises.first()

        assertEquals(80.0, draft.previousTargetWeight!!, 0.0)
        val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
        val block = com.example.mymenuapp.domain.BlockType.ACCUMULATION

        // Untouched weight (other fields edited, or a plain autosave): the marker stays.
        val untouched = draft.copy(reps = "10", notes = "tempo").toExerciseSlot(json, 0, block, 1)
        assertEquals(80.0, untouched.previousTargetWeight!!, 0.0)
        assertEquals(82.5, untouched.targetWeight!!, 0.0)

        // Typing the same weight again is not an edit.
        assertEquals(80.0, draft.copy(weight = "82.50").toExerciseSlot(json, 0, block, 1).previousTargetWeight!!, 0.0)

        // A new weight for this slot clears the marker, as does clearing the field.
        assertNull(draft.copy(weight = "85").toExerciseSlot(json, 0, block, 1).previousTargetWeight)
        assertNull(draft.copy(weight = "").toExerciseSlot(json, 0, block, 1).previousTargetWeight)
    }

    @Test
    fun `BLOCK_DEFAULT syncs stale slot targetRpe to the active block week on load and save`() {
        val block = com.example.mymenuapp.domain.BlockType.ACCUMULATION
        val week1 = 1
        val expectedBlockRpe = block.weekConfig(week1).baseRpe // 7.0f
        val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true; encodeDefaults = true }

        val stored = com.example.mymenuapp.data.local.ProgramDao.WorkoutDayWithSlots(
            com.example.mymenuapp.data.models.WorkoutDayTemplate(id = 10L, programId = 7L, name = "Day 1", orderIndex = 0),
            listOf(
                com.example.mymenuapp.data.models.ExerciseSlot(
                    id = 5L, workoutDayId = 10L, exerciseId = 3L, orderIndex = 0,
                    targetSets = 1, targetReps = 6, targetRpe = 8.5f,
                    progressionPreset = ProgressionPreset.BLOCK_DEFAULT.name
                ),
                com.example.mymenuapp.data.models.ExerciseSlot(
                    id = 6L, workoutDayId = 10L, exerciseId = 4L, orderIndex = 1,
                    targetSets = 3, targetReps = 8, targetRpe = 8.5f,
                    progressionPreset = ProgressionPreset.CUSTOM.name,
                    progressionStrategyJson = """{"type":"RpeAuto","targetRpe":8.5,"targetReps":8,"backoffPercentage":0.0,"backoffSetCount":0,"smallestIncrementKg":2.5}"""
                )
            )
        )

        val drafts = buildDayDrafts(listOf(stored), emptyMap(), block, week1)
            .first().exercises
        val blockDraft = drafts[0]
        val customDraft = drafts[1]

        assertEquals("7.0", blockDraft.rpe)
        assertEquals("8.5", customDraft.rpe)

        val savedBlock = blockDraft.copy(rpe = "9.0").toExerciseSlot(json, 0, block, week1)
        val savedCustom = customDraft.toExerciseSlot(json, 1, block, week1)
        assertEquals(expectedBlockRpe, savedBlock.targetRpe!!, 0.001f)
        assertEquals(8.5f, savedCustom.targetRpe!!, 0.001f)
    }
}
