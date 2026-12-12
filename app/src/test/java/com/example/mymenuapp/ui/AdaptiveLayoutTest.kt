package com.example.mymenuapp.ui

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import androidx.lifecycle.SavedStateHandle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.repository.AnalyticsRepository
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.LoggingRepository
import com.example.mymenuapp.data.repository.MuscleGroupTargetRepository
import com.example.mymenuapp.data.repository.ProgramRepository
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.data.repository.UserPreferences
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.domain.TimeSource
import com.example.mymenuapp.nav.BottomNavBar
import com.example.mymenuapp.nav.BottomNavDestination
import com.example.mymenuapp.nav.IronLogNavigationRail
import com.example.mymenuapp.nav.IronLogNavigationRailTag
import com.example.mymenuapp.nav.adaptiveMaxWidth
import com.example.mymenuapp.nav.rememberWindowWidthDp
import com.example.mymenuapp.nav.shouldUseNavigationRail
import com.example.mymenuapp.testutil.MainDispatcherRule
import com.example.mymenuapp.ui.screens.training.program.create.ProgramBuilderScreen
import com.example.mymenuapp.ui.screens.training.program.create.ProgramBuilderViewModel
import com.example.mymenuapp.ui.screens.training.volume.VolumeCockpitViewModel
import com.example.mymenuapp.ui.theme.IronLogTheme
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w840dp-h900dp-440dpi")
class AdaptiveLayoutTest {

    @get:Rule
    val compose = createComposeRule()

    private val testDispatcher = UnconfinedTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val fixedMillis = LocalDate.of(2026, 10, 29)
        .atStartOfDay(ZoneId.systemDefault())
        .toInstant()
        .toEpochMilli()

    private val timeSource = object : TimeSource {
        override fun elapsedRealtimeMs(): Long = 0L
        override fun wallClockMs(): Long = fixedMillis
    }

    @Composable
    private fun ProvideSimulatedWindowWidth(
        widthDp: Int,
        heightDp: Int = 900,
        content: @Composable () -> Unit
    ) {
        val density = LocalDensity.current
        val baseWindowInfo = LocalWindowInfo.current
        val baseConfig = LocalConfiguration.current
        val widthPx = with(density) { widthDp.dp.roundToPx() }
        val heightPx = with(density) { heightDp.dp.roundToPx() }
        val simulatedWindowInfo = remember(baseWindowInfo, widthPx, heightPx) {
            object : WindowInfo by baseWindowInfo {
                override val containerSize: IntSize = IntSize(widthPx, heightPx)
            }
        }
        val simulatedConfig = remember(baseConfig, widthDp, heightDp) {
            Configuration(baseConfig).apply {
                screenWidthDp = widthDp
                screenHeightDp = heightDp
            }
        }
        CompositionLocalProvider(
            LocalWindowInfo provides simulatedWindowInfo,
            LocalConfiguration provides simulatedConfig
        ) {
            Box(
                modifier = Modifier
                    .width(widthDp.dp)
                    .height(heightDp.dp)
            ) {
                content()
            }
        }
    }

    @Test
    fun `shouldUseNavigationRail switches cleanly at 600dp breakpoint`() {
        assertFalse(shouldUseNavigationRail(windowWidthDp = 380.dp, showBottomBar = true))
        assertFalse(shouldUseNavigationRail(windowWidthDp = 599.dp, showBottomBar = true))
        assertTrue(shouldUseNavigationRail(windowWidthDp = 600.dp, showBottomBar = true))
        assertTrue(shouldUseNavigationRail(windowWidthDp = 840.dp, showBottomBar = true))
        assertFalse(shouldUseNavigationRail(windowWidthDp = 840.dp, showBottomBar = false))
    }

    @Test
    fun `navigation rail renders at 600dp and above and bottom bar renders below 600dp`() {
        var widthDp by mutableIntStateOf(380)
        var selected by androidx.compose.runtime.mutableStateOf<BottomNavDestination>(BottomNavDestination.Log)

        compose.setContent {
            IronLogTheme(darkTheme = true) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    ProvideSimulatedWindowWidth(widthDp = widthDp) {
                        val useRail = shouldUseNavigationRail(
                            windowWidthDp = rememberWindowWidthDp(),
                            showBottomBar = true
                        )
                        if (useRail) {
                            IronLogNavigationRail(
                                selectedTab = selected,
                                onTabClick = { selected = it }
                            )
                        } else {
                            BottomNavBar(
                                selectedTab = selected,
                                onTabClick = { selected = it },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }

        compose.waitForIdle()
        compose.onAllNodesWithTag(IronLogNavigationRailTag).assertCountEquals(0)
        compose.onNodeWithText("Today").assertIsDisplayed().assertIsSelected()

        widthDp = 600
        compose.waitForIdle()
        compose.onNodeWithTag(IronLogNavigationRailTag).assertIsDisplayed()
        compose.onNodeWithText("Today").assertIsDisplayed().assertIsSelected()
        compose.onNodeWithText("Program")
            .assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertEquals(BottomNavDestination.Programs, selected)

        widthDp = 599
        compose.waitForIdle()
        compose.onAllNodesWithTag(IronLogNavigationRailTag).assertCountEquals(0)
        compose.onNodeWithText("Program").assertIsDisplayed().assertIsSelected()
    }

    @Test
    fun `fold and unfold between 380dp and 840dp preserves unsaved draft and shows dual pane at 840dp`() {
        val json = Json { ignoreUnknownKeys = true }
        val programRepository = mockk<ProgramRepository>(relaxed = true)
        val exerciseRepository = mockk<ExerciseRepository>(relaxed = true)
        val trainingProgramRepository = mockk<TrainingProgramRepository>(relaxed = true)
        val loggingRepository = mockk<LoggingRepository>(relaxed = true)
        val targetRepository = mockk<MuscleGroupTargetRepository>()
        val userPrefsRepository = mockk<UserPreferencesRepository>()
        val analyticsRepository = mockk<AnalyticsRepository>(relaxed = true)

        val squat = Exercise(
            id = 1L,
            name = "Back Squat",
            primaryMuscles = listOf(MuscleGroup.QUADS, MuscleGroup.GLUTES),
            equipment = EquipmentType.BARBELL
        )
        every { targetRepository.getAllTargetsFlow() } returns flowOf(
            mapOf(MuscleGroup.QUADS to 10, MuscleGroup.GLUTES to 8)
        )
        every { userPrefsRepository.userPreferencesFlow } returns flowOf(
            UserPreferences(startDate = null, nextWorkoutIndex = 0, hasSeenAiDisclaimer = false)
        )
        every { userPrefsRepository.observeAllExerciseRestSeconds() } returns flowOf(emptyMap())
        coEvery { exerciseRepository.getExercisesByIds(any()) } returns listOf(squat)

        val builderVm = ProgramBuilderViewModel(
            json = json,
            repository = programRepository,
            exerciseRepository = exerciseRepository,
            trainingProgramRepository = trainingProgramRepository,
            loggingRepository = loggingRepository,
            targetRepository = targetRepository,
            userPrefsRepository = userPrefsRepository,
            ioDispatcher = testDispatcher,
            timeSource = timeSource,
            savedStateHandle = SavedStateHandle(),
            defaultDispatcher = testDispatcher
        )
        val cockpitVm = VolumeCockpitViewModel(
            targetsRepository = targetRepository,
            defaultDispatcher = testDispatcher,
            savedStateHandle = SavedStateHandle(),
            analyticsRepository = analyticsRepository,
            timeSource = timeSource
        )

        // New program draft (programId = -1L equivalent) with unsaved day and exercise.
        builderVm.resetForNewProgram()
        builderVm.onProgramNameChange("Foldable Split")
        val firstDayId = builderVm.uiState.value.days.first().id
        builderVm.onExercisesBatchSelected(firstDayId, listOf(1L))
        builderVm.addDay()
        builderVm.toggleDayExpanded(firstDayId)

        val navController = mockk<NavController>(relaxed = true)
        val backStackEntry = mockk<NavBackStackEntry>(relaxed = true) {
            every { savedStateHandle } returns SavedStateHandle()
        }
        every { navController.currentBackStackEntry } returns backStackEntry

        var widthDp by mutableIntStateOf(380)

        compose.setContent {
            IronLogTheme(darkTheme = true) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    ProvideSimulatedWindowWidth(widthDp = widthDp) {
                        ProgramBuilderScreen(
                            onBack = {},
                            onActivateProgram = {},
                            navController = navController,
                            viewModel = builderVm,
                            volumeCockpitViewModel = cockpitVm
                        )
                    }
                }
            }
        }

        // 380dp: single-pane builder visible, cockpit not shown, draft intact.
        compose.waitForIdle()
        compose.onNodeWithText("Programs").assertExists()
        compose.onNodeWithText("Foldable Split", substring = true).assertExists()
        compose.onNodeWithText("Day 1").assertExists()
        compose.onNodeWithText("Day 2").assertExists()
        compose.onNodeWithText("Back Squat", substring = true).assertExists()
        compose.onAllNodesWithText("Volume cockpit").assertCountEquals(0)

        // Unfold to 840dp: dual-pane shows both ProgramBuilder and embedded VolumeCockpit with no duplicate Back button.
        widthDp = 840
        compose.waitForIdle()
        compose.onNodeWithText("Programs").assertIsDisplayed()
        compose.onNodeWithText("Foldable Split", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Day 1").assertIsDisplayed()
        compose.onNodeWithText("Day 2").assertIsDisplayed()
        compose.onAllNodesWithText("Back Squat", substring = true).onFirst().assertIsDisplayed()
        compose.onNodeWithText("Volume cockpit").assertIsDisplayed()
        compose.onAllNodesWithContentDescription("Back").assertCountEquals(0)

        // Fold back to 380dp: draft name, days, and exercise remain intact.
        widthDp = 380
        compose.waitForIdle()
        compose.onNodeWithText("Programs").assertExists()
        compose.onNodeWithText("Foldable Split", substring = true).assertExists()
        compose.onNodeWithText("Day 1").assertExists()
        compose.onNodeWithText("Day 2").assertExists()
        compose.onNodeWithText("Back Squat", substring = true).assertExists()
        compose.onAllNodesWithText("Volume cockpit").assertCountEquals(0)
        assertEquals(2, builderVm.uiState.value.days.size)
        assertEquals("Foldable Split", builderVm.uiState.value.programName)
        assertEquals("Back Squat", builderVm.uiState.value.days.first().exercises.first().exerciseName)
    }

    @Test
    fun `adaptiveMaxWidth constrains and centers single column content at 840dp`() {
        compose.setContent {
            IronLogTheme(darkTheme = true) {
                Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .adaptiveMaxWidth(640.dp)
                            .height(120.dp)
                            .testTag("centered-column")
                    )
                }
            }
        }
        compose.waitForIdle()
        val bounds = compose.onNodeWithTag("centered-column").getUnclippedBoundsInRoot()
        assertEquals(640f, bounds.width.value, 1f)
        assertEquals(100f, bounds.left.value, 1f)
    }
}
