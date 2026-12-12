package com.example.mymenuapp.data.repository

import com.example.mymenuapp.data.local.AppDatabase
import com.example.mymenuapp.data.local.ExerciseDao
import com.example.mymenuapp.data.local.PlannedExerciseWithSets
import com.example.mymenuapp.data.local.ProgramDao
import com.example.mymenuapp.data.local.WorkoutDao
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.domain.TimeSource
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class LoggingRepositoryReportTest {

    private val workoutDao = mockk<WorkoutDao>(relaxed = true)
    private val programDao = mockk<ProgramDao>(relaxed = true)
    private val exerciseDao = mockk<ExerciseDao>(relaxed = true)
    private val db = mockk<AppDatabase>(relaxed = true)
    private val dispatcher = UnconfinedTestDispatcher()
    private val timeSource = object : TimeSource {
        override fun elapsedRealtimeMs() = 0L
        override fun wallClockMs() = 1_761_000_000_000L
    }

    private fun repository() = LoggingRepository(
        workoutDao = workoutDao,
        programDao = programDao,
        exerciseDao = exerciseDao,
        db = db,
        jsonParser = Json { ignoreUnknownKeys = true },
        ioDispatcher = dispatcher,
        timeSource = timeSource
    )

    @Test
    fun `getCompletedWorkoutReport excludes workouts on or after the viewed workout date when computing PRs`() =
        runTest(dispatcher) {
            val targetDate = LocalDate.of(2026, 10, 10)
            val olderDate = LocalDate.of(2026, 10, 3)
            val newerDate = LocalDate.of(2026, 10, 17)

            val olderWorkout = PlannedWorkout(
                id = 1L,
                scheduledDate = olderDate,
                programId = 1L,
                dayId = 1L,
                dayType = "Upper",
                isCompleted = true
            )
            val targetWorkout = PlannedWorkout(
                id = 2L,
                scheduledDate = targetDate,
                programId = 1L,
                dayId = 1L,
                dayType = "Upper",
                isCompleted = true,
                durationMinutes = 60L
            )
            val newerWorkout = PlannedWorkout(
                id = 3L,
                scheduledDate = newerDate,
                programId = 1L,
                dayId = 1L,
                dayType = "Upper",
                isCompleted = true
            )

            val benchTemplate = Exercise(
                id = 50L,
                name = "Bench Press",
                isCustom = false,
                equipment = EquipmentType.BARBELL,
                primaryMuscles = listOf(MuscleGroup.CHEST),
                secondaryMuscles = emptyList()
            )
            val targetPe = PlannedExercise(id = 20L, exerciseId = 50L, workoutId = 2L, order = 0, targetSets = 1, targetReps = 5)
            val olderPe = PlannedExercise(id = 10L, exerciseId = 50L, workoutId = 1L, order = 0, targetSets = 1, targetReps = 5)
            val newerPe = PlannedExercise(id = 30L, exerciseId = 50L, workoutId = 3L, order = 0, targetSets = 1, targetReps = 5)

            coEvery { workoutDao.getWorkoutById(2L) } returns targetWorkout
            coEvery { workoutDao.getExercisesWithSetsDirect(2L) } returns listOf(
                PlannedExerciseWithSets(
                    exercise = targetPe,
                    sets = listOf(
                        SetInput(
                            id = 200L,
                            plannedExerciseId = 20L,
                            setNumber = 1,
                            weight = 100.0,
                            reps = 5,
                            rpe = 8f,
                            isCompleted = true,
                            volume = 500.0,
                            estimated1RM = 116.7
                        )
                    )
                )
            )
            coEvery { exerciseDao.getExercisesByIds(setOf(50L)) } returns listOf(benchTemplate)
            every { workoutDao.getAllCompletedWorkouts() } returns flowOf(
                listOf(olderWorkout, targetWorkout, newerWorkout)
            )
            coEvery { workoutDao.getExercisesForWorkoutDirect(1L) } returns listOf(olderPe)
            coEvery { workoutDao.getExercisesForWorkoutDirect(3L) } returns listOf(newerPe)
            coEvery { workoutDao.getSetsForPlannedExercises(listOf(10L)) } returns listOf(
                SetInput(
                    id = 100L,
                    plannedExerciseId = 10L,
                    setNumber = 1,
                    weight = 90.0,
                    reps = 5,
                    isCompleted = true,
                    volume = 450.0,
                    estimated1RM = 105.0
                )
            )
            // Later workout lifted 140 kg — must NOT suppress the PR on Oct 10!
            coEvery { workoutDao.getSetsForPlannedExercises(listOf(30L)) } returns listOf(
                SetInput(
                    id = 300L,
                    plannedExerciseId = 30L,
                    setNumber = 1,
                    weight = 140.0,
                    reps = 5,
                    isCompleted = true,
                    volume = 700.0,
                    estimated1RM = 163.3
                )
            )

            val report = repository().getCompletedWorkoutReport(2L)
            assertNotNull(report)
            assertTrue(report!!.hasNewerSessions)
            assertEquals(1, report.summary.prsBroken)
            assertEquals("Bench Press", report.summary.topLiftName)
        }
}
