package com.example.mymenuapp.ui.screens.training.log

import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.LoggingRepository
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.testutil.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertTrue

class WorkoutSessionInPlaceSwapAndAddTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val loggingRepository = mockk<LoggingRepository>(relaxed = true)
    private val exerciseRepository = mockk<ExerciseRepository>(relaxed = true)
    private val trainingProgramRepository = mockk<TrainingProgramRepository>(relaxed = true)
    private val pageLoader = mockk<WorkoutPageLoader>(relaxed = true) {
        io.mockk.every { caches } returns PageSupportCaches()
    }
    private val pages = mockk<WorkoutSessionPages>(relaxed = true) {
        io.mockk.every { getCurrentVisibleDates() } returns emptySet()
    }

    private val date = LocalDate.of(2026, 10, 31)

    // K3:DATA-21
    @Test
    fun `addExercisesToWorkout fetches history and PR on ioDispatcher and populates ExerciseWithSets`() = runTest(testDispatcher) {
        val state = MutableStateFlow(
            WorkoutSessionState(
                pageCache = persistentMapOf(
                    date to WorkoutPageState(
                        date = date,
                        workout = PlannedWorkout(id = 1L, scheduledDate = date, programId = 0L, dayId = 0L, dayType = null)
                    )
                )
            )
        )
        val swapUndoChannel = Channel<SwapUndoPayload>(Channel.UNLIMITED)
        val exId = 42L
        coEvery { loggingRepository.createBlankSession(date) } returns 1L
        coEvery { loggingRepository.getExercisesHistory(listOf(exId), date) } returns mapOf(
            exId to listOf(
                SetInput(id = 101L, plannedExerciseId = 1L, setNumber = 1, weight = 100.0, reps = 5, rpe = 8f, isCompleted = true, volume = 500.0, estimated1RM = 116.7)
            )
        )
        coEvery { loggingRepository.getPersonalRecordsForExercises(listOf(exId), excludeWorkoutId = 1L) } returns mapOf(
            exId to 125.0
        )
        coEvery { loggingRepository.insertExerciseBatch(any()) } returns listOf(
            LoggingRepository.InsertExerciseResult(plannedExerciseId = 500L, setIdMap = mapOf(1 to 600L))
        )

        val resolvedBackoffIds = ConcurrentHashMap<BackoffKey, CompletableDeferred<Long>>()
        val exercises = WorkoutSessionExercises(
            state = state,
            scope = this,
            ioDispatcher = testDispatcher,
            loggingRepository = loggingRepository,
            exerciseRepository = exerciseRepository,
            trainingProgramRepository = trainingProgramRepository,
            pageLoader = pageLoader,
            reorderChannel = Channel(Channel.UNLIMITED),
            dbSyncError = Channel(Channel.UNLIMITED),
            swapUndoEvent = swapUndoChannel,
            nextTempId = { -1L },
            pages = pages,
            resolvedBackoffIds = resolvedBackoffIds
        )

        exercises.addExercisesToWorkout(listOf(exId), date)

        val page = state.value.pageCache[date]
        assertNotNull(page)
        val addedEx = page?.exercises?.firstOrNull { it.exercise.exerciseId == exId }
        assertNotNull(addedEx)
        assertEquals(125.0, addedEx?.historicalBest1RM ?: 0.0, 0.001)
        assertEquals(1, addedEx?.history?.size)
        assertEquals(100.0, addedEx?.history?.first()?.weight ?: 0.0, 0.001)
        assertTrue(resolvedBackoffIds[BackoffKey(date, -1L)]?.isCompleted == true)
        assertEquals(600L, resolvedBackoffIds[BackoffKey(date, -1L)]?.getCompleted())
    }

    // K3:DATA-08
    @Test
    fun `confirmSwapFromLibrary in-place swap sends undo payload and undoSwap restores original exercise`() = runTest(testDispatcher) {
        val plannedExId = 200L
        val originalTemplateId = 10L
        val newTemplateId = 20L
        val existingEx = ExerciseWithSets(
            clientId = "c1",
            exercise = PlannedExercise(
                id = plannedExId,
                workoutId = 1L,
                exerciseId = originalTemplateId,
                order = 0,
                targetSets = 3,
                targetReps = 8,
                targetRpe = 8f
            ),
            template = Exercise(id = originalTemplateId, name = "Squat"),
            sets = persistentListOf(
                SetInput(id = 1L, plannedExerciseId = plannedExId, setNumber = 1, reps = 8, rpe = 8f, weight = 0.0, volume = 0.0, estimated1RM = 0.0)
            )
        )
        val state = MutableStateFlow(
            WorkoutSessionState(
                pageCache = persistentMapOf(
                    date to WorkoutPageState(
                        date = date,
                        workout = PlannedWorkout(id = 1L, scheduledDate = date, programId = 0L, dayId = 0L, dayType = null),
                        exercises = persistentListOf(existingEx)
                    )
                )
            )
        )
        val swapUndoChannel = Channel<SwapUndoPayload>(Channel.UNLIMITED)

        coEvery { trainingProgramRepository.getExercise(newTemplateId) } returns Exercise(id = newTemplateId, name = "Front Squat")
        coEvery { loggingRepository.swapKeepingLogged(plannedExId, newTemplateId) } returns LoggingRepository.SwapResult(
            newPlannedExerciseId = null,
            setIds = listOf(301L),
            removedSets = emptyList(),
            originalTargetSets = 1
        )
        coEvery { loggingRepository.getExercisesHistory(any(), any()) } returns emptyMap()
        coEvery { loggingRepository.getPersonalRecordsForExercises(any(), any()) } returns emptyMap()
        coEvery { loggingRepository.restoreInPlaceSwappedExercise(existingEx.exercise, existingEx.sets) } returns listOf(401L)

        val resolvedBackoffIds = ConcurrentHashMap<BackoffKey, CompletableDeferred<Long>>()
        val exercises = WorkoutSessionExercises(
            state = state,
            scope = this,
            ioDispatcher = testDispatcher,
            loggingRepository = loggingRepository,
            exerciseRepository = exerciseRepository,
            trainingProgramRepository = trainingProgramRepository,
            pageLoader = pageLoader,
            reorderChannel = Channel(Channel.UNLIMITED),
            dbSyncError = Channel(Channel.UNLIMITED),
            swapUndoEvent = swapUndoChannel,
            nextTempId = { -1L },
            pages = pages,
            resolvedBackoffIds = resolvedBackoffIds
        )

        exercises.confirmSwapFromLibrary(plannedExId, newTemplateId, date)

        val payload = swapUndoChannel.tryReceive().getOrNull()
        assertNotNull("Swap undo payload must be sent for in-place swap", payload)
        assertEquals(plannedExId, payload?.originalPlannedExerciseId)
        assertEquals(plannedExId, payload?.newPlannedExerciseId)

        exercises.undoSwap(payload!!)

        coVerify(exactly = 1) { loggingRepository.restoreInPlaceSwappedExercise(existingEx.exercise, existingEx.sets) }
        io.mockk.verify(atLeast = 1) { pages.invalidateCache(date, any()) }
    }
}
