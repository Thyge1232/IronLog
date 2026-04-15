package com.example.mymenuapp.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.mymenuapp.data.models.Exercise
import kotlinx.coroutines.flow.Flow

@Dao
interface ExerciseDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercise(exercise: Exercise)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercises(exercises: List<Exercise>)

    // Vi henter kun de aktive øvelser til biblioteket
    @Query("SELECT * FROM exercises WHERE isDeleted = 0 ORDER BY name ASC")
    fun getAllExercises(): Flow<List<Exercise>>

    // Soft delete: Vi sletter aldrig rigtigt, vi markerer bare som slettet
    @Query("UPDATE exercises SET isDeleted = 1 WHERE id = :id")
    suspend fun softDeleteExercise(id: Long)

    @Query("SELECT * FROM exercises WHERE id = :id")
    suspend fun getExerciseById(id: Long): Exercise?

    // 🚀 NY: Slette-beskyttelse. Tjekker om øvelsen er brugt i PlannedExercise-tabellen.
    // Vi bruger denne i ViewModellen til at vise en advarsel før sletning.
    @Query("SELECT COUNT(*) FROM planned_exercises WHERE exerciseId = :exerciseId")
    suspend fun getExerciseUsageCount(exerciseId: Long): Int

    @Query("SELECT * FROM exercises WHERE isCustom = :isCustom AND isDeleted = 0")
    fun getCustomByCustomFlag(isCustom: Boolean = true): Flow<List<Exercise>>




}