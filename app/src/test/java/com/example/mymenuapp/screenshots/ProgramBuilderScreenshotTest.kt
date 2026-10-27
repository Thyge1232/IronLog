package com.example.mymenuapp.screenshots

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.ui.screens.training.program.create.DayTabsRow
import com.example.mymenuapp.ui.screens.training.program.create.DayTabsRowTag
import com.example.mymenuapp.ui.screens.training.program.create.ExerciseSlotDraft
import com.example.mymenuapp.ui.screens.training.program.create.ProgramBuilderActions
import com.example.mymenuapp.ui.screens.training.program.create.ProgramBuilderContent
import com.example.mymenuapp.ui.screens.training.program.create.ProgramBuilderUiState
import com.example.mymenuapp.ui.screens.training.program.create.WorkoutDayDraft
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import kotlinx.collections.immutable.persistentListOf
import kotlinx.serialization.json.Json
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// Goldens must stay date-free: the builder renders no clock or date, only Saving… while a save runs.
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class ProgramBuilderScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val populatedState = ProgramBuilderUiState(
        programName = "Upper/Lower Strength",
        days = persistentListOf(
            WorkoutDayDraft(
                id = 1L,
                name = "Lower 1 — Squat",
                exercises = persistentListOf(
                    ExerciseSlotDraft(
                        id = 101L,
                        exerciseId = 1L,
                        exerciseName = "Squat",
                        equipment = "BARBELL",
                        sets = "3",
                        reps = "5",
                        weight = "140",
                        rpe = "8.0",
                        progressionPreset = ProgressionPreset.BLOCK_DEFAULT,
                        preferredIncrementKg = 2.5f,
                        primaryMuscles = listOf(MuscleGroup.QUADS, MuscleGroup.GLUTES)
                    ),
                    ExerciseSlotDraft(
                        id = 102L,
                        exerciseId = 2L,
                        exerciseName = "Bench Press",
                        equipment = "MACHINE",
                        brand = "Hammer Strength",
                        sets = "3",
                        reps = "8",
                        weight = "100",
                        rpe = "7.5",
                        progressionPreset = ProgressionPreset.HIT_STANDARD,
                        preferredIncrementKg = 2.5f,
                        primaryMuscles = listOf(MuscleGroup.CHEST, MuscleGroup.TRICEPS, MuscleGroup.SHOULDERS)
                    ),
                    ExerciseSlotDraft(
                        id = 103L,
                        exerciseId = 3L,
                        exerciseName = "Romanian Deadlift",
                        equipment = "DUMBBELL",
                        sets = "3",
                        reps = "10",
                        weight = "120",
                        rpe = "8.0",
                        progressionPreset = ProgressionPreset.STRAIGHT_SETS,
                        preferredIncrementKg = 2.5f,
                        primaryMuscles = listOf(MuscleGroup.HAMSTRINGS, MuscleGroup.GLUTES)
                    )
                )
            ),
            WorkoutDayDraft(
                id = 2L,
                name = "Upper 1 — Bench",
                exercises = persistentListOf()
            )
        ),
        expandedDayId = 1L,
        originalProgramId = 1L,
        autoSyncTargets = true,
        canSave = true,
        isDirty = false,
        lastSavedText = "Saved 07:24",
        restDaysPerRotation = 3,
        muscleGroupTargetBaselines = mapOf(
            MuscleGroup.QUADS to 12,
            MuscleGroup.GLUTES to 8,
            MuscleGroup.CHEST to 12,
            MuscleGroup.TRICEPS to 6,
            MuscleGroup.SHOULDERS to 8,
            MuscleGroup.HAMSTRINGS to 10
        )
    )

    private val emptyState = ProgramBuilderUiState()

    private val newProgramState = ProgramBuilderUiState(
        programName = "Upper / Lower",
        days = persistentListOf(
            WorkoutDayDraft(id = 1L, name = "Upper A", exercises = persistentListOf()),
            WorkoutDayDraft(id = 2L, name = "Lower A", exercises = persistentListOf())
        ),
        expandedDayId = 1L,
        originalProgramId = null,
        canSave = true,
        isDirty = true,
        restDaysPerRotation = 2
    )

    private fun capture(name: String, dark: Boolean, state: ProgramBuilderUiState) {
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    ProgramBuilderContent(
                        uiState = state,
                        canUndo = false,
                        deleteConfirmDayId = null,
                        jsonParser = Json { ignoreUnknownKeys = true },
                        snackbarHostState = SnackbarHostState(),
                        actions = ProgramBuilderActions()
                    )
                }
            }
        }
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    private val dayTabDays = persistentListOf(
        WorkoutDayDraft(id = 1L, name = "Lower 1 — Squat", exercises = persistentListOf()),
        WorkoutDayDraft(id = 2L, name = "Upper 1 — Bench", exercises = persistentListOf()),
        WorkoutDayDraft(id = 3L, name = "Lower 2 — Deadlift", exercises = persistentListOf()),
        WorkoutDayDraft(id = 4L, name = "Upper 2 — Press", exercises = persistentListOf())
    )

    private fun captureDayTabs(name: String, dark: Boolean) {
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    DayTabsRow(
                        days = dayTabDays,
                        selectedDayId = 2L,
                        onSelect = {},
                        onAddDay = {},
                        onReorderDay = { _, _ -> },
                        onRenameDay = { _, _ -> },
                        onToggleRestDay = {},
                        onRequestDeleteDay = {}
                    )
                }
            }
        }
        compose.onNodeWithTag(DayTabsRowTag)
            .captureRoboImage("src/test/screenshots/$name.png")
    }

    private fun captureEditSheet(name: String, dark: Boolean) {
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    ProgramBuilderContent(
                        uiState = populatedState,
                        canUndo = false,
                        deleteConfirmDayId = null,
                        jsonParser = Json { ignoreUnknownKeys = true },
                        snackbarHostState = SnackbarHostState(),
                        actions = ProgramBuilderActions()
                    )
                }
            }
        }
        compose.onNodeWithText("Bench Press").performScrollTo().performClick()
        compose.waitForIdle()
        captureScreenRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun `program builder light`() =
        capture("program-builder-light", dark = false, state = populatedState)

    @Test
    fun `program builder dark`() =
        capture("program-builder-dark", dark = true, state = populatedState)

    @Test
    fun `program builder empty light`() =
        capture("program-builder-empty-light", dark = false, state = emptyState)

    @Test
    fun `program builder new program light`() =
        capture("program-builder-new-light", dark = false, state = newProgramState)

    @Test
    fun `program builder new program dark`() =
        capture("program-builder-new-dark", dark = true, state = newProgramState)

    @Test
    fun `program builder edit sheet light`() =
        captureEditSheet("program-builder-edit-sheet-light", dark = false)

    @Test
    fun `program builder edit sheet dark`() =
        captureEditSheet("program-builder-edit-sheet-dark", dark = true)

    @Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 1.3f)
    @Test
    fun `program builder day tabs large font light`() =
        captureDayTabs("program-builder-day-tabs-large-font-light", dark = false)

    @Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 1.3f)
    @Test
    fun `program builder day tabs large font dark`() =
        captureDayTabs("program-builder-day-tabs-large-font-dark", dark = true)
}
