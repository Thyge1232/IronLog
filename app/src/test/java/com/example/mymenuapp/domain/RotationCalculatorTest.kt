package com.example.mymenuapp.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Pins cycle boundary inference from the order the program days were run in. */
class RotationCalculatorTest {

    private val today: LocalDate = LocalDate.of(2026, 8, 8)

    private fun session(daysAgo: Long, order: Int) =
        RotationSession(today.minusDays(daysAgo), order)

    // ── rotation length ─────────────────────────────────────────────

    @Test
    fun `explicit rest days define the rotation`() {
        // The user's case: 5 training days + 3 rest = an 8-day rotation that will never line up
        // with a calendar week.
        assertEquals(8, RotationCalculator.rotationLength(trainingDays = 5, restDaysPerRotation = 3))
    }

    @Test
    fun `auto rest days pad out to a seven-day week`() {
        // -1 is the "auto" sentinel, and must behave exactly as the program builder's volume
        // sheet does, or the two screens disagree about how long a rotation is.
        assertEquals(7, RotationCalculator.rotationLength(trainingDays = 4, restDaysPerRotation = -1))
        assertEquals(7, RotationCalculator.rotationLength(trainingDays = 6, restDaysPerRotation = -1))
    }

    @Test
    fun `a program with more training days than a week does not collapse`() {
        assertEquals(9, RotationCalculator.rotationLength(trainingDays = 9, restDaysPerRotation = -1))
    }

    @Test
    fun `no program falls back to a week`() {
        assertEquals(7, RotationCalculator.rotationLength(trainingDays = 0, restDaysPerRotation = -1))
    }

    // ── boundary inference ──────────────────────────────────────────

    @Test
    fun `the rotation starts where the day order stops advancing`() {
        // Days 1-2-3-4 then 1-2 again: the second run of day 1 opened the current rotation.
        val result = RotationCalculator.resolve(
            sessions = listOf(
                session(daysAgo = 9, order = 0),
                session(daysAgo = 8, order = 1),
                session(daysAgo = 6, order = 2),
                session(daysAgo = 5, order = 3),
                session(daysAgo = 3, order = 0),   // wrap — current rotation begins here
                session(daysAgo = 2, order = 1)
            ),
            trainingDays = 5,
            restDaysPerRotation = 3,
            today = today
        )

        assertTrue(result.anchored)
        assertEquals(today.minusDays(3), result.currentStart)
        assertEquals(4, result.dayInRotation) // 3 days elapsed, so today is day 4 of 8
    }

    @Test
    fun `the previous rotation is the stretch before the current one begins`() {
        val result = RotationCalculator.resolve(
            sessions = listOf(
                session(daysAgo = 9, order = 0),
                session(daysAgo = 8, order = 1),
                session(daysAgo = 3, order = 0),
                session(daysAgo = 2, order = 1)
            ),
            trainingDays = 5,
            restDaysPerRotation = 3,
            today = today
        )

        assertEquals(today.minusDays(9), result.previousStart)
        // Ends the day before the current rotation opens — the two must not overlap, or the
        // comparison counts the boundary day twice.
        assertEquals(today.minusDays(4), result.previousEnd)
    }

    @Test
    fun `a skipped day does not look like a new rotation`() {
        // Day 2 never happened. The order still ascends, so this is one rotation, not two.
        val result = RotationCalculator.resolve(
            sessions = listOf(
                session(daysAgo = 5, order = 0),
                session(daysAgo = 4, order = 1),
                session(daysAgo = 2, order = 3)  // skipped order 2
            ),
            trainingDays = 5,
            restDaysPerRotation = 3,
            today = today
        )

        assertTrue(result.anchored)
        assertEquals(today.minusDays(5), result.currentStart)
        assertNull("only one rotation has happened", result.previousStart)
    }

    @Test
    fun `there is no previous rotation until a second one has begun`() {
        val result = RotationCalculator.resolve(
            sessions = listOf(session(daysAgo = 2, order = 0), session(daysAgo = 1, order = 1)),
            trainingDays = 5,
            restDaysPerRotation = 3,
            today = today
        )

        assertNull(result.previousStart)
        assertNull(result.previousRange)
    }

    // ── giving up honestly ──────────────────────────────────────────

    @Test
    fun `a boundary older than one rotation is not trusted`() {
        // A long break. Anchoring to a wrap from forty days ago would report a forty-day
        // "rotation"; a rolling window is the honest answer, and `anchored` says so.
        val result = RotationCalculator.resolve(
            sessions = listOf(session(daysAgo = 40, order = 0), session(daysAgo = 39, order = 1)),
            trainingDays = 5,
            restDaysPerRotation = 3,
            today = today
        )

        assertFalse(result.anchored)
        assertEquals(8, result.lengthDays)
        assertEquals(today.minusDays(7), result.currentStart)
    }

    @Test
    fun `no sessions at all yields a rolling window rather than a crash`() {
        val result = RotationCalculator.resolve(
            sessions = emptyList(),
            trainingDays = 5,
            restDaysPerRotation = 3,
            today = today
        )

        assertFalse(result.anchored)
        assertEquals(today.minusDays(7), result.currentStart)
        assertEquals(8, result.dayInRotation)
    }

    // ── windowContaining: the rotation a given day falls inside ─────

    @Test
    fun `a past day resolves to its own complete rotation, not to the current one`() {
        // The logging screen browses a calendar, so "which rotation" depends on the day being
        // viewed. A day inside the previous cycle must return that cycle, ended at its own
        // boundary — otherwise scrolling back a week shows this week's numbers.
        val result = RotationCalculator.windowContaining(
            sessions = listOf(
                session(daysAgo = 12, order = 0),
                session(daysAgo = 11, order = 1),
                session(daysAgo = 4, order = 0),
                session(daysAgo = 3, order = 1)
            ),
            trainingDays = 5,
            restDaysPerRotation = 3,
            date = today.minusDays(10),
            today = today
        )

        assertTrue(result.anchored)
        assertEquals(today.minusDays(12), result.start)
        assertEquals(today.minusDays(5), result.end) // day before the next rotation opens
        assertFalse("a finished rotation is not the running one", result.isCurrent)
    }

    @Test
    fun `the rotation containing today stops at today, not at its natural end`() {
        // A running count must not reach into days that have not happened.
        val result = RotationCalculator.windowContaining(
            sessions = listOf(session(daysAgo = 2, order = 0), session(daysAgo = 1, order = 1)),
            trainingDays = 5,
            restDaysPerRotation = 3,
            date = today,
            today = today
        )

        assertEquals(today.minusDays(2), result.start)
        assertEquals(today, result.end)
        assertTrue(result.isCurrent)
    }

    @Test
    fun `a day before any logged session falls back to a rolling window`() {
        val result = RotationCalculator.windowContaining(
            sessions = listOf(session(daysAgo = 2, order = 0)),
            trainingDays = 5,
            restDaysPerRotation = 3,
            date = today.minusDays(40),
            today = today
        )

        assertFalse(result.anchored)
        assertEquals(8, result.lengthDays)
        assertEquals(today.minusDays(40), result.end)
    }

    @Test
    fun `a boundary further back than one rotation is not stretched to reach the day`() {
        // A long break. Anchoring would report a rotation tens of days long.
        val result = RotationCalculator.windowContaining(
            sessions = listOf(session(daysAgo = 40, order = 0)),
            trainingDays = 5,
            restDaysPerRotation = 3,
            date = today,
            today = today
        )

        assertFalse(result.anchored)
        assertEquals(today.minusDays(7), result.start)
    }

    @Test
    fun `sessions arriving out of order are sorted before the boundary is read`() {
        val result = RotationCalculator.resolve(
            sessions = listOf(
                session(daysAgo = 2, order = 1),
                session(daysAgo = 9, order = 0),
                session(daysAgo = 3, order = 0),
                session(daysAgo = 8, order = 1)
            ),
            trainingDays = 5,
            restDaysPerRotation = 3,
            today = today
        )

        assertEquals(today.minusDays(3), result.currentStart)
    }

    @Test
    fun `a gap of at least rotation length starts a new rotation boundary`() {
        val result = RotationCalculator.resolve(
            sessions = listOf(
                session(daysAgo = 10, order = 0),
                session(daysAgo = 2, order = 1)
            ),
            trainingDays = 5,
            restDaysPerRotation = 3,
            today = today
        )

        assertTrue(result.anchored)
        assertEquals(today.minusDays(2), result.currentStart)
    }

    @Test
    fun `a long gap between rotations sets previous range to null`() {
        val result = RotationCalculator.resolve(
            sessions = listOf(
                session(daysAgo = 30, order = 0),
                session(daysAgo = 2, order = 0)
            ),
            trainingDays = 5,
            restDaysPerRotation = 3,
            today = today
        )

        assertTrue(result.anchored)
        assertEquals(today.minusDays(2), result.currentStart)
        assertNull(result.previousStart)
        assertNull(result.previousEnd)
        assertNull(result.previousRange)
    }

    @Test
    fun `two sessions on the same date do not produce an inverted previous range`() {
        val result = RotationCalculator.resolve(
            sessions = listOf(
                session(daysAgo = 2, order = 1),
                session(daysAgo = 2, order = 0)
            ),
            trainingDays = 5,
            restDaysPerRotation = 3,
            today = today
        )

        assertTrue(result.anchored)
        assertEquals(today.minusDays(2), result.currentStart)
        assertNull(result.previousRange)
    }

    @Test
    fun `future sessions are ignored and future windowContaining fallback is not inverted`() {
        val futureDate = today.plusDays(12)
        val resolved = RotationCalculator.resolve(
            sessions = listOf(
                session(daysAgo = 2, order = 0),
                RotationSession(today.plusDays(3), orderIndex = 0)
            ),
            trainingDays = 5,
            restDaysPerRotation = 3,
            today = today
        )
        assertTrue(resolved.anchored)
        assertEquals(today.minusDays(2), resolved.currentStart)

        val range = RotationCalculator.windowContaining(
            sessions = emptyList(),
            trainingDays = 5,
            restDaysPerRotation = 3,
            date = futureDate,
            today = today
        )
        assertFalse(range.anchored)
        assertEquals(today, range.end)
        assertEquals(today.minusDays(7), range.start)
        assertFalse(range.start.isAfter(range.end))
    }
}
