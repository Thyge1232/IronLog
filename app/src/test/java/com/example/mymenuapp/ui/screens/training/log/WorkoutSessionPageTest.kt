package com.example.mymenuapp.ui.screens.training.log

import android.content.Context
import android.content.Intent
import com.example.mymenuapp.services.WorkoutTimerService
import io.mockk.mockkConstructor
import io.mockk.unmockkConstructor
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.ExerciseSlot
import com.example.mymenuapp.data.models.PlannedExercise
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
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.ProgressionEngine
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.domain.ResetSlotAdjustment
import com.example.mymenuapp.domain.SessionVerdict
import com.example.mymenuapp.domain.TimerManager
import com.example.mymenuapp.domain.TimerState
import com.example.mymenuapp.domain.TimeSource
import com.example.mymenuapp.testutil.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

// No runTest/advanceUntilIdle: init's midnight-rollover loop reschedules in virtual time and
// hangs the run. One shared UnconfinedTestDispatcher everywhere; [settle] never moves the clock.
class WorkoutSessionPageTest {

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

    /** Wall clock only; no test here is about time. */
    private val timeSource = object : TimeSource {
        override fun elapsedRealtimeMs() = 0L
        override fun wallClockMs() = System.currentTimeMillis()
    }

    private val pageLoader = FakeWorkoutPageLoader()
    private lateinit var viewModel: WorkoutSessionViewModel

    private val jsonParser = Json { ignoreUnknownKeys = true }
    private val activeProgram = MutableStateFlow<ProgramTemplate?>(null)
    private val exerciseRestSecondsFlow = MutableStateFlow<Map<Long, Int>>(emptyMap())
    private val backoffStrategy = ProgressionStrategy.RpeAuto(
        targetRpe = 8f,
        targetReps = 5,
        backoffPercentage = 0.85f,
        backoffSetCount = 2,
        smallestIncrementKg = 2.5f
    )
    private val rpeAutoJson = jsonParser.encodeToString(
        ProgressionStrategy.serializer(),
        ProgressionStrategy.RpeAuto(
            targetRpe = 7f,
            targetReps = 5,
            backoffPercentage = 0f,
            backoffSetCount = 0,
            smallestIncrementKg = 2.5f
        )
    )
    private val doubleProgressionJson = jsonParser.encodeToString(
        ProgressionStrategy.serializer(),
        ProgressionStrategy.DoubleProgression(
            minReps = 8,
            maxReps = 12,
            targetRpe = 8f,
            smallestIncrementKg = 2.5f
        )
    )

    /** Stands in for the screen. Cancelled in [tearDown] so a collector cannot outlive its test. */
    private val collectors = CoroutineScope(testDispatcher)

    /** Deliberately not `LocalDate.now()` — see [setUp]. */
    private val day: LocalDate = LocalDate.of(2026, 3, 4)

    @Before
    fun setUp() {
        every { userPrefsRepository.userPreferencesFlow } returns flowOf(
            UserPreferences(startDate = null, nextWorkoutIndex = 0, hasSeenAiDisclaimer = false)
        )
        every { userPrefsRepository.getSessionStart() } returns flowOf(null)
        every { userPrefsRepository.getExerciseRestSeconds(any()) } returns flowOf(null)
        every { userPrefsRepository.observeAllExerciseRestSeconds() } returns exerciseRestSecondsFlow
        every { targetRepository.getAllTargetsFlow() } returns flowOf(emptyMap())
        every { trainingProgramRepository.getActiveProgramFlow() } returns activeProgram
        every { trainingProgramRepository.getWorkoutDaysForProgram(any()) } returns flowOf(emptyList())
        every { analyticsRepository.getMuscleVolume(any(), any()) } returns flowOf(emptyList())
        every { timerManager.timerState } returns MutableStateFlow(TimerState())
        every { loggingRepository.observeLatestCompletedWorkoutId() } returns flowOf(null)
        coEvery { loggingRepository.getNextScheduledDayId() } returns null

        viewModel = WorkoutSessionViewModel(
            loggingRepository, userPrefsRepository, trainingProgramRepository,
            exerciseRepository, programRepository, targetRepository, analyticsRepository,
            workoutRepository, pageLoader, timerManager,
            jsonParser, context,
            testDispatcher, testDispatcher, testDispatcher,
            timeSource
        )
        // The ViewModel preloads LocalDate.now() from its own init. That is real behaviour, not
        // something to suppress — but it is not what any test here is about, and leaving it in
        // the record would make every "was this date loaded" assertion depend on the calendar.
        pageLoader.forgetLoads()
    }

    @After
    fun tearDown() {
        collectors.cancel()
    }

    // Never advances the clock (see class comment).
    private fun settle() = testDispatcher.scheduler.runCurrent()

    // pageCacheFlow/uiMetaFlow are stateIn(WhileSubscribed): nothing upstream runs until collected.
    private fun observePages() {
        collectors.launch { viewModel.pageCacheFlow.collect {} }
        collectors.launch { viewModel.uiMetaFlow.collect {} }
    }

    private fun page(date: LocalDate = day) = viewModel.pageCacheFlow.value[date]

    private fun sets(date: LocalDate = day) =
        page(date)?.exercises?.flatMap { it.sets } ?: emptyList()

    // ═══════════════════════════════════════════════════════════════════════
    // Page loading
    // ═══════════════════════════════════════════════════════════════════════

    @Test
    fun `a preloaded date lands in the cache as a finished page`() {
        observePages()
        pageLoader.givePage(testPage(day))

        viewModel.preloadDates(setOf(day))
        settle()

        val loaded = page()!!
        assertFalse("the spinner must be gone", loaded.isLoading)
        assertTrue(loaded.hasWorkout)
        assertEquals(1, loaded.exercises.size)
    }

    @Test
    fun `every visible date is loaded, not only the one in the middle`() {
        observePages()
        val dates = setOf(day.minusDays(1), day, day.plusDays(1))
        dates.forEach { pageLoader.givePage(testPage(it)) }

        viewModel.preloadDates(dates)
        settle()

        assertEquals(dates, pageLoader.loadedDates.toSet())
        // Containment, not equality: the cache also holds today, preloaded by the ViewModel's own
        // init. Asserting equality here would make the test pass or fail on the calendar.
        assertTrue(viewModel.pageCacheFlow.value.keys.containsAll(dates))
    }

    /** K3-06: the card's menu reads the exercise's own rest length through the ViewModel. */
    @Test
    fun `an exercise's saved rest time reaches the card state`() {
        exerciseRestSecondsFlow.value = mapOf(10L to 150)
        observePages()
        pageLoader.givePage(testPage(day))

        viewModel.preloadDates(setOf(day))
        settle()

        assertEquals(150, viewModel.exerciseRestSeconds.value[10L])
    }

    @Test
    fun `choosing a rest time updates the card state and the preference`() {
        viewModel.setExerciseRestSeconds(10L, 120)
        settle()

        assertEquals(120, viewModel.exerciseRestSeconds.value[10L])
        coVerify { userPrefsRepository.setExerciseRestSeconds(10L, 120) }
    }

    @Test
    fun `a rest day is cached as an empty page rather than left absent`() {
            observePages()
            // Nothing given to the loader for this date.
            viewModel.preloadDates(setOf(day))
            settle()

            val loaded = page()!!
            assertFalse("an absent page would leave the screen spinning", loaded.isLoading)
            assertFalse(loaded.hasWorkout)
            assertTrue(loaded.exercises.isEmpty())
        }

    @Test
    fun `a loader failure clears the spinner instead of leaving it turning`() {
            observePages()
            pageLoader.failWith = IllegalStateException("database gone")

            viewModel.preloadDates(setOf(day))
            settle()

            val loaded = page()!!
            assertFalse("a failed load must not look like a load in progress", loaded.isLoading)
            assertFalse(loaded.hasWorkout)
        }

    @Test
    fun `a date already loaded is not loaded a second time`() {
        observePages()
        pageLoader.givePage(testPage(day))

        viewModel.preloadDates(setOf(day))
        settle()
        viewModel.preloadDates(setOf(day))
        settle()

        assertEquals("one load, not two", 1, pageLoader.loadedDates.count { it == day })
    }

    // ═══════════════════════════════════════════════════════════════════════
    // Set logging
    // ═══════════════════════════════════════════════════════════════════════

    private fun givenPageWithOneOpenSet(weight: Double = 100.0, reps: Int = 5) {
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    testExercise(
                        sets = listOf(
                            testSet(id = 1000L, weight = weight, reps = reps, isCompleted = false)
                        )
                    )
                )
            )
        )
    }

    private fun givenPageWithTwoOpenSets() {
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    testExercise(
                        sets = listOf(
                            testSet(id = 1000L, setNumber = 1, isCompleted = false),
                            testSet(id = 1001L, setNumber = 2, isCompleted = false)
                        )
                    )
                )
            )
        )
    }

    @Test
    fun `completing a set marks it completed on the page`() {
        observePages()
        givenPageWithOneOpenSet()
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.toggleSetCompleted(setId = 1000L, isCompleted = true, date = day)
        settle()

        assertTrue(sets().single().isCompleted)
    }

    @Test
    fun `completing a set adds its volume to the page total`() {
        observePages()
        givenPageWithOneOpenSet(weight = 100.0, reps = 5)
        viewModel.preloadDates(setOf(day))
        settle()
        assertEquals("nothing logged yet", 0.0, page()!!.totalVolume, 0.001)

        viewModel.toggleSetCompleted(1000L, isCompleted = true, date = day)
        settle()

        assertEquals(500.0, page()!!.totalVolume, 0.001)
    }

    @Test
    fun `un-completing a set takes its volume back off`() {
        observePages()
        givenPageWithOneOpenSet(weight = 100.0, reps = 5)
        viewModel.preloadDates(setOf(day))
        settle()
        viewModel.toggleSetCompleted(1000L, isCompleted = true, date = day)
        settle()

        viewModel.toggleSetCompleted(1000L, isCompleted = false, date = day)
        settle()

        assertFalse(sets().single().isCompleted)
        assertEquals(0.0, page()!!.totalVolume, 0.001)
    }

    @Test
    fun `ticking a set with a placeholder weight logs the shown target`() {
        observePages()
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    testExercise(
                        sets = listOf(
                            testSet(
                                id = 1000L, setNumber = 1, weight = 0.0, reps = 5, rpe = 8f
                            )
                        ),
                        suggestedWeight = 100.0,
                        strategy = backoffStrategy.copy(backoffSetCount = 0)
                    )
                )
            )
        )
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.toggleSetCompleted(1000L, true, day)
        settle()

        val logged = sets().first { it.id == 1000L }
        assertEquals(100.0, logged.weight, 0.001)
        assertEquals(500.0, page()!!.totalVolume, 0.001)
        coVerify { loggingRepository.updateSetAtomically(1000L, 100.0, 5, 8f) }
    }

    @Test
    fun `changing the top-set weight replaces auto back-offs with the preview`() {
        observePages()
        val staleBackoff = testSet(
            id = 2001L,
            setNumber = 2,
            weight = 50.0,
            reps = 5,
            isCompleted = false,
            isAutoGenerated = true
        )
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    testExercise(
                        sets = listOf(
                            testSet(
                                id = 1000L,
                                setNumber = 1,
                                weight = 100.0,
                                reps = 5,
                                isCompleted = true
                            ),
                            staleBackoff
                        ),
                        strategy = backoffStrategy
                    )
                )
            )
        )
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.updateSetAtomically(1000L, 110.0, 5, 8f, day)
        settle()

        val expected = ProgressionEngine.calculatePreviewBackoffs(110.0, 8f, backoffStrategy)
        val autoSets = sets().filter { it.isAutoGenerated }
        assertEquals(expected.size, autoSets.size)
        expected.forEachIndexed { index, metric ->
            assertEquals(metric.weight, autoSets[index].weight, 0.001)
            // A literal, not metric.rpe: the engine answer would follow the RPE branch wherever it moved.
            assertEquals("top-set RPE 8 is two under, floored at 7", 7f, autoSets[index].rpe)
        }
        coVerify { loggingRepository.deleteSet(2001L) }
    }

    // R7:LOGIC-005: an edited top set at RPE 10 still gets the plan's back-off RPE, not 8.
    @Test
    fun `an edited top set's previews use the strategy's target rpe`() {
        observePages()
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    testExercise(
                        sets = listOf(
                            testSet(id = 1000L, setNumber = 1, weight = 100.0, rpe = 10f)
                        ),
                        strategy = backoffStrategy
                    )
                )
            )
        )
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.updateSetAtomically(1000L, 110.0, 5, 10f, day)
        settle()

        assertEquals(7f, sets().first { it.isAutoGenerated }.rpe)
    }

    // Same serial channel as toggles; without it the two writes race in separate coroutines.
    @Test
    fun `two quick set updates are written in order and the last value wins`() {
        observePages()
        givenPageWithOneOpenSet()
        viewModel.preloadDates(setOf(day))
        settle()

        val written = mutableListOf<Double>()
        val firstWrite = CompletableDeferred<Unit>()
        coEvery { loggingRepository.updateSetAtomically(1000L, any(), any(), any()) } coAnswers {
            written += arg<Double>(1)
            if (written.size == 1) firstWrite.await()
        }

        viewModel.updateSetAtomically(1000L, 100.0, 5, 8f, day)
        viewModel.updateSetAtomically(1000L, 105.0, 5, 8f, day)
        settle()

        assertEquals("the second write must queue behind the first", listOf(100.0), written)
        firstWrite.complete(Unit)
        settle()

        assertEquals(listOf(100.0, 105.0), written)
        assertEquals("the row must end on the last edit", 105.0, written.last(), 0.001)
    }

    @Test
    fun `editing the top set keeps a performed back-off`() {
        observePages()
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    testExercise(
                        sets = listOf(
                            testSet(
                                id = 1000L, setNumber = 1, weight = 100.0, isCompleted = true
                            ),
                            testSet(
                                id = 2001L,
                                setNumber = 2,
                                weight = 85.0,
                                isCompleted = true,
                                isAutoGenerated = true
                            ),
                            testSet(
                                id = 2002L,
                                setNumber = 3,
                                weight = 85.0,
                                isCompleted = false,
                                isAutoGenerated = true
                            )
                        ),
                        strategy = backoffStrategy
                    )
                )
            )
        )
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.updateSetAtomically(1000L, 110.0, 5, 8f, day)
        settle()

        assertTrue("a performed back-off is logged work", sets().any { it.id == 2001L })
        assertTrue("the preview that was never performed is rebuilt", sets().none { it.id == 2002L })
        coVerify(exactly = 0) { loggingRepository.deleteSet(2001L) }
        coVerify { loggingRepository.deleteSet(2002L) }
        assertEquals("both the top set and the performed back-off", 975.0, page()!!.totalVolume, 0.001)
    }

    @Test
    fun `undoing the top set keeps a performed back-off and drops the preview`() {
        observePages()
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    testExercise(
                        sets = listOf(
                            testSet(
                                id = 1000L, setNumber = 1, weight = 100.0, isCompleted = true
                            ),
                            testSet(
                                id = 2001L,
                                setNumber = 2,
                                weight = 85.0,
                                isCompleted = true,
                                isAutoGenerated = true
                            ),
                            testSet(
                                id = 2002L,
                                setNumber = 3,
                                weight = 85.0,
                                isCompleted = false,
                                isAutoGenerated = true
                            )
                        ),
                        strategy = backoffStrategy
                    )
                )
            )
        )
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.toggleSetCompleted(1000L, false, day)
        settle()

        assertEquals(1, sets().count { it.isAutoGenerated && it.isCompleted })
        assertTrue("a performed back-off is logged work and stays", sets().any { it.id == 2001L })
        assertTrue("the unperformed preview is gone", sets().none { it.id == 2002L })
        coVerify(exactly = 0) { loggingRepository.deleteSet(2001L) }
        coVerify { loggingRepository.deleteSet(2002L) }
    }

    @Test
    fun `re-ticking the top set does not duplicate its back-offs`() {
        observePages()
        var insertedId = 3000L
        coEvery {
            loggingRepository.addSetToExerciseAndReturnId(100L, any())
        } coAnswers { ++insertedId }
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    testExercise(
                        sets = listOf(testSet(id = 1000L, setNumber = 1, weight = 100.0)),
                        strategy = backoffStrategy
                    )
                )
            )
        )
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.toggleSetCompleted(1000L, true, day)
        settle()
        val firstCount = sets().count { it.isAutoGenerated }

        viewModel.toggleSetCompleted(1000L, false, day)
        settle()
        assertEquals(
            "undo must remove every auto back-off",
            0,
            sets().count { it.isAutoGenerated }
        )

        viewModel.toggleSetCompleted(1000L, true, day)
        settle()
        val secondIds = sets().filter { it.isAutoGenerated }.map { it.id }.toSet()
        assertEquals(firstCount, secondIds.size)
        assertEquals(setOf(3003L, 3004L), secondIds)
    }

    @Test
    fun `re-ticking the top set keeps a performed back-off in state and database`() {
        observePages()
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    testExercise(
                        sets = listOf(
                            testSet(
                                id = 1000L, setNumber = 1, weight = 100.0, isCompleted = true
                            ),
                            testSet(
                                id = 2001L,
                                setNumber = 2,
                                weight = 85.0,
                                isCompleted = true,
                                isAutoGenerated = true
                            ),
                            testSet(
                                id = 2002L,
                                setNumber = 3,
                                weight = 85.0,
                                isCompleted = false,
                                isAutoGenerated = true
                            )
                        ),
                        strategy = backoffStrategy
                    )
                )
            )
        )
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.toggleSetCompleted(1000L, isCompleted = true, date = day)
        settle()

        assertTrue("a performed back-off is logged work", sets().any { it.id == 2001L })
        assertTrue("the stale preview is gone", sets().none { it.id == 2002L })
        coVerify(exactly = 0) { loggingRepository.deleteSet(2001L) }
        coVerify { loggingRepository.deleteSet(2002L) }
    }

    @Test
    fun `completing a set is written to the database`() {
        observePages()
        givenPageWithOneOpenSet()
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.toggleSetCompleted(1000L, isCompleted = true, date = day)
        settle()

        coVerify { loggingRepository.updateSetCompleted(1000L, true) }
    }

    @Test
    fun `completing a set starts the rest timer`() {
        // The single most-repeated interaction in the app: log a set, get a countdown, without
        // touching anything else. A set must remain unlogged, or this is the session's last set.
        observePages()
        givenPageWithTwoOpenSets()
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.toggleSetCompleted(1000L, isCompleted = true, date = day)
        settle()

        io.mockk.verify { timerManager.startTimer(any()) }
    }

    // K3:BUG-02 / R7:LOGIC-001 / K3:TEST-01: an exercise's own rest length must start the service
    // and stay out of the persisted default.
    @Test
    fun `an exercise's own rest time starts the foreground service without changing the default`() {
        exerciseRestSecondsFlow.value = mapOf(10L to 90)
        observePages()
        // A set must remain unlogged: after the session's last set no timer starts (LOGIC-031).
        givenPageWithTwoOpenSets()
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.toggleSetCompleted(1000L, isCompleted = true, date = day)
        settle()

        verify { timerManager.startTimer(90) }
        verify { context.startForegroundService(any()) }
        coVerify(exactly = 0) { userPrefsRepository.setRestTimerSeconds(any()) }
    }

    // R7:LOGIC-001: the next automatic rest must use the global default, not the previous
    // exercise's own length, and must not persist either.
    @Test
    fun `an exercise's own rest does not become the default for the next exercise`() {
        exerciseRestSecondsFlow.value = mapOf(10L to 90)
        observePages()
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    testExercise(
                        plannedId = 100L, templateId = 10L, name = "Bench Press",
                        sets = listOf(testSet(id = 1000L, plannedExerciseId = 100L))
                    ),
                    testExercise(
                        plannedId = 200L, templateId = 20L, name = "Incline Press",
                        sets = listOf(
                            testSet(id = 2000L, plannedExerciseId = 200L),
                            // One set stays unlogged, so the second timer is a rest between sets
                            // and not the session's last set (LOGIC-031).
                            testSet(id = 2001L, plannedExerciseId = 200L, setNumber = 2)
                        )
                    )
                )
            )
        )
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.toggleSetCompleted(1000L, isCompleted = true, date = day)
        settle()
        viewModel.toggleSetCompleted(2000L, isCompleted = true, date = day)
        settle()

        verify { timerManager.startTimer(90) }
        verify { timerManager.startTimer(180) }
        coVerify(exactly = 0) { userPrefsRepository.setRestTimerSeconds(any()) }
        assertEquals(180, viewModel.state.value.restTimerDuration)
    }

    // LOGIC-007: the preset menu changes this rest; the persisted default belongs to Settings.
    @Test
    fun `a rest preset starts that countdown without touching the saved default`() {
        observePages()
        givenPageWithOneOpenSet()
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.startRestTimer(240)
        settle()

        verify { timerManager.startTimer(240) }
        coVerify(exactly = 0) { userPrefsRepository.setRestTimerSeconds(any()) }
        assertEquals(
            "regningen må ikke ændre standardhvile",
            180,
            viewModel.state.value.restTimerDuration
        )
    }

    @Test
    fun `un-completing a set does not start a rest timer`() {
        observePages()
        givenPageWithOneOpenSet()
        viewModel.preloadDates(setOf(day))
        settle()
        viewModel.toggleSetCompleted(1000L, isCompleted = true, date = day)
        settle()
        io.mockk.clearMocks(timerManager, answers = false)

        viewModel.toggleSetCompleted(1000L, isCompleted = false, date = day)
        settle()

        io.mockk.verify(exactly = 0) { timerManager.startTimer(any()) }
    }

    @Test
    fun `the first completed set of the day starts the session clock`() {
        // The clock is what the summary's duration is measured from, so starting it late
        // understates every session.
        observePages()
        givenPageWithOneOpenSet()
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.toggleSetCompleted(1000L, isCompleted = true, date = day)
        settle()

        coVerify { userPrefsRepository.saveSessionStart(any(), day) }
    }

    @Test
    fun `un-completing the only logged set clears the session clock again`() {
            // Otherwise a mis-tap at 08:00 that is undone immediately still dates the session
            // from 08:00, and the summary reports hours of training that did not happen.
            observePages()
            givenPageWithOneOpenSet()
            viewModel.preloadDates(setOf(day))
            settle()
            viewModel.toggleSetCompleted(1000L, isCompleted = true, date = day)
            settle()

            viewModel.toggleSetCompleted(1000L, isCompleted = false, date = day)
            settle()

            coVerify { userPrefsRepository.clearSessionStart() }
        }

    // The guard must return@launch, not return@withLock, or the DB write runs while the page,
    // rest timer and session clock updates are skipped.
    @Test
    fun `toggling a set on a date with no page is dropped whole, not applied by halves`() {
        observePages()

        viewModel.toggleSetCompleted(1000L, isCompleted = true, date = day)
        settle()

        assertNull("no page is invented for the date", page())
        coVerify(exactly = 0) { loggingRepository.updateSetCompleted(any(), any()) }
        io.mockk.verify(exactly = 0) { timerManager.startTimer(any()) }
        coVerify(exactly = 0) { userPrefsRepository.saveSessionStart(any(), any()) }
    }

    @Test
    fun `committing active RPE input with empty string preserves existing set RPE`() {
        observePages()
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    testExercise(
                        plannedId = 100L,
                        sets = listOf(
                            testSet(id = 1000L, plannedExerciseId = 100L, weight = 100.0, reps = 5, rpe = 8.5f, isCompleted = false)
                        )
                    )
                )
            )
        )
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.setActiveInput(exerciseId = 100L, setId = 1000L, type = AdjustType.RPE, initialValue = "")
        viewModel.commitActiveInput(day)
        settle()

        val set = sets().single { it.id == 1000L }
        assertEquals(8.5f, set.rpe)
    }

    @Test
    fun `onNextInputRequested on RPE with empty string preserves existing set RPE`() {
        observePages()
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    testExercise(
                        plannedId = 100L,
                        sets = listOf(
                            testSet(id = 1000L, plannedExerciseId = 100L, weight = 100.0, reps = 5, rpe = 8.0f, isCompleted = false)
                        )
                    )
                )
            )
        )
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.setActiveInput(exerciseId = 100L, setId = 1000L, type = AdjustType.RPE, initialValue = "")
        viewModel.onNextInputRequested(day)
        settle()

        val set = sets().single { it.id == 1000L }
        assertEquals(8.0f, set.rpe)
    }

    // UX-008: the pad's echo must show the value the row shows, not an empty strip that looks unpressed.
    @Test
    fun `Next from weight pre-fills the reps field with the logged value`() {
        observePages()
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    testExercise(
                        plannedId = 100L,
                        sets = listOf(
                            testSet(id = 1000L, plannedExerciseId = 100L, weight = 100.0, reps = 5, rpe = 8f)
                        )
                    )
                )
            )
        )
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.setActiveInput(exerciseId = 100L, setId = 1000L, type = AdjustType.WEIGHT, initialValue = "100")
        viewModel.onNextInputRequested(day)
        settle()

        val next = requireNotNull(viewModel.activeInput.value)
        assertEquals(AdjustType.REPS, next.type)
        assertEquals("5", next.currentValue)
        assertTrue("the pre-filled value is replaced by the first digit", next.isFirstKeystroke)
    }

    @Test
    fun `Next from reps pre-fills the RPE field with the logged value`() {
        observePages()
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    testExercise(
                        plannedId = 100L,
                        sets = listOf(
                            testSet(id = 1000L, plannedExerciseId = 100L, weight = 100.0, reps = 5, rpe = 8.5f)
                        )
                    )
                )
            )
        )
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.setActiveInput(exerciseId = 100L, setId = 1000L, type = AdjustType.REPS, initialValue = "5")
        viewModel.onNextInputRequested(day)
        settle()

        val next = requireNotNull(viewModel.activeInput.value)
        assertEquals(AdjustType.RPE, next.type)
        assertEquals("8.5", next.currentValue)
        assertTrue(next.isFirstKeystroke)
    }

    @Test
    fun `Next from RPE pre-fills the next set's weight so the pad echoes the row`() {
        observePages()
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    testExercise(
                        plannedId = 100L,
                        sets = listOf(
                            testSet(id = 1000L, plannedExerciseId = 100L, setNumber = 1, weight = 100.0, reps = 5, rpe = 8f),
                            testSet(id = 1001L, plannedExerciseId = 100L, setNumber = 2, weight = 110.0, reps = 5)
                        )
                    )
                )
            )
        )
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.setActiveInput(exerciseId = 100L, setId = 1000L, type = AdjustType.RPE, initialValue = "8")
        viewModel.onNextInputRequested(day)
        settle()

        val next = requireNotNull(viewModel.activeInput.value)
        assertEquals(1001L, next.setId)
        assertEquals(AdjustType.WEIGHT, next.type)
        assertEquals("110", next.currentValue)
        assertTrue(next.isFirstKeystroke)
    }

    // S01B: "12" er ikke 1,2 på 0,5-trin; rækken beholder sin værdi. Guarden sidder i skrivestien, før DB-kaldet.
    @Test
    fun `an RPE off the 1 to 10 half-step grid is refused before the row is written`() {
        observePages()
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    testExercise(
                        plannedId = 100L,
                        sets = listOf(
                            testSet(id = 1000L, plannedExerciseId = 100L, weight = 100.0, reps = 5, rpe = 8f, isCompleted = false)
                        )
                    )
                )
            )
        )
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.setActiveInput(exerciseId = 100L, setId = 1000L, type = AdjustType.RPE, initialValue = "12")
        viewModel.commitActiveInput(day)
        settle()

        assertEquals("rækken beholder sin værdi", 8f, sets().single { it.id == 1000L }.rpe)
        coVerify(exactly = 0) { loggingRepository.updateSetAtomically(1000L, any(), any(), any()) }
    }

    @Test
    fun `an RPE above 10 typed before Next is refused before the row is written`() {
        observePages()
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    testExercise(
                        plannedId = 100L,
                        sets = listOf(
                            testSet(id = 1000L, plannedExerciseId = 100L, weight = 100.0, reps = 5, rpe = 8f, isCompleted = false)
                        )
                    )
                )
            )
        )
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.setActiveInput(exerciseId = 100L, setId = 1000L, type = AdjustType.RPE, initialValue = "10.5")
        viewModel.onNextInputRequested(day)
        settle()

        assertEquals("rækken beholder sin værdi", 8f, sets().single { it.id == 1000L }.rpe)
        coVerify(exactly = 0) { loggingRepository.updateSetAtomically(1000L, any(), any(), any()) }
    }

    // ═══════════════════════════════════════════════════════════════════════
    // Adding and removing sets
    // ═══════════════════════════════════════════════════════════════════════

    @Test
    fun `an added set continues the numbering and copies the previous set`() {
            observePages()
            givenPageWithOneOpenSet(weight = 102.5, reps = 6)
            viewModel.preloadDates(setOf(day))
            settle()

            viewModel.addSet(plannedExerciseId = 100L, date = day)
            settle()

            val added = sets().maxByOrNull { it.setNumber }!!
            assertEquals(2, added.setNumber)
            assertEquals("the bar is still loaded from the last set", 102.5, added.weight, 0.001)
            assertEquals(6, added.reps)
            assertFalse("a new set starts open", added.isCompleted)
        }

    @Test
    fun `an added set is numbered after a performed back-off`() {
        observePages()
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    testExercise(
                        sets = listOf(
                            testSet(
                                id = 1000L, setNumber = 1, weight = 100.0, isCompleted = true
                            ),
                            testSet(
                                id = 2001L,
                                setNumber = 2,
                                weight = 85.0,
                                isCompleted = true,
                                isAutoGenerated = true
                            )
                        ),
                        strategy = backoffStrategy
                    )
                )
            )
        )
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.addSet(plannedExerciseId = 100L, date = day)
        settle()

        val added = sets().maxByOrNull { it.setNumber }!!
        assertEquals(3, added.setNumber)
        assertEquals(
            "set numbers stay unique",
            sets().size,
            sets().map { it.setNumber }.distinct().size
        )
    }

    @Test
    fun `an added set is not counted as volume until it is logged`() {
        observePages()
        givenPageWithOneOpenSet()
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.addSet(100L, day)
        settle()

        assertEquals(0.0, page()!!.totalVolume, 0.001)
    }

    @Test
    fun `adding a set to an exercise that is not on the page does nothing`() {
            observePages()
            givenPageWithOneOpenSet()
            viewModel.preloadDates(setOf(day))
            settle()

            viewModel.addSet(plannedExerciseId = 999L, date = day)
            settle()

            assertEquals(1, sets().size)
        }

    @Test
    fun `adding a set removes the stale preview rows from the database`() {
        observePages()
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    testExercise(
                        sets = listOf(
                            testSet(id = 1000L, setNumber = 1, isCompleted = true),
                            testSet(id = 2002L, setNumber = 2, isAutoGenerated = true)
                        )
                    )
                )
            )
        )
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.addSet(plannedExerciseId = 100L, date = day)
        settle()

        assertTrue("the preview row leaves the screen", sets().none { it.id == 2002L })
        coVerify(exactly = 1) { loggingRepository.deleteSet(2002L) }
    }

    // K3:DATA-07: set writes share the serial channel, so a new row cannot overtake a toggle.
    @Test
    fun `an added set is written after the pending set toggle`() {
        observePages()
        givenPageWithOneOpenSet()
        viewModel.preloadDates(setOf(day))
        settle()

        val release = CompletableDeferred<Unit>()
        coEvery { loggingRepository.updateSetCompleted(1000L, true) } coAnswers { release.await() }
        viewModel.toggleSetCompleted(1000L, isCompleted = true, date = day)
        settle()
        viewModel.addSet(plannedExerciseId = 100L, date = day)
        settle()

        coVerify(exactly = 0) { loggingRepository.addSetToExerciseAndReturnId(any(), any()) }
        release.complete(Unit)
        settle()

        coVerify(exactly = 1) { loggingRepository.addSetToExerciseAndReturnId(100L, any()) }
    }

    // K3:DATA-07: the insert and the write that follows share the channel, so an edit tapped
    // while the row is being created still carries the temp id. It must land on the new row
    // instead of looking like a ghost set.
    @Test
    fun `an edit tapped while the set is being added lands on the new row`() {
        observePages()
        givenPageWithOneOpenSet()
        viewModel.preloadDates(setOf(day))
        settle()

        val release = CompletableDeferred<Long>()
        coEvery { loggingRepository.addSetToExerciseAndReturnId(100L, any()) } coAnswers {
            release.await()
        }
        viewModel.addSet(plannedExerciseId = 100L, date = day)
        settle()
        val tempId = sets().maxByOrNull { it.setNumber }!!.id
        assertTrue("the set is on screen before its row exists", tempId < 0)

        viewModel.updateSetAtomically(tempId, 150.0, 5, 8f, day)
        settle()
        release.complete(9001L)
        settle()

        coVerify(exactly = 1) { loggingRepository.updateSetAtomically(9001L, 150.0, 5, 8f) }
    }

    // K3:DATA-07
    @Test
    fun `a deleted set waits for the pending set toggle`() {
        observePages()
        givenPageWithOneOpenSet()
        viewModel.preloadDates(setOf(day))
        settle()

        val release = CompletableDeferred<Unit>()
        coEvery { loggingRepository.updateSetCompleted(1000L, true) } coAnswers { release.await() }
        viewModel.toggleSetCompleted(1000L, isCompleted = true, date = day)
        settle()
        viewModel.deleteSetWithUndo(setId = 1000L, date = day)
        settle()

        coVerify(exactly = 0) { loggingRepository.deleteSet(1000L) }
        release.complete(Unit)
        settle()

        coVerify(exactly = 1) { loggingRepository.deleteSet(1000L) }
    }

    // K3:DATA-07
    @Test
    fun `undo waits for the delete it undoes`() {
        observePages()
        givenPageWithOneOpenSet()
        viewModel.preloadDates(setOf(day))
        settle()
        val payload = SetUndoPayload(day, testSet(id = 1000L), listOf(1000L))
        val release = CompletableDeferred<Unit>()
        coEvery { loggingRepository.updateSetCompleted(1000L, true) } coAnswers { release.await() }
        viewModel.toggleSetCompleted(1000L, isCompleted = true, date = day)
        settle()

        viewModel.undoSetDelete(payload)
        settle()

        coVerify(exactly = 0) { loggingRepository.restoreSet(any()) }
        release.complete(Unit)
        settle()

        coVerify(exactly = 1) { loggingRepository.restoreSet(any()) }
    }

    // K3:CACHE-01: the record has to be re-read after a completed-set write, or the next page keeps the old bar.
    @Test
    fun `editing a set drops the cached personal record`() {
        observePages()
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    testExercise(
                        sets = listOf(
                            testSet(id = 1000L, weight = 100.0, reps = 5, isCompleted = true)
                        )
                    )
                )
            )
        )
        viewModel.preloadDates(setOf(day))
        settle()
        pageLoader.caches.putPersonalRecords(1L, mapOf(10L to 140.0))

        viewModel.updateSetAtomically(1000L, 110.0, 5, 8f, day)
        settle()

        assertEquals(
            listOf(10L),
            pageLoader.caches.missingPrIds(1L, listOf(10L))
        )
    }

    // K3:CACHE-01
    @Test
    fun `a cleared record cache does not erase the session PR flag`() {
        observePages()
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    testExercise(
                        sets = listOf(
                            testSet(id = 1000L, weight = 110.0, reps = 5, isCompleted = true)
                        ),
                        historicalBest1RM = 100.0
                    )
                )
            )
        )
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.updateSetAtomically(1000L, 111.0, 5, 8f, day)
        settle()
        viewModel.updateSetAtomically(1000L, 112.0, 5, 8f, day)
        settle()

        assertTrue(page()!!.exercises.single().isPrInSession)
    }

    // K3:CACHE-04: the date strip shows whole weeks, so a day's preload must bring its week's labels.
    @Test
    fun `preloading a day fetches the whole week's day labels`() {
        val ranges = mutableListOf<Pair<LocalDate, LocalDate>>()
        coEvery { analyticsRepository.getDayLabelsInRange(any(), any()) } answers {
            ranges += firstArg<LocalDate>() to secondArg()
            emptyMap()
        }

        viewModel.preloadDates(setOf(day))
        settle()

        assertTrue(
            "expected the Monday-Sunday span of $day, got $ranges",
            ranges.contains(day.with(DayOfWeek.MONDAY) to day.with(DayOfWeek.SUNDAY))
        )
    }

    /** Stands in for the snackbar: each delete hands its own undo payload to the screen. */
    private fun collectSetDeletes(): List<SetUndoPayload> {
        val received = mutableListOf<SetUndoPayload>()
        collectors.launch { viewModel.setDeletedEvent.collect { received += it } }
        return received
    }

    @Test
    fun `a set can be deleted and put back`() {
        observePages()
        val deletes = collectSetDeletes()
        givenPageWithOneOpenSet()
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.deleteSetWithUndo(setId = 1000L, date = day)
        settle()
        assertTrue("the row must leave the screen at once", sets().isEmpty())

        viewModel.undoSetDelete(deletes.single())
        settle()

        coVerify { loggingRepository.restoreSet(match { it.id == 1000L }) }
        assertEquals("undo reloads the page from the database", 1, sets().size)
    }

    @Test
    fun `undoing a preview set inserts it with a real primary key`() {
        observePages()
        val deletes = collectSetDeletes()
        val previewId = -100_000_001L
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    testExercise(
                        sets = listOf(
                            testSet(
                                id = previewId,
                                setNumber = 1,
                                weight = 85.0,
                                isAutoGenerated = true
                            )
                        )
                    )
                )
            )
        )
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.deleteSetWithUndo(setId = previewId, date = day)
        settle()
        viewModel.undoSetDelete(deletes.single())
        settle()

        coVerify {
            loggingRepository.restoreSet(match { it.id == 0L && !it.isAutoGenerated })
        }
    }

    @Test
    fun `each snackbar undoes its own set, not whichever was deleted last`() {
        // The payload used to be one field on the ViewModel, so deleting a second set while the
        // first snackbar was still up made that snackbar's Undo restore the SECOND set — and left
        // the second snackbar's Undo doing nothing at all.
        observePages()
        val deletes = collectSetDeletes()
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    testExercise(
                        sets = listOf(
                            testSet(id = 1000L, setNumber = 1),
                            testSet(id = 1001L, setNumber = 2)
                        )
                    )
                )
            )
        )
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.deleteSetWithUndo(setId = 1000L, date = day)
        settle()
        viewModel.deleteSetWithUndo(setId = 1001L, date = day)
        settle()
        assertEquals("both deletes must reach the screen", 2, deletes.size)

        viewModel.undoSetDelete(deletes.first())
        settle()

        coVerify { loggingRepository.restoreSet(match { it.id == 1000L }) }
        coVerify(exactly = 0) { loggingRepository.restoreSet(match { it.id == 1001L }) }
    }

    // ═══════════════════════════════════════════════════════════════════════
    // Adding exercises
    // ═══════════════════════════════════════════════════════════════════════

    @Test
    fun `an exercise added to a day carries no invented progression`() {
        observePages()
        pageLoader.givePage(testPage(day))
        viewModel.preloadDates(setOf(day))
        settle()
        coEvery { loggingRepository.createBlankSession(day) } returns 1L
        val batches = mutableListOf<List<Pair<PlannedExercise, List<SetInput>>>>()
        coEvery { loggingRepository.insertExerciseBatch(capture(batches)) } returns listOf(
            LoggingRepository.InsertExerciseResult(55L, mapOf(1 to 66L))
        )
        coEvery { exerciseRepository.getExercisesByIds(any()) } returns
            listOf(Exercise(id = 10L, name = "Bench Press", isCustom = false))

        viewModel.addExercisesToWorkout(listOf(10L), day)
        settle()

        // R5:LOGIC-003c: a stored RpeAuto 8@8 made the reload print "Plan: 8 reps @ 8" for a lift
        // nobody had programmed.
        assertNull(
            "no progression may be invented for an exercise added from the picker",
            batches.single().single().first.progressionStrategyJson
        )
    }

    // ═══════════════════════════════════════════════════════════════════════
    // Finishing a workout
    // ═══════════════════════════════════════════════════════════════════════

    private fun givenLoggedSession() {
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    testExercise(
                        sets = listOf(
                            testSet(id = 1000L, weight = 100.0, reps = 5, isCompleted = true)
                        ),
                        historicalBest1RM = 100.0
                    )
                )
            )
        )
    }

    private fun givenActiveProgram(
        block: BlockType = BlockType.ACCUMULATION,
        weekInBlock: Int = 1,
        currentWeek: Int = 1,
        autoSyncTargets: Boolean = false
    ) {
        val program = ProgramTemplate(
            id = 7L,
            name = "Test Program",
            isActive = true,
            blockType = block.name,
            currentWeek = currentWeek,
            weekInBlock = weekInBlock,
            autoSyncTargets = autoSyncTargets
        )
        activeProgram.value = program
        coEvery { programRepository.getProgramById(7L) } returns program
        settle()
    }

    private fun rpeAutoExercise(
        plannedId: Long,
        weight: Double,
        reps: Int,
        rpe: Float?,
        failures: Int = 0,
        name: String = "Bench Press",
        isAutoGenerated: Boolean = false
    ): ExerciseWithSets {
        val built = testExercise(
            plannedId = plannedId,
            name = name,
            sets = listOf(
                testSet(
                    id = plannedId * 10,
                    plannedExerciseId = plannedId,
                    weight = weight,
                    reps = reps,
                    rpe = rpe,
                    isCompleted = true,
                    isAutoGenerated = isAutoGenerated
                )
            )
        )
        return built.copy(
            exercise = built.exercise.copy(
                progressionStrategyJson = rpeAutoJson,
                progressionPreset = "CUSTOM",
                consecutiveFailures = failures
            )
        )
    }

    private fun doubleProgressionExercise(
        plannedId: Long,
        weight: Double,
        reps: Int,
        prescribedReps: Int = 8
    ): ExerciseWithSets {
        val built = testExercise(
            plannedId = plannedId,
            sets = listOf(
                testSet(
                    id = plannedId * 10,
                    plannedExerciseId = plannedId,
                    weight = weight,
                    reps = reps,
                    rpe = 8f,
                    isCompleted = true
                )
            )
        )
        return built.copy(
            exercise = built.exercise.copy(
                targetReps = prescribedReps,
                progressionStrategyJson = doubleProgressionJson,
                progressionPreset = "CUSTOM"
            )
        )
    }

    private fun captureTargetUpdates(): List<LoggingRepository.TargetUpdate> {
        val captured = mutableListOf<List<LoggingRepository.TargetUpdate>>()
        coVerify {
            loggingRepository.completeWorkoutAndProgressTargets(
                workoutId = any(), sleep = any(), stress = any(), fatigueRating = any(),
                bodyweightKg = any(), targetUpdates = capture(captured), slotUpdates = any(),
                durationMinutes = any(), blockType = any(), weekInBlock = any(),
                sessionStartedAt = any()
            )
        }
        return captured.single()
    }

    private fun captureSlotUpdates(): List<LoggingRepository.SlotUpdate> {
        val captured = mutableListOf<List<LoggingRepository.SlotUpdate>>()
        coVerify {
            loggingRepository.completeWorkoutAndProgressTargets(
                workoutId = any(), sleep = any(), stress = any(), fatigueRating = any(),
                bodyweightKg = any(), targetUpdates = any(), slotUpdates = capture(captured),
                durationMinutes = any(), blockType = any(), weekInBlock = any(),
                sessionStartedAt = any()
            )
        }
        return captured.single()
    }

    @Test
    fun `finishing marks the workout completed on the page`() {
        observePages()
        givenLoggedSession()
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.finishWorkout(day, sleep = 7, stress = 3, fatigueRating = 6f)
        settle()

        assertTrue(page()!!.workout!!.isCompleted)
    }

    // The first write is held open, so the second toggle is still queued when finishWorkout starts.
    @Test
    fun `finishing writes a queued set toggle before it saves the workout`() {
        observePages()
        givenPageWithTwoOpenSets()
        viewModel.preloadDates(setOf(day))
        settle()

        val firstWrite = CompletableDeferred<Unit>()
        coEvery { loggingRepository.updateSetCompleted(1000L, true) } coAnswers {
            firstWrite.await()
        }
        viewModel.toggleSetCompleted(1000L, true, day)
        settle()
        viewModel.toggleSetCompleted(1001L, true, day)
        settle()

        viewModel.finishWorkout(day, 7, 3, 6f)
        settle()

        firstWrite.complete(Unit)
        settle()

        coVerifyOrder {
            loggingRepository.updateSetCompleted(1001L, true)
            loggingRepository.completeWorkoutAndProgressTargets(
                any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any()
            )
        }
    }

    // The set write is held open, so finishWorkout's drain barrier must queue behind it.
    @Test
    fun `finishing waits for a queued set update before it saves the workout`() {
        observePages()
        // Et logget sæt: en tom session afvises før completion (WorkoutSessionFinish.kt:184).
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    testExercise(sets = listOf(testSet(id = 1000L, isCompleted = true)))
                )
            )
        )
        viewModel.preloadDates(setOf(day))
        settle()

        val release = CompletableDeferred<Unit>()
        coEvery { loggingRepository.updateSetAtomically(1000L, any(), any(), any()) } coAnswers {
            release.await()
        }

        viewModel.updateSetAtomically(1000L, 110.0, 5, 8f, day)
        settle()
        viewModel.finishWorkout(day, 7, 3, 6f)
        settle()

        coVerify(exactly = 0) {
            loggingRepository.completeWorkoutAndProgressTargets(
                any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any()
            )
        }

        release.complete(Unit)
        settle()

        coVerify(exactly = 1) {
            loggingRepository.completeWorkoutAndProgressTargets(
                any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any()
            )
        }
    }

    @Test
    fun `resuming does not reload a page while its set update is still queued`() {
        observePages()
        givenPageWithOneOpenSet()
        viewModel.preloadDates(setOf(day))
        viewModel.setCurrentPageDate(day)
        settle()
        pageLoader.forgetLoads()

        val release = CompletableDeferred<Unit>()
        coEvery { loggingRepository.updateSetAtomically(1000L, any(), any(), any()) } coAnswers {
            release.await()
        }
        viewModel.updateSetAtomically(1000L, 110.0, 5, 8f, day)
        settle()

        viewModel.onResume()
        settle()
        assertEquals(
            "reloading before the write lands would show the old weight",
            0, pageLoader.loadedDates.count { it == day }
        )

        release.complete(Unit)
        settle()
        assertEquals(1, pageLoader.loadedDates.count { it == day })
    }

    // isCompleted and targetDisplay must flip together; asserts the BRANCH ("✓"), not the format
    // (that is WorkoutPageBuildersTest).
    @Test
    fun `finishing swaps the headline line from the next target to what was lifted`() {
        observePages()
        givenLoggedSession()
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.finishWorkout(day, 7, 3, 6f)
        settle()

        val display = page()!!.exercises.single().targetDisplay
        assertNotNull("the completed row still needs a headline line", display)
        assertTrue(
            "expected the completed form, got \"$display\"",
            display!!.startsWith("✓")
        )
        assertTrue(
            "it should name the set that was actually lifted, got \"$display\"",
            display.contains("100 kg × 5")
        )
    }

    // Rows without a progression update must also be rewritten. Both rows get a non-null loaded
    // targetDisplay, or the unlogged row would pass assertNull for the wrong reason.
    @Test
    fun `finishing rewrites rows that got no progression update too`() {
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    testExercise(
                        plannedId = 100L, templateId = 10L, name = "Bench Press",
                        sets = listOf(
                            testSet(
                                id = 1000L, plannedExerciseId = 100L,
                                weight = 100.0, reps = 5, isCompleted = true
                            )
                        ),
                        historicalBest1RM = 100.0
                    ).copy(targetDisplay = "→ 100 kg × 5 @ 8"),
                    // Nothing completed here, so progression has nothing to act on and this row
                    // takes the fall-through path.
                    testExercise(
                        plannedId = 200L, templateId = 20L, name = "Incline Press",
                        sets = listOf(
                            testSet(
                                id = 2000L, plannedExerciseId = 200L,
                                weight = 60.0, reps = 5, isCompleted = false
                            )
                        )
                    ).copy(targetDisplay = "→ 60 kg × 5 @ 8")
                )
            )
        )
        observePages()
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.finishWorkout(day, 7, 3, 6f)
        settle()

        val rows = page()!!.exercises
        assertEquals(2, rows.size)

        val logged = rows.single { it.exercise.id == 100L }.targetDisplay
        assertNotNull(logged)
        assertTrue(
            "the logged row should show what was lifted, got \"$logged\"",
            logged!!.startsWith("✓")
        )

        // Nothing was completed by hand, so there is no result to show and the line is dropped —
        // the point being that it is no longer the "→ 60 kg × 5 @ 8" it was loaded with.
        assertNull(
            "the unlogged row must not keep its open-session line",
            rows.single { it.exercise.id == 200L }.targetDisplay
        )
    }

    @Test
    fun `finishing produces a summary the screen can show`() {
        observePages()
        givenLoggedSession()
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.finishWorkout(day, 7, 3, 6f)
        settle()

        val meta = viewModel.uiMetaFlow.value
        assertTrue(meta.isSessionFinished)
        assertFalse("the survey must close behind it", meta.showSurvey)
        val summary = meta.sessionSummary
        assertNotNull(summary)
        assertEquals(500.0, summary!!.totalTonnage, 0.001)
        assertEquals(1, summary.totalCompletedSets)
    }

    @Test
    fun `finishing lists the next-session target it wrote for each exercise`() {
        observePages()
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    rpeAutoExercise(
                        plannedId = 100L, weight = 100.0, reps = 5, rpe = 7f,
                        name = "Bench Press"
                    ),
                    rpeAutoExercise(
                        plannedId = 200L, weight = 120.0, reps = 5, rpe = null,
                        name = "Back Squat"
                    )
                )
            )
        )
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.finishWorkout(day, 7, 3, 6f)
        settle()

        val targets = viewModel.uiMetaFlow.value.nextSessionTargets
        val bench = targets.single { it.exerciseName == "Bench Press" }
        assertEquals(102.5, bench.weight, 0.001)
        assertEquals(5, bench.reps)
        assertEquals(7f, bench.rpe, 0.001f)
        assertFalse("logged RPE is a verdict, not a hold", bench.isRpeMissing)

        val squat = targets.single { it.exerciseName == "Back Squat" }
        assertEquals("a HOLD keeps the prescribed weight", 120.0, squat.weight, 0.001)
        assertTrue("missing RPE is the reason the target did not move", squat.isRpeMissing)

        val written = captureTargetUpdates().associateBy { it.plannedExerciseId }
        assertEquals(
            "the shown target must be the number written to nextSessionTargetWeight",
            102.5, written.getValue(100L).weight, 0.001
        )
        assertEquals(5, written.getValue(100L).reps)
        assertEquals(7f, written.getValue(100L).rpe, 0.001f)
        assertEquals(120.0, written.getValue(200L).weight, 0.001)
    }

    @Test
    fun `a hold that is not about RPE does not claim RPE is missing`() {
        observePages()
        val lightSet = rpeAutoExercise(
            plannedId = 300L, weight = 95.0, reps = 5, rpe = 7f, name = "Deadlift"
        ).let { built -> built.copy(exercise = built.exercise.copy(targetWeight = 100.0)) }
        pageLoader.givePage(testPage(day, exercises = listOf(lightSet)))
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.finishWorkout(day, 7, 3, 6f)
        settle()

        val target = viewModel.uiMetaFlow.value.nextSessionTargets.single()
        assertEquals("a light day holds at the prescription", 100.0, target.weight, 0.001)
        assertFalse("the hold is under-prescription, not a missing RPE", target.isRpeMissing)
    }

    @Test
    fun `a second short session reports the streak the weight drop is based on`() {
        observePages()
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    rpeAutoExercise(
                        plannedId = 500L, weight = 100.0, reps = 3, rpe = 8f,
                        failures = 1, name = "Triceps Pushdown"
                    )
                )
            )
        )
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.finishWorkout(day, 7, 3, 6f)
        settle()

        val target = viewModel.uiMetaFlow.value.nextSessionTargets.single()
        assertEquals(SessionVerdict.REGRESS, target.verdict)
        assertEquals("the card names the second short session", 2, target.failureStreak)
        assertEquals("Reps short · 2nd", verdictLabel(target))
        assertEquals("the drop is one step", 97.5, target.weight, 0.001)
    }

    @Test
    fun `a double progression session short of its reps is labelled reps short`() {
        observePages()
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    doubleProgressionExercise(plannedId = 600L, weight = 100.0, reps = 6)
                )
            )
        )
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.finishWorkout(day, 7, 3, 6f)
        settle()

        val target = viewModel.uiMetaFlow.value.nextSessionTargets.single()
        assertEquals(SessionVerdict.REGRESS, target.verdict)
        assertEquals("double progression counts no streak", 0, target.failureStreak)
        assertEquals("Reps short", verdictLabel(target))
    }

    @Test
    fun `a double progression session advancing reps reports progress and persists targetReps`() {
        givenActiveProgram(autoSyncTargets = true)
        coEvery { programRepository.getSlotsForDay(1L) } returns listOf(
            ExerciseSlot(id = 900L, workoutDayId = 1L, exerciseId = 10L, orderIndex = 0)
        )
        observePages()
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    doubleProgressionExercise(plannedId = 700L, weight = 100.0, reps = 8)
                )
            )
        )
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.finishWorkout(day, 7, 3, 6f)
        settle()

        val target = viewModel.uiMetaFlow.value.nextSessionTargets.single()
        assertEquals(SessionVerdict.PROGRESS, target.verdict)
        assertEquals("Progress", verdictLabel(target))

        val slotUpdate = captureSlotUpdates().single()
        assertEquals(900L, slotUpdate.slotId)
        assertEquals(9, slotUpdate.targetReps)
    }

    @Test
    fun `saving metrics after the summary rewrites only the survey`() {
        observePages()
        givenLoggedSession()
        viewModel.preloadDates(setOf(day))
        settle()
        viewModel.finishWorkout(day, 7, 3, 6f)
        settle()

        val stored = testWorkout(date = day, isCompleted = true).copy(
            durationMinutes = 57,
            blockType = "INTENSIFICATION",
            weekInBlock = 2,
            sessionStartedAt = 1_000L
        )
        coEvery { loggingRepository.getWorkoutByDate(day) } returns stored

        viewModel.finishWorkout(day, sleep = 4, stress = 2, fatigueRating = 9f)
        settle()

        coVerify(exactly = 1) {
            loggingRepository.completeWorkoutAndProgressTargets(
                workoutId = stored.id,
                sleep = 4,
                stress = 2,
                fatigueRating = 9f,
                bodyweightKg = null,
                targetUpdates = emptyList(),
                slotUpdates = emptyList(),
                durationMinutes = 57L,
                blockType = "INTENSIFICATION",
                weekInBlock = 2,
                sessionStartedAt = 1_000L
            )
        }
    }

    /** K3-02: the result belongs to the ViewModel, so the screen can disappear mid-save. */
    @Test
    fun `a saved survey reports success from the view model`() {
        observePages()
        givenLoggedSession()
        viewModel.preloadDates(setOf(day))
        settle()
        viewModel.finishWorkout(day, 7, 3, 6f)
        settle()
        coEvery { loggingRepository.getWorkoutByDate(day) } returns
            testWorkout(date = day, isCompleted = true)

        viewModel.finishWorkout(day, sleep = 4, stress = 2, fatigueRating = 9f)
        settle()

        assertEquals(SurveySaveState.SAVED, viewModel.surveySaveState.value)
    }

    @Test
    fun `a refused survey save reports failure from the view model`() {
        observePages()
        givenLoggedSession()
        viewModel.preloadDates(setOf(day))
        settle()
        viewModel.finishWorkout(day, 7, 3, 6f)
        settle()
        coEvery { loggingRepository.getWorkoutByDate(day) } returns null

        viewModel.finishWorkout(day, sleep = 4, stress = 2, fatigueRating = 9f)
        settle()

        assertEquals(SurveySaveState.FAILED, viewModel.surveySaveState.value)
    }

    @Test
    fun `a zero target is not shown as a next-session number`() {
        observePages()
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    rpeAutoExercise(
                        plannedId = 400L, weight = 90.0, reps = 5, rpe = 7f,
                        name = "Overhead Press", isAutoGenerated = true
                    )
                )
            )
        )
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.finishWorkout(day, 7, 3, 6f)
        settle()

        assertTrue(
            "0.0 is written as NULL, so no next-session row may claim a weight",
            viewModel.uiMetaFlow.value.nextSessionTargets.isEmpty()
        )
    }

    @Test
    fun `the survey answers reach the database`() {
        observePages()
        givenLoggedSession()
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.finishWorkout(day, sleep = 7, stress = 3, fatigueRating = 6f)
        settle()

        coVerify {
            loggingRepository.completeWorkoutAndProgressTargets(
                workoutId = 1L, sleep = 7, stress = 3, fatigueRating = 6f,
                bodyweightKg = any(), targetUpdates = any(), slotUpdates = any(),
                durationMinutes = any(), blockType = any(), weekInBlock = any(),
                sessionStartedAt = any()
            )
        }
    }

    // Optional bodyweight: "not given" must reach the column as null, never 0.0.
    @Test
    fun `a bodyweight entered in the survey is stored`() {
        observePages()
        givenLoggedSession()
        viewModel.preloadDates(setOf(day))
        settle()
        val captured = mutableListOf<Double?>()

        viewModel.finishWorkout(day, 7, 3, 6f, bodyweightKg = 116.4)
        settle()

        coVerify {
            loggingRepository.completeWorkoutAndProgressTargets(
                workoutId = any(), sleep = any(), stress = any(), fatigueRating = any(),
                bodyweightKg = captureNullable(captured), targetUpdates = any(), slotUpdates = any(),
                durationMinutes = any(), blockType = any(), weekInBlock = any(),
                sessionStartedAt = any()
            )
        }
        assertEquals(116.4, captured.single()!!, 0.001)
    }

    @Test
    fun `a skipped bodyweight is stored as nothing, not as zero`() {
        observePages()
        givenLoggedSession()
        viewModel.preloadDates(setOf(day))
        settle()
        val captured = mutableListOf<Double?>()

        viewModel.finishWorkout(day, 7, 3, 6f, bodyweightKg = null)
        settle()

        coVerify {
            loggingRepository.completeWorkoutAndProgressTargets(
                workoutId = any(), sleep = any(), stress = any(), fatigueRating = any(),
                bodyweightKg = captureNullable(captured), targetUpdates = any(), slotUpdates = any(),
                durationMinutes = any(), blockType = any(), weekInBlock = any(),
                sessionStartedAt = any()
            )
        }
        assertNull(captured.single())
    }

    @Test
    fun `finishing clears the stored session start`() {
        observePages()
        givenLoggedSession()
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.finishWorkout(day, 7, 3, 6f)
        settle()

        coVerify { userPrefsRepository.clearSessionStart() }
    }

    @Test
    fun `a failed RpeAuto session adds one to the failure streak`() {
        observePages()
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    rpeAutoExercise(
                        plannedId = 100L, weight = 100.0, reps = 3, rpe = 9.5f, failures = 2
                    )
                )
            )
        )
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.finishWorkout(day, 7, 3, 6f)
        settle()

        val update = captureTargetUpdates().single()
        assertEquals(100L, update.plannedExerciseId)
        assertEquals(3, update.failures)
        assertEquals(97.5, update.weight, 0.001)
    }

    @Test
    fun `a session that hit its targets resets the failure streak`() {
        observePages()
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    rpeAutoExercise(
                        plannedId = 100L, weight = 100.0, reps = 5, rpe = 7f, failures = 2
                    )
                )
            )
        )
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.finishWorkout(day, 7, 3, 6f)
        settle()

        val update = captureTargetUpdates().single()
        assertEquals(0, update.failures)
        assertEquals(102.5, update.weight, 0.001)
    }

    @Test
    fun `auto-sync writes the next weight onto the matching slot`() {
        givenActiveProgram(autoSyncTargets = true)
        coEvery { programRepository.getSlotsForDay(1L) } returns listOf(
            ExerciseSlot(id = 900L, workoutDayId = 1L, exerciseId = 10L, orderIndex = 0)
        )
        observePages()
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    rpeAutoExercise(plannedId = 100L, weight = 100.0, reps = 5, rpe = 7f)
                )
            )
        )
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.finishWorkout(day, 7, 3, 6f)
        settle()

        val slotUpdate = captureSlotUpdates().single()
        assertEquals(900L, slotUpdate.slotId)
        assertEquals(102.5, slotUpdate.targetWeight!!, 0.001)
    }

    @Test
    fun `a program saved with auto-sync off still gets its slots updated`() {
        givenActiveProgram(autoSyncTargets = false)
        coEvery { programRepository.getSlotsForDay(1L) } returns listOf(
            ExerciseSlot(id = 900L, workoutDayId = 1L, exerciseId = 10L, orderIndex = 0)
        )
        observePages()
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    rpeAutoExercise(plannedId = 100L, weight = 100.0, reps = 5, rpe = 7f)
                )
            )
        )
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.finishWorkout(day, 7, 3, 6f)
        settle()

        val slotUpdate = captureSlotUpdates().single()
        assertEquals(900L, slotUpdate.slotId)
        assertEquals(102.5, slotUpdate.targetWeight!!, 0.001)
    }

    @Test
    fun `two of the same exercise take the slots in order`() {
        givenActiveProgram(autoSyncTargets = true)
        coEvery { programRepository.getSlotsForDay(1L) } returns listOf(
            ExerciseSlot(id = 902L, workoutDayId = 1L, exerciseId = 10L, orderIndex = 1),
            ExerciseSlot(id = 901L, workoutDayId = 1L, exerciseId = 10L, orderIndex = 0)
        )
        observePages()
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    rpeAutoExercise(plannedId = 100L, weight = 100.0, reps = 5, rpe = 7f),
                    rpeAutoExercise(plannedId = 200L, weight = 120.0, reps = 5, rpe = 7f)
                )
            )
        )
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.finishWorkout(day, 7, 3, 6f)
        settle()

        val updates = captureSlotUpdates()
        assertEquals(2, updates.size)
        assertEquals(102.5, updates.single { it.slotId == 901L }.targetWeight!!, 0.001)
        assertEquals(122.5, updates.single { it.slotId == 902L }.targetWeight!!, 0.001)
    }

    @Test
    fun `finishing stops the rest timer and its service`() {
        observePages()
        givenLoggedSession()
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.finishWorkout(day, 7, 3, 6f)
        settle()

        verify { timerManager.stopTimer() }
        verify { context.stopService(any()) }
        verify(exactly = 0) { context.startForegroundService(any()) }
    }

    @Test
    fun `finishing still succeeds when the timer service refuses to stop`() {
        observePages()
        givenLoggedSession()
        viewModel.preloadDates(setOf(day))
        settle()
        // Android refuses background service starts; neither call may turn into "failed to save".
        every { context.startForegroundService(any()) } throws IllegalStateException("not allowed")
        every { context.stopService(any()) } throws IllegalStateException("not allowed")

        viewModel.finishWorkout(day, 7, 3, 6f)
        settle()

        val meta = viewModel.uiMetaFlow.value
        assertTrue(meta.isSessionFinished)
        assertNull(meta.errorMessage)
    }

    @Test
    fun `toggleSetCompleted still writes to DB when starting the timer service throws IllegalStateException`() {
        observePages()
        givenPageWithOneOpenSet(weight = 100.0, reps = 5)
        viewModel.preloadDates(setOf(day))
        settle()
        every { context.startForegroundService(any()) } throws IllegalStateException("not allowed")

        viewModel.toggleSetCompleted(1000L, isCompleted = true, date = day)
        settle()

        assertTrue(sets().single().isCompleted)
        coVerify { loggingRepository.updateSetCompleted(1000L, true) }
    }

    @Test
    fun `toggleSetCompleted starts timer service with Go line intent extras`() {
        mockkConstructor(Intent::class)
        try {
            val dummyIntent = mockk<Intent>(relaxed = true)
            every { anyConstructed<Intent>().setAction(any()) } returns dummyIntent
            every { anyConstructed<Intent>().putExtra(any(), any<Int>()) } returns dummyIntent
            every { anyConstructed<Intent>().putExtra(any(), any<Long>()) } returns dummyIntent
            every { anyConstructed<Intent>().putExtra(any(), any<String>()) } returns dummyIntent
            every { anyConstructed<Intent>().putExtra(any(), any<Boolean>()) } returns dummyIntent
            every { anyConstructed<Intent>().putExtra(any(), any<Double>()) } returns dummyIntent
            every { anyConstructed<Intent>().putExtra(any(), any<Float>()) } returns dummyIntent

            observePages()
            givenPageWithTwoOpenSets()
            viewModel.setCurrentPageDate(day)
            viewModel.preloadDates(setOf(day))
            settle()

            viewModel.toggleSetCompleted(1000L, isCompleted = true, date = day)
            settle()

            verify {
                anyConstructed<Intent>().setAction("ACTION_START")
                anyConstructed<Intent>().putExtra("SECONDS", any<Int>())
                anyConstructed<Intent>().putExtra(WorkoutTimerService.EXTRA_EXERCISE, "Bench Press")
                anyConstructed<Intent>().putExtra(WorkoutTimerService.EXTRA_SET_NUMBER, 2)
                anyConstructed<Intent>().putExtra(WorkoutTimerService.EXTRA_WEIGHT_KG, 100.0)
                anyConstructed<Intent>().putExtra(WorkoutTimerService.EXTRA_REPS, 5)
            }
        } finally {
            unmockkConstructor(Intent::class)
        }
    }

    @Test
    fun `deleting a PR set clears isPrInSession and undoing set 1 delete restores auto-backoff zombies`() {
        observePages()
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    testExercise(
                        sets = listOf(
                            testSet(id = 1000L, setNumber = 1, weight = 120.0, reps = 5, isCompleted = true),
                            testSet(id = 1001L, setNumber = 2, weight = 102.5, reps = 5, isCompleted = false).copy(isAutoGenerated = true),
                            testSet(id = 1002L, setNumber = 3, weight = 100.0, reps = 5, isCompleted = false)
                        ),
                        historicalBest1RM = 110.0
                    ).copy(isPrInSession = true)
                )
            )
        )
        viewModel.preloadDates(setOf(day))
        settle()

        var capturedPayload: SetUndoPayload? = null
        collectors.launch { capturedPayload = viewModel.setDeletedEvent.first() }
        settle()

        viewModel.deleteSetWithUndo(setId = 1000L, date = day)
        settle()

        assertFalse(page()!!.exercises.single().isPrInSession)
        assertNotNull(capturedPayload)
        assertEquals(listOf(1001L), capturedPayload!!.removedZombies.map { it.id })

        viewModel.undoSetDelete(capturedPayload!!)
        settle()

        coVerify { loggingRepository.restoreSet(match { it.id == 1000L }) }
        coVerify { loggingRepository.restoreSet(match { it.id == 1001L }) }
        coVerify { loggingRepository.updateSetNumber(1000L, 1) }
        coVerify { loggingRepository.updateSetNumber(1001L, 2) }
        coVerify { loggingRepository.updateSetNumber(1002L, 3) }
    }

    @Test
    fun `a failed week advance is reported to the lifter`() {
        givenActiveProgram(block = BlockType.ACCUMULATION, weekInBlock = 2, currentWeek = 5)
        coEvery {
            programRepository.advanceProgramToWeekWithReset(any(), any(), any(), any(), any(), any())
        } throws IllegalStateException("db")
        val errors = mutableListOf<String>()
        collectors.launch { viewModel.dbSyncError.collect { errors.add(it) } }

        viewModel.advanceToNextWeek()
        settle()

        assertEquals(listOf("Week not advanced — try again"), errors)
    }

    @Test
    fun `an advanced week can be put back`() {
        givenActiveProgram(block = BlockType.INTENSIFICATION, weekInBlock = 3, currentWeek = 5)
        val events = mutableListOf<WeekAdvanceUndoPayload>()
        collectors.launch { viewModel.weekAdvancedEvent.collect { events.add(it) } }

        viewModel.advanceToNextWeek()
        settle()
        viewModel.undoAdvanceWeek(events.single())
        settle()

        assertEquals(BlockType.PEAK, events.single().newBlockType)
        coVerify {
            programRepository.advanceProgramToWeekWithReset(
                any(), BlockType.INTENSIFICATION, 3, 5, any(), any()
            )
        }
    }

    /** K3-01: the undo offer belongs to the report that saw the advance, not the next opening. */
    @Test
    fun `a week advance made while the report was closed is not offered later`() {
        givenActiveProgram(block = BlockType.ACCUMULATION, weekInBlock = 2, currentWeek = 5)

        viewModel.advanceToNextWeek()
        settle()

        val events = mutableListOf<WeekAdvanceUndoPayload>()
        collectors.launch { viewModel.weekAdvancedEvent.collect { events.add(it) } }
        settle()

        assertTrue("a stale week advance must not reach the next opening", events.isEmpty())
    }

    @Test
    fun `logging the last set does not finish the session by itself`() {
        observePages()
        pageLoader.givePage(
            testPage(day, exercises = listOf(testExercise(sets = listOf(testSet(id = 1000L)))))
        )
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.toggleSetCompleted(1000L, true, day)
        settle()

        assertTrue(page()!!.allSetsLogged)
        assertFalse(viewModel.uiMetaFlow.value.showSurvey)
        assertFalse(viewModel.uiMetaFlow.value.isSessionFinished)
    }

    private fun barbellExercise(sets: List<SetInput>) = testExercise(sets = sets).let { ex ->
        ex.copy(template = ex.template?.copy(equipment = com.example.mymenuapp.data.models.EquipmentType.BARBELL))
    }

    @Test
    fun `ticking a set at 0 kg with no suggestion is refused with a message`() {
        observePages()
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(barbellExercise(sets = listOf(testSet(id = 1000L, weight = 0.0))))
            )
        )
        viewModel.preloadDates(setOf(day))
        settle()
        val errors = mutableListOf<String>()
        collectors.launch { viewModel.dbSyncError.collect { errors.add(it) } }

        viewModel.toggleSetCompleted(1000L, true, day)
        settle()

        assertFalse(sets().single().isCompleted)
        assertEquals(listOf("Enter a weight before logging the set"), errors)
        coVerify(exactly = 0) { loggingRepository.updateSetCompleted(any(), any()) }
    }

    @Test
    fun `advancing a mid-block week writes the next week`() {
        givenActiveProgram(block = BlockType.ACCUMULATION, weekInBlock = 2, currentWeek = 5)
        val updated = mutableListOf<ProgramTemplate>()

        viewModel.advanceToNextWeek()
        settle()

        coVerify {
            programRepository.advanceProgramToWeekWithReset(
                capture(updated), BlockType.ACCUMULATION, 3, 6, any(), any()
            )
        }
        assertEquals(7L, updated.single().id)
    }

    @Test
    fun `advancing the last week of a block rolls over to the next block`() {
        givenActiveProgram(block = BlockType.INTENSIFICATION, weekInBlock = 3, currentWeek = 5)
        val updated = mutableListOf<ProgramTemplate>()

        viewModel.advanceToNextWeek()
        settle()

        coVerify {
            programRepository.advanceProgramToWeekWithReset(
                capture(updated), BlockType.PEAK, 1, 6, any(), any()
            )
        }
        assertEquals(7L, updated.single().id)
    }

    @Test
    fun `advancing out of Peak reads dropPct, emits adjustments, and undo restores straight-set weights`() {
        every { userPrefsRepository.userPreferencesFlow } returns flowOf(
            UserPreferences(
                startDate = null,
                nextWorkoutIndex = 0,
                hasSeenAiDisclaimer = false,
                postPeakStraightSetsDropPct = 15
            )
        )
        givenActiveProgram(block = BlockType.PEAK, weekInBlock = 2, currentWeek = 9)
        val adjustments = listOf(ResetSlotAdjustment(slotId = 42L, oldWeight = 100.0, newWeight = 85.0))
        coEvery {
            programRepository.advanceProgramToWeekWithReset(
                any(), BlockType.DELOAD, 1, 10, dropPct = 15, restoreSlotWeights = emptyList()
            )
        } returns adjustments
        val events = mutableListOf<WeekAdvanceUndoPayload>()
        collectors.launch { viewModel.weekAdvancedEvent.collect { events.add(it) } }

        viewModel.advanceToNextWeek()
        settle()

        val payload = events.single()
        assertEquals(15, payload.straightSetsDropPct)
        assertEquals(adjustments, payload.resetSlotAdjustments)

        viewModel.undoAdvanceWeek(payload)
        settle()

        coVerify {
            programRepository.advanceProgramToWeekWithReset(
                any(),
                BlockType.PEAK,
                2,
                9,
                dropPct = 0,
                restoreSlotWeights = adjustments
            )
        }
    }

    @Test
    fun `finishing a date with no page writes nothing`() {
        observePages()

        viewModel.finishWorkout(day, 7, 3, 6f)
        settle()

        coVerify(exactly = 0) {
            loggingRepository.completeWorkoutAndProgressTargets(
                any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any()
            )
        }
        assertFalse(viewModel.uiMetaFlow.value.isSessionFinished)
    }

    @Test
    fun `a failed save says so instead of claiming the session was finished`() {
            // The worst possible silent failure in this app: the lifter is told the session is
            // saved, closes the app, and the sets are gone.
            observePages()
            givenLoggedSession()
            viewModel.preloadDates(setOf(day))
            settle()
            coEvery {
                loggingRepository.completeWorkoutAndProgressTargets(
                    any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any()
                )
            } throws IllegalStateException("disk full")

            viewModel.finishWorkout(day, 7, 3, 6f)
            settle()

            val meta = viewModel.uiMetaFlow.value
            assertFalse("it did not finish", meta.isSessionFinished)
            assertNotNull("the lifter must be told", meta.errorMessage)
            assertFalse(page()!!.workout!!.isCompleted)
        }

    // ═══════════════════════════════════════════════════════════════════════
    // Active workout: today vs. future, and reload on resume
    // ═══════════════════════════════════════════════════════════════════════

    private fun observeScaffold() {
        collectors.launch { viewModel.scaffoldUiState.collect {} }
    }

    @Test
    fun `an open workout on a future date is not an active workout`() {
        observePages()
        observeScaffold()
        val future = LocalDate.now().plusDays(1)
        pageLoader.givePage(testPage(future))

        viewModel.setCurrentPageDate(future)
        viewModel.preloadDates(setOf(future))
        settle()

        assertTrue("the page itself must have loaded", page(future)!!.hasWorkout)
        assertFalse(
            "a future day must not raise the Finish bar over the app",
            viewModel.scaffoldUiState.value.hasActiveWorkout
        )
    }

    @Test
    fun `an open workout on today is an active workout`() {
        observePages()
        observeScaffold()
        val today = LocalDate.now()
        pageLoader.givePage(testPage(today))

        // Today is already cached empty by init, so resume is the only reload path.
        viewModel.onResume()
        settle()

        assertTrue("the page itself must have loaded", page(today)!!.hasWorkout)
        assertTrue(viewModel.scaffoldUiState.value.hasActiveWorkout)
    }

    @Test
    fun `resuming reloads a cached date and shows what changed elsewhere`() {
        observePages()
        pageLoader.givePage(testPage(day))
        viewModel.setCurrentPageDate(day)
        viewModel.preloadDates(setOf(day))
        settle()
        assertEquals("Bench Press", page()!!.exercises.single().template!!.name)
        pageLoader.forgetLoads()

        pageLoader.givePage(
            testPage(day, exercises = listOf(testExercise(name = "Incline Press")))
        )
        viewModel.onResume()
        settle()

        assertEquals("one reload of the cached date", 1, pageLoader.loadedDates.count { it == day })
        assertEquals("Incline Press", page()!!.exercises.single().template!!.name)
    }

    // Same pending-toggle state as the finish test: the reload must not race the queued write.
    @Test
    fun `resuming reloads only after a queued set toggle is written`() {
        observePages()
        givenPageWithTwoOpenSets()
        viewModel.setCurrentPageDate(day)
        viewModel.preloadDates(setOf(day))
        settle()
        pageLoader.forgetLoads()

        val firstWrite = CompletableDeferred<Unit>()
        coEvery { loggingRepository.updateSetCompleted(1000L, true) } coAnswers {
            firstWrite.await()
        }
        viewModel.toggleSetCompleted(1000L, true, day)
        settle()
        viewModel.toggleSetCompleted(1001L, true, day)
        settle()

        viewModel.onResume()
        settle()

        assertEquals(
            "the page must not reload before the queued toggle is written",
            0, pageLoader.loadedDates.count { it == day }
        )

        firstWrite.complete(Unit)
        settle()

        coVerify(exactly = 1) { loggingRepository.updateSetCompleted(1001L, true) }
        assertEquals(
            "the reload lands after the write",
            1, pageLoader.loadedDates.count { it == day }
        )
    }

    // ═══════════════════════════════════════════════════════════
    // Next scheduled day
    // ═══════════════════════════════════════════════════════════

    @Test
    fun `the next day template is whatever the repository answers`() {
        // nextWorkoutIndex is 0 and the program has no days here, so the old index-based
        // calculation would leave this null.
        coEvery { loggingRepository.getNextScheduledDayId() } returns 42L

        givenActiveProgram()

        assertEquals(42L, viewModel.state.value.nextDayTemplateId)
    }

    @Test
    fun `rapid toggle ON OFF ON on top set gives fresh temp ids so new backoffs are not deleted`() {
        observePages()
        var nextId = 5000L
        coEvery { loggingRepository.addSetToExerciseAndReturnId(any(), any()) } coAnswers { nextId++ }
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    testExercise(
                        plannedId = 100L,
                        sets = listOf(testSet(id = 1000L, setNumber = 1, weight = 100.0, reps = 5, isCompleted = false)),
                        strategy = backoffStrategy.copy(backoffSetCount = 1)
                    )
                )
            )
        )
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.toggleSetCompleted(1000L, true, day)
        viewModel.toggleSetCompleted(1000L, false, day)
        viewModel.toggleSetCompleted(1000L, true, day)
        settle()

        val survivingBackoffs = sets().filter { it.isAutoGenerated }
        assertEquals(1, survivingBackoffs.size)
        val survivingId = survivingBackoffs.single().id
        assertTrue("backoff must have a real DB id", survivingId >= 5000L)
        coVerify(exactly = 0) { loggingRepository.deleteSet(survivingId) }
    }

    @Test
    fun `toggling a preview set updates pageCache and activeInput with real id and deleting temp set skips negative DB delete`() {
        observePages()
        val previewId = -100_000_002L
        val insertGate = CompletableDeferred<Long>()
        coEvery { loggingRepository.addSetToExerciseAndReturnId(100L, any()) } coAnswers { insertGate.await() }
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    testExercise(
                        plannedId = 100L,
                        sets = listOf(
                            testSet(id = 1000L, setNumber = 1, weight = 100.0, reps = 5, isCompleted = true),
                            testSet(id = previewId, setNumber = 2, weight = 85.0, reps = 5, isCompleted = false, isAutoGenerated = true),
                            testSet(id = -100_000_003L, setNumber = 3, weight = 85.0, reps = 5, isCompleted = false, isAutoGenerated = true)
                        )
                    )
                )
            )
        )
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.toggleSetCompleted(previewId, isCompleted = true, date = day)
        viewModel.setActiveInput(100L, previewId, AdjustType.RPE, "8")
        settle()
        insertGate.complete(8080L)
        settle()

        assertTrue("pageCache must hold materialized real id", sets().any { it.id == 8080L && it.isCompleted })
        assertEquals(8080L, viewModel.activeInput.value?.setId)

        viewModel.onDeleteSet(-100_000_003L, day)
        settle()

        coVerify(exactly = 0) { loggingRepository.deleteSet(-100_000_003L) }
    }

    @Test
    fun `undoSetDelete skips negative preview zombies and remaps restored ids before renumbering`() {
        observePages()
        val previewZombieId = -100_000_002L
        coEvery { loggingRepository.restoreSet(match { it.setNumber == 1 }) } returns 9100L
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    testExercise(
                        plannedId = 100L,
                        sets = listOf(
                            testSet(id = 1000L, setNumber = 1, weight = 100.0, reps = 5, isCompleted = false),
                            testSet(id = previewZombieId, setNumber = 2, weight = 85.0, reps = 5, isCompleted = false, isAutoGenerated = true),
                            testSet(id = 1002L, setNumber = 3, weight = 90.0, reps = 5, isCompleted = false)
                        )
                    )
                )
            )
        )
        viewModel.preloadDates(setOf(day))
        settle()

        var payload: SetUndoPayload? = null
        collectors.launch { payload = viewModel.setDeletedEvent.first() }
        settle()

        viewModel.deleteSetWithUndo(setId = 1000L, date = day)
        settle()

        val captured = requireNotNull(payload)
        assertTrue("negative preview zombies must be excluded", captured.removedZombies.isEmpty())
        assertEquals(listOf(1000L, 1002L), captured.originalOrder)

        viewModel.undoSetDelete(captured)
        settle()

        coVerify(exactly = 1) { loggingRepository.updateSetNumber(9100L, 1) }
        coVerify(exactly = 1) { loggingRepository.updateSetNumber(1002L, 2) }
        coVerify(exactly = 0) { loggingRepository.updateSetNumber(previewZombieId, any()) }
    }
}
