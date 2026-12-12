package com.example.mymenuapp.data.seed

import android.content.Context
import androidx.room.Room
import androidx.room.withTransaction
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.local.AppDatabase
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
import io.mockk.coVerifyOrder
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class DataSeederTest {

    private val exerciseRepository = mockk<ExerciseRepository>(relaxed = true)
    private val programRepository = mockk<ProgramRepository>(relaxed = true)
    private val prefs = mockk<UserPreferencesRepository>(relaxed = true)
    private val db = mockk<AppDatabase>(relaxed = true)
    private val testDispatcher = UnconfinedTestDispatcher()
    private val converters = Converters()

    private inline fun withMockedTransaction(
        crossinline onInsideTransaction: (Boolean) -> Unit = {},
        block: (DataSeeder) -> Unit
    ) {
        mockkStatic("androidx.room.RoomDatabaseKt")
        try {
            coEvery { db.withTransaction<Any?>(any()) } coAnswers {
                onInsideTransaction(true)
                try {
                    secondArg<suspend () -> Any?>().invoke()
                } finally {
                    onInsideTransaction(false)
                }
            }
            block(DataSeeder(exerciseRepository, programRepository, prefs, db, testDispatcher))
        } finally {
            unmockkStatic("androidx.room.RoomDatabaseKt")
        }
    }

    @Test
    fun `seedIfNeeded skips everything when already seeded`() = runTest {
        withMockedTransaction { seeder ->
            coEvery { prefs.isDataSeeded() } returns true

            seeder.seedIfNeeded()

            assertFalse(seeder.isSeedingInProgress.value)
            coVerify(exactly = 0) { db.withTransaction<Any?>(any()) }
            coVerify(exactly = 0) { exerciseRepository.seedExercises(any()) }
            coVerify(exactly = 0) { programRepository.saveFullProgram(any(), any()) }
            coVerify(exactly = 0) { prefs.markDataSeeded() }
        }
    }

    @Test
    fun `seedIfNeeded seeds exercises and programs on clean install with prefs outside transaction`() = runTest {
        var inTransaction = false
        var observedSeedingTrueInsideTx = false
        withMockedTransaction(onInsideTransaction = { inTransaction = it }) { seeder ->
            coEvery { prefs.isDataSeeded() } coAnswers {
                assertFalse("isDataSeeded must not run inside db.withTransaction", inTransaction)
                false
            }
            every { exerciseRepository.allExercises } returns flowOf(emptyList())
            every { programRepository.allPrograms } returns flowOf(emptyList())
            coEvery { exerciseRepository.seedExercises(any()) } coAnswers {
                observedSeedingTrueInsideTx = seeder.isSeedingInProgress.value
                emptyList()
            }
            coEvery { programRepository.saveFullProgram(any(), any()) } returns null
            coEvery { prefs.markDataSeeded() } coAnswers {
                assertFalse("markDataSeeded must not run inside db.withTransaction", inTransaction)
            }

            assertFalse(seeder.isSeedingInProgress.value)
            seeder.seedIfNeeded()

            assertTrue(observedSeedingTrueInsideTx)
            assertFalse(seeder.isSeedingInProgress.value)
            coVerifyOrder {
                prefs.isDataSeeded()
                db.withTransaction<Any?>(any())
                prefs.markDataSeeded()
            }
            coVerify(exactly = 1) { exerciseRepository.seedExercises(ExerciseSeedData.allTemplates) }
            coVerify(exactly = ProgramSeedData.allPreMadePrograms.size) {
                programRepository.saveFullProgram(any(), any())
            }
        }
    }

    @Test
    fun `seedIfNeeded seeds exercises when library is empty but programs exist`() = runTest {
        withMockedTransaction { seeder ->
            coEvery { prefs.isDataSeeded() } returns false
            every { exerciseRepository.allExercises } returns flowOf(emptyList())
            every { programRepository.allPrograms } returns flowOf(listOf(mockk(relaxed = true)))
            coEvery { prefs.markDataSeeded() } just Runs

            seeder.seedIfNeeded()

            coVerify(exactly = 1) { exerciseRepository.seedExercises(ExerciseSeedData.allTemplates) }
            coVerify(exactly = 0) { programRepository.saveFullProgram(any(), any()) }
            coVerify(exactly = 1) { prefs.markDataSeeded() }
            assertFalse(seeder.isSeedingInProgress.value)
        }
    }

    // K3:DATA-15
    @Test
    fun `programs seed even when the exercise library is already populated`() = runTest {
        withMockedTransaction { seeder ->
            coEvery { prefs.isDataSeeded() } returns false
            every { exerciseRepository.allExercises } returns flowOf(listOf(Exercise(name = "Squat")))
            every { programRepository.allPrograms } returns flowOf(emptyList())
            coEvery { programRepository.saveFullProgram(any(), any()) } returns null
            coEvery { prefs.markDataSeeded() } just Runs

            seeder.seedIfNeeded()

            coVerify(exactly = 0) { exerciseRepository.seedExercises(any()) }
            coVerify(exactly = ProgramSeedData.allPreMadePrograms.size) {
                programRepository.saveFullProgram(any(), any())
            }
            coVerify(exactly = 1) { prefs.markDataSeeded() }
            assertFalse(seeder.isSeedingInProgress.value)
        }
    }

    @Test
    fun `seedIfNeeded resets isSeedingInProgress in finally on exception and rethrows CancellationException`() = runTest {
        withMockedTransaction { seeder ->
            coEvery { prefs.isDataSeeded() } returns false
            every { exerciseRepository.allExercises } returns flowOf(emptyList())
            coEvery { exerciseRepository.seedExercises(any()) } throws CancellationException("cancelled")

            val thrown = runCatching { seeder.seedIfNeeded() }.exceptionOrNull()

            assertTrue(thrown is CancellationException)
            assertFalse(seeder.isSeedingInProgress.value)
            coVerify(exactly = 0) { prefs.markDataSeeded() }
        }
    }

    @Test
    fun `seedIfNeeded rolls back SQLite inserts when failure occurs before commit`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val realDb = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val realExerciseRepo = ExerciseRepository(realDb.exerciseDao(), realDb)
            val failingProgramRepo = mockk<ProgramRepository>(relaxed = true)
            every { failingProgramRepo.allPrograms } returns flowOf(emptyList())
            coEvery { failingProgramRepo.saveFullProgram(any(), any()) } throws IllegalStateException("SQLite write error")
            coEvery { prefs.isDataSeeded() } returns false
            val seeder = DataSeeder(realExerciseRepo, failingProgramRepo, prefs, realDb, testDispatcher)

            val thrown = runCatching { seeder.seedIfNeeded() }.exceptionOrNull()

            assertTrue(thrown is IllegalStateException)
            assertTrue(
                "Exercises inserted before failure must be rolled back",
                realDb.exerciseDao().getAllExercises().first().isEmpty()
            )
            coVerify(exactly = 0) { prefs.markDataSeeded() }
            assertFalse(seeder.isSeedingInProgress.value)
        } finally {
            realDb.close()
        }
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
