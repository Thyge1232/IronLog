package com.example.mymenuapp.ui.screens.analytics

import org.junit.Assert.assertEquals
import org.junit.Test

class AiExportCopyTest {

    @Test
    fun `the prompt token count uses the comma thousands rule`() {
        assertEquals("Prompt · ≈ 3,400 tokens", tokenLabel(3_400))
        assertEquals("Prompt · ≈ 850 tokens", tokenLabel(850))
    }
}
