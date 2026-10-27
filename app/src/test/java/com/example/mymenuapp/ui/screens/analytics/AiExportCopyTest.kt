package com.example.mymenuapp.ui.screens.analytics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
        assertEquals("Prompt · long", tokenLabel(1_500))
        assertEquals("Prompt · long", tokenLabel(3_400))
    }

    @Test
    fun `the prompt label never says tokens`() {
        val samples = listOf(0, 1, 400, 850, 1_499, 1_500, 3_400, 40_000)
        samples.forEach { count ->
            val label = tokenLabel(count)
            assertFalse("Developer jargon on the surface: $label", label.contains("token", ignoreCase = true))
        }
    }

    @Test
    fun `the prompt label never shows the token count`() {
        val samples = listOf(0, 850, 1_500, 3_400)
        samples.forEach { count ->
            val label = tokenLabel(count)
            assertFalse("The label must not show the count: $label", label.any { it.isDigit() })
        }
    }
}
