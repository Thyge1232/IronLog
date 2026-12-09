package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.local.ExerciseDao
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.ui.theme.IronLogTheme
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.persistentSetOf
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

// SWP-01/E5/MB-01/SW-01 on the real sheet. Existence, not `assertIsDisplayed`: Robolectric gives the
// sheet's dialog window no bounds. `lastPerformedAt = null` keeps "Last: 100 kg × 5" calendar-independent.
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

    private fun cable(brand: String?) = ExerciseDao.ExerciseWithMeta(
        exercise = Exercise(
            id = 3L,
            name = "Cable Row",
            primaryMuscles = listOf(MuscleGroup.CHEST),
            equipment = EquipmentType.CABLE,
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
                    onCreateExercise = {},
                    onDismiss = {},
                    today = LocalDate.of(2026, 1, 1),
                    isSwapMode = isSwapMode
                )
            }
        }
    }

    /** SW-01: the results arrive after the sheet opens, as `loadExercisesForPicker` delivers them. */
    @Test
    fun `swap sheet names the replaced exercise and opens on its muscle tab`() {
        val row = ExerciseDao.ExerciseWithMeta(
            exercise = Exercise(id = 3L, name = "Barbell Row", primaryMuscles = listOf(MuscleGroup.BACK)),
            lastWeight = null, lastReps = null, lastPerformedAt = null
        )
        var results by mutableStateOf<ImmutableMap<MuscleGroup, ImmutableList<ExerciseDao.ExerciseWithMeta>>>(
            persistentMapOf()
        )
        compose.setContent {
            IronLogTheme {
                QuickExercisePickerSheet(
                    exercises = results,
                    selectedIds = persistentSetOf(),
                    searchQuery = "",
                    onSearchChange = {},
                    onToggle = {},
                    onConfirm = {},
                    onCreateExercise = {},
                    onDismiss = {},
                    today = LocalDate.of(2026, 1, 1),
                    isSwapMode = true,
                    replacing = bench.exercise
                )
            }
        }

        compose.waitForIdle()
        results = persistentMapOf(
            MuscleGroup.BACK to persistentListOf(row),
            MuscleGroup.CHEST to persistentListOf(bench)
        )
        compose.waitForIdle()

        compose.onNodeWithText("Replacing Bench Press").assertExists()
        compose.onNodeWithText("Chest").assertIsSelected()
        compose.onAllNodesWithText("Back").assertCountEquals(0)
        compose.onNodeWithText("Chest").performClick()
        compose.onNodeWithText("Back").assertExists()
    }

    @Test
    fun `the swap sheet carries last performance on the row`() {
        show(isSwapMode = true)

        compose.onNodeWithText("Bench Press").assertExists()
        compose.onNodeWithText("Last: 100 kg × 5").assertExists()
    }

    /**
     * E5 reversed E1: the line now appears in add mode too.
     */
    @Test
    fun `the add sheet carries it too`() {
        show(isSwapMode = false)

        compose.onNodeWithText("Bench Press").assertExists()
        compose.onNodeWithText("Last: 100 kg × 5").assertExists()
    }

    // MB-01: the brand replaces "Machine" rather than stacking under it. Matched on the merged row,
    // because the equipment filter chip also says "Machine".
    @Test
    fun `a branded machine names the brand instead of the word Machine`() {
        show(isSwapMode = true, exercise = machine(brand = "HAMMER_STRENGTH"))

        compose.onNode(hasText("Chest Press") and hasText("Hammer Strength")).assertExists()
        compose.onNode(hasText("Chest Press") and hasText("Machine")).assertDoesNotExist()
        compose.onNodeWithText("HAMMER_STRENGTH").assertDoesNotExist()
    }

    // UI-005: the card and the sheet share one rule, so a cable keeps both word and brand.
    @Test
    fun `a branded cable keeps the equipment word and the brand`() {
        show(isSwapMode = true, exercise = cable(brand = "MATRIX"))

        compose.onNode(hasText("Cable Row") and hasText("Cable · Matrix")).assertExists()
    }

    /** SW-01: the only row in the replaced exercise's own group is the row that is hidden. */
    @Test
    fun `swap mode names the replaced exercise when it is the only one in the group`() {
        compose.setContent {
            IronLogTheme {
                QuickExercisePickerSheet(
                    exercises = persistentMapOf(
                        MuscleGroup.CHEST to persistentListOf(bench)
                    ),
                    selectedIds = persistentSetOf(),
                    searchQuery = "",
                    onSearchChange = {},
                    onToggle = {},
                    onConfirm = {},
                    onCreateExercise = {},
                    onDismiss = {},
                    today = LocalDate.of(2026, 1, 1),
                    isSwapMode = true,
                    replacing = bench.exercise
                )
            }
        }

        compose.onNodeWithText("Bench Press is the only exercise in this group").assertExists()
        compose.onNodeWithText("No exercises in this group").assertDoesNotExist()
        compose.onNodeWithText("Show all muscles").assertExists()
    }

    /** No brand, no substitute: the word carries the only equipment information left. */
    @Test
    fun `an unbranded machine still says Machine`() {
        show(isSwapMode = true, exercise = machine(brand = null))

        compose.onNode(hasText("Chest Press") and hasText("Machine")).assertExists()
    }

    /** Blank is not a brand: the gate reads `isNullOrBlank`, so an empty column keeps "Machine". */
    @Test
    fun `a machine with a blank brand still says Machine`() {
        show(isSwapMode = true, exercise = machine(brand = ""))

        compose.onNode(hasText("Chest Press") and hasText("Machine")).assertExists()
    }

    /** MACHINE-only: a barbell's brand is a preference, not an identity, so both lines stay. */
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

        compose.onNode(hasText("Squat") and hasText("Barbell", substring = true) and hasText("Eleiko", substring = true)).assertExists()
    }

    /** L49: rækken kalder bibliotekets eksisterende opret-handling; den opfinder ikke sit eget ark. */
    @Test
    fun `create new exercise calls the create action`() {
        var created = 0
        compose.setContent {
            IronLogTheme {
                QuickExercisePickerSheet(
                    exercises = persistentMapOf(MuscleGroup.CHEST to persistentListOf(bench)),
                    selectedIds = persistentSetOf(),
                    searchQuery = "",
                    onSearchChange = {},
                    onToggle = {},
                    onConfirm = {},
                    onCreateExercise = { created++ },
                    onDismiss = {},
                    today = LocalDate.of(2026, 1, 1),
                    isSwapMode = false
                )
            }
        }

        compose.onNodeWithText("New").performClick()

        assertEquals(1, created)
    }

    @Test
    fun `all tab deduplicates multi-muscle exercises without crashing`() {
        val dip = ExerciseDao.ExerciseWithMeta(
            exercise = Exercise(
                id = 10L,
                name = "Weighted Dip",
                primaryMuscles = listOf(MuscleGroup.CHEST, MuscleGroup.TRICEPS)
            ),
            lastWeight = null,
            lastReps = null,
            lastPerformedAt = null
        )
        compose.setContent {
            IronLogTheme {
                QuickExercisePickerSheet(
                    exercises = persistentMapOf(
                        MuscleGroup.CHEST to persistentListOf(dip),
                        MuscleGroup.TRICEPS to persistentListOf(dip)
                    ),
                    selectedIds = persistentSetOf(),
                    searchQuery = "dip",
                    onSearchChange = {},
                    onToggle = {},
                    onConfirm = {},
                    onCreateExercise = {},
                    onDismiss = {},
                    today = LocalDate.of(2026, 1, 1),
                    isSwapMode = false
                )
            }
        }

        compose.onNodeWithText("Weighted Dip").assertExists()
    }

    @Test
    fun `swap mode falls back to all tab when replaced muscle group is missing`() {
        val row = ExerciseDao.ExerciseWithMeta(
            exercise = Exercise(id = 3L, name = "Barbell Row", primaryMuscles = listOf(MuscleGroup.BACK)),
            lastWeight = null,
            lastReps = null,
            lastPerformedAt = null
        )
        compose.setContent {
            IronLogTheme {
                QuickExercisePickerSheet(
                    exercises = persistentMapOf(MuscleGroup.BACK to persistentListOf(row)),
                    selectedIds = persistentSetOf(),
                    searchQuery = "",
                    onSearchChange = {},
                    onToggle = {},
                    onConfirm = {},
                    onCreateExercise = {},
                    onDismiss = {},
                    today = LocalDate.of(2026, 1, 1),
                    isSwapMode = true,
                    replacing = bench.exercise
                )
            }
        }

        compose.onNodeWithText("All muscles").assertIsNotSelected()
    }

    @Test
    fun `add mode hides footer when zero exercises selected and shows Add N exercises when selected`() {
        var selected by mutableStateOf(persistentSetOf<Long>())
        compose.setContent {
            IronLogTheme {
                QuickExercisePickerSheet(
                    exercises = persistentMapOf(MuscleGroup.CHEST to persistentListOf(bench)),
                    selectedIds = selected,
                    searchQuery = "",
                    onSearchChange = {},
                    onToggle = {},
                    onConfirm = {},
                    onCreateExercise = {},
                    onDismiss = {},
                    today = LocalDate.of(2026, 1, 1),
                    isSwapMode = false
                )
            }
        }

        compose.onAllNodesWithText("Select exercises").assertCountEquals(0)
        compose.onAllNodesWithText("Add", substring = true).assertCountEquals(1) // only "Add exercise" header

        selected = persistentSetOf(1L)
        compose.waitForIdle()

        compose.onNodeWithText("Add 1 exercise").assertExists()
    }

    @Test
    fun `recent toggle filters to exercises performed within 30 days`() {
        val today = LocalDate.of(2026, 10, 28)
        val recentMs = java.time.Instant.parse("2026-10-20T12:00:00Z").toEpochMilli()
        val staleMs = java.time.Instant.parse("2026-08-01T12:00:00Z").toEpochMilli()
        val recentEx = bench.copy(lastPerformedAt = recentMs)
        val staleEx = machine(null).copy(
            exercise = machine(null).exercise.copy(id = 9L, name = "Old Chest Press"),
            lastPerformedAt = staleMs
        )
        compose.setContent {
            IronLogTheme {
                QuickExercisePickerSheet(
                    exercises = persistentMapOf(MuscleGroup.CHEST to persistentListOf(recentEx, staleEx)),
                    selectedIds = persistentSetOf(),
                    searchQuery = "",
                    onSearchChange = {},
                    onToggle = {},
                    onConfirm = {},
                    onCreateExercise = {},
                    onDismiss = {},
                    today = today,
                    isSwapMode = false
                )
            }
        }

        compose.onNodeWithText("Old Chest Press").assertExists()
        compose.onNodeWithText("Recent").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Bench Press").assertExists()
        compose.onAllNodesWithText("Old Chest Press").assertCountEquals(0)
    }

    @Test
    fun `equipment dropdown filters exercises by selected equipment`() {
        val barbellEx = bench.copy(exercise = bench.exercise.copy(equipment = EquipmentType.BARBELL))
        val machineEx = machine("Matrix")
        compose.setContent {
            IronLogTheme {
                QuickExercisePickerSheet(
                    exercises = persistentMapOf(MuscleGroup.CHEST to persistentListOf(barbellEx, machineEx)),
                    selectedIds = persistentSetOf(),
                    searchQuery = "",
                    onSearchChange = {},
                    onToggle = {},
                    onConfirm = {},
                    onCreateExercise = {},
                    onDismiss = {},
                    today = LocalDate.of(2026, 1, 1),
                    isSwapMode = false
                )
            }
        }

        compose.onNodeWithText("All equipment").performClick()
        compose.onNodeWithText("Machine").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Chest Press").assertExists()
        compose.onAllNodesWithText("Bench Press").assertCountEquals(0)
    }
}
