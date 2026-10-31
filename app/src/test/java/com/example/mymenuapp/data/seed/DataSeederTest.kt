package com.example.mymenuapp.data.seed

import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.ProgramRepository
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Test

class DataSeederTest {

    private val exerciseRepository = mockk<ExerciseRepository>(relaxed = true)
    private val programRepository = mockk<ProgramRepository>(relaxed = true)
    private val prefs = mockk<UserPreferencesRepository>(relaxed = true)

    // K3:DATA-15
    @Test
    fun `programs seed even when the exercise library is already populated`() = runTest {
        coEvery { prefs.isDataSeeded() } returns false
        every { exerciseRepository.allExercises } returns flowOf(listOf(Exercise(name = "Squat")))
        every { programRepository.allPrograms } returns flowOf(emptyList())
        coEvery { programRepository.saveFullProgram(any(), any()) } returns null
        coEvery { prefs.markDataSeeded() } just Runs

        DataSeeder(exerciseRepository, programRepository, prefs).seedDatabaseIfEmpty()

        coVerify(exactly = 0) { exerciseRepository.seedExercises(any()) }
        coVerify(exactly = ProgramSeedData.allPreMadePrograms.size) {
            programRepository.saveFullProgram(any(), any())
        }
        coVerify(exactly = 1) { prefs.markDataSeeded() }
    }
}
