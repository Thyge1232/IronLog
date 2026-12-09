package com.example.mymenuapp.data.repository

import com.example.mymenuapp.data.local.AppDatabase
import com.example.mymenuapp.data.local.ExerciseDao
import com.example.mymenuapp.data.local.PlannedExerciseWithSets
import com.example.mymenuapp.data.local.ProgramDao
import com.example.mymenuapp.data.local.WorkoutDao
import com.example.mymenuapp.data.models.ExerciseSlot
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.data.models.WorkoutDayTemplate
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.domain.TimeSource
import androidx.room.withTransaction
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.every
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.slot
import io.mockk.unmockkStatic
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

class LoggingRepositoryTest {

    private val workoutDao = mockk<WorkoutDao>()
    private val programDao = mockk<ProgramDao>()
    private val exerciseDao = mockk<ExerciseDao>(relaxed = true)
    private val db = mockk<AppDatabase>(relaxed = true)
    private val json = Json { ignoreUnknownKeys = true }
    private val testDispatcher = kotlinx.coroutines.test.UnconfinedTestDispatcher()
    private val fixedTime = object : TimeSource {
        override fun elapsedRealtimeMs() = 0L
        override fun wallClockMs() = 1_700_000_000_000L
    }

    @Before
    fun stubRoomTransactions() {
        // db.withTransaction {} is a Room extension, not a virtual method: mocking `db` alone
        // does not intercept it and leaves the coroutine suspended. Replacing the extension
        // runs the block directly.
        mockkStatic("androidx.room.RoomDatabaseKt")
        coEvery { db.withTransaction<Any?>(any()) } coAnswers {
            // Extension function -> the receiver (db) is arg 0 on the JVM, the block is arg 1.
            secondArg<suspend () -> Any?>().invoke()
        }
    }

    @After
    fun unstubRoomTransactions() {
        unmockkStatic("androidx.room.RoomDatabaseKt")
    }

    private val repository = LoggingRepository(workoutDao, programDao, exerciseDao, db, json, testDispatcher, fixedTime)

    // The soft-delete filter reads the whole slot batch in one call (K3:PERF-01).
    init {
        coEvery { exerciseDao.getExercisesByIds(any<Set<Long>>()) } returns emptyList()
        coEvery { programDao.getProgramById(any()) } returns null
    }

    private fun day(id: Long, orderIndex: Int, programId: Long = 1L, isRestDay: Boolean = false) =
        WorkoutDayTemplate(
            id = id,
            programId = programId,
            name = "Day $orderIndex",
            orderIndex = orderIndex,
            isRestDay = isRestDay
        )

    private fun program(id: Long = 1L) = ProgramTemplate(id = id, name = "Test Program")

    private fun completedWorkout(dayId: Long) = PlannedWorkout(
        id = 99L,
        scheduledDate = LocalDate.of(2026, 1, 1),
        programId = 1L,
        dayId = dayId,
        dayType = null,
        isCompleted = true
    )

    @Test
    fun `no active program returns null`() = runTest {
        coEvery { programDao.getActiveProgram() } returns null

        assertNull(repository.getNextScheduledDayId())
    }

    @Test
    fun `an active program with no configured days returns null`() = runTest {
        coEvery { programDao.getActiveProgram() } returns program()
        coEvery { programDao.getDaysForProgramSync(1L) } returns emptyList()

        assertNull(repository.getNextScheduledDayId())
    }

    @Test
    fun `no completed workout yet returns the first day in the rotation`() = runTest {
        coEvery { programDao.getActiveProgram() } returns program()
        coEvery { programDao.getDaysForProgramSync(1L) } returns listOf(day(10L, 0), day(11L, 1), day(12L, 2))
        coEvery { workoutDao.getLastCompletedWorkoutForProgram(1L) } returns null

        assertEquals(10L, repository.getNextScheduledDayId())
    }

    @Test
    fun `the day after the last completed one is returned mid-rotation`() = runTest {
        coEvery { programDao.getActiveProgram() } returns program()
        coEvery { programDao.getDaysForProgramSync(1L) } returns listOf(day(10L, 0), day(11L, 1), day(12L, 2))
        coEvery { workoutDao.getLastCompletedWorkoutForProgram(1L) } returns completedWorkout(dayId = 10L)

        assertEquals(11L, repository.getNextScheduledDayId())
    }

    @Test
    fun `the rotation wraps back to the first day after the last one`() = runTest {
        coEvery { programDao.getActiveProgram() } returns program()
        coEvery { programDao.getDaysForProgramSync(1L) } returns listOf(day(10L, 0), day(11L, 1), day(12L, 2))
        coEvery { workoutDao.getLastCompletedWorkoutForProgram(1L) } returns completedWorkout(dayId = 12L)

        assertEquals(10L, repository.getNextScheduledDayId())
    }

    @Test
    fun `a last-completed day no longer present in the rotation also wraps to the first day`() = runTest {
        // The day may have been removed from the program's template since it was completed.
        coEvery { programDao.getActiveProgram() } returns program()
        coEvery { programDao.getDaysForProgramSync(1L) } returns listOf(day(10L, 0), day(11L, 1))
        coEvery { workoutDao.getLastCompletedWorkoutForProgram(1L) } returns completedWorkout(dayId = 999L)

        assertEquals(10L, repository.getNextScheduledDayId())
    }

    @Test
    fun `days are ordered by orderIndex rather than by insertion order`() = runTest {
        coEvery { programDao.getActiveProgram() } returns program()
        coEvery { programDao.getDaysForProgramSync(1L) } returns
            listOf(day(12L, 2), day(10L, 0), day(11L, 1))
        coEvery { workoutDao.getLastCompletedWorkoutForProgram(1L) } returns null

        assertEquals(10L, repository.getNextScheduledDayId())
    }

    @Test
    fun `the day after the last completed follows orderIndex when the list is unsorted`() = runTest {
        coEvery { programDao.getActiveProgram() } returns program()
        coEvery { programDao.getDaysForProgramSync(1L) } returns
            listOf(day(12L, 2), day(10L, 0), day(11L, 1))
        coEvery { workoutDao.getLastCompletedWorkoutForProgram(1L) } returns completedWorkout(dayId = 10L)

        assertEquals(11L, repository.getNextScheduledDayId())
    }

    @Test
    fun `a rest day between two training days is skipped`() = runTest {
        coEvery { programDao.getActiveProgram() } returns program()
        coEvery { programDao.getDaysForProgramSync(1L) } returns
            listOf(day(10L, 0), day(11L, 1, isRestDay = true), day(12L, 2))
        coEvery { workoutDao.getLastCompletedWorkoutForProgram(1L) } returns completedWorkout(dayId = 10L)

        assertEquals(12L, repository.getNextScheduledDayId())
    }

    @Test
    fun `the wrap skips a leading rest day`() = runTest {
        coEvery { programDao.getActiveProgram() } returns program()
        coEvery { programDao.getDaysForProgramSync(1L) } returns
            listOf(day(10L, 0, isRestDay = true), day(11L, 1), day(12L, 2))
        coEvery { workoutDao.getLastCompletedWorkoutForProgram(1L) } returns completedWorkout(dayId = 12L)

        assertEquals(11L, repository.getNextScheduledDayId())
    }

    @Test
    fun `a program of only rest days has no next day`() = runTest {
        coEvery { programDao.getActiveProgram() } returns program()
        coEvery { programDao.getDaysForProgramSync(1L) } returns
            listOf(day(10L, 0, isRestDay = true), day(11L, 1, isRestDay = true))

        assertNull(repository.getNextScheduledDayId())
    }

    // ── copyFullWorkout ─────────────────────────────────────────────

    private val sourceDate = LocalDate.of(2026, 1, 1)
    private val targetDate = LocalDate.of(2026, 1, 8)
    private val sourceWorkout = PlannedWorkout(
        id = 1L,
        scheduledDate = sourceDate,
        programId = 1L,
        dayId = 10L,
        dayType = null,
        isCompleted = true
    )

    private fun plannedExercise(
        targetReps: Int = 5,
        targetRpe: Float? = 8.0f,
        nextSessionTargetWeight: Double? = null,
        nextSessionTargetReps: Int? = null,
        nextSessionTargetRpe: Float? = null,
        progressionStrategyJson: String? = null,
        consecutiveFailures: Int = 0
    ) = PlannedExercise(
        id = 1L,
        exerciseId = 100L,
        workoutId = sourceWorkout.id,
        order = 1,
        targetSets = 3,
        targetReps = targetReps,
        targetRpe = targetRpe,
        nextSessionTargetWeight = nextSessionTargetWeight,
        nextSessionTargetReps = nextSessionTargetReps,
        nextSessionTargetRpe = nextSessionTargetRpe,
        progressionStrategyJson = progressionStrategyJson,
        consecutiveFailures = consecutiveFailures
    )

    private fun manualSet(setNumber: Int, weight: Double, reps: Int, rpe: Float?) = SetInput(
        plannedExerciseId = 1L,
        setNumber = setNumber,
        reps = reps,
        rpe = rpe,
        weight = weight,
        isCompleted = true,
        isAutoGenerated = false,
        volume = weight * reps,
        estimated1RM = 0.0
    )

    private fun stubHappyPathCopy(
        exercise: PlannedExercise,
        sets: List<SetInput>,
        newWorkoutId: Long = 500L
    ) {
        coEvery { workoutDao.getWorkoutByDate(sourceDate) } returns sourceWorkout
        coEvery { workoutDao.getExercisesWithSetsDirect(sourceWorkout.id) } returns
            listOf(PlannedExerciseWithSets(exercise, sets))
        coEvery { workoutDao.getWorkoutByDate(targetDate) } returns null
        coEvery { workoutDao.insertPlannedWorkout(any()) } returns newWorkoutId
    }

    // The copy nulls nextSessionTarget* but carried targetWeight over untouched, so a copied
    // session was judged against the SOURCE's prescription while its sets showed the source's
    // progression. Same two-numbers-for-one-thing divergence the import had, one function along.

    private suspend fun copiedExercise(
        exercise: PlannedExercise,
        sets: List<SetInput>
    ): PlannedExerciseWithSets {
        stubHappyPathCopy(exercise, sets)
        val captured = slot<List<PlannedExerciseWithSets>>()
        coEvery { workoutDao.copyWorkoutTransaction(any(), any(), capture(captured)) } just Runs

        repository.copyFullWorkout(sourceDate, targetDate)

        return captured.captured.single()
    }

    @Test
    fun `a copied session's anchor is the weight its sets were prefilled with`() = runTest {
        val strategyJson = json.encodeToString(
            ProgressionStrategy.serializer(),
            ProgressionStrategy.RpeAuto(backoffPercentage = 0.85f, backoffSetCount = 2)
        )
        val copied = copiedExercise(
            // 130 is a stale anchor from the source session; the copy must not inherit it.
            plannedExercise(
                nextSessionTargetWeight = 105.0, nextSessionTargetReps = 6,
                nextSessionTargetRpe = 7.5f, progressionStrategyJson = strategyJson
            ).copy(targetWeight = 130.0),
            listOf(manualSet(setNumber = 1, weight = 100.0, reps = 5, rpe = 9f))
        )

        assertEquals(105.0, copied.sets.first().weight, 0.001)
        assertEquals(105.0, copied.exercise.targetWeight!!, 0.001)
    }

    // K3:DATA-10
    @Test
    fun `a copied session with a legacy strategy still copies one top set`() = runTest {
        val legacy = """{"targetRpe":7.5,"targetReps":6,"backoffPercentage":0.85,""" +
            """"backoffSetCount":2,"smallestIncrementKg":2.5}"""
        val copied = copiedExercise(
            plannedExercise(
                nextSessionTargetWeight = 105.0,
                nextSessionTargetReps = 6,
                nextSessionTargetRpe = 7.5f,
                progressionStrategyJson = legacy
            ),
            listOf(
                manualSet(setNumber = 1, weight = 100.0, reps = 5, rpe = 8f),
                manualSet(setNumber = 2, weight = 85.0, reps = 5, rpe = 8f)
            )
        )

        assertEquals(1, copied.sets.size)
        assertEquals(105.0, copied.sets.first().weight, 0.001)
    }

    @Test
    fun `without a strategy the sets are copied verbatim and the anchor follows them`() = runTest {
        // This branch never touches baseWeight — it repeats what was lifted. Deriving the anchor
        // from baseWeight instead of from the sets would put 105 against sets showing 110.
        val copied = copiedExercise(
            plannedExercise(nextSessionTargetWeight = 105.0, progressionStrategyJson = null)
                .copy(targetWeight = 130.0),
            listOf(manualSet(setNumber = 1, weight = 110.0, reps = 5, rpe = 8f))
        )

        assertEquals(110.0, copied.sets.first().weight, 0.001)
        assertEquals(110.0, copied.exercise.targetWeight!!, 0.001)
    }

    @Test
    fun `a copy of a session that was never performed carries no prescription at all`() = runTest {
        // Nothing logged and no next target leaves the sets at 0.0. Writing that through as a real
        // anchor would make underPrescribed true for every weight the lifter enters.
        val copied = copiedExercise(
            plannedExercise(nextSessionTargetWeight = null, progressionStrategyJson = null)
                .copy(targetWeight = 130.0),
            emptyList()
        )

        assertNull(copied.exercise.targetWeight)
    }

    @Test
    fun `copying from a date with no source workout throws`() = runTest {
        coEvery { workoutDao.getWorkoutByDate(sourceDate) } returns null

        try {
            repository.copyFullWorkout(sourceDate, targetDate)
            fail("Expected an IllegalStateException")
        } catch (e: IllegalStateException) {
            // expected
        }
    }

    @Test
    fun `an existing target workout without forceOverwrite returns a conflict and changes nothing`() = runTest {
        coEvery { workoutDao.getWorkoutByDate(sourceDate) } returns sourceWorkout
        coEvery { workoutDao.getExercisesWithSetsDirect(sourceWorkout.id) } returns emptyList()
        coEvery { workoutDao.getWorkoutByDate(targetDate) } returns
            PlannedWorkout(id = 77L, scheduledDate = targetDate, programId = 1L, dayId = 10L, dayType = null)
        coEvery { workoutDao.getExercisesForWorkoutDirect(77L) } returns listOf(plannedExercise())

        val result = repository.copyFullWorkout(sourceDate, targetDate, forceOverwrite = false)

        assertEquals(LoggingRepository.CopyWorkoutResult.Conflict(77L), result)
        coVerify(exactly = 0) { workoutDao.deleteWorkoutCascade(any()) }
        coVerify(exactly = 0) { workoutDao.insertPlannedWorkout(any()) }
    }

    @Test
    fun `forceOverwrite deletes the existing target workout before copying`() = runTest {
        coEvery { workoutDao.getWorkoutByDate(sourceDate) } returns sourceWorkout
        coEvery { workoutDao.getExercisesWithSetsDirect(sourceWorkout.id) } returns emptyList()
        coEvery { workoutDao.getWorkoutByDate(targetDate) } returns
            PlannedWorkout(id = 77L, scheduledDate = targetDate, programId = 1L, dayId = 10L, dayType = null)
        coEvery { workoutDao.getExercisesForWorkoutDirect(77L) } returns listOf(plannedExercise())
        coEvery { workoutDao.deleteWorkoutCascade(77L) } just Runs
        coEvery { workoutDao.insertPlannedWorkout(any()) } returns 500L
        coEvery { workoutDao.copyWorkoutTransaction(any(), any(), any()) } just Runs

        val result = repository.copyFullWorkout(sourceDate, targetDate, forceOverwrite = true)

        assertEquals(LoggingRepository.CopyWorkoutResult.Success(500L), result)
        coVerify { workoutDao.deleteWorkoutCascade(77L) }
    }

    @Test
    fun `a backoff-strategy exercise copies as a single set built from the plan, not the last logged values`() = runTest {
        val strategyJson = json.encodeToString(
            ProgressionStrategy.serializer(),
            ProgressionStrategy.RpeAuto(backoffPercentage = 0.85f, backoffSetCount = 2)
        )
        val exercise = plannedExercise(
            nextSessionTargetWeight = 105.0,
            nextSessionTargetReps = 6,
            nextSessionTargetRpe = 7.5f,
            progressionStrategyJson = strategyJson
        )
        // What was actually lifted last time — must NOT leak into the copy.
        val loggedSet = manualSet(setNumber = 1, weight = 100.0, reps = 5, rpe = 9.0f)
        stubHappyPathCopy(exercise, listOf(loggedSet))
        val captured = slot<List<PlannedExerciseWithSets>>()
        coEvery { workoutDao.copyWorkoutTransaction(any(), any(), capture(captured)) } just Runs

        repository.copyFullWorkout(sourceDate, targetDate)

        val preparedSets = captured.captured.single().sets
        assertEquals(1, preparedSets.size)
        assertEquals(105.0, preparedSets[0].weight, 0.0)
        assertEquals(6, preparedSets[0].reps)
        assertEquals(7.5f, preparedSets[0].rpe)
    }

    @Test
    fun `with no progression strategy, existing manual sets keep their own weight, reps, and RPE`() = runTest {
        // Regression guard for the bug documented in LoggingRepository's own comment:
        // this branch must NOT overwrite weight/reps/rpe with the plan's targets.
        val exercise = plannedExercise(progressionStrategyJson = null)
        val setA = manualSet(setNumber = 1, weight = 100.0, reps = 5, rpe = 8.0f)
        val setB = manualSet(setNumber = 2, weight = 95.0, reps = 5, rpe = 8.5f)
        stubHappyPathCopy(exercise, listOf(setA, setB))
        val captured = slot<List<PlannedExerciseWithSets>>()
        coEvery { workoutDao.copyWorkoutTransaction(any(), any(), capture(captured)) } just Runs

        repository.copyFullWorkout(sourceDate, targetDate)

        val preparedSets = captured.captured.single().sets
        assertEquals(2, preparedSets.size)
        assertEquals(100.0, preparedSets[0].weight, 0.0)
        assertEquals(8.0f, preparedSets[0].rpe)
        assertEquals(95.0, preparedSets[1].weight, 0.0)
        assertEquals(8.5f, preparedSets[1].rpe)
        assertFalse(preparedSets[0].isCompleted) // reset for the new session
    }

    @Test
    fun `a non-positive nextSessionTargetReps falls back to the exercise's own target reps`() = runTest {
        val exercise = plannedExercise(
            targetReps = 8,
            nextSessionTargetReps = 0, // invalid sentinel, must not be used as-is
            progressionStrategyJson = null
        )
        stubHappyPathCopy(exercise, emptyList())
        val captured = slot<List<PlannedExerciseWithSets>>()
        coEvery { workoutDao.copyWorkoutTransaction(any(), any(), capture(captured)) } just Runs

        repository.copyFullWorkout(sourceDate, targetDate)

        val preparedSets = captured.captured.single().sets
        assertEquals(3, preparedSets.size) // no manual sets to copy -> blank-slate default of 3
        assertEquals(8, preparedSets[0].reps)
    }

    // ── Import: the anchor and the prefilled sets must be the same number ──────────
    // targetWeight is never rendered; the sets are what the lifter sees. A disagreement
    // makes the session score underPrescribed.

    private val importDate = LocalDate.of(2026, 3, 2)
    private val templateDayId = 7L

    private fun templateSlot(
        cellWeight: Double?,
        targetSets: Int = 1,
        targetReps: Int = 8,
        targetRpe: Float = 8.0f,
        strategyJson: String? = null,
        progressionPreset: String? = null
    ) = ExerciseSlot(
        id = 500L,
        workoutDayId = templateDayId,
        exerciseId = 100L, // matches plannedExercise()'s exerciseId, so history resolves
        orderIndex = 0,
        targetSets = targetSets,
        targetReps = targetReps,
        targetWeight = cellWeight,
        targetRpe = targetRpe,
        progressionStrategyJson = strategyJson,
        progressionPreset = progressionPreset
    )

    private suspend fun importSlot(
        template: ExerciseSlot,
        volumeMultiplier: Float = 1.0f,
        lastExercise: PlannedExercise? = null,
        lastSets: List<SetInput> = emptyList(),
        program: ProgramTemplate? = null
    ): Pair<PlannedExercise, List<SetInput>> {
        coEvery { programDao.getWorkoutDayWithSlotsSync(templateDayId) } returns
            ProgramDao.WorkoutDayWithSlots(day(templateDayId, 0), listOf(template))
        coEvery { programDao.getProgramById(any()) } returns program
        coEvery { workoutDao.getLastCompletedWorkoutByDayId(templateDayId) } returns
            lastExercise?.let { completedWorkout(templateDayId) }
        coEvery { workoutDao.getExercisesForWorkoutDirect(any()) } returns listOfNotNull(lastExercise)
        coEvery { workoutDao.getSetsForPlannedExercises(any()) } returns lastSets
        coEvery { workoutDao.getWorkoutByDate(importDate) } returns null
        coEvery { workoutDao.insertPlannedWorkout(any()) } returns 1000L

        val insertedExercises = slot<List<PlannedExercise>>()
        coEvery { workoutDao.insertExercises(capture(insertedExercises)) } returns listOf(2000L)
        val insertedSets = slot<List<SetInput>>()
        coEvery { workoutDao.insertSets(capture(insertedSets)) } returns listOf(3000L)

        repository.createSessionFromTemplate(
            templateDayId, importDate, volumeMultiplier = volumeMultiplier
        )

        return insertedExercises.captured.single() to insertedSets.captured
    }

    private suspend fun importSession(
        cellWeight: Double?,
        lastExercise: PlannedExercise? = null,
        lastSets: List<SetInput> = emptyList()
    ) = importSlot(templateSlot(cellWeight), lastExercise = lastExercise, lastSets = lastSets)

    @Test
    fun `the Kg cell outranks the carried-forward target`() = runTest {
        // The lifter went into the builder and said 105 for next time. Progression had decided
        // 107.5. Typing a number in the cell has to mean that number, or the cell means nothing
        // for any exercise that has ever been trained.
        val (exercise, sets) = importSession(
            cellWeight = 105.0,
            lastExercise = plannedExercise(nextSessionTargetWeight = 107.5)
        )

        assertEquals(105.0, sets.first().weight, 0.001)
        assertEquals(105.0, exercise.targetWeight!!, 0.001)
    }

    @Test
    fun `an empty cell lets the carried-forward target through`() = runTest {
        // Overriding is opt-in: a blank cell is not an instruction to lift nothing, so
        // progression keeps running on its own for every slot the lifter has not touched.
        val (exercise, sets) = importSession(
            cellWeight = null,
            lastExercise = plannedExercise(nextSessionTargetWeight = 110.0)
        )

        assertEquals(110.0, sets.first().weight, 0.001)
        assertEquals(110.0, exercise.targetWeight!!, 0.001)
    }

    @Test
    fun `the previous session's next target reps prescribe the new session's sets`() = runTest {
        // ProgressionEngine wrote a rep target for this lift last time; the new session must
        // start from it instead of re-reading the template's original rep count.
        // 10 is the last row's own target and 8 is the slot's: only the stored next target can pass.
        val (_, sets) = importSlot(
            templateSlot(cellWeight = 100.0, targetSets = 2, targetReps = 8),
            lastExercise = plannedExercise(targetReps = 10, nextSessionTargetReps = 6)
        )

        assertEquals(listOf(6, 6), sets.map { it.reps })
    }

    @Test
    fun `a non-positive next target reps falls back to the slot's target reps`() = runTest {
        // The last row's own target (10) differs from the slot's 8, so a fallback to the row fails.
        val (_, sets) = importSlot(
            templateSlot(cellWeight = 100.0, targetSets = 2, targetReps = 8),
            lastExercise = plannedExercise(targetReps = 10, nextSessionTargetReps = 0)
        )

        assertEquals(listOf(8, 8), sets.map { it.reps })
    }

    @Test
    fun `the previous session's next target RPE prescribes the new session's sets`() = runTest {
        // Owner #76 / #143: for non-BLOCK_DEFAULT presets, explicit next-session RPE still wins.
        val (_, sets) = importSlot(
            templateSlot(
                cellWeight = 100.0,
                targetSets = 2,
                targetReps = 8,
                targetRpe = 8.0f,
                progressionPreset = ProgressionPreset.CUSTOM.name
            ),
            lastExercise = plannedExercise(targetRpe = 9.5f, nextSessionTargetRpe = 7.5f)
        )

        assertEquals(listOf(7.5f, 7.5f), sets.map { it.rpe })
    }

    @Test
    fun `a non-positive next target RPE falls back to the block's RPE on the slot`() = runTest {
        // #2a: a synced slot carries the block's baseRpe, and that is the prefill when no
        // explicit next-session RPE exists.
        val (_, sets) = importSlot(
            templateSlot(cellWeight = 100.0, targetSets = 2, targetReps = 6, targetRpe = 7.0f),
            lastExercise = plannedExercise(targetRpe = 9.5f, nextSessionTargetRpe = 0f)
        )

        assertEquals(listOf(7.0f, 7.0f), sets.map { it.rpe })
    }

    @Test
    fun `BLOCK_DEFAULT ignores last week's nextSessionTargetRpe and uses active periodization baseRpe`() = runTest {
        val accWeek1Rpe = BlockType.ACCUMULATION.weekConfig(1).baseRpe
        val program = ProgramTemplate(
            id = 1L,
            name = "PPL",
            blockType = BlockType.ACCUMULATION.name,
            weekInBlock = 1
        )
        val (exercise, sets) = importSlot(
            templateSlot(
                cellWeight = 100.0,
                targetSets = 2,
                targetReps = 8,
                targetRpe = 8.0f,
                progressionPreset = ProgressionPreset.BLOCK_DEFAULT.name
            ),
            lastExercise = plannedExercise(targetRpe = 8.5f, nextSessionTargetRpe = 8.5f),
            program = program
        )

        assertEquals(accWeek1Rpe, exercise.targetRpe!!, 0.001f)
        assertEquals(listOf(accWeek1Rpe, accWeek1Rpe), sets.map { it.rpe })
    }

    @Test
    fun `BLOCK_DEFAULT without history uses active periodization baseRpe over stale slot targetRpe`() = runTest {
        val deloadRpe = BlockType.DELOAD.weekConfig(1).baseRpe
        val program = ProgramTemplate(
            id = 1L,
            name = "PPL",
            blockType = BlockType.DELOAD.name,
            weekInBlock = 1
        )
        val (exercise, sets) = importSlot(
            templateSlot(
                cellWeight = 100.0,
                targetSets = 2,
                targetReps = 8,
                targetRpe = 9.0f,
                progressionPreset = null
            ),
            lastExercise = null,
            program = program
        )

        assertEquals(deloadRpe, exercise.targetRpe!!, 0.001f)
        assertEquals(listOf(deloadRpe, deloadRpe), sets.map { it.rpe })
    }

    @Test
    fun `the anchor is the last top set when neither cell nor progression says anything`() = runTest {
        val (exercise, sets) = importSession(
            cellWeight = null,
            lastExercise = plannedExercise(nextSessionTargetWeight = null),
            lastSets = listOf(manualSet(setNumber = 1, weight = 100.0, reps = 8, rpe = 8.0f))
        )

        assertEquals(100.0, sets.first().weight, 0.001)
        assertEquals(100.0, exercise.targetWeight!!, 0.001)
    }

    @Test
    fun `the cell is the anchor for an exercise with no history`() = runTest {
        val (exercise, sets) = importSession(cellWeight = 105.0)

        assertEquals(105.0, sets.first().weight, 0.001)
        assertEquals(105.0, exercise.targetWeight!!, 0.001)
    }

    @Test
    fun `the failure streak is carried into the new session`() = runTest {
        // Without this the new row starts at 0, so the second failed session in a row never
        // reaches the streak ProgressionEngine needs to drop a step.
        val (exercise, _) = importSession(
            cellWeight = null,
            lastExercise = plannedExercise(
                nextSessionTargetWeight = 100.0,
                consecutiveFailures = 1
            )
        )

        assertEquals(1, exercise.consecutiveFailures)
    }

    @Test
    fun `a first session starts with no failure streak`() = runTest {
        val (exercise, _) = importSession(cellWeight = 105.0)

        assertEquals(0, exercise.consecutiveFailures)
    }

    @Test
    fun `no weight anywhere leaves the anchor unknown rather than a prescription of zero`() = runTest {
        val (exercise, sets) = importSession(cellWeight = null)

        assertEquals(0.0, sets.first().weight, 0.001)
        // 0.0 would be read as a real prescription by evaluateSession's underPrescribed guard.
        assertNull(exercise.targetWeight)
    }

    // ── Swapping one exercise for another ───────────────────────────────────────

    @Test
    fun `swapping an exercise drops the anchor that belonged to the old one`() = runTest {
        // The row keeps its id and its sets are rebuilt at 0.0, but exerciseId now points at a
        // different lift, so a carried prescription would be a weight for another exercise.
        val current = plannedExercise().copy(id = 11L, targetWeight = 137.5)
        coEvery { workoutDao.getPlannedExerciseById(11L) } returns current
        coEvery { workoutDao.deleteSetsByPlannedExercise(11L) } just Runs
        val updated = slot<PlannedExercise>()
        coEvery { workoutDao.updatePlannedExercise(capture(updated)) } just Runs
        coEvery { workoutDao.insertSets(any()) } returns listOf(1L, 2L, 3L)

        repository.swapExerciseInWorkout(plannedExerciseId = 11L, newExerciseId = 999L)

        assertEquals(999L, updated.captured.exerciseId)
        assertNull(updated.captured.targetWeight)
    }

    @Test
    fun `a swap keeps the slot's prescription and its progression strategy`() = runTest {
        // The lift changes; the program's 2 × 6 @ 9.5 and its strategy do not. Rebuilding the
        // row at 3 × 8 @ 8 (and a null strategy) silently rewrote the plan on a swap.
        val strategyJson = """{"strategy":"rpe"}"""
        val current = plannedExercise(
            targetReps = 6,
            targetRpe = 9.5f,
            progressionStrategyJson = strategyJson
        ).copy(id = 11L, targetSets = 2, targetWeight = 137.5)
        coEvery { workoutDao.getPlannedExerciseById(11L) } returns current
        coEvery { workoutDao.deleteSetsByPlannedExercise(11L) } just Runs
        val updated = slot<PlannedExercise>()
        coEvery { workoutDao.updatePlannedExercise(capture(updated)) } just Runs
        val inserted = slot<List<SetInput>>()
        coEvery { workoutDao.insertSets(capture(inserted)) } returns listOf(1L, 2L)

        repository.swapExerciseInWorkout(plannedExerciseId = 11L, newExerciseId = 999L)

        assertEquals(strategyJson, updated.captured.progressionStrategyJson)
        assertEquals(2, updated.captured.targetSets)
        assertEquals(6, updated.captured.targetReps)
        assertEquals(9.5f, updated.captured.targetRpe)
        // The old lift's weight belongs to the old lift, e.g. a barbell load on a new dumbbell lift.
        assertNull(updated.captured.targetWeight)
        assertEquals(listOf(0.0, 0.0), inserted.captured.map { it.weight })
        assertEquals(listOf(6, 6), inserted.captured.map { it.reps })
        assertEquals(listOf(9.5f, 9.5f), inserted.captured.map { it.rpe })
        assertEquals(2, inserted.captured.size)
    }

    @Test
    fun `a swap after a logged set keeps the logged set and adds the new lift as a new row`() = runTest {
        val current = plannedExercise().copy(id = 11L, order = 2, targetSets = 3)
        val logged = manualSet(1, 100.0, 5, 8f).copy(id = 501L, plannedExerciseId = 11L)
        val unlogged = logged.copy(id = 502L, setNumber = 2, isCompleted = false)
        coEvery { workoutDao.getPlannedExerciseById(11L) } returns current
        coEvery { workoutDao.getSetsForExerciseDirect(11L) } returns listOf(logged, unlogged)
        coEvery { workoutDao.deleteSetById(any()) } just Runs
        val updated = slot<PlannedExercise>()
        coEvery { workoutDao.updatePlannedExercise(capture(updated)) } just Runs
        val later = plannedExercise().copy(id = 12L, order = 3)
        coEvery { workoutDao.getExercisesForWorkoutDirect(current.workoutId) } returns
            listOf(current, later)
        coEvery { workoutDao.updateExerciseOrder(any(), any()) } just Runs
        val inserted = slot<PlannedExercise>()
        coEvery { workoutDao.insertExercise(capture(inserted)) } returns 77L
        coEvery { workoutDao.insertSets(any()) } returns listOf(1L, 2L, 3L)

        val result = repository.swapKeepingLogged(11L, 999L)

        assertEquals(77L, result.newPlannedExerciseId)
        assertEquals(listOf(unlogged), result.removedSets)
        assertEquals(999L, inserted.captured.exerciseId)
        assertEquals(3, inserted.captured.order)
        assertEquals(1, updated.captured.targetSets)
        coVerify { workoutDao.deleteSetById(502L) }
        coVerify(exactly = 0) { workoutDao.deleteSetById(501L) }
        coVerify { workoutDao.updateExerciseOrder(12L, 4) }
        coVerify(exactly = 0) { workoutDao.deleteSetsByPlannedExercise(11L) }
    }

    @Test
    fun `undoing a kept-logged swap drops the new row and restores the unlogged sets`() = runTest {
        val removed = manualSet(2, 100.0, 5, 8f).copy(id = 502L, isCompleted = false)
        coEvery { workoutDao.deleteSetsByPlannedExercise(77L) } just Runs
        coEvery { workoutDao.deletePlannedExercise(77L) } just Runs
        coEvery { workoutDao.insertSetRaw(any()) } returns 502L
        coEvery { workoutDao.getPlannedExerciseById(11L) } returns plannedExercise().copy(id = 11L)
        coEvery { workoutDao.getPlannedExerciseById(77L) } returns plannedExercise().copy(id = 77L, order = 3)
        coEvery { workoutDao.getExercisesForWorkoutDirect(any()) } returns
            listOf(plannedExercise().copy(id = 12L, order = 4))
        coEvery { workoutDao.updateExerciseOrder(any(), any()) } just Runs
        coEvery { workoutDao.updatePlannedExercise(any()) } just Runs

        repository.undoSwapKeepingLogged(11L, 77L, listOf(removed), 3)

        coVerify { workoutDao.deletePlannedExercise(77L) }
        coVerify { workoutDao.insertSetRaw(removed) }
        coVerify { workoutDao.updatePlannedExercise(match { it.targetSets == 3 }) }
        coVerify { workoutDao.updateExerciseOrder(12L, 3) }
    }

    @Test
    fun `a swap with nothing logged is the in-place swap`() = runTest {
        val current = plannedExercise().copy(id = 11L)
        coEvery { workoutDao.getPlannedExerciseById(11L) } returns current
        coEvery { workoutDao.getSetsForExerciseDirect(11L) } returns
            listOf(manualSet(1, 0.0, 5, 8f).copy(isCompleted = false))
        coEvery { workoutDao.deleteSetsByPlannedExercise(11L) } just Runs
        coEvery { workoutDao.updatePlannedExercise(any()) } just Runs
        coEvery { workoutDao.insertSets(any()) } returns listOf(1L, 2L, 3L)

        val result = repository.swapKeepingLogged(11L, 999L)

        assertNull(result.newPlannedExerciseId)
        assertEquals(listOf(1L, 2L, 3L), result.setIds)
    }

    @Test
    fun `a swap that finds no row changes nothing`() = runTest {
        coEvery { workoutDao.getPlannedExerciseById(11L) } returns null

        assertEquals(emptyList<Long>(), repository.swapExerciseInWorkout(11L, 999L))

        coVerify(exactly = 0) { workoutDao.deleteSetsByPlannedExercise(any()) }
        coVerify(exactly = 0) { workoutDao.updatePlannedExercise(any()) }
    }

    // ── Importing onto a date that already has a session ────────────────────────
    // It hard-deletes the existing session's exercises (set_inputs CASCADE) and then the
    // session row; nothing in the data layer looks at isCompleted.

    private fun sessionOn(id: Long, completed: Boolean, dayType: String? = "Day 0") = PlannedWorkout(
        id = id,
        scheduledDate = importDate,
        programId = 1L,
        dayId = templateDayId,
        dayType = dayType,
        isCompleted = completed
    )

    private fun stubImportOnto(existing: PlannedWorkout?, cellWeight: Double? = 100.0) {
        coEvery { programDao.getWorkoutDayWithSlotsSync(templateDayId) } returns
            ProgramDao.WorkoutDayWithSlots(day(templateDayId, 0), listOf(templateSlot(cellWeight)))
        coEvery { workoutDao.getLastCompletedWorkoutByDayId(templateDayId) } returns null
        coEvery { workoutDao.getWorkoutByDate(importDate) } returns existing
        coEvery { workoutDao.insertPlannedWorkout(any()) } returns 1000L
        coEvery { workoutDao.insertExercises(any()) } returns listOf(2000L)
        coEvery { workoutDao.insertSets(any()) } returns listOf(3000L)
        coEvery { workoutDao.deleteExercisesByWorkoutId(any()) } just Runs
        coEvery { workoutDao.deleteWorkoutById(any()) } just Runs
        // The occupied date holds a real session (exercises), not just a weigh-in (R5:LOGIC-022).
        coEvery { workoutDao.getExercisesForWorkoutDirect(any()) } returns listOf(mockk<PlannedExercise>())
    }

    @Test
    fun `importing onto an occupied date reports a conflict and destroys nothing`() = runTest {
        stubImportOnto(sessionOn(id = 42L, completed = false))

        val result = repository.createSessionFromTemplate(templateDayId, importDate)

        assertEquals(LoggingRepository.CreateSessionResult.Conflict(42L), result)
        coVerify(exactly = 0) { workoutDao.deleteExercisesByWorkoutId(any()) }
        coVerify(exactly = 0) { workoutDao.deleteWorkoutById(any()) }
        coVerify(exactly = 0) { workoutDao.insertPlannedWorkout(any()) }
    }

    @Test
    fun `forceOverwrite removes the existing session before writing the new one`() = runTest {
        stubImportOnto(sessionOn(id = 42L, completed = false))

        val result =
            repository.createSessionFromTemplate(templateDayId, importDate, forceOverwrite = true)

        assertEquals(LoggingRepository.CreateSessionResult.Success(1000L), result)
        // Order matters: inserting first would put the new session on a date that still holds the
        // old one, and getWorkoutByDate returns a single row.
        coVerifyOrder {
            workoutDao.deleteExercisesByWorkoutId(42L)
            workoutDao.deleteWorkoutById(42L)
            workoutDao.insertPlannedWorkout(any())
        }
    }

    @Test
    fun `forceOverwrite erases a COMPLETED session and seeds the replacement from it`() = runTest {
        // The completed session is deleted anyway, and it is also what the replacement is
        // seeded from: redoing a session starts from the progressed weight. Stubbing the two
        // consistently is the point.
        val completed = sessionOn(id = 42L, completed = true)
        stubImportOnto(completed, cellWeight = null)
        coEvery { workoutDao.getLastCompletedWorkoutByDayId(templateDayId) } returns completed
        coEvery { workoutDao.getExercisesForWorkoutDirect(42L) } returns
            listOf(plannedExercise(nextSessionTargetWeight = 120.0))
        coEvery { workoutDao.getSetsForPlannedExercises(any()) } returns emptyList()
        val inserted = slot<List<PlannedExercise>>()
        coEvery { workoutDao.insertExercises(capture(inserted)) } returns listOf(2000L)

        repository.createSessionFromTemplate(templateDayId, importDate, forceOverwrite = true)

        coVerify(exactly = 1) { workoutDao.deleteWorkoutById(42L) }
        assertEquals(120.0, inserted.captured.single().targetWeight!!, 0.001)
    }

    @Test
    fun `an empty date needs no deletion at all`() = runTest {
        stubImportOnto(existing = null)

        repository.createSessionFromTemplate(templateDayId, importDate, forceOverwrite = true)

        coVerify(exactly = 0) { workoutDao.deleteWorkoutById(any()) }
    }

    // ── createSessionFromTemplate: set generation ────────────────────────────────

    @Test
    fun `every imported set repeats the slot's weight, reps and RPE`() = runTest {
        val (_, sets) = importSlot(
            templateSlot(cellWeight = 100.0, targetSets = 3, targetReps = 6, targetRpe = 7.5f)
        )

        assertEquals(3, sets.size)
        assertEquals(listOf(1, 2, 3), sets.map { it.setNumber })
        sets.forEach {
            assertEquals(100.0, it.weight, 0.001)
            assertEquals(6, it.reps)
            assertEquals(7.5f, it.rpe)
        }
    }

    @Test
    fun `the imported set's e1RM is estimated from the slot's RPE, not from an RPE-10 single`() = runTest {
        val (_, sets) = importSlot(
            templateSlot(cellWeight = 100.0, targetSets = 1, targetReps = 5, targetRpe = 8.0f)
        )

        // 100 kg x 5 at RPE 8 is 7 effective reps on Brzycki: 120.02 kg. Ignoring the RPE
        // treats the set as a 5-rep max and reads 112.5 instead.
        assertEquals(120.02, sets.single().estimated1RM, 0.01)
    }

    @Test
    fun `a slot with a back-off strategy imports one top set`() = runTest {
        val strategyJson = json.encodeToString(
            ProgressionStrategy.serializer(),
            ProgressionStrategy.RpeAuto(backoffPercentage = 0.85f, backoffSetCount = 2)
        )
        val (exercise, sets) = importSlot(
            templateSlot(cellWeight = 100.0, targetSets = 3, strategyJson = strategyJson)
        )

        assertEquals(1, sets.size)
        assertEquals(3, exercise.targetSets)
    }

    // K3:DATA-10
    @Test
    fun `a legacy slot strategy still imports one top set`() = runTest {
        val legacy = """{"targetRpe":8.0,"targetReps":8,"backoffPercentage":0.85,""" +
            """"backoffSetCount":2,"smallestIncrementKg":2.5}"""
        val (exercise, sets) = importSlot(
            templateSlot(cellWeight = 100.0, targetSets = 3, strategyJson = legacy)
        )

        assertEquals(1, sets.size)
        assertEquals(3, exercise.targetSets)
    }

    @Test
    fun `a slot without a strategy imports targetSets sets`() = runTest {
        val (_, sets) = importSlot(templateSlot(cellWeight = 100.0, targetSets = 4))

        assertEquals(4, sets.size)
    }

    @Test
    fun `the volume multiplier does not change the imported set count or weight`() = runTest {
        val (_, sets) = importSlot(
            templateSlot(cellWeight = 100.0, targetSets = 4),
            volumeMultiplier = 0.5f
        )

        assertEquals(4, sets.size)
        assertEquals(List(4) { 100.0 }, sets.map { it.weight })
    }

    @Test
    fun `completing a workout writes the survey and every target and slot update in one transaction`() = runTest {
        var inTransaction = false
        val writesOutside = mutableListOf<String>()
        coEvery { db.withTransaction<Any?>(any()) } coAnswers {
            inTransaction = true
            try {
                secondArg<suspend () -> Any?>().invoke()
            } finally {
                inTransaction = false
            }
        }
        coEvery {
            workoutDao.markWorkoutCompleteWithSurvey(
                42L, 7, 3, 6.5f, 82.4, 55L, "ACCUMULATION", 2, 1_000L
            )
        } coAnswers { if (!inTransaction) writesOutside += "survey" }
        coEvery {
            workoutDao.updateNextSessionTargets(1L, 105.0, 6, 7.5f, 1, any())
        } coAnswers { if (!inTransaction) writesOutside += "target 1" }
        coEvery {
            workoutDao.updateNextSessionTargets(2L, 90.0, 8, 8.0f, 0, any())
        } coAnswers { if (!inTransaction) writesOutside += "target 2" }
        coEvery { programDao.updateSlotWeightFromWorkout(11L, 105.0) } coAnswers { if (!inTransaction) writesOutside += "slot 11" }
        coEvery { programDao.updateSlotWeightFromWorkout(12L, null) } coAnswers { if (!inTransaction) writesOutside += "slot 12" }

        repository.completeWorkoutAndProgressTargets(
            workoutId = 42L,
            sleep = 7,
            stress = 3,
            fatigueRating = 6.5f,
            bodyweightKg = 82.4,
            targetUpdates = listOf(
                LoggingRepository.TargetUpdate(1L, 105.0, 6, 7.5f, 1),
                LoggingRepository.TargetUpdate(2L, 90.0, 8, 8.0f, 0)
            ),
            slotUpdates = listOf(
                LoggingRepository.SlotUpdate(11L, 105.0),
                LoggingRepository.SlotUpdate(12L, null)
            ),
            durationMinutes = 55L,
            blockType = "ACCUMULATION",
            weekInBlock = 2,
            sessionStartedAt = 1_000L
        )

        coVerify(exactly = 1) { db.withTransaction<Any?>(any()) }
        assertEquals(emptyList<String>(), writesOutside)
        coVerify(exactly = 1) {
            workoutDao.markWorkoutCompleteWithSurvey(
                42L, 7, 3, 6.5f, 82.4, 55L, "ACCUMULATION", 2, 1_000L
            )
        }
        coVerify(exactly = 1) { workoutDao.updateNextSessionTargets(1L, 105.0, 6, 7.5f, 1, any()) }
        coVerify(exactly = 1) { workoutDao.updateNextSessionTargets(2L, 90.0, 8, 8.0f, 0, any()) }
        coVerify(exactly = 1) { programDao.updateSlotWeightFromWorkout(11L, 105.0) }
        coVerify(exactly = 1) { programDao.updateSlotWeightFromWorkout(12L, null) }
    }

    @Test
    fun `a zero next target weight is written as null, not as a prescription of zero`() = runTest {
        coEvery {
            workoutDao.markWorkoutCompleteWithSurvey(
                any(), any(), any(), any(), any(), any(), any(), any(), any()
            )
        } just Runs
        coEvery { workoutDao.updateNextSessionTargets(any(), any(), any(), any(), any(), any()) } just Runs

        repository.completeWorkoutAndProgressTargets(
            workoutId = 42L,
            sleep = null,
            stress = null,
            fatigueRating = null,
            targetUpdates = listOf(LoggingRepository.TargetUpdate(1L, 0.0, 8, 8.0f, 0))
        )

        coVerify(exactly = 1) { workoutDao.updateNextSessionTargets(1L, null, 8, 8.0f, 0, any()) }
    }

    // K3:DATA-18
    @Test
    fun `a blank session reads and inserts in one transaction`() = runTest {
        coEvery { workoutDao.getWorkoutByDate(importDate) } returns null
        coEvery { programDao.getActiveProgram() } returns program()
        coEvery { workoutDao.insertPlannedWorkout(any()) } returns 500L

        val id = repository.createBlankSession(importDate)

        assertEquals(500L, id)
        coVerify(exactly = 1) { db.withTransaction<Any?>(any()) }
    }

    // K3:PERF-01
    @Test
    fun `importing a two-slot day batches reads and writes once each`() = runTest {
        val first = templateSlot(cellWeight = 100.0)
        val second = templateSlot(cellWeight = 90.0).copy(
            id = 501L, exerciseId = 101L, orderIndex = 1
        )
        coEvery { programDao.getWorkoutDayWithSlotsSync(templateDayId) } returns
            ProgramDao.WorkoutDayWithSlots(day(templateDayId, 0), listOf(first, second))
        coEvery { workoutDao.getLastCompletedWorkoutByDayId(templateDayId) } returns
            completedWorkout(templateDayId)
        coEvery { workoutDao.getExercisesForWorkoutDirect(any()) } returns
            listOf(
                plannedExercise().copy(id = 1L, exerciseId = 100L),
                plannedExercise().copy(id = 2L, exerciseId = 101L)
            )
        coEvery { workoutDao.getSetsForPlannedExercises(any()) } returns emptyList()
        coEvery { workoutDao.getWorkoutByDate(importDate) } returns null
        coEvery { workoutDao.insertPlannedWorkout(any()) } returns 1000L
        coEvery { workoutDao.insertExercises(any()) } returns listOf(2000L, 2001L)
        coEvery { workoutDao.insertSets(any()) } returns emptyList()

        repository.createSessionFromTemplate(templateDayId, importDate)

        coVerify(exactly = 1) { exerciseDao.getExercisesByIds(any<Set<Long>>()) }
        coVerify(exactly = 0) { workoutDao.getSetsForExerciseDirect(any()) }
        coVerify(exactly = 0) { workoutDao.insertExercise(any()) }
        coVerify(exactly = 1) { workoutDao.insertExercises(any()) }
        coVerify(exactly = 1) { workoutDao.insertSets(any()) }
    }

    @Test
    fun `createSessionFromScratch associates new session with active program`() = runTest {
        val date = LocalDate.of(2026, 11, 2)
        val activeProg = mockk<com.example.mymenuapp.data.models.ProgramTemplate>()
        every { activeProg.id } returns 42L
        coEvery { workoutDao.getWorkoutByDate(date) } returns null
        coEvery { programDao.getActiveProgram() } returns activeProg
        val insertedWorkout = slot<PlannedWorkout>()
        coEvery { workoutDao.insertPlannedWorkout(capture(insertedWorkout)) } returns 101L

        repository.createSessionFromScratch(date, emptyList())

        assertEquals(42L, insertedWorkout.captured.programId)
    }

    @Test
    fun `an occupied non-rest session with no active exercises is not treated as weighInOnly`() = runTest {
        val existing = sessionOn(id = 42L, completed = false, dayType = "Push")
        stubImportOnto(existing)
        coEvery { workoutDao.getExercisesForWorkoutDirect(42L) } returns emptyList()

        val result = repository.createSessionFromTemplate(templateDayId, importDate)

        assertEquals(LoggingRepository.CreateSessionResult.Conflict(42L), result)
        coVerify(exactly = 0) { workoutDao.deleteWorkoutById(any()) }
    }

    @Test
    fun `restoreInPlaceSwappedExercise restores prescription and original sets`() = runTest {
        val original = plannedExercise(
            targetReps = 10,
            targetRpe = 8.5f,
            nextSessionTargetWeight = 105.0
        ).copy(id = 50L, targetSets = 3, targetWeight = 100.0)
        val insertedSets = slot<List<SetInput>>()
        coEvery { workoutDao.deleteSetsByPlannedExercise(50L) } just Runs
        coEvery { workoutDao.updatePlannedExercise(original) } just Runs
        coEvery { workoutDao.insertSets(capture(insertedSets)) } returns listOf(101L, 102L, 103L)

        val setIds = repository.restoreInPlaceSwappedExercise(original)

        assertEquals(listOf(101L, 102L, 103L), setIds)
        coVerify(exactly = 1) { workoutDao.updatePlannedExercise(original) }
        assertEquals(3, insertedSets.captured.size)
        assertEquals(listOf(1, 2, 3), insertedSets.captured.map { it.setNumber })
        assertEquals(10, insertedSets.captured.first().reps)
        assertEquals(8.5f, insertedSets.captured.first().rpe)
    }

    @Test
    fun `createSessionFromTemplate returns TemplateNotFound when template day is missing`() = runTest {
        coEvery { programDao.getWorkoutDayWithSlotsSync(templateDayId) } returns null

        val result = repository.createSessionFromTemplate(templateDayId, importDate)

        assertEquals(LoggingRepository.CreateSessionResult.TemplateNotFound, result)
        coVerify(exactly = 0) { workoutDao.insertPlannedWorkout(any()) }
    }

    @Test
    fun `restoreInPlaceSwappedExercise atomically restores persisted sets and filters negative temp ids`() = runTest {
        val original = plannedExercise(targetReps = 8, targetRpe = 8.0f).copy(id = 50L, targetSets = 3)
        val persistedSet = SetInput(
            id = 12L, plannedExerciseId = 999L, setNumber = 1,
            weight = 100.0, reps = 8, rpe = 8.0f, volume = 800.0, estimated1RM = 125.0,
            isCompleted = false, isAutoGenerated = false
        )
        val previewSet = persistedSet.copy(id = -5L, setNumber = 2, isAutoGenerated = true)
        val insertedSets = slot<List<SetInput>>()
        coEvery { workoutDao.deleteSetsByPlannedExercise(50L) } just Runs
        coEvery { workoutDao.updatePlannedExercise(original) } just Runs
        coEvery { workoutDao.insertSets(capture(insertedSets)) } returns listOf(12L)

        val setIds = repository.restoreInPlaceSwappedExercise(original, listOf(persistedSet, previewSet))

        assertEquals(listOf(12L), setIds)
        assertEquals(1, insertedSets.captured.size)
        assertEquals(12L, insertedSets.captured.single().id)
        assertEquals(50L, insertedSets.captured.single().plannedExerciseId)
        assertEquals(100.0, insertedSets.captured.single().weight, 0.0)
    }

    @Test
    fun `addSetToExerciseAndReturnId pins plannedExerciseId from parameter`() = runTest {
        val insertedSets = slot<List<SetInput>>()
        coEvery { workoutDao.insertSets(capture(insertedSets)) } returns listOf(77L)
        val template = SetInput(
            id = 99L, plannedExerciseId = 1L, setNumber = 2,
            weight = 80.0, reps = 10, rpe = 7.5f, volume = 800.0, estimated1RM = 106.0,
            isCompleted = false, isAutoGenerated = false
        )

        val newId = repository.addSetToExerciseAndReturnId(plannedExerciseId = 55L, templateSet = template)

        assertEquals(77L, newId)
        assertEquals(0L, insertedSets.captured.single().id)
        assertEquals(55L, insertedSets.captured.single().plannedExerciseId)
    }

    @Test
    fun `session stats carry each session's lift names once, in session order`() = runTest {
        coEvery { workoutDao.getSessionStats(listOf(1L)) } returns
            listOf(WorkoutDao.SessionStatsRow(workoutId = 1L, exerciseCount = 3, totalVolumeKg = 1200.0))
        coEvery { workoutDao.getSessionExerciseNames(listOf(1L)) } returns listOf(
            WorkoutDao.SessionExerciseNameRow(1L, "Bench Press"),
            WorkoutDao.SessionExerciseNameRow(1L, "Cable Row"),
            WorkoutDao.SessionExerciseNameRow(1L, "Bench Press")
        )

        val stats = repository.getSessionStats(listOf(1L)).getValue(1L)

        assertEquals(listOf("Bench Press", "Cable Row"), stats.exerciseNames)
        assertEquals(3, stats.exerciseCount)
    }

    // ── Sletning af et afsluttet pas ruller slottens mål tilbage (#128.1 / LOGIC-013) ──

    private fun slotOnDay(id: Long, exerciseId: Long, orderIndex: Int, weight: Double? = 110.0) =
        ExerciseSlot(
            id = id,
            workoutDayId = templateDayId,
            exerciseId = exerciseId,
            orderIndex = orderIndex,
            targetWeight = weight
        )

    @Test
    fun `deleting the latest completed session restores the previous session's target on the slot`() =
        runTest {
            val deleted = completedWorkout(templateDayId).copy(id = 99L)
            val prev = completedWorkout(templateDayId).copy(
                id = 90L, scheduledDate = LocalDate.of(2025, 12, 30)
            )
            coEvery { workoutDao.getWorkoutById(99L) } returns deleted
            coEvery { workoutDao.getLastCompletedWorkoutByDayId(templateDayId) } returnsMany
                listOf(deleted, prev)
            coEvery { workoutDao.deleteWorkoutCascade(99L) } just Runs
            coEvery { workoutDao.getExercisesForWorkoutDirect(99L) } returns listOf(
                plannedExercise(nextSessionTargetWeight = 115.0)
            )
            coEvery { workoutDao.getExercisesForWorkoutDirect(90L) } returns listOf(
                plannedExercise(nextSessionTargetWeight = 105.0, nextSessionTargetReps = 6)
            )
            coEvery { programDao.getSlotsForDay(templateDayId) } returns
                listOf(slotOnDay(500L, exerciseId = 100L, orderIndex = 0))
            coEvery { programDao.updateSlotWeightDirect(500L, 105.0) } just Runs
            coEvery { programDao.updateSlotRepsDirect(500L, 6) } just Runs

            repository.deleteWorkoutCascade(99L)

            coVerify(exactly = 1) { workoutDao.deleteWorkoutCascade(99L) }
            coVerify(exactly = 1) { programDao.updateSlotWeightDirect(500L, 105.0) }
            coVerify(exactly = 1) { programDao.updateSlotRepsDirect(500L, 6) }
        }

    @Test
    fun `deleting the only completed session clears the slot target`() = runTest {
        val deleted = completedWorkout(templateDayId).copy(id = 99L)
        coEvery { workoutDao.getWorkoutById(99L) } returns deleted
        coEvery { workoutDao.getLastCompletedWorkoutByDayId(templateDayId) } returnsMany
            listOf(deleted, null)
        coEvery { workoutDao.deleteWorkoutCascade(99L) } just Runs
        coEvery { workoutDao.getExercisesForWorkoutDirect(99L) } returns listOf(
            plannedExercise(nextSessionTargetWeight = 115.0)
        )
        coEvery { programDao.getSlotsForDay(templateDayId) } returns
            listOf(slotOnDay(500L, exerciseId = 100L, orderIndex = 0))
        coEvery { programDao.updateSlotWeightDirect(500L, null) } just Runs

        repository.deleteWorkoutCascade(99L)

        coVerify(exactly = 1) { programDao.updateSlotWeightDirect(500L, null) }
        coVerify(exactly = 0) { programDao.updateSlotRepsDirect(any(), any()) }
    }

    @Test
    fun `deleting a session that never advanced a slot keeps the program weight`() = runTest {
        val deleted = completedWorkout(templateDayId).copy(id = 99L)
        coEvery { workoutDao.getWorkoutById(99L) } returns deleted
        coEvery { workoutDao.getLastCompletedWorkoutByDayId(templateDayId) } returnsMany
            listOf(deleted, null)
        coEvery { workoutDao.deleteWorkoutCascade(99L) } just Runs
        // A plain slot has no progression strategy, so the finish wrote no next-session target.
        coEvery { workoutDao.getExercisesForWorkoutDirect(99L) } returns listOf(plannedExercise())
        coEvery { programDao.getSlotsForDay(templateDayId) } returns
            listOf(slotOnDay(500L, exerciseId = 100L, orderIndex = 0))

        repository.deleteWorkoutCascade(99L)

        coVerify(exactly = 1) { workoutDao.deleteWorkoutCascade(99L) }
        coVerify(exactly = 0) { programDao.updateSlotWeightDirect(any(), any()) }
        coVerify(exactly = 0) { programDao.updateSlotRepsDirect(any(), any()) }
    }

    @Test
    fun `deleting a session with duplicate exercises indexes before filtering advanced rows`() = runTest {
        val deleted = completedWorkout(templateDayId).copy(id = 99L)
        val prev = completedWorkout(templateDayId).copy(
            id = 90L, scheduledDate = LocalDate.of(2025, 12, 30)
        )
        coEvery { workoutDao.getWorkoutById(99L) } returns deleted
        coEvery { workoutDao.getLastCompletedWorkoutByDayId(templateDayId) } returnsMany
            listOf(deleted, prev)
        coEvery { workoutDao.deleteWorkoutCascade(99L) } just Runs
        // Slot 0 did NOT advance; slot 1 DID advance.
        coEvery { workoutDao.getExercisesForWorkoutDirect(99L) } returns listOf(
            plannedExercise(nextSessionTargetWeight = null).copy(id = 1L, exerciseId = 100L),
            plannedExercise(nextSessionTargetWeight = 85.0).copy(id = 2L, exerciseId = 100L)
        )
        coEvery { workoutDao.getExercisesForWorkoutDirect(90L) } returns listOf(
            plannedExercise(nextSessionTargetWeight = 120.0).copy(id = 10L, exerciseId = 100L),
            plannedExercise(nextSessionTargetWeight = 80.0).copy(id = 11L, exerciseId = 100L)
        )
        coEvery { programDao.getSlotsForDay(templateDayId) } returns listOf(
            slotOnDay(500L, exerciseId = 100L, orderIndex = 0, weight = 120.0),
            slotOnDay(501L, exerciseId = 100L, orderIndex = 1, weight = 85.0)
        )
        coEvery { programDao.updateSlotWeightDirect(501L, 80.0) } just Runs

        repository.deleteWorkoutCascade(99L)

        coVerify(exactly = 0) { programDao.updateSlotWeightDirect(500L, any()) }
        coVerify(exactly = 1) { programDao.updateSlotWeightDirect(501L, 80.0) }
    }

    @Test
    fun `deleting an older completed session leaves the slot alone`() = runTest {
        val deleted = completedWorkout(templateDayId).copy(id = 99L)
        val latest = completedWorkout(templateDayId).copy(id = 100L)
        coEvery { workoutDao.getWorkoutById(99L) } returns deleted
        coEvery { workoutDao.getLastCompletedWorkoutByDayId(templateDayId) } returns latest
        coEvery { workoutDao.deleteWorkoutCascade(99L) } just Runs

        repository.deleteWorkoutCascade(99L)

        coVerify(exactly = 1) { workoutDao.deleteWorkoutCascade(99L) }
        coVerify(exactly = 0) { programDao.getSlotsForDay(any()) }
        coVerify(exactly = 0) { programDao.updateSlotWeightDirect(any(), any()) }
    }
}
