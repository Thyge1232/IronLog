package com.example.mymenuapp.ui.screens.training.log

import org.junit.Assert.assertEquals
import org.junit.Test

class NumpadNextLabelTest {

    @Test
    fun `RPE-feltets Next logger saettet og hedder Log set`() {
        assertEquals("Log set", numpadNextLabel(AdjustType.RPE))
    }

    @Test
    fun `vaegt og reps gaar videre til naeste felt`() {
        assertEquals("Next", numpadNextLabel(AdjustType.WEIGHT))
        assertEquals("Next", numpadNextLabel(AdjustType.REPS))
    }
}
