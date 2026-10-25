package com.example.mymenuapp.ui.screens.training.log

import com.example.mymenuapp.ui.components.SetStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class PostSessionCopyTest {

    @Test
    fun `a session with no sets says so instead of claiming completion`() {
        assertEquals("No sets recorded", sessionHeadline(0))
        assertEquals(SetStatus.Planned, sessionBadge(0))
    }

    @Test
    fun `a session with work keeps the completed headline and badge`() {
        assertEquals("Workout complete", sessionHeadline(18))
        assertEquals(SetStatus.Done, sessionBadge(18))
    }

    @Test
    fun `duration delta names what it is compared against`() {
        assertEquals("vs same workout +3 min", durationDeltaText(3))
        assertEquals("vs same workout −5 min", durationDeltaText(-5))
    }
}
