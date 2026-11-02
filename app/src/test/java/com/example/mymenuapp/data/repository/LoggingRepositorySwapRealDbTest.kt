package com.example.mymenuapp.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.local.AppDatabase
import com.example.mymenuapp.data.local.WorkoutDao
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.ExerciseSlot
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.WorkoutDayTemplate
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.domain.TimeSource
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

/** The swap that keeps logged sets, against a real database: no duplicates, no gaps, undo is exact. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class LoggingRepositorySwapRealDbTest {

    private lateinit var db: AppDatabase
    private lateinit var dao: WorkoutDao
    private lateinit var repository: LoggingRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.workoutDao()
        repository = LoggingRepository(
            dao, db.programDao(), db.exerciseDao(), db, Json, UnconfinedTestDispatcher(),
            object : TimeSource {
                override fun elapsedRealtimeMs() = 0L
                override fun wallClockMs() = 0L
            }
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `swap after a logged set then undo leaves the workout exactly as it was`() = runTest {
        val workoutId = dao.insertWorkout(
            PlannedWorkout(
                scheduledDate = LocalDate.of(2026, 10, 29), programId = 1L, dayId = 1L,
                dayType = null, isCompleted = false, durationMinutes = null
            )
        )
        val firstId = exercise(workoutId, order = 0)
        val swappedId = exercise(workoutId, order = 1)
        val lastId = exercise(workoutId, order = 2)
        dao.insertSets(
            listOf(set(swappedId, 1, done = true), set(swappedId, 2, done = false), set(swappedId, 3, done = false))
        )
        val setsBefore = dao.getSetsForExerciseDirect(swappedId)

        val swap = repository.swapKeepingLogged(swappedId, 999L)

        val newId = swap.newPlannedExerciseId
        assertNotNull(newId)
        val afterSwap = dao.getExercisesForWorkoutDirect(workoutId)
        assertEquals(listOf(firstId, swappedId, newId, lastId), afterSwap.map { it.id })
        assertEquals(listOf(0, 1, 2, 3), afterSwap.map { it.order })
        assertEquals(1, dao.getSetsForExerciseDirect(swappedId).size)
        assertEquals(3, dao.getSetsForExerciseDirect(newId!!).size)

        repository.undoSwapKeepingLogged(swappedId, newId, swap.removedSets, swap.originalTargetSets)

        val afterUndo = dao.getExercisesForWorkoutDirect(workoutId)
        assertEquals(listOf(firstId, swappedId, lastId), afterUndo.map { it.id })
        assertEquals(listOf(0, 1, 2), afterUndo.map { it.order })
        assertEquals(3, afterUndo.first { it.id == swappedId }.targetSets)
        assertEquals(setsBefore, dao.getSetsForExerciseDirect(swappedId))
    }

    @Test
    fun `a day holding only a weigh-in is replaced without conflict and keeps the weigh-in`() = runTest {
        val date = LocalDate.of(2026, 10, 29)
        val dayId = templateDay()
        dao.insertWorkout(
            PlannedWorkout(
                scheduledDate = date, programId = 1L, dayId = 0L, dayType = null,
                isCompleted = false, durationMinutes = null, bodyweightKg = 82.5
            )
        )

        val result = repository.createSessionFromTemplate(dayId, date)

        val created = (result as LoggingRepository.CreateSessionResult.Success).workoutId
        val stored = dao.getWorkoutByDate(date)
        assertEquals(created, stored?.id)
        assertEquals(82.5, stored?.bodyweightKg)
        assertEquals(1, dao.getExercisesForWorkoutDirect(created).size)
    }

    @Test
    fun `a day with a logged exercise still conflicts`() = runTest {
        val date = LocalDate.of(2026, 10, 29)
        val dayId = templateDay()
        val existing = dao.insertWorkout(
            PlannedWorkout(
                scheduledDate = date, programId = 1L, dayId = dayId, dayType = null,
                isCompleted = false, durationMinutes = null
            )
        )
        exercise(existing, order = 0)

        val result = repository.createSessionFromTemplate(dayId, date)

        assertEquals(LoggingRepository.CreateSessionResult.Conflict(existing), result)
    }

    private suspend fun templateDay(): Long {
        val exerciseId = db.exerciseDao().insertExercise(Exercise(name = "Squat"))
        val programId = db.programDao().insertProgram(ProgramTemplate(name = "P"))
        val dayId = db.programDao().insertWorkoutDay(
            WorkoutDayTemplate(programId = programId, name = "A", orderIndex = 0)
        )
        db.programDao().insertExerciseSlots(
            listOf(ExerciseSlot(workoutDayId = dayId, exerciseId = exerciseId, orderIndex = 0))
        )
        return dayId
    }

    private suspend fun exercise(workoutId: Long, order: Int): Long = dao.insertExercise(
        PlannedExercise(exerciseId = 1L, workoutId = workoutId, order = order, targetSets = 3, targetReps = 5)
    )

    private fun set(plannedExerciseId: Long, number: Int, done: Boolean) = SetInput(
        plannedExerciseId = plannedExerciseId, setNumber = number, reps = 5, weight = 100.0,
        isCompleted = done, volume = 500.0, estimated1RM = 120.0
    )
}
