package com.example.ironlog.ui.screens.training.program.create

import com.example.ironlog.data.local.ProgramDao
import com.example.ironlog.data.models.ExerciseSlot
import com.example.ironlog.data.models.WorkoutDayTemplate
import com.example.ironlog.domain.BlockType
import com.example.ironlog.domain.ProgressionPreset
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class ProgramBuilderWeightInputTest {

    private val json = Json { ignoreUnknownKeys = true }

    private fun storedSlot(weightKg: Double) = ProgramDao.WorkoutDayWithSlots(
        WorkoutDayTemplate(id = 10L, programId = 7L, name = "Day 1", orderIndex = 0),
        listOf(
            ExerciseSlot(
                id = 5L,
                workoutDayId = 10L,
                exerciseId = 3L,
                orderIndex = 0,
                targetWeight = weightKg,
                progressionPreset = ProgressionPreset.NONE.name
            )
        )
    )

    @Test
    fun `a stored 1000 kg weight loads as an editable 1000 and saves back as 1000 kg`() {
        val draft = buildDayDrafts(
            listOf(storedSlot(1_000.0)),
            emptyMap(),
            BlockType.ACCUMULATION,
            1
        ).first().exercises.first()

        assertEquals("1000", draft.weight)
        assertEquals(1000.0, draft.toExerciseSlot(json, 0, BlockType.ACCUMULATION, 1).targetWeight!!, 0.0)
    }

    @Test
    fun `a stored half kilo keeps its decimal without a separator`() {
        val draft = buildDayDrafts(
            listOf(storedSlot(1_002.5)),
            emptyMap(),
            BlockType.ACCUMULATION,
            1
        ).first().exercises.first()

        assertEquals("1002.5", draft.weight)
        assertEquals(1002.5, draft.toExerciseSlot(json, 0, BlockType.ACCUMULATION, 1).targetWeight!!, 0.0)
    }
}
