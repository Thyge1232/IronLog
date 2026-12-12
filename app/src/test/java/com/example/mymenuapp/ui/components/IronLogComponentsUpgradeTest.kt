package com.example.mymenuapp.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.ui.theme.IronLogTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class IronLogComponentsUpgradeTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `rest duration menu supports quick adjust presets and custom stepper`() {
        var selected = 90
        val quickDeltas = mutableListOf<Int>()
        compose.setContent {
            IronLogTheme {
                Box(Modifier.fillMaxSize()) {
                    IronLogRestDurationMenu(
                        expanded = true,
                        onDismissRequest = {},
                        selectedSeconds = selected,
                        onSelect = { selected = it },
                        showQuickAdjust = true,
                        onQuickAdjust = { quickDeltas += it }
                    )
                }
            }
        }
        compose.waitForIdle()

        compose.onAllNodesWithText("-15s")[0].performClick()
        compose.onAllNodesWithText("+15s")[0].performClick()
        assertEquals(listOf(-15, 15), quickDeltas)

        compose.onAllNodesWithText("Custom")[0].performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Increase custom rest").performClick()
        compose.onAllNodesWithText("Set")[0].performClick()
        compose.waitForIdle()
        assertEquals(105, selected)
    }

    @Test
    fun `snackbar slot overload triggers action without ghost border wrapper`() {
        var result: SnackbarResult? = null
        compose.setContent {
            IronLogTheme(darkTheme = true) {
                val hostState = SnackbarHostState()
                LaunchedEffect(Unit) {
                    result = hostState.showSnackbar(
                        message = "Exercise deleted",
                        actionLabel = "Undo",
                        withDismissAction = true,
                        duration = SnackbarDuration.Indefinite
                    )
                }
                IronLogSnackbarHost(hostState = hostState)
            }
        }
        compose.waitForIdle()

        compose.onNodeWithText("Exercise deleted").assertExists()
        compose.onNodeWithContentDescription("Dismiss").assertExists()
        compose.onNodeWithText("Undo").performClick()
        compose.waitForIdle()
        assertEquals(SnackbarResult.ActionPerformed, result)
    }

    @Test
    fun `grouped card item and selectable rows expose RadioButton and Checkbox roles`() {
        compose.setContent {
            IronLogTheme {
                Column {
                    GroupedCardItem(index = 0, count = 2) {
                        IronLogSelectableRow(
                            selected = true,
                            onClick = {},
                            role = Role.RadioButton
                        ) { Text("Single option") }
                    }
                    GroupedCardItem(index = 1, count = 2) {
                        IronLogSelectableRow(
                            selected = false,
                            onClick = {},
                            role = Role.Checkbox
                        ) { Text("Multi option") }
                    }
                }
            }
        }
        compose.waitForIdle()

        compose.onNodeWithText("Single option")
            .assertIsSelected()
            .assertHeightIsAtLeast(56.dp)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
        compose.onNodeWithText("Multi option")
            .assertIsNotSelected()
            .assertHeightIsAtLeast(56.dp)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox))
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Test
    fun `bottom sheet confirmValueChange guards dismiss`() {
        var dismissed = false
        val seenTargets = mutableListOf<SheetValue>()
        compose.setContent {
            IronLogTheme {
                IronLogBottomSheet(
                    onDismissRequest = { dismissed = true },
                    confirmValueChange = { target ->
                        seenTargets += target
                        false
                    }
                ) {
                    Text("Dirty content")
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("Dirty content").assertExists()
        assertFalse(dismissed)
    }
}
