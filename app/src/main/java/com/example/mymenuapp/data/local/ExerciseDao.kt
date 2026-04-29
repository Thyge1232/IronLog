package com.example.mymenuapp.data.local

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Ignore
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.mymenuapp.data.models.Exercise
import kotlinx.coroutines.flow.Flow

@Dao
interface ExerciseDao {

    data class ExerciseWithMeta(
        @Embedded val exercise: Exercise,
        val lastWeight: Double?,
        val lastReps: Int?
    ) {
        @Ignore
        val hasLastPerformance: Boolean = lastWeight != null && lastReps != null    }

    @Query("""
        SELECT 
            e.*,
            (SELECT si.weight 
             FROM set_inputs si
             JOIN planned_exercises pe ON si.plannedExerciseId = pe.id
             WHERE pe.exerciseId = e.id AND si.isCompleted = 1
             ORDER BY si.createdAt DESC LIMIT 1) as lastWeight,
            (SELECT si.reps 
             FROM set_inputs si
             JOIN planned_exercises pe ON si.plannedExerciseId = pe.id
             WHERE pe.exerciseId = e.id AND si.isCompleted = 1
             ORDER BY si.createdAt DESC LIMIT 1) as lastReps
        FROM exercises e
        WHERE e.isDeleted = 0
        ORDER BY e.name ASC
    """)
    fun getAllExercisesWithLastPerformance(): Flow<List<ExerciseWithMeta>>

    @Query("SELECT * FROM exercises WHERE id = :id")
    suspend fun getExerciseById(id: Long): Exercise?

    @Query("UPDATE exercises SET isDeleted = 1 WHERE id = :id")
    suspend fun softDeleteExercise(id: Long)

    @Query("SELECT * FROM exercises WHERE isCustom = 1 AND isDeleted = 0")
    fun getCustomExercises(): Flow<List<Exercise>>

    @Query("SELECT * FROM exercises WHERE id IN (:ids)")
    suspend fun getExercisesByIds(ids: List<Long>): List<Exercise>

    @Query("SELECT * FROM exercises WHERE id IN (:ids)")
    suspend fun getExercisesByIds(ids: Set<Long>): List<Exercise>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercise(exercise: Exercise)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercises(exercises: List<Exercise>)

    @Query("SELECT * FROM exercises WHERE isDeleted = 0 ORDER BY name ASC")
    fun getAllExercises(): Flow<List<Exercise>>

    @Query("SELECT COUNT(*) FROM planned_exercises WHERE exerciseId = :exerciseId")
    suspend fun getExerciseUsageCount(exerciseId: Long): Int

    @Query("SELECT * FROM exercises WHERE isCustom = :isCustom AND isDeleted = 0")
    fun getCustomByCustomFlag(isCustom: Boolean = true): Flow<List<Exercise>>
}