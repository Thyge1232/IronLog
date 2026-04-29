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

    fun getAllExercisesWithPerformance(): Flow<List<ExerciseDao.ExerciseWithMeta>> {
        return exerciseDao.getAllExercisesWithLastPerformance()
    }

    val allExercises: Flow<List<Exercise>> = exerciseDao.getAllExercises()

    suspend fun getExercisesByIds(ids: Set<Long>): List<Exercise> =
        exerciseDao.getExercisesByIds(ids)

    suspend fun getExerciseById(id: Long): Exercise? =
        exerciseDao.getExerciseById(id)

    // Gem én øvelse (custom øvelser)
    suspend fun insertExercise(exercise: Exercise) =
        exerciseDao.insertExercise(exercise)

    // Gem mange øvelser (seed ved første start)
    suspend fun seedExercises(exercises: List<Exercise>) =
        exerciseDao.insertExercises(exercises)


    suspend fun insertOrUpdateExercise(exercise: Exercise) {
        exerciseDao.insertExercise(exercise)
    }

    suspend fun softDeleteExercise(id: Long) {
        exerciseDao.softDeleteExercise(id)}


}





