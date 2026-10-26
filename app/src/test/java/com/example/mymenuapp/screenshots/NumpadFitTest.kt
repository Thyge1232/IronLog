package com.example.mymenuapp.screenshots

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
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
import com.example.mymenuapp.ui.components.CustomNumpad
import com.example.mymenuapp.ui.components.NumpadConfig
import com.example.mymenuapp.ui.screens.training.log.ActiveInputTarget
import com.example.mymenuapp.ui.screens.training.log.AdjustType
import com.example.mymenuapp.ui.screens.training.log.ExerciseWithSets
import com.example.mymenuapp.ui.screens.training.log.WorkoutPageState
import com.example.mymenuapp.ui.screens.training.log.WorkoutSessionScreen
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.example.mymenuapp.ui.theme.SetRowHeight
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/** #44-fit-gate: numpad'ens overkant skal ligge under tredje sæt-række ved fontScale 1.3.
 *  NumpadOverlay er private i WorkoutCalendarScreen; her måles samme lag med den rigtige CustomNumpad. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 1.3f)
class NumpadFitTest {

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

    private val workout = PlannedWorkout(
        id = 10L,
        scheduledDate = fixedDate,
        programId = 1L,
        dayId = 1L,
        dayType = "LOWER 1 - SQUAT",
        isCompleted = false
    )

    private fun setInput(id: Long, number: Int, weight: Double) = SetInput(
        id = id,
        plannedExerciseId = 101L,
        setNumber = number,
        weight = weight,
        reps = 5,
        rpe = 8.0f,
        isCompleted = false,
        volume = 0.0,
        estimated1RM = 0.0
    )

    private val pageState = WorkoutPageState(
        date = fixedDate,
        isLoading = false,
        hasWorkout = true,
        workout = workout,
        totalVolume = 0.0,
        exercises = persistentListOf(
            ExerciseWithSets(
                clientId = "ex_squat_1",
                exercise = PlannedExercise(
                    id = 101L,
                    exerciseId = 1L,
                    workoutId = 10L,
                    order = 0,
                    targetSets = 3,
                    targetReps = 5,
                    targetWeight = 140.0,
                    targetRpe = 8.0f
                ),
                template = squatExercise,
                sets = persistentListOf(
                    setInput(id = 1001L, number = 1, weight = 140.0),
                    setInput(id = 1002L, number = 2, weight = 145.0),
                    setInput(id = 1003L, number = 3, weight = 150.0)
                ),
                blockBest1RM = 160.0,
                historicalBest1RM = 170.0,
                targetDisplay = "→ 140×5 @8",
                progressionPreset = ProgressionPreset.BLOCK_DEFAULT
            )
        )
    )

    private fun renderAndOpenNumpad(dark: Boolean) {
        val activeInput = MutableStateFlow<ActiveInputTarget?>(null)
        compose.setContent {
            val input by activeInput.collectAsState()
            val expandedStates = remember {
                mutableStateMapOf<String, Boolean>().apply { put("ex_squat_1", true) }
            }
            IronLogTheme(darkTheme = dark) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    Box(Modifier.fillMaxSize()) {
                        WorkoutSessionScreen(
                            pageState = pageState,
                            activeInputFlow = activeInput,
                            activeFocusTarget = null,
                            isToday = true,
                            onCellTap = { exerciseId, setId, type, value ->
                                activeInput.value = ActiveInputTarget(exerciseId, setId, type, value)
                            },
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
                        input?.let { active ->
                            CustomNumpad(
                                config = NumpadConfig(
                                    decimalSeparatorEnabled = true,
                                    contextStepAdd = "+2.5",
                                    contextStepSub = "-2.5",
                                    echoLabel = "KG",
                                    echoValue = active.currentValue,
                                    echoContext = "Squat · Set 3",
                                    nextLabel = "Next set",
                                    onKeyPress = {},
                                    onBackspace = {},
                                    onContextAdd = {},
                                    onContextSub = {},
                                    onNext = {},
                                    onDone = {}
                                ),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .testTag("numpad")
                            )
                        }
                    }
                }
            }
        }
        compose.onNodeWithContentDescription("Edit weight, currently 150").performClick()
        compose.waitForIdle()
    }

    private fun assertNumpadClearsThirdSet() {
        val root = compose.onRoot().getUnclippedBoundsInRoot()
        val numpad = compose.onNodeWithTag("numpad").getUnclippedBoundsInRoot()
        val thirdWeightCell = compose
            .onNodeWithContentDescription("Edit weight, currently 150")
            .getUnclippedBoundsInRoot()
        val thirdRowBottom = thirdWeightCell.bottom + (SetRowHeight - thirdWeightCell.height) / 2

        assertTrue(
            "numpad bund ${numpad.bottom.value}dp > root bund ${root.bottom.value}dp " +
                "(root ${root.height.value}dp, numpad top ${numpad.top.value}dp)",
            numpad.bottom.value <= root.bottom.value + 0.5f
        )
        assertTrue(
            "tredje sæt-række bund ${thirdRowBottom.value}dp > numpad top ${numpad.top.value}dp " +
                "(numpad bund ${numpad.bottom.value}dp, root ${root.height.value}dp)",
            thirdRowBottom.value <= numpad.top.value + 0.5f
        )
    }

    @Test
    fun `numpad and three set row fit at w393 light`() {
        renderAndOpenNumpad(dark = false)
        compose.onRoot().captureRoboImage("src/test/screenshots/numpad-fit-873-light.png")
        assertNumpadClearsThirdSet()
    }

    @Test
    fun `numpad and three set row fit at w393 dark`() {
        renderAndOpenNumpad(dark = true)
        compose.onRoot().captureRoboImage("src/test/screenshots/numpad-fit-873-dark.png")
        assertNumpadClearsThirdSet()
    }

    @Config(sdk = [34], qualifiers = "w360dp-h640dp-440dpi", fontScale = 1.3f)
    @Test
    fun `numpad and three set row at w360 light`() {
        renderAndOpenNumpad(dark = false)
        compose.onRoot().captureRoboImage("src/test/screenshots/numpad-fit-640-light.png")
    }

    @Config(sdk = [34], qualifiers = "w360dp-h640dp-440dpi", fontScale = 1.3f)
    @Test
    fun `numpad and three set row at w360 dark`() {
        renderAndOpenNumpad(dark = true)
        compose.onRoot().captureRoboImage("src/test/screenshots/numpad-fit-640-dark.png")
    }
}
