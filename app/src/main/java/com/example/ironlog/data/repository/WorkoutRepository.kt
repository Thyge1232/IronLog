package com.example.ironlog.data.repository

import com.example.ironlog.data.local.WorkoutDao
import com.example.ironlog.data.models.PlannedWorkout
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

@Singleton
class WorkoutRepository @Inject constructor(
    private val workoutDao: WorkoutDao,
    @Named("io_dispatcher") private val ioDispatcher: CoroutineDispatcher,
) {
    suspend fun getCompletedWorkoutsSince(programId: Long, since: LocalDate): List<PlannedWorkout> =
        withContext(ioDispatcher) {
            workoutDao.getCompletedWorkoutsSince(programId, since)
        }

    suspend fun getPreviousSessionVolume(dayId: Long, beforeDate: LocalDate): Double? =
        withContext(ioDispatcher) {
            if (dayId <= 0L) null
            else workoutDao.getPreviousCompletedVolumeForDay(dayId, beforeDate.toString())
        }

    // Minutes the previous completed session on the same program day took, or null if unknown.
    suspend fun getPreviousSessionDuration(dayId: Long, beforeDate: LocalDate): Long? =
        withContext(ioDispatcher) {
            if (dayId <= 0L) null
            else workoutDao.getPreviousCompletedDurationForDay(dayId, beforeDate.toString())
        }

    data class BlockPR(
        val exerciseId: Long,
        val blockType: String,
        val blockBest1RM: Double
    )

    // Best e1RM per exercise inside [blockType], excluding [excludeWorkoutId], so the session being logged cannot count itself as a record.
    suspend fun getBlockPRsForExercises(
        exerciseIds: List<Long>,
        blockType: String,
        excludeWorkoutId: Long
    ): Map<Long, Double> = withContext(ioDispatcher) {
        workoutDao.getBlockPRsForExercises(exerciseIds, blockType, excludeWorkoutId)
            .associate { it.exerciseId to it.blockBest1RM }
    }







}