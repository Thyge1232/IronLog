package com.example.mymenuapp.screenshots

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.local.ExerciseDao
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.ui.screens.training.log.QuickExercisePickerSheet
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.persistentSetOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

@OptIn(ExperimentalRoborazziApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class QuickExercisePickerScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun exercise(
        id: Long,
        name: String,
        equipment: EquipmentType?,
        lastWeight: Double? = null,
        lastReps: Int? = null,
        brand: String? = null
    ) = ExerciseDao.ExerciseWithMeta(
        exercise = Exercise(
            id = id,
            name = name,
            primaryMuscles = listOf(MuscleGroup.CHEST),
            equipment = equipment,
            brand = brand
        ),
        lastWeight = lastWeight,
        lastReps = lastReps
    )

    private fun chestRows() = persistentListOf(
        exercise(1, "Bench Press", EquipmentType.BARBELL, 97.5, 6),
        exercise(2, "Incline DB Press", EquipmentType.DUMBBELL, 34.0, 10),
        exercise(3, "Cable Fly", EquipmentType.CABLE, 20.0, 12),
        exercise(4, "Chest Press", EquipmentType.MACHINE, 60.0, 10, brand = "HAMMER_STRENGTH"),
        exercise(5, "Dips", EquipmentType.BODYWEIGHT)
    )

    private fun show(
        dark: Boolean,
        selectedIds: ImmutableSet<Long> = persistentSetOf(1L, 2L),
        isSwapMode: Boolean = false,
        replacing: Exercise? = null,
        rows: ImmutableList<ExerciseDao.ExerciseWithMeta> = chestRows()
    ) {
        val exercises = persistentMapOf(MuscleGroup.CHEST to rows)
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                QuickExercisePickerSheet(
                    exercises = exercises,
                    selectedIds = selectedIds,
                    searchQuery = "",
                    onSearchChange = {},
                    onToggle = {},
                    onConfirm = {},
                    onCreateExercise = {},
                    onDismiss = {},
                    today = LocalDate.of(2026, 10, 23),
                    isSwapMode = isSwapMode,
                    replacing = replacing
                )
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun `picker light`() {
        show(dark = false)
        captureScreenRoboImage("src/test/screenshots/picker-light.png")
    }

    @Test
    fun `picker dark`() {
        show(dark = true)
        captureScreenRoboImage("src/test/screenshots/picker-dark.png")
    }

    @Test
    fun `picker only replaced light`() {
        onlyReplaced(dark = false)
        captureScreenRoboImage("src/test/screenshots/picker-only-replaced-light.png")
    }

    @Test
    fun `picker only replaced dark`() {
        onlyReplaced(dark = true)
        captureScreenRoboImage("src/test/screenshots/picker-only-replaced-dark.png")
    }

    private fun onlyReplaced(dark: Boolean) {
        val replaced = exercise(1, "Bench Press", EquipmentType.BARBELL, 97.5, 6)
        show(
            dark = dark,
            selectedIds = persistentSetOf(),
            isSwapMode = true,
            replacing = replaced.exercise,
            rows = persistentListOf(replaced)
        )
    }

    // K3: den valgte rækkes flade er secondaryContainer (DESIGN.md §Grundregler 8); valgt-tilstanden
    // hænger på selectable-rækken, ikke kun på farven i goldens.
    @Test
    fun `selected rows carry the selection surface`() {
        show(dark = false)

        compose.onNodeWithText("Bench Press").assertIsSelected()
        compose.onNodeWithText("Incline DB Press").assertIsSelected()
        compose.onNodeWithText("Cable Fly").assertIsNotSelected()
    }

    @Test
    fun `picker exposes compact shared filter bar and header New action`() {
        show(dark = false)

        compose.onNodeWithText("All muscles").assertExists()
        compose.onNodeWithText("All equipment").assertExists()
        compose.onNodeWithText("Recent").assertExists()
        compose.onNodeWithText("New").assertExists()
    }

    @Test
    fun `swap mode hides the exercise being replaced`() {
        val replaced = exercise(1, "Bench Press", EquipmentType.BARBELL, 97.5, 6)
        show(dark = false, isSwapMode = true, replacing = replaced.exercise)

        compose.onAllNodesWithText("Bench Press").assertCountEquals(0)
        compose.onNodeWithText("Incline DB Press").assertExists()
    }
}
