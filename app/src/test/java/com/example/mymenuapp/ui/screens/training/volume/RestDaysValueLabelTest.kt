package com.example.mymenuapp.ui.screens.training.volume

import org.junit.Assert.assertEquals
import org.junit.Test

class RestDaysValueLabelTest {
    @Test
    fun `eksplicit værdi viser tallet`() = assertEquals("2", restDaysValueLabel(2, 5))

    @Test
    fun `auto med kendt split viser resolved`() = assertEquals("Auto · 3", restDaysValueLabel(-1, 4))

    @Test
    fun `auto uden splitdata viser kun Auto`() = assertEquals("Auto", restDaysValueLabel(-1, 0))

    @Test
    fun `auto matcher RotationFactors resolveringsregel`() {
        for (td in 1..7) assertEquals("Auto · ${7 - td}", restDaysValueLabel(-1, td))
    }
}
