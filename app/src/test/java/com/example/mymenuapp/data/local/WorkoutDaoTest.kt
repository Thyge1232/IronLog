package com.example.mymenuapp.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.SetInput
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class WorkoutDaoTest {

    private lateinit var db: AppDatabase
    private lateinit var dao: WorkoutDao

    private val importCutoff: LocalDate = LocalDate.of(2026, 4, 23)

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.workoutDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    private suspend fun workout(date: LocalDate): Long = dao.insertWorkout(
        PlannedWorkout(
            scheduledDate = date,
            programId = 1L,
            dayId = 1L,
            dayType = null,
            isCompleted = true
        )
    )

    private suspend fun openWorkout(date: LocalDate): Long = dao.insertWorkout(
        PlannedWorkout(
            scheduledDate = date,
            programId = 1L,
            dayId = 1L,
            dayType = null,
            isCompleted = false
        )
    )

    private suspend fun blockWorkout(date: LocalDate, isCompleted: Boolean): Long = dao.insertWorkout(
        PlannedWorkout(
            scheduledDate = date,
            programId = 1L,
            dayId = 1L,
            dayType = "PUSH",
            isCompleted = isCompleted,
            blockType = "ACCUMULATION"
        )
    )

    private suspend fun exercise(workoutId: Long, order: Int, isDeleted: Boolean = false): Long =
        dao.insertExercise(
            PlannedExercise(
                exerciseId = order.toLong(),
                workoutId = workoutId,
                order = order,
                targetSets = 3,
                targetReps = 8,
                isDeleted = isDeleted
            )
        )

    private suspend fun set(plannedExerciseId: Long, volume: Double, isCompleted: Boolean = true) {
        dao.insertSetRaw(
            SetInput(
                plannedExerciseId = plannedExerciseId,
                setNumber = 1,
                reps = 10,
                weight = volume / 10.0,
                isCompleted = isCompleted,
                volume = volume,
                estimated1RM = 0.0
            )
        )
    }

    private suspend fun prSet(
        plannedExerciseId: Long,
        reps: Int,
        weight: Double,
        estimated1RM: Double
    ) {
        dao.insertSetRaw(
            SetInput(
                plannedExerciseId = plannedExerciseId,
                setNumber = reps,
                reps = reps,
                weight = weight,
                isCompleted = true,
                volume = weight * reps,
                estimated1RM = estimated1RM
            )
        )
    }

    @Test
    fun `a fifteen-rep set cannot become the session PR`() = runTest {
        val workoutId = workout(LocalDate.of(2026, 10, 20))
        val bench = exercise(workoutId, order = 1)
        prSet(bench, reps = 1, weight = 130.0, estimated1RM = 130.0)
        prSet(bench, reps = 15, weight = 115.0, estimated1RM = 163.7)

        val pr = dao.getPersonalRecordsForExercises(listOf(1L), WorkoutDao.NO_WORKOUT, importCutoff).single()

        assertEquals(130.0, pr.personalRecord, 0.001)
    }

    @Test
    fun `a fifteen-rep set cannot become the block PR`() = runTest {
        val workoutId = dao.insertWorkout(
            PlannedWorkout(
                scheduledDate = LocalDate.of(2026, 10, 20),
                programId = 1L,
                dayId = 1L,
                dayType = "PUSH",
                isCompleted = true,
                blockType = "ACCUMULATION"
            )
        )
        val bench = exercise(workoutId, order = 1)
        prSet(bench, reps = 1, weight = 130.0, estimated1RM = 130.0)
        prSet(bench, reps = 15, weight = 115.0, estimated1RM = 163.7)

        val blockPr = dao.getBlockPRForExercise(1L, "ACCUMULATION")

        assertEquals(130.0, blockPr ?: 0.0, 0.001)
    }

    @Test
    fun `an unfinished workout cannot set a personal record`() = runTest {
        val finished = workout(LocalDate.of(2026, 10, 20))
        prSet(exercise(finished, order = 1), reps = 5, weight = 100.0, estimated1RM = 116.7)
        val open = openWorkout(LocalDate.of(2026, 10, 21))
        prSet(exercise(open, order = 1), reps = 3, weight = 140.0, estimated1RM = 154.0)

        val pr = dao.getPersonalRecordsForExercises(listOf(1L), WorkoutDao.NO_WORKOUT, importCutoff).single()

        assertEquals(116.7, pr.personalRecord, 0.001)
    }

    @Test
    fun `a workout before the import cutoff sets a record without a completed flag`() = runTest {
        val legacy = openWorkout(LocalDate.of(2026, 3, 10))
        prSet(exercise(legacy, order = 1), reps = 5, weight = 100.0, estimated1RM = 110.0)

        val pr = dao.getPersonalRecordsForExercises(listOf(1L), WorkoutDao.NO_WORKOUT, importCutoff).single()

        assertEquals(110.0, pr.personalRecord, 0.001)
    }

    @Test
    fun `only the excluded workout is kept out of the personal record`() = runTest {
        val earlier = workout(LocalDate.of(2026, 10, 20))
        prSet(exercise(earlier, order = 1), reps = 5, weight = 100.0, estimated1RM = 116.7)
        val current = workout(LocalDate.of(2026, 10, 21))
        prSet(exercise(current, order = 1), reps = 3, weight = 140.0, estimated1RM = 154.0)

        // Both reads are needed: the first pins that a higher PR exists in the data, so the second
        // can only hold while the query excludes the current workout instead of everything.
        val stored = dao.getPersonalRecordsForExercises(listOf(1L), WorkoutDao.NO_WORKOUT, importCutoff).single()
        val beforeCurrent = dao.getPersonalRecordsForExercises(listOf(1L), current, importCutoff).single()

        assertEquals(154.0, stored.personalRecord, 0.001)
        assertEquals(116.7, beforeCurrent.personalRecord, 0.001)
    }

    @Test
    fun `a workout with no completed sets still gets a row`() = runTest {
        val withExercises = workout(LocalDate.of(2026, 10, 20))
        set(exercise(withExercises, order = 1), volume = 900.0, isCompleted = false)
        val withoutExercises = workout(LocalDate.of(2026, 10, 21))

        val stats = dao.getSessionStats(listOf(withExercises, withoutExercises))
            .associateBy { it.workoutId }

        assertEquals(1, stats.getValue(withExercises).exerciseCount)
        assertEquals(0.0, stats.getValue(withExercises).totalVolumeKg, 0.0)
        assertEquals(0, stats.getValue(withoutExercises).exerciseCount)
        assertEquals(0.0, stats.getValue(withoutExercises).totalVolumeKg, 0.0)
    }

    @Test
    fun `two exercises count once each and only completed non-deleted sets add volume`() = runTest {
        val workoutId = workout(LocalDate.of(2026, 10, 20))
        val bench = exercise(workoutId, order = 1)
        val row = exercise(workoutId, order = 2)
        val removed = exercise(workoutId, order = 3, isDeleted = true)
        set(bench, volume = 400.0)
        set(bench, volume = 300.0)
        set(bench, volume = 999.0, isCompleted = false)
        set(row, volume = 500.0)
        set(removed, volume = 700.0)

        val stats = dao.getSessionStats(listOf(workoutId)).single()

        assertEquals(2, stats.exerciseCount)
        assertEquals(1200.0, stats.totalVolumeKg, 0.0)
    }

    @Test
    fun `undoing a preview set lets Room assign a positive primary key`() = runTest {
        val workoutId = workout(LocalDate.of(2026, 10, 20))
        val bench = exercise(workoutId, order = 1)
        set(bench, volume = 500.0)

        val restoredId = dao.insertSetAndRenumber(
            SetInput(
                id = -100_000_002L,
                plannedExerciseId = bench,
                setNumber = 2,
                reps = 5,
                weight = 85.0,
                isAutoGenerated = true,
                volume = 0.0,
                estimated1RM = 0.0
            )
        )

        val rows = dao.getSetsForExerciseDirect(bench)
        assertEquals(2, rows.size)
        assertEquals("a negative preview id must never become a stored PK", 2, rows.count { it.id > 0 })
        assertEquals(listOf(1, 2), rows.map { it.setNumber })
        assertEquals(restoredId, rows.maxOf { it.id })
    }

    @Test
    fun `an adjust target moves only unfinished hand-entered sets on the open day`() = runTest {
        val program = db.programDao().insertProgram(ProgramTemplate(name = "PPL", isActive = true))
        val open = dao.insertWorkout(
            PlannedWorkout(
                scheduledDate = LocalDate.of(2026, 10, 20),
                programId = program,
                dayId = 1L,
                dayType = null,
                isCompleted = false
            )
        )
        val bench = dao.insertExercise(
            PlannedExercise(
                exerciseId = 7L,
                workoutId = open,
                order = 0,
                targetSets = 3,
                targetReps = 5,
                targetWeight = 90.0,
                targetRpe = 7.0f
            )
        )
        dao.insertSets(
            listOf(
                SetInput(
                    plannedExerciseId = bench,
                    setNumber = 1,
                    reps = 5,
                    weight = 90.0,
                    rpe = 7.0f,
                    volume = 450.0,
                    estimated1RM = 0.0
                ),
                SetInput(
                    plannedExerciseId = bench,
                    setNumber = 2,
                    reps = 5,
                    weight = 85.0,
                    rpe = 7.0f,
                    volume = 425.0,
                    estimated1RM = 0.0,
                    isCompleted = true
                ),
                SetInput(
                    plannedExerciseId = bench,
                    setNumber = 3,
                    reps = 5,
                    weight = 60.0,
                    rpe = 7.0f,
                    volume = 300.0,
                    estimated1RM = 0.0,
                    isAutoGenerated = true
                )
            )
        )
        val otherDay = dao.insertWorkout(
            PlannedWorkout(
                scheduledDate = LocalDate.of(2026, 10, 21),
                programId = program,
                dayId = 2L,
                dayType = null,
                isCompleted = false
            )
        )
        val otherBench = dao.insertExercise(
            PlannedExercise(
                exerciseId = 7L,
                workoutId = otherDay,
                order = 0,
                targetSets = 3,
                targetReps = 5,
                targetWeight = 90.0,
                targetRpe = 7.0f
            )
        )
        dao.insertSets(
            listOf(
                SetInput(
                    plannedExerciseId = otherBench,
                    setNumber = 1,
                    reps = 5,
                    weight = 90.0,
                    volume = 450.0,
                    estimated1RM = 0.0
                )
            )
        )

        dao.updateOpenSetInputsForDay(
            exerciseId = 7L,
            dayId = 1L,
            weight = 100.0,
            reps = 6,
            rpe = 8.0f,
            now = 123L
        )

        val sets = dao.getSetsForExerciseDirect(bench).sortedBy { it.setNumber }
        assertEquals(100.0, sets[0].weight, 0.001)
        assertEquals(6, sets[0].reps)
        assertEquals(8.0f, sets[0].rpe)
        assertEquals(123L, sets[0].updatedAt)
        assertEquals(85.0, sets[1].weight, 0.001)
        assertEquals(60.0, sets[2].weight, 0.001)
        assertEquals(90.0, dao.getSetsForExerciseDirect(otherBench).single().weight, 0.001)
    }

    @Test
    fun `an adjust target keeps weight and rpe the patch does not set`() = runTest {
        val program = db.programDao().insertProgram(ProgramTemplate(name = "PPL", isActive = true))
        val open = dao.insertWorkout(
            PlannedWorkout(
                scheduledDate = LocalDate.of(2026, 10, 20),
                programId = program,
                dayId = 1L,
                dayType = null,
                isCompleted = false
            )
        )
        val bench = dao.insertExercise(
            PlannedExercise(
                exerciseId = 7L,
                workoutId = open,
                order = 0,
                targetSets = 3,
                targetReps = 5,
                targetWeight = 90.0,
                targetRpe = 7.0f
            )
        )
        dao.insertSets(
            listOf(
                SetInput(
                    plannedExerciseId = bench,
                    setNumber = 1,
                    reps = 5,
                    weight = 90.0,
                    rpe = 7.0f,
                    volume = 450.0,
                    estimated1RM = 0.0
                )
            )
        )

        dao.updateOpenSetInputsForDay(
            exerciseId = 7L,
            dayId = 1L,
            weight = null,
            reps = 6,
            rpe = null,
            now = 321L
        )

        val set = dao.getSetsForExerciseDirect(bench).single()
        assertEquals(90.0, set.weight, 0.001)
        assertEquals(6, set.reps)
        assertEquals(7.0f, set.rpe)
        assertEquals(321L, set.updatedAt)
    }

    @Test
    fun `an adjust target leaves sets of an inactive program and a deleted row alone`() = runTest {
        val active = db.programDao().insertProgram(ProgramTemplate(name = "PPL", isActive = true))
        val inactive = db.programDao().insertProgram(ProgramTemplate(name = "Old", isActive = false))
        val open = dao.insertWorkout(
            PlannedWorkout(
                scheduledDate = LocalDate.of(2026, 10, 20),
                programId = active,
                dayId = 1L,
                dayType = null,
                isCompleted = false
            )
        )
        val bench = dao.insertExercise(
            PlannedExercise(
                exerciseId = 7L,
                workoutId = open,
                order = 0,
                targetSets = 3,
                targetReps = 5,
                targetWeight = 90.0
            )
        )
        val deletedBench = dao.insertExercise(
            PlannedExercise(
                exerciseId = 7L,
                workoutId = open,
                order = 1,
                targetSets = 1,
                targetReps = 5,
                targetWeight = 80.0,
                isDeleted = true
            )
        )
        val oldOpen = dao.insertWorkout(
            PlannedWorkout(
                scheduledDate = LocalDate.of(2026, 10, 20),
                programId = inactive,
                dayId = 1L,
                dayType = null,
                isCompleted = false
            )
        )
        val oldBench = dao.insertExercise(
            PlannedExercise(
                exerciseId = 7L,
                workoutId = oldOpen,
                order = 0,
                targetSets = 3,
                targetReps = 5,
                targetWeight = 70.0
            )
        )
        dao.insertSets(
            listOf(bench, deletedBench, oldBench).map { plannedExerciseId ->
                SetInput(
                    plannedExerciseId = plannedExerciseId,
                    setNumber = 1,
                    reps = 5,
                    weight = 50.0,
                    volume = 250.0,
                    estimated1RM = 0.0
                )
            }
        )

        dao.updateOpenSetInputsForDay(
            exerciseId = 7L,
            dayId = 1L,
            weight = 100.0,
            reps = 6,
            rpe = 8.0f,
            now = 123L
        )

        assertEquals(100.0, dao.getSetsForExerciseDirect(bench).single().weight, 0.001)
        assertEquals(50.0, dao.getSetsForExerciseDirect(deletedBench).single().weight, 0.001)
        assertEquals(50.0, dao.getSetsForExerciseDirect(oldBench).single().weight, 0.001)
    }

    @Test
    fun `history reads no sets from an unfinished workout`() = runTest {
        val finishedDate = LocalDate.of(2026, 10, 20)
        val finished = workout(finishedDate)
        set(exercise(finished, order = 1), volume = 400.0)
        val sameDayOpen = openWorkout(finishedDate)
        set(exercise(sameDayOpen, order = 1), volume = 500.0)
        val latestOpen = openWorkout(LocalDate.of(2026, 10, 21))
        set(exercise(latestOpen, order = 1), volume = 900.0)

        val history = dao.getHistoryForExercises(listOf(1L), LocalDate.of(2026, 10, 22), importCutoff)

        assertEquals(listOf(400.0), history.map { it.setInput.volume })
    }

    @Test
    fun `history before the import cutoff needs no completed flag`() = runTest {
        val legacy = openWorkout(LocalDate.of(2026, 3, 10))
        set(exercise(legacy, order = 1), volume = 300.0)

        val history = dao.getHistoryForExercises(listOf(1L), LocalDate.of(2026, 10, 22), importCutoff)

        assertEquals(listOf(300.0), history.map { it.setInput.volume })
    }

    @Test
    fun `daily volume counts finished workouts and legacy history but no open ones`() = runTest {
        val finished = workout(LocalDate.of(2026, 10, 20))
        set(exercise(finished, order = 1), volume = 400.0)
        val open = openWorkout(LocalDate.of(2026, 10, 21))
        set(exercise(open, order = 1), volume = 900.0)
        val legacy = openWorkout(LocalDate.of(2026, 3, 10))
        set(exercise(legacy, order = 1), volume = 300.0)

        val days = dao.getDailyVolumeFlow(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), importCutoff)
            .first()

        assertEquals(listOf(LocalDate.of(2026, 3, 10), LocalDate.of(2026, 10, 20)), days.map { it.date })
        assertEquals(listOf(300.0, 400.0), days.map { it.totalVolume })
    }

    @Test
    fun `block records read no sets from an unfinished workout`() = runTest {
        val finished = blockWorkout(LocalDate.of(2026, 10, 20), isCompleted = true)
        prSet(exercise(finished, order = 1), reps = 5, weight = 100.0, estimated1RM = 116.7)
        val open = blockWorkout(LocalDate.of(2026, 10, 21), isCompleted = false)
        prSet(exercise(open, order = 1), reps = 3, weight = 140.0, estimated1RM = 154.0)

        val single = dao.getBlockPRForExercise(1L, "ACCUMULATION", legacyCutoff = importCutoff)
        val grouped = dao.getBlockPRsForExercises(
            listOf(1L),
            "ACCUMULATION",
            WorkoutDao.NO_WORKOUT,
            legacyCutoff = importCutoff
        ).single()

        assertEquals(116.7, single ?: 0.0, 0.001)
        assertEquals(116.7, grouped.blockBest1RM, 0.001)
    }

    @Test
    fun `block records before the import cutoff need no completed flag`() = runTest {
        val legacy = blockWorkout(LocalDate.of(2026, 3, 10), isCompleted = false)
        prSet(exercise(legacy, order = 1), reps = 5, weight = 100.0, estimated1RM = 110.0)

        val single = dao.getBlockPRForExercise(1L, "ACCUMULATION", legacyCutoff = importCutoff)
        val grouped = dao.getBlockPRsForExercises(
            listOf(1L),
            "ACCUMULATION",
            WorkoutDao.NO_WORKOUT,
            legacyCutoff = importCutoff
        ).single()

        assertEquals(110.0, single ?: 0.0, 0.001)
        assertEquals(110.0, grouped.blockBest1RM, 0.001)
    }

    // R7:LOGIC-016: the single-exercise report must not count the workout it is reporting.
    @Test
    fun `a single exercise's block record excludes the workout being reported`() = runTest {
        val earlier = blockWorkout(LocalDate.of(2026, 10, 20), isCompleted = true)
        prSet(exercise(earlier, order = 1), reps = 5, weight = 100.0, estimated1RM = 116.7)
        val reported = blockWorkout(LocalDate.of(2026, 10, 21), isCompleted = true)
        prSet(exercise(reported, order = 1), reps = 3, weight = 140.0, estimated1RM = 154.0)

        val best = dao.getBlockPRForExercise(
            1L,
            "ACCUMULATION",
            excludeWorkoutId = reported,
            legacyCutoff = importCutoff
        )

        assertEquals(116.7, best ?: 0.0, 0.001)
    }

    @Test
    fun `renumbering closes the gaps in insertion order without moving a set`() = runTest {
        val workoutId = workout(LocalDate.of(2026, 10, 20))
        val bench = exercise(workoutId, order = 1)
        val row = exercise(workoutId, order = 2)
        listOf(8 to 80.0, 1 to 100.0, 5 to 60.0).forEach { (setNumber, weight) ->
            dao.insertSetRaw(
                SetInput(
                    plannedExerciseId = bench,
                    setNumber = setNumber,
                    reps = 5,
                    weight = weight,
                    isCompleted = true,
                    volume = weight * 5,
                    estimated1RM = 0.0
                )
            )
        }
        dao.insertSetRaw(
            SetInput(
                plannedExerciseId = row,
                setNumber = 4,
                reps = 5,
                weight = 50.0,
                isCompleted = true,
                volume = 250.0,
                estimated1RM = 0.0
            )
        )

        dao.renumberSetsForExercise(bench)

        assertEquals(
            listOf(1 to 80.0, 2 to 100.0, 3 to 60.0),
            dao.getSetsForExerciseDirect(bench).sortedBy { it.id }.map { it.setNumber to it.weight }
        )
        assertEquals(4, dao.getSetsForExerciseDirect(row).single().setNumber)
    }
}
