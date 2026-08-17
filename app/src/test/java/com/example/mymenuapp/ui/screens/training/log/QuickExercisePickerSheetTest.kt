package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.local.ExerciseDao
import com.example.mymenuapp.data.models.EquipmentType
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
 * SWP-01 brought the last-performance line to the sheet where exercises are actually chosen.
 * E5 (2026-08-17) then dropped the mode gate: the line shows in both swap and add.
 *
 * The pair below is kept as a pair on purpose. It no longer contrasts "with" against "without" —
 * it asserts the same thing twice, once per mode, so a gate reintroduced by accident fails a test
 * instead of passing silently.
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
 *
 * MB-01's four tests share the file because they render the same row through the same sheet.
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

    private fun machine(brand: String?) = ExerciseDao.ExerciseWithMeta(
        exercise = Exercise(
            id = 2L,
            name = "Chest Press",
            primaryMuscles = listOf(MuscleGroup.CHEST),
            equipment = EquipmentType.MACHINE,
            brand = brand
        ),
        lastWeight = null,
        lastReps = null,
        lastPerformedAt = null
    )

    private fun show(isSwapMode: Boolean, exercise: ExerciseDao.ExerciseWithMeta = bench) {
        compose.setContent {
            IronLogTheme {
                QuickExercisePickerSheet(
                    exercises = persistentMapOf(MuscleGroup.CHEST to persistentListOf(exercise)),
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

    /**
     * E5 reversed E1: the line now appears in add mode too.
     *
     * The assertion is inverted rather than deleted, and that is the point — it used to prove the
     * gate was there, and it now proves the gate is gone. A deleted test would have left nothing
     * asserting either way, and the next round would not know the mode had ever mattered.
     */
    @Test
    fun `the add sheet carries it too`() {
        show(isSwapMode = false)

        compose.onNodeWithText("Bench Press").assertExists()
        compose.onNodeWithText("Last: 100×5").assertExists()
    }

    /**
     * MB-01. The brand replaces "Machine" rather than stacking under it — three lines, not four, on
     * the rows that were tallest.
     *
     * Matched as name-and-line on the merged row node rather than by the bare word: the equipment
     * filter chip above the list spells "Machine" too, and `onNodeWithText` demands exactly one
     * node. On the bare word the unbranded case below would have been satisfied by the chip alone —
     * green precisely when the row renders nothing.
     */
    @Test
    fun `a branded machine names the brand instead of the word Machine`() {
        show(isSwapMode = true, exercise = machine(brand = "Hammer Strength"))

        compose.onNode(hasText("Chest Press") and hasText("Hammer Strength")).assertExists()
        compose.onNode(hasText("Chest Press") and hasText("Machine")).assertDoesNotExist()
    }

    /** No brand, no substitute: the word carries the only equipment information left. */
    @Test
    fun `an unbranded machine still says Machine`() {
        show(isSwapMode = true, exercise = machine(brand = null))

        compose.onNode(hasText("Chest Press") and hasText("Machine")).assertExists()
    }

    /**
     * Blank is not a brand. The gate reads `isNullOrBlank`, and on `!= null` alone an empty column
     * would remove the word and put nothing in its place — a row with no equipment line at all.
     */
    @Test
    fun `a machine with a blank brand still says Machine`() {
        show(isSwapMode = true, exercise = machine(brand = ""))

        compose.onNode(hasText("Chest Press") and hasText("Machine")).assertExists()
    }

    /**
     * The rule is MACHINE-only. A barbell's brand is a preference, not an identity, so "Barbell"
     * still says something the brand does not — both lines stay. Without this, the change could
     * silently generalise to every equipment type.
     */
    @Test
    fun `a branded barbell keeps both lines`() {
        val barbell = ExerciseDao.ExerciseWithMeta(
            exercise = Exercise(
                id = 3L,
                name = "Squat",
                primaryMuscles = listOf(MuscleGroup.CHEST),
                equipment = EquipmentType.BARBELL,
                brand = "Eleiko"
            ),
            lastWeight = null,
            lastReps = null,
            lastPerformedAt = null
        )
        show(isSwapMode = true, exercise = barbell)

        compose.onNode(hasText("Squat") and hasText("Barbell") and hasText("Eleiko")).assertExists()
    }
}
