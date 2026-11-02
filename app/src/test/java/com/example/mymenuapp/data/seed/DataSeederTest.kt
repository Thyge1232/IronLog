package com.example.mymenuapp.data.seed

import com.example.mymenuapp.data.local.Converters
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.MuscleCategory
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.defaultIncrementKg
import com.example.mymenuapp.data.models.toCategory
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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DataSeederTest {

    private val exerciseRepository = mockk<ExerciseRepository>(relaxed = true)
    private val programRepository = mockk<ProgramRepository>(relaxed = true)
    private val prefs = mockk<UserPreferencesRepository>(relaxed = true)
    private val converters = Converters()

    @Test
    fun `seedDatabaseIfEmpty skips everything when already seeded`() = runTest {
        coEvery { prefs.isDataSeeded() } returns true

        DataSeeder(exerciseRepository, programRepository, prefs).seedDatabaseIfEmpty()

        coVerify(exactly = 0) { exerciseRepository.seedExercises(any()) }
        coVerify(exactly = 0) { programRepository.saveFullProgram(any(), any()) }
        coVerify(exactly = 0) { prefs.markDataSeeded() }
    }

    @Test
    fun `seedDatabaseIfEmpty seeds exercises and programs on clean install`() = runTest {
        coEvery { prefs.isDataSeeded() } returns false
        every { exerciseRepository.allExercises } returns flowOf(emptyList())
        every { programRepository.allPrograms } returns flowOf(emptyList())
        coEvery { programRepository.saveFullProgram(any(), any()) } returns null
        coEvery { prefs.markDataSeeded() } just Runs

        DataSeeder(exerciseRepository, programRepository, prefs).seedDatabaseIfEmpty()

        coVerify(exactly = 1) { exerciseRepository.seedExercises(ExerciseSeedData.allTemplates) }
        coVerify(exactly = ProgramSeedData.allPreMadePrograms.size) {
            programRepository.saveFullProgram(any(), any())
        }
        coVerify(exactly = 1) { prefs.markDataSeeded() }
    }

    @Test
    fun `seedDatabaseIfEmpty seeds exercises when library is empty but programs exist`() = runTest {
        coEvery { prefs.isDataSeeded() } returns false
        every { exerciseRepository.allExercises } returns flowOf(emptyList())
        every { programRepository.allPrograms } returns flowOf(listOf(mockk(relaxed = true)))
        coEvery { prefs.markDataSeeded() } just Runs

        DataSeeder(exerciseRepository, programRepository, prefs).seedDatabaseIfEmpty()

        coVerify(exactly = 1) { exerciseRepository.seedExercises(ExerciseSeedData.allTemplates) }
        coVerify(exactly = 0) { programRepository.saveFullProgram(any(), any()) }
        coVerify(exactly = 1) { prefs.markDataSeeded() }
    }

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

    @Test
    fun `exercise seed templates have valid equipment and muscle group assignments`() {
        assertTrue(ExerciseSeedData.allTemplates.isNotEmpty())
        for (template in ExerciseSeedData.allTemplates) {
            assertTrue("Template name must not be blank", template.name.isNotBlank())
            assertTrue("Primary muscles must not be empty for ${template.name}", template.primaryMuscles.isNotEmpty())
            assertNotNull("Equipment type must be mapped for ${template.name}", template.equipment)
            assertTrue("Increment must be non-negative for ${template.name}", template.preferredIncrementKg >= 0f)
        }
    }

    @Test
    fun `equipment type mapping and converters round-trip correctly`() {
        for (type in EquipmentType.entries) {
            val encoded = converters.fromEquipmentType(type)
            assertEquals(type.name, encoded)
            val decoded = converters.toEquipmentType(encoded)
            assertEquals(type, decoded)
        }
        assertNull(converters.toEquipmentType(null))
        assertNull(converters.toEquipmentType("UNKNOWN_EQUIPMENT"))
    }

    @Test
    fun `equipment default increments follow domain conventions`() {
        assertEquals(2.0f, EquipmentType.DUMBBELL.defaultIncrementKg(), 0.0f)
        assertEquals(0.0f, EquipmentType.BODYWEIGHT.defaultIncrementKg(), 0.0f)
        assertEquals(2.5f, EquipmentType.BARBELL.defaultIncrementKg(), 0.0f)
        assertEquals(2.5f, EquipmentType.CABLE.defaultIncrementKg(), 0.0f)
        assertEquals(2.5f, EquipmentType.MACHINE.defaultIncrementKg(), 0.0f)
        assertEquals(2.5f, EquipmentType.KETTLEBELL.defaultIncrementKg(), 0.0f)
        assertEquals(2.5f, EquipmentType.BAND.defaultIncrementKg(), 0.0f)
    }

    @Test
    fun `muscle group mapping and category normalization function correctly`() {
        val muscles = listOf(MuscleGroup.CHEST, MuscleGroup.TRICEPS)
        val serialized = converters.fromMuscleGroupList(muscles)
        assertEquals("CHEST,TRICEPS", serialized)

        val deserialized = converters.toMuscleGroupList(serialized)
        assertEquals(muscles, deserialized)

        val withSpacesAndInvalid = converters.toMuscleGroupList(" CHEST , INVALID_MUSCLE , TRICEPS ")
        assertEquals(listOf(MuscleGroup.CHEST, MuscleGroup.TRICEPS), withSpacesAndInvalid)
        assertTrue(converters.toMuscleGroupList("").isEmpty())

        assertEquals(MuscleCategory.UPPER, MuscleGroup.CHEST.toCategory())
        assertEquals(MuscleCategory.UPPER, MuscleGroup.BACK.toCategory())
        assertEquals(MuscleCategory.UPPER, MuscleGroup.SHOULDERS.toCategory())
        assertEquals(MuscleCategory.UPPER, MuscleGroup.BICEPS.toCategory())
        assertEquals(MuscleCategory.UPPER, MuscleGroup.TRICEPS.toCategory())
        assertEquals(MuscleCategory.LEGS, MuscleGroup.QUADS.toCategory())
        assertEquals(MuscleCategory.LEGS, MuscleGroup.HAMSTRINGS.toCategory())
        assertEquals(MuscleCategory.LEGS, MuscleGroup.GLUTES.toCategory())
        assertEquals(MuscleCategory.LEGS, MuscleGroup.CALVES.toCategory())
        assertEquals(MuscleCategory.CORE, MuscleGroup.CORE.toCategory())
    }

    // DATA-06
    @Test
    fun `all seeded dumbbell exercises have 2kg preferred increment`() {
        val dumbbells = ExerciseSeedData.allTemplates.filter { it.equipment == EquipmentType.DUMBBELL }
        assertTrue("Expected dumbbell templates", dumbbells.isNotEmpty())
        for (exercise in dumbbells) {
            assertEquals("Dumbbell exercise '${exercise.name}' must have 2.0kg increment", 2.0f, exercise.preferredIncrementKg, 0.0f)
        }
    }
}
