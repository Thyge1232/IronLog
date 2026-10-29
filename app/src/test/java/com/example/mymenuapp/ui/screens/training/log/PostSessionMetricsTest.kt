package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.createComposeRule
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
        incompleteSets: Int = 0,
        onSaveMetrics: (Int?, Int?, Float?, Double?) -> Unit = { _, _, _, _ -> }
    ) {
        compose.setContent {
            IronLogTheme {
                PostSessionFlashScreen(
                    summary = summary,
                    isToday = false,
                    activePeriodization = null,
                    incompleteSets = incompleteSets,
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
        show(onSaveMetrics = { sleep, stress, rpe, bodyweight ->
            saved = listOf(sleep, stress, rpe, bodyweight)
        })

        compose.onNodeWithText("Session metrics").performClick()
        compose.onNodeWithText("Save").performClick()

        assertEquals(listOf(null, null, null, null), saved)
        compose.onNodeWithText("Sleep quality").assertDoesNotExist()
    }

    @Test
    fun `the post-session sheet still warns about one unfinished set`() {
        show(incompleteSets = 1)

        compose.onNodeWithText("Session metrics").performClick()

        compose.onNodeWithText("1 incomplete set").assertExists()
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
