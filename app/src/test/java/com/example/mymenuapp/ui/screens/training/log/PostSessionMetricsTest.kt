package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.domain.AnalyticsCalculator
import com.example.mymenuapp.ui.theme.IronLogTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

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
        onSaveMetrics: (Int?, Int?, Float?, Double?, (Boolean) -> Unit) -> Unit =
            { _, _, _, _, onResult -> onResult(true) }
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
                    onDone = {}
                )
            }
        }
    }

    @Test
    fun `the session metrics row opens the sheet`() {
        show()

        compose.onNodeWithText("Session metrics")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .performClick()

        compose.onNodeWithText("Optional recovery and exertion metrics.").assertExists()
        compose.onNodeWithText("Sleep quality").assertExists()
    }

    @Test
    fun `saving the sheet reports the answers once and closes it`() {
        var saved: List<Any?>? = null
        show(onSaveMetrics = { sleep, stress, rpe, bodyweight, onResult ->
            saved = listOf(sleep, stress, rpe, bodyweight)
            onResult(true)
        })

        compose.onNodeWithText("Session metrics").performClick()
        compose.onNodeWithText("Save").performClick()

        assertEquals(listOf(null, null, null, null), saved)
        compose.onNodeWithText("Sleep quality").assertDoesNotExist()
    }

    /** IL-132: a failed save must not throw the typed answers away. */
    @Test
    fun `a failed save keeps the sheet open with the answers`() {
        show(onSaveMetrics = { _, _, _, _, onResult -> onResult(false) })

        compose.onNodeWithText("Session metrics").performClick()
        compose.onNodeWithText("10").performClick()
        compose.onNodeWithText("Save").performClick()

        compose.onNodeWithText("Sleep quality").assertExists()
        compose.onNodeWithText("10").assertIsSelected()
        compose.onNodeWithText("Couldn't save. Your answers are kept — try again.").assertExists()
    }

    @Test
    fun `the sheet waits for the store before it closes`() {
        var finish: ((Boolean) -> Unit)? = null
        show(onSaveMetrics = { _, _, _, _, onResult -> finish = onResult })

        compose.onNodeWithText("Session metrics").performClick()
        compose.onNodeWithText("Save").performClick()

        compose.onNodeWithText("Sleep quality").assertExists()
        compose.runOnIdle { requireNotNull(finish).invoke(true) }
        compose.waitForIdle()
        compose.onNodeWithText("Sleep quality").assertDoesNotExist()
    }

    @Test
    fun `no close path leaves the sheet while the save is in flight`() {
        var finish: ((Boolean) -> Unit)? = null
        show(onSaveMetrics = { _, _, _, _, onResult -> finish = onResult })

        compose.onNodeWithText("Session metrics").performClick()
        compose.onNodeWithText("10").performClick()
        compose.onNodeWithText("Save").performClick()
        compose.onNodeWithContentDescription("Close session metrics").performClick()

        compose.onNodeWithText("Sleep quality").assertExists()
        compose.onNodeWithText("Discard metrics?").assertDoesNotExist()

        compose.runOnIdle { requireNotNull(finish).invoke(false) }
        compose.waitForIdle()
        compose.onNodeWithText("10").assertIsSelected()
        compose.onNodeWithText("Couldn't save. Your answers are kept — try again.").assertExists()
    }

    @Test
    fun `saved answers show on the row and prefill the sheet when it reopens`() {
        show()

        compose.onNodeWithText("Session metrics").performClick()
        compose.onNodeWithText("10").performClick()
        compose.onNodeWithText("Save").performClick()

        compose.onNodeWithText("RPE 10 ›", substring = true).assertExists()
        compose.onNodeWithText("Session metrics").performClick()
        compose.onNodeWithText("10").assertIsSelected()
    }

    @Test
    fun `the survey summary lists only what was answered`() {
        assertEquals(null, surveySummary(SurveyAnswers()))
        assertEquals(
            "Sleep 4 · RPE 8.5 · 82.5 kg",
            surveySummary(SurveyAnswers(sleep = 4, rpe = 8.5f, bodyweight = "82.5"))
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
