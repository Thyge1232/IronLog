package com.example.mymenuapp.data.local

import androidx.room.Embedded
import androidx.room.Relation
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.SetInput

data class WorkoutWithExercisesAndSets(
    @Embedded val workout: PlannedWorkout,
    @Relation(
        parentColumn = "id",
        entityColumn = "workoutId"
    )
    val exercises: List<ExerciseWithSets>
)

data class ExerciseWithSets(
    @Embedded val exercise: PlannedExercise,
    @Relation(
        parentColumn = "id",
        entityColumn = "plannedExerciseId"
    )
    val sets: List<SetInput>
)