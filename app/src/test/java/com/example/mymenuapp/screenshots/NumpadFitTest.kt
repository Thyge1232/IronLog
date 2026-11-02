package com.example.mymenuapp.screenshots

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.nav.FinishWorkoutBar
import com.example.mymenuapp.nav.RestTimerBar
import com.example.mymenuapp.ui.components.CompactIndustrialTopBar
import com.example.mymenuapp.ui.components.CustomNumpad
import com.example.mymenuapp.ui.components.NumpadConfig
import com.example.mymenuapp.ui.screens.training.log.ActiveInputTarget
import com.example.mymenuapp.ui.screens.training.log.AdjustType
import com.example.mymenuapp.ui.screens.training.log.ExerciseWithSets
import com.example.mymenuapp.ui.screens.training.log.WorkoutPageState
import com.example.mymenuapp.ui.screens.training.log.WorkoutSessionScreen
import com.example.mymenuapp.ui.screens.training.log.WEIGHT_ECHO_WARNING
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

/** #44-fit-gate: numpad'ens overkant skal ligge under tredje sæt-række, også med hviletimer-bar.
 *  NumpadOverlay er private i WorkoutCalendarScreen; her måles samme lag med den rigtige CustomNumpad.
 *  #90/K4: ved fontScale 1,5 og 2,0 måles den rigtige RestTimerBar, fordi 56.dp-antagelsen er for lav der. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 1.3f)
class NumpadFitTest {

    @get:Rule
    val compose = createComposeRule()

    private val fixedDate = LocalDate.of(2026, 8, 27)

    // The app embeds WorkoutSessionScreen between the top bar and the two bottom bars; the nav is
    // hidden while a card is expanded, so timer + finish + system inset consume the window bottom.
    // Only the 1,3-goldens use these constants; 1,5/2,0 measure the composed bars instead.
    private val topBarHeight = 56.dp       // CompactIndustrialTopBar.kt:40
    private val timerBarHeight = 56.dp     // ScaffoldBars.kt RestTimerBar heightIn(min = 56.dp)
    private val finishBarHeight = 68.dp    // ScaffoldBars.kt FinishWorkoutBar (52 + 8 + 8)

    // WindowInsets-læsning kræver composition, så værdien fanges i render() til brug i assertionen.
    private var navigationBarInsetDp = 0.dp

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
                targetDisplay = "→ 140 kg × 5 @ 8",
                progressionPreset = ProgressionPreset.BLOCK_DEFAULT
            )
        )
    )

    private fun renderAndOpenNumpad(dark: Boolean) = render(dark = dark, openNumpad = true)

    private fun render(dark: Boolean, openNumpad: Boolean, warning: Boolean = false) {
        val activeInput = MutableStateFlow<ActiveInputTarget?>(null)
        // #92e: the finish bar is hidden while the numpad is open, so the warning fixture measures
        // the room the real screen has; the older fixtures keep it to stay conservative.
        val finishBar = if (warning) 0.dp else finishBarHeight
        compose.setContent {
            val input by activeInput.collectAsState()
            val expandedStates = remember {
                mutableStateMapOf<String, Boolean>().apply { put("ex_squat_1", true) }
            }
            IronLogTheme(darkTheme = dark) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                    navigationBarInsetDp = navInset
                    // Real layer: what the app leaves between the top bar and the bars at the bottom.
                    Box(
                        Modifier
                            .fillMaxSize()
                            .padding(
                                top = topBarHeight,
                                bottom = timerBarHeight + finishBar + navInset
                            )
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
                        input?.let { active ->
                            CustomNumpad(
                                config = NumpadConfig(
                                    decimalSeparatorEnabled = true,
                                    contextStepAdd = "+2.5",
                                    contextStepSub = "-2.5",
                                    echoLabel = "KG",
                                    echoValue = active.currentValue,
                                    echoContext = "Squat · Set 3",
                                    echoWarning = if (warning) WEIGHT_ECHO_WARNING else null,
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
            }
        }
        if (openNumpad) {
            compose.onNodeWithContentDescription("Edit weight, currently 150", substring = true).performClick()
            compose.waitForIdle()
        }
    }

    /** #90/K4: indholdet reserverer præcis den højde de rigtige bjælker måler, ikke 56.dp. */
    private fun renderWithMeasuredBars(dark: Boolean, openNumpad: Boolean = true) {
        val activeInput = MutableStateFlow<ActiveInputTarget?>(null)
        compose.setContent {
            val input by activeInput.collectAsState()
            val expandedStates = remember {
                mutableStateMapOf<String, Boolean>().apply { put("ex_squat_1", true) }
            }
            var barsHeightPx by remember { mutableStateOf(0) }
            val barsHeight = with(LocalDensity.current) { barsHeightPx.toDp() }
            IronLogTheme(darkTheme = dark) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    Box(Modifier.fillMaxSize()) {
                        Column(Modifier.fillMaxSize()) {
                            // The real top bar grows with the font scale; the 56.dp constant would
                            // hand the content ~30dp it does not have at 2,0.
                            CompactIndustrialTopBar(
                                title = "Workout",
                                subtitle = "Today · LOWER 1 - SQUAT"
                            )
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .testTag("contentArea")
                            ) {
                                WorkoutSessionScreen(
                                    pageState = pageState,
                                    activeInputFlow = activeInput,
                                    activeFocusTarget = null,
                                    isToday = true,
                                    today = fixedDate,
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
                                    onSetExerciseRestSeconds = { _, _ -> },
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
                            Spacer(Modifier.height(barsHeight))
                        }
                        Column(
                            Modifier
                                .align(Alignment.BottomCenter)
                                .onSizeChanged { barsHeightPx = it.height }
                        ) {
                            Box(Modifier.testTag("restTimerBar")) {
                                RestTimerBar(
                                    secondsRemaining = 102,
                                    selectedDuration = 150,
                                    onPresetSelected = {},
                                    onAdd30 = {},
                                    onSkip = {}
                                )
                            }
                            Box(Modifier.testTag("finishBar")) {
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
        }
        if (openNumpad) {
            compose.onNodeWithContentDescription("Edit weight, currently 150", substring = true).performClick()
        }
        compose.waitForIdle()
    }

    /** Numpad og timer skal begge ligge mellem topbaren og finish-baren uden at dække hinanden. */
    private fun assertNumpadFitsBetweenBars() {
        val content = compose.onNodeWithTag("contentArea").getUnclippedBoundsInRoot()
        val numpad = compose.onNodeWithTag("numpad").getUnclippedBoundsInRoot()
        val timerBar = compose.onNodeWithTag("restTimerBar").getUnclippedBoundsInRoot()
        val finishBar = compose.onNodeWithTag("finishBar").getUnclippedBoundsInRoot()
        val scale = compose.density.fontScale

        // Wiring guards: the pad lives in the content area and the bars stack, so these two hold
        // by construction. They catch a fixture that put the pad outside the content area.
        assertTrue(
            "numpad bund ${numpad.bottom.value}dp > timerbar top ${timerBar.top.value}dp",
            numpad.bottom.value <= timerBar.top.value + 0.5f
        )
        assertTrue(
            "timerbar bund ${timerBar.bottom.value}dp > finish-bar top ${finishBar.top.value}dp",
            timerBar.bottom.value <= finishBar.top.value + 0.5f
        )

        // The measurement: one whole set row must stay above the pad. The band is content height
        // minus the pad, so a taller RestTimerBar at 1,5/2,0 shrinks it and turns this red — the
        // fixed 56.dp in the 1,3 fixture could not.
        val freeBand = numpad.top - content.top
        assertTrue(
            "frit bånd over numpad ${freeBand.value}dp < sæt-rækkehøjde ${SetRowHeight.value}dp " +
                "ved fontScale $scale (indhold ${content.height.value}dp, " +
                "timerbar ${timerBar.height.value}dp, finish-bar ${finishBar.height.value}dp)",
            freeBand.value + 0.5f >= SetRowHeight.value
        )
        assertTrue(
            "RestTimerBar måler ${timerBar.height.value}dp ved fontScale $scale; " +
                "testen skulle måle den hævede bar, ikke 56.dp",
            timerBar.height.value > 56f
        )
    }

    private fun assertNumpadClearsThirdSet(finishBarVisible: Boolean = true) {
        val root = compose.onRoot().getUnclippedBoundsInRoot()
        val numpad = compose.onNodeWithTag("numpad").getUnclippedBoundsInRoot()
        val thirdWeightCell = compose
            .onNodeWithContentDescription("Edit weight, currently 150", substring = true)
            .getUnclippedBoundsInRoot()
        val cellInset = (SetRowHeight - (thirdWeightCell.bottom - thirdWeightCell.top)) / 2
        val rowTop = thirdWeightCell.top - cellInset
        val rowBottom = thirdWeightCell.bottom + cellInset
        val finishBar = if (finishBarVisible) finishBarHeight else 0.dp
        val contentBottom = root.bottom - timerBarHeight - finishBar - navigationBarInsetDp
        val contentTop = topBarHeight
        // Numpad'en dækker indholdsarealet; rækken skal ligge i båndet mellem topbaren og pad'ens overkant.
        val freeBand = numpad.top - contentTop

        assertTrue(
            "numpad bund ${numpad.bottom.value}dp > indholdets bund ${contentBottom.value}dp " +
                "(root ${(root.bottom - root.top).value}dp, numpad top ${numpad.top.value}dp)",
            numpad.bottom.value <= contentBottom.value + 0.5f
        )
        assertTrue(
            "tredje sæt-række bund ${rowBottom.value}dp > numpad top ${numpad.top.value}dp " +
                "(frit bånd over numpad ${freeBand.value}dp)",
            rowBottom.value <= numpad.top.value + 0.5f
        )
        assertTrue(
            "tredje sæt-række top ${rowTop.value}dp < indholdets top ${contentTop.value}dp",
            rowTop.value >= contentTop.value - 0.5f
        )
        assertTrue(
            "frit bånd over numpad ${freeBand.value}dp < sæt-rækkehøjde ${SetRowHeight.value}dp",
            freeBand.value + 0.5f >= SetRowHeight.value
        )
    }

    /** IL-141: som assertNumpadClearsThirdSet, men båndet er den målte indholdsflade mellem de rigtige bjælker. */
    private fun assertNumpadClearsThirdSetWithMeasuredBars() {
        val content = compose.onNodeWithTag("contentArea").getUnclippedBoundsInRoot()
        val numpad = compose.onNodeWithTag("numpad").getUnclippedBoundsInRoot()
        val cell = compose
            .onNodeWithContentDescription("Edit weight, currently 150", substring = true)
            .getUnclippedBoundsInRoot()
        val cellInset = (SetRowHeight - (cell.bottom - cell.top)) / 2
        val rowTop = cell.top - cellInset
        val rowBottom = cell.bottom + cellInset

        assertTrue(
            "tredje sæt-række bund ${rowBottom.value}dp > numpad top ${numpad.top.value}dp " +
                "ved fontScale ${compose.density.fontScale}",
            rowBottom.value <= numpad.top.value + 0.5f
        )
        assertTrue(
            "tredje sæt-række top ${rowTop.value}dp < indholdets top ${content.top.value}dp",
            rowTop.value >= content.top.value - 0.5f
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
        assertNumpadClearsThirdSet()
    }

    @Config(sdk = [34], qualifiers = "w360dp-h640dp-440dpi", fontScale = 1.3f)
    @Test
    fun `numpad and three set row at w360 dark`() {
        renderAndOpenNumpad(dark = true)
        compose.onRoot().captureRoboImage("src/test/screenshots/numpad-fit-640-dark.png")
        assertNumpadClearsThirdSet()
    }

    /** K3-04: the weight warning makes the pad taller; the list must reserve its line too. */
    @Config(sdk = [34], qualifiers = "w360dp-h640dp-440dpi", fontScale = 1.3f)
    @Test
    fun `weight warning does not push the third set under the numpad at w360 light`() {
        render(dark = false, openNumpad = true, warning = true)
        compose.onRoot().captureRoboImage("src/test/screenshots/numpad-fit-640-warning-light.png")
        assertNumpadClearsThirdSet(finishBarVisible = false)
    }

    @Config(sdk = [34], qualifiers = "w360dp-h640dp-440dpi", fontScale = 1.3f)
    @Test
    fun `weight warning does not push the third set under the numpad at w360 dark`() {
        render(dark = true, openNumpad = true, warning = true)
        compose.onRoot().captureRoboImage("src/test/screenshots/numpad-fit-640-warning-dark.png")
        assertNumpadClearsThirdSet(finishBarVisible = false)
    }

    @Test
    fun `numpad clears third set with measured bars at 1_3 w393`() {
        renderWithMeasuredBars(dark = false)
        assertNumpadClearsThirdSetWithMeasuredBars()
    }

    @Config(sdk = [34], qualifiers = "w360dp-h640dp-440dpi", fontScale = 1.3f)
    @Test
    fun `numpad clears third set with measured bars at 1_3 w360`() {
        renderWithMeasuredBars(dark = false)
        assertNumpadClearsThirdSetWithMeasuredBars()
    }

    @Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 1.5f)
    @Test
    fun `numpad fits above the real timer bar at 1_5`() {
        renderWithMeasuredBars(dark = false)
        assertNumpadFitsBetweenBars()
    }

    @Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 2.0f)
    @Test
    fun `numpad fits above the real timer bar at 2_0`() {
        renderWithMeasuredBars(dark = true)
        assertNumpadFitsBetweenBars()
    }

    @Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 2.0f)
    @Test
    fun `today shell at 2x light`() {
        renderWithMeasuredBars(dark = false, openNumpad = false)
        compose.onRoot().captureRoboImage("src/test/screenshots/shell-today-2x-light.png")
    }

    @Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 2.0f)
    @Test
    fun `today shell at 2x dark`() {
        renderWithMeasuredBars(dark = true, openNumpad = false)
        compose.onRoot().captureRoboImage("src/test/screenshots/shell-today-2x-dark.png")
    }
}
