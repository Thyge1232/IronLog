package com.example.mymenuapp.nav

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** AP-12 / Ejer #145.2: baren vises først når ALLE sæt er logget, og skjules mens numpaden er åben. */
class FinishBarVisibilityTest {

    @Test
    fun `bar is hidden before every set is logged`() {
        assertFalse(finishBarVisible(hasActiveWorkout = true, everySetLogged = false, numpadOpen = false))
    }

    @Test
    fun `bar is hidden while the numpad covers the bottom`() {
        assertFalse(finishBarVisible(hasActiveWorkout = true, everySetLogged = true, numpadOpen = true))
    }

    @Test
    fun `bar appears only once every set is logged`() {
        assertTrue(finishBarVisible(hasActiveWorkout = true, everySetLogged = true, numpadOpen = false))
    }

    @Test
    fun `bar stays hidden without an active workout`() {
        assertFalse(finishBarVisible(hasActiveWorkout = false, everySetLogged = true, numpadOpen = false))
    }
}
