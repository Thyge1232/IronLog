package com.example.mymenuapp.ui.screens.training.program.create

import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.domain.ProgressionStrategyParser
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProgramBuilderStrategyParseTest {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private val legacy = """{"targetRpe":6.5,"targetReps":8,"backoffPercentage":0.85,""" +
        """"backoffSetCount":1,"smallestIncrementKg":2.5}"""

    // K3:DATA-10
    @Test
    fun `parseStrategy reads a legacy row as RpeAuto`() {
        val parsed = parseStrategy(json, legacy) as ProgressionStrategy.RpeAuto

        assertEquals(6.5f, parsed.targetRpe)
        assertEquals(1, parsed.backoffSetCount)
    }

    // K3:DATA-10
    @Test
    fun `parseStrategy rejects invalid JSON`() {
        assertNull(parseStrategy(json, "{ not json at all"))
        assertNull(parseStrategy(json, null))
    }

    // K3:DATA-10
    @Test
    fun `syncCustomStrategyJson keeps a legacy RpeAuto in step`() {
        val draft = ExerciseSlotDraft(
            exerciseId = 1L,
            reps = "5",
            rpe = "8.0",
            progressionStrategyJson = legacy,
            progressionPreset = ProgressionPreset.CUSTOM
        )

        val synced = syncCustomStrategyJson(json, draft)
        val parsed = ProgressionStrategyParser.parseOrNull(synced)
            as ProgressionStrategy.RpeAuto

        assertEquals(5, parsed.targetReps)
        assertEquals(8.0f, parsed.targetRpe)
    }
}
