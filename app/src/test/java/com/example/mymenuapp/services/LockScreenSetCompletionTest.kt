package com.example.mymenuapp.services

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.room.withTransaction
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.local.AppDatabase
import com.example.mymenuapp.data.local.PlannedExerciseWithSets
import com.example.mymenuapp.data.local.ProgramDao
import com.example.mymenuapp.data.local.WorkoutDao
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.PlannedExercise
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
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.domain.SetCompletionOutcome
import com.example.mymenuapp.domain.TimeSource
import com.example.mymenuapp.domain.TimerManager
import com.example.mymenuapp.domain.TimerState
import com.example.mymenuapp.domain.WorkoutSetCompletionCoordinator
import com.example.mymenuapp.testutil.MainDispatcherRule
import com.example.mymenuapp.ui.screens.training.log.FakeWorkoutPageLoader
import com.example.mymenuapp.ui.screens.training.log.WorkoutSessionViewModel
import com.example.mymenuapp.ui.screens.training.log.testExercise
import com.example.mymenuapp.ui.screens.training.log.testPage
import com.example.mymenuapp.ui.screens.training.log.testSet
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class LockScreenSetCompletionTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    private lateinit var context: Context
    private val db = mockk<AppDatabase>(relaxed = true)
    private val workoutDao = mockk<WorkoutDao>(relaxed = true)
    private val exerciseRepository = mockk<ExerciseRepository>(relaxed = true)
    private val programDao = mockk<ProgramDao>(relaxed = true)
    private val loggingRepository = mockk<LoggingRepository>(relaxed = true)
    private val userPrefsRepository = mockk<UserPreferencesRepository>(relaxed = true)
    private val timerManager = mockk<TimerManager>(relaxed = true)

    private val fixedNow = 1_800_000_000_000L
    private val day = LocalDate.of(2026, 6, 15)
    private val json = Json { encodeDefaults = true }
    private val timeSource = object : TimeSource {
        override fun elapsedRealtimeMs(): Long = 10_000L
        override fun wallClockMs(): Long = fixedNow
    }

    private lateinit var coordinator: WorkoutSetCompletionCoordinator

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        mockkStatic("androidx.room.RoomDatabaseKt")
        coEvery { db.withTransaction<Any?>(any()) } coAnswers {
            secondArg<suspend () -> Any?>().invoke()
        }
        every { userPrefsRepository.getSessionStart() } returns flowOf(null)
        every { userPrefsRepository.getExerciseRestSeconds(any()) } returns flowOf(null)
        every { userPrefsRepository.userPreferencesFlow } returns flowOf(
            UserPreferences(startDate = null, nextWorkoutIndex = 0, hasSeenAiDisclaimer = false, restTimerSeconds = 180)
        )
        coEvery { userPrefsRepository.saveSessionStart(any(), any()) } just Runs
        coEvery { userPrefsRepository.clearSessionStart() } just Runs
        coEvery { programDao.getProgramById(any()) } returns null
        coEvery { programDao.getActiveProgram() } returns null
        coEvery { exerciseRepository.getExercisesByIds(any()) } returns emptyList()
        coEvery { loggingRepository.getExercisesHistory(any(), any()) } returns emptyMap()
        coEvery { loggingRepository.getPersonalRecordsForExercises(any(), any()) } returns emptyMap()
        every { timerManager.timerState } returns MutableStateFlow(TimerState())

        coordinator = WorkoutSetCompletionCoordinator(
            db = db,
            workoutDao = workoutDao,
            exerciseRepository = exerciseRepository,
            programDao = programDao,
            loggingRepository = loggingRepository,
            userPrefsRepository = userPrefsRepository,
            timeSource = timeSource,
            ioDispatcher = testDispatcher,
        )
    }

    @After
    fun tearDown() {
        unmockkStatic("androidx.room.RoomDatabaseKt")
    }

    private fun makeSet(
        id: Long,
        setNumber: Int,
        plannedExerciseId: Long = 10L,
        weight: Double = 100.0,
        reps: Int = 5,
        rpe: Float? = 8f,
        isCompleted: Boolean = false,
        isAutoGenerated: Boolean = false,
    ) = SetInput(
        id = id,
        plannedExerciseId = plannedExerciseId,
        setNumber = setNumber,
        reps = reps,
        rpe = rpe,
        weight = weight,
        isCompleted = isCompleted,
        isAutoGenerated = isAutoGenerated,
        volume = if (isCompleted) weight * reps else 0.0,
        estimated1RM = 0.0,
    )

    private fun logSetIntent(setId: Long, date: LocalDate = day): Intent =
        Intent(context, WorkoutTimerActionReceiver::class.java).apply {
            action = WorkoutTimerActionReceiver.ACTION_LOG_SET
            putExtra(WorkoutTimerActionReceiver.EXTRA_SET_ID, setId)
            putExtra(WorkoutTimerActionReceiver.EXTRA_WORKOUT_EPOCH_DAY, date.toEpochDay())
        }

    // (a) weight == 0.0 + suggestedWeight = 100.0 logs 100.0 kg (never 0.0 kg)
    @Test
    fun `lockscreen log set fills weight 0 with calculated suggestedWeight 100 kg and never logs 0`() = runBlocking {
        val workout = PlannedWorkout(id = 1L, scheduledDate = day, programId = 0L, dayId = 0L, dayType = "Push")
        val ex = PlannedExercise(id = 10L, exerciseId = 100L, workoutId = 1L, order = 0, targetSets = 1, targetReps = 5, targetRpe = 8f)
        val zeroSet = makeSet(id = 1000L, setNumber = 1, weight = 0.0, reps = 5, rpe = 8f)
        val expectedSuggested = WorkoutSetCompletionCoordinator.calculateLoadSuggestion(
            planned = ex,
            history = emptyList(),
            historicalBest1RM = 124.0,
            parsedStrategy = null,
        )!!
        assertEquals(100.0, expectedSuggested, 0.001)

        coEvery { workoutDao.getWorkoutByDate(day) } returns workout
        coEvery { workoutDao.getExercisesWithSetsDirect(1L) } returns listOf(
            PlannedExerciseWithSets(ex, listOf(zeroSet))
        )
        coEvery { exerciseRepository.getExercisesByIds(setOf(100L)) } returns listOf(
            Exercise(id = 100L, name = "Bench Press", equipment = EquipmentType.BARBELL)
        )
        coEvery { loggingRepository.getPersonalRecordsForExercises(listOf(100L), 1L) } returns mapOf(100L to 124.0)

        val startedIntents = mutableListOf<Intent>()
        val finishCount = AtomicInteger(0)
        val receiver = WorkoutTimerActionReceiver().apply {
            timerManager = this@LockScreenSetCompletionTest.timerManager
            setCompletionCoordinator = coordinator
            ioDispatcher = testDispatcher
            serviceStarter = TimerForegroundServiceStarter { _, intent -> startedIntents += intent }
            asyncResultStarter = { ReceiverPendingResult { finishCount.incrementAndGet() } }
        }

        receiver.handleLogSet(context, logSetIntent(1000L))?.join()

        coVerify(exactly = 1) {
            workoutDao.updateSetMetrics(
                id = 1000L,
                weight = 100.0,
                reps = 5,
                rpe = 8f,
                volume = 500.0,
                estimated1RM = any(),
                now = fixedNow,
            )
        }
        coVerify(exactly = 0) {
            workoutDao.updateSetMetrics(id = 1000L, weight = 0.0, reps = any(), rpe = any(), volume = any(), estimated1RM = any(), now = any())
        }
        coVerify(exactly = 1) { workoutDao.updateCompleted(1000L, true, fixedNow) }
        verify(exactly = 1) { timerManager.stopTimer() }
        assertTrue(startedIntents.isEmpty())
        assertEquals(1, finishCount.get())
    }

    // (b) RpeAuto Top Set #1 generates back-offs and starts rest service with next set metadata
    @Test
    fun `lockscreen RpeAuto top set 1 generates backoffs and restarts rest timer with next set extras`() = runBlocking {
        val strategy = ProgressionStrategy.RpeAuto(
            targetReps = 5,
            targetRpe = 8f,
            backoffPercentage = 0.85f,
            backoffSetCount = 2,
            smallestIncrementKg = 2.5f,
        )
        val program = ProgramTemplate(
            id = 5L,
            name = "Strength Block",
            blockType = BlockType.INTENSIFICATION.name,
            weekInBlock = 1,
            isActive = true,
        )
        val workout = PlannedWorkout(id = 1L, scheduledDate = day, programId = 5L, dayId = 1L, dayType = "Squat")
        val ex = PlannedExercise(
            id = 10L,
            exerciseId = 200L,
            workoutId = 1L,
            order = 0,
            targetSets = 1,
            targetReps = 5,
            progressionStrategyJson = json.encodeToString(ProgressionStrategy.serializer(), strategy),
            progressionPreset = ProgressionPreset.CUSTOM.name,
        )
        val topSet = makeSet(id = 1000L, setNumber = 1, weight = 100.0, reps = 5, rpe = 8f)

        coEvery { workoutDao.getWorkoutByDate(day) } returns workout
        coEvery { programDao.getProgramById(5L) } returns program
        coEvery { workoutDao.getExercisesWithSetsDirect(1L) } returns listOf(
            PlannedExerciseWithSets(ex, listOf(topSet))
        )
        coEvery { exerciseRepository.getExercisesByIds(setOf(200L)) } returns listOf(
            Exercise(id = 200L, name = "Back Squat", equipment = EquipmentType.BARBELL)
        )
        coEvery { workoutDao.insertSets(any()) } returns listOf(2001L, 2002L)

        val startedIntents = mutableListOf<Intent>()
        val receiver = WorkoutTimerActionReceiver().apply {
            timerManager = this@LockScreenSetCompletionTest.timerManager
            setCompletionCoordinator = coordinator
            ioDispatcher = testDispatcher
            serviceStarter = TimerForegroundServiceStarter { _, intent -> startedIntents += intent }
            asyncResultStarter = { ReceiverPendingResult { } }
        }

        receiver.handleLogSet(context, logSetIntent(1000L))?.join()

        coVerify(exactly = 1) {
            workoutDao.insertSets(match { rows -> rows.size == 2 && rows.all { it.isAutoGenerated && it.weight == 85.0 } })
        }
        verify(exactly = 1) { timerManager.startTimer(180) }
        assertEquals(1, startedIntents.size)
        val next = startedIntents.single().readNextSet()
        assertNotNull(next)
        assertEquals("Back Squat", next!!.exerciseName)
        assertEquals(2, next.setNumber)
        assertEquals(2001L, next.setId)
        assertEquals(day.toEpochDay(), next.workoutEpochDay)
        assertEquals(85.0, next.weightKg, 0.001)
        assertEquals(20.0, next.barWeightKg!!, 0.001)
    }

    // (c) Double call on same setId is idempotent (no double DB write / backoff mutation)
    @Test
    fun `double completeSet and double ACTION_LOG_SET on same setId are idempotent`() = runBlocking {
        val strategy = ProgressionStrategy.RpeAuto(
            targetReps = 5,
            targetRpe = 8f,
            backoffPercentage = 0.85f,
            backoffSetCount = 2,
        )
        val workout = PlannedWorkout(id = 1L, scheduledDate = day, programId = 0L, dayId = 0L, dayType = "Bench")
        val ex = PlannedExercise(
            id = 10L,
            exerciseId = 100L,
            workoutId = 1L,
            order = 0,
            targetSets = 1,
            targetReps = 5,
            progressionStrategyJson = json.encodeToString(ProgressionStrategy.serializer(), strategy),
            progressionPreset = ProgressionPreset.CUSTOM.name,
        )
        val uncompleted = makeSet(id = 1000L, setNumber = 1, weight = 100.0, isCompleted = false)
        val completed = uncompleted.copy(isCompleted = true)
        val generatedBackoff = makeSet(id = 2001L, setNumber = 2, weight = 85.0, isCompleted = false, isAutoGenerated = true)

        coEvery { workoutDao.getWorkoutByDate(day) } returns workout
        coEvery { workoutDao.getExercisesWithSetsDirect(1L) } returnsMany listOf(
            listOf(PlannedExerciseWithSets(ex, listOf(uncompleted))),
            listOf(PlannedExerciseWithSets(ex, listOf(completed, generatedBackoff))),
            listOf(PlannedExerciseWithSets(ex, listOf(completed, generatedBackoff))),
        )
        coEvery { exerciseRepository.getExercisesByIds(setOf(100L)) } returns listOf(
            Exercise(id = 100L, name = "Bench Press", equipment = EquipmentType.BARBELL)
        )
        coEvery { workoutDao.insertSets(any()) } returns listOf(2001L, 2002L)

        val firstOutcome = coordinator.completeSet(1000L, day)
        val secondOutcome = coordinator.completeSet(1000L, day)

        assertTrue(firstOutcome is SetCompletionOutcome.Completed)
        assertTrue(secondOutcome is SetCompletionOutcome.AlreadyCompleted)

        val startedIntents = mutableListOf<Intent>()
        val receiver = WorkoutTimerActionReceiver().apply {
            timerManager = this@LockScreenSetCompletionTest.timerManager
            setCompletionCoordinator = coordinator
            ioDispatcher = testDispatcher
            serviceStarter = TimerForegroundServiceStarter { _, intent -> startedIntents += intent }
            asyncResultStarter = { ReceiverPendingResult { } }
        }
        receiver.handleLogSet(context, logSetIntent(1000L))?.join()

        coVerify(exactly = 1) { workoutDao.updateCompleted(1000L, true, any()) }
        coVerify(exactly = 1) { workoutDao.updateSetMetrics(1000L, any(), any(), any(), any(), any(), any()) }
        coVerify(exactly = 1) { workoutDao.insertSets(any()) }
        coVerify(exactly = 1) { userPrefsRepository.saveSessionStart(any(), any()) }
        assertTrue(startedIntents.isEmpty())
    }

    // (d) goAsync().finish() is always called in finally on success, exception, and timeout
    @Test
    fun `goAsync finish is always called in finally on exception and timeout`() = runBlocking {
        val errorFinishCount = AtomicInteger(0)
        coEvery { workoutDao.getWorkoutByDate(day) } throws IllegalStateException("DB locked")

        val errorReceiver = WorkoutTimerActionReceiver().apply {
            timerManager = this@LockScreenSetCompletionTest.timerManager
            setCompletionCoordinator = coordinator
            ioDispatcher = testDispatcher
            asyncResultStarter = { ReceiverPendingResult { errorFinishCount.incrementAndGet() } }
        }
        errorReceiver.handleLogSet(context, logSetIntent(1000L))?.join()
        assertEquals(1, errorFinishCount.get())

        val timeoutFinishCount = AtomicInteger(0)
        coEvery { workoutDao.getWorkoutByDate(day) } coAnswers {
            delay(5_000L)
            null
        }
        val timeoutCoordinator = WorkoutSetCompletionCoordinator(
            db = db,
            workoutDao = workoutDao,
            exerciseRepository = exerciseRepository,
            programDao = programDao,
            loggingRepository = loggingRepository,
            userPrefsRepository = userPrefsRepository,
            timeSource = timeSource,
            ioDispatcher = Dispatchers.IO,
        )
        val timeoutReceiver = WorkoutTimerActionReceiver().apply {
            timerManager = this@LockScreenSetCompletionTest.timerManager
            setCompletionCoordinator = timeoutCoordinator
            ioDispatcher = Dispatchers.IO
            actionTimeoutMs = 50L
            asyncResultStarter = { ReceiverPendingResult { timeoutFinishCount.incrementAndGet() } }
        }
        timeoutReceiver.handleLogSet(context, logSetIntent(1000L))?.join()
        assertEquals(1, timeoutFinishCount.get())
    }

    // (e) SharedFlow<LocalDate> (cacheInvalidations) invalidates and reloads WorkoutSessionViewModel.pageCache
    @Test
    fun `coordinator cacheInvalidations reloads WorkoutSessionViewModel pageCache`() {
        val loggingRepo = mockk<LoggingRepository>(relaxed = true)
        val prefsRepo = mockk<UserPreferencesRepository>(relaxed = true)
        val programRepo = mockk<TrainingProgramRepository>(relaxed = true)
        val exRepo = mockk<ExerciseRepository>(relaxed = true)
        val progRepo = mockk<ProgramRepository>(relaxed = true)
        val targetRepo = mockk<MuscleGroupTargetRepository>(relaxed = true)
        val analyticsRepo = mockk<AnalyticsRepository>(relaxed = true)
        val workoutRepo = mockk<WorkoutRepository>(relaxed = true)
        val pageLoader = FakeWorkoutPageLoader()

        every { prefsRepo.userPreferencesFlow } returns flowOf(
            UserPreferences(startDate = null, nextWorkoutIndex = 0, hasSeenAiDisclaimer = false)
        )
        every { prefsRepo.getSessionStart() } returns flowOf(null)
        every { prefsRepo.getExerciseRestSeconds(any()) } returns flowOf(null)
        every { prefsRepo.observeAllExerciseRestSeconds() } returns flowOf(emptyMap())
        every { targetRepo.getAllTargetsFlow() } returns flowOf(emptyMap())
        every { programRepo.getActiveProgramFlow() } returns MutableStateFlow(null)
        every { programRepo.getWorkoutDaysForProgram(any()) } returns flowOf(emptyList())
        every { analyticsRepo.getMuscleVolume(any(), any()) } returns flowOf(emptyList())
        every { loggingRepo.observeLatestCompletedWorkoutId() } returns flowOf(null)
        coEvery { loggingRepo.getNextScheduledDayId() } returns null

        val vm = WorkoutSessionViewModel(
            loggingRepository = loggingRepo,
            userPrefsRepository = prefsRepo,
            trainingProgramRepository = programRepo,
            exerciseRepository = exRepo,
            programRepository = progRepo,
            targetRepository = targetRepo,
            analyticsRepository = analyticsRepo,
            workoutRepository = workoutRepo,
            pageLoader = pageLoader,
            timerManager = timerManager,
            jsonParser = json,
            context = context,
            ioDispatcher = testDispatcher,
            defaultDispatcher = testDispatcher,
            mainDispatcher = testDispatcher,
            timeSource = timeSource,
            setCompletionCoordinator = coordinator,
        )

        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(testExercise(sets = listOf(testSet(id = 1000L, isCompleted = false))))
            )
        )
        vm.setCurrentPageDate(day)
        vm.preloadDates(setOf(day))
        testDispatcher.scheduler.runCurrent()
        assertFalse(vm.state.value.pageCache[day]!!.exercises.first().sets.first().isCompleted)

        pageLoader.forgetLoads()
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(testExercise(sets = listOf(testSet(id = 1000L, isCompleted = true))))
            )
        )

        coordinator.notifyCacheInvalidated(day)
        testDispatcher.scheduler.runCurrent()

        assertTrue(day in pageLoader.loadedDates)
        assertTrue(vm.state.value.pageCache[day]!!.exercises.first().sets.first().isCompleted)
    }

    @Test
    fun `notification includes Log Set action, PlateCalculator BigTextStyle, Locale US, and safe API 36 gate`() {
        val original = Locale.getDefault()
        Locale.setDefault(Locale.forLanguageTag("da-DK"))
        try {
            val nextSet = NextSetInfo(
                exerciseName = "Bench Press",
                setNumber = 2,
                isBackoff = true,
                weightKg = 85.0,
                reps = 8,
                rpe = 7f,
                setId = 2001L,
                workoutEpochDay = day.toEpochDay(),
                barWeightKg = 20.0,
            )
            val notification = buildNotification(
                context = context,
                seconds = 90,
                totalSeconds = 180,
                nextSet = nextSet,
                restEndsAtWallClockMs = fixedNow + 90_000L,
            )

            assertEquals(listOf("✓ Log 85×8", "+30s", "Skip rest"), notification.actions.map { it.title.toString() })
            val logAction = shadowOf(notification.actions[0].actionIntent)
            assertTrue(logAction.isBroadcastIntent)
            assertEquals(WorkoutTimerActionReceiver.ACTION_LOG_SET, logAction.savedIntent.action)
            assertEquals(2001L, logAction.savedIntent.getLongExtra(WorkoutTimerActionReceiver.EXTRA_SET_ID, 0L))
            assertEquals(day.toEpochDay(), logAction.savedIntent.getLongExtra(WorkoutTimerActionReceiver.EXTRA_WORKOUT_EPOCH_DAY, 0L))

            val bigText = notification.extras.getCharSequence(Notification.EXTRA_BIG_TEXT).toString()
            assertTrue(bigText.contains("Per side: 20 + 10 + 2.5 kg (bar 20 kg)"))
            assertFalse(bigText.contains(','))

            val gated = applyAndroid16LiveUpdateIfSupported(
                context = context,
                notification = notification,
                seconds = 90,
                totalSeconds = 180,
                sdkInt = 34,
            )
            assertEquals(notification, gated)
        } finally {
            Locale.setDefault(original)
        }
    }
}
