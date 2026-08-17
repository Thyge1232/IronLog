package com.example.mymenuapp.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * OC-03 and OC-04, and AC6's three points around the threshold.
 *
 * The coverage rule is the reason this class exists at all. The mean is arithmetic; whether it is
 * honest to print is the decision, and it is one the owner has to be able to move by changing one
 * constant — so the boundary is pinned here rather than inferred from a screenshot.
 */
class SessionDurationCalculatorTest {

    private fun timed(vararg minutes: Long) = minutes.map { it as Long? }

    @Test
    fun `no completed sessions gives no figure at all`() {
        // Null, not a zero-minute average. The row is absent on an empty period the same way the
        // block line is absent when nothing can be judged.
        assertNull(SessionDurationCalculator.compute(emptyList()))
    }

    @Test
    fun `sessions with no duration are counted but not averaged`() {
        val result = SessionDurationCalculator.compute(listOf(null, null, null))!!

        assertEquals(0, result.timedSessions)
        assertEquals(3, result.totalSessions)
        assertEquals(0, result.averageMinutes)
        assertFalse("0% coverage must never be reliable", result.reliable)
    }

    @Test
    fun `the mean is over the timed sessions, not over every session`() {
        // Ten timed sessions in a window of eighteen — the owner's own last four weeks. Dividing
        // by 18 would report 33 minutes for a lifter whose sessions run an hour.
        val durations = timed(35, 45, 50, 55, 56, 60, 65, 70, 71, 73) + List(8) { null }
        val result = SessionDurationCalculator.compute(durations)!!

        assertEquals(10, result.timedSessions)
        assertEquals(18, result.totalSessions)
        assertEquals(58, result.averageMinutes)
    }

    @Test
    fun `the mean rounds to the nearest minute`() {
        // 61 / 2 = 30.5 -> 31, not 30. A truncating average would understate every odd sum.
        assertEquals(31, SessionDurationCalculator.compute(timed(30, 31))!!.averageMinutes)
    }

    @Test
    fun `a zero duration is treated as absent, not as a zero-minute session`() {
        // The log writes `durationMinutes.takeIf { it > 0L }`, so this should not occur. If it ever
        // does, averaging it in would drag the mean towards a value no session had.
        val result = SessionDurationCalculator.compute(listOf(0L, 60L))!!

        assertEquals(1, result.timedSessions)
        assertEquals(2, result.totalSessions)
        assertEquals(60, result.averageMinutes)
    }

    @Test
    fun `exactly at the coverage threshold the figure is shown`() {
        // 5 of 10 is 50%, and the rule is `>=`. The boundary belongs to the visible side: a lifter
        // who has timed exactly half the window has as much claim to the number as one at 51%.
        val result = SessionDurationCalculator.compute(timed(60, 60, 60, 60, 60) + List(5) { null })!!

        assertEquals(50, result.timedSessions * 100 / result.totalSessions)
        assertTrue(result.reliable)
    }

    @Test
    fun `one session below the threshold the figure is withheld`() {
        val result = SessionDurationCalculator.compute(timed(60, 60, 60, 60) + List(6) { null })!!

        assertEquals(40, result.timedSessions * 100 / result.totalSessions)
        assertFalse(result.reliable)
    }

    @Test
    fun `the owner's own two windows land on opposite sides of the threshold`() {
        // This is the whole argument for having a threshold, in the two numbers that produced it:
        // measured on the export of 2026-08-17, `durationMinutes` is filled on 10 of the 18
        // sessions in the last four weeks and on 10 of all 455. The row is honest in one window
        // and an extrapolation in the other, and the screen has a period picker.
        val fourWeeks = SessionDurationCalculator.compute(timed(*LongArray(10) { 59 }) + List(8) { null })!!
        val allTime = SessionDurationCalculator.compute(timed(*LongArray(10) { 59 }) + List(445) { null })!!

        assertTrue("56% coverage over four weeks", fourWeeks.reliable)
        assertFalse("2% coverage over the full history", allTime.reliable)
    }
}
