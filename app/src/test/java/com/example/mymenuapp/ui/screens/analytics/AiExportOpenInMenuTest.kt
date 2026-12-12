package com.example.mymenuapp.ui.screens.analytics

import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.height
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.domain.ai.ExportConfig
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

    private val today = LocalDate.of(2026, 3, 4)

    private fun setExportSurface(
        dateRange: Pair<LocalDate, LocalDate>? = today.minusWeeks(4) to today,
        onSharePrompt: () -> Unit = {},
        onChatGpt: () -> Unit = {},
        onGemini: () -> Unit = {},
        onCopyPrompt: () -> Unit = {},
        onExportCsv: () -> Unit = {}
    ) {
        compose.setContent {
            IronLogTheme {
                AiExportScreenContent(
                    uiState = AiExportUiState(
                        today = today,
                        config = ExportConfig(dateRange = dateRange),
                        generatedPrompt = "Bench Press 100 kg x 5"
                    ),
                    initialTab = 0,
                    onSharePrompt = onSharePrompt,
                    onChatGpt = onChatGpt,
                    onGemini = onGemini,
                    onCopyPrompt = onCopyPrompt,
                    onExportCsv = onExportCsv
                )
            }
        }
    }

    @Test
    fun `export footer exposes Share prompt primary CTA and ChatGPT Gemini Copy quick chips`() {
        var shareClicks = 0
        var chatGptClicks = 0
        var geminiClicks = 0
        var copyClicks = 0
        setExportSurface(
            onSharePrompt = { shareClicks++ },
            onChatGpt = { chatGptClicks++ },
            onGemini = { geminiClicks++ },
            onCopyPrompt = { copyClicks++ }
        )

        compose.onNodeWithText("Share prompt…").assertIsDisplayed().performClick()
        assertEquals(1, shareClicks)

        compose.onNodeWithText("ChatGPT").assertIsDisplayed().assertHasClickAction().performClick()
        assertEquals(1, chatGptClicks)

        compose.onNodeWithText("Gemini").assertIsDisplayed().assertHasClickAction().performClick()
        assertEquals(1, geminiClicks)

        compose.onNodeWithText("Copy").assertIsDisplayed().assertHasClickAction().performClick()
        assertEquals(1, copyClicks)
    }

    @Test
    fun `quick export chips sit on one row at uniform height`() {
        setExportSurface()

        val chatGpt = compose.onNodeWithText("ChatGPT").getUnclippedBoundsInRoot()
        val gemini = compose.onNodeWithText("Gemini").getUnclippedBoundsInRoot()
        val copy = compose.onNodeWithText("Copy").getUnclippedBoundsInRoot()

        assertEquals(chatGpt.top.value.toDouble(), gemini.top.value.toDouble(), 0.5)
        assertEquals(chatGpt.top.value.toDouble(), copy.top.value.toDouble(), 0.5)
        assertEquals(chatGpt.height.value.toDouble(), copy.height.value.toDouble(), 0.5)
    }

    @Test
    fun `raw data export csv lives at the bottom of the export list`() {
        var csvClicks = 0
        setExportSurface(onExportCsv = { csvClicks++ })

        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Raw data export"))
        compose.onNodeWithText("Raw data export").assertIsDisplayed()
        compose.onNodeWithText("Export workout log (.csv)").assertIsDisplayed().performClick()

        assertEquals(1, csvClicks)
    }

    @Test
    fun `PeriodChips highlights Custom when a custom date range is active`() {
        setExportSurface(dateRange = today.minusDays(10) to today.minusDays(1))

        compose.onNodeWithText("Custom").assertIsSelected()
    }

    @Test
    fun `short segmented tabs switch between Export and Import`() {
        setExportSurface()

        compose.onNodeWithText("Export").assertIsDisplayed()
        compose.onNodeWithText("Import").assertIsDisplayed().performClick()

        compose.onNodeWithText("Paste & analyze").assertIsDisplayed()
    }
}
