package com.example.mymenuapp.ui.screens.analytics

import com.example.mymenuapp.data.models.MuscleGroup
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The prompt is the one analytics output no human reads before it is presented to a language
 * model as fact, so the numbers in it are worth pinning.
 *
 * These cover the executive-summary volume section, which can be exercised on its own:
 * generatePrompt takes the weekly volume map directly, so no workout fixtures are needed.
 */
class AiReportEngineTest {

    private val engine = AiReportEngine(Json { ignoreUnknownKeys = true })

    private fun promptFor(
        weekly: Map<Int, WeeklyVolumeData>,
        targets: Map<MuscleGroup, Int>
    ): String = engine.generatePrompt(
        workouts = emptyList(),
        config = ExportConfig(includedMetrics = setOf(MetricType.Volume)),
        activeProgram = null,
        weeklyVolume = weekly,
        muscleTargets = targets,
        baselineTargets = targets
    ).first

    @Test
    fun `target compliance counts primary sets only, not secondary involvement`() {
        // Triceps: 2 hard sets as a primary mover, plus 13 secondary sets from pressing (6.5).
        // Summed against a primary-calibrated target of 6 that reads 142% — while the app's own
        // heatmap shows 2/6. Same question, same target, two answers.
        val prompt = promptFor(
            weekly = mapOf(
                202632 to WeeklyVolumeData(
                    muscleVolumes = mapOf(MuscleGroup.TRICEPS to 2.0),
                    secondaryVolumes = mapOf(MuscleGroup.TRICEPS to 6.5),
                    avgRpe = 8f
                )
            ),
            targets = mapOf(MuscleGroup.TRICEPS to 6)
        )

        assertTrue("primary count must drive the percentage", prompt.contains("(33%)"))
        assertFalse("the summed count must not be reported", prompt.contains("(142%)"))
    }

    @Test
    fun `secondary involvement is still reported, just kept out of the percentage`() {
        val prompt = promptFor(
            weekly = mapOf(
                202632 to WeeklyVolumeData(
                    muscleVolumes = mapOf(MuscleGroup.TRICEPS to 2.0),
                    secondaryVolumes = mapOf(MuscleGroup.TRICEPS to 6.5),
                    avgRpe = null
                )
            ),
            targets = mapOf(MuscleGroup.TRICEPS to 6)
        )

        // Dropping it would hide real work from the model; folding it in would misstate compliance.
        assertTrue(prompt.contains("+6.5 sec"))
        assertTrue(prompt.contains("2.0 sets"))
    }

    @Test
    fun `a muscle trained only as a secondary is not dropped from the week`() {
        // No primary sets at all. Filtering on the primary map alone would erase the muscle,
        // and the model would read that as "not trained".
        val prompt = promptFor(
            weekly = mapOf(
                202632 to WeeklyVolumeData(
                    muscleVolumes = emptyMap(),
                    secondaryVolumes = mapOf(MuscleGroup.BICEPS to 3.0),
                    avgRpe = null
                )
            ),
            targets = mapOf(MuscleGroup.BICEPS to 6)
        )

        assertTrue(prompt.contains("BICEPS"))
        assertTrue(prompt.contains("+3.0 sec"))
        assertTrue("with an honest zero on the primary count", prompt.contains("0.0 sets"))
    }

    @Test
    fun `RPE adherence is measured over rated sets, not every set`() {
        // Four sets, two rated, both exactly on target. Counting the unrated two against the
        // percentage capped this at 50% and told the model the lifter executed badly, when the
        // only shortfall was in logging.
        val adherence = engine.computeRpeAdherence(
            listOf(
                8f to 8f,
                8f to 8f,
                null to 8f,
                null to 8f
            )
        )!!

        assertEquals(100, adherence.percent)
        assertEquals(2, adherence.rated)
        assertEquals(4, adherence.total)
    }

    @Test
    fun `a session with no RPE at all reports no adherence rather than zero percent`() {
        val adherence = engine.computeRpeAdherence(listOf(null to 8f, null to 8f))!!

        // 0% would read as "missed every target"; the honest statement is that none were rated.
        assertEquals(0, adherence.rated)
        assertEquals(2, adherence.total)
    }

    @Test
    fun `off-target rated sets still lower the percentage`() {
        val adherence = engine.computeRpeAdherence(listOf(8f to 8f, 9.5f to 8f))!!

        assertEquals(50, adherence.percent)
        assertEquals(2, adherence.rated)
    }

    @Test
    fun `the header states that secondary work is excluded from the percentage`() {
        val prompt = promptFor(
            weekly = mapOf(
                202632 to WeeklyVolumeData(
                    muscleVolumes = mapOf(MuscleGroup.CHEST to 4.0),
                    avgRpe = null
                )
            ),
            targets = mapOf(MuscleGroup.CHEST to 8)
        )

        // The model has to be told which population the number describes, or it will assume.
        assertTrue(prompt.contains("PRIMARY mover"))
        assertTrue(prompt.contains("NOT folded into the percentage"))
    }
}
