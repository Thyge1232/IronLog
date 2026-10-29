package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.ui.theme.IronLogTheme
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

/** R6:LOGIC-018d: the notes sheet's "This week" reads the screen's TimeSource date, not the device clock. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class WorkoutSessionNotesDateTest {

    @get:Rule
    val compose = createComposeRule()

    private val day: LocalDate = LocalDate.of(2026, 3, 4)

    private val exercise = ExerciseWithSets(
        clientId = "ex_bench_1",
        exercise = PlannedExercise(
            id = 101L,
            exerciseId = 10L,
            workoutId = 1L,
            order = 0,
            targetSets = 1,
            targetReps = 5
        ),
        template = Exercise(id = 10L, name = "Bench Press", isCustom = false),
        sets = persistentListOf(
            SetInput(
                id = 1001L,
                plannedExerciseId = 101L,
                setNumber = 1,
                weight = 100.0,
                reps = 5,
                volume = 500.0,
                estimated1RM = 116.7
            )
        )
    )

    private val page = WorkoutPageState(
        date = day,
        isLoading = false,
        hasWorkout = true,
        workout = PlannedWorkout(
            id = 1L,
            scheduledDate = day,
            programId = 1L,
            dayId = 1L,
            dayType = "PUSH",
            isCompleted = false
        ),
        exercises = persistentListOf(exercise)
    )

    @Test
    fun `a note from today is tagged with the screen's today, not the device clock`() {
        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    WorkoutSessionScreen(
                        pageState = page,
                        activeInputFlow = remember { MutableStateFlow<ActiveInputTarget?>(null) },
                        activeFocusTarget = null,
                        isToday = true,
                        today = day,
                        onCellTap = { _, _, _, _ -> },
                        onEmptyAction = {},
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
                        expandedStates = remember {
                            mutableStateMapOf<String, Boolean>().apply { put(exercise.clientId, true) }
                        },
                        onGoToToday = {},
                        onFetchHistoryNotes = { listOf("Wed, Mar 4, 2026" to "Paused on the chest.") }
                    )
                }
            }
        }
        compose.waitForIdle()

        compose.onNodeWithContentDescription("More options for Bench Press").performClick()
        compose.onNodeWithText("Add notes").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("History (1)").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("This week").assertExists()
    }
}
