package com.example.mymenuapp.data.repository

import androidx.room.withTransaction
import com.example.mymenuapp.data.local.AppDatabase
import com.example.mymenuapp.data.local.ExerciseDao
import com.example.mymenuapp.data.models.Exercise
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


    /** Gem fra editoren: felter formularen ikke redigerer (noter, slettemaerke) kopieres fra den gemte raekke. */
    suspend fun insertOrUpdateExercise(exercise: Exercise): Long {
        suspend fun execute(): Long {
            val stored = if (exercise.id != 0L) exerciseDao.getExerciseById(exercise.id) else null
            val merged = stored?.let { exercise.copy(notes = it.notes, isDeleted = it.isDeleted, isCustom = it.isCustom) } ?: exercise
            return exerciseDao.insertExercise(merged)
        }
        return if (db != null) db.withTransaction { execute() } else execute()
    }

    /** Opdaterer kun øvelsens faste opsætningsnote (Exercise.notes). */
    suspend fun updateExerciseNotes(exerciseId: Long, notes: String?) {
        val normalized = notes?.trim()?.takeIf { it.isNotEmpty() }
        suspend fun execute() {
            val stored = exerciseDao.getExerciseById(exerciseId) ?: return
            if (stored.notes == normalized) return
            exerciseDao.insertExercise(stored.copy(notes = normalized))
        }
        if (db != null) db.withTransaction { execute() } else execute()
    }

    /** Antal programmer øvelsen indgår i; til slette-dialogen. */
    suspend fun getExerciseUsageCount(id: Long): Int = exerciseDao.getExerciseUsageCount(id)

    /** Sand når mindst ét gennemført sæt hører til øvelsen. */
    suspend fun hasHistory(id: Long): Boolean = exerciseDao.getCompletedSetCount(id) > 0

    /** Blød sletning: rækken, historikken og programpladserne bevares; [restoreExercise] fortryder. */
    suspend fun softDeleteExercise(id: Long) {
        exerciseDao.softDeleteExercise(id)
    }

    suspend fun restoreExercise(id: Long) {
        exerciseDao.restoreExercise(id)
    }

    fun observeDistinctBrands(): Flow<List<String>> =
        exerciseDao.observeDistinctBrands().distinctUntilChanged()
}
