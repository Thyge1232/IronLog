package com.example.mymenuapp.data.repository

import androidx.room.Query
import com.example.mymenuapp.data.local.WorkoutDao
import com.example.mymenuapp.data.models.PlannedWorkout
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
    // Efter: samme fil — tilføj metode
    suspend fun getCompletedWorkoutsSince(programId: Long, since: LocalDate): List<PlannedWorkout> =
        withContext(ioDispatcher) {
            workoutDao.getCompletedWorkoutsSince(programId, since)
        }

    suspend fun getPreviousSessionVolume(dayId: Long, beforeDate: LocalDate): Double? =
        withContext(ioDispatcher) {
            if (dayId <= 0L) null
            else workoutDao.getPreviousCompletedVolumeForDay(dayId, beforeDate.toString())
        }

    suspend fun getPersonalRecordForExercise(exerciseId: Long): Double? =
        withContext(ioDispatcher) {
            workoutDao.getPersonalRecordsForExercises(
                listOf(exerciseId),
                excludeWorkoutId = WorkoutDao.NO_WORKOUT
            ).firstOrNull()?.personalRecord
        }

    /** Minutes the previous completed session on the same program day took, or null if unknown. */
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

    /**
     * Best e1RM per exercise inside [blockType], excluding [excludeWorkoutId].
     *
     * The exclusion used to be implicit: `planned_workouts.blockType` is written only by
     * `markWorkoutCompleteWithSurvey`, so the session being logged still had NULL there and fell
     * out of the `pw.blockType = :blockType` filter on its own. That made the result correct for
     * the wrong reason — moving the summary computation to after the completion write, an
     * entirely ordinary refactor, would have silently pinned Block PRs at 0 forever with no test
     * to catch it. Now it is stated.
     */
    suspend fun getBlockPRsForExercises(
        exerciseIds: List<Long>,
        blockType: String,
        excludeWorkoutId: Long
    ): Map<Long, Double> = withContext(ioDispatcher) {
        workoutDao.getBlockPRsForExercises(exerciseIds, blockType, excludeWorkoutId)
            .associate { it.exerciseId to it.blockBest1RM }
    }







    suspend fun getSessionCountForExerciseSince(exerciseId: Long, since: LocalDate): Int =
        workoutDao.getSessionCountForExerciseSince(exerciseId, since)

    suspend fun getSessionMaxE1RM(workoutId: Long, exerciseId: Long): Double? =
        withContext(ioDispatcher) {
            workoutDao.getSessionMaxE1RM(workoutId, exerciseId)
        }


}