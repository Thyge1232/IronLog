package com.example.mymenuapp.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.ExerciseSlot
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.data.models.WorkoutDayTemplate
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
class BackupDaoTest {

    private lateinit var db: AppDatabase
    private lateinit var dao: BackupDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        // The phone database already holds orphans (#88), so the fixture inserts them with FK off.
        db.openHelper.writableDatabase.execSQL("PRAGMA foreign_keys = OFF")
        dao = db.backupDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `the export leaves out sets whose planned exercise is missing`() = runTest {
        dao.insertWorkouts(listOf(workout(id = 1L)))
        dao.insertPlannedExercises(listOf(plannedExercise(id = 1L, workoutId = 1L)))
        dao.insertSets(
            listOf(
                setRow(id = 1L, plannedExerciseId = 1L),
                setRow(id = 2L, plannedExerciseId = 1L),
                setRow(id = 900001L, plannedExerciseId = 900000L),
                setRow(id = 900002L, plannedExerciseId = 900000L),
                setRow(id = 900021L, plannedExerciseId = 900000L)
            )
        )

        assertEquals(listOf(1L, 2L), dao.getAllSets().map { it.id }.sorted())
    }

    @Test
    fun `the export leaves out sets under a planned exercise whose workout is missing`() = runTest {
        dao.insertWorkouts(listOf(workout(id = 1L)))
        dao.insertPlannedExercises(
            listOf(
                plannedExercise(id = 1L, workoutId = 1L),
                plannedExercise(id = 900001L, workoutId = 900000L)
            )
        )
        dao.insertSets(
            listOf(
                setRow(id = 1L, plannedExerciseId = 1L),
                setRow(id = 900010L, plannedExerciseId = 900001L),
                setRow(id = 900011L, plannedExerciseId = 900001L)
            )
        )

        assertEquals(listOf(1L), dao.getAllSets().map { it.id })
    }

    @Test
    fun `the export leaves out planned exercises whose workout is missing`() = runTest {
        dao.insertWorkouts(listOf(workout(id = 1L)))
        dao.insertPlannedExercises(
            listOf(
                plannedExercise(id = 1L, workoutId = 1L),
                plannedExercise(id = 900000L, workoutId = 900000L)
            )
        )

        assertEquals(listOf(1L), dao.getAllPlannedExercises().map { it.id })
    }

    @Test
    fun `the export leaves out days whose program is missing`() = runTest {
        dao.insertPrograms(listOf(ProgramTemplate(id = 1L, name = "Base")))
        dao.insertDays(
            listOf(
                day(id = 1L, programId = 1L),
                day(id = 900000L, programId = 900000L)
            )
        )

        assertEquals(listOf(1L), dao.getAllDays().map { it.id })
    }

    @Test
    fun `the export leaves out slots whose day or program is missing`() = runTest {
        dao.insertPrograms(listOf(ProgramTemplate(id = 1L, name = "Base")))
        dao.insertDays(
            listOf(
                day(id = 1L, programId = 1L),
                day(id = 2L, programId = 900000L),
                day(id = 900001L, programId = 900000L)
            )
        )
        dao.insertSlots(
            listOf(
                slot(id = 1L, workoutDayId = 1L),
                slot(id = 2L, workoutDayId = 2L),
                slot(id = 900010L, workoutDayId = 900001L)
            )
        )

        assertEquals(listOf(1L), dao.getAllSlots().map { it.id })
    }

    @Test
    fun `a database without orphans exports every row`() = runTest {
        dao.insertPrograms(
            listOf(ProgramTemplate(id = 1L, name = "Base"), ProgramTemplate(id = 2L, name = "Peak"))
        )
        dao.insertDays(listOf(day(id = 1L, programId = 1L), day(id = 2L, programId = 2L)))
        dao.insertSlots(listOf(slot(id = 1L, workoutDayId = 1L), slot(id = 2L, workoutDayId = 2L)))
        dao.insertWorkouts(listOf(workout(id = 1L), workout(id = 2L)))
        dao.insertPlannedExercises(
            listOf(plannedExercise(id = 1L, workoutId = 1L), plannedExercise(id = 2L, workoutId = 2L))
        )
        dao.insertSets(
            listOf(setRow(id = 1L, plannedExerciseId = 1L), setRow(id = 2L, plannedExerciseId = 2L))
        )

        assertEquals(listOf(1L, 2L), dao.getAllDays().map { it.id }.sorted())
        assertEquals(listOf(1L, 2L), dao.getAllSlots().map { it.id }.sorted())
        assertEquals(listOf(1L, 2L), dao.getAllWorkouts().map { it.id }.sorted())
        assertEquals(listOf(1L, 2L), dao.getAllPlannedExercises().map { it.id }.sorted())
        assertEquals(listOf(1L, 2L), dao.getAllSets().map { it.id }.sorted())
    }

    @Test
    fun `a workout whose program and day are gone is still exported`() = runTest {
        // 398 of the phone's workouts point at no program or day; neither is a foreign key (#88).
        dao.insertWorkouts(listOf(workout(id = 1L, programId = 900000L, dayId = 900000L)))
        dao.insertPlannedExercises(listOf(plannedExercise(id = 1L, workoutId = 1L)))
        dao.insertSets(listOf(setRow(id = 1L, plannedExerciseId = 1L)))

        assertEquals(listOf(1L), dao.getAllWorkouts().map { it.id })
        assertEquals(listOf(1L), dao.getAllPlannedExercises().map { it.id })
        assertEquals(listOf(1L), dao.getAllSets().map { it.id })
    }

    private fun workout(id: Long, programId: Long = 1L, dayId: Long = 1L) = PlannedWorkout(
        id = id,
        scheduledDate = LocalDate.of(2026, 1, 1),
        programId = programId,
        dayId = dayId,
        dayType = "A"
    )

    private fun plannedExercise(id: Long, workoutId: Long) = PlannedExercise(
        id = id,
        exerciseId = 1L,
        workoutId = workoutId,
        order = 0,
        targetSets = 3,
        targetReps = 5
    )

    private fun setRow(id: Long, plannedExerciseId: Long) = SetInput(
        id = id,
        plannedExerciseId = plannedExerciseId,
        setNumber = 1,
        reps = 5,
        weight = 100.0,
        volume = 500.0,
        estimated1RM = 116.7
    )

    private fun day(id: Long, programId: Long) = WorkoutDayTemplate(
        id = id,
        programId = programId,
        name = "Day",
        orderIndex = 0
    )

    private fun slot(id: Long, workoutDayId: Long) = ExerciseSlot(
        id = id,
        workoutDayId = workoutDayId,
        exerciseId = 1L,
        orderIndex = 0
    )
}
