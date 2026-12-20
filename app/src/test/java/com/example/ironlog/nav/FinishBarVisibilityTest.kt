package com.example.ironlog.nav

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// The bar appears only when ALL sets are logged and is hidden while the numpad is open.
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
