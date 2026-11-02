package com.example.mymenuapp.nav

import org.junit.Assert.assertEquals
import org.junit.Test

class FinishBarTextTest {
    @Test
    fun `text follows logged state`() {
        // Baren findes ikke ved 0 sæt (DS-014), så teksten har kun de to loggede tilstande.
        assertEquals("Finish workout", finishBarText(allSetsLogged = false))
        assertEquals("All sets logged · Finish workout", finishBarText(allSetsLogged = true))
    }
}
