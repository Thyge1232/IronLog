package com.example.mymenuapp.ui.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.TextRange
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.composables.icons.lucide.CircleHelp
import com.composables.icons.lucide.Lucide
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
class IronLogDialogsTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `text input dialog selects initial text disables Save until changed and trims on Done`() {
        var confirmed: String? = null
        compose.setContent {
            IronLogTheme {
                IronLogTextInputDialog(
                    title = "Rename day",
                    initialValue = "Upper A",
                    label = "Day name",
                    onConfirm = { confirmed = it },
                    onDismiss = {}
                )
            }
        }
        compose.waitForIdle()

        val inputNode = compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.EditableText))
        val selection = inputNode.fetchSemanticsNode().config[SemanticsProperties.TextSelectionRange]
        assertEquals(TextRange(0, "Upper A".length), selection)

        compose.onNodeWithText("Save").assertIsNotEnabled()

        inputNode.performTextReplacement("   ")
        compose.waitForIdle()
        compose.onNodeWithText("Save").assertIsNotEnabled()

        inputNode.performTextReplacement("  Upper A ")
        compose.waitForIdle()
        compose.onNodeWithText("Save").assertIsNotEnabled()

        inputNode.performTextReplacement("  Push Day  ")
        compose.waitForIdle()
        compose.onNodeWithText("Save").assertIsEnabled()

        inputNode.performImeAction()
        compose.waitForIdle()
        assertEquals("Push Day", confirmed)
    }

    @Test
    fun `info dialog renders heading semantics and dismisses on Got it`() {
        var dismissed = false
        compose.setContent {
            IronLogTheme {
                IronLogInfoDialog(
                    title = "Volume target calculation",
                    body = "Targets scale weekly baselines.",
                    icon = Lucide.CircleHelp,
                    onDismiss = { dismissed = true }
                )
            }
        }
        compose.waitForIdle()

        compose.onNodeWithText("Volume target calculation")
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        compose.onNodeWithText("Targets scale weekly baselines.").assertExists()
        compose.onNodeWithText("Got it").performClick()
        assertTrue(dismissed)
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Test
    fun `date picker dialog renders English labels and confirms selected UTC LocalDate`() {
        val initial = LocalDate.of(2026, 5, 10)
        var picked: LocalDate? = null
        compose.setContent {
            IronLogTheme {
                IronLogDatePickerDialog(
                    initialDate = initial,
                    confirmLabel = "Jump",
                    onConfirm = { picked = it },
                    onDismiss = {}
                )
            }
        }
        compose.waitForIdle()

        compose.onAllNodesWithText("Jump")[0].performClick()
        compose.waitForIdle()
        assertEquals(initial, picked)
    }
}
