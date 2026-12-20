package com.example.ironlog.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.ironlog.data.models.Exercise
import com.example.ironlog.data.models.ExerciseSlot
import com.example.ironlog.data.models.MuscleGroupTarget
import com.example.ironlog.data.models.PlannedExercise
import com.example.ironlog.data.models.PlannedWorkout
import com.example.ironlog.data.models.ProgramTemplate
import com.example.ironlog.data.models.SetInput
import com.example.ironlog.data.models.WorkoutDayTemplate

@Dao
interface BackupDao {
    // Export skips rows whose declared parent is gone, or restore rejects the whole file.
    @Query("SELECT * FROM exercises")              suspend fun getAllExercises(): List<Exercise>
    @Query("SELECT * FROM program_templates")      suspend fun getAllPrograms(): List<ProgramTemplate>
    @Query("SELECT * FROM workout_day_templates WHERE programId IN (SELECT id FROM program_templates)")
    suspend fun getAllDays(): List<WorkoutDayTemplate>
    @Query(
        """
        SELECT * FROM exercise_slots WHERE workoutDayId IN (
            SELECT id FROM workout_day_templates
            WHERE programId IN (SELECT id FROM program_templates)
        )
        """
    )
    suspend fun getAllSlots(): List<ExerciseSlot>
    @Query("SELECT * FROM planned_workouts")       suspend fun getAllWorkouts(): List<PlannedWorkout>
    @Query("SELECT * FROM planned_exercises WHERE workoutId IN (SELECT id FROM planned_workouts)")
    suspend fun getAllPlannedExercises(): List<PlannedExercise>
    @Query(
        """
        SELECT * FROM set_inputs WHERE plannedExerciseId IN (
            SELECT id FROM planned_exercises
            WHERE workoutId IN (SELECT id FROM planned_workouts)
        )
        """
    )
    suspend fun getAllSets(): List<SetInput>
    @Query("SELECT * FROM muscle_group_targets")   suspend fun getAllMuscleTargets(): List<MuscleGroupTarget>

    // REPLACE is idempotent and preserves explicit ids.
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertExercises(r: List<Exercise>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertPrograms(r: List<ProgramTemplate>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertDays(r: List<WorkoutDayTemplate>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertSlots(r: List<ExerciseSlot>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertWorkouts(r: List<PlannedWorkout>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertPlannedExercises(r: List<PlannedExercise>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertSets(r: List<SetInput>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertMuscleTargets(r: List<MuscleGroupTarget>)

    // Children are cleared before parents, even with foreign keys off during restore.
    @Query("DELETE FROM set_inputs")            suspend fun clearSets()
    @Query("DELETE FROM planned_exercises")     suspend fun clearPlannedExercises()
    @Query("DELETE FROM planned_workouts")      suspend fun clearWorkouts()
    @Query("DELETE FROM exercise_slots")        suspend fun clearSlots()
    @Query("DELETE FROM workout_day_templates") suspend fun clearDays()
    @Query("DELETE FROM program_templates")     suspend fun clearPrograms()
    @Query("DELETE FROM exercises")             suspend fun clearExercises()
    @Query("DELETE FROM muscle_group_targets")  suspend fun clearMuscleTargets()
}