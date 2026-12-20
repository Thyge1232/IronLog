package com.example.ironlog.nav

import org.junit.Assert.assertEquals
import org.junit.Test

class FinishBarTextTest {
    @Test
    fun `text follows logged state`() {
        // The bar is absent at 0 sets, so the text has only the two logged states.
        assertEquals("Finish workout", finishBarText(allSetsLogged = false))
        assertEquals("All sets logged · Finish workout", finishBarText(allSetsLogged = true))
    }
}
