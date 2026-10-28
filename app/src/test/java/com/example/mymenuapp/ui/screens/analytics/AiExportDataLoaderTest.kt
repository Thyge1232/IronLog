package com.example.mymenuapp.ui.screens.analytics

import com.example.mymenuapp.data.local.ExerciseAggregate
import com.example.mymenuapp.data.local.WorkoutAggregate
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.repository.AnalyticsRepository
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.LoggingRepository
import com.example.mymenuapp.data.repository.MuscleGroupTargetRepository
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.domain.ai.AiReportEngine
import com.example.mymenuapp.domain.ai.ExportConfig
import com.example.mymenuapp.domain.ai.MetricType
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** The export's strength trend and its totals must cover the same period, or "this window" is false. */
class AiExportDataLoaderTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val analyticsRepository = mockk<AnalyticsRepository>(relaxed = true)
    private val exerciseRepository = mockk<ExerciseRepository>(relaxed = true)
    private val userPrefsRepository = mockk<UserPreferencesRepository>(relaxed = true)
    private val trainingProgramRepository = mockk<TrainingProgramRepository>(relaxed = true)
    private val loggingRepository = mockk<LoggingRepository>(relaxed = true)
    private val targetRepository = mockk<MuscleGroupTargetRepository>(relaxed = true)
    private val engine = AiReportEngine(Json { ignoreUnknownKeys = true })

    private val exerciseId = 1L

    private data class Loaded(
        val data: AiExportLoadResult,
        val reportWindow: Pair<LocalDate, LocalDate>,
        val trendWindow: Pair<LocalDate, LocalDate>,
    )

    private fun aggregate(date: LocalDate) = WorkoutAggregate(
        workout = PlannedWorkout(
            id = 1L,
            scheduledDate = date,
            programId = 1L,
            dayId = 1L,
            dayType = null,
            isCompleted = true,
        ),
        exercises = listOf(
            ExerciseAggregate(
                exercise = PlannedExercise(
                    id = 10L,
                    exerciseId = exerciseId,
                    workoutId = 1L,
                    order = 0,
                    targetSets = 3,
                    targetReps = 5,
                ),
                sets = emptyList(),
            )
        )
    )

    private fun load(
        window: Pair<LocalDate, LocalDate>,
        today: LocalDate,
        trendPoints: List<Pair<LocalDate, Double>> = emptyList(),
    ): Loaded {
        var result: Loaded? = null
        runTest {
        val reportWindows = mutableListOf<Pair<LocalDate, LocalDate>>()
        val trendWindows = mutableListOf<Pair<LocalDate, LocalDate>>()

        coEvery { analyticsRepository.getCompletedWorkoutsAggregated(any(), any()) } answers {
            reportWindows += firstArg<LocalDate>() to secondArg<LocalDate>()
            listOf(aggregate(secondArg()))
        }
        coEvery { analyticsRepository.getCompletedWorkoutDatesInRange(any(), any()) } returns emptyList()
        coEvery { analyticsRepository.getExtended1RMTrendData(any(), any(), any()) } answers {
            val start = secondArg<LocalDate>()
            val end = thirdArg<LocalDate>()
            trendWindows += start to end
            mapOf(
                exerciseId to trendPoints.filter { (date, _) ->
                    !date.isBefore(start) && !date.isAfter(end)
                }
            )
        }
        coEvery { exerciseRepository.getExercisesByIds(any()) } returns
                listOf(Exercise(id = exerciseId, name = "Back Squat"))
        every { userPrefsRepository.getAiSelectedExercises() } returns flowOf(setOf(exerciseId))
        every { trainingProgramRepository.getActiveProgramFlow() } returns flowOf(null)
        every { targetRepository.getAllTargetsFlow() } returns flowOf(emptyMap())

        val data = AiExportDataLoader(
            analyticsRepository = analyticsRepository,
            exerciseRepository = exerciseRepository,
            userPrefsRepository = userPrefsRepository,
            trainingProgramRepository = trainingProgramRepository,
            loggingRepository = loggingRepository,
            targetRepository = targetRepository,
            ioDispatcher = dispatcher,
            defaultDispatcher = dispatcher,
        ).load(
            range = window,
            currentDateProvider = { today },
            presetExerciseIds = { setOf(exerciseId) },
            cachedSplitDescription = null,
            cachedSplitProgramId = null,
        )

        result = Loaded(data, reportWindows.single(), trendWindows.single())
        }
        return checkNotNull(result)
    }

    @Test
    fun `trend query uses the report window when the export is shorter than four weeks`() {
        val window = LocalDate.of(2026, 10, 21) to LocalDate.of(2026, 10, 28)
        val loaded = load(window, today = window.second)

        assertEquals(
            "trend must start where the totals start",
            loaded.reportWindow.first,
            loaded.trendWindow.first
        )
        assertEquals(
            "trend must end where the totals end",
            loaded.reportWindow.second,
            loaded.trendWindow.second
        )
    }

    @Test
    fun `a ninety-day export is not narrowed to four weeks`() {
        val window = LocalDate.of(2026, 7, 31) to LocalDate.of(2026, 10, 28)
        val loaded = load(window, today = window.second)

        assertEquals(window, loaded.trendWindow)
    }

    @Test
    fun `a session before the export window does not enter the strength trend`() {
        val window = LocalDate.of(2026, 10, 21) to LocalDate.of(2026, 10, 28)
        val loaded = load(
            window = window,
            today = window.second,
            trendPoints = listOf(
                LocalDate.of(2026, 9, 30) to 80.0,
                LocalDate.of(2026, 10, 22) to 100.0,
                LocalDate.of(2026, 10, 27) to 110.0,
            ),
        )

        val prompt = engine.generatePrompt(
            workouts = loaded.data.workouts,
            config = ExportConfig(
                includedMetrics = setOf(MetricType.Strength_Trend),
                strengthTrendExerciseIds = setOf(exerciseId),
                dateRange = window,
            ),
            activeProgram = loaded.data.programContext,
            weeklyVolume = loaded.data.weeklyVolume,
            extendedTrendData = loaded.data.extendedTrendData,
        ).first

        assertTrue(prompt, prompt.contains("Back Squat: 100.0 → 110.0 kg (2 sessions"))
        assertFalse(prompt, prompt.contains("80.0"))
    }
}
