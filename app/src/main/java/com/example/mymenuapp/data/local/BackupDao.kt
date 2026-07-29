package com.example.mymenuapp.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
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

@Dao
interface BackupDao {
    // ── READ ALL ──
    @Query("SELECT * FROM exercises")              suspend fun getAllExercises(): List<Exercise>
    @Query("SELECT * FROM program_templates")      suspend fun getAllPrograms(): List<ProgramTemplate>
    @Query("SELECT * FROM workout_day_templates")  suspend fun getAllDays(): List<WorkoutDayTemplate>
    @Query("SELECT * FROM exercise_slots")         suspend fun getAllSlots(): List<ExerciseSlot>
    @Query("SELECT * FROM planned_workouts")       suspend fun getAllWorkouts(): List<PlannedWorkout>
    @Query("SELECT * FROM planned_exercises")      suspend fun getAllPlannedExercises(): List<PlannedExercise>
    @Query("SELECT * FROM set_inputs")             suspend fun getAllSets(): List<SetInput>
    @Query("SELECT * FROM muscle_group_targets")   suspend fun getAllMuscleTargets(): List<MuscleGroupTarget>
    @Query("SELECT * FROM rpe_trend")              suspend fun getAllRpeTrends(): List<RpeTrend>
    @Query("SELECT * FROM deload_suggestions")     suspend fun getAllDeloadSuggestions(): List<DeloadSuggestion>
    @Query("SELECT * FROM deload_modifiers")       suspend fun getAllDeloadModifiers(): List<DeloadModifier>

    // ── INSERT (REPLACE = idempotent; eksplicit ID bevares) ──
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertExercises(r: List<Exercise>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertPrograms(r: List<ProgramTemplate>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertDays(r: List<WorkoutDayTemplate>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertSlots(r: List<ExerciseSlot>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertWorkouts(r: List<PlannedWorkout>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertPlannedExercises(r: List<PlannedExercise>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertSets(r: List<SetInput>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertMuscleTargets(r: List<MuscleGroupTarget>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertRpeTrends(r: List<RpeTrend>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertDeloadSuggestions(r: List<DeloadSuggestion>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertDeloadModifiers(r: List<DeloadModifier>)

    // ── CLEAR (children før parents, selvom FK er OFF under restore) ──
    @Query("DELETE FROM set_inputs")            suspend fun clearSets()
    @Query("DELETE FROM planned_exercises")     suspend fun clearPlannedExercises()
    @Query("DELETE FROM planned_workouts")      suspend fun clearWorkouts()
    @Query("DELETE FROM exercise_slots")        suspend fun clearSlots()
    @Query("DELETE FROM workout_day_templates") suspend fun clearDays()
    @Query("DELETE FROM program_templates")     suspend fun clearPrograms()
    @Query("DELETE FROM exercises")             suspend fun clearExercises()
    @Query("DELETE FROM muscle_group_targets")  suspend fun clearMuscleTargets()
    @Query("DELETE FROM rpe_trend")             suspend fun clearRpeTrends()
    @Query("DELETE FROM deload_suggestions")    suspend fun clearDeloadSuggestions()
    @Query("DELETE FROM deload_modifiers")      suspend fun clearDeloadModifiers()
}