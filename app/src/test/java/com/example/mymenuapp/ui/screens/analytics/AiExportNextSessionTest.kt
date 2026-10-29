package com.example.mymenuapp.ui.screens.analytics

import com.example.mymenuapp.data.models.ExerciseSlot
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.ui.screens.training.log.ProgramPeriodization
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

/** The export's NEXT SESSION row must be the line the Today screen shows, not a second opinion. */
class AiExportNextSessionTest {

    private val json = Json { ignoreUnknownKeys = true }

    private fun periodization(
        blockType: BlockType = BlockType.ACCUMULATION,
        week: Int = 1
    ) = ProgramPeriodization(
        programId = 1L,
        programName = "Upper/Lower",
        blockType = blockType,
        weekInBlock = week,
        currentWeek = week,
        progressionScheme = ""
    )

    private val slot = ExerciseSlot(
        id = 1L,
        workoutDayId = 10L,
        exerciseId = 7L,
        orderIndex = 0,
        targetSets = 3,
        targetReps = 5,
        targetWeight = 100.0,
        targetRpe = 8.0f
    )

    private val strategyJson =
        """{"type":"RpeAuto","targetRpe":8.0,"targetReps":5,"backoffPercentage":0.85,"backoffSetCount":1,"smallestIncrementKg":2.5}"""

    private fun planned(
        nextWeight: Double? = null,
        nextReps: Int? = null,
        nextRpe: Float? = null
    ) = PlannedExercise(
        id = 1L,
        exerciseId = 7L,
        workoutId = 1L,
        order = 0,
        targetSets = 3,
        targetReps = 5,
        targetWeight = 100.0,
        targetRpe = 8.0f,
        nextSessionTargetWeight = nextWeight,
        nextSessionTargetReps = nextReps,
        nextSessionTargetRpe = nextRpe
    )

    @Test
    fun `a computed next target is printed instead of the stored slot weight`() {
        val display = resolveNextSessionTarget(
            slot = slot,
            planned = planned(nextWeight = 105.0, nextReps = 5, nextRpe = 8.5f),
            periodization = periodization(),
            jsonParser = json
        )

        assertEquals("→ 105 kg × 5 @ 8.5", display)
    }

    @Test
    fun `a computed weight without reps and rpe does not become the target`() {
        val display = resolveNextSessionTarget(
            slot = slot.copy(
                progressionStrategyJson = strategyJson,
                progressionPreset = "CUSTOM"
            ),
            planned = planned(nextWeight = 105.0),
            periodization = periodization(),
            jsonParser = json
        )

        // Today prints the arrow only when the whole triple exists. Taking the weight alone is how
        // the export promised a prescription the log screen never showed.
        assertEquals("Plan: 100 kg × 5 @ 8", display)
    }

    @Test
    fun `a block-default slot uses the week's RPE, not the stored JSON's`() {
        val display = resolveNextSessionTarget(
            slot = slot.copy(
                progressionStrategyJson = strategyJson,
                progressionPreset = "BLOCK_DEFAULT"
            ),
            planned = null,
            periodization = periodization(BlockType.INTENSIFICATION, week = 2),
            jsonParser = json
        )

        assertEquals("Plan: 100 kg × 5 @ 8.5", display)
    }

    @Test
    fun `a deload week is labelled as one`() {
        val display = resolveNextSessionTarget(
            slot = slot,
            planned = planned(nextWeight = 95.0, nextReps = 5, nextRpe = 6.5f),
            periodization = periodization(BlockType.DELOAD),
            jsonParser = json
        )

        assertEquals("Deload 95 kg × 5 @ 6.5", display)
    }

    @Test
    fun `a strategy stored before the hierarchy still prints the plan Today shows`() {
        // No "type" key: the shape most rows had before ProgressionStrategy became sealed.
        // Today's loader decodes those in a second pass; a single polymorphic decode here made
        // the export print "no target set" for a lift the log screen was prescribing.
        val legacyJson =
            """{"targetRpe":8.0,"targetReps":5,"backoffPercentage":0.85,"backoffSetCount":0,"smallestIncrementKg":2.5}"""

        val display = resolveNextSessionTarget(
            slot = slot.copy(
                progressionStrategyJson = legacyJson,
                progressionPreset = "CUSTOM"
            ),
            planned = null,
            periodization = periodization(),
            jsonParser = json
        )

        assertEquals("Plan: 100 kg × 5 @ 8", display)
    }
}
