package com.example.mymenuapp.ui.screens.training.exercises.library

import org.junit.Assert.assertEquals
import org.junit.Test

/** Rene etiketter uden Compose, så teksten kan låses uden en golden. */
class ExerciseLibraryLabelsTest {

    // R9:UX-043 — browsing åbner editoren, ikke et detaljeark.
    @Test
    fun `browsing brand picker says a tap opens the editor`() {
        assertEquals(
            "tap a brand to edit it",
            brandPickerModeHint(isSingleSelect = false, isSelecting = false)
        )
    }

    @Test
    fun `picking brand picker asks for a choice`() {
        assertEquals(
            "tap a brand to choose it",
            brandPickerModeHint(isSingleSelect = true, isSelecting = false)
        )
        assertEquals(
            "tap one or more brands",
            brandPickerModeHint(isSingleSelect = false, isSelecting = true)
        )
    }
}
