package com.example.mymenuapp.ui.screens.analytics

import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.domain.BlockType
import kotlinx.serialization.json.Json
import java.time.LocalDate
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

    // ── a finished session describes, a coming one prescribes ───────────────

    @Test
    fun `a coming session states the back-off count`() {
        val prompt = nextSessionPrompt(
            AiReportEngine.NextSessionSlot(
                exerciseName = "Bench Press",
                sets = 1, reps = 3, rpe = 8.5f,
                weightKg = 137.5, weightIsProgressed = true,
                progressionStrategyJson =
                    """{"type":"RpeAuto","targetRpe":8.5,"targetReps":3,"backoffPercentage":0.85,"backoffSetCount":2,"smallestIncrementKg":2.5}""",
                progressionPreset = "HIT_STANDARD"
            )
        )

        // Here the strategy IS the prescription, so the count is a fact about what will happen.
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

        assertTrue(prompt.contains("main lift"))
        assertTrue(prompt.contains("sets after the first are programmed back-offs"))
        assertFalse("a count can only ever add a way to be wrong", prompt.contains("1 back-off at"))
    }

    // ── RPE adherence: which sets, and against which target ─────────────────
    //
    // Both were wrong here in the same way, and neither was caught by a test: the samples were
    // filtered on `!isAutoGenerated` and every set was scored against the TOP set's target. The
    // arithmetic was shared with AnalyticsCalculator; the definition was not. Rule 14 — enumerate
    // every axis two definitions differ on, not only the one that prompted the work.

    private fun adherenceLine(sets: List<SetInput>, strategy: String?): String =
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
            .lineSequence()
            .first { it.contains("RPE adherence") }

    @Test
    fun `a performed back-off is scored against the back-off RPE, not the top set's`() {
        // Top set programmed at 8.0 and taken at 7.5; two back-offs programmed at 7.0 — the floor
        // ProgressionEngine.backoffRpe applies — and taken at exactly 7.0. Two of three sets were
        // executed precisely as written.
        //
        // Scored against 8.0 throughout, all three miss and the document reported 0% on-target to
        // a language model, for a session that followed the plan. That is the failure
        // backoffRpe's own note warns about: "measuring it against the top set's target instead
        // reported the lifter as under plan for following the plan."
        val line = adherenceLine(
            sets = listOf(
                loggedSet(1, 127.5, 5, 7.5f),
                loggedSet(2, 107.5, 8, 7.0f),
                loggedSet(3, 107.5, 8, 7.0f)
            ),
            strategy = """{"type":"RpeAuto","targetRpe":8.0,"targetReps":5,"backoffPercentage":0.85,"backoffSetCount":2,"smallestIncrementKg":2.5}"""
        )

        assertTrue(line, line.contains("66% on-target"))
        assertTrue(line, line.contains("(2/3 rated sets)"))
    }

    @Test
    fun `a completed set the app drew first is still work the lifter did`() {
        // `isAutoGenerated` marks a row the app WROTE, not a set the lifter skipped. A back-off
        // persisted when the top set was logged keeps the flag through updateCompleted, so a
        // ticked-off back-off carries it forever — which is exactly what B7 removed from the
        // hard-set count. Filtering on it here excluded the sets most likely to miss target, so a
        // lifter who overshot every back-off read as fully compliant.
        val line = adherenceLine(
            sets = listOf(
                loggedSet(1, 127.5, 5, 8.0f),
                loggedSet(2, 107.5, 8, 9.5f, isAutoGenerated = true)
            ),
            strategy = """{"type":"RpeAuto","targetRpe":8.0,"targetReps":5,"backoffPercentage":0.85,"backoffSetCount":1,"smallestIncrementKg":2.5}"""
        )

        // Set 2 was programmed at 7.0 and taken at 9.5. Excluded, this session read
        // "100% on-target (1/1 rated sets)" — one set, perfect, and the miss invisible.
        assertTrue(line, line.contains("50% on-target"))
        assertTrue(line, line.contains("(1/2 rated sets)"))
        assertTrue("the overshoot reaches the average too", line.contains("avg +1.3"))
    }

    @Test
    fun `a straight-sets slot scores every set against the one target`() {
        // The back-off rule keys off the slot's strategy, not off the set number alone. An
        // accessory's fourth set is not a back-off and must not be given a target two RPE lower.
        val line = adherenceLine(
            sets = listOf(
                loggedSet(1, 20.0, 12, 8.0f),
                loggedSet(2, 20.0, 12, 8.0f),
                loggedSet(3, 20.0, 12, 8.0f)
            ),
            strategy = """{"type":"RpeAuto","targetRpe":8.0,"targetReps":12,"backoffPercentage":0.0,"backoffSetCount":0,"smallestIncrementKg":1.0}"""
        )

        assertTrue(line, line.contains("100% on-target"))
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
        // The failure this guards is not a wrong verdict but a document that contradicts itself:
        // "PLATEAU (within 2.5% noise)" printed beside a 3.1% move that was judged against 3.54%.
        // Four sessions -> two per side -> band 3.54%. The move is +3.1%: over the default
        // 2.5% band, under the widened one.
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
                sets = 1, reps = 3, rpe = 8.5f,
                weightKg = 137.5, weightIsProgressed = true
            )
        )

        // Everything else in the document is history. A model asked what to do on Monday used to
        // have to invent the prescription it was commenting on.
        assertTrue(prompt.contains("NEXT SESSION"))
        assertTrue(prompt.contains("Day: Upper 1 - Strength"))
        assertTrue(prompt.contains("Bench Press: 1×3 @8.5 · 137.5kg (computed)"))
        // Not "(progressed)": the flag means the app worked out a number, not that the
        // number went up. A held prescription carries it too.
        assertFalse(prompt.contains("(progressed)"))
    }

    @Test
    fun `a weight the app did not compute is not dressed up as one`() {
        val prompt = nextSessionPrompt(
            AiReportEngine.NextSessionSlot(
                exerciseName = "Lateral Raise",
                sets = 3, reps = 12, rpe = 8.0f,
                weightKg = 35.0, weightIsProgressed = false
            )
        )

        // The slot's stored weight only tracks progression when auto-sync is on, so presenting it
        // as the computed target would be the export claiming more than it knows.
        assertFalse(prompt.contains("(computed)"))
        assertTrue(prompt.contains("Lateral Raise: 3×12 @8.0 · 35.0kg"))
    }

    @Test
    fun `a slot with no weight says so rather than printing zero`() {
        val prompt = nextSessionPrompt(
            AiReportEngine.NextSessionSlot(
                exerciseName = "Crunches",
                sets = 3, reps = 20, rpe = 8.0f,
                weightKg = null, weightIsProgressed = false
            )
        )

        assertTrue(prompt.contains("weight not set"))
        assertFalse(prompt.contains("0.0kg"))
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
        assertTrue(prompt.contains("ROTATIONS of 8 days"))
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
        assertFalse(prompt.contains("ROTATIONS of"))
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
        // `daily.size / 2` floors to 1 at three sessions, so the endpoint window collapsed to a
        // single session per side — the first-vs-last comparison the averaging replaced. It
        // shipped that way: Deadlift and 45° Leg Press each had three sessions and were both
        // called REGRESS while the bar weight had gone up and only the reps had come down.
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
        // The header printed the block-SCALED target while every week line printed the baseline,
        // and the note above both claimed they were baseline. At Intensification Wk2 (×1.05)
        // round(11 × 1.05) = 12, so the document said "BACK: 12 sets" over a table measuring
        // against 11 — every other muscle rounded back to itself and hid it.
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
        // `baselineTargets` only holds muscles with a SAVED row; `muscleTargets` is block-scaled
        // across all eleven. A muscle with no row fell through to the SCALED figure, printed under
        // a header that promises "before block scaling". Not reachable on the owner's data — all
        // eleven rows exist — but it is exactly the state a fresh install is in before the first
        // save, and the header must be true there too.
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
                    secondaryVolumes = mapOf(MuscleGroup.FOREARMS to 1.5),
                    avgRpe = null
                )
            ),
            targets = mapOf(MuscleGroup.CHEST to 8, MuscleGroup.FOREARMS to 6)
        )

        // Forearms read "0.0 sets / target 6 (0%)" three weeks running beside "+1.5 sec", which
        // invites a recommendation to add direct work for something already being trained.
        assertTrue(prompt.contains("Trained only as a secondary"))
        assertTrue(prompt.contains("FOREARMS"))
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

    /**
     * The bug: `"%.1f".format(it)` with no locale follows the *device's* locale, not this
     * document's. On a Danish phone the bodyweight printed "116,4" while every other weight in
     * the same report printed "152.5" — two number systems handed to a language model as fact,
     * with nothing anywhere saying which is which.
     *
     * `Locale.setDefault` is what makes this test worth having. Asserting `contains("116.4")`
     * on an English CI machine is green whether or not the bug is present; the whole failure
     * mode is that the default is something else. Restored in a `finally` because a leaked
     * default would quietly change every other test in the run.
     */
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
    }
}
