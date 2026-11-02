package com.example.mymenuapp.ui.screens.training.log

import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.ProgressionEngine
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.ProgressionStrategy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutPageBuildersTest {

    private fun periodization(block: BlockType, week: Int) = ProgramPeriodization(
        programId = 1L,
        programName = "Test",
        blockType = block,
        weekInBlock = week,
        currentWeek = 1,
        progressionScheme = "RPE"
    )

    // ── buildTargetDisplay ──────────────────────────────────────────────────

    // R8:UI-011
    @Test
    fun `a stored target on a completed session omits the arrow and uses Next prefix`() {
        val display = buildTargetDisplay(
            nextWeight = 102.5,
            nextReps = 5,
            nextRpe = 8f,
            strategy = null,
            periodization = null,
            isCompletedSession = true
        )

        assertEquals("Next: 102.5 kg × 5 @ 8", display)
    }

    @Test
    fun `a stored target is shown as weight reps and RPE`() {
        val display = buildTargetDisplay(
            nextWeight = 102.5, nextReps = 5, nextRpe = 8f, strategy = null, periodization = null
        )

        assertEquals("→ 102.5 kg × 5 @ 8", display)
    }

    @Test
    fun `a whole-number target loses its decimal point`() {
        // Via the shared formatters, so the target line and the set rows cannot print the same
        // weight two different ways.
        val display = buildTargetDisplay(100.0, 5, 8.5f, strategy = null, periodization = null)

        assertEquals("→ 100 kg × 5 @ 8.5", display)
    }

    @Test
    fun `a target weight of zero is not a decision, so the plan is shown instead`() {
        // A progression that has not run yet leaves 0.0 here. Printing "→ 0 kg × 5 @ 8" would tell the
        // lifter to load an empty bar.
        val strategy = ProgressionStrategy.RpeAuto(
            targetReps = 6, targetRpe = 8f, backoffPercentage = 0.85f,
            backoffSetCount = 2, smallestIncrementKg = 2.5f
        )

        val display = buildTargetDisplay(0.0, 5, 8f, strategy = strategy, periodization = null)

        assertEquals("Plan: 6 reps @ 8", display)
    }

    @Test
    fun `an incomplete stored target falls back to the plan rather than printing a blank`() {
        val strategy = ProgressionStrategy.RpeAuto(
            targetReps = 6, targetRpe = 8f, backoffPercentage = 0.85f,
            backoffSetCount = 0, smallestIncrementKg = 2.5f
        )

        // Weight known, reps not: progression stores all three or none, so this is a corrupt row.
        val display = buildTargetDisplay(100.0, null, 8f, strategy = strategy, periodization = null)

        assertEquals("Plan: 6 reps @ 8", display)
    }

    @Test
    fun `a deload week says so, on both branches`() {
        val deload = periodization(BlockType.DELOAD, 1)
        val strategy = ProgressionStrategy.RpeAuto(
            targetReps = 6, targetRpe = 8f, backoffPercentage = 0.85f,
            backoffSetCount = 0, smallestIncrementKg = 2.5f
        )

        assertTrue(
            buildTargetDisplay(80.0, 5, 6f, strategy = null, periodization = deload)!!
                .startsWith("Deload ")
        )
        assertTrue(
            buildTargetDisplay(null, null, null, strategy = strategy, periodization = deload)!!
                .startsWith("Deload ")
        )
    }

    @Test
    fun `no target and no strategy produces null rather than an empty line`() {
        assertNull(buildTargetDisplay(null, null, null, strategy = null, periodization = null))
    }

    @Test
    fun `the plan line is formatted in the English number system`() {
        val strategy = ProgressionStrategy.RpeAuto(
            targetReps = 8, targetRpe = 7.5f, backoffPercentage = 0.9f,
            backoffSetCount = 3, smallestIncrementKg = 2.5f
        )

        val display = buildTargetDisplay(null, null, null, strategy = strategy, periodization = null)!!

        assertTrue("no comma may appear in '$display'", ',' !in display)
        assertEquals("Plan: 8 reps @ 7.5", display)
    }

    // ── the anchor on the plan line ─────────────────────────────────────────

    private val rpeAuto = ProgressionStrategy.RpeAuto(
        targetReps = 8, targetRpe = 8f, backoffPercentage = 0.85f,
        backoffSetCount = 0, smallestIncrementKg = 2.5f
    )

    @Test
    fun `the plan line carries the weight the session will be judged against`() {
        val display = buildTargetDisplay(
            nextWeight = null, nextReps = null, nextRpe = null,
            prescribedWeight = 107.5, strategy = rpeAuto, periodization = null
        )

        // The same weight×reps @rpe triple the stored-target branch uses, so one screen does not
        // print a prescription two ways.
        assertEquals("Plan: 107.5 kg × 8 @ 8", display)
    }

    @Test
    fun `an unknown anchor leaves the plan line exactly as it was`() {
        val display = buildTargetDisplay(
            nextWeight = null, nextReps = null, nextRpe = null,
            prescribedWeight = null, strategy = rpeAuto, periodization = null
        )

        assertEquals("Plan: 8 reps @ 8", display)
    }

    @Test
    fun `a zero anchor is unknown rather than a prescription of zero`() {
        val display = buildTargetDisplay(
            nextWeight = null, nextReps = null, nextRpe = null,
            prescribedWeight = 0.0, strategy = rpeAuto, periodization = null
        )

        assertEquals("Plan: 8 reps @ 8", display)
    }

    @Test
    fun `the anchor does not leak into the stored-target branch`() {
        // On a session that has been finished the line shows what comes NEXT; this session's own
        // anchor has already done its work and would only be a second number.
        val display = buildTargetDisplay(
            nextWeight = 102.5, nextReps = 5, nextRpe = 8f,
            prescribedWeight = 107.5, strategy = rpeAuto, periodization = null
        )

        assertEquals("→ 102.5 kg × 5 @ 8", display)
    }

    @Test
    fun `the anchor survives a deload prefix and keeps the back-off suffix`() {
        val strategy = rpeAuto.copy(backoffSetCount = 3, backoffPercentage = 0.9f)

        val display = buildTargetDisplay(
            nextWeight = null, nextReps = null, nextRpe = null,
            prescribedWeight = 107.5, strategy = strategy, periodization = periodization(BlockType.DELOAD, 1)
        )

        assertEquals("Deload Plan: 107.5 kg × 8 @ 8", display)
    }

    @Test
    fun `double progression with a known anchor shows the range and the weight`() {
        val strategy = ProgressionStrategy.DoubleProgression(minReps = 8, maxReps = 12, targetRpe = 8f)

        val display = buildTargetDisplay(
            nextWeight = null, nextReps = null, nextRpe = null,
            prescribedWeight = 100.0, strategy = strategy, periodization = null
        )

        assertEquals("Plan: 100 kg × 8–12 @ 8", display)
    }

    @Test
    fun `double progression without an anchor spells out the rep range`() {
        val strategy = ProgressionStrategy.DoubleProgression(minReps = 8, maxReps = 12, targetRpe = 8f)

        val display = buildTargetDisplay(
            nextWeight = null, nextReps = null, nextRpe = null,
            prescribedWeight = null, strategy = strategy, periodization = null
        )

        assertEquals("Plan: 8–12 reps @ 8", display)
    }

    // ── adjustStrategyForBlock ──────────────────────────────────────────────

    private val storedStrategy = ProgressionStrategy.RpeAuto(
        targetReps = 5, targetRpe = 8f, backoffPercentage = 0.85f,
        backoffSetCount = 2, smallestIncrementKg = 2.5f
    )

    @Test
    fun `no active program leaves the stored strategy exactly as it is`() {
        assertEquals(
            storedStrategy,
            adjustStrategyForBlock(storedStrategy, null, ProgressionPreset.BLOCK_DEFAULT)
        )
    }

    @Test
    fun `the block default is bent to the week`() {
        val intensification = periodization(BlockType.INTENSIFICATION, 2)
        val config = BlockType.INTENSIFICATION.weekConfig(2)

        val adjusted =
            adjustStrategyForBlock(storedStrategy, intensification, ProgressionPreset.BLOCK_DEFAULT)

        assertEquals(config.baseRpe, adjusted.targetRpe)
        assertEquals(config.backoffSets, adjusted.backoffSetCount)
        assertEquals(config.backoffPercent, adjusted.backoffPercentage)
    }

    @Test
    fun `the target reps and the increment are never touched by a block`() {
        // A block changes intensity and volume. Rep target is the exercise's job, and the
        // smallest increment is a property of the lifter's plates — neither is the week's to move.
        val adjusted = adjustStrategyForBlock(
            storedStrategy, periodization(BlockType.PEAK, 1), ProgressionPreset.BLOCK_DEFAULT
        )

        assertEquals(5, adjusted.targetReps)
        assertEquals(2.5f, adjusted.smallestIncrementKg)
    }

    @Test
    fun `a custom preset overrules the block, which is the whole point of storing it`() {
        val adjusted = adjustStrategyForBlock(
            storedStrategy, periodization(BlockType.DELOAD, 1), ProgressionPreset.CUSTOM
        )

        assertEquals(storedStrategy, adjusted)
    }

    @Test
    fun `every non-default preset survives the block untouched`() {
        // The `!= BLOCK_DEFAULT` branch, over the whole enum rather than one example: a preset
        // added later must not silently start being overwritten by the week's config.
        val deload = periodization(BlockType.DELOAD, 1)
        ProgressionPreset.entries
            .filter { it != ProgressionPreset.BLOCK_DEFAULT }
            .forEach { preset ->
                assertEquals(
                    "$preset must not be bent by the block",
                    storedStrategy,
                    adjustStrategyForBlock(storedStrategy, deload, preset)
                )
            }
    }

    @Test
    fun `a deload asks for a lower RPE than an accumulation week`() {
        val inDeload = adjustStrategyForBlock(
            storedStrategy, periodization(BlockType.DELOAD, 1), ProgressionPreset.BLOCK_DEFAULT
        )
        val inAccumulation = adjustStrategyForBlock(
            storedStrategy, periodization(BlockType.ACCUMULATION, 1), ProgressionPreset.BLOCK_DEFAULT
        )

        assertTrue(
            "deload ${inDeload.targetRpe} should be easier than accumulation ${inAccumulation.targetRpe}",
            inDeload.targetRpe < inAccumulation.targetRpe
        )
    }

    // ── buildPreviewSetInputs ───────────────────────────────────────────────

    private val metrics = listOf(
        ProgressionEngine.BackoffMetrics(weight = 85.0, reps = 5, rpe = 8f),
        ProgressionEngine.BackoffMetrics(weight = 85.0, reps = 5, rpe = 8.5f)
    )

    @Test
    fun `preview sets are numbered on from the set they follow`() {
        val previews = buildPreviewSetInputs(metrics, plannedExerciseId = 7L, startingSetNumber = 2)

        assertEquals(listOf(2, 3), previews.map { it.setNumber })
    }

    @Test
    fun `preview sets are marked auto-generated and not completed`() {
        val previews = buildPreviewSetInputs(metrics, 7L, 2)

        assertTrue(previews.all { it.isAutoGenerated })
        assertTrue(previews.none { it.isCompleted })
    }

    @Test
    fun `preview volume and e1RM are zero, because nothing has been lifted yet`() {
        // A preview counted as volume would inflate the muscle bar with work not done.
        val previews = buildPreviewSetInputs(metrics, 7L, 2)

        assertTrue(previews.all { it.volume == 0.0 && it.estimated1RM == 0.0 })
    }

    @Test
    fun `preview ids are negative, so they cannot be mistaken for database rows`() {
        val previews = buildPreviewSetInputs(metrics, 7L, 2)

        assertTrue(previews.all { it.id < 0 })
    }

    @Test
    fun `the same preview row gets the same id every time the page is rebuilt`() {
        // The reason this is one shared function rather than three call sites: a random id would
        // make Compose tear the row down on every recomposition, and would make "has this preview
        // already been persisted" unanswerable.
        val first = buildPreviewSetInputs(metrics, 7L, 2)
        val second = buildPreviewSetInputs(metrics, 7L, 2)

        assertEquals(first.map { it.id }, second.map { it.id })
    }

    @Test
    fun `two exercises cannot collide on a preview id`() {
        val a = buildPreviewSetInputs(metrics, plannedExerciseId = 1L, startingSetNumber = 2)
        val b = buildPreviewSetInputs(metrics, plannedExerciseId = 2L, startingSetNumber = 2)

        assertNotEquals(a.map { it.id }.toSet(), b.map { it.id }.toSet())
        assertTrue((a.map { it.id } + b.map { it.id }).toSet().size == 4)
    }

    @Test
    fun `a negative planned exercise id still yields a negative preview id`() {
        // An optimistically added exercise has a negative temp id until its insert returns, and
        // `-(-5 * 1_000_000 + n)` would come out positive without the abs().
        val previews = buildPreviewSetInputs(metrics, plannedExerciseId = -5L, startingSetNumber = 1)

        assertTrue("ids were ${previews.map { it.id }}", previews.all { it.id < 0 })
    }

    @Test
    fun `no metrics produces no rows`() {
        assertTrue(buildPreviewSetInputs(emptyList(), 7L, 2).isEmpty())
    }

    // ── calculateLoadSuggestion ─────────────────────────────────────────────

    private fun planned(targetReps: Int = 5, targetRpe: Float? = 8f) = PlannedExercise(
        id = 1L, exerciseId = 10L, workoutId = 1L, order = 0,
        targetSets = 3, targetReps = targetReps, targetRpe = targetRpe
    )

    private fun historySet(e1rm: Double) = SetInput(
        id = 1L, plannedExerciseId = 1L, setNumber = 1, reps = 5, weight = 100.0,
        volume = 500.0, estimated1RM = e1rm, isCompleted = true
    )

    // ── completedSummary ────────────────────────────────────────────────────

    private fun doneSet(
        weight: Double,
        reps: Int,
        rpe: Float? = null,
        setNumber: Int = 1,
        isCompleted: Boolean = true,
        isAutoGenerated: Boolean = false
    ) = SetInput(
        id = setNumber.toLong(), plannedExerciseId = 1L, setNumber = setNumber, reps = reps,
        weight = weight, volume = weight * reps, estimated1RM = weight * (1 + reps / 30.0),
        rpe = rpe, isCompleted = isCompleted, isAutoGenerated = isAutoGenerated
    )

    @Test
    fun `a single set is printed as itself`() {
        assertEquals("✓ 100 kg × 5 @ 8", completedSummary(listOf(doneSet(100.0, 5, rpe = 8f))))
    }

    @Test
    fun `a set without RPE loses the suffix rather than printing an empty one`() {
        assertEquals("✓ 100 kg × 5", completedSummary(listOf(doneSet(100.0, 5))))
    }

    @Test
    fun `sets that are all the same collapse to a count`() {
        val sets = (1..3).map { doneSet(107.5, 8, rpe = 8f, setNumber = it) }
        assertEquals("✓ 3 × 107.5 kg × 8 @ 8", completedSummary(sets))
    }

    @Test
    fun `sets that differ report the top one, by estimated 1RM rather than by weight`() {
        // The heaviest load is not always the best set: 100×8 beats 110×3 on e1RM, and the summary
        // has to name the set the session is actually judged by.
        val sets = listOf(doneSet(110.0, 3, setNumber = 1), doneSet(100.0, 8, setNumber = 2))
        assertEquals("✓ Top 100 kg × 8", completedSummary(sets))
    }

    @Test
    fun `auto-generated back-off sets are not the session's result`() {
        // They are the app's suggestion, not the lifter's work — counting them would let a set
        // nobody performed name the session.
        val sets = listOf(
            doneSet(100.0, 5, setNumber = 1),
            doneSet(200.0, 5, setNumber = 2, isAutoGenerated = true)
        )
        assertEquals("✓ 100 kg × 5", completedSummary(sets))
    }

    @Test
    fun `an unfinished set does not count towards the result`() {
        val sets = listOf(
            doneSet(100.0, 5, setNumber = 1),
            doneSet(200.0, 5, setNumber = 2, isCompleted = false)
        )
        assertEquals("✓ 100 kg × 5", completedSummary(sets))
    }

    @Test
    fun `nothing completed by hand produces null, so the caller omits the line`() {
        assertNull(completedSummary(emptyList()))
        assertNull(completedSummary(listOf(doneSet(100.0, 5, isCompleted = false))))
        assertNull(completedSummary(listOf(doneSet(100.0, 5, isAutoGenerated = true))))
    }

    // ── buildNextSessionDisplay ─────────────────────────────────────────────

    private fun nextLine(
        weight: Double? = 107.5,
        reps: Int? = 8,
        rpe: Float? = 8f,
        sets: List<SetInput> = emptyList()
    ) = buildNextSessionDisplay(weight, reps, rpe, sets)

    @Test
    fun `an undecided next target prints nothing rather than a blank line`() {
        assertNull("no weight", nextLine(weight = null))
        assertNull("zero is not a decision", nextLine(weight = 0.0))
        assertNull("negative is not a decision", nextLine(weight = -5.0))
        assertNull("no reps", nextLine(reps = null))
        assertNull("no RPE", nextLine(rpe = null))
    }

    @Test
    fun `with nothing logged today the RPE is spelled out`() {
        assertEquals("Next: 107.5 kg × 8 @ 8", nextLine())
    }

    @Test
    fun `the RPE suffix is dropped when today's top set already hit it`() {
        // Otherwise the row says "@8" directly under a result that was itself @8 — the same
        // number twice, on the one line that exists to say what CHANGES next time.
        assertEquals("Next: 107.5 kg × 8", nextLine(sets = listOf(doneSet(107.5, 8, rpe = 8f))))
    }

    @Test
    fun `the RPE suffix stays when today's top set landed somewhere else`() {
        assertEquals("Next: 107.5 kg × 8 @ 8", nextLine(sets = listOf(doneSet(107.5, 8, rpe = 9f))))
    }

    @Test
    fun `the comparison tolerates float drift rather than demanding equality`() {
        // Stored as Float through Room and arithmetic, so 8f is not reliably 8f. The rule is
        // abs(diff) < 0.001f, and both sides of that boundary are pinned here.
        assertEquals("Next: 107.5 kg × 8", nextLine(sets = listOf(doneSet(107.5, 8, rpe = 8.0004f))))
        assertEquals("Next: 107.5 kg × 8 @ 8", nextLine(sets = listOf(doneSet(107.5, 8, rpe = 8.01f))))
    }

    @Test
    fun `a set logged without an RPE cannot suppress the suffix`() {
        assertEquals("Next: 107.5 kg × 8 @ 8", nextLine(sets = listOf(doneSet(107.5, 8, rpe = null))))
    }

    @Test
    fun `today's top set is the one the suffix rule reads, chosen by estimated 1RM`() {
        // 100×8 outranks 110×3 on e1RM, so its RPE is the one compared — picking by load would
        // read 110×3's @9 and print a suffix that should not be there.
        val sets = listOf(
            doneSet(110.0, 3, rpe = 9f, setNumber = 1),
            doneSet(100.0, 8, rpe = 8f, setNumber = 2)
        )
        assertEquals("Next: 107.5 kg × 8", nextLine(sets = sets))
    }

    @Test
    fun `sets the lifter did not perform are not today's top set`() {
        val sets = listOf(
            doneSet(107.5, 8, rpe = 9f, setNumber = 1),
            doneSet(200.0, 8, rpe = 8f, setNumber = 2, isAutoGenerated = true),
            doneSet(300.0, 8, rpe = 8f, setNumber = 3, isCompleted = false)
        )
        // The @9 set is the only real one, so the suffix survives.
        assertEquals("Next: 107.5 kg × 8 @ 8", nextLine(sets = sets))
    }

    @Test
    fun `the completed form never collides with the open-session form`() {
        // The bug was that a completed row rendered buildTargetDisplay's output on the line that
        // should carry this one, so the two read identically. They must stay distinguishable at a
        // glance: "✓" for what happened, "→" for what is asked next.
        val done = completedSummary(listOf(doneSet(107.5, 8, rpe = 8f)))
        val next = buildTargetDisplay(
            nextWeight = 107.5, nextReps = 8, nextRpe = 8f,
            strategy = null, periodization = null
        )
        assertNotEquals(done, next)
        assertTrue(done!!.startsWith("✓"))
        assertTrue(next!!.startsWith("→"))
    }

    @Test
    fun `no history and no record suggests nothing rather than zero kilos`() {
        // An empty field is honest for an exercise never performed; "0 kg" is a statement.
        assertNull(calculateLoadSuggestion(planned(), emptyList(), historicalBest1RM = 0.0))
    }

    @Test
    fun `the suggestion is floored to the increment, never rounded up`() {
        val strategy = ProgressionStrategy.RpeAuto(
            targetReps = 5, targetRpe = 8f, backoffPercentage = 0.85f,
            backoffSetCount = 2, smallestIncrementKg = 2.5f
        )

        val suggestion = calculateLoadSuggestion(
            planned(), listOf(historySet(120.0)), historicalBest1RM = 0.0, parsedStrategy = strategy
        )!!

        assertEquals("must land on a loadable weight", 0.0, suggestion % 2.5, 1e-9)
        val exact = com.example.mymenuapp.domain.OneRMCalculator.estimateLoad(120.0, 5, 8f)
        assertTrue("$suggestion must not exceed the exact $exact", suggestion <= exact + 1e-9)
    }

    @Test
    fun `the better of last session and best ever is used as the baseline`() {
        val fromRecord = calculateLoadSuggestion(planned(), listOf(historySet(100.0)), 150.0)!!
        val fromHistory = calculateLoadSuggestion(planned(), listOf(historySet(150.0)), 100.0)!!

        assertEquals("both name a baseline of 150", fromRecord, fromHistory, 1e-9)
    }

    @Test
    fun `the best set in history wins, not the last one in the list`() {
        val suggestion = calculateLoadSuggestion(
            planned(), listOf(historySet(150.0), historySet(90.0)), historicalBest1RM = 0.0
        )
        val fromBestOnly = calculateLoadSuggestion(
            planned(), listOf(historySet(150.0)), historicalBest1RM = 0.0
        )

        assertEquals(fromBestOnly, suggestion)
    }

    @Test
    fun `a history of only uncounted sets falls back to the record`() {
        // estimated1RM is 0.0 for a set that was never completed; treating that as a baseline
        // would suggest an empty bar after a session the lifter abandoned.
        val suggestion = calculateLoadSuggestion(planned(), listOf(historySet(0.0)), 140.0)

        assertEquals(calculateLoadSuggestion(planned(), emptyList(), 140.0), suggestion)
    }

    @Test
    fun `a target of zero reps is treated as eight rather than dividing by nothing`() {
        val suggestion = calculateLoadSuggestion(planned(targetReps = 0), emptyList(), 140.0)

        assertEquals(calculateLoadSuggestion(planned(targetReps = 8), emptyList(), 140.0), suggestion)
    }

    // ── formatSetTarget / formatSessionDuration ─────────────────────────────

    @Test
    fun `a set target is spelled the same way on the Next line and in the report`() {
        assertEquals("102.5 kg × 5 @ 7", formatSetTarget(102.5, "5", 7f))
        assertEquals("102.5 kg × 5", formatSetTarget(102.5, "5", null))
        assertEquals("Next: 102.5 kg × 5 @ 7", buildNextSessionDisplay(102.5, 5, 7f, emptyList()))
    }

    @Test
    fun `a plan without an anchor spells reps instead of a weight`() {
        assertEquals("8 reps @ 7", formatSetTarget(null, "8", 7f))
        assertEquals("8–12 reps @ 7", formatSetTarget(null, "8–12", 7f))
    }

    @Test
    fun `duration over an hour is written in hours and minutes, never as a clock reading`() {
        assertEquals("1 h 05 min", formatSessionDuration(65))
        assertEquals("47 min", formatSessionDuration(47))
        assertEquals("2 h 00 min", formatSessionDuration(120))
    }

    @Test
    fun `the duration tile keeps hours in the value and minutes as the unit`() {
        assertEquals("1 h 05" to "min", durationTileParts(65))
        assertEquals("47" to "min", durationTileParts(47))
    }

    @Test
    fun `no strategy falls back to two and a half kilos`() {
        val suggestion = calculateLoadSuggestion(planned(), emptyList(), 140.0)!!

        assertEquals(0.0, suggestion % 2.5, 1e-9)
    }

    @Test
    fun `a smaller increment gives a suggestion at least as close to the exact figure`() {
        val fine = ProgressionStrategy.RpeAuto(
            targetReps = 5, targetRpe = 8f, backoffPercentage = 0.85f,
            backoffSetCount = 2, smallestIncrementKg = 1.0f
        )

        val coarse = calculateLoadSuggestion(planned(), emptyList(), 140.0)!!
        val precise = calculateLoadSuggestion(planned(), emptyList(), 140.0, fine)!!

        assertTrue("$precise should not be below the 2.5kg floor $coarse", precise >= coarse)
    }

    // K3:DATA-11
    @Test
    fun `a double progression slot floors to its own increment`() {
        val doubleProgression = ProgressionStrategy.DoubleProgression(
            minReps = 5, maxReps = 8, targetRpe = 8f, smallestIncrementKg = 1.0f
        )

        val suggestion = calculateLoadSuggestion(planned(), emptyList(), 140.0, doubleProgression)!!

        assertEquals(116.0, suggestion, 1e-9)
    }

    @Test
    fun `asking for more reps at the same record suggests less weight`() {
        val forFives = calculateLoadSuggestion(planned(targetReps = 5), emptyList(), 140.0)!!
        val forTens = calculateLoadSuggestion(planned(targetReps = 10), emptyList(), 140.0)!!

        assertTrue("$forTens should be lighter than $forFives", forTens < forFives)
    }
}
