package com.example.mymenuapp.services

import org.junit.Assert.assertEquals
import org.junit.Test

/** R7:LOGIC-001: the notification's denominator must follow +30s from the app, not only its own button. */
class RestTotalTrackerTest {

    // R7:LOGIC-001
    @Test
    fun `a plus thirty while running raises the total the progress divides by`() {
        val tracker = RestTotalTracker()
        tracker.start(120)

        assertEquals(120, tracker.onRunning(deadlineMs = 1_000L))
        assertEquals(150, tracker.onRunning(deadlineMs = 31_000L))
        assertEquals("a normal tick does not add again", 150, tracker.onRunning(deadlineMs = 31_000L))
    }

    @Test
    fun `plus thirty after rest over becomes a fresh thirty second rest`() {
        val tracker = RestTotalTracker()
        tracker.start(120)
        tracker.onRunning(deadlineMs = 1_000L)

        tracker.start(ADD_30_SECONDS)
        tracker.onRunning(deadlineMs = 124_000L)

        assertEquals(30, tracker.total())
    }

    @Test
    fun `a new rest resets the total instead of inheriting the old one`() {
        val tracker = RestTotalTracker()
        tracker.start(180)
        tracker.onRunning(deadlineMs = 1_000L)

        tracker.start(60)

        assertEquals(60, tracker.onRunning(deadlineMs = 200_000L))
    }
}
