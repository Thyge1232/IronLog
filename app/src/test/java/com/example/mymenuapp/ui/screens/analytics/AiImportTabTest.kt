package com.example.mymenuapp.ui.screens.analytics

import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.domain.ai.ValidatedAiAction
import com.example.mymenuapp.domain.ai.ValidatedAiPatch
import com.example.mymenuapp.ui.theme.IronLogTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class AiImportTabTest {

    @get:Rule
    val compose = createComposeRule()

    private val today = LocalDate.of(2026, 10, 27)

    private fun setImport(state: AiExportUiState) {
        compose.setContent {
            IronLogTheme {
                AiExportScreenContent(
                    uiState = state,
                    initialTab = 1,
                    onBack = {},
                    onImportTextChanged = {},
                    onParseClick = {},
                    onToggleAction = {},
                    onApplyActions = {}
                )
            }
        }
    }

    private val patch = ValidatedAiPatch(
        summary = "Deload bench and add a set of rows",
        actions = listOf(
            ValidatedAiAction.AdjustTarget(
                id = "action_0",
                exerciseId = 1L,
                exerciseName = "Bench Press",
                currentTargetWeight = 125.0,
                newTargetWeight = 122.5,
                currentTargetReps = 3,
                newTargetReps = 3,
                currentTargetRpe = 9f,
                newTargetRpe = 8.5f,
                reason = "Deload"
            ),
            ValidatedAiAction.AdjustSets(
                id = "action_1",
                slotId = 10L,
                dayId = 1L,
                dayName = "Upper 1",
                exerciseId = 2L,
                exerciseName = "Barbell Row",
                currentSets = 3,
                newSets = 4,
                reason = "More volume"
            )
        )
    )

    @Test
    fun `an empty prompt keeps analyze disabled and hides the format behind a toggle`() {
        setImport(AiExportUiState(today = today))

        compose.onNodeWithText("Analyze").assertIsDisplayed().assertIsNotEnabled()
        compose.onNodeWithText("Paste the whole reply from the AI. IronLog finds the changes.")
            .assertIsDisplayed()
        // A pasted reply is prose, not JSON; the raw example is a developer aid, not an instruction.
        compose.onAllNodesWithText("Deload bench", substring = true).assertCountEquals(0)

        compose.onNodeWithText("Show format").performClick()
        compose.onNodeWithText("Deload bench", substring = true).assertIsDisplayed()
    }

    @Test
    fun `a pasted reply without actions keeps analyze disabled`() {
        setImport(AiExportUiState(today = today, importedRawText = "No JSON here"))

        compose.onNodeWithText("Analyze").assertIsNotEnabled()
    }

    @Test
    fun `a pasted reply with an actions list enables analyze`() {
        setImport(
            AiExportUiState(
                today = today,
                importedRawText = "{\"summary\":\"Deload bench\",\"actions\":[]}"
            )
        )

        compose.onNodeWithText("Analyze").assertIsEnabled()
    }

    @Test
    fun `the apply action states the selection before it is pressed`() {
        setImport(
            AiExportUiState(
                today = today,
                importedRawText = "{\"summary\":\"Deload bench\",\"actions\":[]}",
                parsedPatch = patch,
                selectedActionIds = setOf("action_0")
            )
        )

        compose.onNodeWithText("1 of 2 adjustments selected").assertExists()
        compose.onNodeWithText("Apply Selected (1)").assertExists().assertIsEnabled()
        compose.onNodeWithText(ImportingStatusLabel).assertDoesNotExist()
        compose.onNodeWithText("Weight · −2.5 kg").assertExists()
        compose.onNodeWithText("Before 125 kg → After 122.5 kg").assertExists()
    }

    @Test
    fun `analyze is disabled while an analysis is running`() {
        setImport(
            AiExportUiState(
                today = today,
                importedRawText = "{\"summary\":\"Deload bench\",\"actions\":[]}",
                isAnalyzing = true
            )
        )

        compose.onNodeWithText("Analyze").assertIsNotEnabled()
    }

    @Test
    fun `apply is disabled while an import is running`() {
        setImport(
            AiExportUiState(
                today = today,
                importedRawText = "{\"summary\":\"Deload bench\",\"actions\":[]}",
                parsedPatch = patch,
                selectedActionIds = setOf("action_0"),
                isImporting = true
            )
        )

        compose.onNodeWithText("Apply Selected (1)").assertIsNotEnabled()
        // Importen skal stadig kunne ses: labelen slukkes ikke for at vise at den koerer.
        compose.onNodeWithText(ImportingStatusLabel).assertExists()
    }

    @Test
    fun `the pasted field collapses once a patch is parsed`() {
        setImport(
            AiExportUiState(
                today = today,
                importedRawText = "{\"summary\":\"Deload bench\",\"actions\":[]}",
                parsedPatch = patch,
                selectedActionIds = setOf("action_0")
            )
        )

        val height = compose.onNode(hasSetTextAction()).getUnclippedBoundsInRoot().height
        assertTrue("the collapsed field is ${height.value}dp tall, expected at most 72dp", height <= 72.dp)
    }

    @Test
    fun `the pasted field is tall while there is no patch to read`() {
        setImport(AiExportUiState(today = today))

        compose.onNode(hasSetTextAction()).assertHeightIsAtLeast(120.dp)
    }
}
