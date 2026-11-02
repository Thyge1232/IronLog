package com.example.mymenuapp.nav

import org.junit.Assert.assertEquals
import org.junit.Test

class FinishBarTextTest {
    @Test
    fun `text follows logged state`() {
        // Baren findes ikke ved 0 sæt, så "Log a set first" er ikke en tilstand, appen kan vise.
        assertEquals("Finish workout", finishBarText(canFinish = true, allSetsLogged = false))
        assertEquals("All sets logged · Finish workout", finishBarText(canFinish = true, allSetsLogged = true))
    }
}
