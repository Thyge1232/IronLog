package com.example.mymenuapp.nav

import org.junit.Assert.assertEquals
import org.junit.Test

class FinishBarTextTest {
    @Test
    fun `text follows logged state`() {
        assertEquals("Log a set first", finishBarText(canFinish = false, allSetsLogged = false))
        assertEquals("Finish workout", finishBarText(canFinish = true, allSetsLogged = false))
        assertEquals("All sets logged · Finish workout", finishBarText(canFinish = true, allSetsLogged = true))
    }
}
