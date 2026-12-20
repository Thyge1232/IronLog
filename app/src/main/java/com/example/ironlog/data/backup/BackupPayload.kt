package com.example.ironlog.data.backup

import com.example.ironlog.data.models.Exercise
import com.example.ironlog.data.models.ExerciseSlot
import com.example.ironlog.data.models.MuscleGroupTarget
import com.example.ironlog.data.models.PlannedExercise
import com.example.ironlog.data.models.PlannedWorkout
import com.example.ironlog.data.models.ProgramTemplate
import com.example.ironlog.data.models.SetInput
import com.example.ironlog.data.models.WorkoutDayTemplate
import kotlinx.serialization.Serializable

@Serializable
data class BackupPayload(
    val formatVersion: Int = 1,
    val exportedAtMillis: Long = 0L,
    val dbVersion: Int = 32,
    // Older backups may carry removed exercise fields; ignoreUnknownKeys decodes them unchanged.
    val exercises: List<Exercise> = emptyList(),
    val programs: List<ProgramTemplate> = emptyList(),
    val days: List<WorkoutDayTemplate> = emptyList(),
    val slots: List<ExerciseSlot> = emptyList(),
    val workouts: List<PlannedWorkout> = emptyList(),
    val plannedExercises: List<PlannedExercise> = emptyList(),
    val sets: List<SetInput> = emptyList(),
    val muscleTargets: List<MuscleGroupTarget> = emptyList(),
    // Older backups may carry removed trend fields; ignoreUnknownKeys decodes them unchanged.
    val preferences: PreferencesSnapshot = PreferencesSnapshot()
)

@Serializable
data class PreferencesSnapshot(
    // Older backups may carry a removed barbellWeight field; ignoreUnknownKeys decodes it unchanged.
    val hiddenMuscleGroups: List<String> = emptyList(),
    val favoriteExerciseIds: List<Long> = emptyList(),
    val timerSoundEnabled: Boolean = true,
    val hasSeenAiDisclaimer: Boolean = false,
    val nextWorkoutIndex: Int = 0,
    val startDate: String? = null,
    val pinnedKeyLiftIds: List<Long>? = null,
    val restTimerSeconds: Int? = null,
    val aiSelectedExercises: List<Long>? = null,
    val timerBeepEnabled: Boolean? = null,
    val themeMode: String? = null,
    val volumeCockpitEnabled: Boolean? = null,
    // Per-exercise rest length, keyed by exercise id; null for older backups.
    val exerciseRestSeconds: Map<Long, Int>? = null,
    val timerVibrateEnabled: Boolean? = null,
    val keepScreenAwakeDuringWorkout: Boolean? = null,
    val backupReminderCadence: String? = null
)