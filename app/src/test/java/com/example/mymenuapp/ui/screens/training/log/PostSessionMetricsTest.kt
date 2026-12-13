package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertAny
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.domain.AnalyticsCalculator
import com.example.mymenuapp.ui.theme.IronLogTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

/** #86(e): the post-session metrics row and the streak spelling the Next-time card uses. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class PostSessionMetricsTest {

    @get:Rule
    val compose = createComposeRule()

    private val summary = AnalyticsCalculator.SessionSummary(
        durationMinutes = 57,
        totalTonnage = 7_243.0,
        rpeCompliancePercent = 83,
        prsBroken = 0,
        topLiftName = null,
        topLiftDelta = null,
        totalCompletedSets = 18,
        hasRpeData = true,
        previousSessionTonnage = null,
        previousSessionDurationMinutes = null,
        durationDeltaMinutes = null,
        avgSignedRpeDeviation = null,
        liftDeltas = emptyList(),
        volumeDeltaKg = null,
        blockPRsBroken = 0,
        topBlockLiftName = null,
        topBlockLiftDelta = null,
        blockLiftDeltas = emptyList()
    )

    private fun show(
        saveState: () -> SurveySaveState = { SurveySaveState.IDLE },
        onSurveySaveHandled: () -> Unit = {},
        onSaveMetrics: (Int?, Int?, Float?, Double?) -> Unit = { _, _, _, _ -> }
    ) {
        compose.setContent {
            IronLogTheme {
                PostSessionFlashScreen(
                    summary = summary,
                    isToday = false,
                    activePeriodization = null,
                    onAdvanceWeek = {},
                    onExport = {},
                    onNavigateToBackup = {},
                    onSaveMetrics = onSaveMetrics,
                    surveySaveState = saveState(),
                    onSurveySaveHandled = onSurveySaveHandled,
                    onDone = {}
                )
            }
        }
    }

    @Test
    fun `a fresh finish asks the metrics before the report`() {
        compose.setContent {
            IronLogTheme {
                PostSessionFlashScreen(
                    summary = summary,
                    isToday = true,
                    activePeriodization = null,
                    onAdvanceWeek = {},
                    onExport = {},
                    onNavigateToBackup = {},
                    onSaveMetrics = { _, _, _, _ -> },
                    onDone = {},
                    askMetricsFirst = true
                )
            }
        }

        compose.onNodeWithText("Sleep quality").assertExists()
    }

    @Test
    fun `the report opens without the sheet unless asked first`() {
        show()

        compose.onNodeWithText("Sleep quality").assertDoesNotExist()
    }

    @Test
    fun `the session metrics row opens the sheet`() {
        show()

        compose.onNodeWithText("Session metrics")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assert(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.StateDescription,
                    "Optional"
                )
            )
            .performClick()

        compose.onNodeWithText("Optional recovery and exertion metrics.").assertDoesNotExist()
        compose.onNodeWithText("Sleep quality").assertExists()
    }

    @Test
    fun `saving the sheet reports the answers once and closes it`() {
        var saved: List<Any?>? = null
        var saveState by mutableStateOf(SurveySaveState.IDLE)
        compose.setContent {
            IronLogTheme {
                PostSessionFlashScreen(
                    summary = summary,
                    isToday = false,
                    activePeriodization = null,
                    onAdvanceWeek = {},
                    onExport = {},
                    onNavigateToBackup = {},
                    onSaveMetrics = { sleep, stress, rpe, bodyweight ->
                        saved = listOf(sleep, stress, rpe, bodyweight)
                        saveState = SurveySaveState.SAVED
                    },
                    surveySaveState = saveState,
                    onDone = {}
                )
            }
        }

        compose.onNodeWithText("Session metrics").performClick()
        compose.onNodeWithText("10").performClick()
        compose.onNodeWithText("Save").performClick()
        compose.waitForIdle()

        assertEquals(listOf(null, null, 10f, null), saved)
        compose.onNodeWithText("Sleep quality").assertDoesNotExist()
    }

    /** IL-132: a failed save must not throw the typed answers away. */
    @Test
    fun `a failed save keeps the sheet open with the answers`() {
        var saveState by mutableStateOf(SurveySaveState.IDLE)
        show(
            saveState = { saveState },
            onSaveMetrics = { _, _, _, _ -> saveState = SurveySaveState.FAILED }
        )

        compose.onNodeWithText("Session metrics").performClick()
        compose.onNodeWithText("10").performClick()
        compose.onNodeWithText("Save").performClick()

        compose.onNodeWithText("Sleep quality").assertExists()
        compose.onNodeWithText("10").assertIsSelected()
        compose.onNodeWithText("Couldn't save. Your answers are kept — try again.").assertExists()
    }

    @Test
    fun `the sheet waits for the store before it closes`() {
        var saveState by mutableStateOf(SurveySaveState.IDLE)
        show(
            saveState = { saveState },
            onSaveMetrics = { _, _, _, _ -> saveState = SurveySaveState.SAVING }
        )

        compose.onNodeWithText("Session metrics").performClick()
        compose.onNodeWithText("10").performClick()
        compose.onNodeWithText("Save").performClick()

        compose.onNodeWithText("Sleep quality").assertExists()
        compose.runOnIdle { saveState = SurveySaveState.SAVED }
        compose.waitForIdle()
        compose.onNodeWithText("Sleep quality").assertDoesNotExist()
    }

    @Test
    fun `no close path leaves the sheet while the save is in flight`() {
        var saveState by mutableStateOf(SurveySaveState.IDLE)
        show(
            saveState = { saveState },
            onSaveMetrics = { _, _, _, _ -> saveState = SurveySaveState.SAVING }
        )

        compose.onNodeWithText("Session metrics").performClick()
        compose.onNodeWithText("10").performClick()
        compose.onNodeWithText("Save").performClick()
        compose.onNodeWithContentDescription("Close session metrics").performClick()

        compose.onNodeWithText("Sleep quality").assertExists()
        compose.onNodeWithText("Discard metrics?").assertDoesNotExist()

        compose.runOnIdle { saveState = SurveySaveState.FAILED }
        compose.waitForIdle()
        compose.onNodeWithText("10").assertIsSelected()
        compose.onNodeWithText("Couldn't save. Your answers are kept — try again.").assertExists()
    }

    /** K3-02: a rotation mid-save must not restore a disabled Save forever. */
    @Test
    fun `a rotation mid-save still lets the failed retry through`() {
        var saveState by mutableStateOf(SurveySaveState.IDLE)
        var submitted = 0
        val tester = StateRestorationTester(compose)
        tester.setContent {
            IronLogTheme {
                PostSessionFlashScreen(
                    summary = summary,
                    isToday = false,
                    activePeriodization = null,
                    onAdvanceWeek = {},
                    onExport = {},
                    onNavigateToBackup = {},
                    onSaveMetrics = { _, _, _, _ ->
                        submitted++
                        saveState = SurveySaveState.SAVING
                    },
                    surveySaveState = saveState,
                    onDone = {}
                )
            }
        }

        compose.onNodeWithText("Session metrics").performClick()
        compose.onNodeWithText("10").performClick()
        compose.onNodeWithText("Save").performClick()
        assertEquals(1, submitted)

        tester.emulateSavedInstanceStateRestore()
        compose.runOnIdle { saveState = SurveySaveState.FAILED }
        compose.waitForIdle()

        compose.onNodeWithText("Save").assertIsEnabled()
        compose.onNodeWithText("10").assertIsSelected()
        compose.onNodeWithText("Couldn't save. Your answers are kept — try again.").assertExists()
    }

    @Test
    fun `saved answers show on the row and prefill the sheet when it reopens`() {
        var saveState by mutableStateOf(SurveySaveState.IDLE)
        show(
            saveState = { saveState },
            onSurveySaveHandled = { saveState = SurveySaveState.IDLE },
            onSaveMetrics = { _, _, _, _ -> saveState = SurveySaveState.SAVED }
        )

        compose.onNodeWithText("Session metrics").performClick()
        compose.onNodeWithText("10").performClick()
        compose.onNodeWithText("Save").performClick()

        compose.onNodeWithText("Effort 10 ›", substring = true).assertExists()
        compose.onNodeWithText("Session metrics").performClick()
        compose.onNodeWithText("10").assertIsSelected()
    }

    @Test
    fun `the survey summary lists only what was answered`() {
        assertEquals(null, surveySummary(SurveyAnswers()))
        assertEquals(
            "Sleep 4 · Effort 8.5 · 82.5 kg",
            surveySummary(SurveyAnswers(sleep = 4, rpe = 8.5f, bodyweight = "82.5"))
        )
        assertFalse(
            "the sheet calls it Effort, so the summary must not switch back to RPE",
            surveySummary(SurveyAnswers(rpe = 8.5f))!!.contains("RPE")
        )
    }

    @Test
    fun `the post-session sheet carries no unfinished-set warning`() {
        show()

        compose.onNodeWithText("Session metrics").performClick()

        compose.onAllNodesWithText("1 incomplete set").assertCountEquals(0)
        compose.onAllNodesWithText(
            "Unfinished sets stay in the log but don't count toward this workout's totals."
        ).assertCountEquals(0)
    }

    @Test
    fun `closing the post-session sheet offers to discard metrics only`() {
        show()

        compose.onNodeWithText("Session metrics").performClick()
        compose.onNodeWithText("10").performClick()
        compose.onNodeWithContentDescription("Close session metrics").performClick()

        compose.onNodeWithText("Discard metrics?").assertExists()
        compose.onAllNodesWithText("Workout will remain active.").assertCountEquals(0)
    }

    // R7:LOGIC-007
    @Test
    fun `a finished session prefills the sheet from its stored survey`() {
        compose.setContent {
            IronLogTheme {
                PostSessionFlashScreen(
                    summary = summary,
                    isToday = false,
                    activePeriodization = null,
                    onAdvanceWeek = {},
                    onExport = {},
                    onNavigateToBackup = {},
                    onSaveMetrics = { _, _, _, _ -> },
                    onDone = {},
                    completedWorkout = PlannedWorkout(
                        scheduledDate = LocalDate.of(2026, 10, 29),
                        programId = 1L,
                        dayId = 1L,
                        dayType = null,
                        isCompleted = true,
                        sleepQuality = 4,
                        lifeStress = 2,
                        sessionFatigueRating = 8.5f,
                        bodyweightKg = 82.5
                    )
                )
            }
        }

        compose.onNodeWithText("Sleep 4 · Stress 2 · Effort 8.5 · 82.5 kg", substring = true)
            .assertExists()
        compose.onNodeWithContentDescription("Session metrics").assert(
            SemanticsMatcher.expectValue(
                SemanticsProperties.StateDescription,
                "Sleep 4 · Stress 2 · Effort 8.5 · 82.5 kg"
            )
        )
        compose.onNodeWithText("Session metrics").performClick()
        // Sleep and life stress share the 1-5 scale, so "4" is two cells; only sleep's is selected.
        compose.onAllNodesWithText("4").assertAny(
            SemanticsMatcher.expectValue(SemanticsProperties.Selected, true)
        )
        compose.onNodeWithText("82.5").assertExists()
    }

    @Test
    fun `streak ordinals follow the English spelling`() {
        assertEquals("1st", failureStreakOrdinal(1))
        assertEquals("2nd", failureStreakOrdinal(2))
        assertEquals("3rd", failureStreakOrdinal(3))
        assertEquals("4th", failureStreakOrdinal(4))
        assertEquals("11th", failureStreakOrdinal(11))
        assertEquals("22nd", failureStreakOrdinal(22))
    }
}
