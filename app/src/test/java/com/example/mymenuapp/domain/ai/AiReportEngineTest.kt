package com.example.mymenuapp.domain.ai

import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.RpeAdherence
import kotlinx.serialization.json.Json
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Prompt numbers are presented to a model as fact, so the ones here are pinned. */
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
        assertTrue(prompt.contains("hard sets as primary mover"))
        assertTrue(prompt.contains("not included in the percentage"))
    }

    @Test
    fun `the volume header names no screen of its own`() {
        val prompt = promptFor(
            weekly = mapOf(
                202632 to WeeklyVolumeData(
                    muscleVolumes = mapOf(MuscleGroup.CHEST to 4.0),
                    avgRpe = null
                )
            ),
            targets = mapOf(MuscleGroup.CHEST to 8)
        )

        // Named a weekly heatmap no screen has, so the model pointed the lifter at a surface
        // that does not exist. The header states the rule and names no screen at all.
        assertTrue(prompt.contains("> Volume = hard sets as primary mover."))
        assertFalse("no screen is named", prompt.contains("Volume Cockpit"))
        assertFalse("no heatmap exists in the app", prompt.contains("heatmap", ignoreCase = true))
    }

    // ── a finished session describes, a coming one prescribes ───────────────

    @Test
    fun `a coming session states the back-off count`() {
        val prompt = nextSessionPrompt(
            AiReportEngine.NextSessionSlot(
                exerciseName = "Bench Press",
                targetDisplay = "→ 137.5 kg × 3 @ 8.5",
                sets = 1,
                progressionStrategyJson =
                    """{"type":"RpeAuto","targetRpe":8.5,"targetReps":3,"backoffPercentage":0.85,"backoffSetCount":2,"smallestIncrementKg":2.5}""",
                progressionPreset = "HIT_STANDARD"
            )
        )

        // Here the strategy IS the prescription, so the count is a fact about what will happen.
        assertTrue(prompt.contains("main lift"))
        assertTrue(prompt.contains("top set then 2 back-offs at 85%"))
    }

    @Test
    fun `a finished session does not claim a back-off count the sets can contradict`() {
        val strategy =
            """{"type":"RpeAuto","targetRpe":8.0,"targetReps":5,"backoffPercentage":0.85,"backoffSetCount":1,"smallestIncrementKg":2.5}"""
        val prompt = engine.generatePrompt(
            workouts = listOf(
                workoutWith(
                    date = LocalDate.parse("2026-07-14"),
                    exerciseName = "Bench Press",
                    strategyJson = strategy,
                    preset = "HIT_STANDARD",
                    sets = listOf(
                        loggedSet(1, 127.5, 5, 7.5f),
                        // Two back-offs were performed while the stored strategy says one. On the
                        // three oldest sessions of a real export that produced a line claiming
                        // "1 back-off" beside two of them.
                        loggedSet(2, 107.5, 8, 7.0f),
                        loggedSet(3, 107.5, 8, 7.0f),
                    )
                )
            ),
            config = ExportConfig(includedMetrics = setOf(MetricType.Program_CTX)),
            activeProgram = null,
            weeklyVolume = emptyMap()
        ).first

        assertFalse("a finished session plays no prescribed role", prompt.contains("main lift"))
        assertTrue(prompt.contains("back-offs ~85% / RPE 7"))
        assertFalse("a count can only ever add a way to be wrong", prompt.contains("1 back-off at"))
    }

    @Test
    fun `a finished session states its back-offs without a prescription role`() {
        val prompt = sessionPrompt(
            sets = listOf(loggedSet(1, 127.5, 5, 7.5f), loggedSet(2, 107.5, 8, 7.0f)),
            strategy = """{"type":"RpeAuto","targetRpe":8.0,"targetReps":5,"backoffPercentage":0.85,"backoffSetCount":2,"smallestIncrementKg":2.5}"""
        )

        assertTrue(prompt, prompt.contains("- Bench Press [back-offs ~85% / RPE 7]:"))
        assertFalse("the log describes, it does not prescribe a role", prompt.contains("main lift"))
    }

    // RPE adherence: the view model scores every completed work set against its own target and
    // shows the status; the prompt itself carries no per-session line.

    private fun adherenceFor(sets: List<SetInput>, strategy: String?): RpeAdherence {
        val samples = sets.map { set ->
            set.rpe to engine.resolveSetTargetRpe(strategy, null, set.setNumber)
        }
        return engine.computeRpeAdherence(samples)!!
    }

    private fun sessionPrompt(sets: List<SetInput>, strategy: String? = null): String =
        engine.generatePrompt(
            workouts = listOf(
                workoutWith(
                    date = LocalDate.parse("2026-07-14"),
                    exerciseName = "Bench Press",
                    strategyJson = strategy,
                    preset = "HIT_STANDARD",
                    sets = sets
                )
            ),
            config = ExportConfig(includedMetrics = setOf(MetricType.Program_CTX)),
            activeProgram = null,
            weeklyVolume = emptyMap()
        ).first

    @Test
    fun `a performed back-off is scored against the back-off RPE, not the top set's`() {
        // Top set 8.0 taken 7.5; two back-offs floored at 7.0 taken 7.0: two of three on target.
        val adherence = adherenceFor(
            sets = listOf(
                loggedSet(1, 127.5, 5, 7.5f),
                loggedSet(2, 107.5, 8, 7.0f),
                loggedSet(3, 107.5, 8, 7.0f)
            ),
            strategy = """{"type":"RpeAuto","targetRpe":8.0,"targetReps":5,"backoffPercentage":0.85,"backoffSetCount":2,"smallestIncrementKg":2.5}"""
        )

        assertEquals(66, adherence.percent)
        assertEquals(3, adherence.rated)
        assertEquals(2, adherence.onTarget)
    }

    @Test
    fun `a completed set the app drew first is still work the lifter did`() {
        // isAutoGenerated marks a row the app wrote, not a set the lifter skipped.
        val adherence = adherenceFor(
            sets = listOf(
                loggedSet(1, 127.5, 5, 8.0f),
                loggedSet(2, 107.5, 8, 9.5f, isAutoGenerated = true)
            ),
            strategy = """{"type":"RpeAuto","targetRpe":8.0,"targetReps":5,"backoffPercentage":0.85,"backoffSetCount":1,"smallestIncrementKg":2.5}"""
        )

        // Set 2 was programmed at 7.0 and taken at 9.5. Excluded, this session read one set,
        // perfect, and the miss invisible.
        assertEquals(50, adherence.percent)
        assertEquals(2, adherence.rated)
        assertEquals("the overshoot reaches the average too", 1.25f, adherence.avgDeviation!!, 0.01f)
    }

    @Test
    fun `warm-up sets are kept out of both counts`() {
        // 40 and 50 kg sit under 40% of the 140 kg top set, so they are warm-ups. Printed, they
        // would read as two more working sets and drag DATA QUALITY's RPE share with them.
        val prompt = sessionPrompt(
            sets = listOf(
                loggedSet(1, 40.0, 5, 10.0f),
                loggedSet(2, 50.0, 5, 10.0f),
                loggedSet(3, 140.0, 5, 8.0f),
                loggedSet(4, 140.0, 5, 8.0f)
            )
        )

        assertTrue(prompt, prompt.contains("2x 140 kg × 5 @8"))
        assertFalse("a warm-up is not a working set", prompt.contains(" 40 kg × 5") || prompt.contains("50 kg × 5"))
        assertTrue(prompt, prompt.contains("Sets logged: 2"))
        assertTrue(prompt, prompt.contains("Sets with RPE: 2/2 (100%)"))
    }

    @Test
    fun `no per-session RPE adherence line is printed`() {
        // The on-target score is a screen figure, not a line in the document.
        val prompt = sessionPrompt(listOf(loggedSet(1, 140.0, 5, 8.0f), loggedSet(2, 140.0, 5, 9.5f)))

        assertFalse(
            "no session may restate an adherence score",
            prompt.contains(" > RPE adherence:")
        )
    }

    @Test
    fun `a lighter session is not dropped due to an earlier heavier session`() {
        val prompt = engine.generatePrompt(
            workouts = listOf(
                workoutWith(
                    date = LocalDate.parse("2026-07-14"),
                    exerciseName = "Bench Press",
                    strategyJson = null,
                    preset = null,
                    sets = listOf(loggedSet(1, 140.0, 5, 8.0f))
                ),
                workoutWith(
                    date = LocalDate.parse("2026-07-21"),
                    exerciseName = "Bench Press",
                    strategyJson = null,
                    preset = null,
                    sets = listOf(
                        loggedSet(1, 40.0, 5, 10.0f),
                        loggedSet(2, 50.0, 5, 10.0f)
                    )
                )
            ),
            config = ExportConfig(includedMetrics = setOf(MetricType.Program_CTX)),
            activeProgram = null,
            weeklyVolume = emptyMap()
        ).first

        val lines = prompt.lineSequence().filter { it.startsWith("- Bench Press:") }.toList()
        assertEquals("both sessions print their working sets", 2, lines.size)
    }

    @Test
    fun `a session on lighter weight states its working sets instead of being dropped as warmups`() {
        val prompt = engine.generatePrompt(
            workouts = listOf(
                workoutWith(
                    date = LocalDate.parse("2026-07-14"),
                    exerciseName = "Bench Press",
                    strategyJson = null,
                    preset = null,
                    sets = listOf(loggedSet(1, 140.0, 5, 8.0f))
                ),
                workoutWith(
                    date = LocalDate.parse("2026-07-21"),
                    exerciseName = "Bench Press",
                    strategyJson = null,
                    preset = null,
                    sets = listOf(
                        loggedSet(1, 40.0, 5, 10.0f),
                        loggedSet(2, 50.0, 5, 10.0f)
                    )
                )
            ),
            config = ExportConfig(includedMetrics = setOf(MetricType.Program_CTX)),
            activeProgram = null,
            weeklyVolume = emptyMap()
        ).first

        val lines = prompt.lineSequence().toList()
        val lightHeader = lines.indexOf("## 2026-07-21")
        assertTrue("the session must still be dated", lightHeader >= 0)
        assertEquals(
            "both sessions must print an exercise row",
            2,
            lines.count { it.startsWith("- Bench Press") }
        )
    }

    @Test
    fun `a session with both a 40 kg warmup set and a 120 kg working set filters the warmup`() {
        val prompt = engine.generatePrompt(
            workouts = listOf(
                workoutWith(
                    date = LocalDate.parse("2026-07-21"),
                    exerciseName = "Bench Press",
                    strategyJson = null,
                    preset = null,
                    sets = listOf(
                        loggedSet(1, 40.0, 5, 6.0f),
                        loggedSet(2, 120.0, 5, 8.0f)
                    )
                )
            ),
            config = ExportConfig(includedMetrics = setOf(MetricType.Program_CTX)),
            activeProgram = null,
            weeklyVolume = emptyMap()
        ).first

        val lines = prompt.lineSequence().toList()
        val benchLine = lines.firstOrNull { it.startsWith("- Bench Press") }
        org.junit.Assert.assertNotNull("Bench Press must be logged", benchLine)
        assertTrue("only the 120 kg working set is listed", benchLine!!.contains("120 kg × 5"))
        assertFalse("the 40 kg warmup set is excluded", benchLine.contains("40 kg"))
    }

    @Test
    fun `a completed row the app generated counts in data quality too`() {
        val prompt = engine.generatePrompt(
            workouts = listOf(
                workoutWith(
                    date = LocalDate.parse("2026-07-14"),
                    exerciseName = "Bench Press",
                    strategyJson = null,
                    preset = null,
                    sets = listOf(
                        loggedSet(1, 127.5, 5, 8.0f),
                        loggedSet(2, 107.5, 8, 8.0f, isAutoGenerated = true)
                    )
                )
            ),
            config = ExportConfig(includedMetrics = setOf(MetricType.Program_CTX)),
            activeProgram = null,
            weeklyVolume = emptyMap()
        ).first

        // The log and the RPE section counted both rows; DATA QUALITY counted one of them, so the
        // model was told the session was smaller than the one the rest of the document described.
        assertTrue(prompt.contains("Sets logged: 2"))
        assertTrue(prompt.contains("Sets with RPE: 2/2"))
        assertFalse(prompt.contains("Manual sets logged"))
    }

    @Test
    fun `data quality counts the sets the set log prints, not the warm-ups`() {
        val prompt = engine.generatePrompt(
            workouts = listOf(
                workoutWith(
                    date = LocalDate.parse("2026-07-14"),
                    exerciseName = "Bench Press",
                    strategyJson = null,
                    preset = null,
                    sets = listOf(
                        loggedSet(1, 40.0, 5, null),
                        loggedSet(2, 50.0, 5, null),
                        loggedSet(3, 140.0, 5, 8.0f),
                        loggedSet(4, 140.0, 5, 8.0f),
                        loggedSet(5, 140.0, 5, 8.0f)
                    )
                )
            ),
            config = ExportConfig(includedMetrics = setOf(MetricType.Program_CTX)),
            activeProgram = null,
            weeklyVolume = emptyMap()
        ).first

        // 40 and 50 kg sit under 40% of the 140 kg top set, so the log prints three sets. DATA
        // QUALITY counted all five and scored the RPE share against the warm-ups.
        assertTrue(prompt.contains("3x 140 kg × 5"))
        assertTrue(prompt.contains("Sets logged: 3"))
        assertTrue(prompt.contains("Sets with RPE: 3/3 (100%)"))
    }

    @Test
    fun `data quality says a prefilled RPE cannot be read as a deliberate rating`() {
        // The field arrives prefilled, so a stored 8.0 proves neither effort nor honesty.
        val prompt = sessionPrompt(listOf(loggedSet(1, 140.0, 5, 8.0f)))

        assertTrue(
            prompt,
            prompt.contains(
                "> RPE is prefilled from the target or the previous set; an unchanged value " +
                    "cannot be told apart from a deliberate on-target rating."
            )
        )
    }

    @Test
    fun `a completed back-off the app generated still sets the trend`() {
        val prompt = engine.generatePrompt(
            workouts = listOf(
                workoutWith(
                    date = LocalDate.parse("2026-07-14"),
                    exerciseName = "Bench Press",
                    strategyJson = null,
                    preset = null,
                    sets = listOf(
                        loggedSet(1, 100.0, 5, null),
                        loggedSet(2, 200.0, 5, null, isAutoGenerated = true)
                    )
                )
            ),
            config = ExportConfig(
                includedMetrics = setOf(MetricType.Strength_Trend),
                strengthTrendExerciseIds = setOf(1L)
            ),
            activeProgram = null,
            weeklyVolume = emptyMap()
        ).first

        // The heaviest set of the session was dropped from the trend while the log printed it.
        assertTrue(prompt.contains("Bench Press: 240.0 kg (single data point, no trend yet)"))
    }

    @Test
    fun `a straight-sets slot scores every set against the one target`() {
        // The back-off rule keys off the slot's strategy, not off the set number alone. An
        // accessory's fourth set is not a back-off and must not be given a target two RPE lower.
        val adherence = adherenceFor(
            sets = listOf(
                loggedSet(1, 20.0, 12, 8.0f),
                loggedSet(2, 20.0, 12, 8.0f),
                loggedSet(3, 20.0, 12, 8.0f)
            ),
            strategy = """{"type":"RpeAuto","targetRpe":8.0,"targetReps":12,"backoffPercentage":0.0,"backoffSetCount":0,"smallestIncrementKg":1.0}"""
        )

        assertEquals(100, adherence.percent)
        assertEquals(3, adherence.onTarget)
    }

    // ── the plateau band, and small-n ────────────────────────────────────────

    @Test
    fun `the noise band widens when each side is a mean of very few sessions`() {
        // B5-3. 45 Leg Press landed on -2.7% against a flat 2.5% band off two sessions per side
        // and the export printed REGRESS — 0.2 percentage points from PLATEAU, on a mean of two.
        // The word carries none of that fragility to a model reading it as fact.
        val twoPerSide = engine.noiseBandPercent(2)
        val threePerSide = engine.noiseBandPercent(3)

        assertTrue("2.7% must no longer clear the band at n=2", twoPerSide > 2.7)
        assertEquals(3.54, twoPerSide, 0.01)
        assertEquals(2.89, threePerSide, 0.01)
    }

    @Test
    fun `a well sampled lift keeps the band it always had`() {
        // The floor matters as much as the widening. Letting the band keep shrinking past four
        // would make the export call moves REGRESS that it calls PLATEAU today — the opposite of
        // what was asked for, arriving as a side effect.
        assertEquals(2.5, engine.noiseBandPercent(4), 0.001)
        assertEquals(2.5, engine.noiseBandPercent(8), 0.001)
        assertEquals(2.5, engine.noiseBandPercent(50), 0.001)
    }

    @Test
    fun `a zero or negative edge falls back rather than dividing by it`() {
        assertEquals(2.5, engine.noiseBandPercent(0), 0.001)
        assertEquals(2.5, engine.noiseBandPercent(-1), 0.001)
    }

    @Test
    fun `the band the document prints is the band it judged against`() {
        // Four sessions -> two per side -> band 3.54%; +3.1% is over 2.5% but under 3.54%.
        val prompt = trendPrompt(
            mapOf(
                1L to sessions(
                    "2026-07-01" to 100.0, "2026-07-08" to 100.0,
                    "2026-07-15" to 103.1, "2026-07-22" to 103.1
                )
            )
        )

        val line = prompt.lineSequence().first { it.contains("PLATEAU") || it.contains("PROG") }
        assertTrue(line, line.contains("PLATEAU"))
        assertTrue("the printed band must be the widened one", line.contains("3.5"))
        assertFalse("and not the default it was not judged against", line.contains("2.5%"))
    }

    // R9:LOGIC-019: the whole section read as the model will read it, not one field at a time.
    @Test
    fun `the strength trend section reads end to end as first-half against second-half means`() {
        val prompt = trendPrompt(
            mapOf(
                1L to sessions(
                    "2026-08-01" to 100.0, "2026-08-08" to 100.0,
                    "2026-08-15" to 110.0, "2026-08-22" to 110.0
                )
            )
        )

        val section = prompt.substringAfter("### STRENGTH TRENDS").trim()
        assertTrue(
            section,
            section.startsWith("(mean of the first half vs the last half of daily top-set e1RM)")
        )
        val line = section.lineSequence().first { it.startsWith("- Exercise 1:") }
        assertEquals(
            "- Exercise 1: 100.0 → 110.0 kg ↑ PROG (10.0 kg, 10%) " +
                "[mean of first 2 vs last 2 of 4 sessions]",
            line
        )
    }

    // ── plural ──────────────────────────────────────────────────────────────

    @Test
    fun `one is singular`() {
        assertEquals("1 session", engine.plural(1, "session"))
        assertEquals("1 rest day", engine.plural(1, "rest day"))
    }

    @Test
    fun `everything else is plural, including zero`() {
        // "0 rest days" is right; "0 rest day" is not.
        assertEquals("0 rest days", engine.plural(0, "rest day"))
        assertEquals("2 sessions", engine.plural(2, "session"))
    }

    // ── the one forward-looking section ─────────────────────────────────────

    private fun nextSessionPrompt(vararg slots: AiReportEngine.NextSessionSlot): String =
        engine.generatePrompt(
            workouts = emptyList(),
            config = ExportConfig(includedMetrics = setOf(MetricType.Program_CTX)),
            activeProgram = AiReportEngine.ActiveProgramContext(
                name = "Upper/Lower Bench",
                blockType = BlockType.INTENSIFICATION,
                week = 2,
                nextSession = AiReportEngine.NextSession(
                    dayName = "Upper 1 - Strength",
                    slots = slots.toList()
                )
            ),
            weeklyVolume = emptyMap()
        ).first

    @Test
    fun `the prompt says what is programmed next, not only what was done`() {
        val prompt = nextSessionPrompt(
            AiReportEngine.NextSessionSlot(
                exerciseName = "Bench Press",
                targetDisplay = "→ 137.5 kg × 3 @ 8.5",
                sets = 1
            )
        )

        // Everything else in the document is history. A model asked what to do on Monday used to
        // have to invent the prescription it was commenting on.
        assertTrue(prompt.contains("NEXT SESSION"))
        assertTrue(prompt.contains("Day: Upper 1 - Strength"))
        assertTrue(prompt.contains("Bench Press: 1 set · → 137.5 kg × 3 @ 8.5"))
        // Not "(progressed)": the target is Today's own line, whatever direction it points.
        assertFalse(prompt.contains("(progressed)"))
    }

    @Test
    fun `a stored prescription is printed exactly as Today shows it`() {
        val prompt = nextSessionPrompt(
            AiReportEngine.NextSessionSlot(
                exerciseName = "Lateral Raise",
                targetDisplay = "Plan: 35 kg × 12 @ 8",
                sets = 3
            )
        )

        // Re-deriving the line here is how the export came to disagree with the log screen.
        assertTrue(prompt.contains("Lateral Raise: 3 sets · Plan: 35 kg × 12 @ 8"))
        assertFalse(prompt.contains("(computed)"))
    }

    @Test
    fun `a slot with no target says so rather than printing zero`() {
        val prompt = nextSessionPrompt(
            AiReportEngine.NextSessionSlot(
                exerciseName = "Crunches",
                targetDisplay = null,
                sets = 3
            )
        )

        assertTrue(prompt.contains("no target set"))
        assertFalse(prompt.contains("· 0 kg"))
    }

    // ── rotation windows ────────────────────────────────────────────────────

    @Test
    fun `a rotation row is measured against a rotation's worth of target`() {
        val prompt = engine.generatePrompt(
            workouts = emptyList(),
            config = ExportConfig(includedMetrics = setOf(MetricType.Volume)),
            activeProgram = null,
            weeklyVolume = mapOf(
                1 to WeeklyVolumeData(
                    muscleVolumes = mapOf(MuscleGroup.BACK to 12.0),
                    avgRpe = null,
                    label = "Rotation Aug 1–Aug 8",
                    windowDays = 8
                )
            ),
            muscleTargets = mapOf(MuscleGroup.BACK to 11),
            baselineTargets = mapOf(MuscleGroup.BACK to 11)
        ).first

        // 11 sets per week over an 8-day rotation is 13, not 11. Holding a weekly target against
        // a longer cycle understates every percentage by the same ~14%.
        assertTrue(prompt.contains("BACK: 12.0 sets / target 13"))
        assertTrue(prompt.contains("Rotation Aug 1–Aug 8"))
        assertTrue(prompt.contains("Rows are 8-day rotations, not calendar weeks."))
    }

    @Test
    fun `rotation targets respect domain clamp limits`() {
        val prompt = engine.generatePrompt(
            workouts = emptyList(),
            config = ExportConfig(includedMetrics = setOf(MetricType.Volume)),
            activeProgram = null,
            weeklyVolume = mapOf(
                1 to WeeklyVolumeData(
                    muscleVolumes = mapOf(MuscleGroup.BACK to 40.0),
                    avgRpe = null,
                    label = "Rotation Aug 1–Aug 8",
                    windowDays = 8
                )
            ),
            muscleTargets = mapOf(MuscleGroup.BACK to 36),
            baselineTargets = mapOf(MuscleGroup.BACK to 36)
        ).first

        // scaleWeeklyTarget(36, 8) was 41 (unclamped). computeEffectiveTarget clamps to EffectiveWeeklyTarget.CLAMP_MAX (36).
        assertTrue(prompt.contains("BACK: 40.0 sets / target 36 (111%)"))
    }

    @Test
    fun `calendar weeks are left exactly as they were`() {
        val prompt = promptFor(
            weekly = mapOf(
                202632 to WeeklyVolumeData(
                    muscleVolumes = mapOf(MuscleGroup.BACK to 11.0),
                    avgRpe = null
                )
            ),
            targets = mapOf(MuscleGroup.BACK to 11)
        )

        // No label and a 7-day window: the export falls back to the ISO-week row it always had,
        // which is what happens when no rotation boundary can be inferred.
        assertTrue(prompt.contains("W32 2026: BACK: 11.0 sets / target 11 (100%)"))
        assertFalse(prompt.contains("rotations, not calendar weeks"))
    }

    // ── S08A: end-to-end report ─────────────────────────────────────────────

    @Test
    fun `a newest row without sessions falls back to the active block, older rows keep the baseline`() {
        val prompt = engine.generatePrompt(
            workouts = emptyList(),
            config = ExportConfig(includedMetrics = setOf(MetricType.Volume)),
            activeProgram = AiReportEngine.ActiveProgramContext(
                name = "Upper/Lower", blockType = BlockType.ACCUMULATION, week = 2
            ),
            weeklyVolume = mapOf(
                202631 to WeeklyVolumeData(mapOf(MuscleGroup.BACK to 10.0), avgRpe = null),
                202632 to WeeklyVolumeData(mapOf(MuscleGroup.BACK to 10.0), avgRpe = null)
            ),
            muscleTargets = mapOf(MuscleGroup.BACK to 13),
            baselineTargets = mapOf(MuscleGroup.BACK to 10)
        ).first

        // Neither window carries a session, so no frozen block week exists and the fallback
        // decides: only the newest row gets the active multiplier, the older one the baseline.
        assertTrue(prompt, prompt.contains("W31 2026: BACK: 10.0 sets / target 10 (100%)"))
        assertTrue(prompt, prompt.contains("W32 2026: BACK: 10.0 sets / target 13 (77%)"))
        assertTrue(
            prompt,
            prompt.contains(
                "Each row's target is the baseline pro-rated to the row's window and scaled " +
                    "by that window's block week."
            )
        )
    }

    @Test
    fun `an unrated set is labelled with the RPE the arithmetic used`() {
        val sets = listOf(loggedSet(1, 100.0, 8, rpe = null))
        for (g in listOf(Granularity.Raw, Granularity.Summary)) {
            val prompt = engine.generatePrompt(
                workouts = listOf(workoutWith(LocalDate.of(2026, 8, 3), "Squat", null, null, sets)),
                config = ExportConfig(granularity = g),
                activeProgram = null,
                weeklyVolume = emptyMap()
            ).first
            assertTrue("$g: $prompt", prompt.contains("assumes RPE 8)"))
            assertFalse("$g", prompt.contains("RPE10"))
        }
    }

    @Test
    fun `only the best set of an exercise line carries an e1RM`() {
        val sets = listOf(loggedSet(1, 100.0, 5, 8.0f), loggedSet(2, 120.0, 5, 8.0f))
        for (g in listOf(Granularity.Raw, Granularity.Summary)) {
            val prompt = engine.generatePrompt(
                workouts = listOf(workoutWith(LocalDate.of(2026, 8, 3), "Squat", null, null, sets)),
                config = ExportConfig(granularity = g),
                activeProgram = null,
                weeklyVolume = emptyMap()
            ).first
            val line = prompt.lineSequence().first { it.startsWith("- Squat:") }

            assertEquals("$g: $line", 1, line.split("e1RM").size - 1)
            assertTrue("$g: $line", line.contains("120 kg × 5 @8 (e1RM:"))
        }

        // An unrated best set names the fallback the arithmetic used, and only that set.
        val unrated = engine.generatePrompt(
            workouts = listOf(
                workoutWith(
                    LocalDate.of(2026, 8, 3), "Squat", null, null,
                    listOf(loggedSet(1, 100.0, 8, 9.0f), loggedSet(2, 100.0, 8, null))
                )
            ),
            config = ExportConfig(granularity = Granularity.Raw),
            activeProgram = null,
            weeklyVolume = emptyMap()
        ).first
        val unratedLine = unrated.lineSequence().first { it.startsWith("- Squat:") }

        assertTrue(unratedLine, unratedLine.contains("100 kg × 8 N/A (e1RM: "))
        assertTrue(unratedLine, unratedLine.contains("assumes RPE 8)"))
        assertEquals(unratedLine, 1, unratedLine.split("e1RM").size - 1)
    }

    @Test
    fun `the grouped line puts the e1RM on the highest estimate, not the first weight`() {
        // Both groups weigh 100 kg, so only the rep count separates their estimates, and the
        // five-rep group is logged first. Picking the first group at the top weight would put the
        // e1RM on the smaller of the two lifts.
        val prompt = engine.generatePrompt(
            workouts = listOf(
                workoutWith(
                    LocalDate.of(2026, 8, 3), "Squat", null, null,
                    listOf(loggedSet(1, 100.0, 5, 8.0f), loggedSet(2, 100.0, 8, 8.0f))
                )
            ),
            config = ExportConfig(granularity = Granularity.Summary),
            activeProgram = null,
            weeklyVolume = emptyMap()
        ).first
        val line = prompt.lineSequence().first { it.startsWith("- Squat:") }

        assertEquals(line, 1, line.split("e1RM").size - 1)
        assertTrue(line, line.contains("100 kg × 8 @8 (e1RM:"))
        assertFalse(line, line.contains("100 kg × 5 @8 (e1RM:"))
    }

    // ── strength trends: what still counts as a trend ───────────────────────

    private fun trendPrompt(
        points: Map<Long, List<Pair<LocalDate, Double>>>
    ): String = engine.generatePrompt(
        workouts = emptyList(),
        config = ExportConfig(
            includedMetrics = setOf(MetricType.Strength_Trend),
            strengthTrendExerciseIds = points.keys
        ),
        activeProgram = null,
        weeklyVolume = emptyMap(),
        extendedTrendData = points
    ).first

    private fun sessions(vararg days: Pair<String, Double>) =
        days.map { (d, v) -> LocalDate.parse(d) to v }

    private fun loggedSet(
        number: Int,
        weight: Double,
        reps: Int,
        rpe: Float?,
        isAutoGenerated: Boolean = false
    ) = SetInput(
        id = number.toLong(), plannedExerciseId = 1L, setNumber = number,
        reps = reps, rpe = rpe, weight = weight, isCompleted = true,
        isAutoGenerated = isAutoGenerated,
        volume = weight * reps, estimated1RM = weight
    )

    private fun workoutWith(
        date: LocalDate,
        exerciseName: String,
        strategyJson: String?,
        preset: String?,
        sets: List<SetInput>,
    ) = WorkoutWithExercisesAndSetsManual(
        workout = PlannedWorkout(
            id = 1L, scheduledDate = date, programId = 1L, dayId = 1L,
            dayType = null, isCompleted = true
        ),
        exercises = listOf(
            ExerciseWithSetsManual(
                exercise = PlannedExercise(
                    id = 1L, exerciseId = 1L, workoutId = 1L, order = 0,
                    targetSets = 1, targetReps = 5,
                    progressionStrategyJson = strategyJson,
                    progressionPreset = preset
                ),
                exerciseName = exerciseName,
                sets = sets
            )
        )
    )

    @Test
    fun `an exercise dropped weeks ago is not given a current trend`() {
        val prompt = trendPrompt(
            mapOf(
                // Trained throughout.
                1L to sessions("2026-07-14" to 150.0, "2026-08-01" to 155.0, "2026-08-08" to 158.0),
                // Last touched in early July — no direction to report any more.
                2L to sessions("2026-07-01" to 300.0, "2026-07-05" to 290.0)
            )
        )

        assertTrue("live exercise must still be trended", prompt.contains("Exercise 1:"))
        assertFalse("stale exercise must not carry a verdict", prompt.contains("Exercise 2:"))
    }

    @Test
    fun `a dropped exercise is named rather than silently omitted`() {
        val prompt = trendPrompt(
            mapOf(
                1L to sessions("2026-08-01" to 150.0, "2026-08-08" to 158.0),
                2L to sessions("2026-07-01" to 300.0, "2026-07-05" to 290.0)
            )
        )

        // "You stopped using this" is a finding in its own right. Removing the row without a
        // word would make the omission invisible to whoever reads the prompt.
        assertTrue(prompt.contains("Not trended"))
        assertTrue(prompt.contains("Exercise 2"))
        assertTrue(prompt.contains("2026-07-05"))
    }

    @Test
    fun `recency is measured against the export, not against today`() {
        // Every session here is far in the past. Read a year from now, the window would be empty
        // if the cut-off were anchored to the current date, and the section would vanish for no
        // reason the reader could see.
        val prompt = trendPrompt(
            mapOf(1L to sessions("2020-03-01" to 100.0, "2020-03-10" to 105.0))
        )

        assertTrue(prompt.contains("Exercise 1:"))
        assertFalse(prompt.contains("Not trended"))
    }

    @Test
    fun `a window shorter than the cut-off excludes nothing`() {
        val prompt = trendPrompt(
            mapOf(
                1L to sessions("2026-08-01" to 150.0, "2026-08-08" to 158.0),
                2L to sessions("2026-08-02" to 300.0, "2026-08-03" to 305.0)
            )
        )

        assertTrue(prompt.contains("Exercise 1:"))
        assertTrue(prompt.contains("Exercise 2:"))
        assertFalse(prompt.contains("Not trended"))
    }

    @Test
    fun `three sessions do not earn a verdict`() {
        // Three sessions floor the window to one per side; no verdict rather than a wrong one.
        val prompt = trendPrompt(
            mapOf(
                1L to sessions(
                    "2026-08-01" to 246.0, "2026-08-05" to 249.0, "2026-08-08" to 236.3
                )
            )
        )

        assertTrue(prompt.contains("too few to call a trend"))
        assertFalse(prompt.contains("REGRESS"))
        assertFalse(prompt.contains("PROG"))
        assertFalse(prompt.contains("PLATEAU"))
    }

    @Test
    fun `four sessions are enough to call one`() {
        val prompt = trendPrompt(
            mapOf(
                1L to sessions(
                    "2026-08-01" to 100.0, "2026-08-03" to 102.0,
                    "2026-08-06" to 120.0, "2026-08-08" to 124.0
                )
            )
        )

        assertTrue(prompt.contains("↑ PROG"))
        assertFalse(prompt.contains("too few to call a trend"))
    }

    @Test
    fun `trends are ordered by name so two brands of one machine sit together`() {
        val prompt = trendPrompt(
            mapOf(
                3L to sessions("2026-08-01" to 100.0, "2026-08-08" to 105.0),
                1L to sessions("2026-08-01" to 200.0, "2026-08-08" to 210.0),
                2L to sessions("2026-08-01" to 300.0, "2026-08-08" to 310.0)
            )
        )

        val order = listOf("Exercise 1:", "Exercise 2:", "Exercise 3:").map { prompt.indexOf(it) }
        assertTrue("all three must appear", order.none { it < 0 })
        assertEquals(order.sorted(), order)
    }

    // ── the document must not contradict itself ─────────────────────────────

    @Test
    fun `the listed target is the one the percentages were computed from`() {
        // At x1.05 round(11 x 1.05) = 12, so a scaled header contradicted baseline week lines.
        val prompt = engine.generatePrompt(
            workouts = emptyList(),
            config = ExportConfig(includedMetrics = setOf(MetricType.Volume)),
            activeProgram = null,
            weeklyVolume = mapOf(
                202632 to WeeklyVolumeData(
                    muscleVolumes = mapOf(MuscleGroup.BACK to 10.0),
                    avgRpe = null
                )
            ),
            muscleTargets = mapOf(MuscleGroup.BACK to 12),   // block-scaled
            baselineTargets = mapOf(MuscleGroup.BACK to 11)  // what the % actually uses
        ).first

        assertTrue("header must quote the baseline", prompt.contains("BACK: 11 sets"))
        assertFalse("the scaled figure must not be labelled a weekly target", prompt.contains("BACK: 12 sets"))
        assertTrue(prompt.contains("BACK: 10.0 sets / target 11 (91%)"))
    }

    @Test
    fun `a muscle with no saved target is still quoted unscaled under the baseline header`() {
        // No saved row -> default target, not the block-scaled figure.
        val prompt = engine.generatePrompt(
            workouts = emptyList(),
            config = ExportConfig(includedMetrics = setOf(MetricType.Volume)),
            activeProgram = null,
            weeklyVolume = mapOf(
                202632 to WeeklyVolumeData(
                    muscleVolumes = mapOf(MuscleGroup.BACK to 9.0),
                    avgRpe = null
                )
            ),
            muscleTargets = mapOf(MuscleGroup.BACK to 15),   // 10 × 1.50, an Accumulation Wk4
            baselineTargets = emptyMap()                     // nothing saved yet
        ).first

        // getDefaultTarget(BACK) = 10 — the same `base` computeEffectiveTarget scaled to get 15.
        assertTrue("the header must quote the unscaled default", prompt.contains("BACK: 10 sets"))
        assertFalse("the scaled figure must not appear as a baseline", prompt.contains("BACK: 15 sets"))
        // And the week line measures against the very number the header quotes.
        assertTrue(prompt.contains("BACK: 9.0 sets / target 10 (90%)"))
    }

    @Test
    fun `a muscle that is only ever secondary says so instead of just reading zero`() {
        val prompt = promptFor(
            weekly = mapOf(
                202632 to WeeklyVolumeData(
                    muscleVolumes = mapOf(MuscleGroup.CHEST to 8.0),
                    secondaryVolumes = mapOf(MuscleGroup.TRICEPS to 1.5),
                    avgRpe = null
                )
            ),
            targets = mapOf(MuscleGroup.CHEST to 8, MuscleGroup.TRICEPS to 6)
        )

        assertTrue(prompt.contains("Trained only as a secondary"))
        assertTrue(prompt.contains("TRICEPS"))
        // A muscle that IS a primary must not be swept in.
        assertFalse(prompt.substringAfter("Trained only as a secondary").startsWith(" in this window, so 0% against a primary-only target: CHEST"))
    }

    @Test
    fun `every block multiplier is distinguishable in print`() {
        // One decimal was not enough. Intensification week 2 is 1.05 and printed "1.0", telling
        // the model the week was unscaled while volume was up 5%. It rounded DOWN, not up: 1.05f
        // is stored as 1.04999995.
        val printed = BlockType.entries.flatMap { block ->
            (1..block.maxWeeks).map { week ->
                String.format(
                    java.util.Locale.US, "%.2f", block.weekConfig(week).volumeMultiplier
                )
            }
        }

        assertTrue("1.05 must not collapse to 1.0", printed.contains("1.05"))
        // Every distinct multiplier in the cycle must survive formatting as a distinct string,
        // or two different weeks read identically.
        val distinctValues = BlockType.entries.flatMap { block ->
            (1..block.maxWeeks).map { block.weekConfig(it).volumeMultiplier }
        }.distinct()
        assertEquals(distinctValues.size, printed.distinct().size)
    }

    @Test
    fun `the export window is stated once, up front`() {
        val prompt = engine.generatePrompt(
            workouts = emptyList(),
            config = ExportConfig(
                includedMetrics = setOf(MetricType.Program_CTX),
                dateRange = LocalDate.parse("2026-07-13") to LocalDate.parse("2026-08-10")
            ),
            activeProgram = AiReportEngine.ActiveProgramContext(
                name = "Upper/Lower Bench",
                blockType = com.example.mymenuapp.domain.BlockType.INTENSIFICATION,
                week = 2
            ),
            weeklyVolume = emptyMap()
        ).first

        // Three spans live in one document — summary, data quality and frequency — and none of
        // them used to say which was which.
        assertTrue(prompt.contains("Export window: 2026-07-13 – 2026-08-10"))
    }

    // ── B1: the number system the document is written in ────────────────────

    /** Device-locale formatting bug: Locale.setDefault in the test is what makes it fail without the fix. */
    @Test
    fun `the bodyweight uses this document's number system, not the phone's`() {
        val danish = java.util.Locale.forLanguageTag("da-DK")
        val original = java.util.Locale.getDefault()
        try {
            java.util.Locale.setDefault(danish)

            val prompt = promptWithBodyweight(116.4)

            assertTrue("expected a decimal point in: $prompt", prompt.contains("116.4"))
            assertFalse("a decimal comma reached the prompt: $prompt", prompt.contains("116,4"))
        } finally {
            java.util.Locale.setDefault(original)
        }
    }

    @Test
    fun `a session with no bodyweight says nothing rather than inventing a zero`() {
        val prompt = promptWithBodyweight(null)

        assertFalse(prompt.contains("Bodyweight"))
    }

    private fun promptWithBodyweight(bodyweightKg: Double?): String {
        val date = LocalDate.of(2026, 8, 12)
        val workout = PlannedWorkout(
            id = 1L, scheduledDate = date, programId = 1L, dayId = 1L, dayType = "PUSH",
            isCompleted = true, sleepQuality = 7, lifeStress = 3,
            bodyweightKg = bodyweightKg
        )
        val exercise = PlannedExercise(
            id = 10L, exerciseId = 100L, workoutId = 1L, order = 0,
            targetSets = 1, targetReps = 5, targetRpe = 8f
        )
        val set = SetInput(
            id = 1L, plannedExerciseId = 10L, setNumber = 1, reps = 5, rpe = 8f,
            weight = 152.5, isCompleted = true, volume = 762.5, estimated1RM = 177.9
        )
        return engine.generatePrompt(
            workouts = listOf(
                WorkoutWithExercisesAndSetsManual(
                    workout = workout,
                    exercises = listOf(
                        ExerciseWithSetsManual(exercise, "Bench Press", listOf(set))
                    )
                )
            ),
            config = ExportConfig(
                includedMetrics = setOf(MetricType.Recovery, MetricType.Notes)
            ),
            activeProgram = null,
            weeklyVolume = emptyMap(),
            muscleTargets = emptyMap(),
            baselineTargets = emptyMap()
        ).first
    }

    @Test
    fun `the prompt enforces a strict anti-slop and data-driven directive`() {
        val prompt = engine.generatePrompt(
            workouts = emptyList(),
            config = ExportConfig(),
            activeProgram = null,
            weeklyVolume = emptyMap()
        ).first

        assertTrue(prompt.contains("INSTRUCTIONS FOR COACHING & PLAN ADJUSTMENTS"))
        assertTrue(prompt.contains("DIRECTIVE (ANTI-SLOP)"))
        assertTrue(prompt.contains("Prohibit all motivational fluff"))
        assertTrue(prompt.contains("data-driven"))
        val targetExample = prompt.substringAfter("\"type\": \"ADJUST_TARGET\"").substringBefore("}")
        assertTrue(targetExample.contains("\"day\":"))
    }

    @Test
    fun `the instructions open with the task`() {
        val prompt = engine.generatePrompt(
            workouts = emptyList(),
            config = ExportConfig(),
            activeProgram = null,
            weeklyVolume = emptyMap()
        ).first

        val instructions = prompt.substringAfter("### INSTRUCTIONS FOR COACHING & PLAN ADJUSTMENTS").trim()
        assertTrue(
            instructions,
            instructions.startsWith(
                "- TASK: Assess the export window against the active block's targets and " +
                    "recommend concrete adjustments for the next sessions."
            )
        )
    }

    // ── scaled targets and calendar spans ───────────────────────────────────

    @Test
    fun `week lines scale by the active block multiplier, not by an unscaled baseline`() {
        val prompt = engine.generatePrompt(
            workouts = emptyList(),
            config = ExportConfig(includedMetrics = setOf(MetricType.Volume)),
            activeProgram = AiReportEngine.ActiveProgramContext(
                name = "Upper/Lower",
                blockType = BlockType.ACCUMULATION,
                week = 2
            ),
            weeklyVolume = mapOf(
                202632 to WeeklyVolumeData(
                    muscleVolumes = mapOf(MuscleGroup.BACK to 10.0),
                    avgRpe = null
                )
            ),
            muscleTargets = mapOf(MuscleGroup.BACK to 13),
            baselineTargets = mapOf(MuscleGroup.BACK to 10)
        ).first

        // 10 × 1.25 = 12.5 → 13. A null multiplier printed the unscaled 10 and 100%.
        assertTrue(prompt.contains("BACK: 10.0 sets / target 13 (77%)"))
    }

    @Test
    fun `every window is scaled by the block week its own sessions were logged in`() {
        val deloadStart = LocalDate.of(2026, 8, 3)
        val accumulationStart = LocalDate.of(2026, 8, 10)
        fun session(date: LocalDate, block: String, week: Int) = WorkoutWithExercisesAndSetsManual(
            workout = PlannedWorkout(
                id = date.toEpochDay(), scheduledDate = date, programId = 1L, dayId = 1L,
                dayType = "PUSH", isCompleted = true, blockType = block, weekInBlock = week
            ),
            exercises = emptyList()
        )

        val prompt = engine.generatePrompt(
            workouts = listOf(
                session(deloadStart, "DELOAD", 1),            // x0.50
                session(accumulationStart, "ACCUMULATION", 2) // x1.25
            ),
            config = ExportConfig(includedMetrics = setOf(MetricType.Volume)),
            activeProgram = AiReportEngine.ActiveProgramContext(
                name = "Upper/Lower",
                blockType = BlockType.ACCUMULATION,
                week = 2
            ),
            weeklyVolume = mapOf(
                deloadStart.toEpochDay().toInt() to WeeklyVolumeData(
                    muscleVolumes = mapOf(MuscleGroup.BACK to 10.0),
                    avgRpe = null,
                    label = "Rotation 1",
                    windowDays = 7
                ),
                accumulationStart.toEpochDay().toInt() to WeeklyVolumeData(
                    muscleVolumes = mapOf(MuscleGroup.BACK to 10.0),
                    avgRpe = null,
                    label = "Rotation 2",
                    windowDays = 7
                )
            ),
            muscleTargets = mapOf(MuscleGroup.BACK to 10),
            baselineTargets = mapOf(MuscleGroup.BACK to 10)
        ).first

        // 10 x 0.50 = 5 and 10 x 1.25 = 13. Holding the older row at the unscaled 10 printed
        // 100% for a deload week whose real target was half of that, so the two rows could not
        // be compared.
        assertTrue(prompt.contains("Rotation 1: BACK: 10.0 sets / target 5 (200%)"))
        assertTrue(prompt.contains("Rotation 2: BACK: 10.0 sets / target 13 (77%)"))
    }

    // R9:LOGIC-032
    @Test
    fun `a rotation with two block weeks is scaled by its newest session, not its oldest`() {
        val rotationStart = LocalDate.of(2026, 8, 10)
        fun session(date: LocalDate, block: String, week: Int) = WorkoutWithExercisesAndSetsManual(
            workout = PlannedWorkout(
                id = date.toEpochDay(), scheduledDate = date, programId = 1L, dayId = 1L,
                dayType = "PUSH", isCompleted = true, blockType = block, weekInBlock = week
            ),
            exercises = emptyList()
        )

        val prompt = engine.generatePrompt(
            workouts = listOf(
                session(rotationStart, "DELOAD", 1),            // x0.50, oldest in the window
                session(rotationStart.plusDays(4), "ACCUMULATION", 2) // x1.25, newest
            ),
            config = ExportConfig(includedMetrics = setOf(MetricType.Volume)),
            activeProgram = null,
            weeklyVolume = mapOf(
                rotationStart.toEpochDay().toInt() to WeeklyVolumeData(
                    muscleVolumes = mapOf(MuscleGroup.BACK to 10.0),
                    avgRpe = null,
                    label = "Rotation",
                    windowDays = 7
                )
            ),
            muscleTargets = mapOf(MuscleGroup.BACK to 10),
            baselineTargets = mapOf(MuscleGroup.BACK to 10)
        ).first

        // 10 x 1.25 = 13. Picking the oldest session printed the deload's 5, so the same
        // rotation read as half the work it actually was.
        assertTrue(prompt, prompt.contains("Rotation: BACK: 10.0 sets / target 13 (77%)"))
        assertFalse(prompt, prompt.contains("Rotation: BACK: 10.0 sets / target 5"))
    }

    // R9:LOGIC-019
    @Test
    fun `the shared trend band calls a move inside it a plateau and one outside it progress`() {
        val flat = E1rmTrendCalculator.of(listOf(100.0, 101.0))!!
        assertEquals(E1rmTrendCalculator.Direction.FLAT, flat.direction)

        val progress = E1rmTrendCalculator.of(listOf(100.0, 100.0, 110.0, 110.0))!!
        assertEquals(E1rmTrendCalculator.Direction.PROGRESS, progress.direction)
        assertEquals(10.0, progress.delta, 0.001)
    }

    @Test
    fun `weeks across a year boundary use elapsed weeks, not ISO week numbers`() {
        val prompt = engine.generatePrompt(
            workouts = emptyList(),
            config = ExportConfig(
                includedMetrics = emptySet(),
                dateRange = LocalDate.of(2024, 12, 23) to LocalDate.of(2025, 1, 5)
            ),
            activeProgram = null,
            weeklyVolume = emptyMap()
        ).first

        // Two calendar weeks. Subtracting ISO week numbers (202501 - 202452) claimed 50.
        assertTrue(prompt.contains("Weeks with logged sessions: 0/2"))
        assertFalse(prompt.contains("0/50"))
    }

    @Test
    fun `a range shorter than a week still counts every ISO week it touches`() {
        val prompt = engine.generatePrompt(
            workouts = emptyList(),
            config = ExportConfig(
                includedMetrics = emptySet(),
                // Thu W10 -> Tue W11: two calendar weeks, five days apart.
                dateRange = LocalDate.of(2026, 3, 5) to LocalDate.of(2026, 3, 10)
            ),
            activeProgram = null,
            weeklyVolume = emptyMap()
        ).first

        // A session on each day counted two distinct ISO weeks, but floor(5/7)+1 said one,
        // so the line read "2/1 weeks".
        assertTrue(prompt.contains("Weeks with logged sessions: 0/2"))
    }

    @Test
    fun `the running week's rest days are measured from the injected date`() {
        // Mon/Tue/Wed trained. On Friday two days remain, on Sunday four — the same data, and
        // the only thing that may move the number is the date the report is written for.
        val weekKey = LocalDate.of(2026, 10, 30).let {
            it.get(java.time.temporal.IsoFields.WEEK_BASED_YEAR) * 100 +
                    it.get(java.time.temporal.IsoFields.WEEK_OF_WEEK_BASED_YEAR)
        }
        val trained = listOf(
            LocalDate.of(2026, 10, 26),
            LocalDate.of(2026, 10, 27),
            LocalDate.of(2026, 10, 28)
        )

        fun promptOn(today: LocalDate): String = engine.generatePrompt(
            workouts = emptyList(),
            config = ExportConfig(includedMetrics = setOf(MetricType.Program_CTX)),
            activeProgram = AiReportEngine.ActiveProgramContext(
                name = "Upper/Lower",
                blockType = BlockType.ACCUMULATION,
                week = 1,
                extendedFrequencyWeeks = mapOf(weekKey to trained)
            ),
            weeklyVolume = emptyMap(),
            today = today
        ).first

        assertTrue(
            promptOn(LocalDate.of(2026, 10, 30))
                .contains("3 sessions (Mon, Tue, Wed) – 2 rest days (in progress)")
        )
        assertTrue(
            promptOn(LocalDate.of(2026, 11, 1))
                .contains("3 sessions (Mon, Tue, Wed) – 4 rest days (in progress)")
        )
    }

    @Test
    fun `rotation count never exceeds the rotations the window spans`() {
        val from = LocalDate.of(2026, 4, 29)
        val to = LocalDate.of(2026, 10, 29)
        fun rotation(start: LocalDate) = start.toEpochDay().toInt() to WeeklyVolumeData(
            muscleVolumes = mapOf(MuscleGroup.CHEST to 4.0),
            avgRpe = null,
            label = "Rotation",
            windowDays = 8
        )
        // Three rotations inside the window, plus 54 older ones that leaked in (57 rows in all).
        val inside = (0L..2L).map { rotation(from.plusDays(10 + it * 8)) }
        val outside = (1L..54L).map { rotation(from.minusDays(it * 3 + 10)) }
        val prompt = engine.generatePrompt(
            workouts = emptyList(),
            config = ExportConfig(includedMetrics = setOf(MetricType.Volume), dateRange = from to to),
            activeProgram = null,
            weeklyVolume = (inside + outside).toMap(),
            muscleTargets = emptyMap(),
            baselineTargets = emptyMap()
        ).first

        assertTrue(
            "numerator must count window rotations only; was: " +
                prompt.lines().first { it.contains("Rotations with logged sessions") },
            prompt.contains("- Rotations with logged sessions: 3/24 (8-day rotations)")
        )
    }

    // #140: a grid row clipped to 2 days must not hide or replace the 8-day rotation length.
    @Test
    fun `a clipped first row keeps the full rotation length in the summary and the count`() {
        val from = LocalDate.of(2026, 10, 6)
        val to = LocalDate.of(2026, 11, 3)
        fun rotation(start: LocalDate, days: Int) = start.toEpochDay().toInt() to WeeklyVolumeData(
            muscleVolumes = mapOf(MuscleGroup.CHEST to 4.0),
            avgRpe = null,
            label = "Rotation",
            windowDays = days
        )
        val rows = listOf(
            rotation(LocalDate.of(2026, 10, 13), 2),
            rotation(LocalDate.of(2026, 10, 15), 8),
            rotation(LocalDate.of(2026, 10, 23), 8)
        )
        val prompt = engine.generatePrompt(
            workouts = emptyList(),
            config = ExportConfig(includedMetrics = setOf(MetricType.Volume), dateRange = from to to),
            activeProgram = null,
            weeklyVolume = rows.toMap(),
            muscleTargets = emptyMap(),
            baselineTargets = emptyMap()
        ).first

        assertTrue(prompt.contains("> Rows are 8-day rotations, not calendar weeks."))
        assertTrue(prompt.contains("(8-day rotations)"))
        assertFalse(prompt.contains("2-day rotations"))
    }

    @Test
    fun `resolveTargetRpe resolves DoubleProgression targetRpe from json`() {
        val dpJson = """{"type":"DoubleProgression","minReps":8,"maxReps":12,"targetRpe":7.5,"smallestIncrementKg":2.5}"""
        val rpe = engine.resolveTargetRpe(dpJson, 8.0f)
        assertEquals(7.5f, rpe, 0.001f)
    }

    @Test
    fun `resolveTargetRpe falls back to exerciseTargetRpe when json is null`() {
        val rpe = engine.resolveTargetRpe(null, 7.0f)
        assertEquals(7.0f, rpe, 0.001f)
    }

    @Test
    fun `in progress current week is excluded from frequency average when completed weeks exist`() {
        val today = LocalDate.of(2026, 10, 30)
        val currentWeekKey = today.let {
            it.get(java.time.temporal.IsoFields.WEEK_BASED_YEAR) * 100 +
                it.get(java.time.temporal.IsoFields.WEEK_OF_WEEK_BASED_YEAR)
        }
        val completedWeeks = (1..8).associate { i ->
            val monday = LocalDate.of(2026, 8, 3).plusWeeks(i.toLong() - 1)
            val key = monday.get(java.time.temporal.IsoFields.WEEK_BASED_YEAR) * 100 +
                monday.get(java.time.temporal.IsoFields.WEEK_OF_WEEK_BASED_YEAR)
            key to listOf(monday, monday.plusDays(1), monday.plusDays(2), monday.plusDays(3))
        }
        val freqWeeks = completedWeeks + (currentWeekKey to listOf(LocalDate.of(2026, 10, 26)))

        val prompt = engine.generatePrompt(
            workouts = emptyList(),
            config = ExportConfig(includedMetrics = setOf(MetricType.Program_CTX)),
            activeProgram = AiReportEngine.ActiveProgramContext(
                name = "Upper/Lower",
                blockType = BlockType.ACCUMULATION,
                week = 1,
                extendedFrequencyWeeks = freqWeeks
            ),
            weeklyVolume = emptyMap(),
            today = today
        ).first

        assertTrue(prompt.contains("- Average over 8 weeks: 4.0 sessions/week – 3.0 rest days/week"))
    }

    @Test
    fun `partial RPE logging on a session flags mixed RPE sources in strength trends`() {
        val d1 = LocalDate.of(2026, 10, 1)
        val d2 = LocalDate.of(2026, 10, 5)
        val d3 = LocalDate.of(2026, 10, 10)
        val d4 = LocalDate.of(2026, 10, 15)

        fun workoutOn(id: Long, date: LocalDate, sets: List<SetInput>) = WorkoutWithExercisesAndSetsManual(
            workout = PlannedWorkout(
                id = id, scheduledDate = date, programId = 1L, dayId = 1L, dayType = "PUSH", isCompleted = true
            ),
            exercises = listOf(
                ExerciseWithSetsManual(
                    exercise = PlannedExercise(
                        id = id * 10, exerciseId = 100L, workoutId = id, order = 0,
                        targetSets = 2, targetReps = 5, targetRpe = 8f
                    ),
                    exerciseName = "Bench Press",
                    sets = sets
                )
            )
        )

        val workouts = listOf(
            workoutOn(1L, d1, listOf(
                SetInput(id = 1L, plannedExerciseId = 10L, setNumber = 1, reps = 5, rpe = 8f, weight = 100.0, isCompleted = true, volume = 500.0, estimated1RM = 116.7),
                SetInput(id = 2L, plannedExerciseId = 10L, setNumber = 2, reps = 5, rpe = null, weight = 100.0, isCompleted = true, volume = 500.0, estimated1RM = 116.7)
            )),
            workoutOn(2L, d2, listOf(
                SetInput(id = 3L, plannedExerciseId = 20L, setNumber = 1, reps = 5, rpe = null, weight = 100.0, isCompleted = true, volume = 500.0, estimated1RM = 116.7)
            )),
            workoutOn(3L, d3, listOf(
                SetInput(id = 4L, plannedExerciseId = 30L, setNumber = 1, reps = 5, rpe = 8f, weight = 105.0, isCompleted = true, volume = 525.0, estimated1RM = 122.5)
            )),
            workoutOn(4L, d4, listOf(
                SetInput(id = 5L, plannedExerciseId = 40L, setNumber = 1, reps = 5, rpe = 8f, weight = 105.0, isCompleted = true, volume = 525.0, estimated1RM = 122.5)
            ))
        )

        val prompt = engine.generatePrompt(
            workouts = workouts,
            config = ExportConfig(
                includedMetrics = setOf(MetricType.Strength_Trend),
                strengthTrendExerciseIds = setOf(100L)
            ),
            activeProgram = null,
            weeklyVolume = emptyMap()
        ).first

        assertTrue(prompt.contains("[MIXED RPE SOURCES: Compare with caution]"))
    }

    @Test
    fun `warmup set without RPE does not trigger mixed RPE sources warning`() {
        val d1 = LocalDate.of(2026, 10, 1)
        val d2 = LocalDate.of(2026, 10, 5)
        val d3 = LocalDate.of(2026, 10, 10)
        val d4 = LocalDate.of(2026, 10, 15)

        fun workoutOn(id: Long, date: LocalDate, sets: List<SetInput>) = WorkoutWithExercisesAndSetsManual(
            workout = PlannedWorkout(
                id = id, scheduledDate = date, programId = 1L, dayId = 1L, dayType = "PUSH", isCompleted = true
            ),
            exercises = listOf(
                ExerciseWithSetsManual(
                    exercise = PlannedExercise(
                        id = id * 10, exerciseId = 100L, workoutId = id, order = 0,
                        targetSets = 2, targetReps = 5, targetRpe = 8f
                    ),
                    exerciseName = "Bench Press",
                    sets = sets
                )
            )
        )

        val workouts = listOf(
            workoutOn(1L, d1, listOf(
                SetInput(id = 1L, plannedExerciseId = 10L, setNumber = 1, reps = 5, rpe = null, weight = 30.0, isCompleted = true, volume = 150.0, estimated1RM = 35.0),
                SetInput(id = 2L, plannedExerciseId = 10L, setNumber = 2, reps = 5, rpe = 8f, weight = 100.0, isCompleted = true, volume = 500.0, estimated1RM = 116.7)
            )),
            workoutOn(2L, d2, listOf(
                SetInput(id = 3L, plannedExerciseId = 20L, setNumber = 1, reps = 5, rpe = 8f, weight = 100.0, isCompleted = true, volume = 500.0, estimated1RM = 116.7)
            )),
            workoutOn(3L, d3, listOf(
                SetInput(id = 4L, plannedExerciseId = 30L, setNumber = 1, reps = 5, rpe = 8f, weight = 105.0, isCompleted = true, volume = 525.0, estimated1RM = 122.5)
            )),
            workoutOn(4L, d4, listOf(
                SetInput(id = 5L, plannedExerciseId = 40L, setNumber = 1, reps = 5, rpe = 8f, weight = 105.0, isCompleted = true, volume = 525.0, estimated1RM = 122.5)
            ))
        )

        val prompt = engine.generatePrompt(
            workouts = workouts,
            config = ExportConfig(
                includedMetrics = setOf(MetricType.Strength_Trend),
                strengthTrendExerciseIds = setOf(100L)
            ),
            activeProgram = null,
            weeklyVolume = emptyMap()
        ).first

        assertFalse(prompt.contains("[MIXED RPE SOURCES: Compare with caution]"))
    }

    @Test
    fun `data quality ISO weeks ignore out-of-range and empty workouts`() {
        val rangeStart = LocalDate.of(2026, 10, 5)
        val rangeEnd = LocalDate.of(2026, 10, 18) // 2 ISO weeks
        fun emptyWorkout(id: Long, date: LocalDate) = WorkoutWithExercisesAndSetsManual(
            workout = PlannedWorkout(id = id, scheduledDate = date, programId = 1L, dayId = 1L, dayType = "REST", isCompleted = false),
            exercises = emptyList()
        )
        fun completedWorkout(id: Long, date: LocalDate) = WorkoutWithExercisesAndSetsManual(
            workout = PlannedWorkout(id = id, scheduledDate = date, programId = 1L, dayId = 1L, dayType = "PUSH", isCompleted = true),
            exercises = listOf(
                ExerciseWithSetsManual(
                    exercise = PlannedExercise(id = id * 10, exerciseId = 1L, workoutId = id, order = 0, targetSets = 1, targetReps = 5, targetRpe = 8f),
                    exerciseName = "Bench Press",
                    sets = listOf(SetInput(id = id * 100, plannedExerciseId = id * 10, setNumber = 1, reps = 5, rpe = 8f, weight = 100.0, isCompleted = true, volume = 500.0, estimated1RM = 116.7))
                )
            )
        )

        val prompt = engine.generatePrompt(
            workouts = listOf(
                completedWorkout(1L, LocalDate.of(2026, 9, 28)), // outside range
                completedWorkout(2L, LocalDate.of(2026, 10, 6)), // inside week 1
                emptyWorkout(3L, LocalDate.of(2026, 10, 13))     // inside week 2, no completed work
            ),
            config = ExportConfig(includedMetrics = emptySet(), dateRange = rangeStart to rangeEnd),
            activeProgram = null,
            weeklyVolume = emptyMap()
        ).first

        assertTrue(prompt.contains("- Weeks with logged sessions: 1/2"))
    }
}
