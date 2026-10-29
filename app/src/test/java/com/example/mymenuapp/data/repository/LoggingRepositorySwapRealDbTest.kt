package com.example.mymenuapp.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.local.AppDatabase
import com.example.mymenuapp.data.local.WorkoutDao
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.SetInput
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
            dao, db.programDao(), db.exerciseDao(), db, Json, UnconfinedTestDispatcher()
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

    private suspend fun exercise(workoutId: Long, order: Int): Long = dao.insertExercise(
        PlannedExercise(exerciseId = 1L, workoutId = workoutId, order = order, targetSets = 3, targetReps = 5)
    )

    private fun set(plannedExerciseId: Long, number: Int, done: Boolean) = SetInput(
        plannedExerciseId = plannedExerciseId, setNumber = number, reps = 5, weight = 100.0,
        isCompleted = done, volume = 500.0, estimated1RM = 120.0
    )
}
