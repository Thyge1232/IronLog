package com.example.mymenuapp.screenshots

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.domain.ai.ExerciseWithSetsManual
import com.example.mymenuapp.domain.ai.ExportConfig
import com.example.mymenuapp.domain.ai.Granularity
import com.example.mymenuapp.domain.ai.ValidatedAiAction
import com.example.mymenuapp.domain.ai.ValidatedAiPatch
import com.example.mymenuapp.domain.ai.WorkoutWithExercisesAndSetsManual
import com.example.mymenuapp.ui.screens.analytics.AiExportExercisePickerSheet
import com.example.mymenuapp.ui.screens.analytics.AiExportScreenContent
import com.example.mymenuapp.ui.screens.analytics.AiExportUiState
import com.example.mymenuapp.ui.screens.analytics.ExerciseOption
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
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
class AiCoachStudioScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val today = LocalDate.of(2026, 3, 2)

    private val samplePatch = ValidatedAiPatch(
        summary = "Deload Bench Press and reduce JM Press volume",
        actions = listOf(
            ValidatedAiAction.AdjustTarget(
                id = "action_0",
                dayName = "Upper 1 - Strength",
                exerciseId = 1L,
                exerciseName = "Bench Press",
                currentTargetWeight = 125.0,
                newTargetWeight = 122.5,
                currentTargetReps = 3,
                newTargetReps = 3,
                currentTargetRpe = 9.0f,
                newTargetRpe = 8.5f,
                reason = "Deload 2.5 kg to reset momentum"
            ),
            ValidatedAiAction.AdjustSets(
                id = "action_1",
                slotId = 1002L,
                dayId = 10L,
                dayName = "Upper 1 - Strength",
                exerciseId = 2L,
                exerciseName = "JM Press Smith",
                currentSets = 2,
                newSets = 1,
                reason = "Reduce elbow fatigue"
            ),
            ValidatedAiAction.SwapExercise(
                id = "action_2",
                slotId = 1003L,
                dayId = 11L,
                dayName = "Lower 1 - Quads",
                currentExerciseId = 3L,
                currentExerciseName = "Back Squat",
                replacementExerciseId = 4L,
                replacementExerciseName = "Safety Bar Squat",
                reason = "Shoulder friendly variation"
            )
        )
    )

    private val sampleExercises = listOf(
        ExerciseOption(id = 1L, name = "Bench Press", sessionCount = 38, equipment = "Barbell"),
        ExerciseOption(id = 2L, name = "Back Squat", sessionCount = 31, equipment = "Barbell"),
        ExerciseOption(id = 3L, name = "Deadlift", sessionCount = 18, equipment = "Barbell"),
        ExerciseOption(id = 4L, name = "Overhead Press", sessionCount = 24, equipment = "Barbell"),
        ExerciseOption(id = 5L, name = "Barbell Row", sessionCount = 27, equipment = "Barbell"),
        ExerciseOption(id = 6L, name = "Incline DB Press", sessionCount = 30, equipment = "Dumbbell")
    )

    private fun workout(id: Long, date: LocalDate, exerciseIds: List<Long>) =
        WorkoutWithExercisesAndSetsManual(
            workout = PlannedWorkout(
                id = id,
                scheduledDate = date,
                programId = 1L,
                dayId = id,
                dayType = "PUSH"
            ),
            exercises = exerciseIds.map { exerciseId ->
                val planned = PlannedExercise(
                    id = id * 10 + exerciseId,
                    exerciseId = exerciseId,
                    workoutId = id,
                    order = exerciseId.toInt(),
                    targetSets = 3,
                    targetReps = 5
                )
                ExerciseWithSetsManual(
                    exercise = planned,
                    exerciseName = sampleExercises.first { it.id == exerciseId }.name,
                    sets = listOf(
                        SetInput(
                            plannedExerciseId = planned.id,
                            setNumber = 1,
                            reps = 5,
                            weight = 100.0,
                            volume = 500.0,
                            estimated1RM = 120.0,
                            isCompleted = true
                        )
                    )
                )
            }
        )

    private val sampleWorkouts = listOf(
        workout(1L, today.minusDays(2), listOf(1L, 2L)),
        workout(2L, today.minusDays(4), listOf(3L, 4L)),
        workout(3L, today.minusDays(6), listOf(5L, 6L))
    )

    private val exportState = AiExportUiState(
        today = today,
        availableExercises = sampleExercises,
        workouts = sampleWorkouts,
        config = ExportConfig(
            strengthTrendExerciseIds = setOf(1L, 2L),
            granularity = Granularity.Summary,
            dateRange = today.minusWeeks(12) to today
        ),
        generatedPrompt = "# Training summary\nBench Press 100 kg x 5",
        tokenCount = 3400
    )

    private fun capture(name: String, dark: Boolean, state: AiExportUiState, initialTab: Int = 1) {
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                AiExportScreenContent(
                    uiState = state,
                    initialTab = initialTab,
                    onBack = {},
                    onImportTextChanged = {},
                    onParseClick = {},
                    onToggleAction = {},
                    onApplyActions = {}
                )
            }
        }
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    private fun capturePicker(name: String, dark: Boolean) {
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                AiExportExercisePickerSheet(
                    uiState = exportState.copy(isExercisePickerVisible = true),
                    onSearch = {},
                    onToggle = { _, _ -> },
                    onSelectActive = {},
                    onClearAll = {},
                    onDismiss = {},
                    snackbarHostState = remember { SnackbarHostState() }
                )
            }
        }
        compose.waitForIdle()
        captureScreenRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun `ai coach studio import tab with diff card dark`() {
        val state = AiExportUiState(
            today = today,
            parsedPatch = samplePatch,
            selectedActionIds = setOf("action_0", "action_1", "action_2"),
            importedRawText = "{\"summary\":\"Deload Bench Press and reduce JM Press volume\",\"actions\":[{\"type\":\"ADJUST_TARGET\",\"dayName\":\"Upper 1 - Strength\",\"exerciseId\":1,\"exerciseName\":\"Bench Press\",\"currentTargetWeight\":125.0,\"newTargetWeight\":122.5,\"currentTargetReps\":3,\"newTargetReps\":3,\"currentTargetRpe\":9.0,\"newTargetRpe\":8.5,\"reason\":\"Deload 2.5 kg to reset momentum\"},{\"type\":\"ADJUST_SETS\",\"slotId\":1002,\"dayId\":10,\"dayName\":\"Upper 1 - Strength\",\"exerciseId\":2,\"exerciseName\":\"JM Press Smith\",\"currentSets\":2,\"newSets\":1,\"reason\":\"Reduce elbow fatigue\"},{\"type\":\"SWAP_EXERCISE\",\"slotId\":1003,\"dayId\":11,\"dayName\":\"Lower 1 - Quads\",\"currentExerciseId\":3,\"currentExerciseName\":\"Back Squat\",\"replacementExerciseId\":4,\"replacementExerciseName\":\"Safety Bar Squat\",\"reason\":\"Shoulder friendly variation\"}]}"
        )
        capture("ai-coach-studio-import-diff-dark", dark = true, state = state, initialTab = 1)
    }

    @Test
    fun `ai coach studio import tab with diff card light`() {
        val state = AiExportUiState(
            today = today,
            parsedPatch = samplePatch,
            selectedActionIds = setOf("action_0", "action_1", "action_2"),
            importedRawText = "{\"summary\":\"Deload Bench Press and reduce JM Press volume\",\"actions\":[{\"type\":\"ADJUST_TARGET\",\"dayName\":\"Upper 1 - Strength\",\"exerciseId\":1,\"exerciseName\":\"Bench Press\",\"currentTargetWeight\":125.0,\"newTargetWeight\":122.5,\"currentTargetReps\":3,\"newTargetReps\":3,\"currentTargetRpe\":9.0,\"newTargetRpe\":8.5,\"reason\":\"Deload 2.5 kg to reset momentum\"},{\"type\":\"ADJUST_SETS\",\"slotId\":1002,\"dayId\":10,\"dayName\":\"Upper 1 - Strength\",\"exerciseId\":2,\"exerciseName\":\"JM Press Smith\",\"currentSets\":2,\"newSets\":1,\"reason\":\"Reduce elbow fatigue\"},{\"type\":\"SWAP_EXERCISE\",\"slotId\":1003,\"dayId\":11,\"dayName\":\"Lower 1 - Quads\",\"currentExerciseId\":3,\"currentExerciseName\":\"Back Squat\",\"replacementExerciseId\":4,\"replacementExerciseName\":\"Safety Bar Squat\",\"reason\":\"Shoulder friendly variation\"}]}"
        )
        capture("ai-coach-studio-import-diff-light", dark = false, state = state, initialTab = 1)
    }

    @Test
    fun `ai coach studio import tab empty dark`() {
        val state = AiExportUiState(today = today)
        capture("ai-coach-studio-import-empty-dark", dark = true, state = state, initialTab = 1)
    }

    @Test
    fun `ai coach studio import tab empty light`() {
        val state = AiExportUiState(today = today)
        capture("ai-coach-studio-import-empty-light", dark = false, state = state, initialTab = 1)
    }

    @Test
    fun `ai coach studio export tab dark`() {
        capture("ai-coach-studio-export-dark", dark = true, state = exportState, initialTab = 0)
    }

    @Test
    fun `ai coach studio export tab light`() {
        capture("ai-coach-studio-export-light", dark = false, state = exportState, initialTab = 0)
    }

    @Test
    fun `ai coach studio exercise picker dark`() {
        capturePicker("ai-coach-studio-picker-dark", dark = true)
    }

    @Test
    fun `ai coach studio exercise picker light`() {
        capturePicker("ai-coach-studio-picker-light", dark = false)
    }

    @Config(sdk = [34], qualifiers = "w360dp-h873dp-440dpi", fontScale = 1.3f)
    @Test
    fun `ai coach studio export tab large font light`() =
        capture("ai-coach-studio-export-large-font-light", dark = false, state = exportState, initialTab = 0)

    @Config(sdk = [34], qualifiers = "w360dp-h873dp-440dpi", fontScale = 1.3f)
    @Test
    fun `ai coach studio export tab large font dark`() =
        capture("ai-coach-studio-export-large-font-dark", dark = true, state = exportState, initialTab = 0)
}
