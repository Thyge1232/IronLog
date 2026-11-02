package com.example.mymenuapp.nav

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Baren findes først efter første logget sæt og skjules, mens numpaden dækker bunden (#92e). */
class FinishBarVisibilityTest {

    @Test
    fun `bar is hidden before the first logged set`() {
        assertFalse(finishBarVisible(hasActiveWorkout = true, loggedSetCount = 0, numpadOpen = false))
    }

    @Test
    fun `bar is hidden while the numpad covers the bottom`() {
        assertFalse(finishBarVisible(hasActiveWorkout = true, loggedSetCount = 1, numpadOpen = true))
    }

    @Test
    fun `bar appears after the first logged set`() {
        assertTrue(finishBarVisible(hasActiveWorkout = true, loggedSetCount = 1, numpadOpen = false))
    }

    @Test
    fun `bar stays hidden without an active workout`() {
        assertFalse(finishBarVisible(hasActiveWorkout = false, loggedSetCount = 3, numpadOpen = false))
    }
}
