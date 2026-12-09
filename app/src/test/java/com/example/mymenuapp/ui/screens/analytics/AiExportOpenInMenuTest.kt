package com.example.mymenuapp.ui.screens.analytics

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.height
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.ui.theme.IronLogTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class AiExportOpenInMenuTest {

    @get:Rule
    val compose = createComposeRule()

    private fun setExportSurface(
        onChatGpt: () -> Unit = {},
        onGemini: () -> Unit = {},
        onExportCsv: () -> Unit = {}
    ) {
        compose.setContent {
            IronLogTheme {
                AiExportScreenContent(
                    uiState = AiExportUiState(
                        today = LocalDate.of(2026, 3, 4),
                        generatedPrompt = "Bench Press 100 kg x 5"
                    ),
                    initialTab = 0,
                    onChatGpt = onChatGpt,
                    onGemini = onGemini,
                    onExportCsv = onExportCsv
                )
            }
        }
    }

    @Test
    fun `surface has copy prompt and open in while brands live in the menu`() {
        var chatGptClicks = 0
        var geminiClicks = 0
        setExportSurface(
            onChatGpt = { chatGptClicks++ },
            onGemini = { geminiClicks++ }
        )

        compose.onNodeWithText("Copy prompt").assertIsDisplayed()
        compose.onNodeWithText("Open in…").assertIsDisplayed()
        compose.onAllNodesWithText("ChatGPT").assertCountEquals(0)
        compose.onAllNodesWithText("Gemini").assertCountEquals(0)

        compose.onNodeWithText("Open in…").performClick()
        compose.onNodeWithText("ChatGPT").assertIsDisplayed().performClick()
        assertEquals(1, chatGptClicks)
        compose.onAllNodesWithText("ChatGPT").assertCountEquals(0)

        compose.onNodeWithText("Open in…").performClick()
        compose.onNodeWithText("Gemini").assertIsDisplayed().performClick()
        assertEquals(1, geminiClicks)
        compose.onAllNodesWithText("Gemini").assertCountEquals(0)
    }

    @Test
    fun `no brand button is placed directly on the export surface`() {
        setExportSurface()

        compose.onAllNodesWithText("ChatGPT").assertCountEquals(0)
        compose.onAllNodesWithText("Gemini").assertCountEquals(0)

        compose.onNodeWithText("Open in…").performClick()
        compose.onNodeWithText("ChatGPT").assertHasClickAction()
        compose.onNodeWithText("Gemini").assertHasClickAction()
    }

    @Test
    fun `the two footer actions sit on one row at one height`() {
        setExportSurface()

        val copy = compose.onNodeWithText("Copy prompt").getUnclippedBoundsInRoot()
        val openIn = compose.onNodeWithText("Open in…").getUnclippedBoundsInRoot()

        // DS-019: the 188 dp footer became one 56 dp row; a 48 dp pill beside it read as a mistake.
        assertEquals(copy.top.value.toDouble(), openIn.top.value.toDouble(), 0.5)
        assertEquals(copy.height.value.toDouble(), openIn.height.value.toDouble(), 0.5)
    }

    @Test
    fun `the csv export sits in the menu, so the footer keeps two actions`() {
        var csvClicks = 0
        setExportSurface(onExportCsv = { csvClicks++ })

        compose.onAllNodesWithText("Export CSV").assertCountEquals(0)

        compose.onNodeWithText("Open in…").performClick()
        compose.onNodeWithText("Export CSV").assertIsDisplayed().performClick()

        assertEquals(1, csvClicks)
    }

    @Test
    fun `short segmented tabs switch between Export and Import`() {
        setExportSurface()

        compose.onNodeWithText("Export").assertIsDisplayed()
        compose.onNodeWithText("Import").assertIsDisplayed().performClick()

        compose.onNodeWithText("Paste & Analyze").assertIsDisplayed()
    }
}
