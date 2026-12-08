package com.example.mymenuapp.ui.screens.training.log

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.data.repository.AnalyticsRepository
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.LoggingRepository
import com.example.mymenuapp.data.repository.MuscleGroupTargetRepository
import com.example.mymenuapp.data.repository.ProgramRepository
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.data.repository.UserPreferences
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.data.repository.WorkoutRepository
import com.example.mymenuapp.domain.TimerManager
import com.example.mymenuapp.domain.TimerState
import com.example.mymenuapp.domain.TimeSource
import com.example.mymenuapp.testutil.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

/** The last logged set ends the session, so only a set with work left may start the timer (LOGIC-031). */
class WorkoutSessionToggleRestTimerTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val loggingRepository = mockk<LoggingRepository>(relaxed = true)
    private val userPrefsRepository = mockk<UserPreferencesRepository>(relaxed = true)
    private val trainingProgramRepository = mockk<TrainingProgramRepository>(relaxed = true)
    private val exerciseRepository = mockk<ExerciseRepository>(relaxed = true)
    private val programRepository = mockk<ProgramRepository>(relaxed = true)
    private val targetRepository = mockk<MuscleGroupTargetRepository>(relaxed = true)
    private val analyticsRepository = mockk<AnalyticsRepository>(relaxed = true)
    private val workoutRepository = mockk<WorkoutRepository>(relaxed = true)
    private val timerManager = mockk<TimerManager>(relaxed = true)
    private val context = mockk<Context>(relaxed = true)

    private val timeSource = object : TimeSource {
        override fun elapsedRealtimeMs() = 0L
        override fun wallClockMs() = 1_790_000_000_000L
    }

    private val pageLoader = FakeWorkoutPageLoader()
    private val collectors = CoroutineScope(testDispatcher)
    private val day = LocalDate.of(2026, 10, 21)

    private lateinit var viewModel: WorkoutSessionViewModel

    @Before
    fun setUp() {
        every { userPrefsRepository.userPreferencesFlow } returns flowOf(
            UserPreferences(startDate = null, nextWorkoutIndex = 0, hasSeenAiDisclaimer = false)
        )
        every { userPrefsRepository.getSessionStart() } returns flowOf(null)
        every { userPrefsRepository.getExerciseRestSeconds(any()) } returns flowOf(null)
        every { userPrefsRepository.observeAllExerciseRestSeconds() } returns flowOf(emptyMap())
        every { targetRepository.getAllTargetsFlow() } returns flowOf(emptyMap())
        every { trainingProgramRepository.getActiveProgramFlow() } returns
            MutableStateFlow<ProgramTemplate?>(null)
        every { trainingProgramRepository.getWorkoutDaysForProgram(any()) } returns flowOf(emptyList())
        every { analyticsRepository.getMuscleVolume(any(), any()) } returns flowOf(emptyList())
        every { timerManager.timerState } returns MutableStateFlow(TimerState())
        every { loggingRepository.observeLatestCompletedWorkoutId() } returns
            MutableStateFlow<Long?>(null)
        coEvery { loggingRepository.getNextScheduledDayId() } returns null

        viewModel = WorkoutSessionViewModel(
            loggingRepository, userPrefsRepository, trainingProgramRepository,
            exerciseRepository, programRepository, targetRepository, analyticsRepository,
            workoutRepository, pageLoader, timerManager,
            Json { ignoreUnknownKeys = true }, context,
            testDispatcher, testDispatcher, testDispatcher,
            timeSource, SavedStateHandle()
        )
        collectors.launch { viewModel.pageCacheFlow.collect {} }
        collectors.launch { viewModel.uiMetaFlow.collect {} }
    }

    @After
    fun tearDownCollectors() {
        collectors.cancel()
    }

    private fun settle() = testDispatcher.scheduler.runCurrent()

    private fun load(vararg sets: SetInput) {
        pageLoader.givePage(
            testPage(day, exercises = listOf(testExercise(sets = sets.toList())))
        )
        viewModel.preloadDates(setOf(day))
        settle()
    }

    @Test
    fun `the rest timer does not start after the session's last unlogged set`() {
        load(testSet(id = 1000L, setNumber = 1, isCompleted = false))

        viewModel.toggleSetCompleted(1000L, isCompleted = true, date = day)
        settle()

        verify(exactly = 0) { timerManager.startTimer(any()) }
    }

    @Test
    fun `the rest timer still starts while a set remains unlogged`() {
        load(
            testSet(id = 1000L, setNumber = 1, isCompleted = false),
            testSet(id = 1001L, setNumber = 2, isCompleted = false)
        )

        viewModel.toggleSetCompleted(1000L, isCompleted = true, date = day)
        settle()

        verify(exactly = 1) { timerManager.startTimer(any()) }
    }
}
