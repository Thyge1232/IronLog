package com.example.mymenuapp.nav

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.ui.components.LocalBottomBarPadding
import com.example.mymenuapp.ui.screens.training.log.ExerciseWithSets
import com.example.mymenuapp.ui.screens.training.log.ProgramPeriodization
import com.example.mymenuapp.ui.screens.training.log.ScaffoldUiState
import com.example.mymenuapp.ui.screens.training.log.WorkoutPageState
import com.example.mymenuapp.ui.theme.ActionShape
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.collections.immutable.persistentListOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class ShellBarsScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `bottom nav holds four root tabs`() {
        assertEquals(
            listOf("Today", "Program", "Exercises", "Progress"),
            bottomNavItems.map { it.label }
        )
        assertEquals(
            listOf<Any>(
                Screen.WorkoutUnified,
                Screen.ProgramList,
                Screen.ExerciseLibrary(isSelectionMode = false),
                Screen.Analytics
            ),
            bottomNavItems.map { it.route }
        )
    }

    @Test
    fun `bottom nav stays off settings backup ai export and program overview`() {
        assertEquals(
            listOf(
                Screen.Settings::class,
                Screen.Backup::class,
                Screen.AiExport::class,
                Screen.ProgramOverview::class
            ),
            bottomNavHiddenScreens
        )
        assertFalse(
            bottomNavVisible(
                isOnStandaloneScreen = true,
                isOnEditExercise = false,
                isOnBuilderGraph = false,
                builderNavHidden = false,
                isExerciseCardExpanded = false
            )
        )
    }

    @Test
    fun `bottom nav keeps the builder and height-adaptive expanded card rules`() {
        assertFalse(bottomNavVisible(false, true, false, false, false))
        assertFalse(bottomNavVisible(false, false, true, false, false))
        assertFalse(bottomNavVisible(false, false, true, true, false))
        // 873dp >= 620dp & numpad closed -> keeps bottom nav even when card is expanded
        assertTrue(
            bottomNavVisible(
                isOnStandaloneScreen = false,
                isOnEditExercise = false,
                isExerciseCardExpanded = true,
                isNumpadOpen = false,
                effectiveViewportHeight = 873.dp
            )
        )
        // numpad open or compact viewport < 620dp -> hides bottom nav when card is expanded
        assertFalse(
            bottomNavVisible(
                isOnStandaloneScreen = false,
                isOnEditExercise = false,
                isExerciseCardExpanded = true,
                isNumpadOpen = true,
                effectiveViewportHeight = 873.dp
            )
        )
        assertFalse(
            bottomNavVisible(
                isOnStandaloneScreen = false,
                isOnEditExercise = false,
                isExerciseCardExpanded = true,
                isNumpadOpen = false,
                effectiveViewportHeight = 436.dp
            )
        )
        assertTrue(bottomNavVisible(false, false, false, false, false))
    }

    @Test
    fun `finish bar waits until every set is logged and hides while the numpad is open`() {
        assertFalse(finishBarVisible(hasActiveWorkout = true, everySetLogged = false, numpadOpen = false))
        assertTrue(finishBarVisible(hasActiveWorkout = true, everySetLogged = true, numpadOpen = false))
        assertFalse(finishBarVisible(hasActiveWorkout = true, everySetLogged = true, numpadOpen = true))
        assertFalse(finishBarVisible(hasActiveWorkout = false, everySetLogged = true, numpadOpen = false))
    }

    @Test
    fun `hidden bottom nav keeps the system inset under settings content`() {
        compose.setContent {
            IronLogTheme {
                CompositionLocalProvider(
                    LocalBottomBarPadding provides bottomBarContentPadding(
                        onLog = false,
                        showBottomBar = false,
                        scaffoldBottomPadding = 0.dp,
                        navigationBarInset = 48.dp
                    )
                ) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            Text(text = "IronLog 1.0 · closed test")
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(LocalBottomBarPadding.current)
                                    .testTag("settings-footer-inset")
                            )
                        }
                    }
                }
            }
        }
        compose.onNodeWithTag("settings-footer-inset").assertHeightIsEqualTo(48.dp)
    }

    @Test
    fun `finish bar is absent until a set is logged`() {
        compose.setContent {
            IronLogTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    FinishWorkoutBar(loggedSetCount = 0, onFinish = {})
                }
            }
        }
        compose.onNodeWithText("Finish workout").assertDoesNotExist()
    }

    @Test
    fun `finish bar enables once a set is logged`() {
        compose.setContent {
            IronLogTheme {
                FinishWorkoutBar(loggedSetCount = 1, onFinish = {})
            }
        }
        // UX-002: samme 56 dp-handling som hvilebarens knapper i den faste 80 dp-bundplads.
        // Den målte node er knappens ydre boks: 56 dp + 2 × 8 dp luft = 72 dp. En 52 dp-knap
        // giver 68 dp og slap gennem en løs "mindst 56"-tærskel, så højden måles eksakt.
        compose.onNodeWithText("Finish workout").assertIsEnabled()
        val bar = compose.onNodeWithText("Finish workout").getUnclippedBoundsInRoot()
        // The button is PrimaryActionHeight; with 8 dp above and below the bar is 72 dp (UX-002).
        assertEquals(56f, bar.height.value, 0.5f)
    }

    @Test
    fun `logged set count ignores unchecked sets`() {
        val page = WorkoutPageState(
            date = LocalDate.of(2026, 10, 28),
            isLoading = false,
            hasWorkout = true,
            exercises = persistentListOf(
                ExerciseWithSets(
                    clientId = "ex_1",
                    exercise = PlannedExercise(
                        id = 1L,
                        exerciseId = 1L,
                        workoutId = 1L,
                        order = 0,
                        targetSets = 2,
                        targetReps = 5,
                        targetWeight = 100.0,
                        targetRpe = 8f
                    ),
                    template = null,
                    sets = persistentListOf(
                        SetInput(
                            id = 1L,
                            plannedExerciseId = 1L,
                            setNumber = 1,
                            weight = 100.0,
                            reps = 5,
                            rpe = 8f,
                            isCompleted = true,
                            volume = 0.0,
                            estimated1RM = 0.0
                        ),
                        SetInput(
                            id = 2L,
                            plannedExerciseId = 1L,
                            setNumber = 2,
                            weight = 100.0,
                            reps = 5,
                            rpe = 8f,
                            isCompleted = false,
                            volume = 0.0,
                            estimated1RM = 0.0
                        )
                    )
                )
            )
        )
        assertEquals(1, countLoggedSets(page))
        assertEquals(0, countLoggedSets(null))
    }

    @Test
    fun `time button opens the existing rest presets`() {
        var picked = 0
        compose.setContent {
            IronLogTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    RestTimerSample(onPreset = { picked = it })
                }
            }
        }
        compose.onNodeWithText("−30").assertDoesNotExist()
        compose.onNodeWithText("3:00 ▾").performClick()
        compose.onNodeWithText("2:00").performClick()
        assertEquals(120, picked)
    }

    @Test
    fun `skip sits 8dp inside the timer pill`() {
        compose.setContent {
            IronLogTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    RestTimerSample()
                }
            }
        }
        val root = compose.onRoot().getUnclippedBoundsInRoot()
        val skip = compose.onNodeWithText("Skip").getUnclippedBoundsInRoot()
        assertEquals("Skip skal sidde 8dp inde i pillen (12dp kant + 8dp)", 20f, (root.right - skip.right).value, 0.5f)
    }

    @Test
    fun `timer action end radius matches the pill`() {
        val size = Size(100f, 100f)
        val shape = timerActionShape(roundStart = false, roundEnd = true) as RoundedCornerShape
        assertEquals(
            ActionShape.topEnd.toPx(size, compose.density),
            shape.topEnd.toPx(size, compose.density),
            0.01f
        )
        assertEquals(
            ActionShape.topStart.toPx(size, compose.density),
            (timerActionShape(roundStart = true, roundEnd = false) as RoundedCornerShape)
                .topStart.toPx(size, compose.density),
            0.01f
        )
    }

    @Test
    fun `log top bar carries the tab name and the program subtitle`() {
        compose.setContent {
            IronLogTheme { RootTopBarSample() }
        }
        // UX-007/LOGIC-008: samme linjer som appen bygger — ikke en "Hypertrophy · W3", den ikke kan lave.
        compose.onNodeWithText("Today").assertExists()
        compose.onNodeWithText("Upper Lower · Accumulation · Wk 3").assertExists()
        compose.onNodeWithContentDescription("Settings").assertExists()
        compose.onNodeWithContentDescription("More options").assertExists()

        // R5:DS-002: Settings er den yderste handling på Today-baren, som på de øvrige faner.
        // Ikon-noderne (ufusionerede) måles, ikke de 48 dp store knapper.
        val more = compose.onNodeWithContentDescription("More options", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        val settings = compose.onNodeWithContentDescription("Settings", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        assertTrue("Settings skal sidde yderst til højre", settings.left >= more.right)
        assertEquals("K3-07: More options har samme ikonstørrelse som Settings", 22f, more.width.value, 0.5f)
        assertEquals(22f, more.height.value, 0.5f)
    }

    @Test
    fun `top bar viser direkte Done-knap i redigering og live pas-status under aktivt pas`() {
        var doneClicks = 0
        compose.setContent {
            IronLogTheme {
                Column {
                    WorkoutLogTopBar(
                        title = "Today",
                        subtitle = "Upper Lower · Accumulation · Wk 3 · Editing",
                        state = ScaffoldUiState(
                            hasActiveWorkout = false,
                            isCurrentPageCompleted = true,
                            isEditingCompletedSession = true,
                            currentPageIsToday = true
                        ),
                        canFinish = false,
                        onSettingsClick = {},
                        onFinishClick = {},
                        onEditTargetsClick = {},
                        onEditSetsClick = { doneClicks++ },
                        onDeleteClick = {}
                    )
                    WorkoutLogTopBar(
                        title = "Today",
                        subtitle = "Upper Lower · Accumulation · Wk 3",
                        state = ScaffoldUiState(
                            hasActiveWorkout = true,
                            currentPageIsToday = true
                        ),
                        canFinish = true,
                        liveSessionStatus = LiveSessionStatus(loggedSets = 9, totalSets = 14, sessionStartTimeMs = 0L),
                        onSettingsClick = {},
                        onFinishClick = {},
                        onEditTargetsClick = {},
                        onEditSetsClick = {},
                        onDeleteClick = {}
                    )
                }
            }
        }
        compose.onNodeWithText("Done").performClick()
        assertEquals(1, doneClicks)
        compose.onNodeWithText("9/14 sets").assertExists()
    }

    @Test
    fun `bottom nav destinations use distinct Lucide icons`() {
        assertEquals(
            bottomNavItems.size,
            bottomNavItems.map { it.icon }.distinct().size
        )
    }

    @Test
    fun `top bar collapses settings into overflow menu when Done or timer pill is shown`() {
        var settingsClicks = 0
        compose.setContent {
            IronLogTheme {
                WorkoutLogTopBar(
                    title = "Today",
                    subtitle = "Thu 24 Oct · Push A · Editing",
                    state = ScaffoldUiState(
                        hasActiveWorkout = false,
                        isCurrentPageCompleted = true,
                        isEditingCompletedSession = true,
                        currentPageIsToday = false
                    ),
                    canFinish = false,
                    onSettingsClick = { settingsClicks++ },
                    onFinishClick = {},
                    onEditTargetsClick = {},
                    onEditSetsClick = {},
                    onDeleteClick = {}
                )
            }
        }
        compose.onNodeWithContentDescription("Settings").assertDoesNotExist()
        compose.onNodeWithContentDescription("More options").performClick()
        compose.onNodeWithText("Settings").assertExists().performClick()
        assertEquals(1, settingsClicks)
    }

    @Test
    fun `bottom nav log light`() = capture("nav-bottom-light", dark = false) {
        BottomNavSample(selectedTab = BottomNavDestination.Log)
    }

    @Test
    fun `bottom nav log dark`() = capture("nav-bottom-dark", dark = true) {
        BottomNavSample(selectedTab = BottomNavDestination.Log)
    }

    @Test
    fun `bottom nav settings light`() = capture("nav-bottom-none-light", dark = false) {
        BottomNavSample(selectedTab = null)
    }

    @Test
    fun `bottom nav settings dark`() = capture("nav-bottom-none-dark", dark = true) {
        BottomNavSample(selectedTab = null)
    }

    @Test
    fun `root top bar light`() = capture("nav-topbar-light", dark = false) {
        RootTopBarSample()
    }

    @Test
    fun `root top bar dark`() = capture("nav-topbar-dark", dark = true) {
        RootTopBarSample()
    }

    @Test
    fun `today active shell with bottom nav light`() = capture("shell-today-active-nav-light", dark = false) {
        TodayActiveNavSample()
    }

    @Test
    fun `today active shell with bottom nav dark`() = capture("shell-today-active-nav-dark", dark = true) {
        TodayActiveNavSample()
    }

    private fun capture(name: String, dark: Boolean, content: @Composable () -> Unit) {
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) { content() }
            }
        }
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    @Composable
    private fun BottomNavSample(selectedTab: BottomNavDestination?) {
        Column(modifier = Modifier.fillMaxSize()) {
            Spacer(Modifier.weight(1f))
            BottomNavBar(
                selectedTab = selectedTab,
                onTabClick = {},
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    @Composable
    private fun TodayActiveNavSample() {
        Column(modifier = Modifier.fillMaxSize()) {
            RootTopBarSample()
            Spacer(Modifier.weight(1f))
            BottomNavBar(
                selectedTab = BottomNavDestination.Log,
                onTabClick = {},
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    @Composable
    private fun RestTimerSample(onPreset: (Int) -> Unit = {}) {
        Column(modifier = Modifier.fillMaxSize()) {
            Spacer(Modifier.weight(1f))
            RestTimerBar(
                secondsRemaining = 102,
                selectedDuration = 180,
                onPresetSelected = onPreset,
                onAdd30 = {},
                onSkip = {}
            )
        }
    }

    @Composable
    private fun RootTopBarSample() {
        val header = logTopBarHeader(
            isToday = true,
            periodization = ProgramPeriodization(
                programId = 1L,
                programName = "Upper Lower",
                blockType = BlockType.ACCUMULATION,
                weekInBlock = 3,
                currentWeek = 3,
                progressionScheme = "rpe"
            ),
            date = LocalDate.of(2026, 10, 28),
            dayType = "Push A",
            isEditingCompletedSession = false
        )
        WorkoutLogTopBar(
            title = header.title,
            subtitle = header.subtitle,
            state = ScaffoldUiState(hasActiveWorkout = true, currentPageIsToday = true),
            canFinish = true,
            onSettingsClick = {},
            onFinishClick = {},
            onEditTargetsClick = {},
            onEditSetsClick = {},
            onDeleteClick = {}
        )
    }
}
