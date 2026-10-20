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
import java.time.LocalDate

/**
 * SWP-01 brought the last-performance line to the sheet where exercises are actually chosen.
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
                    today = LocalDate.of(2026, 1, 1),
                    isSwapMode = isSwapMode
                )
            }
        }
    }

    @Test
    fun `swap sheet names the replaced exercise and opens on its muscle tab`() {
        val row = ExerciseDao.ExerciseWithMeta(
            exercise = Exercise(id = 3L, name = "Barbell Row", primaryMuscles = listOf(MuscleGroup.BACK)),
            lastWeight = null, lastReps = null, lastPerformedAt = null
        )
        compose.setContent {
            IronLogTheme {
                QuickExercisePickerSheet(
                    exercises = persistentMapOf(
                        MuscleGroup.BACK to persistentListOf(row),
                        MuscleGroup.CHEST to persistentListOf(bench)
                    ),
                    selectedIds = persistentSetOf(),
                    searchQuery = "",
                    onSearchChange = {},
                    onToggle = {},
                    onConfirm = {},
                    onDismiss = {},
                    today = LocalDate.of(2026, 1, 1),
                    isSwapMode = true,
                    replacing = bench.exercise
                )
            }
        }

        compose.onNodeWithText("Replacing Bench Press").assertExists()
        compose.onNodeWithText("Bench Press").assertExists()
        compose.onNodeWithText("Barbell Row").assertDoesNotExist()
    }

    @Test
    fun `the swap sheet carries last performance on the row`() {
        show(isSwapMode = true)

        compose.onNodeWithText("Bench Press").assertExists()
        compose.onNodeWithText("Last: 100×5").assertExists()
    }

    /**
     * E5 reversed E1: the line now appears in add mode too.
     */
    @Test
    fun `the add sheet carries it too`() {
        show(isSwapMode = false)

        compose.onNodeWithText("Bench Press").assertExists()
        compose.onNodeWithText("Last: 100×5").assertExists()
    }

    /**
     * MB-01. The brand replaces "Machine" rather than stacking under it — three lines, not four, on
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
     */
    @Test
    fun `a machine with a blank brand still says Machine`() {
        show(isSwapMode = true, exercise = machine(brand = ""))

        compose.onNode(hasText("Chest Press") and hasText("Machine")).assertExists()
    }

    /**
     * The rule is MACHINE-only. A barbell's brand is a preference, not an identity, so "Barbell"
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
