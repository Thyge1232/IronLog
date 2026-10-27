package com.example.mymenuapp.ui.screens.analytics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AiExportCopyTest {

    @Test
    fun `short prompts get the short length label`() {
        assertEquals("Prompt · short", tokenLabel(0))
        assertEquals("Prompt · short", tokenLabel(850))
        assertEquals("Prompt · short", tokenLabel(1_499))
    }

    @Test
    fun `prompts from the threshold up get the long length label`() {
        assertEquals("Prompt · long · ~1,500 tokens", tokenLabel(1_500))
        assertEquals("Prompt · long · ~1,500 tokens", tokenLabel(3_400))
    }

    @Test
    fun `the long label explains the threshold`() {
        val label = tokenLabel(3_400)
        assertTrue("Threshold missing from: $label", label.contains("1,500 tokens"))
    }
}
