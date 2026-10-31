package com.example.mymenuapp.ui.screens.analytics

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNode
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.ui.theme.IronLogTheme
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

/** R8:LOGIC-010: a sheet with nothing to show and a sheet that stays after copying. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class AiExportFullPromptTest {

    @get:Rule
    val compose = createComposeRule()

    // R8:LOGIC-010
    @Test
    fun `View full prompt is disabled when the period has no prompt`() {
        compose.setContent {
            IronLogTheme {
                AiExportScreenContent(
                    uiState = AiExportUiState(today = LocalDate.of(2026, 3, 4)),
                    initialTab = 0
                )
            }
        }
        compose.waitForIdle()

        compose.onNodeWithText("View full prompt").assertIsNotEnabled()
    }

    // R8:LOGIC-010
    @Test
    fun `copying from the full prompt sheet closes it`() {
        val viewModel = mockk<AiExportViewModel>(relaxed = true)
        every { viewModel.uiState } returns MutableStateFlow(
            AiExportUiState(
                today = LocalDate.of(2026, 3, 4),
                generatedPrompt = "## Bench Press\n100 kg x 5"
            )
        )
        every { viewModel.events } returns emptyFlow<ExportEvent>()

        compose.setContent {
            IronLogTheme {
                AiExportScreen(onBack = {}, viewModel = viewModel)
            }
        }
        compose.waitForIdle()

        compose.onNodeWithText("View full prompt").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Full AI prompt").assertExists()

        compose.onNode(hasText("Copy prompt") and hasAnyAncestor(isDialog())).performClick()
        compose.waitForIdle()

        compose.onAllNodesWithText("Full AI prompt").assertCountEquals(0)
    }
}
