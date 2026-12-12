package com.example.mymenuapp.screenshots

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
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
import com.example.mymenuapp.domain.ActualRepPr
import com.example.mymenuapp.domain.RelativeStrengthTrend
import com.example.mymenuapp.domain.TimeSource
import com.example.mymenuapp.domain.TrainingFrequency
import com.example.mymenuapp.domain.volume.VolumeRowStatus
import com.example.mymenuapp.nav.BottomNavDestination
import com.example.mymenuapp.nav.IronLogNavigationRail
import com.example.mymenuapp.nav.IronLogNavigationRailTag
import com.example.mymenuapp.testutil.MainDispatcherRule
import com.example.mymenuapp.ui.screens.analytics.AnalyticsUiState
import com.example.mymenuapp.ui.screens.analytics.ChartPeriod
import com.example.mymenuapp.ui.screens.analytics.KeyLiftE1rmTrend
import com.example.mymenuapp.ui.screens.analytics.KeyLiftRow
import com.example.mymenuapp.ui.screens.analytics.MuscleVolumeProgressRow
import com.example.mymenuapp.ui.screens.analytics.PrRow
import com.example.mymenuapp.ui.screens.analytics.ProgressContent
import com.example.mymenuapp.ui.screens.training.program.create.ProgramBuilderScreen
import com.example.mymenuapp.ui.screens.training.program.create.ProgramBuilderViewModel
import com.example.mymenuapp.ui.screens.training.volume.VolumeCockpitViewModel
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.github.takahirom.roborazzi.captureRoboImage
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.serialization.json.Json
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
class AdaptiveScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val testDispatcher = UnconfinedTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val today = LocalDate.of(2026, 10, 29)
    private val fixedMillis = today.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    private val timeSource = object : TimeSource {
        override fun elapsedRealtimeMs(): Long = 0L
        override fun wallClockMs(): Long = fixedMillis
    }

    @Config(sdk = [34], qualifiers = "w840dp-h900dp-440dpi")
    @Test
    fun `foldable 840dp dual pane program builder dark`() {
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
        val bench = Exercise(
            id = 2L,
            name = "Bench Press",
            primaryMuscles = listOf(MuscleGroup.CHEST, MuscleGroup.TRICEPS),
            equipment = EquipmentType.BARBELL
        )
        every { targetRepository.getAllTargetsFlow() } returns flowOf(
            mapOf(
                MuscleGroup.QUADS to 10,
                MuscleGroup.GLUTES to 8,
                MuscleGroup.CHEST to 12,
                MuscleGroup.TRICEPS to 6
            )
        )
        every { userPrefsRepository.userPreferencesFlow } returns flowOf(
            UserPreferences(startDate = null, nextWorkoutIndex = 0, hasSeenAiDisclaimer = false)
        )
        every { userPrefsRepository.observeAllExerciseRestSeconds() } returns flowOf(emptyMap())
        coEvery { exerciseRepository.getExercisesByIds(any()) } returns listOf(squat, bench)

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

        builderVm.resetForNewProgram()
        builderVm.onProgramNameChange("Upper / Lower Strength")
        val dayId = builderVm.uiState.value.days.first().id
        builderVm.onExercisesBatchSelected(dayId, listOf(1L, 2L))
        builderVm.addDay()
        builderVm.toggleDayExpanded(dayId)

        val navController = mockk<NavController>(relaxed = true)
        val backStackEntry = mockk<NavBackStackEntry>(relaxed = true) {
            every { savedStateHandle } returns SavedStateHandle()
        }
        every { navController.currentBackStackEntry } returns backStackEntry

        compose.setContent {
            IronLogTheme(darkTheme = true) {
                Surface(color = MaterialTheme.colorScheme.background) {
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
        compose.waitForIdle()
        compose.onAllNodesWithText("Back Squat", substring = true).onFirst().assertIsDisplayed()
        compose.onNodeWithText("Volume cockpit").assertIsDisplayed()
        compose.onRoot().captureRoboImage("src/test/screenshots/foldable-840dp-dark.png")
    }

    @Config(sdk = [34], qualifiers = "w1280dp-h800dp-320dpi")
    @Test
    fun `tablet 1280dp navigation rail and two pane progress dark`() {
        val state = AnalyticsUiState(
            selectedPeriod = ChartPeriod.LAST_12_WEEKS,
            today = today,
            keyLifts = listOf(
                KeyLiftRow(
                    exerciseId = 1L,
                    exerciseName = "Bench Press",
                    topSet = ActualRepPr(
                        exerciseId = 1L,
                        exerciseName = "Bench Press",
                        weightKg = 100.0,
                        reps = 8,
                        rpe = 8f,
                        date = today.minusDays(4)
                    ),
                    trend = KeyLiftE1rmTrend(listOf(121f, 122f, 124f, 125f)),
                    relativeTrend = KeyLiftE1rmTrend(listOf(1.48f, 1.49f, 1.51f, 1.52f))
                ),
                KeyLiftRow(
                    exerciseId = 2L,
                    exerciseName = "Back Squat",
                    topSet = ActualRepPr(
                        exerciseId = 2L,
                        exerciseName = "Back Squat",
                        weightKg = 130.0,
                        reps = 6,
                        rpe = 8f,
                        date = today.minusDays(2)
                    ),
                    trend = KeyLiftE1rmTrend(listOf(149.5f, 152f, 156f)),
                    relativeTrend = KeyLiftE1rmTrend(listOf(1.82f, 1.85f, 1.90f))
                )
            ),
            hardSets = 412,
            recentPrs = listOf(
                PrRow(
                    exerciseId = 2L,
                    exerciseName = "Back Squat",
                    date = today.minusDays(2),
                    weight = 130.0,
                    reps = 6
                ),
                PrRow(
                    exerciseId = 1L,
                    exerciseName = "Bench Press",
                    date = today.minusDays(4),
                    weight = 100.0,
                    reps = 8
                )
            ),
            frequency = TrainingFrequency(
                sessionsPerWeek = 2.6f,
                restDaysPerWeek = 4.4f,
                sessions = 31,
                trainingDays = 28,
                restDays = 56,
                daysElapsed = 84
            ),
            relativeStrength = RelativeStrengthTrend(
                weighInX = listOf(0f, 84f),
                weighInY = listOf(83.2f, 82.4f),
                latestWeighInKg = 82.4f
            ),
            avgRpe = 8.2f,
            streakWeeks = 6,
            muscleVolumeRows = listOf(
                MuscleVolumeProgressRow(
                    muscleGroup = MuscleGroup.BACK,
                    loggedSetsPerWeek = 10,
                    targetWeeklySets = 10,
                    totalHardSets = 120,
                    status = VolumeRowStatus.IN_BAND
                ),
                MuscleVolumeProgressRow(
                    muscleGroup = MuscleGroup.CHEST,
                    loggedSetsPerWeek = 12,
                    targetWeeklySets = 8,
                    totalHardSets = 144,
                    status = VolumeRowStatus.OVER
                )
            )
        )

        compose.setContent {
            IronLogTheme(darkTheme = true) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        IronLogNavigationRail(
                            selectedTab = BottomNavDestination.Analytics,
                            onTabClick = {}
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            ProgressContent(
                                uiState = state,
                                onSelectPeriod = {},
                                onNavigateToAiExport = { _, _, _ -> },
                                onOpenSettings = {}
                            )
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag(IronLogNavigationRailTag).assertIsDisplayed()
        compose.onNodeWithText("Key lifts").assertIsDisplayed()
        compose.onNodeWithText("Best this period").assertIsDisplayed()
        compose.onRoot().captureRoboImage("src/test/screenshots/tablet-1280dp-dark.png")
    }
}
