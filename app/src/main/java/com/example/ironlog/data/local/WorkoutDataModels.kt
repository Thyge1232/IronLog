package com.example.ironlog.data.local

import com.example.ironlog.data.models.PlannedExercise
import com.example.ironlog.data.models.PlannedWorkout
import com.example.ironlog.data.models.SetInput

data class WorkoutAggregate(
    val workout: PlannedWorkout,
    val exercises: List<ExerciseAggregate>
)

data class ExerciseAggregate(
    val exercise: PlannedExercise,
    val sets: List<SetInput>
)