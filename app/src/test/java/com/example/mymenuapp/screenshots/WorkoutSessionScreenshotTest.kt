package com.example.mymenuapp.screenshots

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.ui.screens.training.log.ActiveInputTarget
import com.example.mymenuapp.ui.screens.training.log.AdjustType
import com.example.mymenuapp.ui.screens.training.log.ExerciseWithSets
import com.example.mymenuapp.ui.screens.training.log.FocusTarget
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
        secondaryMuscles = listOf(MuscleGroup.GLUTES),
        equipment = EquipmentType.BARBELL
    )

    private val benchExercise = Exercise(
        id = 2L,
        name = "Bench Press",
        primaryMuscles = listOf(MuscleGroup.CHEST),
        secondaryMuscles = listOf(MuscleGroup.TRICEPS, MuscleGroup.SHOULDERS),
        equipment = EquipmentType.BARBELL
    )

    private val chestPressExercise = Exercise(
        id = 3L,
        name = "Chest Press",
        primaryMuscles = listOf(MuscleGroup.CHEST),
        secondaryMuscles = listOf(MuscleGroup.TRICEPS),
        equipment = EquipmentType.MACHINE,
        brand = "Hammer Strength"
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
                historicalBest1RM = 170.0,
                targetDisplay = "→ 140 kg × 5 @ 8",
                progressionPreset = ProgressionPreset.BLOCK_DEFAULT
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
                historicalBest1RM = 130.0,
                targetDisplay = "→ 100 kg × 8 @ 8.5",
                progressionPreset = ProgressionPreset.STRAIGHT_SETS
            ),
            ExerciseWithSets(
                clientId = "ex_chest_press_3",
                exercise = PlannedExercise(
                    id = 103L,
                    exerciseId = 3L,
                    workoutId = 10L,
                    order = 2,
                    targetSets = 3,
                    targetReps = 10,
                    targetWeight = 60.0,
                    targetRpe = 9.0f,
                    notes = "Pause 1 s on the chest"
                ),
                template = chestPressExercise,
                sets = persistentListOf(
                    SetInput(
                        id = 3001L,
                        plannedExerciseId = 103L,
                        setNumber = 1,
                        weight = 60.0,
                        reps = 10,
                        rpe = 9.0f,
                        isCompleted = false,
                        volume = 0.0,
                        estimated1RM = 0.0
                    ),
                    SetInput(
                        id = 3002L,
                        plannedExerciseId = 103L,
                        setNumber = 2,
                        weight = 55.0,
                        reps = 10,
                        rpe = 9.0f,
                        isCompleted = false,
                        isAutoGenerated = true,
                        volume = 0.0,
                        estimated1RM = 0.0
                    ),
                    SetInput(
                        id = 3003L,
                        plannedExerciseId = 103L,
                        setNumber = 3,
                        weight = 55.0,
                        reps = 10,
                        rpe = 9.0f,
                        isCompleted = false,
                        isAutoGenerated = true,
                        volume = 0.0,
                        estimated1RM = 0.0
                    )
                ),
                targetDisplay = "→ 60 kg × 10 @ 9",
                progressionPreset = ProgressionPreset.HIT_STANDARD
            )
        )
    )

    private val emptyPageState = WorkoutPageState.empty(date = fixedDate)

    private val perSidePageState = WorkoutPageState(
        date = fixedDate,
        isLoading = false,
        hasWorkout = true,
        workout = activeWorkout,
        totalVolume = 500.0,
        exercises = persistentListOf(
            ExerciseWithSets(
                clientId = "ex_squat_per_side",
                exercise = PlannedExercise(
                    id = 201L,
                    exerciseId = 1L,
                    workoutId = 10L,
                    order = 0,
                    targetSets = 2,
                    targetReps = 5,
                    targetWeight = 100.0,
                    targetRpe = 8.0f,
                    nextSessionTargetWeight = 100.0,
                    nextSessionTargetReps = 5,
                    nextSessionTargetRpe = 8.0f
                ),
                template = squatExercise,
                sets = persistentListOf(
                    SetInput(
                        id = 4001L,
                        plannedExerciseId = 201L,
                        setNumber = 1,
                        weight = 100.0,
                        reps = 5,
                        rpe = 8.0f,
                        isCompleted = true,
                        volume = 500.0,
                        estimated1RM = 116.7
                    ),
                    SetInput(
                        id = 4002L,
                        plannedExerciseId = 201L,
                        setNumber = 2,
                        weight = 100.0,
                        reps = 5,
                        rpe = null,
                        isCompleted = false,
                        volume = 0.0,
                        estimated1RM = 0.0
                    )
                ),
                targetDisplay = "→ 100 kg × 5 @ 8",
                progressionPreset = ProgressionPreset.BLOCK_DEFAULT
            )
        )
    )

    private fun capture(
        name: String,
        dark: Boolean,
        state: WorkoutPageState,
        isToday: Boolean = true,
        expandedClientId: String? = "ex_squat_1",
        activeFocusTarget: FocusTarget? = null,
        activeInput: ActiveInputTarget? = null,
        collapseCardNamed: String? = null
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
                        activeInputFlow = remember { MutableStateFlow(activeInput) },
                        activeFocusTarget = activeFocusTarget,
                        isToday = isToday,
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
        // Den første uafsluttede kort åbnes ved indgang (R3:UX-004a); et tryk lukker det, som brugeren gør.
        collapseCardNamed?.let { name ->
            compose.waitForIdle()
            compose.onNode(hasText(name) and hasClickAction()).performClick()
            // Ripple og indikator fader over flere frames; ellers fanges et halvt tryk i goldens.
            compose.mainClock.advanceTimeBy(1_000)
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
    fun `workout session editing dark`() = capture(
        "workout-session-editing-dark",
        dark = true,
        state = activePageState,
        activeFocusTarget = FocusTarget(exerciseId = 101L, setNumber = 2, reveal = false),
        activeInput = ActiveInputTarget(
            exerciseId = 101L,
            setId = 1002L,
            type = AdjustType.WEIGHT,
            currentValue = "140"
        )
    )

    @Test
    fun `workout session editing light`() = capture(
        "workout-session-editing-light",
        dark = false,
        state = activePageState,
        activeFocusTarget = FocusTarget(exerciseId = 101L, setNumber = 2, reveal = false),
        activeInput = ActiveInputTarget(
            exerciseId = 101L,
            setId = 1002L,
            type = AdjustType.WEIGHT,
            currentValue = "140"
        )
    )

    @Test
    fun `workout session collapsed dark`() =
        capture(
            "workout-session-collapsed-dark",
            dark = true,
            state = activePageState,
            isToday = true,
            expandedClientId = null,
            collapseCardNamed = "Squat"
        )

    @Test
    fun `workout session collapsed light`() =
        capture(
            "workout-session-collapsed-light",
            dark = false,
            state = activePageState,
            isToday = true,
            expandedClientId = null,
            collapseCardNamed = "Squat"
        )

    @Test
    fun `workout session empty dark`() =
        capture("workout-session-empty-dark", dark = true, state = emptyPageState, isToday = false)

    @Test
    fun `workout session empty light`() =
        capture("workout-session-empty-light", dark = false, state = emptyPageState, isToday = false)

    @Test
    fun `workout session per side dark`() = capture(
        "workout-session-per-side-dark",
        dark = true,
        state = perSidePageState,
        expandedClientId = "ex_squat_per_side"
    )

    @Test
    fun `workout session per side light`() = capture(
        "workout-session-per-side-light",
        dark = false,
        state = perSidePageState,
        expandedClientId = "ex_squat_per_side"
    )

    @Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 1.3f)
    @Test
    fun `workout session collapsed large font light`() = capture(
        "workout-session-collapsed-large-font-light",
        dark = false,
        state = activePageState,
        expandedClientId = null,
        collapseCardNamed = "Squat"
    )

    @Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 1.3f)
    @Test
    fun `workout session collapsed large font dark`() = capture(
        "workout-session-collapsed-large-font-dark",
        dark = true,
        state = activePageState,
        expandedClientId = null,
        collapseCardNamed = "Squat"
    )

    @Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 2.0f)
    @Test
    fun `workout session collapsed 2x light`() = capture(
        "workout-session-collapsed-2x-light",
        dark = false,
        state = activePageState,
        expandedClientId = null,
        collapseCardNamed = "Squat"
    )

    @Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 2.0f)
    @Test
    fun `workout session collapsed 2x dark`() = capture(
        "workout-session-collapsed-2x-dark",
        dark = true,
        state = activePageState,
        expandedClientId = null,
        collapseCardNamed = "Squat"
    )
}
