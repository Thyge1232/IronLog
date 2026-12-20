package com.example.ironlog.ui.screens.training.log

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.ironlog.data.models.PlannedWorkout
import com.example.ironlog.ui.theme.IronLogTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

// The sheet groups by the day passed in from the screen, not by the wall clock.
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class CopyHistorySheetTest {

    @get:Rule
    val compose = createComposeRule()

    private fun session(date: LocalDate) = PlannedWorkout(
        id = date.toEpochDay(),
        scheduledDate = date,
        programId = 1L,
        dayId = 1L,
        dayType = "Push A"
    )

    @Test
    fun `the sheet regroups when the day it is handed crosses midnight`() {
        // Sunday 18 Oct is "This week"; Monday 19 Oct makes the same session "Last week".
        val day = mutableStateOf(LocalDate.of(2026, 10, 18))
        compose.setContent {
            IronLogTheme {
                CopyHistoryBottomSheet(
                    sessions = listOf(session(LocalDate.of(2026, 10, 18))),
                    summaries = emptyMap(),
                    targetDate = day.value,
                    today = day.value,
                    onSelect = {},
                    onDismiss = {}
                )
            }
        }

        compose.onNodeWithText("This week").assertExists()

        day.value = LocalDate.of(2026, 10, 19)
        compose.waitForIdle()

        compose.onNodeWithText("This week").assertDoesNotExist()
        compose.onNodeWithText("Last week").assertExists()
    }

    // One tap on a row copies; the caller's "Replace workout?" dialog guards against mis-taps.
    @Test
    fun `one tap on a session hands the date to the copy action`() {
        val day = LocalDate.of(2026, 10, 18)
        var copied: LocalDate? = null
        compose.setContent {
            IronLogTheme {
                CopyHistoryBottomSheet(
                    sessions = listOf(session(day)),
                    summaries = emptyMap(),
                    targetDate = LocalDate.of(2026, 10, 20),
                    today = day,
                    onSelect = { copied = it },
                    onDismiss = {}
                )
            }
        }

        // The row shows the day type as the title and the date beside it.
        compose.onNodeWithText("Push A").performClick()

        assertEquals(day, copied)
    }
}
