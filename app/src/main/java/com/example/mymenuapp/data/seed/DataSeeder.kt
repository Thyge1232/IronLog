package com.example.mymenuapp.data.seed

import androidx.room.withTransaction
import com.example.mymenuapp.data.local.AppDatabase
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.ProgramRepository
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

@Singleton
class DataSeeder @Inject constructor(
    private val exerciseRepository: ExerciseRepository,
    private val programRepository: ProgramRepository,
    private val prefs: UserPreferencesRepository,
    private val db: AppDatabase,
    @Named("io_dispatcher") private val ioDispatcher: CoroutineDispatcher
) {
    private val _isSeedingInProgress = MutableStateFlow(false)
    val isSeedingInProgress: StateFlow<Boolean> = _isSeedingInProgress.asStateFlow()

    /** Seeds once per install; SQLite writes stay atomic while DataStore stays outside the lock. */
    suspend fun seedIfNeeded() = withContext(ioDispatcher) {
        if (prefs.isDataSeeded()) return@withContext
        _isSeedingInProgress.value = true
        try {
            db.withTransaction {
                if (exerciseRepository.allExercises.first().isEmpty()) {
                    exerciseRepository.seedExercises(ExerciseSeedData.allTemplates)
                }
                // Programs seed on their own (K3:DATA-15): an exercise library that is not empty
                // says nothing about whether the program list is.
                if (programRepository.allPrograms.first().isEmpty()) {
                    ProgramSeedData.allPreMadePrograms.forEach { (program, daysWithSlots) ->
                        programRepository.saveFullProgram(program, daysWithSlots)
                    }
                }
            }
            prefs.markDataSeeded()
        } catch (e: CancellationException) {
            throw e
        } finally {
            _isSeedingInProgress.value = false
        }
    }
}