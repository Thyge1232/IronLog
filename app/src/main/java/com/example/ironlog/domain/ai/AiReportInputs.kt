package com.example.ironlog.domain.ai

import com.example.ironlog.data.models.MuscleGroup
import com.example.ironlog.data.models.PlannedExercise
import com.example.ironlog.data.models.PlannedWorkout
import com.example.ironlog.data.models.SetInput

data class WorkoutWithExercisesAndSetsManual(
    val workout: PlannedWorkout,
    val exercises: List<ExerciseWithSetsManual>
)
data class WeeklyVolumeData(
    // Hard sets where the muscle is a PRIMARY mover; the same count the analytics heatmap shows and the weekly targets were calibrated against.
    val muscleVolumes: Map<MuscleGroup, Double>,
    // Secondary involvement at 0.5 sets each, kept apart from [muscleVolumes] so a muscle that is often secondary is not compared against a primary-only target.
    val secondaryVolumes: Map<MuscleGroup, Double> = emptyMap(),
    val avgRpe: Float?,
    // What this row covers, in words; null falls back to the ISO-week key, and the app measures whole-body balance per rotation rather than per calendar week.
    val label: String? = null,
    // Days this window spans; weekly targets are scaled to it so a rotation is compared against a rotation's worth of work rather than a week's.
    val windowDays: Int = 7,
)
data class ExerciseWithSetsManual(
    val exercise: PlannedExercise,
    val exerciseName: String = "",
    val sets: List<SetInput>
)
