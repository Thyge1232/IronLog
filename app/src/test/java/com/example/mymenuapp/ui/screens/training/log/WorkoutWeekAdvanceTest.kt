package com.example.mymenuapp.ui.screens.training.log

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** UX-001: påmindelsen på Today står kun, mens ugen ikke er rykket frem. */
class WorkoutWeekAdvanceTest {

    @Test
    fun `the reminder waits until every session in the week is done`() {
        assertFalse(shouldOfferWeekAdvance(sessionsDone = 2, sessionsTotal = 3))
    }

    @Test
    fun `the reminder appears when the last session is done`() {
        assertTrue(shouldOfferWeekAdvance(sessionsDone = 3, sessionsTotal = 3))
    }

    @Test
    fun `a week without planned sessions never offers an advance`() {
        assertFalse(shouldOfferWeekAdvance(sessionsDone = 0, sessionsTotal = 0))
    }

    @Test
    fun `after the advance the new week starts at zero and the reminder is gone`() {
        assertFalse(shouldOfferWeekAdvance(sessionsDone = 0, sessionsTotal = 3))
    }
}
