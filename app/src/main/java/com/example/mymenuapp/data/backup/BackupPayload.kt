package com.example.mymenuapp.data.backup

import com.example.mymenuapp.data.models.DeloadModifier
import com.example.mymenuapp.data.models.DeloadSuggestion
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.ExerciseSlot
import com.example.mymenuapp.data.models.MuscleGroupTarget
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.RpeTrend
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.data.models.WorkoutDayTemplate
import kotlinx.serialization.Serializable

@Serializable
data class BackupPayload(
    val formatVersion: Int = 1,
    val exportedAtMillis: Long = 0L,
    val dbVersion: Int = 32,
    val exercises: List<Exercise> = emptyList(),
    val programs: List<ProgramTemplate> = emptyList(),
    val days: List<WorkoutDayTemplate> = emptyList(),
    val slots: List<ExerciseSlot> = emptyList(),
    val workouts: List<PlannedWorkout> = emptyList(),
    val plannedExercises: List<PlannedExercise> = emptyList(),
    val sets: List<SetInput> = emptyList(),
    val muscleTargets: List<MuscleGroupTarget> = emptyList(),
    val rpeTrends: List<RpeTrend> = emptyList(),
    val deloadSuggestions: List<DeloadSuggestion> = emptyList(),
    val deloadModifiers: List<DeloadModifier> = emptyList(),
    val preferences: PreferencesSnapshot = PreferencesSnapshot()
)

@Serializable
data class PreferencesSnapshot(
    val barbellWeight: Double = 20.0,
    val hiddenMuscleGroups: List<String> = emptyList(),
    val favoriteExerciseIds: List<Long> = emptyList(),
    val timerSoundEnabled: Boolean = true,
    val hasSeenAiDisclaimer: Boolean = false,
    val nextWorkoutIndex: Int = 0,
    val startDate: String? = null
)