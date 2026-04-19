package com.example.mymenuapp.data.local

import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.SetInput

data class WorkoutAggregate(
    val workout: PlannedWorkout,
    val exercises: List<ExerciseAggregate>
)

data class ExerciseAggregate(
    val exercise: PlannedExercise,
    val sets: List<SetInput>
)