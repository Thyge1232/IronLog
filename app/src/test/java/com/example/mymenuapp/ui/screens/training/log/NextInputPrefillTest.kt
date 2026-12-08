package com.example.mymenuapp.ui.screens.training.log

import android.content.Context
import com.example.mymenuapp.data.models.ProgramTemplate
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

/** UX-008: Next from weight must start reps on the row's number, never on an empty strip. */
class NextInputPrefillTest {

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
        override fun wallClockMs() = System.currentTimeMillis()
    }

    private val pageLoader = FakeWorkoutPageLoader()
    private lateinit var viewModel: WorkoutSessionViewModel

    private val collectors = CoroutineScope(testDispatcher)
    private val day: LocalDate = LocalDate.of(2026, 3, 4)

    @Before
    fun setUp() {
        every { userPrefsRepository.userPreferencesFlow } returns flowOf(
            UserPreferences(startDate = null, nextWorkoutIndex = 0, hasSeenAiDisclaimer = false)
        )
        every { userPrefsRepository.getSessionStart() } returns flowOf(null)
        every { userPrefsRepository.getExerciseRestSeconds(any()) } returns flowOf(null)
        every { userPrefsRepository.observeAllExerciseRestSeconds() } returns flowOf(emptyMap())
        every { targetRepository.getAllTargetsFlow() } returns flowOf(emptyMap())
        every { trainingProgramRepository.getActiveProgramFlow() } returns MutableStateFlow<ProgramTemplate?>(null)
        every { trainingProgramRepository.getWorkoutDaysForProgram(any()) } returns flowOf(emptyList())
        every { analyticsRepository.getMuscleVolume(any(), any()) } returns flowOf(emptyList())
        every { timerManager.timerState } returns MutableStateFlow(TimerState())
        every { loggingRepository.observeLatestCompletedWorkoutId() } returns flowOf(null)
        coEvery { loggingRepository.getNextScheduledDayId() } returns null

        viewModel = WorkoutSessionViewModel(
            loggingRepository, userPrefsRepository, trainingProgramRepository,
            exerciseRepository, programRepository, targetRepository, analyticsRepository,
            workoutRepository, pageLoader, timerManager,
            Json { ignoreUnknownKeys = true }, context,
            testDispatcher, testDispatcher, testDispatcher,
            timeSource
        )
    }

    @After
    fun tearDown() {
        collectors.cancel()
    }

    private fun settle() = testDispatcher.scheduler.runCurrent()

    private fun observePages() {
        collectors.launch { viewModel.pageCacheFlow.collect {} }
        collectors.launch { viewModel.uiMetaFlow.collect {} }
    }

    private fun loadRow(weight: Double, reps: Int) {
        observePages()
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    testExercise(
                        plannedId = 100L,
                        sets = listOf(
                            testSet(
                                id = 1000L,
                                plannedExerciseId = 100L,
                                weight = weight,
                                reps = reps,
                                rpe = 8f
                            )
                        )
                    )
                )
            )
        )
        viewModel.preloadDates(setOf(day))
        settle()
    }

    @Test
    fun `Next from a typed weight starts reps on the row's number`() {
        loadRow(weight = 100.0, reps = 5)

        viewModel.setActiveInput(exerciseId = 100L, setId = 1000L, type = AdjustType.WEIGHT, initialValue = "105")
        viewModel.onNextInputRequested(day)
        settle()

        val next = requireNotNull(viewModel.activeInput.value)
        assertEquals(AdjustType.REPS, next.type)
        assertEquals("the pad must echo the row's reps, not an empty strip", "5", next.currentValue)
        assertTrue("the first digit still replaces the pre-filled value", next.isFirstKeystroke)
    }

    @Test
    fun `Next from an empty weight field still starts reps on the row's number`() {
        loadRow(weight = 100.0, reps = 5)

        viewModel.setActiveInput(exerciseId = 100L, setId = 1000L, type = AdjustType.WEIGHT, initialValue = "")
        viewModel.onNextInputRequested(day)
        settle()

        val next = requireNotNull(viewModel.activeInput.value)
        assertEquals(AdjustType.REPS, next.type)
        assertEquals("5", next.currentValue)
    }
}
