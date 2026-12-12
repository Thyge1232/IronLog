package com.example.mymenuapp.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.ExerciseSlot
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.data.models.WorkoutDayTemplate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class ExerciseDaoTest {

    private lateinit var db: AppDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    private suspend fun plannedExercise(
        exerciseId: Long,
        workoutId: Long,
        order: Int,
        isDeleted: Boolean = false
    ): Long = db.workoutDao().insertExercise(
        PlannedExercise(
            exerciseId = exerciseId,
            workoutId = workoutId,
            order = order,
            targetSets = 3,
            targetReps = 5,
            isDeleted = isDeleted
        )
    )

    private suspend fun set(
        plannedExerciseId: Long,
        setNumber: Int,
        reps: Int,
        weight: Double,
        createdAt: Long,
        isCompleted: Boolean = true
    ) {
        db.workoutDao().insertSetRaw(
            SetInput(
                plannedExerciseId = plannedExerciseId,
                setNumber = setNumber,
                reps = reps,
                weight = weight,
                isCompleted = isCompleted,
                volume = weight * reps,
                estimated1RM = weight,
                createdAt = createdAt
            )
        )
    }

    @Test
    fun `the newest completed set carries its own weight and reps`() = runTest {
        val squat = db.exerciseDao().insertExercise(Exercise(name = "Squat"))
        val bench = db.exerciseDao().insertExercise(Exercise(name = "Bench Press"))
        db.exerciseDao().insertExercise(Exercise(name = "Deadlift", isDeleted = true))
        db.exerciseDao().insertExercise(Exercise(name = "Row"))
        val workoutId = db.workoutDao().insertWorkout(
            PlannedWorkout(
                scheduledDate = LocalDate.of(2026, 10, 20),
                programId = 1L,
                dayId = 1L,
                dayType = "PUSH",
                isCompleted = true
            )
        )
        val squatSets = plannedExercise(squat, workoutId, order = 0)
        val benchSets = plannedExercise(bench, workoutId, order = 1)
        val removedSquatSets = plannedExercise(squat, workoutId, order = 2, isDeleted = true)
        set(squatSets, setNumber = 2, reps = 3, weight = 100.0, createdAt = 200L)
        set(squatSets, setNumber = 1, reps = 5, weight = 80.0, createdAt = 100L)
        set(squatSets, setNumber = 3, reps = 1, weight = 200.0, createdAt = 300L, isCompleted = false)
        set(benchSets, setNumber = 1, reps = 8, weight = 60.0, createdAt = 150L)
        set(removedSquatSets, setNumber = 1, reps = 2, weight = 250.0, createdAt = 400L)

        val rows = db.exerciseDao().getAllExercisesWithLastPerformance()

        assertEquals(listOf("Bench Press", "Row", "Squat"), rows.map { it.exercise.name })
        val squatRow = rows.single { it.exercise.id == squat }
        assertEquals(100.0, squatRow.lastWeight!!, 0.001)
        assertEquals(3, squatRow.lastReps)
        assertEquals(200L, squatRow.lastPerformedAt)
        assertEquals(60.0, rows.single { it.exercise.id == bench }.lastWeight!!, 0.001)
        val unused = rows.single { it.exercise.name == "Row" }
        assertNull(unused.lastWeight)
        assertNull(unused.lastReps)
        assertNull(unused.lastPerformedAt)
    }

    @Test
    fun `usage count counts programs, not slots, and ignores unused exercises`() = runTest {
        val squat = db.exerciseDao().insertExercise(Exercise(name = "Squat"))
        val row = db.exerciseDao().insertExercise(Exercise(name = "Row"))
        val programs = db.programDao()
        val ppl = programs.insertProgram(ProgramTemplate(name = "PPL", isDraft = false))
        val upper = programs.insertProgram(ProgramTemplate(name = "Upper", isDraft = false))
        val days = listOf(ppl to 0, ppl to 1, upper to 0).map { (programId, index) ->
            programs.insertDay(WorkoutDayTemplate(programId = programId, name = "Day", orderIndex = index))
        }
        days.forEachIndexed { i, dayId ->
            programs.insertSlot(ExerciseSlot(workoutDayId = dayId, exerciseId = squat, orderIndex = i))
        }

        assertEquals(2, db.exerciseDao().getExerciseUsageCount(squat))
        assertEquals(0, db.exerciseDao().getExerciseUsageCount(row))
    }

    @Test
    fun `completed set count ignores unfinished sets`() = runTest {
        val squat = db.exerciseDao().insertExercise(Exercise(name = "Squat"))
        val workoutId = db.workoutDao().insertWorkout(
            PlannedWorkout(
                scheduledDate = LocalDate.of(2026, 10, 20),
                programId = 1L,
                dayId = 1L,
                dayType = "PUSH",
                isCompleted = true
            )
        )
        val planned = plannedExercise(squat, workoutId, order = 0)
        set(planned, setNumber = 1, reps = 5, weight = 80.0, createdAt = 100L, isCompleted = false)
        assertEquals(0, db.exerciseDao().getCompletedSetCount(squat))

        set(planned, setNumber = 2, reps = 5, weight = 80.0, createdAt = 200L)
        assertEquals(1, db.exerciseDao().getCompletedSetCount(squat))
    }

    @Test
    fun `observeDistinctBrands returns distinct non-blank active brands`() = runTest {
        db.exerciseDao().insertExercise(Exercise(name = "Chest Press", brand = "Panatta"))
        db.exerciseDao().insertExercise(Exercise(name = "Shoulder Press", brand = "HAMMER_STRENGTH"))
        db.exerciseDao().insertExercise(Exercise(name = "Row", brand = "Panatta"))
        db.exerciseDao().insertExercise(Exercise(name = "Squat", brand = null))
        db.exerciseDao().insertExercise(Exercise(name = "Lunge", brand = "   "))
        db.exerciseDao().insertExercise(Exercise(name = "Hidden", brand = "DeletedBrand", isDeleted = true))

        val brands = db.exerciseDao().observeDistinctBrands().first()

        assertEquals(listOf("HAMMER_STRENGTH", "Panatta"), brands)
    }
}
