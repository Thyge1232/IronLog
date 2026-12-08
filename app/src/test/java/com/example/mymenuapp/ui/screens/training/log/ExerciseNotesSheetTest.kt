package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.ui.theme.IronLogTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

/** UX-036: historiknoten lægges oveni dagens note i stedet for at overskrive den. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class ExerciseNotesSheetTest {

    @get:Rule
    val compose = createComposeRule()

    private val today = LocalDate.of(2026, 11, 2)

    private fun show(initial: String, history: List<Pair<String, String>>) {
        compose.setContent {
            IronLogTheme {
                ExerciseNotesSheet(
                    exerciseName = "Leg press",
                    initialNotes = initial,
                    exerciseId = 7L,
                    onDismiss = {},
                    onSaveNotes = {},
                    onFetchHistoryNotes = { history },
                    today = today
                )
            }
        }
    }

    @Test
    fun `copy to note appends to the note instead of replacing it`() {
        show(initial = "Seat height 4", history = listOf("Fri, Oct 30, 2026" to "Pause at bottom"))

        compose.onNodeWithText("History (1)").performClick()
        compose.onNodeWithText("Copy to note").performClick()

        compose.onNodeWithText("Seat height 4\nPause at bottom").assertExists()
    }

    @Test
    fun `copy to note fills an empty note without a leading break`() {
        show(initial = "", history = listOf("Fri, Oct 30, 2026" to "Pause at bottom"))

        compose.onNodeWithText("History (1)").performClick()
        compose.onNodeWithText("Copy to note").performClick()

        compose.onNodeWithText("Pause at bottom").assertExists()
    }

    @Test
    fun `appending trims the old note and ignores a blank addition`() {
        assertEquals(
            "Seat height 4\nPause at bottom",
            appendHistoryNote("Seat height 4\n", "Pause at bottom")
        )
        assertEquals("Seat height 4", appendHistoryNote("Seat height 4", "  "))
        assertEquals("Pause", appendHistoryNote("", "Pause"))
    }

    @Test
    fun `history tab renders multiple notes from the same date without duplicate key crash`() {
        show(
            initial = "",
            history = listOf(
                "Fri, Oct 30, 2026" to "First session note",
                "Fri, Oct 30, 2026" to "Second session note"
            )
        )

        compose.onNodeWithText("History (2)").performClick()

        compose.onNodeWithText("First session note").assertExists()
        compose.onNodeWithText("Second session note").assertExists()
    }
}
