package com.example.mymenuapp.ui.screens.training.log

import com.example.mymenuapp.domain.AnalyticsCalculator
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.HoldReason
import com.example.mymenuapp.domain.ResetSlotAdjustment
import com.example.mymenuapp.domain.SessionVerdict
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PostSessionCopyTest {

    @Test
    fun `week skip snackbar names the block and week the lifter landed in`() {
        val payload = WeekAdvanceUndoPayload(
            programId = 1L,
            previousBlockType = BlockType.values().first(),
            previousWeekInBlock = 1,
            previousCurrentWeek = 1,
            newBlockType = BlockType.values().first(),
            newWeekInBlock = 2
        )
        assertEquals("Now ${payload.newBlockType.displayName} week 2", weekAdvancedMessage(payload))
    }

    @Test
    fun `week skip snackbar names post-peak straight sets drop when weights were lowered`() {
        val payload = WeekAdvanceUndoPayload(
            programId = 1L,
            previousBlockType = BlockType.PEAK,
            previousWeekInBlock = 2,
            previousCurrentWeek = 9,
            newBlockType = BlockType.DELOAD,
            newWeekInBlock = 1,
            straightSetsDropPct = 10,
            resetSlotAdjustments = listOf(ResetSlotAdjustment(slotId = 5L, oldWeight = 100.0, newWeight = 90.0))
        )
        assertEquals("Deload Week 1 · Straight sets −10%", weekAdvancedMessage(payload))
    }

    @Test
    fun `duration delta formats delta inline with vs last`() {
        assertEquals("+3 min vs last", durationDeltaText(3))
        assertEquals("−5 min vs last", durationDeltaText(-5))
    }

    @Test
    fun `hold verdict merges reason onto one line and extra note stays suppressed`() {
        val missingRpe = target(verdict = SessionVerdict.HOLD, isRpeMissing = true)
        assertEquals("Hold · RPE missing", verdictLabel(missingRpe))
        assertNull(nextSessionExtraNote(missingRpe))

        val repsShort = target(verdict = SessionVerdict.HOLD).copy(holdReason = HoldReason.REPS_SHORT)
        assertEquals("Hold · reps short", verdictLabel(repsShort))
        assertNull(nextSessionExtraNote(repsShort))

        val plainHold = target(verdict = SessionVerdict.HOLD)
        assertEquals("Hold", verdictLabel(plainHold))
    }

    @Test
    fun `sets footnote and record set label format cleanly`() {
        assertEquals(
            "15 working · 3 warm-up",
            setsTileFootnote(summary(1000.0, 1000.0).copy(totalCompletedSets = 18, workingSets = 15))
        )
        assertEquals(
            "across 5 exercises",
            setsTileFootnote(summary(1000.0, 1000.0).copy(totalCompletedSets = 18, workingSets = 18, completedExercises = 5))
        )
        assertEquals(
            "90 kg × 6 · 108.0 kg e1RM",
            recordSetLabel(AnalyticsCalculator.LiftDelta("Bench", 5.0, bestWeight = 90.0, bestReps = 6, bestE1rm = 108.0))
        )
    }

    @Test
    fun `rpe tile names the plan once and the band in the footnote`() {
        assertEquals("83% within ±0.25", rpeOnPlanFootnote(83))
        assertFalse("the label already says plan", rpeOnPlanFootnote(83).contains("plan"))
        assertEquals("50% within ±0.30", rpeOnPlanFootnote(50, 0.3f))
    }

    @Test
    fun `a held weight needs no note because the arrow and verdict say it`() {
        assertNull(
            nextTargetNote(
                target(
                    verdict = SessionVerdict.HOLD,
                    oldWeight = 100.0,
                    weight = 100.0,
                    direction = WeightDirection.SAME
                )
            )
        )
    }

    @Test
    fun `the drop note counts the sessions in the streak`() {
        assertEquals(
            "Short 2 sessions in a row, so the weight drops one step",
            nextTargetNote(target(verdict = SessionVerdict.REGRESS, failureStreak = 2))
        )
        assertEquals(
            "Short 4 sessions in a row, so the weight drops one step",
            nextTargetNote(target(verdict = SessionVerdict.REGRESS, failureStreak = 4))
        )
        assertNull(nextTargetNote(target(verdict = SessionVerdict.REGRESS, failureStreak = 1)))
    }

    @Test
    fun `missing rpe is named once instead of a bare hold`() {
        assertEquals(
            "Held — RPE missing on the working set",
            nextTargetNote(target(verdict = SessionVerdict.HOLD, isRpeMissing = true))
        )
    }

    @Test
    fun `a material drop in an intensification week explains itself when the multiplier fell`() {
        assertTrue(
            expectsLowerVolumeNote(
                periodization(BlockType.INTENSIFICATION, week = 3),
                summary(total = 9_000.0, previous = 10_000.0)
            )
        )
    }

    @Test
    fun `a one percent drop is not called expected`() {
        assertFalse(
            expectsLowerVolumeNote(
                periodization(BlockType.INTENSIFICATION, week = 3),
                summary(total = 9_900.0, previous = 10_000.0)
            )
        )
    }

    @Test
    fun `accumulation never calls a drop expected because its multiplier climbs`() {
        assertFalse(
            expectsLowerVolumeNote(
                periodization(BlockType.ACCUMULATION, week = 4),
                summary(total = 5_000.0, previous = 10_000.0)
            )
        )
    }

    @Test
    fun `a rise in volume is not explained`() {
        assertFalse(
            expectsLowerVolumeNote(
                periodization(BlockType.INTENSIFICATION, week = 3),
                summary(total = 11_000.0, previous = 10_000.0)
            )
        )
    }

    @Test
    fun `an interrupted session is called shorter, not expected`() {
        assertFalse(
            expectsLowerVolumeNote(
                periodization(BlockType.INTENSIFICATION, week = 3),
                summary(total = 4_000.0, previous = 10_000.0)
            )
        )
    }

    @Test
    fun `the note still earns its place at exactly half the previous volume`() {
        assertTrue(
            expectsLowerVolumeNote(
                periodization(BlockType.INTENSIFICATION, week = 3),
                summary(total = 5_000.0, previous = 10_000.0)
            )
        )
    }

    @Test
    fun `the first week of a harder block explains the drop against the block before`() {
        assertTrue(
            expectsLowerVolumeNote(
                periodization(BlockType.INTENSIFICATION, week = 1),
                summary(total = 9_000.0, previous = 10_000.0)
            )
        )
    }

    @Test
    fun `a deload above the peak's last week is not explained by a fall`() {
        assertFalse(
            expectsLowerVolumeNote(
                periodization(BlockType.DELOAD, week = 1),
                summary(total = 5_000.0, previous = 10_000.0)
            )
        )
    }

    private fun periodization(block: BlockType, week: Int) = ProgramPeriodization(
        programId = 1L,
        programName = "Upper/Lower",
        blockType = block,
        weekInBlock = week,
        currentWeek = week,
        progressionScheme = "DOUBLE_PROGRESSION"
    )

    private fun summary(total: Double, previous: Double) = AnalyticsCalculator.SessionSummary(
        durationMinutes = 60,
        totalTonnage = total,
        rpeCompliancePercent = 0,
        prsBroken = 0,
        topLiftName = null,
        topLiftDelta = null,
        previousSessionTonnage = previous,
        volumeDeltaKg = total - previous,
        topBlockLiftName = null,
        topBlockLiftDelta = null
    )

    private fun target(
        verdict: SessionVerdict = SessionVerdict.HOLD,
        isRpeMissing: Boolean = false,
        failureStreak: Int = 0,
        oldWeight: Double? = null,
        weight: Double = 100.0,
        direction: WeightDirection = WeightDirection.SAME
    ) = NextSessionTargetUi(
        exerciseName = "Bench Press",
        weight = weight,
        reps = 5,
        rpe = 7f,
        isRpeMissing = isRpeMissing,
        verdict = verdict,
        failureStreak = failureStreak,
        oldWeight = oldWeight,
        direction = direction
    )
}
