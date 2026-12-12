package com.example.mymenuapp.ui.screens.training.log

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WorkoutBackActionTest {

    @Test
    fun `an open numpad saves and closes before anything else`() {
        assertEquals(
            WorkoutBackAction.COMMIT_NUMPAD,
            workoutBackAction(numpadOpen = true, cardExpanded = true, settledIsToday = false)
        )
    }

    @Test
    fun `an expanded card closes when no numpad is open`() {
        assertEquals(
            WorkoutBackAction.CLOSE_CARD,
            workoutBackAction(numpadOpen = false, cardExpanded = true, settledIsToday = false)
        )
    }

    @Test
    fun `a settled day away from today jumps to today`() {
        assertEquals(
            WorkoutBackAction.GO_TO_TODAY,
            workoutBackAction(numpadOpen = false, cardExpanded = false, settledIsToday = false)
        )
    }

    @Test
    fun `delete mode dismisses before numpad or card`() {
        assertEquals(
            WorkoutBackAction.DISMISS_DELETE_MODE,
            workoutBackAction(
                numpadOpen = true,
                cardExpanded = true,
                settledIsToday = false,
                isDeleteMode = true,
                isEditingCompletedSession = true
            )
        )
    }

    @Test
    fun `editing completed session exits before jumping to today`() {
        assertEquals(
            WorkoutBackAction.EXIT_EDIT_SESSION,
            workoutBackAction(
                numpadOpen = false,
                cardExpanded = false,
                settledIsToday = false,
                isDeleteMode = false,
                isEditingCompletedSession = true
            )
        )
    }

    @Test
    fun `today with nothing open lets Back leave the screen`() {
        assertNull(workoutBackAction(numpadOpen = false, cardExpanded = false, settledIsToday = true))
    }
}
