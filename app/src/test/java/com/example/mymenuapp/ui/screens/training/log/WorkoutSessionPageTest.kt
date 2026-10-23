package com.example.mymenuapp.ui.screens.training.log

import android.content.Context
import android.content.Intent
import com.example.mymenuapp.data.models.ExerciseSlot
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
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.domain.TimerManager
import com.example.mymenuapp.domain.TimerState
import com.example.mymenuapp.testutil.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkConstructor
import io.mockk.unmockkConstructor
import io.mockk.verify
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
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
import java.time.LocalDate

/**
 * AC5's payoff: page loading, set logging and finishing a workout.
 *
 * CLAUDE.md listed all three as "not yet covered — needs either a fake page-cache seam or an
 * in-memory Room DB". This is the fake seam. Every test here starts by handing
 * [FakeWorkoutPageLoader] a finished page; before the extraction the same setup meant stubbing
 * six repository calls in the right order, and getting one wrong produced an empty page with no
 * explanation of why.
 *
 * An in-memory Room database was the alternative and is not available: it needs instrumented
 * tests, and those cannot run on this phone (CLAUDE.md rule 3b).
 *
 * ## Why there is no `runTest` here
 *
 * `WorkoutSessionViewModel.init` starts a date-rollover guard: `while (isActive) { delay(until
 * midnight); refreshToday() }`. It is correct in production — it closes the "app in the
 * foreground across midnight" hole — but it never completes, and it reschedules itself in
 * *virtual* time. `runTest` drains the scheduler when the body ends, so it advances the clock
 * into that loop forever: the run hangs with no failure, no output and no stack, and the Gradle
 * worker eventually dies. `advanceUntilIdle()` does the same thing inside the body. Two hours
 * went into this; the symptom is indistinguishable from a deadlock in the code under test.
 *
 * So: no `runTest`, no `advanceUntilIdle`. `UnconfinedTestDispatcher` is installed as Main and as
 * all three injected dispatchers, which makes every coroutine here run eagerly to its first real
 * suspension — synchronously, on the test thread. [settle] drains what is queued at the current
 * virtual instant without ever moving the clock, so the midnight loop stays parked where it is.
 * `WorkoutSessionViewModelTest` in this package is built the same way, for the same reason.
 *
 * One shared [UnconfinedTestDispatcher] across the rule, the constructor and the collectors —
 * CLAUDE.md rule 5.
 */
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

    private val pageLoader = FakeWorkoutPageLoader()
    private lateinit var viewModel: WorkoutSessionViewModel

    private val jsonParser = Json { ignoreUnknownKeys = true }
    private val activeProgram = MutableStateFlow<ProgramTemplate?>(null)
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
        every { targetRepository.getAllTargetsFlow() } returns flowOf(emptyMap())
        every { trainingProgramRepository.getActiveProgramFlow() } returns activeProgram
        every { trainingProgramRepository.getWorkoutDaysForProgram(any()) } returns flowOf(emptyList())
        every { analyticsRepository.getMuscleVolume(any(), any()) } returns flowOf(emptyList())
        every { timerManager.timerState } returns MutableStateFlow(TimerState())
        coEvery { loggingRepository.getNextScheduledDayId() } returns null

        viewModel = WorkoutSessionViewModel(
            loggingRepository, userPrefsRepository, trainingProgramRepository,
            exerciseRepository, programRepository, targetRepository, analyticsRepository,
            workoutRepository, pageLoader, timerManager,
            jsonParser, context,
            testDispatcher, testDispatcher, testDispatcher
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

    /**
     * Runs whatever is queued at the current virtual instant. Never advances the clock — see the
     * class comment for what happens if it does.
     */
    private fun settle() = testDispatcher.scheduler.runCurrent()

    /**
     * `pageCacheFlow` and `uiMetaFlow` are `stateIn(WhileSubscribed)`, so nothing upstream runs
     * until something collects — see `ExerciseLibraryViewModelTest` for the same pattern.
     */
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
        // touching anything else.
        observePages()
        givenPageWithOneOpenSet()
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.toggleSetCompleted(1000L, isCompleted = true, date = day)
        settle()

        io.mockk.verify { timerManager.startTimer(any()) }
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

    /**
     * The bug AC5's extraction was written to find, and the first thing it found.
     *
     * The guard read `pageCache[date] ?: return@withLock`, which leaves the *lock lambda* and not
     * the coroutine — so the database write below it ran while the page update, the rest timer
     * and the session clock were all skipped. The last of those is the damaging one: session
     * duration is measured from `sessionStartTime`, so a first set logged this way dated the
     * session from the second set instead.
     *
     * Now `return@launch`. A toggle is all of it or none of it.
     */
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
        failures: Int = 0
    ): ExerciseWithSets {
        val built = testExercise(
            plannedId = plannedId,
            sets = listOf(
                testSet(
                    id = plannedId * 10,
                    plannedExerciseId = plannedId,
                    weight = weight,
                    reps = reps,
                    rpe = rpe,
                    isCompleted = true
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

    /**
     * Reported from the phone: after finishing, both lines under an exercise said the same thing —
     * the next session's weight — and a restart fixed it.
     *
     * `finishWorkout` set `isCompleted = true` and `targetDisplay = buildTargetDisplay(...)` in the
     * same update, but those are the two sides of one either/or: `WorkoutPageLoader` branches on
     * `isCompleted` and produces `completedSummary()`. Only the loader knew, so the state survived
     * exactly until the page was rebuilt from the database.
     *
     * The assertion is on the "✓" rather than the whole string on purpose — the bug is which
     * BRANCH ran, and pinning the formatting here would duplicate `WorkoutPageBuildersTest`.
     */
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
            display.contains("100×5")
        )
    }

    /**
     * The other half of the same bug, which the single-exercise test above cannot see.
     *
     * `finishWorkout` merges progression updates by id and took `?: return@map` for any exercise
     * without one — so those rows kept whatever string they were loaded with, which was the
     * open-session form too. Both branches were wrong; only one of them was being refreshed, and a
     * page with one exercise cannot tell them apart.
     *
     * Both rows are given a non-null loaded `targetDisplay` on purpose. Without it the unlogged
     * row would arrive null, pass `assertNull` for the wrong reason, and go green against the very
     * code that produced the bug.
     */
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
                    ).copy(targetDisplay = "→ 100×5 @8"),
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
                    ).copy(targetDisplay = "→ 60×5 @8")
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
        // the point being that it is no longer the "→ 60×5 @8" it was loaded with.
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

    /**
     * AC6 — the bodyweight field added to the post-session survey. It is optional, and the
     * distinction between "not given" and "zero" has to survive all the way to the column: a
     * stored 0.0 would make every relative-strength figure infinite.
     */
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
    fun `auto-sync off leaves the program slots alone`() {
        givenActiveProgram(autoSyncTargets = false)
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

        assertTrue(captureSlotUpdates().isEmpty())
        coVerify(exactly = 0) { programRepository.getSlotsForDay(any()) }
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
    fun `finishing tells the timer service to skip`() {
        observePages()
        givenLoggedSession()
        viewModel.preloadDates(setOf(day))
        settle()
        // isReturnDefaultValues: the stub Intent cannot report its action back, so verify the setter.
        mockkConstructor(Intent::class)
        try {
            every { anyConstructed<Intent>().setAction(any()) } answers { self as Intent }

            viewModel.finishWorkout(day, 7, 3, 6f)
            settle()

            verify { anyConstructed<Intent>().setAction("ACTION_SKIP") }
            verify { context.startService(any()) }
        } finally {
            unmockkConstructor(Intent::class)
        }
    }

    @Test
    fun `advancing a mid-block week writes the next week`() {
        givenActiveProgram(block = BlockType.ACCUMULATION, weekInBlock = 2, currentWeek = 5)
        val updated = mutableListOf<ProgramTemplate>()

        viewModel.advanceToNextWeek()
        settle()

        coVerify { programRepository.updateProgram(capture(updated)) }
        val program = updated.single()
        assertEquals("ACCUMULATION", program.blockType)
        assertEquals(3, program.weekInBlock)
        assertEquals(6, program.currentWeek)
    }

    @Test
    fun `advancing the last week of a block rolls over to the next block`() {
        givenActiveProgram(block = BlockType.INTENSIFICATION, weekInBlock = 3, currentWeek = 5)
        val updated = mutableListOf<ProgramTemplate>()

        viewModel.advanceToNextWeek()
        settle()

        coVerify { programRepository.updateProgram(capture(updated)) }
        val program = updated.single()
        assertEquals("PEAK", program.blockType)
        assertEquals(1, program.weekInBlock)
        assertEquals(6, program.currentWeek)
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
}
