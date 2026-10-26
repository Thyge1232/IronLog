package com.example.mymenuapp.data.repository

import com.example.mymenuapp.data.local.ExerciseDao
import com.example.mymenuapp.data.models.Exercise
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ExerciseRepository @Inject constructor(
    private val exerciseDao: ExerciseDao
) {

    suspend fun getAllExercisesWithPerformance(): List<ExerciseDao.ExerciseWithMeta> {
        return exerciseDao.getAllExercisesWithLastPerformance()
    }

    val allExercisesWithPerformance: Flow<List<ExerciseDao.ExerciseWithMeta>> =
        exerciseDao.observeAllExercisesWithLastPerformance()

    val allExercises: Flow<List<Exercise>> = exerciseDao.getAllExercises()

    suspend fun getExercisesByIds(ids: Set<Long>): List<Exercise> =
        exerciseDao.getExercisesByIds(ids)

    suspend fun getExerciseById(id: Long): Exercise? =
        exerciseDao.getExerciseById(id)

    suspend fun seedExercises(exercises: List<Exercise>) =
        exerciseDao.insertExercises(exercises)


    suspend fun insertOrUpdateExercise(exercise: Exercise): Long {
        return exerciseDao.insertExercise(exercise)
    }

    suspend fun softDeleteExercise(id: Long) {
        exerciseDao.softDeleteExercise(id)
    }

    suspend fun deleteExercise(id: Long) {
        softDeleteExercise(id)
    }
}





