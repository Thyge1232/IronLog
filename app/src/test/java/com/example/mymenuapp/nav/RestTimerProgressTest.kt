package com.example.mymenuapp.nav

import org.junit.Assert.assertEquals
import org.junit.Test

class RestTimerProgressTest {
    @Test
    fun pulsesOnlyInLastThreeSeconds() {
        assertEquals(listOf(false, true, true, true, false), listOf(0, 1, 2, 3, 4).map(::shouldPulse))
        assertEquals(false, shouldPulse(60))
    }

    @Test
    fun smoothElapsedFollowsRemainingMillis() {
        assertEquals(0f, smoothElapsed(60, 60_000L), 0.0001f)
        assertEquals(0.5f, smoothElapsed(60, 30_000L), 0.0001f)
        assertEquals(1f, smoothElapsed(60, -500L), 0.0001f)
        assertEquals(0f, smoothElapsed(0, 1_000L), 0.0001f)
    }

    @Test
    fun addedTimeMovesProgressBackwards() {
        assertEquals(true, smoothElapsed(90, 60_000L) < smoothElapsed(60, 30_000L))
    }
}
