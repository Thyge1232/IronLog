package com.example.mymenuapp.ui.screens.training.log

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.data.repository.AnalyticsRepository
import com.example.mymenuapp.data.repository.CompletedWorkoutReport
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.LoggingRepository
import com.example.mymenuapp.data.repository.MuscleGroupTargetRepository
import com.example.mymenuapp.data.repository.ProgramRepository
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.data.repository.UserPreferences
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.data.repository.WorkoutRepository
import com.example.mymenuapp.domain.AnalyticsCalculator
import com.example.mymenuapp.domain.TimeSource
import com.example.mymenuapp.domain.TimerManager
import com.example.mymenuapp.domain.TimerState
import com.example.mymenuapp.testutil.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class WorkoutSessionWave3Test {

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
    private val pageLoader = FakeWorkoutPageLoader()
    private val restoredFlow = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    private val today = LocalDate.of(2026, 10, 28)
    private val clock = object : TimeSource {
        override fun elapsedRealtimeMs() = 0L
        override fun wallClockMs() = LocalDateTime.of(2026, 10, 28, 12, 0)
            .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    private fun settle() = testDispatcher.scheduler.runCurrent()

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
        every { loggingRepository.observeLatestCompletedWorkoutId() } returns MutableStateFlow<Long?>(null)
        coEvery { loggingRepository.getNextScheduledDayId() } returns null
    }

    private fun buildViewModel(handle: SavedStateHandle = SavedStateHandle()) =
        WorkoutSessionViewModel(
            loggingRepository = loggingRepository,
            userPrefsRepository = userPrefsRepository,
            trainingProgramRepository = trainingProgramRepository,
            exerciseRepository = exerciseRepository,
            programRepository = programRepository,
            targetRepository = targetRepository,
            analyticsRepository = analyticsRepository,
            workoutRepository = workoutRepository,
            pageLoader = pageLoader,
            timerManager = timerManager,
            jsonParser = Json { ignoreUnknownKeys = true },
            context = context,
            ioDispatcher = testDispatcher,
            defaultDispatcher = testDispatcher,
            mainDispatcher = testDispatcher,
            timeSource = clock,
            savedStateHandle = handle,
            databaseRestoredEvents = restoredFlow
        )

    private fun emptySummary() = AnalyticsCalculator.SessionSummary(
        durationMinutes = 45,
        totalTonnage = 5000.0,
        rpeCompliancePercent = 100,
        prsBroken = 1,
        topLiftName = "Bench Press",
        topLiftDelta = 2.5,
        totalCompletedSets = 3,
        hasRpeData = true,
        previousSessionTonnage = 4500.0,
        previousSessionDurationMinutes = 40,
        durationDeltaMinutes = 5,
        avgSignedRpeDeviation = 0f,
        liftDeltas = emptyList(),
        volumeDeltaKg = 500.0,
        blockPRsBroken = 0,
        topBlockLiftName = null,
        topBlockLiftDelta = null,
        blockLiftDeltas = emptyList()
    )

    @Test
    fun `finished report epoch day in SavedStateHandle restores summary after ViewModel rebuild`() {
        val pastDate = today.minusDays(2)
        val completed = PlannedWorkout(
            id = 77L,
            scheduledDate = pastDate,
            programId = 1L,
            dayId = 1L,
            dayType = "Upper",
            isCompleted = true
        )
        coEvery { loggingRepository.getWorkoutByDate(pastDate) } returns completed
        coEvery { loggingRepository.getCompletedWorkoutReport(77L) } returns CompletedWorkoutReport(
            workout = completed,
            summary = emptySummary(),
            hasNewerSessions = true
        )

        val handle = SavedStateHandle(mapOf(WorkoutSessionViewModel.KEY_FINISHED_REPORT_EPOCH_DAY to pastDate.toEpochDay()))
        val vm = buildViewModel(handle)
        settle()

        assertTrue(vm.state.value.isSessionFinished)
        assertTrue(vm.state.value.isHistoricalSummary)
        assertEquals(77L, vm.state.value.completedReportWorkout?.id)

        vm.dismissSessionSummary()
        assertFalse(vm.state.value.isSessionFinished)
        assertFalse(handle.contains(WorkoutSessionViewModel.KEY_FINISHED_REPORT_EPOCH_DAY))
    }

    @Test
    fun `onDatabaseRestored invalidates caches and reloads visible dates`() {
        val vm = buildViewModel()
        pageLoader.givePage(WorkoutPageState(date = today, isLoading = false))
        vm.preloadDates(setOf(today))
        settle()
        pageLoader.forgetLoads()

        restoredFlow.tryEmit(Unit)
        settle()

        assertTrue(today in pageLoader.loadedDates)
    }

    @Test
    fun `logActiveSetAndCommit logs open set on today but never completes set on future date`() {
        val futureDate = today.plusDays(1)
        val openSet = SetInput(
            id = 501L,
            plannedExerciseId = 10L,
            setNumber = 1,
            reps = 5,
            weight = 100.0,
            isCompleted = false,
            volume = 500.0,
            estimated1RM = 116.7
        )
        val ex = ExerciseWithSets(
            clientId = "10",
            exercise = PlannedExercise(id = 10L, exerciseId = 5L, workoutId = 1L, order = 0, targetSets = 1, targetReps = 5),
            template = Exercise(
                id = 5L,
                name = "Squat",
                isCustom = false,
                equipment = EquipmentType.BARBELL,
                primaryMuscles = listOf(MuscleGroup.QUADS),
                secondaryMuscles = emptyList()
            ),
            sets = persistentListOf(openSet)
        )
        pageLoader.givePage(
            WorkoutPageState(
                date = today,
                workout = PlannedWorkout(1L, today, 1L, 1L, "Upper"),
                exercises = persistentListOf(ex),
                isLoading = false
            )
        )
        pageLoader.givePage(
            WorkoutPageState(
                date = futureDate,
                workout = PlannedWorkout(2L, futureDate, 1L, 1L, "Upper"),
                exercises = persistentListOf(ex),
                isLoading = false
            )
        )

        val vm = buildViewModel()
        vm.preloadDates(setOf(today, futureDate))
        settle()

        vm.setActiveInput(10L, 501L, AdjustType.WEIGHT, "105")
        vm.logActiveSetAndCommit(futureDate)
        settle()
        coVerify(exactly = 0) { loggingRepository.updateSetCompleted(501L, true) }

        vm.setActiveInput(10L, 501L, AdjustType.WEIGHT, "105")
        vm.logActiveSetAndCommit(today)
        settle()
        coVerify(exactly = 1) { loggingRepository.updateSetCompleted(501L, true) }
    }

    @Test
    fun `toggleWarmupStep updates session checklist without touching LoggingRepository`() {
        val handle = SavedStateHandle()
        val vm = buildViewModel(handle)
        settle()

        vm.toggleWarmupStep(plannedExerciseId = 10L, stepNumber = 1)
        vm.toggleWarmupStep(plannedExerciseId = 10L, stepNumber = 2)
        assertEquals(setOf(1, 2), vm.state.value.checkedWarmupStepsByExercise[10L])

        val rebuilt = buildViewModel(handle)
        settle()
        assertEquals(setOf(1, 2), rebuilt.state.value.checkedWarmupStepsByExercise[10L])
        coVerify(exactly = 0) { loggingRepository.updateSetAtomically(any(), any(), any(), any()) }
    }
}
