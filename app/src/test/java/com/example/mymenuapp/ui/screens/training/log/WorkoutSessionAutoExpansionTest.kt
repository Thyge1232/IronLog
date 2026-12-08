package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.ui.theme.IronLogTheme
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

/** STATE-11: hvilket kort der åbnes af sig selv, og hvor mange gange. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class WorkoutSessionAutoExpansionTest {

    @get:Rule
    val compose = createComposeRule()

    private val day: LocalDate = LocalDate.of(2026, 3, 4)

    private fun set(id: Long, completed: Boolean) = SetInput(
        id = id,
        plannedExerciseId = id / 10,
        setNumber = 1,
        weight = 100.0,
        reps = 5,
        isCompleted = completed,
        volume = if (completed) 500.0 else 0.0,
        estimated1RM = if (completed) 116.7 else 0.0
    )

    private fun card(clientId: String, set: SetInput) = ExerciseWithSets(
        clientId = clientId,
        exercise = PlannedExercise(
            id = set.plannedExerciseId,
            exerciseId = set.plannedExerciseId,
            workoutId = 1L,
            order = 0,
            targetSets = 1,
            targetReps = 5,
            targetRpe = 8f
        ),
        template = Exercise(id = set.plannedExerciseId, name = clientId, isCustom = false),
        sets = persistentListOf(set)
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
            dayType = "TEST DAY",
            isCompleted = false
        ),
        exercises = persistentListOf(
            card("ex_squat_1", set(1001L, completed = true)),
            card("ex_bench_2", set(2001L, completed = false))
        )
    )

    private fun show(
        expandedStates: SnapshotStateMap<String, Boolean>,
        isCurrentPage: Boolean = true
    ) {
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
                        expandedStates = expandedStates,
                        onGoToToday = {},
                        isCurrentPage = isCurrentPage
                    )
                }
            }
        }
    }

    private fun openCards(expandedStates: Map<String, Boolean>) =
        expandedStates.filterValues { it }.keys.toList()

    @Test
    fun `a map holding the previous date's card still gives the new date one expansion`() {
        val expandedStates = mutableStateMapOf<String, Boolean>("ex_yesterday_9" to true)
        show(expandedStates)
        compose.waitForIdle()

        // Pageren tømmer mappet, når den falder til ro (WorkoutCalendarScreen.kt:245).
        compose.runOnIdle { expandedStates.clear() }
        compose.waitForIdle()

        compose.runOnIdle {
            assertEquals(
                "kun det første uafsluttede kort åbnes",
                listOf("ex_bench_2"),
                openCards(expandedStates)
            )
        }
    }

    @Test
    fun `an open card is not joined by a second auto-expansion`() {
        val expandedStates = mutableStateMapOf<String, Boolean>("ex_squat_1" to true)
        show(expandedStates)
        compose.waitForIdle()

        compose.runOnIdle {
            assertEquals("præcis ét kort står åbent", listOf("ex_squat_1"), openCards(expandedStates))
        }
    }

    @Test
    fun `offscreen pager page does not auto-expand into shared expandedStates`() {
        val expandedStates = mutableStateMapOf<String, Boolean>()
        show(expandedStates, isCurrentPage = false)
        compose.waitForIdle()

        compose.runOnIdle {
            assertEquals("ingen kort åbnes for en inaktiv side", emptyList<String>(), openCards(expandedStates))
        }
    }
}
