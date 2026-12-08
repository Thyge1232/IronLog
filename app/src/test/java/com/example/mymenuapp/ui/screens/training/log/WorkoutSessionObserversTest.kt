package com.example.mymenuapp.ui.screens.training.log

import com.example.mymenuapp.data.local.ProgramDao.WorkoutDayWithSlots
import com.example.mymenuapp.data.models.ExerciseSlot
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.WorkoutDayTemplate
import com.example.mymenuapp.data.repository.AnalyticsRepository
import com.example.mymenuapp.data.repository.LoggingRepository
import com.example.mymenuapp.data.repository.MuscleGroupTargetRepository
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.data.repository.UserPreferences
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.RotationRange
import com.example.mymenuapp.domain.TimeSource
import com.example.mymenuapp.testutil.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import java.time.LocalDate
import java.util.concurrent.ConcurrentHashMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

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

    private fun createObservers(
        state: MutableStateFlow<WorkoutSessionState>,
        reactiveToday: MutableStateFlow<LocalDate> = MutableStateFlow(day),
        refreshToday: () -> Unit = {},
        rotationWindow: MutableStateFlow<RotationRange?> = MutableStateFlow(null),
    ): Pair<WorkoutSessionObservers, Channel<suspend () -> Unit>> {
        val pages = WorkoutSessionPages(
            state = state,
            scope = scope,
            ioDispatcher = testDispatcher,
            defaultDispatcher = testDispatcher,
            pageLoader = loader,
            analyticsRepository = analyticsRepository,
            reactiveToday = reactiveToday,
            today = { reactiveToday.value },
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
            today = { reactiveToday.value },
            refreshToday = refreshToday,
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
            rotationWindow = rotationWindow,
            muscleStats = MutableStateFlow(emptyMap()),
            muscleVolumes = MutableStateFlow(persistentListOf()),
            hiddenMuscleGroups = MutableStateFlow(emptySet()),
            reactiveToday = reactiveToday,
        )
        return observers to toggleDbChannel
    }

    // BUG-13: weekInBlock clamped to 1..maxWeeks
    @Test
    fun `weekInBlock is clamped to maxWeeks when program exceeds block limit`() {
        val programFlow = MutableStateFlow<ProgramTemplate?>(null)
        every { trainingProgramRepository.getActiveProgramFlow() } returns programFlow
        every { userPrefsRepository.userPreferencesFlow } returns flowOf(UserPreferences(null, 0, false))
        every { userPrefsRepository.getSessionStart() } returns flowOf(null)
        every { targetRepository.getAllTargetsFlow() } returns flowOf(emptyMap())
        every { trainingProgramRepository.getDaysWithSlotsForProgram(any()) } returns flowOf(emptyList())
        every { trainingProgramRepository.getWorkoutDaysForProgram(any()) } returns flowOf(emptyList())
        every { analyticsRepository.getMuscleVolume(any(), any()) } returns flowOf(emptyList())

        val state = MutableStateFlow(WorkoutSessionState(currentPageDate = day))
        val (observers, _) = createObservers(state)
        observers.start()
        settle()

        // Accumulation has maxWeeks = 4; weekInBlock = 8 must be clamped to 4
        programFlow.value = ProgramTemplate(
            id = 1L,
            name = "Test Accumulation",
            isActive = true,
            isDraft = false,
            blockType = BlockType.ACCUMULATION.name,
            weekInBlock = 8,
            currentWeek = 8
        )
        settle()

        assertEquals(4, state.value.activeProgramPeriodization?.weekInBlock)

        // Below 1 must be clamped to 1
        programFlow.value = ProgramTemplate(
            id = 1L,
            name = "Test Accumulation",
            isActive = true,
            isDraft = false,
            blockType = BlockType.ACCUMULATION.name,
            weekInBlock = -2,
            currentWeek = 1
        )
        settle()

        assertEquals(1, state.value.activeProgramPeriodization?.weekInBlock)
    }

    // BUG-12: empty training days with zero slots excluded from rotation window count
    @Test
    fun `days with empty slots are excluded from rotation training days`() {
        val program = ProgramTemplate(
            id = 1L,
            name = "Test",
            isActive = true,
            isDraft = false,
            blockType = BlockType.ACCUMULATION.name,
            weekInBlock = 1,
            currentWeek = 1,
            restDaysPerRotation = 1
        )
        val day1WithSlots = WorkoutDayWithSlots(
            day = WorkoutDayTemplate(id = 10L, programId = 1L, name = "Day 1", orderIndex = 0, isRestDay = false),
            slots = listOf(ExerciseSlot(id = 100L, workoutDayId = 10L, exerciseId = 1L, orderIndex = 0, targetSets = 3, targetReps = 5))
        )
        val day2EmptySlots = WorkoutDayWithSlots(
            day = WorkoutDayTemplate(id = 20L, programId = 1L, name = "Day 2", orderIndex = 1, isRestDay = false),
            slots = emptyList()
        )
        val restDay = WorkoutDayWithSlots(
            day = WorkoutDayTemplate(id = 30L, programId = 1L, name = "Rest", orderIndex = 2, isRestDay = true),
            slots = emptyList()
        )

        every { trainingProgramRepository.getActiveProgramFlow() } returns flowOf(program)
        every { trainingProgramRepository.getDaysWithSlotsForProgram(1L) } returns flowOf(listOf(day1WithSlots, day2EmptySlots, restDay))
        every { trainingProgramRepository.getWorkoutDaysForProgram(any()) } returns flowOf(listOf(day1WithSlots.day, day2EmptySlots.day, restDay.day))
        every { userPrefsRepository.userPreferencesFlow } returns flowOf(UserPreferences(null, 0, false))
        every { userPrefsRepository.getSessionStart() } returns flowOf(null)
        every { targetRepository.getAllTargetsFlow() } returns flowOf(emptyMap())
        every { analyticsRepository.getCompletedSessionDays(any(), any()) } returns flowOf(emptyList())
        every { analyticsRepository.getMuscleVolume(any(), any()) } returns flowOf(emptyList())

        val rotationWindowFlow = MutableStateFlow<RotationRange?>(null)
        val state = MutableStateFlow(WorkoutSessionState(currentPageDate = day))
        val (observers, _) = createObservers(state, rotationWindow = rotationWindowFlow)
        observers.start()
        settle()

        // With 1 training day (non-empty) and 1 rest day, lengthDays is 2 (not 3)
        val window = rotationWindowFlow.value
        assertEquals(2, window?.lengthDays)
    }

    // STATE-05: midnight rollover updates currentPageDate when lifter was on previous today
    @Test
    fun `midnight rollover rolls currentPageDate forward if viewed day was yesterday`() {
        val reactiveToday = MutableStateFlow(day)
        val state = MutableStateFlow(WorkoutSessionState(currentPageDate = day))
        every { userPrefsRepository.userPreferencesFlow } returns flowOf(UserPreferences(null, 0, false))
        every { userPrefsRepository.getSessionStart() } returns flowOf(null)
        every { targetRepository.getAllTargetsFlow() } returns flowOf(emptyMap())
        every { trainingProgramRepository.getActiveProgramFlow() } returns flowOf(null)
        every { trainingProgramRepository.getDaysWithSlotsForProgram(any()) } returns flowOf(emptyList())
        every { analyticsRepository.getMuscleVolume(any(), any()) } returns flowOf(emptyList())

        val nextDay = day.plusDays(1)
        val (observers, _) = createObservers(state, reactiveToday = reactiveToday)
        observers.start()
        settle()

        reactiveToday.value = nextDay
        settle()
        assertEquals(nextDay, state.value.currentPageDate)

        // But if lifter had navigated to a historical day, rollover does not disturb their view
        state.value = state.value.copy(currentPageDate = day.minusDays(5))
        reactiveToday.value = nextDay.plusDays(1)
        settle()
        assertEquals(day.minusDays(5), state.value.currentPageDate)
    }

    @Test
    fun `invalidateCache keeps loadGenerations monotonic so stale load cannot overwrite fresh page and cleans stale keys via channel`() {
        val firstLoadGate = CompletableDeferred<WorkoutPageState>()
        var loadCall = 0
        val stalePage = testPage(day, exercises = listOf(testExercise(name = "Stale Exercise")))
        val freshPage = testPage(day, exercises = listOf(testExercise(name = "Fresh Exercise")))
        val customLoader = object : WorkoutPageLoader {
            override val caches = PageSupportCaches()
            override suspend fun load(date: LocalDate, periodization: ProgramPeriodization?): WorkoutPageState {
                val call = ++loadCall
                return if (call == 1) {
                    withContext(NonCancellable) { firstLoadGate.await() }
                } else {
                    freshPage
                }
            }
        }
        val state = MutableStateFlow(WorkoutSessionState(currentPageDate = day))
        val resolved = ConcurrentHashMap<BackoffKey, CompletableDeferred<Long>>()
        val pendingDeletes = ConcurrentHashMap.newKeySet<BackoffKey>()
        val toggleDbChannel = Channel<suspend () -> Unit>(Channel.UNLIMITED)
        val staleKey = BackoffKey(day, -1L)
        val freshKey = BackoffKey(day, -2L)
        resolved[staleKey] = CompletableDeferred(10L)
        pendingDeletes.add(staleKey)

        val pages = WorkoutSessionPages(
            state = state,
            scope = scope,
            ioDispatcher = testDispatcher,
            defaultDispatcher = testDispatcher,
            pageLoader = customLoader,
            analyticsRepository = analyticsRepository,
            reactiveToday = MutableStateFlow(day),
            today = { day },
            resolvedBackoffIds = resolved,
            pendingBackoffDeletes = pendingDeletes,
            toggleDbChannel = toggleDbChannel,
        )

        pages.preloadDates(setOf(day))
        settle()
        pages.invalidateCache(day, setOf(day))
        settle()

        // A key added after invalidateCache must survive the queued cleanup of stale keys.
        resolved[freshKey] = CompletableDeferred(20L)
        val queuedCleanup = toggleDbChannel.tryReceive().getOrNull()
        assertTrue("invalidateCache must enqueue backoff cleanup via toggleDbChannel", queuedCleanup != null)
        // Run the queued cleanup as the consumer loop would.
        kotlinx.coroutines.runBlocking { queuedCleanup!!.invoke() }
        assertFalse("stale key must be removed", resolved.containsKey(staleKey))
        assertFalse("stale pending delete must be removed", pendingDeletes.contains(staleKey))
        assertTrue("fresh key added after invalidateCache must survive", resolved.containsKey(freshKey))

        // Now let the stale first load finish after the fresh load has already landed.
        firstLoadGate.complete(stalePage)
        settle()

        assertEquals(
            "stale load must not overwrite fresh page",
            "Fresh Exercise",
            state.value.pageCache[day]?.exercises?.single()?.template?.name
        )
    }
}
