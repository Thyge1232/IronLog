package com.example.mymenuapp.data.backup

import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.ExerciseSlot
import com.example.mymenuapp.data.models.MuscleGroupTarget
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.data.models.WorkoutDayTemplate
import kotlinx.serialization.Serializable

@Serializable
data class BackupPayload(
    val formatVersion: Int = 1,
    val exportedAtMillis: Long = 0L,
    val dbVersion: Int = 32,
    // PR-16: defaultCues / movementPattern / sledWeightKg were dropped from Exercise in v40.
    // Older files still carry them; ignoreUnknownKeys lets those decode unchanged.
    val exercises: List<Exercise> = emptyList(),
    val programs: List<ProgramTemplate> = emptyList(),
    val days: List<WorkoutDayTemplate> = emptyList(),
    val slots: List<ExerciseSlot> = emptyList(),
    val workouts: List<PlannedWorkout> = emptyList(),
    val plannedExercises: List<PlannedExercise> = emptyList(),
    val sets: List<SetInput> = emptyList(),
    val muscleTargets: List<MuscleGroupTarget> = emptyList(),
    // AC2: rpeTrends / deloadSuggestions / deloadModifiers were dropped here in v38.
    // Older files still carry them; ignoreUnknownKeys lets those decode unchanged.
    val preferences: PreferencesSnapshot = PreferencesSnapshot()
)

@Serializable
data class PreferencesSnapshot(
    // AC9: barbellWeight was removed in v39; older files still carry it and are decoded
    // through ignoreUnknownKeys.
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
    /** Per-exercise rest length, keyed by exercise id; null for backups written before it existed. */
    val exerciseRestSeconds: Map<Long, Int>? = null,
    val timerVibrateEnabled: Boolean? = null,
    val keepScreenAwakeDuringWorkout: Boolean? = null,
    val backupReminderCadence: String? = null
)