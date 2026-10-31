package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.ui.theme.IronLogTheme
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class WorkoutSessionSemanticsTest {

    @get:Rule
    val compose = createComposeRule()

    private val fixedDate: LocalDate = LocalDate.of(2026, 3, 4)

    private val squatExercise = Exercise(
        id = 1L,
        name = "Squat",
        isCustom = false
    )

    private val benchExercise = Exercise(
        id = 2L,
        name = "Bench Press",
        isCustom = false
    )

    private val deadliftExercise = Exercise(
        id = 3L,
        name = "Deadlift",
        isCustom = false
    )

    private val activeWorkout = PlannedWorkout(
        id = 10L,
        scheduledDate = fixedDate,
        programId = 1L,
        dayId = 1L,
        dayType = "TEST DAY",
        isCompleted = false
    )

    private val testPageState = WorkoutPageState(
        date = fixedDate,
        isLoading = false,
        hasWorkout = true,
        workout = activeWorkout,
        totalVolume = 1000.0,
        exercises = persistentListOf(
            ExerciseWithSets(
                clientId = "ex_squat_1",
                exercise = PlannedExercise(
                    id = 101L,
                    exerciseId = 1L,
                    workoutId = 10L,
                    order = 0,
                    targetSets = 1,
                    targetReps = 5,
                    targetWeight = 140.0
                ),
                template = squatExercise,
                sets = persistentListOf(
                    SetInput(
                        id = 1001L,
                        plannedExerciseId = 101L,
                        setNumber = 1,
                        weight = 140.0,
                        reps = 5,
                        isCompleted = true,
                        volume = 700.0,
                        estimated1RM = 163.0
                    )
                )
            ),
            ExerciseWithSets(
                clientId = "ex_bench_2",
                exercise = PlannedExercise(
                    id = 102L,
                    exerciseId = 2L,
                    workoutId = 10L,
                    order = 1,
                    targetSets = 1,
                    targetReps = 8,
                    targetWeight = 100.0
                ),
                template = benchExercise,
                sets = persistentListOf(
                    SetInput(
                        id = 2001L,
                        plannedExerciseId = 102L,
                        setNumber = 1,
                        weight = 100.0,
                        reps = 8,
                        isCompleted = false,
                        volume = 0.0,
                        estimated1RM = 0.0
                    )
                )
            ),
            ExerciseWithSets(
                clientId = "ex_deadlift_3",
                exercise = PlannedExercise(
                    id = 103L,
                    exerciseId = 3L,
                    workoutId = 10L,
                    order = 2,
                    targetSets = 1,
                    targetReps = 5,
                    targetWeight = 180.0
                ),
                template = deadliftExercise,
                sets = persistentListOf(
                    SetInput(
                        id = 3001L,
                        plannedExerciseId = 103L,
                        setNumber = 1,
                        weight = 180.0,
                        reps = 5,
                        isCompleted = false,
                        volume = 0.0,
                        estimated1RM = 0.0
                    )
                )
            )
        )
    )

    @Test
    fun `table header row has heading semantics and overflow menus have exercise specific descriptions`() {
        compose.setContent {
            val expandedStates = remember {
                mutableStateMapOf<String, Boolean>().apply {
                    put("ex_squat_1", true)
                }
            }
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    WorkoutSessionScreen(
                        pageState = testPageState,
                        activeInputFlow = remember { MutableStateFlow(null) },
                        activeFocusTarget = null,
                        isToday = true,
                        today = fixedDate,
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
                        setsEditable = false,
                        expandedStates = expandedStates,
                        onGoToToday = {}
                    )
                }
            }
        }

        // 1) Heading semantics on set table header row
        val headingNodes = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
            .fetchSemanticsNodes()
        assertTrue("Der skal findes mindst én node med Heading-semantik (sæt-tabel-header)", headingNodes.isNotEmpty())

        // 2) More options menu buttons include exercise name
        compose.onNodeWithContentDescription("More options for Squat").assertIsDisplayed()
        compose.onNode(hasText("Bench Press") and hasClickAction()).performClick()
        compose.onNodeWithContentDescription("More options for Bench Press").assertIsDisplayed()
        compose.onNode(hasText("Deadlift") and hasClickAction()).performClick()
        compose.onNodeWithContentDescription("More options for Deadlift").assertIsDisplayed()
    }

    @Test
    fun `exercise cards expose reorder accessibility actions and invoke onReorder callback`() {
        var reorderedList: List<ExerciseWithSets>? = null

        compose.setContent {
            val expandedStates = remember { mutableStateMapOf<String, Boolean>() }
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    WorkoutSessionScreen(
                        pageState = testPageState,
                        activeInputFlow = remember { MutableStateFlow(null) },
                        activeFocusTarget = null,
                        isToday = true,
                        today = fixedDate,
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
                        onReorder = { list -> reorderedList = list },
                        onAddExercise = {},
                        setsEditable = false,
                        expandedStates = expandedStates,
                        onGoToToday = {}
                    )
                }
            }
        }

        val customActionNodes = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions))
            .fetchSemanticsNodes()

        // 1) Squat is first: only "Move Squat down"
        val squatActions = customActionNodes
            .mapNotNull { it.config.getOrNull(SemanticsActions.CustomActions) }
            .firstOrNull { actions -> actions.any { it.label.contains("Squat") } }
        assertNotNull("Squat kort skal have custom actions", squatActions)
        assertEquals("Første øvelse må kun have 'Move down'", listOf("Move Squat down"), squatActions!!.map { it.label })

        // 2) Bench Press is middle: both up and down
        val benchActions = customActionNodes
            .mapNotNull { it.config.getOrNull(SemanticsActions.CustomActions) }
            .firstOrNull { actions -> actions.any { it.label.contains("Bench Press") } }
        assertNotNull("Bench Press kort skal have custom actions", benchActions)
        assertEquals(
            "Midterste øvelse skal have både up og down",
            listOf("Move Bench Press up", "Move Bench Press down"),
            benchActions!!.map { it.label }
        )

        // 3) Deadlift is last: only "Move Deadlift up"
        val deadliftActions = customActionNodes
            .mapNotNull { it.config.getOrNull(SemanticsActions.CustomActions) }
            .firstOrNull { actions -> actions.any { it.label.contains("Deadlift") } }
        assertNotNull("Deadlift kort skal have custom actions", deadliftActions)
        assertEquals("Sidste øvelse må kun have 'Move up'", listOf("Move Deadlift up"), deadliftActions!!.map { it.label })

        // 4) Execute action: Move Squat down
        val squatDown = squatActions.first()
        val success = squatDown.action()
        assertTrue("Action skal returnere true", success)
        assertNotNull("onReorder skal være kaldt", reorderedList)
        assertEquals(
            "Squat skal nu ligge på indeks 1 efter at være rykket ned",
            "ex_squat_1",
            reorderedList!![1].clientId
        )
    }

    // K3:DATA-01
    @Test
    fun `a reorder sends the fresh rows rather than the stale list it started with`() {
        var pageState by mutableStateOf(testPageState)
        var reorderedList: List<ExerciseWithSets>? = null

        compose.setContent {
            val expandedStates = remember { mutableStateMapOf<String, Boolean>() }
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    WorkoutSessionScreen(
                        pageState = pageState,
                        activeInputFlow = remember { MutableStateFlow(null) },
                        activeFocusTarget = null,
                        isToday = true,
                        today = fixedDate,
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
                        onReorder = { list -> reorderedList = list },
                        onAddExercise = {},
                        setsEditable = false,
                        expandedStates = expandedStates,
                        onGoToToday = {}
                    )
                }
            }
        }
        compose.waitForIdle()

        // Same structure and client ids, newer set data: the screen keeps its local list.
        val fresh = testPageState.copy(
            exercises = testPageState.exercises.map { exercise ->
                if (exercise.clientId == "ex_squat_1") {
                    exercise.copy(
                        sets = exercise.sets.map { it.copy(weight = 155.0) }.toImmutableList()
                    )
                } else exercise
            }.toImmutableList()
        )
        compose.runOnIdle { pageState = fresh }
        compose.waitForIdle()

        val squatDown = compose
            .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions))
            .fetchSemanticsNodes()
            .mapNotNull { it.config.getOrNull(SemanticsActions.CustomActions) }
            .flatMap { actions -> actions.filter { it.label == "Move Squat down" } }
            .first()
        assertTrue(squatDown.action())

        assertEquals(155.0, reorderedList!!.single { it.clientId == "ex_squat_1" }.sets.single().weight, 0.001)
    }
}
