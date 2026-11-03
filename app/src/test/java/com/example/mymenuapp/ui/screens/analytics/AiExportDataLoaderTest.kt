package com.example.mymenuapp.ui.screens.analytics

import com.example.mymenuapp.data.local.ExerciseAggregate
import com.example.mymenuapp.data.local.ProgramDao
import com.example.mymenuapp.data.local.WorkoutAggregate
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.ExerciseSlot
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.data.models.WorkoutDayTemplate
import com.example.mymenuapp.data.repository.AnalyticsRepository
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.LoggingRepository
import com.example.mymenuapp.data.repository.MuscleGroupTargetRepository
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.domain.RotationSession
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
import java.time.DayOfWeek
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
        val frequencyWindow: Pair<LocalDate, LocalDate>,
        /** Times the loader read the aggregated log; the plan lookup must not add a second. */
        val aggregateCalls: Int,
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
        workoutDates: List<LocalDate>? = null,
        sessions: List<RotationSession> = emptyList(),
        aggregatesOverride: List<WorkoutAggregate>? = null,
    ): Loaded {
        var result: Loaded? = null
        runTest {
        val reportWindows = mutableListOf<Pair<LocalDate, LocalDate>>()
        val trendWindows = mutableListOf<Pair<LocalDate, LocalDate>>()
        val frequencyWindows = mutableListOf<Pair<LocalDate, LocalDate>>()

        coEvery { analyticsRepository.getCompletedWorkoutsAggregated(any(), any()) } answers {
            val from = firstArg<LocalDate>()
            val to = secondArg<LocalDate>()
            reportWindows += from to to
            aggregatesOverride
                ?: workoutDates?.filter { !it.isBefore(from) && !it.isAfter(to) }?.map { aggregate(it) }
                ?: listOf(aggregate(to))
        }
        // The DAO answers with the newest completed session for the day, whatever its date.
        val lastPlanned = history.maxByOrNull { it.workout.scheduledDate }?.exercises.orEmpty()
        coEvery { loggingRepository.getLastCompletedExercisesForDay(any()) } returns
                lastPlanned.map { it.exercise }
        coEvery { analyticsRepository.getCompletedWorkoutDatesInRange(any(), any()) } answers {
            frequencyWindows += firstArg<LocalDate>() to secondArg<LocalDate>()
            emptyList()
        }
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
            every { analyticsRepository.getCompletedSessionDays(program.id, any()) } answers {
                val since = secondArg<LocalDate>()
                flowOf(sessions.filter { !it.date.isBefore(since) })
            }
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
        )

        result = Loaded(
            data,
            reportWindows.first(),
            trendWindows.single(),
            frequencyWindows.single(),
            reportWindows.size,
        )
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
            "→ 102.5 kg × 5 @ 8",
            shortExport.data.programContext?.nextSession?.slots?.single()?.targetDisplay
        )
        assertEquals(
            "the plan lookup is the day's newest session, not a second read of the whole log",
            1,
            shortExport.aggregateCalls
        )
        assertEquals(
            "a ninety-day export must not read the log twice either",
            1,
            longExport.aggregateCalls
        )
    }

    @Test
    fun `a plan older than the old lookback still supplies the next session target`() {
        val today = LocalDate.of(2026, 10, 28)
        val loaded = load(
            window = today.minusDays(6) to today,
            today = today,
            withProgram = true,
            history = listOf(plannedTarget(today.minusDays(200))),
        )

        // Today reads the newest completed plan for the day with no date bound
        // (LoggingRepository.getLastCompletedExercisesForDay); a 120-day export horizon dropped it
        // and the row fell back to "no target set".
        assertEquals(
            "a six-month break must not erase the target Today will serve",
            "→ 102.5 kg × 5 @ 8",
            loaded.data.programContext?.nextSession?.slots?.single()?.targetDisplay
        )
    }

    @Test
    fun `a window that starts on a Wednesday still fetches whole weeks for the frequency section`() {
        val window = LocalDate.of(2026, 10, 21) to LocalDate.of(2026, 10, 28) // Wednesday to Wednesday
        val loaded = load(window, today = window.second, withProgram = true)

        // TRAINING FREQUENCY pads a row per ISO week from Monday and counts seven days in each,
        // so a query starting on the Wednesday reported the first row's Mon/Tue as rest days.
        assertEquals(
            "the first week row must be fetched from its Monday",
            LocalDate.of(2026, 8, 31),
            loaded.frequencyWindow.first
        )
        assertEquals(DayOfWeek.MONDAY, loaded.frequencyWindow.first.dayOfWeek)
    }

    // R8:LOGIC-021
    @Test
    fun `a workout without a completed set does not count as a session`() {
        val date = LocalDate.of(2026, 10, 28)
        val base = aggregate(date)
        val withCompleted = base.copy(
            exercises = base.exercises.map { it.copy(sets = listOf(completedSet(plannedExerciseId = 10L))) }
        )
        val withoutCompleted = base.copy(
            workout = base.workout.copy(id = 2L),
            exercises = base.exercises.map {
                it.copy(
                    exercise = it.exercise.copy(id = 11L, workoutId = 2L),
                    sets = listOf(uncompletedSet(plannedExerciseId = 11L))
                )
            }
        )

        val loaded = load(
            window = date to date,
            today = date,
            aggregatesOverride = listOf(withCompleted, withoutCompleted),
        )

        assertEquals(1, loaded.data.availableExercises.single().sessionCount)
    }

    private fun completedSet(plannedExerciseId: Long) = SetInput(
        plannedExerciseId = plannedExerciseId,
        setNumber = 1,
        reps = 5,
        weight = 100.0,
        isCompleted = true,
        volume = 500.0,
        estimated1RM = 100.0
    )

    private fun uncompletedSet(plannedExerciseId: Long) = SetInput(
        plannedExerciseId = plannedExerciseId,
        setNumber = 1,
        reps = 5,
        weight = 100.0,
        isCompleted = false,
        volume = 0.0,
        estimated1RM = 0.0
    )

    @Test
    fun `a six-month export holds only the rotations inside the window`() {
        val window = LocalDate.of(2026, 4, 29) to LocalDate.of(2026, 10, 29)
        // One-day program with default rest: 7-day rotations; sessions every 8 days anchor each one.
        val sessions = generateSequence(LocalDate.of(2026, 5, 2)) { it.plusDays(8) }
            .takeWhile { !it.isAfter(window.second) }
            .map { RotationSession(it, 0) }.toList()
        // Three sessions in the first rotation, one in the second; all older than 120 days.
        val workoutDates = listOf(
            LocalDate.of(2026, 5, 2), LocalDate.of(2026, 5, 3),
            LocalDate.of(2026, 5, 4), LocalDate.of(2026, 5, 10),
        )
        val loaded = load(
            window, today = window.second, withProgram = true,
            workoutDates = workoutDates, sessions = sessions,
        )

        // Before the fix the session lookup stopped 120 days back, the May dates had no
        // rotation boundary, and every date became its own rolling row (4 here, 57 on the phone).
        assertEquals(2, loaded.data.weeklyVolume.size)
        assertTrue(loaded.data.weeklyVolume.values.all { it.label != null && it.windowDays == 7 })
        val first = LocalDate.of(2026, 5, 2).toEpochDay().toInt()
        val second = LocalDate.of(2026, 5, 10).toEpochDay().toInt()
        assertEquals(setOf(first, second), loaded.data.weeklyVolume.keys)
    }

    @Test
    fun `dates before the active program share rotation rows instead of one row each`() {
        val window = LocalDate.of(2026, 4, 29) to LocalDate.of(2026, 10, 29)
        // Boundaries exist only for the last three months (a session every 7 days from August).
        val sessions = generateSequence(LocalDate.of(2026, 8, 1)) { it.plusDays(7) }
            .takeWhile { !it.isAfter(window.second) }
            .map { RotationSession(it, 0) }.toList()
        // 60 distinct dates, three days apart, across the whole six months.
        val workoutDates = (0L until 60L).map { window.first.plusDays(it * 3) }
        val loaded = load(
            window, today = window.second, withProgram = true,
            workoutDates = workoutDates, sessions = sessions,
        )

        val rows = loaded.data.weeklyVolume.keys
        // 183 days of 7-day rotations: ceil(183/7) + 1. One row per date gave 31 rows before August alone.
        assertTrue("rows were ${rows.size}", rows.size <= 28)
        val august = LocalDate.of(2026, 8, 1).toEpochDay().toInt()
        val unanchored = rows.filter { it < august }
        assertTrue("unanchored rows were ${unanchored.size}", unanchored.size <= 14)
        // Consecutive rows in the unanchored part sit exactly one rotation apart.
        assertTrue(unanchored.sorted().zipWithNext().all { (a, b) -> b - a == 7 })
    }

    @Test
    fun `a grid row clipped by an anchored rotation pro-rates against its own days`() {
        val start = LocalDate.of(2026, 1, 5)
        val today = start.plusDays(20)
        // One-day program: 7-day rotations. The session on day 16 anchors a rotation that cuts
        // the second grid bucket off after day 15, so that row is two days and not seven.
        val sessions = listOf(RotationSession(start, 0), RotationSession(start.plusDays(16), 1))
        val loaded = load(
            start.plusDays(7) to today, today = today, withProgram = true,
            workoutDates = listOf(start.plusDays(9), start.plusDays(15), today),
            sessions = sessions,
        )

        val rows = loaded.data.weeklyVolume
        val whole = checkNotNull(rows[start.plusDays(7).toEpochDay().toInt()])
        val clipped = checkNotNull(rows[start.plusDays(14).toEpochDay().toInt()])
        val ongoing = checkNotNull(rows[start.plusDays(16).toEpochDay().toInt()])
        assertEquals(7, whole.windowDays)
        assertEquals(2, clipped.windowDays)
        assertEquals("Rotation Jan 19–Jan 20", clipped.label)
        assertEquals(7, ongoing.windowDays)
        assertTrue(ongoing.label!!.endsWith("in progress"))
    }

    // K3:DATA-11
    @Test
    fun `resolveNextSessionTarget keeps a DoubleProgression plan`() {
        val dpSlot = slot(targetWeight = 80.0).copy(
            progressionPreset = "DOUBLE_PROGRESSION",
            progressionStrategyJson = """{"type":"DoubleProgression","minReps":8,"maxReps":12,"targetRpe":8.0,"smallestIncrementKg":2.5}"""
        )
        val display = resolveNextSessionTarget(
            slot = dpSlot,
            planned = null,
            periodization = com.example.mymenuapp.ui.screens.training.log.ProgramPeriodization(
                programId = 1L,
                programName = program.name,
                blockType = com.example.mymenuapp.domain.BlockType.ACCUMULATION,
                weekInBlock = 1,
                currentWeek = 1,
                progressionScheme = String()
            ),
            jsonParser = Json { ignoreUnknownKeys = true }
        )

        assertEquals("Plan: 80 kg × 8–12 @ 8", display)
    }
}
