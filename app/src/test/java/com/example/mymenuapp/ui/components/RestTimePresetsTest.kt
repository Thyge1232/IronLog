package com.example.mymenuapp.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** K-B2-1: Settings og i-pas-vælgerne tilbyder den samme liste, 5:00 inklusive. */
class RestTimePresetsTest {

    @Test
    fun `presets run from one to five minutes in order`() {
        assertEquals(listOf(60, 90, 120, 150, 180, 240, 300), RestTimePresets)
        assertTrue(RestTimePresets.zipWithNext().all { (a, b) -> a < b })
    }

    @Test
    fun `five minutes is formatted like the other presets`() {
        assertEquals("5:00", formatRestTime(RestTimePresets.last()))
    }
}
