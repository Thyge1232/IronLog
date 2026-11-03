package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.repository.SessionStats
import com.example.mymenuapp.ui.theme.IronLogTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class CopyHistorySemanticsTest {

    @get:Rule
    val compose = createComposeRule()

    private val today = LocalDate.of(2026, 10, 24)

    private val session = PlannedWorkout(
        id = 1L,
        scheduledDate = LocalDate.of(2026, 10, 18),
        programId = 1L,
        dayId = 1L,
        dayType = "Pull A",
        durationMinutes = 65
    )

    private fun show(targetDate: LocalDate?) {
        compose.setContent {
            IronLogTheme {
                CopyHistoryBottomSheet(
                    sessions = listOf(session),
                    summaries = mapOf(
                        1L to SessionStats(
                            exerciseCount = 1,
                            totalVolumeKg = 850.0,
                            exerciseNames = listOf("Deadlift")
                        )
                    ),
                    targetDate = targetDate,
                    today = today,
                    onSelect = {},
                    onDismiss = {}
                )
            }
        }
    }

    private fun rowWithState(state: String) = compose.onNode(
        SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, state)
    )

    @Test
    fun `a row says which day a tap copies into`() {
        show(targetDate = today)

        rowWithState("Copy to Sat, Oct 24")
            .assert(hasClickAction())
            .assert(hasText("Pull A"))
            .assert(hasText("Sun, Oct 18"))
    }

    @Test
    fun `without a target the row says it copies the workout`() {
        show(targetDate = null)

        rowWithState("Copy this workout")
            .assert(hasClickAction())
            .assert(hasText("Pull A"))
            .assert(hasText("Sun, Oct 18"))
    }
}
