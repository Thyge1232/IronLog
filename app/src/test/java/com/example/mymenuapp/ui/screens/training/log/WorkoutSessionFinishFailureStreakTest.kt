package com.example.mymenuapp.ui.screens.training.log

import com.example.mymenuapp.data.repository.LoggingRepository
import com.example.mymenuapp.data.repository.ProgramRepository
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.data.repository.WorkoutRepository
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.domain.SessionVerdict
import com.example.mymenuapp.domain.TimeSource
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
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
}
