package com.example.ironlog.data.repository

import androidx.room.withTransaction
import com.example.ironlog.data.local.AppDatabase
import com.example.ironlog.data.local.ExerciseDao
import com.example.ironlog.data.models.Exercise
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ExerciseRepository @Inject constructor(
    private val exerciseDao: ExerciseDao,
    private val db: AppDatabase?
) {
    constructor(exerciseDao: ExerciseDao) : this(exerciseDao, null)

    suspend fun getAllExercisesWithPerformance(): List<ExerciseDao.ExerciseWithMeta> {
        return exerciseDao.getAllExercisesWithLastPerformance()
    }

    val allExercisesWithPerformance: Flow<List<ExerciseDao.ExerciseWithMeta>> =
        exerciseDao.observeAllExercisesWithLastPerformance().distinctUntilChanged()

    val allExercises: Flow<List<Exercise>> = exerciseDao.getAllExercises().distinctUntilChanged()

    suspend fun getExercisesByIds(ids: Set<Long>): List<Exercise> =
        exerciseDao.getExercisesByIds(ids)

    suspend fun getExerciseById(id: Long): Exercise? =
        exerciseDao.getExerciseById(id)

    suspend fun seedExercises(exercises: List<Exercise>) =
        exerciseDao.insertExercises(exercises)


    // Save from the editor: fields the form does not edit (notes, deletion marker) are copied from the stored row.
    suspend fun insertOrUpdateExercise(exercise: Exercise): Long {
        suspend fun execute(): Long {
            val stored = if (exercise.id != 0L) exerciseDao.getExerciseById(exercise.id) else null
            val merged = stored?.let { exercise.copy(notes = it.notes, isDeleted = it.isDeleted, isCustom = it.isCustom) } ?: exercise
            return exerciseDao.insertExercise(merged)
        }
        return if (db != null) db.withTransaction { execute() } else execute()
    }

    // Updates only the exercise's fixed setup note (Exercise.notes).
    suspend fun updateExerciseNotes(exerciseId: Long, notes: String?) {
        val normalized = notes?.trim()?.takeIf { it.isNotEmpty() }
        suspend fun execute() {
            val stored = exerciseDao.getExerciseById(exerciseId) ?: return
            if (stored.notes == normalized) return
            exerciseDao.insertExercise(stored.copy(notes = normalized))
        }
        if (db != null) db.withTransaction { execute() } else execute()
    }

    // Number of programs the exercise belongs to; for the delete dialog.
    suspend fun getExerciseUsageCount(id: Long): Int = exerciseDao.getExerciseUsageCount(id)

    // True when at least one completed set belongs to the exercise.
    suspend fun hasHistory(id: Long): Boolean = exerciseDao.getCompletedSetCount(id) > 0

    // Soft delete: the row, history and program slots remain; [restoreExercise] undoes it.
    suspend fun softDeleteExercise(id: Long) {
        exerciseDao.softDeleteExercise(id)
    }

    suspend fun restoreExercise(id: Long) {
        exerciseDao.restoreExercise(id)
    }

    fun observeDistinctBrands(): Flow<List<String>> =
        exerciseDao.observeDistinctBrands().distinctUntilChanged()
}
