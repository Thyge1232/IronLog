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
    // Stream alle øvelser (reaktivt)
    val allExercises: Flow<List<Exercise>> = exerciseDao.getAllExercises()

    // Hent én øvelse efter id
    suspend fun getExerciseById(id: Long): Exercise? =
        exerciseDao.getExerciseById(id)

    // Gem én øvelse (custom øvelser)
    suspend fun insertExercise(exercise: Exercise) =
        exerciseDao.insertExercise(exercise)

    // Gem mange øvelser (seed ved første start)
    suspend fun seedExercises(exercises: List<Exercise>) =
        exerciseDao.insertExercises(exercises)

    // Hent kun brugerens custom øvelser
    fun getCustomExercises(): Flow<List<Exercise>> =
        exerciseDao.getCustomByCustomFlag(isCustom = true)

    suspend fun insertOrUpdateExercise(exercise: Exercise) {
        exerciseDao.insertExercise(exercise)
    }


}





