package com.example.ironlog.screenshots

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.ironlog.data.models.EquipmentType
import com.example.ironlog.data.models.Exercise
import com.example.ironlog.data.models.MuscleGroup
import com.example.ironlog.data.models.PlannedExercise
import com.example.ironlog.data.models.PlannedWorkout
import com.example.ironlog.data.models.SetInput
import com.example.ironlog.domain.BlockType
import com.example.ironlog.domain.ProgressionPreset
import com.example.ironlog.nav.FinishWorkoutBar
import com.example.ironlog.nav.RestTimerBar
import com.example.ironlog.nav.WorkoutLogTopBar
import com.example.ironlog.ui.components.CustomNumpad
import com.example.ironlog.ui.components.WindowLayoutMode
import com.example.ironlog.ui.components.rememberWindowLayoutMode
import com.example.ironlog.ui.components.formatPeriodizationTag
import com.example.ironlog.ui.screens.training.log.ActiveInputTarget
import com.example.ironlog.ui.screens.training.log.ExerciseWithSets
import com.example.ironlog.ui.screens.training.log.ScaffoldUiState
import com.example.ironlog.ui.screens.training.log.WorkoutPageState
import com.example.ironlog.ui.screens.training.log.WorkoutSessionScreen
import com.example.ironlog.ui.screens.training.log.numpadConfigFor
import com.example.ironlog.ui.screens.training.log.numpadEchoContext
import com.example.ironlog.ui.theme.IronLogTheme
import com.example.ironlog.ui.theme.SetRowHeight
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

// 3-button navigation takes 48dp and gesture navigation 24dp; the worst inset must be included.
private val navigationBarInset = 48.dp

// Numpad top must sit below the third set row; the shell hides both rest and finish bars while the numpad is open, so the fixture shows the same bottom the user sees.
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

    private fun setInput(id: Long, number: Int, weight: Double, completed: Boolean = false) = SetInput(
        id = id,
        plannedExerciseId = 101L,
        setNumber = number,
        weight = weight,
        reps = 5,
        rpe = if (completed) 8.0f else null,
        isCompleted = completed,
        volume = if (completed) weight * 5 else 0.0,
        estimated1RM = if (completed) weight * 1.17 else 0.0
    )

    private val pageState = WorkoutPageState(
        date = fixedDate,
        isLoading = false,
        hasWorkout = true,
        workout = workout,
        totalVolume = 700.0,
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
                    setInput(id = 1001L, number = 1, weight = 140.0, completed = true),
                    setInput(id = 1002L, number = 2, weight = 145.0),
                    setInput(id = 1003L, number = 3, weight = 150.0)
                ),
                blockBest1RM = 160.0,
                historicalBest1RM = 170.0,
                targetDisplay = "→ 140 kg × 5 @ 8",
                progressionPreset = ProgressionPreset.BLOCK_DEFAULT
            )
        )
    )

    // @param barsVisible true only when the numpad is closed; the shell hides both bars while it is open.
    private fun render(
        dark: Boolean,
        openNumpad: Boolean,
        warning: Boolean = false,
        barsVisible: Boolean = false
    ) {
        val activeInput = MutableStateFlow<ActiveInputTarget?>(null)
        compose.setContent {
            val input by activeInput.collectAsState()
            val expandedStates = remember {
                mutableStateMapOf<String, Boolean>().apply { put("ex_squat_1", true) }
            }
            IronLogTheme(darkTheme = dark) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    // When the finish bar is shown it adds the system inset itself (the shell does the same); otherwise the inset is the content bottom, like navInsetFloor in the shell.
                    Column(
                        Modifier
                            .fillMaxSize()
                            .padding(bottom = if (barsVisible) 0.dp else navigationBarInset)
                    ) {
                        WorkoutLogTopBar(
                            title = "Upper/Lower Squat",
                            subtitle = formatPeriodizationTag(
                                BlockType.INTENSIFICATION.displayName,
                                weekInBlock = 3
                            ) + " · Today · LOWER 1 - SQUAT",
                            state = ScaffoldUiState(
                                hasActiveWorkout = true,
                                isExerciseCardExpanded = true,
                                isNumpadOpen = input != null,
                                currentPageDate = fixedDate,
                                currentPageIsToday = true,
                                currentPageDayType = "LOWER 1 - SQUAT"
                            ),
                            // The shell computes canFinish from loggedSetCount, not from bar visibility: the fixture has one logged set, also while the numpad covers the bar.
                            canFinish = true,
                            onSettingsClick = {},
                            onFinishClick = {},
                            onEditTargetsClick = {},
                            onEditSetsClick = {},
                            onDeleteClick = {}
                        )
                        val layoutMode = rememberWindowLayoutMode()
                        val isLandscapeDock = layoutMode == WindowLayoutMode.LandscapeSideDock
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            Box(
                                Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .testTag("contentArea")
                            ) {
                                WorkoutSessionScreen(
                                    pageState = pageState,
                                    activeInputFlow = activeInput,
                                    activeFocusTarget = null,
                                    isToday = true,
                                    today = fixedDate,
                                    onCellTap = { exerciseId, setId, type, value ->
                                        activeInput.value = ActiveInputTarget(
                                            exerciseId = exerciseId,
                                            setId = setId,
                                            type = type,
                                            currentValue = value,
                                            weightEcho = warning
                                        )
                                    },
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
                                if (!isLandscapeDock) {
                                    input?.let { active ->
                                        CustomNumpad(
                                            // Same config as the production shell so "Log V"/"Next" and the warning cannot diverge from the pad users see.
                                            config = numpadConfigFor(
                                                input = active,
                                                echoContext = numpadEchoContext(active, pageState.exercises),
                                                onKeyPress = {},
                                                onBackspace = {},
                                                onContextAdd = {},
                                                onContextSub = {},
                                                onNext = {},
                                                onDone = {},
                                                onCancel = {}
                                            ),
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .testTag("numpad")
                                        )
                                    }
                                }
                            }
                            if (isLandscapeDock) {
                                input?.let { active ->
                                    CustomNumpad(
                                        config = numpadConfigFor(
                                            input = active,
                                            echoContext = numpadEchoContext(active, pageState.exercises),
                                            onKeyPress = {},
                                            onBackspace = {},
                                            onContextAdd = {},
                                            onContextSub = {},
                                            onNext = {},
                                            onDone = {},
                                            onCancel = {}
                                        ),
                                        layoutMode = layoutMode,
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .testTag("numpad")
                                    )
                                }
                            }
                        }
                        if (barsVisible) {
                            RestTimerBar(
                                secondsRemaining = 102,
                                selectedDuration = 150,
                                onPresetSelected = {},
                                onAdd30 = {},
                                onSkip = {}
                            )
                            FinishWorkoutBar(
                                loggedSetCount = 1,
                                onFinish = {},
                                applyNavigationPadding = true
                            )
                        }
                    }
                }
            }
        }
        if (openNumpad) {
            compose.onNodeWithContentDescription("Edit weight, currently 150", substring = true)
                .performScrollTo()
                .performClick()
        }
        compose.waitForIdle()
    }

    // The numpad sits in the content area, and the whole third set row is above it.
    private fun assertNumpadClearsThirdSet() {
        val root = compose.onRoot().getUnclippedBoundsInRoot()
        val content = compose.onNodeWithTag("contentArea").getUnclippedBoundsInRoot()
        val numpad = compose.onNodeWithTag("numpad").getUnclippedBoundsInRoot()
        val thirdWeightCell = compose
            .onNodeWithContentDescription("Edit weight, currently 150", substring = true)
            .getUnclippedBoundsInRoot()
        val cellInset = (SetRowHeight - (thirdWeightCell.bottom - thirdWeightCell.top)) / 2
        val rowTop = thirdWeightCell.top - cellInset
        val rowBottom = thirdWeightCell.bottom + cellInset
        val freeBand = numpad.top - content.top

        assertTrue(
            "numpad bund ${numpad.bottom.value}dp > indholdets bund ${content.bottom.value}dp",
            numpad.bottom.value <= content.bottom.value + 0.5f
        )
        assertTrue(
            "indholdet slutter ${content.bottom.value}dp; barerne må ikke ligge under pad'en",
            content.bottom.value >= root.bottom.value - navigationBarInset.value - 0.5f
        )
        assertTrue(
            "tredje sæt-række bund ${rowBottom.value}dp > numpad top ${numpad.top.value}dp " +
                "(frit bånd over numpad ${freeBand.value}dp)",
            rowBottom.value <= numpad.top.value + 0.5f
        )
        assertTrue(
            "tredje sæt-række top ${rowTop.value}dp < indholdets top ${content.top.value}dp",
            rowTop.value >= content.top.value - 0.5f
        )
        assertTrue(
            "frit bånd over numpad ${freeBand.value}dp < sæt-rækkehøjde ${SetRowHeight.value}dp",
            freeBand.value + 0.5f >= SetRowHeight.value
        )
    }

    // At 1.5/2.0 the band above the pad is measured: it must fit one set row, and the pad must stay inside the content area above the system inset.
    private fun assertNumpadInsideContent() {
        val root = compose.onRoot().getUnclippedBoundsInRoot()
        val content = compose.onNodeWithTag("contentArea").getUnclippedBoundsInRoot()
        val numpad = compose.onNodeWithTag("numpad").getUnclippedBoundsInRoot()
        val freeBand = numpad.top - content.top

        assertTrue(
            "numpad bund ${numpad.bottom.value}dp > indholdets bund ${content.bottom.value}dp " +
                "ved fontScale ${compose.density.fontScale}",
            numpad.bottom.value <= content.bottom.value + 0.5f
        )
        assertTrue(
            "frit bånd over numpad ${freeBand.value}dp < sæt-rækkehøjde ${SetRowHeight.value}dp " +
                "ved fontScale ${compose.density.fontScale}",
            freeBand.value + 0.5f >= SetRowHeight.value
        )
        assertTrue(
            "indholdet slutter ${content.bottom.value}dp; systeminset'en på " +
                "${navigationBarInset.value}dp mangler, eller en bar ligger under pad'en",
            content.bottom.value >= root.bottom.value - navigationBarInset.value - 0.5f
        )
    }

    @Test
    fun `numpad and three set row fit at w393 light`() {
        render(dark = false, openNumpad = true)
        compose.onRoot().captureRoboImage("src/test/screenshots/numpad-fit-873-light.png")
        assertNumpadClearsThirdSet()
    }

    @Test
    fun `numpad and three set row fit at w393 dark`() {
        render(dark = true, openNumpad = true)
        compose.onRoot().captureRoboImage("src/test/screenshots/numpad-fit-873-dark.png")
        assertNumpadClearsThirdSet()
    }

    @Config(sdk = [34], qualifiers = "w360dp-h640dp-440dpi", fontScale = 1.3f)
    @Test
    fun `numpad and three set row at w360 light`() {
        render(dark = false, openNumpad = true)
        compose.onRoot().captureRoboImage("src/test/screenshots/numpad-fit-640-light.png")
        assertNumpadClearsThirdSet()
    }

    @Config(sdk = [34], qualifiers = "w360dp-h640dp-440dpi", fontScale = 1.3f)
    @Test
    fun `numpad and three set row at w360 dark`() {
        render(dark = true, openNumpad = true)
        compose.onRoot().captureRoboImage("src/test/screenshots/numpad-fit-640-dark.png")
        assertNumpadClearsThirdSet()
    }

    // The weight warning makes the pad taller; the list must reserve its line too.
    @Config(sdk = [34], qualifiers = "w360dp-h640dp-440dpi", fontScale = 1.3f)
    @Test
    fun `weight warning does not push the third set under the numpad at w360 light`() {
        render(dark = false, openNumpad = true, warning = true)
        compose.onRoot().captureRoboImage("src/test/screenshots/numpad-fit-640-warning-light.png")
        assertNumpadClearsThirdSet()
    }

    @Config(sdk = [34], qualifiers = "w360dp-h640dp-440dpi", fontScale = 1.3f)
    @Test
    fun `weight warning does not push the third set under the numpad at w360 dark`() {
        render(dark = true, openNumpad = true, warning = true)
        compose.onRoot().captureRoboImage("src/test/screenshots/numpad-fit-640-warning-dark.png")
        assertNumpadClearsThirdSet()
    }

    @Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 1.5f)
    @Test
    fun `numpad stays inside the content area at 1_5`() {
        render(dark = false, openNumpad = true)
        assertNumpadInsideContent()
    }

    @Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 2.0f)
    @Test
    fun `numpad stays inside the content area at 2_0`() {
        render(dark = true, openNumpad = true)
        assertNumpadInsideContent()
    }

    @Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 2.0f)
    @Test
    fun `today shell at 2x light`() {
        render(dark = false, openNumpad = false, barsVisible = true)
        compose.onRoot().captureRoboImage("src/test/screenshots/shell-today-2x-light.png")
    }

    @Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 2.0f)
    @Test
    fun `today shell at 2x dark`() {
        render(dark = true, openNumpad = false, barsVisible = true)
        compose.onRoot().captureRoboImage("src/test/screenshots/shell-today-2x-dark.png")
    }

    private fun assertLandscapeSideDock() {
        val content = compose.onNodeWithTag("contentArea").getUnclippedBoundsInRoot()
        val numpad = compose.onNodeWithTag("numpad").getUnclippedBoundsInRoot()
        val dockWidth = numpad.right - numpad.left
        val visibleHeight = content.bottom - content.top

        assertTrue(
            "landscape side-dock width ${dockWidth.value}dp must be 304dp",
            kotlin.math.abs(dockWidth.value - 304f) <= 1f
        )
        assertTrue(
            "content right ${content.right.value}dp overlaps side-dock left ${numpad.left.value}dp",
            content.right.value <= numpad.left.value + 0.5f
        )
        assertTrue(
            "visible content height ${visibleHeight.value}dp must be >= 56dp",
            visibleHeight.value >= 56f
        )
    }

    @Config(sdk = [34], qualifiers = "w800dp-h360dp-440dpi")
    @Test
    fun `numpad landscape 304dp light`() {
        render(dark = false, openNumpad = true)
        compose.onRoot().captureRoboImage("src/test/screenshots/numpad-landscape-304dp-light.png")
        assertLandscapeSideDock()
    }

    @Config(sdk = [34], qualifiers = "w800dp-h360dp-440dpi")
    @Test
    fun `numpad landscape 304dp dark`() {
        render(dark = true, openNumpad = true)
        compose.onRoot().captureRoboImage("src/test/screenshots/numpad-landscape-304dp-dark.png")
        assertLandscapeSideDock()
    }
}
