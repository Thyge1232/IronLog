package com.example.mymenuapp.screenshots

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.ui.screens.training.program.create.ExerciseSlotDraft
import com.example.mymenuapp.ui.screens.training.program.create.ProgramBuilderActions
import com.example.mymenuapp.ui.screens.training.program.create.ProgramBuilderContent
import com.example.mymenuapp.ui.screens.training.program.create.ProgramBuilderUiState
import com.example.mymenuapp.ui.screens.training.program.create.WorkoutDayDraft
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.collections.immutable.persistentListOf
import kotlinx.serialization.json.Json
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Screenshot tests for ProgramBuilderScreen, rendered through the stateless [ProgramBuilderContent]
 * with a fixed [ProgramBuilderUiState] — no ViewModel, so the goldens are reproducible.
 *
 * Covers a populated program with one day expanded (light + dark) and the empty new-program state
 * (light). No date/time reaches the UI here: the top bar's "Saved HH:mm" is pinned via
 * [ProgramBuilderUiState.lastSavedText].
 */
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
                        sets = "3",
                        reps = "10",
                        weight = "120",
                        rpe = "8.0",
                        progressionPreset = ProgressionPreset.STRAIGHT_SETS,
                        preferredIncrementKg = 2.5f,
                        primaryMuscles = listOf(MuscleGroup.HAMSTRINGS, MuscleGroup.GLUTES)
                    )
                )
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

    @Test
    fun `program builder light`() =
        capture("program-builder-light", dark = false, state = populatedState)

    @Test
    fun `program builder dark`() =
        capture("program-builder-dark", dark = true, state = populatedState)

    @Test
    fun `program builder empty light`() =
        capture("program-builder-empty-light", dark = false, state = emptyState)
}
