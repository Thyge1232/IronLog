package com.example.mymenuapp.domain

import com.example.mymenuapp.data.repository.StagnationReading
import com.example.mymenuapp.data.repository.StagnationStatus
import com.example.mymenuapp.data.repository.StagnationTrigger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * PR-04. The counting, and the sentence it produces.
 *
 * The figures on the readings are deliberately left at zero: this object counts statuses and
 * prints nothing else, and a test that fed it kilos would imply otherwise.
 */
class BlockOutcomeTest {

    private fun reading(status: StagnationStatus) = StagnationReading(
        status = status,
        oneRMChangeKg = 0f,
        volumeChangePercent = 0f,
        trigger = StagnationTrigger.NONE,
        hasBaseline = status != StagnationStatus.INSUFFICIENT_DATA &&
                status != StagnationStatus.NO_DATA
    )

    private fun line(vararg statuses: StagnationStatus) =
        BlockOutcome.line(BlockOutcome.tally(statuses.map(::reading)))

    @Test
    fun `every lift progressing states the whole denominator`() {
        val result = line(
            StagnationStatus.PROGRESSING,
            StagnationStatus.PROGRESSING,
            StagnationStatus.PROGRESSING
        )

        // No ", 0 flat, 0 down" tail: with the denominator present, the zeros say nothing.
        assertEquals("3 of 3 lifts progressing", result)
    }

    @Test
    fun `a mixed block names each category once`() {
        val result = line(
            StagnationStatus.PROGRESSING,
            StagnationStatus.PROGRESSING,
            StagnationStatus.PROGRESSING,
            StagnationStatus.PROGRESSING,
            StagnationStatus.PLATEAU,
            StagnationStatus.REGRESSING
        )

        assertEquals("4 of 6 lifts progressing, 1 flat, 1 down", result)
    }

    @Test
    fun `SLOWING counts as down, not as flat`() {
        // SLOWING fires on a figure that has moved down past a threshold. Counting it as flat
        // would report a decline as stability — the one reading of this line that would be false.
        val tally = BlockOutcome.tally(
            listOf(reading(StagnationStatus.SLOWING), reading(StagnationStatus.PLATEAU))
        )

        assertEquals(1, tally.down)
        assertEquals(1, tally.flat)
    }

    @Test
    fun `a lift without a baseline falls out of BOTH numbers`() {
        // The denominator is "lifts that could be judged", not "lifts in the program". A program
        // rebuilt last week has slots whose windows hold nothing to compare.
        val result = line(
            StagnationStatus.PROGRESSING,
            StagnationStatus.PROGRESSING,
            StagnationStatus.INSUFFICIENT_DATA,
            StagnationStatus.NO_DATA
        )

        assertEquals("2 of 2 lifts progressing", result)
    }

    @Test
    fun `no lift can be judged, so there is no line`() {
        assertNull(
            line(StagnationStatus.INSUFFICIENT_DATA, StagnationStatus.INSUFFICIENT_DATA)
        )
    }

    @Test
    fun `an empty program has no line either`() {
        assertNull(BlockOutcome.line(BlockOutcome.tally(emptyList())))
    }

    @Test
    fun `a single judged lift says lift, not lifts`() {
        assertEquals("0 of 1 lift progressing, 1 down", line(StagnationStatus.REGRESSING))
    }

    @Test
    fun `the longest line this can build stays inside the measured budget`() {
        // Same guard the two verdict strings carry (ReadinessAdvisorTest), against a budget
        // measured the same way — see BlockOutcomeLineTest, which renders it and measures the
        // card's width rather than deriving it.
        //
        // Longest form: three two-digit counts. 99 lifts is well past anything a program holds;
        // it is here because the formatter, not the program, is what this pins. 44 characters
        // since the `Block:` prefix went (BTB-01), against the same budget of 60.
        val worst = BlockOutcome.line(BlockOutcomeTally(progressing = 33, flat = 33, down = 33))!!

        assertTrue(
            "\"$worst\" is ${worst.length} chars, over the ${BlockOutcome.LINE_BUDGET} budget",
            worst.length <= BlockOutcome.LINE_BUDGET
        )
    }
}
