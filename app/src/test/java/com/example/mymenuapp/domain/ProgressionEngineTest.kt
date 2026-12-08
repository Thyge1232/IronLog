package com.example.mymenuapp.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressionEngineTest {

    private val defaultStrategy = ProgressionStrategy.RpeAuto(
        targetRpe = 8.0f,
        targetReps = 8,
        backoffPercentage = 0.85f,
        backoffSetCount = 2,
        smallestIncrementKg = 2.5f
    )

    /** Straight sets: no back-offs, so every logged set is evidence. */
    private val straightSets = defaultStrategy.copy(backoffSetCount = 0, backoffPercentage = 0f)

    private fun set(
        number: Int,
        weight: Double = 100.0,
        reps: Int = 8,
        rpe: Float? = 7.5f,
        completed: Boolean = true,
        auto: Boolean = false,
    ) = LoggedSetData(number, weight, reps, rpe, completed, auto)

    @Test
    fun `no lifting history returns a zero target`() {
        val target = ProgressionEngine.calculateNextSessionTarget(
            strategy = defaultStrategy,
            sets = emptyList()
        )

        assertEquals(0.0, target.weight, 0.0)
    }

    @Test
    fun `hitting target reps at or under target RPE progresses the weight up`() {
        val target = ProgressionEngine.calculateNextSessionTarget(
            strategy = defaultStrategy,
            sets = listOf(set(1, reps = 8, rpe = 7.5f))
        )

        assertEquals(102.5, target.weight, 0.0)
    }

    @Test
    fun `missing target reps at high effort holds weight on a first failure`() {
        val target = ProgressionEngine.calculateNextSessionTarget(
            strategy = defaultStrategy,
            sets = listOf(set(1, reps = 5, rpe = 9.5f)),
            failureStreak = 0
        )

        assertEquals(100.0, target.weight, 0.0)
    }

    @Test
    fun `missing target reps at high effort drops weight after a repeated failure`() {
        val target = ProgressionEngine.calculateNextSessionTarget(
            strategy = defaultStrategy,
            sets = listOf(set(1, reps = 5, rpe = 9.5f)),
            failureStreak = 1
        )

        assertEquals(97.5, target.weight, 0.0)
    }

    @Test
    fun `hitting target reps but grinding at high RPE holds the weight`() {
        val target = ProgressionEngine.calculateNextSessionTarget(
            strategy = defaultStrategy,
            sets = listOf(set(1, reps = 8, rpe = 9.0f))
        )

        assertEquals(100.0, target.weight, 0.0)
    }

    @Test
    fun `floorToIncrement rounds down to the nearest increment`() {
        assertEquals(100.0, ProgressionEngine.floorToIncrement(101.3, 2.5f), 0.0)
        assertEquals(102.5, ProgressionEngine.floorToIncrement(102.5, 2.5f), 0.0)
    }

    @Test
    fun `a back-off is programmed two RPE below its top set`() {
        assertEquals(7f, ProgressionEngine.backoffRpe(9f), 0.0f)
        assertEquals(8f, ProgressionEngine.backoffRpe(10f), 0.0f)
    }

    @Test
    fun `a back-off never drops below the hard-set threshold`() {
        assertEquals(HardSetConstants.RPE_THRESHOLD, ProgressionEngine.backoffRpe(8f), 0.0f)
        assertEquals(HardSetConstants.RPE_THRESHOLD, ProgressionEngine.backoffRpe(5f), 0.0f)
    }

    // R9:LOGIC-017: strategier uden om Custom-arket (fx gemt JSON på 6,5) skal have samme gulv.
    @Test
    fun `a strategy with back-offs prescribes a top set on or above the floor`() {
        val belowFloor = defaultStrategy.copy(targetRpe = 6.5f)

        assertEquals(7f, ProgressionEngine.prescribedTopRpe(belowFloor, 6.5f), 0.0f)
        assertEquals(9f, ProgressionEngine.prescribedTopRpe(belowFloor, 9f), 0.0f)
        assertEquals(6.5f, ProgressionEngine.prescribedTopRpe(straightSets, 6.5f), 0.0f)
        assertEquals(6.5f, ProgressionEngine.prescribedTopRpe(belowFloor.copy(backoffSetCount = 0), 6.5f), 0.0f)
    }

    @Test
    fun `a floored top set never ends up easier than its back-off`() {
        val belowFloor = defaultStrategy.copy(targetRpe = 6.5f)

        val top = ProgressionEngine.targetRpeForSet(belowFloor, 6.5f, setNumber = 1)
        val backoff = ProgressionEngine.targetRpeForSet(belowFloor, 6.5f, setNumber = 2)

        assertEquals(HardSetConstants.RPE_THRESHOLD, top, 0.0f)
        assertTrue(backoff <= top)
    }

    @Test
    fun `the next session target lifts a legacy top set to the floor`() {
        val belowFloor = defaultStrategy.copy(targetRpe = 6.5f)
        val sets = listOf(set(1, weight = 100.0, reps = 8, rpe = 6.5f))

        val target = ProgressionEngine.calculateNextSessionTarget(belowFloor, sets)

        assertEquals(HardSetConstants.RPE_THRESHOLD, target.rpe, 0.0f)
    }

    @Test
    fun `a top set logged at the floor progresses even when the saved prescription was below it`() {
        val belowFloor = defaultStrategy.copy(targetRpe = 6.5f)
        val sets = listOf(set(1, weight = 100.0, reps = 8, rpe = HardSetConstants.RPE_THRESHOLD))

        // Before the floor this was a HOLD for EFFORT_OVER against the saved 6,5 target.
        assertEquals(SessionVerdict.PROGRESS, ProgressionEngine.evaluateSession(belowFloor, sets))
        // Without back-offs the saved target still governs, so the floor does not leak into straight sets.
        assertEquals(
            SessionEvaluation(SessionVerdict.HOLD, HoldReason.EFFORT_OVER),
            ProgressionEngine.evaluateSessionWithReason(
                belowFloor.copy(backoffSetCount = 0, backoffPercentage = 0f), sets
            )
        )
    }

    // ── which sets get a vote ───────────────────────────────────────────────
    // A back-off runs at ~85% and RPE-2, so it is not a verdict on the top set's prescription.
    // A straight set repeats the same prescription, so it is.

    @Test
    fun `back-offs do not veto a top set that hit its target`() {
        val sets = listOf(
            set(1, weight = 100.0, reps = 8, rpe = 7.5f),
            // Back-offs, logged short and hard. Under the old "set 1 only" rule they were invisible;
            // under a naive "all sets" rule they would wrongly block the progression.
            set(2, weight = 85.0, reps = 5, rpe = 9.5f),
            set(3, weight = 85.0, reps = 4, rpe = 9.5f),
        )

        assertEquals(
            SessionVerdict.PROGRESS,
            ProgressionEngine.evaluateSession(defaultStrategy, sets)
        )
        assertEquals(
            102.5,
            ProgressionEngine.calculateNextSessionTarget(defaultStrategy, sets).weight,
            0.0
        )
    }

    @Test
    fun `a straight-set session that collapses after set one does not progress`() {
        // The reported case: set 1 comfortably on target, sets 2 and 3 short and grinding.
        // Reading set 1 alone added weight to a session the lifter plainly did not complete.
        val sets = listOf(
            set(1, reps = 8, rpe = 7.5f),
            set(2, reps = 6, rpe = 9.5f),
            set(3, reps = 5, rpe = 9.5f),
        )

        assertEquals(
            SessionVerdict.HOLD,
            ProgressionEngine.evaluateSession(straightSets, sets)
        )
        assertEquals(
            100.0,
            ProgressionEngine.calculateNextSessionTarget(straightSets, sets).weight,
            0.0
        )
    }

    @Test
    fun `a straight-set session only progresses when every set clears the target`() {
        val sets = listOf(
            set(1, reps = 8, rpe = 7.0f),
            set(2, reps = 8, rpe = 7.5f),
            set(3, reps = 9, rpe = 8.0f),
        )

        assertEquals(
            SessionVerdict.PROGRESS,
            ProgressionEngine.evaluateSession(straightSets, sets)
        )
    }

    @Test
    fun `a straight-set session regresses only when every set misses`() {
        val allMissed = listOf(
            set(1, reps = 6, rpe = 9.0f),
            set(2, reps = 5, rpe = 9.5f),
            set(3, reps = 4, rpe = 9.5f),
        )
        assertEquals(
            SessionVerdict.REGRESS,
            ProgressionEngine.evaluateSession(straightSets, allMissed)
        )

        // One set salvaged is not a failed session — it holds rather than dropping.
        val oneGood = allMissed.toMutableList().also { it[0] = set(1, reps = 8, rpe = 7.5f) }
        assertEquals(
            SessionVerdict.HOLD,
            ProgressionEngine.evaluateSession(straightSets, oneGood)
        )
    }

    @Test
    fun `incomplete straight sets are not counted against the session`() {
        val sets = listOf(
            set(1, reps = 8, rpe = 7.5f),
            set(2, reps = 8, rpe = 7.5f),
            // Never performed — no reps, no RPE. It must not read as an unmeasured set and stall
            // a session that was otherwise finished on target.
            set(3, reps = 0, rpe = null, completed = false),
        )

        assertEquals(
            SessionVerdict.PROGRESS,
            ProgressionEngine.evaluateSession(straightSets, sets)
        )
    }

    @Test
    fun `an exercise with only unperformed sets changes neither target nor failure count`() {
        val sets = listOf(
            set(1, weight = 100.0, reps = 0, rpe = null, completed = false),
            set(2, weight = 100.0, reps = 0, rpe = null, completed = false),
        )

        assertEquals(
            SessionVerdict.HOLD,
            ProgressionEngine.evaluateSession(defaultStrategy, sets, prescribedWeight = 100.0)
        )

        val next = ProgressionEngine.calculateNextSessionTarget(
            strategy = defaultStrategy,
            sets = sets,
            failureStreak = 2,
            prescribedWeight = 100.0
        )
        // 0.0 = ingen historik (ProgressionEngine.kt:309); WorkoutSessionViewModel.kt:2398
        // springer øvelsen over, så værdien når aldrig databasen.
        assertEquals(0.0, next.weight, 0.0)
    }

    // ── a set with no RPE cannot be measured ────────────────────────────────

    @Test
    fun `a set logged without RPE holds the weight instead of progressing`() {
        // This used to substitute the target RPE, which satisfied "at or under target" exactly and
        // added weight on the strength of a number nobody recorded.
        val sets = listOf(set(1, reps = 8, rpe = null))

        assertEquals(
            SessionVerdict.HOLD,
            ProgressionEngine.evaluateSession(defaultStrategy, sets)
        )
        assertEquals(
            100.0,
            ProgressionEngine.calculateNextSessionTarget(defaultStrategy, sets).weight,
            0.0
        )
    }

    @Test
    fun `one straight set without RPE is enough to stop the progression`() {
        val sets = listOf(
            set(1, reps = 8, rpe = 7.0f),
            set(2, reps = 8, rpe = null),
            set(3, reps = 8, rpe = 7.5f),
        )

        assertEquals(
            SessionVerdict.HOLD,
            ProgressionEngine.evaluateSession(straightSets, sets)
        )
    }

    // ── the prescribed weight ───────────────────────────────────────────────

    @Test
    fun `lifting under the prescribed weight does not earn a progression`() {
        val sets = listOf(set(1, weight = 100.0, reps = 8, rpe = 7.0f))

        assertEquals(
            SessionVerdict.HOLD,
            ProgressionEngine.evaluateSession(defaultStrategy, sets, prescribedWeight = 140.0)
        )
    }

    @Test
    fun `a light day keeps the prescription instead of rewriting it downwards`() {
        // 140 was programmed, 100 was lifted. The old rule returned 102.5 and the 140 was gone for
        // good — one deliberately light session permanently reset the target.
        val sets = listOf(set(1, weight = 100.0, reps = 8, rpe = 7.0f))

        val target = ProgressionEngine.calculateNextSessionTarget(
            strategy = defaultStrategy,
            sets = sets,
            prescribedWeight = 140.0
        )

        assertEquals(140.0, target.weight, 0.0)
    }

    @Test
    fun `an unknown prescription blocks nothing`() {
        val sets = listOf(set(1, weight = 100.0, reps = 8, rpe = 7.0f))

        assertEquals(
            SessionVerdict.PROGRESS,
            ProgressionEngine.evaluateSession(defaultStrategy, sets, prescribedWeight = null)
        )
    }

    // ── a missed session must never raise the target ────────────────────────

    // The old guard only blocked a LIGHT day from rewriting the target down, so lifting heavier
    // than programmed and missing reps wrote the failed weight back and the next session climbed.

    @Test
    fun `holding after lifting heavier than prescribed keeps the prescription`() {
        // Reps missed but effort not excessive, so this is a HOLD — at a weight above the
        // programme's. (The strategy here targets 8 reps; the real Crunches slot targeted 12 and
        // got 9. Same shape, different numbers.)
        val sets = listOf(set(1, weight = 50.0, reps = 6, rpe = 8.0f))

        assertEquals(
            SessionVerdict.HOLD,
            ProgressionEngine.evaluateSession(defaultStrategy, sets, prescribedWeight = 47.5)
        )
        assertEquals(
            47.5,
            ProgressionEngine.calculateNextSessionTarget(
                strategy = defaultStrategy,
                sets = sets,
                prescribedWeight = 47.5
            ).weight,
            0.0
        )
    }

    @Test
    fun `a first failure heavier than prescribed does not raise the target either`() {
        // REGRESS carried the identical defect one line above HOLD: `else base`. A catastrophic
        // session at a weight above the prescription wrote that weight back as the target — a
        // failed session raising the bar.
        val sets = listOf(set(1, weight = 50.0, reps = 3, rpe = 9.5f))

        assertEquals(
            SessionVerdict.REGRESS,
            ProgressionEngine.evaluateSession(defaultStrategy, sets, prescribedWeight = 47.5)
        )
        assertEquals(
            47.5,
            ProgressionEngine.calculateNextSessionTarget(
                strategy = defaultStrategy,
                sets = sets,
                failureStreak = 0,
                prescribedWeight = 47.5
            ).weight,
            0.0
        )
    }

    @Test
    fun `a second failure drops from the prescription, not from what was lifted`() {
        val sets = listOf(set(1, weight = 50.0, reps = 3, rpe = 9.5f))

        assertEquals(
            45.0,
            ProgressionEngine.calculateNextSessionTarget(
                strategy = defaultStrategy,
                sets = sets,
                failureStreak = 1,
                prescribedWeight = 47.5
            ).weight,
            0.0
        )
    }

    @Test
    fun `succeeding at a heavier weight than prescribed still earns credit at that weight`() {
        // The asymmetry is the point: going up on your own and MAKING it is progress and is
        // rewarded from what was lifted; going up and missing is not, and reverts to the plan.
        val sets = listOf(set(1, weight = 50.0, reps = 8, rpe = 7.5f))

        assertEquals(
            SessionVerdict.PROGRESS,
            ProgressionEngine.evaluateSession(defaultStrategy, sets, prescribedWeight = 47.5)
        )
        assertEquals(
            52.5,
            ProgressionEngine.calculateNextSessionTarget(
                strategy = defaultStrategy,
                sets = sets,
                prescribedWeight = 47.5
            ).weight,
            0.0
        )
    }

    @Test
    fun `with no prescription known a hold still keeps what was lifted`() {
        // The fallback is unchanged: an unknown prescription cannot anchor anything, so the
        // session's own weight stands rather than the target collapsing to zero.
        val sets = listOf(set(1, weight = 50.0, reps = 6, rpe = 8.0f))

        assertEquals(
            50.0,
            ProgressionEngine.calculateNextSessionTarget(
                strategy = defaultStrategy,
                sets = sets,
                prescribedWeight = null
            ).weight,
            0.0
        )
    }

    // ── one failure threshold, not two ──────────────────────────────────────

    @Test
    fun `missing reps at exactly target RPE holds the weight`() {
        // The streak counter used `rpe >= targetRpe` while the weight drop used
        // `rpe > targetRpe + 0.25`. In the band between them the streak grew every session and the
        // weight never came down — a lifter could accumulate failures forever with nothing happening.
        val sets = listOf(set(1, reps = 5, rpe = 8.0f))

        assertEquals(
            SessionVerdict.HOLD,
            ProgressionEngine.evaluateSession(defaultStrategy, sets)
        )
        // And with a streak already standing, the weight still must not drop for this session.
        assertEquals(
            100.0,
            ProgressionEngine.calculateNextSessionTarget(
                defaultStrategy, sets, failureStreak = 3
            ).weight,
            0.0
        )
    }

    @Test
    fun `a failed RPE session drops the weight one step`() {
        val failed = listOf(set(1, reps = 5, rpe = 9.5f))

        assertEquals(
            SessionVerdict.REGRESS,
            ProgressionEngine.evaluateSession(defaultStrategy, failed)
        )
        assertEquals(
            97.5,
            ProgressionEngine.calculateNextSessionTarget(
                defaultStrategy, failed, failureStreak = 1
            ).weight,
            0.0
        )
    }

    // ── who owns the set count ──────────────────────────────────────────────

    @Test
    fun `a strategy with back-offs owns the set count and ignores the column`() {
        val strategy = defaultStrategy.copy(backoffSetCount = 2)
        assertTrue(ProgressionEngine.producesBackoffs(strategy))
        // 1 top set plus two back-offs, whatever the builder's column happens to say.
        assertEquals(3, ProgressionEngine.generatedSetCount(strategy, targetSets = 1))
        assertEquals(3, ProgressionEngine.generatedSetCount(strategy, targetSets = 12))
    }

    @Test
    fun `zero back-off sets hands the count back to the column`() {
        val strategy = defaultStrategy.copy(backoffSetCount = 0)
        assertFalse(ProgressionEngine.producesBackoffs(strategy))
        assertEquals(4, ProgressionEngine.generatedSetCount(strategy, targetSets = 4))
    }

    @Test
    fun `a zero back-off percentage also hands the count back`() {
        // Both halves of the condition matter: Intensification week 3 zeroes percentage and count
        // together, and Peak zeroes them for every week.
        val strategy = defaultStrategy.copy(backoffPercentage = 0f)
        assertFalse(ProgressionEngine.producesBackoffs(strategy))
        assertEquals(4, ProgressionEngine.generatedSetCount(strategy, targetSets = 4))
    }

    @Test
    fun `no strategy at all leaves the column in charge`() {
        assertFalse(ProgressionEngine.producesBackoffs(null))
        assertEquals(5, ProgressionEngine.generatedSetCount(null, targetSets = 5))
    }

    // ── the block reaching the plan, not just the target ────────────────────





    // ── telling a main lift from an accessory ───────────────────────────────

    @Test
    fun `every explicit preset is a main lift - even in the weeks that carry no back-offs`() {
        // Ejerbeslutning 2af01b1: alle eksplicitte presets er hovedløft; kun null-preset falder
        // tilbage på back-off-inferensen.
        val strippedOfBackoffs = defaultStrategy.copy(backoffSetCount = 0, backoffPercentage = 0f)
        assertFalse(ProgressionEngine.producesBackoffs(strippedOfBackoffs))

        assertTrue(ProgressionEngine.isMainLift(ProgressionPreset.BLOCK_DEFAULT, strippedOfBackoffs))
        assertTrue(ProgressionEngine.isMainLift(ProgressionPreset.STRAIGHT_SETS, strippedOfBackoffs))
    }

    @Test
    fun `every explicit progression counts as a main lift`() {
        assertTrue(ProgressionEngine.isMainLift(ProgressionPreset.BLOCK_DEFAULT, null))
        assertTrue(ProgressionEngine.isMainLift(ProgressionPreset.HIT_STANDARD, null))
        assertTrue(ProgressionEngine.isMainLift(ProgressionPreset.CUSTOM, null))
        assertTrue(ProgressionEngine.isMainLift(ProgressionPreset.STRAIGHT_SETS, null))
        assertTrue(ProgressionEngine.isMainLift(ProgressionPreset.NONE, null))
    }

    @Test
    fun `a slot saved before the preset column existed falls back to the old inference`() {
        assertTrue(ProgressionEngine.isMainLift(null, defaultStrategy))
        assertFalse(ProgressionEngine.isMainLift(null, defaultStrategy.copy(backoffSetCount = 0)))
        assertFalse(ProgressionEngine.isMainLift(null, null))
    }

    @Test
    fun `the Intensification week two to three transition drops a set rather than reviving one`() {
        // The concrete case this guards: week 2 plans one top set plus one back-off, week 3 is
        // "kun hovedsæt". The builder's stored column follows the strategy across that edge, so
        // the number the logging side generates and the number the builder shows stay equal.
        val week2 = BlockType.INTENSIFICATION.weekConfig(2)
        val week3 = BlockType.INTENSIFICATION.weekConfig(3)

        val atWeek2 = defaultStrategy.copy(
            targetRpe = week2.baseRpe,
            backoffPercentage = week2.backoffPercent,
            backoffSetCount = week2.backoffSets
        )
        val atWeek3 = defaultStrategy.copy(
            targetRpe = week3.baseRpe,
            backoffPercentage = week3.backoffPercent,
            backoffSetCount = week3.backoffSets
        )

        assertEquals(2, ProgressionEngine.generatedSetCount(atWeek2, targetSets = 1))
        assertFalse("week 3 is main sets only", ProgressionEngine.producesBackoffs(atWeek3))
    }

    // ── double progression ──────────────────────────────────────────────────

    private val doubleProgression = ProgressionStrategy.DoubleProgression(
        minReps = 8,
        maxReps = 12,
        targetRpe = 8.0f,
        smallestIncrementKg = 2.5f
    )

    @Test
    fun `double progression with no history returns a zero target`() {
        val target = ProgressionEngine.calculateDoubleProgressionTarget(
            strategy = doubleProgression,
            sets = emptyList(),
            prescribedWeight = 100.0
        )

        assertEquals(0.0, target.weight, 0.0)
        assertEquals(8, target.reps)
    }

    @Test
    fun `topping the rep range at target RPE adds an increment and resets the reps`() {
        val sets = listOf(
            set(1, weight = 100.0, reps = 12, rpe = 7.5f),
            set(2, weight = 100.0, reps = 12, rpe = 8.0f),
            set(3, weight = 100.0, reps = 12, rpe = 7.5f),
        )

        val target = ProgressionEngine.calculateDoubleProgressionTarget(
            strategy = doubleProgression,
            sets = sets,
            prescribedWeight = 100.0
        )

        assertEquals(102.5, target.weight, 0.0)
        assertEquals(8, target.reps)
    }

    @Test
    fun `a working set below the prescription blocks the increment`() {
        val sets = listOf(
            set(1, weight = 97.5, reps = 12, rpe = 8.0f),
            set(2, weight = 97.5, reps = 12, rpe = 8.0f),
            set(3, weight = 97.5, reps = 12, rpe = 8.0f),
        )

        val target = ProgressionEngine.calculateDoubleProgressionTarget(
            strategy = doubleProgression,
            sets = sets,
            prescribedWeight = 100.0
        )

        assertEquals(100.0, target.weight, 0.0)
        assertEquals(12, target.reps)
    }

    @Test
    fun `a working set below the prescription blocks rep progression when inside range`() {
        val sets = listOf(
            set(1, weight = 97.5, reps = 10, rpe = 8.0f),
            set(2, weight = 97.5, reps = 10, rpe = 8.0f),
            set(3, weight = 97.5, reps = 10, rpe = 8.0f),
        )

        val target = ProgressionEngine.calculateDoubleProgressionTarget(
            strategy = doubleProgression,
            sets = sets,
            prescribedWeight = 100.0,
            targetSets = 3
        )

        assertEquals(100.0, target.weight, 0.0)
        assertEquals(10, target.reps)
    }

    @Test
    fun `topping the rep range at the prescribed weight adds an increment`() {
        val sets = listOf(
            set(1, weight = 100.0, reps = 12, rpe = 8.0f),
            set(2, weight = 100.0, reps = 12, rpe = 8.0f),
            set(3, weight = 100.0, reps = 12, rpe = 8.0f),
        )

        val target = ProgressionEngine.calculateDoubleProgressionTarget(
            strategy = doubleProgression,
            sets = sets,
            prescribedWeight = 100.0
        )

        assertEquals(102.5, target.weight, 0.0)
        assertEquals(8, target.reps)
    }

    @Test
    fun `staying inside the rep range keeps the weight and adds one rep`() {
        val sets = listOf(
            set(1, weight = 100.0, reps = 10, rpe = 8.0f),
            set(2, weight = 100.0, reps = 10, rpe = 8.0f),
            set(3, weight = 100.0, reps = 10, rpe = 8.0f),
        )

        val target = ProgressionEngine.calculateDoubleProgressionTarget(
            strategy = doubleProgression,
            sets = sets,
            prescribedWeight = 100.0
        )

        assertEquals(100.0, target.weight, 0.0)
        assertEquals(11, target.reps)
    }

    @Test
    fun `a full rep range with one missing RPE still increments weight per #118`() {
        val sets = listOf(
            set(1, weight = 100.0, reps = 12, rpe = 7.5f),
            set(2, weight = 100.0, reps = 12, rpe = null),
            set(3, weight = 100.0, reps = 12, rpe = 8.0f),
        )

        val target = ProgressionEngine.calculateDoubleProgressionTarget(
            strategy = doubleProgression,
            sets = sets,
            prescribedWeight = 100.0
        )

        assertEquals(102.5, target.weight, 0.0)
        assertEquals(8, target.reps)
    }

    @Test
    fun `an unknown prescription falls back to the first working set`() {
        val sets = listOf(
            set(1, weight = 90.0, reps = 12, rpe = 7.5f),
            set(2, weight = 90.0, reps = 12, rpe = 7.5f),
        )

        val target = ProgressionEngine.calculateDoubleProgressionTarget(
            strategy = doubleProgression,
            sets = sets,
            prescribedWeight = null
        )

        assertEquals(92.5, target.weight, 0.0)
        assertEquals(8, target.reps)
    }

    @Test
    fun `straight sets with fewer sets than planned do not progress`() {
        val sets = listOf(set(1), set(2))
        assertEquals(SessionVerdict.PROGRESS, ProgressionEngine.evaluateSession(straightSets, sets, targetSets = 2))
        assertEquals(SessionVerdict.HOLD, ProgressionEngine.evaluateSession(straightSets, sets, targetSets = 3))
    }

    @Test
    fun `double progression needs every planned set at the top before the weight rises`() {
        val dp = ProgressionStrategy.DoubleProgression(minReps = 8, maxReps = 12, targetRpe = 8f, smallestIncrementKg = 2.5f)
        val sets = listOf(set(1, reps = 12, rpe = 8f), set(2, reps = 12, rpe = 8f))
        val full = ProgressionEngine.calculateDoubleProgressionTarget(dp, sets, 100.0, targetSets = 2)
        val short = ProgressionEngine.calculateDoubleProgressionTarget(dp, sets, 100.0, targetSets = 3)
        assertEquals(102.5, full.weight, 1e-9)
        assertEquals(100.0, short.weight, 1e-9)
    }

    @Test
    fun `double progression needs every planned set before reps rise`() {
        val dp = ProgressionStrategy.DoubleProgression(minReps = 8, maxReps = 12, targetRpe = 8f, smallestIncrementKg = 2.5f)
        val sets = listOf(set(1, reps = 10, rpe = 8f), set(2, reps = 10, rpe = 8f))
        val full = ProgressionEngine.calculateDoubleProgressionTarget(dp, sets, 100.0, targetSets = 2)
        val short = ProgressionEngine.calculateDoubleProgressionTarget(dp, sets, 100.0, targetSets = 3)
        assertEquals(11, full.reps)
        assertEquals(10, short.reps)
        assertEquals(100.0, short.weight, 1e-9)
    }

    @Test
    fun `double progression at top of range with null rpe still increments weight`() {
        val dp = ProgressionStrategy.DoubleProgression(minReps = 8, maxReps = 12, targetRpe = 8f, smallestIncrementKg = 2.5f)
        val sets = listOf(
            set(1, weight = 100.0, reps = 12, rpe = null),
            set(2, weight = 100.0, reps = 12, rpe = null)
        )
        val target = ProgressionEngine.calculateDoubleProgressionTarget(dp, sets, 100.0, targetSets = 2)
        assertEquals(102.5, target.weight, 1e-9)
        assertEquals(8, target.reps)
    }

    @Test
    fun `double progression handles inverted min and max reps gracefully`() {
        val dp = ProgressionStrategy.DoubleProgression(minReps = 12, maxReps = 8, targetRpe = 8f, smallestIncrementKg = 2.5f)
        val sets = listOf(set(1, weight = 100.0, reps = 10, rpe = 8f))
        val target = ProgressionEngine.calculateDoubleProgressionTarget(dp, sets, 100.0, targetSets = 1)
        assertEquals(11, target.reps)
    }

    @Test
    fun `double progression with rpe overshoot does not add rep or increase weight`() {
        val dp = ProgressionStrategy.DoubleProgression(minReps = 8, maxReps = 12, targetRpe = 8.5f, smallestIncrementKg = 2.5f)
        val sets = listOf(
            set(1, reps = 9, rpe = 8.0f),
            set(2, reps = 9, rpe = 10.0f)
        )
        val target = ProgressionEngine.calculateDoubleProgressionTarget(dp, sets, 100.0, targetSets = 2)
        assertEquals(100.0, target.weight, 1e-9)
        assertEquals(9, target.reps)
    }

    @Test
    fun `double progression topping rep range with rpe overshoot does not increase weight`() {
        val dp = ProgressionStrategy.DoubleProgression(minReps = 8, maxReps = 12, targetRpe = 8.5f, smallestIncrementKg = 2.5f)
        val sets = listOf(
            set(1, reps = 12, rpe = 8.5f),
            set(2, reps = 12, rpe = 9.0f)
        )
        val target = ProgressionEngine.calculateDoubleProgressionTarget(dp, sets, 100.0, targetSets = 2)
        assertEquals(100.0, target.weight, 1e-9)
        assertEquals(12, target.reps)
    }

    // ── why a session held (LOGIC-011) ──────────────────────────────────────
    // One reason per branch, so "Weight held" can be replaced by the fact that caused it.

    private fun reasonOf(
        sets: List<LoggedSetData>,
        strategy: ProgressionStrategy.RpeAuto = defaultStrategy,
        prescribedWeight: Double? = null,
        targetSets: Int = 0,
    ) = ProgressionEngine.evaluateSessionWithReason(strategy, sets, prescribedWeight, targetSets)

    @Test
    fun `a session with nothing logged holds without naming a set`() {
        assertEquals(
            SessionEvaluation(SessionVerdict.HOLD, HoldReason.NO_GOVERNING_SET),
            reasonOf(emptyList())
        )
    }

    @Test
    fun `an unmeasured set holds for the missing RPE`() {
        assertEquals(
            SessionEvaluation(SessionVerdict.HOLD, HoldReason.RPE_MISSING),
            reasonOf(listOf(set(1, reps = 8, rpe = null)))
        )
    }

    @Test
    fun `stopping before the planned sets holds because the sets are short`() {
        val sets = listOf(set(1), set(2))

        assertEquals(
            SessionEvaluation(SessionVerdict.HOLD, HoldReason.SETS_SHORT),
            reasonOf(sets, straightSets, targetSets = 3)
        )
    }

    @Test
    fun `missing reps at target effort holds for the reps`() {
        // Reps short, effort not over the tolerance: a HOLD that is neither a set-count nor an RPE story.
        assertEquals(
            SessionEvaluation(SessionVerdict.HOLD, HoldReason.REPS_SHORT),
            reasonOf(listOf(set(1, reps = 5, rpe = 8.0f)))
        )
    }

    @Test
    fun `hitting the reps but grinding holds for the effort`() {
        assertEquals(
            SessionEvaluation(SessionVerdict.HOLD, HoldReason.EFFORT_OVER),
            reasonOf(listOf(set(1, reps = 8, rpe = 9.0f)))
        )
    }

    @Test
    fun `lifting under the prescription holds because of the prescription`() {
        assertEquals(
            SessionEvaluation(SessionVerdict.HOLD, HoldReason.UNDER_PRESCRIBED),
            reasonOf(listOf(set(1, weight = 100.0, reps = 8, rpe = 7.0f)), prescribedWeight = 140.0)
        )
    }

    @Test
    fun `a verdict that moves the weight carries no hold reason`() {
        val progressed = listOf(set(1, reps = 8, rpe = 7.5f))
        val regressed = listOf(set(1, reps = 5, rpe = 9.5f))

        assertEquals(
            SessionEvaluation(SessionVerdict.PROGRESS, null),
            reasonOf(progressed)
        )
        assertEquals(
            SessionEvaluation(SessionVerdict.REGRESS, null),
            reasonOf(regressed)
        )
    }

    @Test
    fun `every evaluation names a reason whenever it holds`() {
        val sessions = listOf(
            emptyList(),
            listOf(set(1, reps = 8, rpe = null)),
            listOf(set(1), set(2)),
            listOf(set(1, reps = 5, rpe = 8.0f)),
            listOf(set(1, reps = 8, rpe = 9.0f)),
            listOf(set(1, weight = 100.0, reps = 8, rpe = 7.0f)),
            listOf(set(1, reps = 5, rpe = 9.5f)),
            listOf(set(1, reps = 8, rpe = 7.5f)),
        )

        sessions.forEach { sets ->
            val evaluation = ProgressionEngine.evaluateSessionWithReason(
                defaultStrategy, sets, prescribedWeight = null, targetSets = 0
            )
            assertEquals(
                "verdict must not drift from evaluateSession",
                ProgressionEngine.evaluateSession(defaultStrategy, sets),
                evaluation.verdict
            )
            assertEquals(
                "a HOLD must say why (${sets.map { it.reps }})",
                evaluation.verdict == SessionVerdict.HOLD,
                evaluation.holdReason != null
            )
        }
    }

    @Test
    fun `double progression heavier than prescribed anchors progression on lifted weight`() {
        val topOfRangeSets = listOf(
            set(1, weight = 105.0, reps = 12, rpe = 8.0f),
            set(2, weight = 105.0, reps = 12, rpe = 8.0f)
        )
        val topTarget = ProgressionEngine.calculateDoubleProgressionTarget(
            strategy = doubleProgression,
            sets = topOfRangeSets,
            prescribedWeight = 100.0,
            targetSets = 2
        )
        assertEquals(107.5, topTarget.weight, 1e-9)
        assertEquals(8, topTarget.reps)

        val midRangeSets = listOf(
            set(1, weight = 105.0, reps = 10, rpe = 8.0f),
            set(2, weight = 105.0, reps = 10, rpe = 8.0f)
        )
        val midTarget = ProgressionEngine.calculateDoubleProgressionTarget(
            strategy = doubleProgression,
            sets = midRangeSets,
            prescribedWeight = 100.0,
            targetSets = 2
        )
        assertEquals(105.0, midTarget.weight, 1e-9)
        assertEquals(11, midTarget.reps)

        val overshootSets = listOf(
            set(1, weight = 105.0, reps = 10, rpe = 9.5f),
            set(2, weight = 105.0, reps = 10, rpe = 9.5f)
        )
        val overshootTarget = ProgressionEngine.calculateDoubleProgressionTarget(
            strategy = doubleProgression,
            sets = overshootSets,
            prescribedWeight = 100.0,
            targetSets = 2
        )
        assertEquals(100.0, overshootTarget.weight, 1e-9)
        assertEquals(10, overshootTarget.reps)
    }

    @Test
    fun `bodyweight HOLD or REGRESS with zero anchor returns zero instead of smallest increment`() {
        val holdSets = listOf(set(1, weight = 0.0, reps = 8, rpe = 9.0f))
        val holdTarget = ProgressionEngine.calculateNextSessionTarget(
            strategy = defaultStrategy,
            sets = holdSets,
            prescribedWeight = null
        )
        assertEquals(0.0, holdTarget.weight, 0.0)

        val regressSets = listOf(set(1, weight = 0.0, reps = 5, rpe = 9.5f))
        val regressTarget = ProgressionEngine.calculateNextSessionTarget(
            strategy = defaultStrategy,
            sets = regressSets,
            failureStreak = 1,
            prescribedWeight = null
        )
        assertEquals(0.0, regressTarget.weight, 0.0)
    }
}
