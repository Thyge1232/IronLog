package com.example.mymenuapp.data.seed

import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.ProgramRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DataSeeder @Inject constructor(
    private val exerciseRepository: ExerciseRepository,
    private val programRepository: ProgramRepository
) {
    suspend fun seedDatabaseIfEmpty() {
        // 1. Seed øvelser
        if (exerciseRepository.allExercises.first().isEmpty()) {
            exerciseRepository.seedExercises(ExerciseSeedData.allTemplates)
        }

        // 2. Seed programmer der mangler (tjek på navn)
        val existingNames = programRepository.allPrograms.first()
            .map { it.name }
            .toSet()

        ProgramSeedData.allPreMadePrograms.forEach { (program, daysWithSlots) ->
            if (program.name !in existingNames) {
                programRepository.saveFullProgram(program, daysWithSlots)
            }
        }
    }
}