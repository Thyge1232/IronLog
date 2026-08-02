package com.example.mymenuapp.data.repository

import com.example.mymenuapp.data.local.WorkoutDao
import com.example.mymenuapp.data.models.PlannedWorkout
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WorkoutRepository @Inject constructor(
    private val workoutDao: WorkoutDao,
) {
    // Efter: samme fil — tilføj metode
    suspend fun getCompletedWorkoutsSince(programId: Long, since: LocalDate): List<PlannedWorkout> =
        withContext(Dispatchers.IO) {
            workoutDao.getCompletedWorkoutsSince(programId, since)
        }

    suspend fun getPreviousSessionVolume(dayId: Long, beforeDate: LocalDate): Double? =
        withContext(Dispatchers.IO) {
            if (dayId <= 0L) null
            else workoutDao.getPreviousCompletedVolumeForDay(dayId, beforeDate.toString())
        }

    suspend fun getPersonalRecordForExercise(exerciseId: Long): Double? =
        withContext(Dispatchers.IO) {
            workoutDao.getPersonalRecordsForExercises(listOf(exerciseId))
                .firstOrNull()?.personalRecord
        }

    // app/src/main/java/com/example/mymenuapp/data/repository/WorkoutRepository.kt
// Tilføj:

    suspend fun getBlockPRsForExercises(
        exerciseIds: List<Long>,
        blockType: String
    ): Map<Long, Double> = withContext(Dispatchers.IO) {
        workoutDao.getBlockPRsForExercises(exerciseIds, blockType)
            .associate { it.exerciseId to it.blockBest1RM }
    }

    suspend fun getBlockPRForExercise(
        exerciseId: Long,
        blockType: String
    ): Double? = withContext(Dispatchers.IO) {
        workoutDao.getBlockPRForExercise(exerciseId, blockType)
    }

    suspend fun getSessionCountForExerciseSince(exerciseId: Long, since: LocalDate): Int =
        workoutDao.getSessionCountForExerciseSince(exerciseId, since)

    suspend fun getSessionMaxE1RM(workoutId: Long, exerciseId: Long): Double? =
        withContext(Dispatchers.IO) {
            workoutDao.getSessionMaxE1RM(workoutId, exerciseId)
        }


}