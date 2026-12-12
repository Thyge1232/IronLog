package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.ui.theme.IronLogTheme
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class SetRowStateSemanticsTest {

    @get:Rule
    val compose = createComposeRule()

    private fun render(
        completed: Boolean,
        isReadOnly: Boolean = false,
        onDelete: () -> Unit = {},
        onLockedRowTap: (() -> Unit)? = null,
        onToggle: (Boolean) -> Unit
    ) {
        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    Column {
                        UnifiedSetRow(
                            set = SetInput(
                                id = 1L,
                                plannedExerciseId = 1L,
                                setNumber = 1,
                                weight = 100.0,
                                reps = 5,
                                rpe = 8.0f,
                                isCompleted = completed,
                                volume = if (completed) 500.0 else 0.0,
                                estimated1RM = if (completed) 116.0 else 0.0
                            ),
                            activeInputFlow = MutableStateFlow<ActiveInputTarget?>(null),
                            onToggleCompleted = onToggle,
                            onUpdateSet = { _, _, _ -> },
                            onCellTap = { _, _ -> },
                            onDelete = onDelete,
                            isReadOnly = isReadOnly,
                            onLockedRowTap = onLockedRowTap
                        )
                    }
                }
            }
        }
    }

    @Test
    fun `gennemfoert saet forbliver klikbart med Logged-status`() {
        var toggled: Boolean? = null
        render(completed = true) { toggled = it }
        compose.onNodeWithContentDescription("Unlog set 1, 100 kg, 5 reps, RPE 8")
            .assertIsDisplayed()
            .assert(hasClickAction())
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Logged"))
            .performClick()
        compose.runOnIdle { assertEquals(false, toggled) }
    }

    @Test
    fun `ulogget saet har Not logged-status`() {
        render(completed = false) {}
        compose.onNodeWithContentDescription("Log set 1, 100 kg, 5 reps, RPE 8")
            .assertIsDisplayed()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Not logged"))
    }

    @Test
    fun `single tap paa saetnummer aabner ikke slet-popover men long-press goer`() {
        var deleted = 0
        render(completed = false, isReadOnly = false, onDelete = { deleted++ }) {}
        compose.onNodeWithText("1", useUnmergedTree = true).performClick()
        compose.onAllNodesWithText("Remove set 1").assertCountEquals(0)

        compose.onNodeWithText("1", useUnmergedTree = true).performTouchInput { longClick() }
        compose.onNodeWithText("Remove set 1").assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(1, deleted) }
    }

    @Test
    fun `custom accessibility action fjerner saet naar redigerbar`() {
        var deleted = 0
        render(completed = false, isReadOnly = false, onDelete = { deleted++ }) {}
        val action = compose.onNode(
            SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions) and
                androidx.compose.ui.test.hasText("1")
        )
            .fetchSemanticsNode()
            .config[SemanticsActions.CustomActions]
            .first { it.label == "Remove set 1" }
        compose.runOnIdle { action.action() }
        compose.runOnIdle { assertEquals(1, deleted) }
    }

    @Test
    fun `laast raekke har én klikbar Unlock workout to edit knude`() {
        var lockedTaps = 0
        render(
            completed = true,
            isReadOnly = true,
            onLockedRowTap = { lockedTaps++ }
        ) {}
        compose.onAllNodesWithContentDescription("Set 1: 100 kg x 5 @ 8").assertCountEquals(1)
        compose.onNodeWithContentDescription("Set 1: 100 kg x 5 @ 8")
            .assert(hasClickAction())
            .performClick()
        compose.runOnIdle { assertEquals(1, lockedTaps) }
    }

    @Test
    fun `tap paa saetnummer aabner ikke slet-popover naar readOnly`() {
        var deleted = 0
        render(completed = true, isReadOnly = true, onDelete = { deleted++ }) {}
        compose.onNodeWithText("1", useUnmergedTree = true).performClick()
        compose.onAllNodesWithText("Remove set 1").assertCountEquals(0)
        assertEquals(0, deleted)
    }
}
