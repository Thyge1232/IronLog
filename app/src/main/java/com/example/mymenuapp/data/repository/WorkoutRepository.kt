package com.example.mymenuapp.data.repository

import com.example.mymenuapp.data.local.ProgramDao
import com.example.mymenuapp.data.local.WorkoutDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WorkoutRepository @Inject constructor(
    private val workoutDao: WorkoutDao,
    private val programDao: ProgramDao
) {



    // ═══════════════════════════════════════════════════════════
    // SYNC QUERIES (One-shot med IO dispatcher)
    // ═══════════════════════════════════════════════════════════










    suspend fun getPersonalRecordForExercise(exerciseId: Long): Double? =
        withContext(Dispatchers.IO) {
            workoutDao.getPersonalRecordsForExercises(listOf(exerciseId))
                .firstOrNull()?.personalRecord
        }

    suspend fun getSessionCountForExerciseSince(exerciseId: Long, since: LocalDate): Int =
        workoutDao.getSessionCountForExerciseSince(exerciseId, since)


    suspend fun getSessionMaxE1RM(workoutId: Long, exerciseId: Long): Double? =
        withContext(Dispatchers.IO) {
            workoutDao.getSessionMaxE1RM(workoutId, exerciseId)
        }


}