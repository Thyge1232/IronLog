package com.example.mymenuapp.ui.screens.training.log

import com.example.mymenuapp.data.repository.AnalyticsRepository
import com.example.mymenuapp.data.repository.LoggingRepository
import com.example.mymenuapp.data.repository.MuscleGroupTargetRepository
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.data.repository.UserPreferences
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.domain.TimeSource
import com.example.mymenuapp.testutil.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.util.concurrent.ConcurrentHashMap

/** The observer's error path; the ViewModel itself cannot reach it, so the class is built directly. */
class WorkoutSessionObserversTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val day = LocalDate.of(2026, 3, 4)

    private val loggingRepository = mockk<LoggingRepository>(relaxed = true)
    private val userPrefsRepository = mockk<UserPreferencesRepository>(relaxed = true)
    private val trainingProgramRepository = mockk<TrainingProgramRepository>(relaxed = true)
    private val targetRepository = mockk<MuscleGroupTargetRepository>(relaxed = true)
    private val analyticsRepository = mockk<AnalyticsRepository>(relaxed = true)
    private val finish = mockk<WorkoutSessionFinish>(relaxed = true)
    private val loader = FakeWorkoutPageLoader()

    private val scope = CoroutineScope(testDispatcher)

    private val timeSource = object : TimeSource {
        override fun elapsedRealtimeMs() = 0L
        override fun wallClockMs() = System.currentTimeMillis()
    }

    @After
    fun tearDown() {
        scope.cancel()
    }

    private fun settle() = testDispatcher.scheduler.runCurrent()

    // K3:PERF-04
    @Test
    fun `a failed db action reloads only the days the pager shows`() {
        every { userPrefsRepository.userPreferencesFlow } returns flowOf(UserPreferences(null, 0, false))
        every { userPrefsRepository.getSessionStart() } returns flowOf(null)
        every { targetRepository.getAllTargetsFlow() } returns flowOf(emptyMap())
        every { trainingProgramRepository.getActiveProgramFlow() } returns flowOf(null)
        every { trainingProgramRepository.getWorkoutDaysForProgram(any()) } returns flowOf(emptyList())
        every { analyticsRepository.getMuscleVolume(any(), any()) } returns flowOf(emptyList())
        coEvery { analyticsRepository.getDayLabelsInRange(any(), any()) } returns emptyMap()
        coEvery { loggingRepository.getNextScheduledDayId() } returns null

        val cached = (-2..2).map { day.plusDays(it.toLong()) }
        val state = MutableStateFlow(
            WorkoutSessionState(
                currentPageDate = day,
                pageCache = cached.associateWith { WorkoutPageState.empty(it) }.toImmutableMap()
            )
        )
        val pages = WorkoutSessionPages(
            state = state,
            scope = scope,
            ioDispatcher = testDispatcher,
            defaultDispatcher = testDispatcher,
            pageLoader = loader,
            analyticsRepository = analyticsRepository,
            reactiveToday = MutableStateFlow(day),
            today = { day },
            resolvedBackoffIds = ConcurrentHashMap(),
            pendingBackoffDeletes = ConcurrentHashMap.newKeySet(),
        )
        val toggleDbChannel = Channel<suspend () -> Unit>(Channel.UNLIMITED)
        val observers = WorkoutSessionObservers(
            state = state,
            scope = scope,
            ioDispatcher = testDispatcher,
            defaultDispatcher = testDispatcher,
            mainDispatcher = testDispatcher,
            timeSource = timeSource,
            today = { day },
            refreshToday = {},
            loggingRepository = loggingRepository,
            userPrefsRepository = userPrefsRepository,
            trainingProgramRepository = trainingProgramRepository,
            targetRepository = targetRepository,
            analyticsRepository = analyticsRepository,
            finish = finish,
            pages = pages,
            toggleDbChannel = toggleDbChannel,
            reorderChannel = Channel(Channel.UNLIMITED),
            dbSyncError = Channel(Channel.BUFFERED),
            rotationWindow = MutableStateFlow(null),
            muscleStats = MutableStateFlow(emptyMap()),
            muscleVolumes = MutableStateFlow(persistentListOf()),
            hiddenMuscleGroups = MutableStateFlow(emptySet()),
            reactiveToday = MutableStateFlow(day),
        )

        observers.start()
        settle()
        loader.forgetLoads()

        toggleDbChannel.trySend { throw IllegalStateException("database gone") }
        settle()

        assertEquals(
            setOf(day.minusDays(1), day, day.plusDays(1)),
            loader.loadedDates.toSet()
        )
    }
}
