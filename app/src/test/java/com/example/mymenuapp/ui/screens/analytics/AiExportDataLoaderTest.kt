package com.example.mymenuapp.ui.screens.analytics

import com.example.mymenuapp.data.local.ExerciseAggregate
import com.example.mymenuapp.data.local.ProgramDao
import com.example.mymenuapp.data.local.WorkoutAggregate
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.ExerciseSlot
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.WorkoutDayTemplate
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
        val historyWindows: List<Pair<LocalDate, LocalDate>> = emptyList(),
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

    private val program = ProgramTemplate(id = 1L, name = "Block", isActive = true, weekInBlock = 1)
    private val programDay =
        WorkoutDayTemplate(id = 1L, programId = 1L, name = "Upper A", orderIndex = 0)

    private fun slot(targetWeight: Double) = ExerciseSlot(
        id = 1L,
        workoutDayId = programDay.id,
        exerciseId = exerciseId,
        orderIndex = 0,
        targetSets = 3,
        targetReps = 5,
        targetWeight = targetWeight,
        targetRpe = 8f,
    )

    /** A completed plan carrying the target the app wrote for the next session. */
    private fun plannedTarget(date: LocalDate) = WorkoutAggregate(
        workout = PlannedWorkout(
            id = 2L,
            scheduledDate = date,
            programId = program.id,
            dayId = programDay.id,
            dayType = programDay.name,
            isCompleted = true,
        ),
        exercises = listOf(
            ExerciseAggregate(
                exercise = PlannedExercise(
                    id = 20L,
                    exerciseId = exerciseId,
                    workoutId = 2L,
                    order = 0,
                    targetSets = 3,
                    targetReps = 5,
                    nextSessionTargetWeight = 102.5,
                    nextSessionTargetReps = 5,
                    nextSessionTargetRpe = 8f,
                ),
                sets = emptyList(),
            )
        )
    )

    private fun load(
        window: Pair<LocalDate, LocalDate>,
        today: LocalDate,
        trendPoints: List<Pair<LocalDate, Double>> = emptyList(),
        withProgram: Boolean = false,
        history: List<WorkoutAggregate> = emptyList(),
    ): Loaded {
        var result: Loaded? = null
        runTest {
        val reportWindows = mutableListOf<Pair<LocalDate, LocalDate>>()
        val trendWindows = mutableListOf<Pair<LocalDate, LocalDate>>()
        val historyWindows = mutableListOf<Pair<LocalDate, LocalDate>>()

        coEvery { analyticsRepository.getCompletedWorkoutsAggregated(any(), any()) } answers {
            // The loader asks for the export window first; any later call is next-session history.
            if (reportWindows.isEmpty()) {
                reportWindows += firstArg<LocalDate>() to secondArg<LocalDate>()
                listOf(aggregate(secondArg()))
            } else {
                historyWindows += firstArg<LocalDate>() to secondArg<LocalDate>()
                history
            }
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
        every { trainingProgramRepository.getActiveProgramFlow() } returns
                flowOf(if (withProgram) program else null)
        every { targetRepository.getAllTargetsFlow() } returns flowOf(emptyMap())
        if (withProgram) {
            every { trainingProgramRepository.getWorkoutDaysForProgram(program.id) } returns
                    flowOf(listOf(programDay))
            every { trainingProgramRepository.getDaysWithSlotsForProgram(program.id) } returns
                    flowOf(listOf(ProgramDao.WorkoutDayWithSlots(programDay, listOf(slot(100.0)))))
            every { analyticsRepository.getCompletedSessionDays(program.id, any()) } returns
                    flowOf(emptyList())
            coEvery { loggingRepository.getNextScheduledDayId() } returns programDay.id
        }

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

        result = Loaded(data, reportWindows.single(), trendWindows.single(), historyWindows)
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

    @Test
    fun `next session target reads history older than the export window`() {
        val today = LocalDate.of(2026, 10, 28)
        val longExport = load(
            window = today.minusDays(90) to today,
            today = today,
            withProgram = true,
            history = listOf(plannedTarget(today.minusDays(30))),
        )
        val shortExport = load(
            window = today.minusDays(6) to today,
            today = today,
            withProgram = true,
            history = listOf(plannedTarget(today.minusDays(30))),
        )

        assertEquals(
            "a one-week export must still show the target written by the last session",
            "→ 102.5×5 @8",
            shortExport.data.programContext?.nextSession?.slots?.single()?.targetDisplay
        )
        assertEquals(
            "the next-session history must not move with the export window",
            longExport.historyWindows,
            shortExport.historyWindows
        )
        assertFalse(
            "the next-session history must not be the export window itself",
            shortExport.historyWindows.contains(shortExport.reportWindow)
        )
    }
}
