package com.example.mymenuapp.screenshots

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.ui.screens.training.log.ExerciseWithSets
import com.example.mymenuapp.ui.screens.training.log.WorkoutPageState
import com.example.mymenuapp.ui.screens.training.log.WorkoutSessionScreen
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class WorkoutSessionScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val fixedDate = LocalDate.of(2026, 8, 27)

    private val squatExercise = Exercise(
        id = 1L,
        name = "Squat",
        primaryMuscles = listOf(MuscleGroup.QUADS),
        secondaryMuscles = listOf(MuscleGroup.GLUTES)
    )

    private val benchExercise = Exercise(
        id = 2L,
        name = "Bench Press",
        primaryMuscles = listOf(MuscleGroup.CHEST),
        secondaryMuscles = listOf(MuscleGroup.TRICEPS, MuscleGroup.SHOULDERS)
    )

    private val activeWorkout = PlannedWorkout(
        id = 10L,
        scheduledDate = fixedDate,
        programId = 1L,
        dayId = 1L,
        dayType = "LOWER 1 - SQUAT",
        isCompleted = false
    )

    private val activePageState = WorkoutPageState(
        date = fixedDate,
        isLoading = false,
        hasWorkout = true,
        workout = activeWorkout,
        totalVolume = 700.0,
        exercises = persistentListOf(
            ExerciseWithSets(
                clientId = "ex_squat_1",
                exercise = PlannedExercise(
                    id = 101L,
                    exerciseId = 1L,
                    workoutId = 10L,
                    order = 0,
                    targetSets = 2,
                    targetReps = 5,
                    targetWeight = 140.0,
                    targetRpe = 8.0f
                ),
                template = squatExercise,
                sets = persistentListOf(
                    SetInput(
                        id = 1001L,
                        plannedExerciseId = 101L,
                        setNumber = 1,
                        weight = 140.0,
                        reps = 5,
                        rpe = 8.0f,
                        isCompleted = true,
                        volume = 700.0,
                        estimated1RM = 163.0
                    ),
                    SetInput(
                        id = 1002L,
                        plannedExerciseId = 101L,
                        setNumber = 2,
                        weight = 140.0,
                        reps = 5,
                        rpe = null,
                        isCompleted = false,
                        volume = 0.0,
                        estimated1RM = 0.0
                    )
                ),
                blockBest1RM = 160.0,
                historicalBest1RM = 170.0
            ),
            ExerciseWithSets(
                clientId = "ex_bench_2",
                exercise = PlannedExercise(
                    id = 102L,
                    exerciseId = 2L,
                    workoutId = 10L,
                    order = 1,
                    targetSets = 3,
                    targetReps = 8,
                    targetWeight = 100.0,
                    targetRpe = 8.5f
                ),
                template = benchExercise,
                sets = persistentListOf(
                    SetInput(
                        id = 2001L,
                        plannedExerciseId = 102L,
                        setNumber = 1,
                        weight = 100.0,
                        reps = 8,
                        rpe = null,
                        isCompleted = false,
                        volume = 0.0,
                        estimated1RM = 0.0
                    ),
                    SetInput(
                        id = 2002L,
                        plannedExerciseId = 102L,
                        setNumber = 2,
                        weight = 100.0,
                        reps = 8,
                        rpe = null,
                        isCompleted = false,
                        volume = 0.0,
                        estimated1RM = 0.0
                    ),
                    SetInput(
                        id = 2003L,
                        plannedExerciseId = 102L,
                        setNumber = 3,
                        weight = 100.0,
                        reps = 8,
                        rpe = null,
                        isCompleted = false,
                        volume = 0.0,
                        estimated1RM = 0.0
                    )
                ),
                blockBest1RM = 125.0,
                historicalBest1RM = 130.0
            )
        )
    )

    private val emptyPageState = WorkoutPageState.empty(date = fixedDate)

    private fun capture(
        name: String,
        dark: Boolean,
        state: WorkoutPageState,
        isToday: Boolean = true,
        expandedClientId: String? = "ex_squat_1"
    ) {
        compose.setContent {
            val expandedStates = remember {
                mutableStateMapOf<String, Boolean>().apply {
                    if (expandedClientId != null) {
                        put(expandedClientId, true)
                    }
                }
            }
            IronLogTheme(darkTheme = dark) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    WorkoutSessionScreen(
                        pageState = state,
                        activeInputFlow = remember { MutableStateFlow(null) },
                        activeFocusTarget = null,
                        isToday = isToday,
                        onCellTap = { _, _, _, _ -> },
                        onEmptyAction = {},
                        onLogSet = { _, _ -> },
                        onUpdateSet = { _, _, _, _ -> },
                        onSwap = {},
                        onAddSet = {},
                        onDeleteSet = {},
                        onDeleteExercise = {},
                        onSaveNotes = { _, _ -> },
                        onReorder = {},
                        onAddExercise = {},
                        setsEditable = false,
                        expandedStates = expandedStates,
                        onGoToToday = {}
                    )
                }
            }
        }
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun `workout session active dark`() =
        capture("workout-session-active-dark", dark = true, state = activePageState, isToday = true)

    @Test
    fun `workout session active light`() =
        capture("workout-session-active-light", dark = false, state = activePageState, isToday = true)

    @Test
    fun `workout session empty dark`() =
        capture("workout-session-empty-dark", dark = true, state = emptyPageState, isToday = false)
}
