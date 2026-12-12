package com.example.mymenuapp.ui.screens.analytics

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.domain.BodyweightReading
import com.example.mymenuapp.ui.theme.IronLogTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class LogBodyweightSheetTest {

    @get:Rule
    val compose = createComposeRule()

    private val today = LocalDate.of(2026, 10, 20)

    private fun showSheet(
        latestKg: Double? = 82.4,
        existingKg: Double? = null,
        isResolving: Boolean = false,
        date: LocalDate = today,
        onDateChange: (Int) -> Unit = {},
        onSave: (Double) -> Unit = { _ -> }
    ) {
        compose.setContent {
            IronLogTheme {
                LogBodyweightSheet(
                    date = date,
                    today = today,
                    existingKg = existingKg,
                    latestKg = latestKg,
                    isResolving = isResolving,
                    onDateChange = onDateChange,
                    onDismiss = {},
                    onSave = onSave
                )
            }
        }
    }

    @Test
    fun `sheet says not logged today and names the last weigh-in`() {
        showSheet()
        compose.onNodeWithText("Not logged today · last 82.4 kg").assertIsDisplayed()
    }

    @Test
    fun `sheet starts at the last weigh-in when today has none`() {
        showSheet()
        compose.onNodeWithText("82.4").assertIsDisplayed()
        compose.onNodeWithText("80.0").assertDoesNotExist()
    }

    @Test
    fun `sheet starts at the neutral 80 when there is no weigh-in at all`() {
        showSheet(latestKg = null)
        compose.onNodeWithText("80.0").assertIsDisplayed()
    }

    @Test
    fun `a logged day shows its own weigh-in instead of the neutral start`() {
        showSheet(existingKg = 82.4)
        compose.onNodeWithText("82.4").assertIsDisplayed()
        compose.onNodeWithText("Logged 82.4 kg on this day").assertIsDisplayed()
    }

    @Test
    fun `changing a logged weigh-in warns and asks before replacing it`() {
        var saved: Double? = null
        showSheet(existingKg = 82.4) { saved = it }

        compose.onNodeWithContentDescription("Increase bodyweight by 1.0 kg").performClick()

        compose.onNodeWithText("Saving replaces the 82.4 kg weigh-in already logged.")
            .assertIsDisplayed()
        compose.onNodeWithText("Overwrite").performClick()

        assertEquals(83.4, saved ?: 0.0, 0.0001)
    }

    @Test
    fun `next day is disabled on today`() {
        showSheet()
        compose.onNodeWithContentDescription("Next Day").assertIsNotEnabled()
    }

    @Test
    fun `save waits until the logged value is known`() {
        showSheet(isResolving = true)
        compose.onNodeWithText("Save").assertIsNotEnabled()
    }

    @Test
    fun `stepping back asks the view model for the earlier date`() {
        var moved: Int? = null
        showSheet(onDateChange = { moved = it })

        compose.onNodeWithContentDescription("Previous Day").performClick()

        assertEquals(-1, moved)
    }

    @Test
    fun `steppers use a true minus`() {
        showSheet()
        compose.onNodeWithText("−1.0").assertIsDisplayed()
        compose.onNodeWithText("−0.1").assertIsDisplayed()
        compose.onNodeWithText("-1.0").assertDoesNotExist()
    }

    @Test
    fun `save stores the stepped weight from the last weigh-in start`() {
        var saved: Double? = null
        showSheet { saved = it }

        compose.onNodeWithContentDescription("Increase bodyweight by 1.0 kg").performClick()
        compose.onNodeWithText("Save").performClick()

        assertEquals(83.4, saved ?: 0.0, 0.0001)
    }

    @Test
    fun `direct numeric input updates weight and saves`() {
        var saved: Double? = null
        showSheet { saved = it }

        compose.onNodeWithText("82.4").performTextReplacement("85.5")
        compose.onNodeWithText("Save").performClick()

        assertEquals(85.5, saved ?: 0.0, 0.0001)
    }

    @Test
    fun `clicking date label opens date picker dialog`() {
        showSheet()
        compose.onNodeWithText("Today, 20 Oct").performClick()
        compose.onNodeWithText("OK").assertIsDisplayed()
    }

    @Test
    fun `out of range or blank input disables save and shows range error`() {
        showSheet()

        compose.onNodeWithText("82.4").performTextReplacement("10")
        compose.onNodeWithText("Enter a weight between 20 and 300 kg").assertIsDisplayed()
        compose.onNodeWithText("Save").assertIsNotEnabled()

        compose.onNodeWithText("10").performTextReplacement("")
        compose.onNodeWithText("Save").assertIsNotEnabled()
    }

    @Test
    fun `resolving to a day without weigh-in repopulates text instead of staying blank`() {
        var resolving by mutableStateOf(true)
        var currentDate by mutableStateOf(today.minusDays(1))
        compose.setContent {
            IronLogTheme {
                LogBodyweightSheet(
                    date = currentDate,
                    today = today,
                    existingKg = null,
                    latestKg = 82.4,
                    isResolving = resolving,
                    onDateChange = {},
                    onDismiss = {},
                    onSave = {}
                )
            }
        }
        compose.onNodeWithText("Save").assertIsNotEnabled()

        resolving = false
        compose.waitForIdle()

        compose.onNodeWithText("82.4").assertIsDisplayed()
    }

    @Test
    fun `bodyweight sheet renders 7d trend, recent weigh-ins, edit jump, delete, undo, and unlock hint`() {
        var movedDays: Int? = null
        var deletedDate: LocalDate? = null
        var undone = false
        val history = listOf(
            BodyweightReading(today.minusDays(2), 83.0f),
            BodyweightReading(today.minusDays(1), 82.6f),
            BodyweightReading(today, 82.4f)
        )
        compose.setContent {
            IronLogTheme {
                LogBodyweightSheet(
                    date = today,
                    today = today,
                    existingKg = 82.4,
                    latestKg = 82.4,
                    history = history,
                    lastDeleted = BodyweightReading(today.minusDays(3), 83.2f),
                    unlockHint = "Log a weigh-in to unlock ×BW relative strength",
                    onDateChange = { movedDays = it },
                    onDeleteEntry = { deletedDate = it },
                    onUndoDelete = { undone = true },
                    onDismiss = {},
                    onSave = {}
                )
            }
        }

        compose.onNodeWithText("Log a weigh-in to unlock ×BW relative strength").assertIsDisplayed()
        compose.onNodeWithText("Bodyweight · 7d trend").assertIsDisplayed()
        compose.onNodeWithText("Recent weigh-ins").assertIsDisplayed()

        compose.onNodeWithText("Undo").performClick()
        assertTrue(undone)

        compose.onNodeWithContentDescription("Delete weigh-in for Yesterday, 19 Oct").performScrollTo().performClick()
        assertEquals(today.minusDays(1), deletedDate)

        compose.onNodeWithText("Yesterday, 19 Oct").performScrollTo().performClick()
        assertEquals(-1, movedDays)
    }

    private fun assertFits12485WithoutClipping() {
        showSheet(latestKg = 82.4)
        val inputNode = compose.onNodeWithContentDescription("Bodyweight in kilograms")
        inputNode.performTextReplacement("124.85")
        compose.waitForIdle()

        inputNode.assertIsDisplayed()
        val semanticsNode = inputNode.fetchSemanticsNode()
        assertEquals(
            listOf("Bodyweight in kilograms"),
            semanticsNode.config[SemanticsProperties.ContentDescription]
        )
        assertEquals("124.85", semanticsNode.config[SemanticsProperties.InputText].text)
        assertEquals("124.85 kg", semanticsNode.config[SemanticsProperties.EditableText].text)

        val bounds = inputNode.getUnclippedBoundsInRoot()
        val boundsWidthDp = bounds.right - bounds.left
        assertTrue("Input width ($boundsWidthDp) must not be capped at 160.dp", boundsWidthDp > 160.dp)

        val layouts = mutableListOf<TextLayoutResult>()
        semanticsNode.config[SemanticsActions.GetTextLayoutResult].action!!.invoke(layouts)
        val layout = layouts.single()
        assertTrue(
            "124.85 kg must not overflow horizontally (didOverflowWidth=${layout.didOverflowWidth})",
            !layout.didOverflowWidth
        )
        val renderedWidthDp = with(compose.density) {
            (layout.getLineRight(0) - layout.getLineLeft(0)).toDp()
        }
        assertTrue(
            "Input bounds ($boundsWidthDp) must fit rendered text ($renderedWidthDp) without clipping",
            boundsWidthDp >= renderedWidthDp
        )
    }

    @Test
    fun `bodyweight input fits 124_85 without clipping at 1x fontScale`() {
        assertFits12485WithoutClipping()
    }

    @Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 2.0f)
    @Test
    fun `bodyweight input fits 124_85 without clipping at 2x fontScale`() {
        assertFits12485WithoutClipping()
    }

    @Test
    fun `tapping +0_1 stepper clears IME focus and updates 82_4 to 82_5`() {
        showSheet(latestKg = 82.4)
        val inputNode = compose.onNodeWithContentDescription("Bodyweight in kilograms")
        inputNode.performClick()
        compose.waitForIdle()
        inputNode.assertIsFocused()

        compose.onNodeWithContentDescription("Increase bodyweight by 0.1 kg").performClick()
        compose.waitForIdle()

        inputNode.assertIsNotFocused()
        compose.onNodeWithText("82.5").assertIsDisplayed()
    }

    @Test
    fun `mid-string typing preserves cursor position`() {
        showSheet(latestKg = 82.4)
        val inputNode = compose.onNodeWithContentDescription("Bodyweight in kilograms")
        inputNode.performClick()
        compose.waitForIdle()
        inputNode.performSemanticsAction(SemanticsActions.SetSelection) { setSelection ->
            setSelection(2, 2, true)
        }
        inputNode.performTextInput("5")
        compose.waitForIdle()

        val node = inputNode.fetchSemanticsNode()
        assertEquals("825.4", node.config[SemanticsProperties.InputText].text)
        assertEquals("825.4 kg", node.config[SemanticsProperties.EditableText].text)
        assertEquals(TextRange(3), node.config[SemanticsProperties.TextSelectionRange])
    }

    @Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 2.0f)
    @Test
    fun `steppers wrap to 2x2 FlowRow at 2x fontScale with 48dp min height`() {
        showSheet(latestKg = 82.4)
        val minus1 = compose.onNodeWithContentDescription("Decrease bodyweight by 1.0 kg")
        val minus01 = compose.onNodeWithContentDescription("Decrease bodyweight by 0.1 kg")
        val plus01 = compose.onNodeWithContentDescription("Increase bodyweight by 0.1 kg")
        val plus1 = compose.onNodeWithContentDescription("Increase bodyweight by 1.0 kg")

        listOf(minus1, minus01, plus01, plus1).forEach { it.assertHeightIsAtLeast(48.dp) }
        val row1Bottom = minus01.getUnclippedBoundsInRoot().bottom
        val row2Top = plus01.getUnclippedBoundsInRoot().top
        assertTrue("Steppers must wrap to 2x2 at 2x fontScale (row2Top=$row2Top, row1Bottom=$row1Bottom)", row2Top >= row1Bottom)
    }

    @Test
    fun `trend chart exposes ProgressBarRangeInfo, stateDescription, and SetProgress scrubbing`() {
        val history = listOf(
            BodyweightReading(today.minusDays(2), 83.0f),
            BodyweightReading(today.minusDays(1), 82.6f),
            BodyweightReading(today, 82.4f)
        )
        compose.setContent {
            IronLogTheme {
                LogBodyweightSheet(
                    date = today,
                    today = today,
                    existingKg = 82.4,
                    latestKg = 82.4,
                    history = history,
                    onDismiss = {},
                    onSave = {}
                )
            }
        }

        compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
            .assertCountEquals(1)

        val chart = compose.onNodeWithContentDescription("Bodyweight 7-day trend chart with 3 weigh-ins")
        chart.assertIsDisplayed()
        val initialNode = chart.fetchSemanticsNode()
        assertEquals(
            ProgressBarRangeInfo(current = 2f, range = 0f..2f, steps = 1),
            initialNode.config[SemanticsProperties.ProgressBarRangeInfo]
        )
        val initialState = initialNode.config[SemanticsProperties.StateDescription]
        assertTrue("Initial stateDescription must contain date and weight: $initialState", initialState.contains("20 Oct") && initialState.contains("82.4 kg"))

        chart.performSemanticsAction(SemanticsActions.SetProgress) { setProgress ->
            setProgress(0f)
        }
        compose.waitForIdle()

        val updatedNode = chart.fetchSemanticsNode()
        assertEquals(
            ProgressBarRangeInfo(current = 0f, range = 0f..2f, steps = 1),
            updatedNode.config[SemanticsProperties.ProgressBarRangeInfo]
        )
        val updatedState = updatedNode.config[SemanticsProperties.StateDescription]
        assertTrue("Updated stateDescription must reflect selected point: $updatedState", updatedState.contains("18 Oct") && updatedState.contains("83.0 kg"))
        compose.onNodeWithText("18 Oct · 83.0\u00A0kg").assertIsDisplayed()
    }
}
