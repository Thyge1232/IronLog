package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.ui.theme.IronLogTheme
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class WorkoutSessionEmptyStateTest {

    @get:Rule
    val compose = createComposeRule()

    private val fixedDate = LocalDate.of(2026, 3, 4)

    private fun show(
        isToday: Boolean,
        onAction: (EmptyWorkoutAction) -> Unit = {},
        onGoToToday: () -> Unit = {}
    ) {
        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    WorkoutSessionScreen(
                        pageState = WorkoutPageState.empty(date = fixedDate),
                        activeInputFlow = remember { MutableStateFlow(null) },
                        activeFocusTarget = null,
                        isToday = isToday,
                        today = fixedDate,
                        onCellTap = { _, _, _, _ -> },
                        onEmptyAction = onAction,
                        onLogSet = { _, _ -> },
                        onUpdateSet = { _, _, _, _ -> },
                        onSwap = {},
                        onAddSet = {},
                        onDeleteSet = {},
                        onDeleteExercise = {},
                        onSaveNotes = { _, _ -> },
                        onSetExerciseRestSeconds = { _, _ -> },
                        onReorder = {},
                        onAddExercise = {},
                        setsEditable = false,
                        expandedStates = remember { mutableStateMapOf<String, Boolean>() },
                        onGoToToday = onGoToToday
                    )
                }
            }
        }
    }

    @Test
    fun `empty session keeps one CTA and three text links in the same order`() {
        val actions = mutableListOf<EmptyWorkoutAction>()
        var wentToToday = false
        show(isToday = false, onAction = { actions += it }, onGoToToday = { wentToToday = true })

        val labels = listOf("Add exercise", "Copy from history", "Import template", "Jump to today")
        val tops = labels.map { label ->
            compose.onNodeWithText(label).assertIsDisplayed().fetchSemanticsNode().positionInRoot.y
        }
        assertEquals("links keep the order under the CTA", tops.sorted(), tops)

        labels.forEach { compose.onNodeWithText(it).performClick() }

        assertEquals(3, actions.size)
        assertTrue(actions[0] is EmptyWorkoutAction.BuildScratch)
        assertTrue(actions[1] is EmptyWorkoutAction.CopyHistory)
        assertTrue(actions[2] is EmptyWorkoutAction.ImportTemplate)
        assertTrue("Jump to Today still leaves the date", wentToToday)
    }

    @Test
    fun `empty session today has no Jump to Today link`() {
        show(isToday = true)

        compose.onNodeWithText("Add exercise").assertIsDisplayed()
        compose.onNodeWithText("Jump to today").assertDoesNotExist()
    }

    // DS-009: tom-tilstanden er samme system som en tom dag, og sletning er et eget (destruktivt) link.
    @Test
    fun `delete workout stays a separate destructive action in the empty state`() {
        val actions = mutableListOf<EmptyWorkoutAction>()
        show(isToday = false, onAction = { actions += it })

        compose.onNodeWithText("Delete workout").assertIsDisplayed().performClick()

        assertEquals(1, actions.size)
        assertTrue(actions.single() is EmptyWorkoutAction.DeleteWorkout)
    }
}
