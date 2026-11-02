package com.example.mymenuapp.ui.screens.training.log

import org.junit.Assert.assertEquals
import org.junit.Test

class WorkoutCalendarPickerWriteTest {

    @Test
    fun `adding from an active workout appends instead of rebuilding the session`() {
        assertEquals(
            PickerWrite.ADD_TO_WORKOUT,
            pickerWrite(swapping = false, addingToWorkout = true)
        )
    }

    @Test
    fun `an empty day still builds its session from scratch`() {
        assertEquals(
            PickerWrite.NEW_SESSION,
            pickerWrite(swapping = false, addingToWorkout = false)
        )
    }

    @Test
    fun `a swap wins over the add path`() {
        assertEquals(
            PickerWrite.SWAP,
            pickerWrite(swapping = true, addingToWorkout = true)
        )
    }
}
