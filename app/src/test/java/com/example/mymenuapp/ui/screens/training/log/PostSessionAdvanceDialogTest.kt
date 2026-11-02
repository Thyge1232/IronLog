package com.example.mymenuapp.ui.screens.training.log

import android.app.Application
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.domain.AnalyticsCalculator
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.ui.screens.training.program.create.advanceLabel
import com.example.mymenuapp.ui.theme.IronLogTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", application = Application::class)
class PostSessionAdvanceDialogTest {

    @get:Rule
    val compose = createComposeRule()

    private val weekOne = ProgramPeriodization(
        programId = 1L,
        programName = "A1",
        blockType = BlockType.ACCUMULATION,
        weekInBlock = 1,
        currentWeek = 1,
        progressionScheme = "RPE-based"
    )

    private val summary = AnalyticsCalculator.SessionSummary(
        durationMinutes = 57,
        totalTonnage = 7_243.0,
        rpeCompliancePercent = 83,
        prsBroken = 0,
        topLiftName = "Lat Pulldown",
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

    @Test
    fun `report advance button opens the shared dialog with the builder label`() {
        var advances = 0
        compose.setContent {
            IronLogTheme {
                PostSessionFlashScreen(
                    summary = summary,
                    isToday = true,
                    activePeriodization = weekOne,
                    weekSessionsDone = 2,
                    weekSessionsTotal = 2,
                    onAdvanceWeek = { advances++ },
                    onExport = {},
                    onNavigateToBackup = {},
                    onSaveMetrics = { _, _, _, _ -> },
                    onDone = {}
                )
            }
        }

        compose.onNodeWithText(advanceLabel(weekOne)).performSemanticsAction(SemanticsActions.OnClick)

        compose.onNodeWithText("${advanceLabel(weekOne)}?").assertExists()
        compose.onNodeWithText("Block sync lifts: top set RPE 7 → 7.5", substring = true).assertExists()
        compose.onNodeWithText("Advance").performSemanticsAction(SemanticsActions.OnClick)

        assertEquals("bekræftelsen skal kalde onAdvanceWeek præcis én gang", 1, advances)
    }

    /** R7:UX-005/R8:A11Y-005: "Advance week early" åbner samme bekræftelsesdialog før ugens sidste pas. */
    @Test
    fun `advance week early button opens advance dialog when not last session in week`() {
        var advances = 0
        compose.setContent {
            IronLogTheme {
                PostSessionFlashScreen(
                    summary = summary,
                    isToday = true,
                    activePeriodization = weekOne,
                    weekSessionsDone = 1,
                    weekSessionsTotal = 3,
                    onAdvanceWeek = { advances++ },
                    onExport = {},
                    onNavigateToBackup = {},
                    onSaveMetrics = { _, _, _, _ -> },
                    onDone = {}
                )
            }
        }

        // UX-016: the block line and the session chip name the same unit, "week".
        compose.onNodeWithText("Accumulation · week 1 of 4", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Session 1 of 3 this week", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Advance week early").performSemanticsAction(SemanticsActions.OnClick)

        compose.onNodeWithText("${advanceLabel(weekOne)}?").assertExists()
        compose.onNodeWithText("Block sync lifts: top set RPE 7 → 7.5", substring = true).assertExists()
        compose.onNodeWithText("Advance").performSemanticsAction(SemanticsActions.OnClick)

        assertEquals("bekræftelsen skal kalde onAdvanceWeek ved tidligt ugeskifte", 1, advances)
    }
}
