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
    fun `a week with sessions left does not offer an advance`() {
        assertFalse(shouldOfferWeekAdvance(sessionsDone = 0, sessionsTotal = 3))
    }

    @Test
    fun `the reminder stays while the program week has not moved`() {
        assertTrue(
            weekAdvanceReminderVisible(
                weekComplete = true,
                programWeek = 4,
                weekWhenCompleted = 4
            )
        )
    }

    @Test
    fun `advancing the program week removes the reminder`() {
        assertFalse(
            weekAdvanceReminderVisible(
                weekComplete = true,
                programWeek = 5,
                weekWhenCompleted = 4
            )
        )
    }

    @Test
    fun `an incomplete week never shows the reminder`() {
        assertFalse(
            weekAdvanceReminderVisible(
                weekComplete = false,
                programWeek = 4,
                weekWhenCompleted = 4
            )
        )
    }
}
