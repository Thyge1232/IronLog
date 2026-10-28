package com.example.mymenuapp.ui.screens.training.exercises.library

import org.junit.Assert.assertEquals
import org.junit.Test

class BrandDisplayNameTest {

    @Test
    fun `a screaming snake brand becomes title case`() {
        assertEquals("Hammer Strength", brandDisplayName("HAMMER_STRENGTH"))
    }

    @Test
    fun `a screaming single word brand becomes title case`() {
        assertEquals("Technogym", brandDisplayName("TECHNOGYM"))
        assertEquals("Matrix", brandDisplayName("MATRIX"))
    }

    @Test
    fun `a mixed case brand is left as the user typed it`() {
        assertEquals("Gym80", brandDisplayName("Gym80"))
        assertEquals("MyBrand", brandDisplayName("MyBrand"))
    }

    @Test
    fun `a missing brand renders empty`() {
        assertEquals("", brandDisplayName(null))
        assertEquals("", brandDisplayName("  "))
    }
}
