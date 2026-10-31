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
    fun animatesOnlyForward() {
        assertEquals(true, progressAnimates(0.2f, 0.25f))
        assertEquals(false, progressAnimates(0.5f, 0.4f))
        assertEquals(false, progressAnimates(0.3f, 0.3f))
        assertEquals(false, progressAnimates(0.9f, 0f))
    }
}
