package com.example.mymenuapp.data.seed

import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.ProgramRepository
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DataSeeder @Inject constructor(
    private val exerciseRepository: ExerciseRepository,
    private val programRepository: ProgramRepository,
    private val prefs: UserPreferencesRepository
) {
    /** Seeds once per install; an install that already has exercises counts as seeded. */
    suspend fun seedDatabaseIfEmpty() {
        if (prefs.isDataSeeded()) return

        if (exerciseRepository.allExercises.first().isEmpty()) {
            exerciseRepository.seedExercises(ExerciseSeedData.allTemplates)
        }
        // Programs seed on their own (K3:DATA-15): an exercise library that is not empty says
        // nothing about whether the program list is.
        if (programRepository.allPrograms.first().isEmpty()) {
            ProgramSeedData.allPreMadePrograms.forEach { (program, daysWithSlots) ->
                programRepository.saveFullProgram(program, daysWithSlots)
            }
        }
        prefs.markDataSeeded()
    }
}