package com.example.mymenuapp.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class FormattersTest {

    @Test
    fun `positive value that rounds to zero prints no sign`() {
        assertEquals("0.0 KG", formatSignedKg(0.04))
    }

    @Test
    fun `negative value that rounds to zero prints no sign`() {
        assertEquals("0.0 KG", formatSignedKg(-0.04))
    }

    @Test
    fun `positive value that rounds to a tenth gets a plus`() {
        assertEquals("+0.1 KG", formatSignedKg(0.05))
    }

    @Test
    fun `negative value keeps the true minus after rounding`() {
        assertEquals("−1.3 KG", formatSignedKg(-1.26))
    }
}
