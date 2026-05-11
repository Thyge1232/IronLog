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

    // ✅ O(N+M) scanning via MAX(createdAt) subquery.
// Kompatibel med SQLite 3.22+ (API 28+). Ingen ROW_NUMBER() crash-risiko.
// Sikrer at lastWeight og lastReps stammer fra det SAMME nyeste sæt.
// I ExerciseDao.kt

    // 🛠 FIX BUG 4: Fjern 'Flow' wrapperen og tilføj 'suspend'
    @Query("""
    SELECT
        e.*,
        latest.weight as lastWeight,
        latest.reps as lastReps
    FROM exercises e
    LEFT JOIN (
        SELECT
            pe.exerciseId,
            si.weight,
            si.reps
        FROM set_inputs si
        JOIN planned_exercises pe ON si.plannedExerciseId = pe.id
INNER JOIN (
    SELECT pe2.exerciseId, MAX(si2.createdAt) as maxDate, MAX(si2.id) as maxId
    FROM set_inputs si2
    JOIN planned_exercises pe2 ON si2.plannedExerciseId = pe2.id
    WHERE si2.isCompleted = 1 AND pe2.isDeleted = 0
    GROUP BY pe2.exerciseId
) grouped ON pe.exerciseId = grouped.exerciseId
    AND si.createdAt = grouped.maxDate
    AND si.id = grouped.maxId
        WHERE si.isCompleted = 1
    ) latest ON e.id = latest.exerciseId
    WHERE e.isDeleted = 0
    ORDER BY e.name ASC
""")
    suspend fun getAllExercisesWithLastPerformance(): List<ExerciseWithMeta>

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