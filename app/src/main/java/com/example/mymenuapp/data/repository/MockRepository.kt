package com.example.mymenuapp.data.repository

import com.example.mymenuapp.data.local.MockDataDao
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.SetInput
import javax.inject.Inject

class MockDataRepository @Inject constructor(
    private val mockDao: MockDataDao
) {
    suspend fun insertExercise(exercise: Exercise) = mockDao.insertExercise(exercise)

    suspend fun insertWorkout(workout: PlannedWorkout): Long = mockDao.insertWorkout(workout)

    suspend fun insertPlannedExercise(plannedExercise: PlannedExercise): Long = mockDao.insertPlannedExercise(plannedExercise)

    suspend fun insertSets(sets: List<SetInput>) = mockDao.insertSets(sets)
}