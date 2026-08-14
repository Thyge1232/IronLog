package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.local.ExerciseDao
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.ui.theme.IronLogTheme
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.persistentSetOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * SWP-01, the whole round in one pair: the last-performance line reaches the sheet where the swap
 * is decided, and only there.
 *
 * PR-12 put the same line behind `ExerciseLibraryScreen`'s `isSwapMode`, a gate no writer could
 * ever set — six green unit tests on the string, and nothing that asked whether the branch could
 * be reached. This renders the real sheet in both modes instead.
 *
 * `lastPerformedAt = null` deliberately: the label is then "Last: 100×5" with no recency, so the
 * assertion cannot start failing because the calendar moved.
 *
 * Existence, not `assertIsDisplayed`: the sheet renders into its own dialog window and Robolectric
 * gives that window no laid-out bounds, so every node in it reads as not displayed — including the
 * exercise name. What the gate decides is whether the Text is emitted at all.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class QuickExercisePickerSheetTest {

    @get:Rule
    val compose = createComposeRule()

    private val bench = ExerciseDao.ExerciseWithMeta(
        exercise = Exercise(
            id = 1L,
            name = "Bench Press",
            primaryMuscles = listOf(MuscleGroup.CHEST)
        ),
        lastWeight = 100.0,
        lastReps = 5,
        lastPerformedAt = null
    )

    private fun show(isSwapMode: Boolean) {
        compose.setContent {
            IronLogTheme {
                QuickExercisePickerSheet(
                    exercises = persistentMapOf(MuscleGroup.CHEST to persistentListOf(bench)),
                    selectedIds = persistentSetOf(),
                    searchQuery = "",
                    onSearchChange = {},
                    onToggle = {},
                    onConfirm = {},
                    onDismiss = {},
                    isSwapMode = isSwapMode
                )
            }
        }
    }

    @Test
    fun `the swap sheet carries last performance on the row`() {
        show(isSwapMode = true)

        compose.onNodeWithText("Bench Press").assertExists()
        compose.onNodeWithText("Last: 100×5").assertExists()
    }

    @Test
    fun `the add sheet shows the same exercise without it`() {
        show(isSwapMode = false)

        compose.onNodeWithText("Bench Press").assertExists()
        compose.onNodeWithText("Last: 100×5").assertDoesNotExist()
    }
}
