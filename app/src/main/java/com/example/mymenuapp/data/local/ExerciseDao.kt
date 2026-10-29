package com.example.mymenuapp.data.local

import androidx.room.Dao
import androidx.room.Ignore
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.mymenuapp.data.models.Exercise
import kotlinx.coroutines.flow.Flow

// SQLites bare-kolonne-regel: weight/reps tages fra netop den række, der bar MAX(createdAt).
// Ikke standard-SQL, men garanteret på appens database — "ret" den ikke til en window function.
private const val SQL_ALL_EXERCISES_WITH_LAST_PERFORMANCE = """
    SELECT
        e.*,
        latest.weight as lastWeight,
        latest.reps as lastReps,
        latest.maxCreatedAt as lastPerformedAt
    FROM exercises e
    LEFT JOIN (
        SELECT 
            pe.exerciseId,
            si.weight,
            si.reps,
            MAX(si.createdAt) as maxCreatedAt
        FROM set_inputs si
        JOIN planned_exercises pe ON si.plannedExerciseId = pe.id
        WHERE si.isCompleted = 1
        AND pe.isDeleted = 0
        GROUP BY pe.exerciseId
    ) latest ON e.id = latest.exerciseId
    WHERE e.isDeleted = 0
    ORDER BY e.name ASC
"""

@Dao
interface ExerciseDao {
    data class ExerciseWithMeta(
        @androidx.room.Embedded val exercise: Exercise,
        val lastWeight: Double?,
        val lastReps: Int?,
        // Epoch millis som SetInput.createdAt; default så testfixtures ikke brydes.
        val lastPerformedAt: Long? = null
    ) {
        @Ignore
        val hasLastPerformance: Boolean = lastWeight != null && lastReps != null
    }

    @Query(SQL_ALL_EXERCISES_WITH_LAST_PERFORMANCE)
    suspend fun getAllExercisesWithLastPerformance(): List<ExerciseWithMeta>

    // Samme projection; Room invaliderer på exercises/set_inputs/planned_exercises (#53).
    @Query(SQL_ALL_EXERCISES_WITH_LAST_PERFORMANCE)
    fun observeAllExercisesWithLastPerformance(): Flow<List<ExerciseWithMeta>>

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
    suspend fun insertExercise(exercise: Exercise): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercises(exercises: List<Exercise>): List<Long>

    @Query("SELECT * FROM exercises WHERE isDeleted = 0 ORDER BY name ASC")
    fun getAllExercises(): Flow<List<Exercise>>

    @Query("UPDATE exercises SET isDeleted = 0 WHERE id = :id")
    suspend fun restoreExercise(id: Long)

    // Antal programmer (ikke pladser): en øvelse på tre dage i ét program tæller 1.
    @Query(
        """
        SELECT COUNT(DISTINCT d.programId) FROM exercise_slots s
        JOIN workout_day_templates d ON d.id = s.workoutDayId
        WHERE s.exerciseId = :exerciseId
        """
    )
    suspend fun getExerciseUsageCount(exerciseId: Long): Int

    @Query(
        """
        SELECT COUNT(*) FROM set_inputs si
        JOIN planned_exercises pe ON si.plannedExerciseId = pe.id
        WHERE pe.exerciseId = :exerciseId AND si.isCompleted = 1
        """
    )
    suspend fun getCompletedSetCount(exerciseId: Long): Int

    @Query("SELECT * FROM exercises WHERE isCustom = :isCustom AND isDeleted = 0")
    fun getCustomByCustomFlag(isCustom: Boolean = true): Flow<List<Exercise>>
}