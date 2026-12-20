package com.example.ironlog.ui.screens.training.log

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.ironlog.ui.theme.IronLogTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

// The row's marker, the fixed note height, and the selected tile's border.
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class PostWorkoutSurveySheetTest {

    @get:Rule
    val compose = createComposeRule()

    private fun show() {
        compose.setContent {
            IronLogTheme {
                PostWorkoutSurveyDialog(onDismiss = {}, onSubmit = { _, _, _, _ -> })
            }
        }
    }

    // 6–10 must not be readable as reps.
    @Test
    fun `the effort row names the RPE span`() {
        show()

        compose.onNodeWithText("Effort (RPE 6–10)").assertExists()
        compose.onNodeWithText("Session effort").assertDoesNotExist()
    }

    // The sheet is post-session only, so unfinished sets are confirmed before it opens.
    @Test
    fun `the post-session sheet has no unfinished-set warning`() {
        show()

        compose.onAllNodesWithText("1 incomplete set").assertCountEquals(0)
        compose.onAllNodesWithText(
            "Unfinished sets stay in the log but don't count toward this workout's totals."
        ).assertCountEquals(0)
    }

    // "Maximal" is the only label at 10; the selected tile does not shift anything.
    @Test
    fun `selecting ten adds no note and does not move the row below`() {
        show()
        val before = compose.onNodeWithText("Bodyweight (kg)").getUnclippedBoundsInRoot()

        compose.onNodeWithText("10").performClick()
        compose.onAllNodesWithText("Max effort").assertCountEquals(0)
        compose.onNodeWithText("Maximal").assertExists()
        val selected = compose.onNodeWithText("Bodyweight (kg)").getUnclippedBoundsInRoot()

        compose.onNodeWithText("10").performClick()
        val deselected = compose.onNodeWithText("Bodyweight (kg)").getUnclippedBoundsInRoot()

        assertEquals(before.top.value, selected.top.value, 0.5f)
        assertEquals(before.top.value, deselected.top.value, 0.5f)
    }

    // An untouched sheet closes directly; only changed answers ask about discarding.
    @Test
    fun `closing an untouched sheet dismisses without asking`() {
        var dismissed = 0
        compose.setContent {
            IronLogTheme {
                PostWorkoutSurveyDialog(onDismiss = { dismissed++ }, onSubmit = { _, _, _, _ -> })
            }
        }

        compose.onNodeWithContentDescription("Close session metrics").performClick()

        assertEquals(1, dismissed)
        compose.onAllNodesWithText("Discard metrics?").assertCountEquals(0)
    }

    @Test
    fun `closing a changed sheet asks before discarding`() {
        var dismissed = 0
        compose.setContent {
            IronLogTheme {
                PostWorkoutSurveyDialog(onDismiss = { dismissed++ }, onSubmit = { _, _, _, _ -> })
            }
        }

        compose.onNodeWithText("10").performClick()
        compose.onNodeWithContentDescription("Close session metrics").performClick()

        assertEquals(0, dismissed)
        compose.onNodeWithText("Discard metrics?").assertExists()
    }

    // Saved answers are prefilled and can be removed again.
    @Test
    fun `a prefilled sheet shows the saved answer and can clear it`() {
        compose.setContent {
            IronLogTheme {
                PostWorkoutSurveyDialog(
                    onDismiss = {},
                    onSubmit = { _, _, _, _ -> },
                    initial = SurveyAnswers(rpe = 10f)
                )
            }
        }

        compose.onNodeWithText("10").assertIsSelected()
        compose.onNodeWithText("10").performClick()
        compose.onNodeWithText("10").assertIsNotSelected()
    }

    // The sheet closes only on confirmed save; an error keeps the answers.
    @Test
    fun `a failed save shows the error and keeps the answers`() {
        var saveState by mutableStateOf(SurveySaveState.IDLE)
        compose.setContent {
            IronLogTheme {
                PostWorkoutSurveyDialog(
                    onDismiss = {},
                    onSubmit = { _, _, _, _ -> saveState = SurveySaveState.FAILED },
                    saveState = saveState
                )
            }
        }

        compose.onNodeWithText("10").performClick()
        compose.onNodeWithText("Save").performClick()

        compose.onNodeWithText("Couldn't save. Your answers are kept — try again.").assertExists()
        compose.onNodeWithText("10").assertIsSelected()
        compose.onNodeWithText("Bodyweight (kg)").assertExists()
    }

    // The selected tile gets SelectedOutline, not the container fill (`secondaryContainer`).
    @Test
    fun `the selected cell border is the selected outline`() {
        var border: BorderStroke? = null
        var primary: Color? = null
        var container: Color? = null
        compose.setContent {
            IronLogTheme {
                border = segmentCellBorder(isSelected = true)
                primary = MaterialTheme.colorScheme.primary
                container = MaterialTheme.colorScheme.secondaryContainer
            }
        }

        val stroke = requireNotNull(border)
        val brush = requireNotNull(stroke.brush as? SolidColor)
        assertEquals(1.dp, stroke.width)
        assertEquals(primary, brush.value)
        assertNotEquals(container, brush.value)
    }

    // Clean high-end labels without arrows.
    @Test
    fun `scale end labels omit arrows`() {
        show()

        compose.onNodeWithText("Poor").assertExists()
        compose.onNodeWithText("Good").assertExists()
        compose.onNodeWithText("Low stress").assertExists()
        compose.onNodeWithText("High stress").assertExists()
        compose.onNodeWithText("Light").assertExists()
        compose.onNodeWithText("Maximal").assertExists()
        compose.onAllNodesWithText("↑", substring = true).assertCountEquals(0)
    }

    // An empty Bodyweight field does not steal focus when the sheet opens.
    @Test
    fun `bodyweight field is not focused when empty sheet opens`() {
        show()
        compose.onNode(hasSetTextAction()).assertIsNotFocused()
    }

    // Effort renames 6 to <=6 while preserving 5 options and submitting 6f.
    @Test
    fun `effort scale renames six to less-or-equal six and submits six`() {
        var submittedRpe: Float? = null
        compose.setContent {
            IronLogTheme {
                PostWorkoutSurveyDialog(
                    onDismiss = {},
                    onSubmit = { _, _, rpe, _ -> submittedRpe = rpe }
                )
            }
        }

        compose.onNodeWithText("≤6").assertExists()
        compose.onAllNodesWithText("6").assertCountEquals(0)
        compose.onNodeWithText("≤6").performClick()
        compose.onNodeWithText("≤6").assertIsSelected()
        compose.onNodeWithText("Save").performClick()
        assertEquals(6f, submittedRpe!!, 0.001f)
    }

    // The latest bodyweight chip fills the field in one tap and +-0.1 chips adjust it.
    @Test
    fun `last bodyweight suggestion chip fills bodyweight and steps by zero point one`() {
        var submittedBw: Double? = null
        compose.setContent {
            IronLogTheme {
                PostWorkoutSurveyDialog(
                    onDismiss = {},
                    onSubmit = { _, _, _, bw -> submittedBw = bw },
                    lastBodyweightKg = 82.4
                )
            }
        }

        compose.onNodeWithText("Save").assertIsNotEnabled()
        compose.onNodeWithText("82.4 kg").performClick()
        compose.onNodeWithText("Save").assertIsEnabled()
        compose.onNodeWithText("+0.1").performClick()
        compose.onNodeWithText("Save").performClick()
        assertEquals(82.5, submittedBw!!, 0.001)
    }

    // Save is disabled until at least one answer is selected.
    @Test
    fun `save is disabled when untouched and enabled when an option is selected`() {
        show()
        compose.onNodeWithText("Save").assertIsNotEnabled()

        compose.onNodeWithText("10").performClick()
        compose.onNodeWithText("Save").assertIsEnabled()

        compose.onNodeWithText("10").performClick()
        compose.onNodeWithText("Save").assertIsNotEnabled()
    }
}
