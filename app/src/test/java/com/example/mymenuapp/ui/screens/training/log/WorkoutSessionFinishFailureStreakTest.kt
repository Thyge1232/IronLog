package com.example.mymenuapp.ui.screens.training.log

import com.example.mymenuapp.data.local.PlannedExerciseWithSets
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.repository.LoggingRepository
import com.example.mymenuapp.data.repository.ProgramRepository
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.data.repository.WorkoutRepository
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.HoldReason
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.domain.SessionVerdict
import com.example.mymenuapp.domain.TimeSource
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

/** LOGIC-012: double progression never drops the weight on short reps, so it counts no streak. */
@OptIn(ExperimentalCoroutinesApi::class)
class WorkoutSessionFinishFailureStreakTest {

    private val day = LocalDate.of(2026, 3, 4)
    private val jsonParser = Json { ignoreUnknownKeys = true }
    private val loggingRepository = mockk<LoggingRepository>(relaxed = true)
    private val userPrefsRepository = mockk<UserPreferencesRepository>(relaxed = true)
    private val workoutRepository = mockk<WorkoutRepository>(relaxed = true)
    private val programRepository = mockk<ProgramRepository>(relaxed = true)
    private val trainingProgramRepository = mockk<TrainingProgramRepository>(relaxed = true)
    private val toggle = mockk<WorkoutSessionToggle>(relaxed = true)

    private val timeSource = object : TimeSource {
        override fun elapsedRealtimeMs() = 0L
        override fun wallClockMs() = 1_700_000_000_000L
    }

    private val doubleProgressionJson = jsonParser.encodeToString(
        ProgressionStrategy.serializer(),
        ProgressionStrategy.DoubleProgression(
            minReps = 8,
            maxReps = 12,
            targetRpe = 8f,
            smallestIncrementKg = 2.5f
        )
    )

    private val rpeAutoJson = jsonParser.encodeToString(
        ProgressionStrategy.serializer(),
        ProgressionStrategy.RpeAuto(
            targetRpe = 8f,
            targetReps = 8,
            backoffSetCount = 0,
            smallestIncrementKg = 2.5f
        )
    )

    @Test
    fun `a short double progression session does not increment the failure streak`() {
        val page = testPage(day, exercises = listOf(doubleProgressionExercise()))
        val state = MutableStateFlow(
            WorkoutSessionState(
                currentPageDate = day,
                pageCache = persistentMapOf(day to page)
            )
        )
        val testDispatcher = UnconfinedTestDispatcher()
        val finish = WorkoutSessionFinish(
            state = state,
            scope = CoroutineScope(testDispatcher),
            ioDispatcher = testDispatcher,
            defaultDispatcher = testDispatcher,
            pageLoader = FakeWorkoutPageLoader(),
            loggingRepository = loggingRepository,
            userPrefsRepository = userPrefsRepository,
            workoutRepository = workoutRepository,
            programRepository = programRepository,
            trainingProgramRepository = trainingProgramRepository,
            jsonParser = jsonParser,
            toggle = toggle,
            timeSource = timeSource,
            surveySaveState = MutableStateFlow(SurveySaveState.IDLE)
        )

        finish.finishWorkout(day, sleep = null, stress = null, fatigueRating = null)
        testDispatcher.scheduler.runCurrent()

        val target = state.value.nextSessionTargets.single()
        assertEquals(SessionVerdict.REGRESS, target.verdict)
        assertEquals("the streak stays at zero", 0, target.failureStreak)
        assertEquals("Reps short", verdictLabel(target))
        assertNull("no note promises a drop that never comes", nextTargetNote(target))
        assertEquals("the weight holds", 100.0, target.weight, 0.001)

        val written = mutableListOf<List<LoggingRepository.TargetUpdate>>()
        coVerify {
            loggingRepository.completeWorkoutAndProgressTargets(
                workoutId = any(),
                sleep = any(),
                stress = any(),
                fatigueRating = any(),
                bodyweightKg = any(),
                targetUpdates = capture(written),
                slotUpdates = any(),
                durationMinutes = any(),
                blockType = any(),
                weekInBlock = any(),
                sessionStartedAt = any()
            )
        }
        assertEquals("the stored streak is zero too", 0, written.single().single().failures)
    }

    @Test
    fun `a hold names the cause on the card`() {
        val state = MutableStateFlow(
            WorkoutSessionState(
                currentPageDate = day,
                pageCache = persistentMapOf(day to testPage(day, exercises = listOf(rpeAutoExercise())))
            )
        )
        val testDispatcher = UnconfinedTestDispatcher()
        finishFor(state, testDispatcher)
            .finishWorkout(day, sleep = null, stress = null, fatigueRating = null)
        testDispatcher.scheduler.runCurrent()

        val target = state.value.nextSessionTargets.single()
        assertEquals(SessionVerdict.HOLD, target.verdict)
        assertEquals(HoldReason.REPS_SHORT, target.holdReason)
        assertEquals("Held — reps below target", nextTargetNote(target))
    }

    @Test
    fun `each hold reason names its own cause`() {
        val hold = NextSessionTargetUi(
            exerciseName = "Bench Press",
            weight = 100.0,
            reps = 8,
            rpe = 8f,
            verdict = SessionVerdict.HOLD
        )
        val reasons = mapOf(
            HoldReason.SETS_SHORT to "Held — fewer working sets than planned",
            HoldReason.REPS_SHORT to "Held — reps below target",
            HoldReason.EFFORT_OVER to "Held — RPE above target",
            HoldReason.UNDER_PRESCRIBED to "Held — weight below target"
        )
        reasons.forEach { (reason, note) ->
            assertEquals(note, nextTargetNote(hold.copy(holdReason = reason)))
        }
        assertNull("an unknown hold stays quiet", nextTargetNote(hold.copy(holdReason = null)))
    }

    @Test
    fun `re-locking an edited session does not count the same failure twice`() {
        val stored = testWorkout(id = 42L, date = day, isCompleted = true).copy(
            sleepQuality = 4,
            lifeStress = 2,
            sessionFatigueRating = 7f,
            bodyweightKg = 80.0,
            durationMinutes = 45L,
            blockType = "HYPERTROPHY",
            weekInBlock = 2,
            sessionStartedAt = 123L
        )
        coEvery { loggingRepository.getWorkoutByDate(day) } returns stored
        coEvery { loggingRepository.getExercisesWithSetsSync(42L) } returns listOf(
            PlannedExerciseWithSets(regressedExercise(), listOf(regressedSet()))
        )
        val testDispatcher = UnconfinedTestDispatcher()

        finishFor(MutableStateFlow(WorkoutSessionState()), testDispatcher)
            .recalculateTargetsForCompletedWorkout(day)
        testDispatcher.scheduler.runCurrent()

        val written = mutableListOf<List<LoggingRepository.TargetUpdate>>()
        coVerify {
            loggingRepository.completeWorkoutAndProgressTargets(
                workoutId = 42L,
                sleep = 4,
                stress = 2,
                fatigueRating = 7f,
                bodyweightKg = 80.0,
                targetUpdates = capture(written),
                slotUpdates = any(),
                durationMinutes = 45L,
                blockType = "HYPERTROPHY",
                weekInBlock = 2,
                sessionStartedAt = 123L
            )
        }
        val update = written.single().single()
        assertEquals("the stored streak is discounted, then this session counts once", 1, update.failures)
        assertEquals("a first failure holds the weight", 100.0, update.weight, 0.001)
    }

    /** The write marks the workout complete, so a recalculation must refuse an unfinished day. */
    @Test
    fun `an unfinished workout is never marked complete by a recalculation`() {
        coEvery { loggingRepository.getWorkoutByDate(day) } returns
            testWorkout(id = 42L, date = day, isCompleted = false)
        val testDispatcher = UnconfinedTestDispatcher()

        finishFor(MutableStateFlow(WorkoutSessionState()), testDispatcher)
            .recalculateTargetsForCompletedWorkout(day)
        testDispatcher.scheduler.runCurrent()

        coVerify(exactly = 0) {
            loggingRepository.completeWorkoutAndProgressTargets(
                any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any()
            )
        }
    }

    private fun finishFor(
        state: MutableStateFlow<WorkoutSessionState>,
        dispatcher: TestDispatcher = kotlinx.coroutines.test.UnconfinedTestDispatcher()
    ) = WorkoutSessionFinish(
        state = state,
        scope = CoroutineScope(dispatcher),
        ioDispatcher = dispatcher,
        defaultDispatcher = dispatcher,
        pageLoader = FakeWorkoutPageLoader(),
        loggingRepository = loggingRepository,
        userPrefsRepository = userPrefsRepository,
        workoutRepository = workoutRepository,
        programRepository = programRepository,
        trainingProgramRepository = trainingProgramRepository,
        jsonParser = jsonParser,
        toggle = toggle,
        timeSource = timeSource,
        surveySaveState = MutableStateFlow(SurveySaveState.IDLE)
    )

    private fun rpeAutoExercise(): ExerciseWithSets {
        val built = testExercise(
            plannedId = 700L,
            sets = listOf(
                testSet(
                    id = 7000L,
                    plannedExerciseId = 700L,
                    weight = 100.0,
                    reps = 6,
                    rpe = 8f,
                    isCompleted = true
                )
            )
        )
        return built.copy(
            exercise = built.exercise.copy(
                targetSets = 1,
                targetReps = 8,
                targetWeight = 100.0,
                progressionStrategyJson = rpeAutoJson,
                consecutiveFailures = 0
            ),
            progressionPreset = ProgressionPreset.CUSTOM
        )
    }

    /** Already counted once by the finish: streak 1, and a session that missed reps at too high an RPE. */
    private fun regressedExercise() = PlannedExercise(
        id = 700L,
        exerciseId = 70L,
        workoutId = 42L,
        order = 0,
        targetSets = 1,
        targetReps = 8,
        targetWeight = 100.0,
        consecutiveFailures = 1,
        progressionPreset = ProgressionPreset.CUSTOM.name,
        progressionStrategyJson = rpeAutoJson
    )

    private fun regressedSet() = testSet(
        id = 7000L,
        plannedExerciseId = 700L,
        weight = 100.0,
        reps = 6,
        rpe = 9.5f,
        isCompleted = true
    )

    private fun doubleProgressionExercise(): ExerciseWithSets {
        val built = testExercise(
            plannedId = 600L,
            sets = listOf(
                testSet(
                    id = 6000L,
                    plannedExerciseId = 600L,
                    weight = 100.0,
                    reps = 6,
                    rpe = 8f,
                    isCompleted = true
                )
            )
        )
        return built.copy(
            exercise = built.exercise.copy(
                targetReps = 8,
                progressionStrategyJson = doubleProgressionJson,
                consecutiveFailures = 2
            ),
            progressionPreset = ProgressionPreset.CUSTOM
        )
    }

    @Test
    fun `double tapping finishWorkout drops the second call via CAS without calling saveSurveyOnly`() {
        val gate = CompletableDeferred<Unit>()
        coEvery {
            loggingRepository.completeWorkoutAndProgressTargets(
                any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any()
            )
        } coAnswers { gate.await() }

        val state = MutableStateFlow(
            WorkoutSessionState(
                currentPageDate = day,
                sessionStartTime = 1_699_999_000_000L,
                pageCache = persistentMapOf(day to testPage(day, exercises = listOf(doubleProgressionExercise())))
            )
        )
        val testDispatcher = UnconfinedTestDispatcher()
        val finish = WorkoutSessionFinish(
            state = state,
            scope = CoroutineScope(testDispatcher),
            ioDispatcher = testDispatcher,
            defaultDispatcher = testDispatcher,
            pageLoader = FakeWorkoutPageLoader(),
            loggingRepository = loggingRepository,
            userPrefsRepository = userPrefsRepository,
            workoutRepository = workoutRepository,
            programRepository = programRepository,
            trainingProgramRepository = trainingProgramRepository,
            jsonParser = jsonParser,
            toggle = toggle,
            timeSource = timeSource,
            surveySaveState = MutableStateFlow(SurveySaveState.IDLE)
        )

        finish.finishWorkout(day, sleep = 8, stress = 2, fatigueRating = 5f)
        finish.finishWorkout(day, sleep = null, stress = null, fatigueRating = null)
        gate.complete(Unit)
        testDispatcher.scheduler.runCurrent()

        coVerify(exactly = 1) {
            loggingRepository.completeWorkoutAndProgressTargets(
                any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any()
            )
        }
        assertEquals(0L, state.value.sessionStartTime)
    }

    @Test
    fun `finishWorkout on an already completed workout without summary never reruns progression`() {
        val state = MutableStateFlow(
            WorkoutSessionState(
                currentPageDate = day,
                sessionSummary = null,
                pageCache = persistentMapOf(
                    day to testPage(day, exercises = listOf(doubleProgressionExercise()), isCompleted = true)
                )
            )
        )
        val testDispatcher = UnconfinedTestDispatcher()
        val finish = WorkoutSessionFinish(
            state = state,
            scope = CoroutineScope(testDispatcher),
            ioDispatcher = testDispatcher,
            defaultDispatcher = testDispatcher,
            pageLoader = FakeWorkoutPageLoader(),
            loggingRepository = loggingRepository,
            userPrefsRepository = userPrefsRepository,
            workoutRepository = workoutRepository,
            programRepository = programRepository,
            trainingProgramRepository = trainingProgramRepository,
            jsonParser = jsonParser,
            toggle = toggle,
            timeSource = timeSource,
            surveySaveState = MutableStateFlow(SurveySaveState.IDLE)
        )

        finish.finishWorkout(day, sleep = null, stress = null, fatigueRating = null)
        testDispatcher.scheduler.runCurrent()

        coVerify(exactly = 0) {
            loggingRepository.completeWorkoutAndProgressTargets(
                any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any()
            )
        }
    }

    @Test
    fun `failing completeWorkoutAndProgressTargets preserves persisted sessionStart`() {
        coEvery {
            loggingRepository.completeWorkoutAndProgressTargets(
                any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any()
            )
        } throws IllegalStateException("disk full")

        val state = MutableStateFlow(
            WorkoutSessionState(
                currentPageDate = day,
                sessionStartTime = 1_699_999_000_000L,
                pageCache = persistentMapOf(day to testPage(day, exercises = listOf(doubleProgressionExercise())))
            )
        )
        val testDispatcher = UnconfinedTestDispatcher()
        val finish = WorkoutSessionFinish(
            state = state,
            scope = CoroutineScope(testDispatcher),
            ioDispatcher = testDispatcher,
            defaultDispatcher = testDispatcher,
            pageLoader = FakeWorkoutPageLoader(),
            loggingRepository = loggingRepository,
            userPrefsRepository = userPrefsRepository,
            workoutRepository = workoutRepository,
            programRepository = programRepository,
            trainingProgramRepository = trainingProgramRepository,
            jsonParser = jsonParser,
            toggle = toggle,
            timeSource = timeSource,
            surveySaveState = MutableStateFlow(SurveySaveState.IDLE)
        )

        finish.finishWorkout(day, sleep = 7, stress = 3, fatigueRating = 5f)
        testDispatcher.scheduler.runCurrent()

        coVerify(exactly = 0) { userPrefsRepository.clearSessionStart() }
        assertEquals(1_699_999_000_000L, state.value.sessionStartTime)
    }

    @Test
    fun `recalculateTargetsForCompletedWorkout uses workout blockType instead of current program block`() {
        val storedWorkout = testWorkout(id = 42L, date = day, isCompleted = true).copy(
            blockType = BlockType.ACCUMULATION.name,
            weekInBlock = 1
        )
        val blockDefaultEx = regressedExercise().copy(
            progressionPreset = ProgressionPreset.BLOCK_DEFAULT.name,
            consecutiveFailures = 0
        )
        val logged = regressedSet().copy(reps = 8, rpe = 8.0f)
        coEvery { loggingRepository.getWorkoutByDate(day) } returns storedWorkout
        coEvery { loggingRepository.getExercisesWithSetsSync(42L) } returns listOf(
            PlannedExerciseWithSets(blockDefaultEx, listOf(logged))
        )

        val state = MutableStateFlow(
            WorkoutSessionState(
                currentPageDate = day,
                activeProgramPeriodization = ProgramPeriodization(
                    programId = 1L,
                    programName = "Prog",
                    blockType = BlockType.PEAK,
                    weekInBlock = 2,
                    currentWeek = 10,
                    progressionScheme = "RPE"
                )
            )
        )
        val testDispatcher = UnconfinedTestDispatcher()
        val finish = WorkoutSessionFinish(
            state = state,
            scope = CoroutineScope(testDispatcher),
            ioDispatcher = testDispatcher,
            defaultDispatcher = testDispatcher,
            pageLoader = FakeWorkoutPageLoader(),
            loggingRepository = loggingRepository,
            userPrefsRepository = userPrefsRepository,
            workoutRepository = workoutRepository,
            programRepository = programRepository,
            trainingProgramRepository = trainingProgramRepository,
            jsonParser = jsonParser,
            toggle = toggle,
            timeSource = timeSource,
            surveySaveState = MutableStateFlow(SurveySaveState.IDLE)
        )

        finish.recalculateTargetsForCompletedWorkout(day)
        testDispatcher.scheduler.runCurrent()

        val written = mutableListOf<List<LoggingRepository.TargetUpdate>>()
        coVerify(exactly = 1) {
            loggingRepository.completeWorkoutAndProgressTargets(
                workoutId = 42L,
                sleep = any(),
                stress = any(),
                fatigueRating = any(),
                bodyweightKg = any(),
                targetUpdates = capture(written),
                slotUpdates = any(),
                durationMinutes = any(),
                blockType = BlockType.ACCUMULATION.name,
                weekInBlock = 1,
                sessionStartedAt = any()
            )
        }
        assertEquals(BlockType.ACCUMULATION.weekConfig(1).baseRpe, written.single().single().rpe)
    }

    @Test
    fun `finishWorkout resolves lastBodyweightKg from prior completed sessions into summary`() {
        val page = testPage(day, exercises = listOf(rpeAutoExercise()))
        coEvery { loggingRepository.getRecentCompletedSessions(RecentSessionsLimit) } returns listOf(
            testWorkout(id = 99L, date = day.minusDays(2), isCompleted = true).copy(bodyweightKg = 82.4)
        )
        val state = MutableStateFlow(
            WorkoutSessionState(
                currentPageDate = day,
                pageCache = persistentMapOf(day to page)
            )
        )
        val testDispatcher = UnconfinedTestDispatcher()
        finishFor(state, testDispatcher)
            .finishWorkout(day, sleep = null, stress = null, fatigueRating = null)
        testDispatcher.scheduler.runCurrent()

        assertEquals(82.4, state.value.sessionSummary?.lastBodyweightKg!!, 0.001)
    }
}
