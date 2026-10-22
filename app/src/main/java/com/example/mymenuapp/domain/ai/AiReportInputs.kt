package com.example.mymenuapp.domain.ai

import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.SetInput

data class WorkoutWithExercisesAndSetsManual(
    val workout: PlannedWorkout,
    val exercises: List<ExerciseWithSetsManual>
)
data class WeeklyVolumeData(
    /**
     * Hard sets where the muscle is a PRIMARY mover — the same count the analytics heatmap
     * shows, and the count the weekly targets were calibrated against.
     */
    val muscleVolumes: Map<MuscleGroup, Double>,
    /**
     * Secondary involvement at 0.5 sets each. Kept apart from [muscleVolumes] because the two
     * used to be summed and then compared against a primary-only target: a muscle that is often
     * secondary (triceps, biceps, hamstrings) read as far over target in the AI prompt while the
     * app's own heatmap showed it under. Same question, same target, two answers.
     */
    val secondaryVolumes: Map<MuscleGroup, Double> = emptyMap(),
    val avgRpe: Float?,
    /**
     * What this row covers, in words. Null falls back to the ISO-week key.
     *
     * The app measures whole-body balance per rotation, not per calendar week — the logging
     * screen and the analytics heatmap were both moved over. The export was not, so an 8-day
     * rotation was being chopped into 7-day buckets: one calendar week caught two upper days and
     * the next caught one, and the prompt reported chest at 138% and then 50% of target as though
     * training had changed.
     */
    val label: String? = null,
    /**
     * Days this window spans. Weekly targets are scaled to it, so a rotation is compared against
     * a rotation's worth of work rather than a week's.
     */
    val windowDays: Int = 7,
)
data class ExerciseWithSetsManual(
    val exercise: PlannedExercise,
    val exerciseName: String = "",
    val sets: List<SetInput>
)
