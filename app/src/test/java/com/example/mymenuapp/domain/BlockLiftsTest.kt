package com.example.mymenuapp.domain

import com.example.mymenuapp.data.repository.StagnationReading
import com.example.mymenuapp.data.repository.StagnationStatus
import com.example.mymenuapp.data.repository.StagnationTrigger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * PR-14. Which lifts get a name under the verdict, in which order, and which never do.
 *
 * Separate from `BlockOutcomeTest`, which is untouched by this round on purpose (AC1): that file
 * owns the sentence, this one owns the pairing the sentence used to compute and discard.
 *
 * BL-Q1 (owner, 2026-08-19) narrowed the list to the falling lifts. The assertions below were
 * turned around rather than removed: each one now proves that a flat lift is counted and not
 * listed, which is the rule that replaced "the rows are the tally's non-progressing half".
 */
class BlockLiftsTest {

    private fun reading(status: StagnationStatus) = StagnationReading(
        status = status,
        oneRMChangeKg = 0f,
        volumeChangePercent = 0f,
        trigger = StagnationTrigger.NONE,
        hasBaseline = status != StagnationStatus.INSUFFICIENT_DATA &&
                status != StagnationStatus.NO_DATA
    )

    /** Ids 1..n against the statuses given, named "Lift 1", "Lift 2", … unless overridden. */
    private fun lifts(
        vararg statuses: StagnationStatus,
        names: Map<Long, String> = statuses.indices.associate { (it + 1).toLong() to "Lift ${it + 1}" }
    ): List<BlockLift> {
        val ids = statuses.indices.map { (it + 1).toLong() }
        return BlockOutcome.notProgressing(ids, statuses.map(::reading), names)
    }

    @Test
    fun `a flat lift is counted by the verdict and listed by nothing`() {
        // BL-Q1. This is the one asymmetry on the card, so it is asserted from both ends: the
        // tally still sees the plateau, and the list does not.
        val statuses = arrayOf(StagnationStatus.PLATEAU, StagnationStatus.REGRESSING)
        val tally = BlockOutcome.tally(statuses.map(::reading))

        assertEquals(1, tally.flat)
        assertEquals(listOf("Lift 2"), lifts(*statuses).map { it.name })
    }

    @Test
    fun `a lift without a baseline is named nowhere, in either state`() {
        // AC2, and the whole reason it is an acceptance criterion: `tally` counts NO_DATA and
        // INSUFFICIENT_DATA in neither number, so a row for one of them would put a lift in the
        // list that the verdict above it never judged.
        val result = lifts(
            StagnationStatus.NO_DATA,
            StagnationStatus.INSUFFICIENT_DATA,
            StagnationStatus.SLOWING
        )

        assertEquals(listOf("Lift 3"), result.map { it.name })
    }

    @Test
    fun `every lift progressing produces no rows at all`() {
        // AC4's data half. The empty state is empty, not a row saying so.
        val result = lifts(StagnationStatus.PROGRESSING, StagnationStatus.PROGRESSING)

        assertTrue("expected no rows, got ${result.map { it.name }}", result.isEmpty())
    }

    @Test
    fun `the list holds exactly the lifts the tally counted as down`() {
        val statuses = arrayOf(
            StagnationStatus.PROGRESSING,
            StagnationStatus.PLATEAU,
            StagnationStatus.SLOWING,
            StagnationStatus.REGRESSING,
            StagnationStatus.NO_DATA
        )
        val tally = BlockOutcome.tally(statuses.map(::reading))

        // Was `tally.flat + tally.down` until BL-Q1. The flat term is gone from the expectation,
        // not from the tally — dropping it here is what makes the test prove the new rule.
        assertEquals(tally.down, lifts(*statuses).size)
    }

    @Test
    fun `worst first, then by name`() {
        val result = lifts(
            StagnationStatus.PLATEAU,
            StagnationStatus.REGRESSING,
            StagnationStatus.SLOWING,
            StagnationStatus.REGRESSING,
            names = mapOf(1L to "Bench Press", 2L to "Squat", 3L to "Deadlift", 4L to "Row")
        )

        // Both regressions before the slowing one, even though all three print the same word.
        // Alphabetical inside a status is what makes the order reproducible rather than
        // program-order-dependent. Bench Press is the plateau and is absent by BL-Q1.
        assertEquals(listOf("Row", "Squat", "Deadlift"), result.map { it.name })
    }

    @Test
    fun `the row says the same word the verdict does`() {
        val result = lifts(
            StagnationStatus.PLATEAU,
            StagnationStatus.SLOWING,
            StagnationStatus.REGRESSING
        )

        // BL-Q3: SLOWING and REGRESSING share "down" here exactly as they share it in `tally`.
        // The statuses are still distinct on the rows, so telling them apart later is this map
        // and nothing else. The plateau contributes no row to say a word on.
        assertEquals(listOf("down", "down"), result.map { it.label })
        assertEquals(
            listOf(StagnationStatus.REGRESSING, StagnationStatus.SLOWING),
            result.map { it.status }
        )
    }

    @Test
    fun `a lift whose name is missing is dropped rather than shown as an id`() {
        // Same rule as the PR card: an exercise deleted from the library takes its rows with it.
        val result = lifts(
            StagnationStatus.SLOWING,
            StagnationStatus.REGRESSING,
            names = mapOf(2L to "Squat")
        )

        assertEquals(listOf("Squat"), result.map { it.name })
    }

    @Test
    fun `the pairing follows the ids, not the order of the statuses`() {
        // The zip is the whole mechanism, so it is worth one test that would fail if the two lists
        // were ever built independently.
        val result = BlockOutcome.notProgressing(
            liftIds = listOf(7L, 9L),
            readings = listOf(
                reading(StagnationStatus.PROGRESSING),
                reading(StagnationStatus.REGRESSING)
            ),
            names = mapOf(7L to "Overhead Press", 9L to "Leg Press")
        )

        assertEquals(listOf(9L), result.map { it.exerciseId })
        assertEquals(listOf("Leg Press"), result.map { it.name })
    }
}
