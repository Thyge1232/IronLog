package com.example.mymenuapp.screenshots

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.repository.SessionStats
import com.example.mymenuapp.ui.screens.training.log.CopyHistoryBottomSheet
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

@OptIn(ExperimentalRoborazziApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class CopyHistoryScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val today = LocalDate.of(2026, 10, 24)

    private fun session(date: LocalDate, dayType: String, id: Long, durationMinutes: Long? = null) = PlannedWorkout(
        id = id,
        scheduledDate = date,
        programId = 1L,
        dayId = 1L,
        dayType = dayType,
        durationMinutes = durationMinutes
    )

    private val sessions = listOf(
        session(LocalDate.of(2026, 10, 18), "Pull A", 1L, durationMinutes = 65),
        session(LocalDate.of(2026, 10, 16), "Push A", 2L, durationMinutes = 47),
        session(LocalDate.of(2026, 10, 9), "Push A", 3L)
    )

    private val summaries = mapOf(
        1L to SessionStats(
            exerciseCount = 1,
            totalVolumeKg = 850.0,
            exerciseNames = listOf("Deadlift")
        ),
        2L to SessionStats(
            exerciseCount = 3,
            totalVolumeKg = 12_340.0,
            exerciseNames = listOf("Bench Press", "Incline Press", "Cable Row")
        )
    )

    private fun show(dark: Boolean) {
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                CopyHistoryBottomSheet(
                    sessions = sessions,
                    summaries = summaries,
                    targetDate = today,
                    today = today,
                    onSelect = {},
                    onDismiss = {}
                )
            }
        }
    }

    private fun capture(name: String) =
        captureScreenRoboImage("src/test/screenshots/$name.png")

    @Test
    fun `copy history light`() {
        show(dark = false)
        compose.onNodeWithText("Copy to Sat, Oct 24").assertExists()
        compose.onNodeWithText("Pick a completed session to copy into Sat, Oct 24").assertDoesNotExist()
        compose.onNodeWithText("Pull A").assertExists()
        compose.onNodeWithText("Fri, Oct 16").assertExists()
        compose.onNodeWithText("Bench Press, Incline Press, Cable Row").assertExists()
        compose.onNodeWithText("Bench Press, Incline Press, Cable Row · 47 min · 12,340 kg")
            .assertDoesNotExist()
        capture("copy-history-light")
    }

    @Test
    fun `copy history dark`() {
        show(dark = true)
        compose.onNodeWithText("Copy to Sat, Oct 24").assertExists()
        compose.onNodeWithText("Bench Press, Incline Press, Cable Row").assertExists()
        capture("copy-history-dark")
    }

    @Test
    fun `copy history empty state has no subtitle`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                CopyHistoryBottomSheet(
                    sessions = emptyList(),
                    summaries = emptyMap(),
                    targetDate = today,
                    today = today,
                    onSelect = {},
                    onDismiss = {}
                )
            }
        }
        compose.onNodeWithText("No completed workouts").assertExists()
        compose.onNodeWithText("Finish a session first, then it can be copied here.")
            .assertDoesNotExist()
    }
}
