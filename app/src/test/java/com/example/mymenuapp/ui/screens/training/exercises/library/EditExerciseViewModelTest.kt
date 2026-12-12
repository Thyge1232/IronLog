package com.example.mymenuapp.ui.screens.training.exercises.library

import androidx.lifecycle.SavedStateHandle
import com.example.mymenuapp.data.local.ExerciseDao
import com.example.mymenuapp.data.local.ExerciseDao.ExerciseWithMeta
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.testutil.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class EditExerciseViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val exerciseRepository = mockk<ExerciseRepository>()
    private val exerciseDao = mockk<ExerciseDao>()
    private val savedStateHandle = SavedStateHandle()
    private lateinit var viewModel: EditExerciseViewModel

    @Before
    fun setUp() {
        every { exerciseRepository.observeDistinctBrands() } returns flowOf(emptyList())
        coEvery { exerciseRepository.getExerciseUsageCount(any()) } returns 0
        coEvery { exerciseRepository.getAllExercisesWithPerformance() } returns emptyList()
        coEvery { exerciseDao.getCompletedSetCount(any()) } returns 0
        viewModel = EditExerciseViewModel(exerciseRepository, savedStateHandle, exerciseDao)
    }

    private fun existingExercise(
        primaryMuscles: List<MuscleGroup> = listOf(MuscleGroup.CHEST),
        secondaryMuscles: List<MuscleGroup> = listOf(MuscleGroup.TRICEPS)
    ) = Exercise(
        id = 5L,
        name = "Bench Press",
        primaryMuscles = primaryMuscles,
        secondaryMuscles = secondaryMuscles,
        isCustom = false,
        equipment = EquipmentType.BARBELL,
        brand = "Rogue",
        preferredIncrementKg = 2.5f
    )

    @Test
    fun `loading a new exercise (id -1) starts blank and marks it as custom`() {
        viewModel.loadExercise(-1L)

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertTrue(state.originalIsCustom)
        assertEquals("", state.name)
    }

    @Test
    fun `loading an existing exercise populates state and excludes the primary muscle from secondaries`() {
        // Primary muscle appears in both lists on the source data — the ViewModel must
        // de-duplicate it out of secondaryMuscles rather than showing it in both places.
        val exercise = existingExercise(
            primaryMuscles = listOf(MuscleGroup.CHEST),
            secondaryMuscles = listOf(MuscleGroup.CHEST, MuscleGroup.TRICEPS)
        )
        coEvery { exerciseRepository.getExerciseById(5L) } returns exercise

        viewModel.loadExercise(5L)

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals("Bench Press", state.name)
        assertEquals(MuscleGroup.CHEST, state.primaryMuscle)
        assertEquals(setOf(MuscleGroup.TRICEPS), state.secondaryMuscles)
        assertFalse(state.originalIsCustom)
        assertEquals(2.5f, state.preferredIncrementKg, 0f)
        assertEquals(2.5f, state.originalPreferredIncrementKg, 0f)
    }

    @Test
    fun `loading a two-primary exercise keeps the second primary out of the secondaries`() {
        coEvery { exerciseRepository.getExerciseById(5L) } returns existingExercise(
            primaryMuscles = listOf(MuscleGroup.BACK, MuscleGroup.HAMSTRINGS),
            secondaryMuscles = listOf(MuscleGroup.GLUTES, MuscleGroup.BACK)
        )

        viewModel.loadExercise(5L)

        val state = viewModel.uiState.value
        assertEquals(MuscleGroup.BACK, state.primaryMuscle)
        assertEquals(listOf(MuscleGroup.HAMSTRINGS), state.extraPrimaryMuscles)
        assertEquals(setOf(MuscleGroup.GLUTES), state.secondaryMuscles)
    }

    @Test
    fun `saving a two-primary exercise keeps both primary muscles`() {
        coEvery { exerciseRepository.getExerciseById(5L) } returns existingExercise(
            primaryMuscles = listOf(MuscleGroup.BACK, MuscleGroup.HAMSTRINGS),
            secondaryMuscles = listOf(MuscleGroup.GLUTES)
        )
        val captured = slot<Exercise>()
        coEvery { exerciseRepository.insertOrUpdateExercise(capture(captured)) } returns 5L
        viewModel.loadExercise(5L)
        viewModel.updateName("Bench Press")

        viewModel.saveExercise()

        assertEquals(
            listOf(MuscleGroup.BACK, MuscleGroup.HAMSTRINGS),
            captured.captured.primaryMuscles
        )
        assertEquals(listOf(MuscleGroup.GLUTES), captured.captured.secondaryMuscles)
    }

    @Test
    fun `tapping the second primary muscle deselects it instead of adding a secondary`() {
        coEvery { exerciseRepository.getExerciseById(5L) } returns existingExercise(
            primaryMuscles = listOf(MuscleGroup.BACK, MuscleGroup.HAMSTRINGS),
            secondaryMuscles = emptyList()
        )
        viewModel.loadExercise(5L)

        viewModel.togglePrimary(MuscleGroup.HAMSTRINGS)

        val state = viewModel.uiState.value
        assertEquals(MuscleGroup.BACK, state.primaryMuscle)
        assertTrue(state.extraPrimaryMuscles.isEmpty())
        assertTrue(state.secondaryMuscles.isEmpty())
    }

    @Test
    fun `a full primary row ignores a third muscle and promotes nothing`() {
        coEvery { exerciseRepository.getExerciseById(5L) } returns existingExercise(
            primaryMuscles = listOf(MuscleGroup.BACK, MuscleGroup.HAMSTRINGS),
            secondaryMuscles = listOf(MuscleGroup.GLUTES)
        )
        viewModel.loadExercise(5L)

        viewModel.togglePrimary(MuscleGroup.QUADS)

        val state = viewModel.uiState.value
        assertEquals(MuscleGroup.BACK, state.primaryMuscle)
        assertEquals(listOf(MuscleGroup.HAMSTRINGS), state.extraPrimaryMuscles)
        assertEquals(setOf(MuscleGroup.GLUTES), state.secondaryMuscles)
    }

    @Test
    fun `changing the weight step keeps the equipment default as the brand default`() {
        coEvery { exerciseRepository.getExerciseById(5L) } returns existingExercise()
        viewModel.loadExercise(5L)

        viewModel.setPreferredIncrement(5f)

        val state = viewModel.uiState.value
        assertEquals(5f, state.preferredIncrementKg, 0f)
        assertEquals(2.5f, state.originalPreferredIncrementKg, 0f)
    }

    @Test
    fun `a saved increment above the equipment default loads as an override, not the brand default`() {
        coEvery { exerciseRepository.getExerciseById(5L) } returns existingExercise().copy(
            equipment = EquipmentType.MACHINE,
            preferredIncrementKg = 5f
        )

        viewModel.loadExercise(5L)

        val state = viewModel.uiState.value
        assertEquals(5f, state.preferredIncrementKg, 0f)
        assertEquals(2.5f, state.originalPreferredIncrementKg, 0f)
    }

    @Test
    fun `an equipment default becomes the baseline instead of an override`() {
        viewModel.setEquipment(EquipmentType.DUMBBELL)

        assertEquals(2f, viewModel.uiState.value.originalPreferredIncrementKg, 0f)
    }

    @Test
    fun `switching equipment replaces a stale baseline with the new default`() {
        coEvery { exerciseRepository.getExerciseById(5L) } returns existingExercise()
        viewModel.loadExercise(5L)
        viewModel.setPreferredIncrement(5f)

        viewModel.setEquipment(EquipmentType.DUMBBELL)

        assertEquals(2f, viewModel.uiState.value.originalPreferredIncrementKg, 0f)
    }

    @Test
    fun `loading an exercise that no longer exists reports an error`() {
        coEvery { exerciseRepository.getExerciseById(5L) } returns null

        viewModel.loadExercise(5L)

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals("Exercise not found", state.errorMessage)
    }

    // STATE-06
    @Test
    fun `loadExercise handles database failure gracefully`() {
        coEvery { exerciseRepository.getExerciseById(5L) } throws RuntimeException("DB error")

        viewModel.loadExercise(5L)

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals("Failed to load: DB error", state.errorMessage)
    }

    @Test
    fun `setting equipment to the same type again toggles it off without changing the increment`() {
        viewModel.setEquipment(EquipmentType.DUMBBELL)
        viewModel.setPreferredIncrement(4f)

        viewModel.setEquipment(EquipmentType.DUMBBELL) // toggle off

        val state = viewModel.uiState.value
        assertNull(state.equipment)
        assertEquals(4f, state.preferredIncrementKg, 0f)
    }

    @Test
    fun `picking a new equipment type from none uses that type's default increment`() {
        viewModel.setEquipment(EquipmentType.DUMBBELL)

        assertEquals(2.0f, viewModel.uiState.value.preferredIncrementKg, 0f)
    }

    @Test
    fun `switching to bodyweight always zeroes the increment`() {
        viewModel.setEquipment(EquipmentType.BARBELL)
        viewModel.setPreferredIncrement(5f)

        viewModel.setEquipment(EquipmentType.BODYWEIGHT)

        assertEquals(0f, viewModel.uiState.value.preferredIncrementKg, 0f)
    }

    @Test
    fun `switching between two non-bodyweight equipment types keeps a custom increment`() {
        // A deliberately customized increment must survive an equipment swap between two
        // "normal" types — it should only ever be reset by the zero or none-selected cases.
        viewModel.setEquipment(EquipmentType.BARBELL)
        viewModel.setPreferredIncrement(1.25f)

        viewModel.setEquipment(EquipmentType.MACHINE)

        assertEquals(1.25f, viewModel.uiState.value.preferredIncrementKg, 0f)
    }

    @Test
    fun `setting equipment to non-machine or non-cable type resets brand to empty string`() {
        viewModel.setEquipment(EquipmentType.MACHINE)
        viewModel.setBrand("Hammer Strength")

        viewModel.setEquipment(EquipmentType.BARBELL)

        assertEquals("", viewModel.uiState.value.brand)
    }

    @Test
    fun `toggling equipment off resets brand to empty string`() {
        viewModel.setEquipment(EquipmentType.CABLE)
        viewModel.setBrand("Technogym")

        viewModel.setEquipment(EquipmentType.CABLE) // toggle off to null

        assertEquals("", viewModel.uiState.value.brand)
    }

    @Test
    fun `switching between machine and cable preserves brand`() {
        viewModel.setEquipment(EquipmentType.MACHINE)
        viewModel.setBrand("Gym80")

        viewModel.setEquipment(EquipmentType.CABLE)

        assertEquals("Gym80", viewModel.uiState.value.brand)
    }

    @Test
    fun `switching away from machine clears the brand and warns about it`() {
        viewModel.setEquipment(EquipmentType.MACHINE)
        viewModel.setBrand("Hammer Strength")

        viewModel.setEquipment(EquipmentType.BARBELL)

        val state = viewModel.uiState.value
        assertEquals("", state.brand)
        assertNotNull(state.noticeMessage)
    }

    @Test
    fun `clearing an empty brand does not warn`() {
        viewModel.setEquipment(EquipmentType.MACHINE)

        viewModel.setEquipment(EquipmentType.BARBELL)

        assertNull(viewModel.uiState.value.noticeMessage)
    }

    @Test
    fun `consuming the brand notice clears it`() {
        viewModel.setEquipment(EquipmentType.MACHINE)
        viewModel.setBrand("Hammer Strength")
        viewModel.setEquipment(EquipmentType.BARBELL)

        viewModel.consumeNotice()

        assertNull(viewModel.uiState.value.noticeMessage)
    }

    @Test
    fun `setting the primary muscle removes it from the secondary muscle set`() {
        viewModel.toggleSecondary(MuscleGroup.SHOULDERS)
        viewModel.toggleSecondary(MuscleGroup.TRICEPS)

        viewModel.togglePrimary(MuscleGroup.SHOULDERS)

        val state = viewModel.uiState.value
        assertEquals(MuscleGroup.SHOULDERS, state.primaryMuscle)
        assertEquals(setOf(MuscleGroup.TRICEPS), state.secondaryMuscles)
    }

    @Test
    fun `saving with a blank name fails validation without calling the repository`() {
        viewModel.updateName("   ")
        viewModel.togglePrimary(MuscleGroup.CHEST)

        val accepted = viewModel.saveExercise()

        assertFalse(accepted)
        assertTrue(viewModel.uiState.value.showValidationErrors)
        coVerify(exactly = 0) { exerciseRepository.insertOrUpdateExercise(any()) }
    }

    @Test
    fun `saving with no primary muscle fails validation`() {
        viewModel.updateName("Squat")

        val accepted = viewModel.saveExercise()

        assertFalse(accepted)
        assertTrue(viewModel.uiState.value.showValidationErrors)
    }

    @Test
    fun `saving a valid new exercise trims the name, nulls a blank brand, and marks it custom`() {
        val captured = slot<Exercise>()
        coEvery { exerciseRepository.insertOrUpdateExercise(capture(captured)) } returns 42L

        viewModel.updateName("  Squat  ")
        viewModel.togglePrimary(MuscleGroup.QUADS)
        viewModel.setBrand("   ")

        val accepted = viewModel.saveExercise()

        assertTrue(accepted)
        assertEquals("Squat", captured.captured.name)
        assertNull(captured.captured.brand)
        assertTrue(captured.captured.isCustom)
        assertEquals(0L, captured.captured.id) // -1L sentinel maps to 0L (Room auto-generate)
        assertTrue(viewModel.uiState.value.isSaved)
    }

    @Test
    fun `saving an existing exercise preserves its original isCustom flag`() {
        val exercise = existingExercise()
        coEvery { exerciseRepository.getExerciseById(5L) } returns exercise
        val captured = slot<Exercise>()
        coEvery { exerciseRepository.insertOrUpdateExercise(capture(captured)) } returns 5L
        viewModel.loadExercise(5L)
        viewModel.updateName("Bench Press")

        viewModel.saveExercise()

        assertFalse(captured.captured.isCustom) // was a built-in exercise, must stay one
        assertEquals(5L, captured.captured.id)
    }

    @Test
    fun `primary row takes two muscles and ignores the third`() {
        viewModel.loadExercise(-1L)

        viewModel.togglePrimary(MuscleGroup.CHEST)
        viewModel.togglePrimary(MuscleGroup.SHOULDERS)
        viewModel.togglePrimary(MuscleGroup.TRICEPS)

        val state = viewModel.uiState.value
        assertEquals(MuscleGroup.CHEST, state.primaryMuscle)
        assertEquals(listOf(MuscleGroup.SHOULDERS), state.extraPrimaryMuscles)
    }

    @Test
    fun `removing the primary muscle never promotes a secondary`() {
        viewModel.loadExercise(-1L)
        viewModel.togglePrimary(MuscleGroup.CHEST)
        viewModel.toggleSecondary(MuscleGroup.TRICEPS)

        viewModel.togglePrimary(MuscleGroup.CHEST)

        val state = viewModel.uiState.value
        assertNull(state.primaryMuscle)
        assertEquals(setOf(MuscleGroup.TRICEPS), state.secondaryMuscles)
    }

    @Test
    fun `secondary row takes two muscles, ignores the third and removes on second tap`() {
        viewModel.loadExercise(-1L)
        viewModel.togglePrimary(MuscleGroup.CHEST)

        viewModel.toggleSecondary(MuscleGroup.TRICEPS)
        viewModel.toggleSecondary(MuscleGroup.SHOULDERS)
        viewModel.toggleSecondary(MuscleGroup.BICEPS)
        assertEquals(setOf(MuscleGroup.TRICEPS, MuscleGroup.SHOULDERS), viewModel.uiState.value.secondaryMuscles)

        viewModel.toggleSecondary(MuscleGroup.TRICEPS)
        assertEquals(setOf(MuscleGroup.SHOULDERS), viewModel.uiState.value.secondaryMuscles)
        assertEquals(MuscleGroup.CHEST, viewModel.uiState.value.primaryMuscle)
    }

    @Test
    fun `a secondary muscle picked as primary leaves the secondary row`() {
        viewModel.loadExercise(-1L)
        viewModel.toggleSecondary(MuscleGroup.TRICEPS)

        viewModel.togglePrimary(MuscleGroup.TRICEPS)

        val state = viewModel.uiState.value
        assertEquals(MuscleGroup.TRICEPS, state.primaryMuscle)
        assertTrue(state.secondaryMuscles.isEmpty())
    }

    // R9:DS-012 / #125.3 — ingen bekræftelse: slet straks og send id og navn tilbage til Undo.
    @Test
    fun `delete is immediate, soft and handed back to the library for undo`() {
        coEvery { exerciseRepository.getExerciseById(5L) } returns existingExercise()
        coEvery { exerciseRepository.softDeleteExercise(5L) } returns Unit
        viewModel.loadExercise(5L)
        viewModel.setBrand("Watson")

        viewModel.deleteExercise()

        assertEquals(
            LibraryDeleteRequest(5L, "Bench Press"),
            viewModel.uiState.value.deletedExercise
        )
        assertFalse("en slettet øvelse har intet at gemme", viewModel.uiState.value.isDirty)
        coVerify(exactly = 1) { exerciseRepository.softDeleteExercise(5L) }
    }

    @Test
    fun `undo restores the deleted exercise and clears the offer`() {
        coEvery { exerciseRepository.getExerciseById(5L) } returns existingExercise()
        coEvery { exerciseRepository.softDeleteExercise(5L) } returns Unit
        coEvery { exerciseRepository.restoreExercise(5L) } returns Unit
        viewModel.loadExercise(5L)
        viewModel.deleteExercise()

        viewModel.undoDelete()

        assertNull(viewModel.uiState.value.deletedExercise)
        coVerify(exactly = 1) { exerciseRepository.restoreExercise(5L) }
    }

    @Test
    fun `a failing delete keeps the editor open and reports the error`() {
        coEvery { exerciseRepository.getExerciseById(5L) } returns existingExercise()
        coEvery { exerciseRepository.softDeleteExercise(5L) } throws IllegalStateException("db")
        viewModel.loadExercise(5L)

        viewModel.deleteExercise()

        assertNull(viewModel.uiState.value.deletedExercise)
        assertEquals("Failed to delete: db", viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `a brand change on an exercise with history asks before saving`() {
        coEvery { exerciseRepository.getExerciseById(5L) } returns existingExercise()
        coEvery { exerciseRepository.hasHistory(5L) } returns true
        coEvery { exerciseDao.getCompletedSetCount(5L) } returns 14
        viewModel.loadExercise(5L)
        viewModel.setBrand("Gym80")

        viewModel.saveExercise()

        assertTrue(viewModel.uiState.value.showBrandChangeDialog)
        assertEquals(14, viewModel.uiState.value.loggedSetCount)
        assertFalse(viewModel.uiState.value.isSaved)
        coVerify(exactly = 0) { exerciseRepository.insertOrUpdateExercise(any()) }
    }

    @Test
    fun `rename saves in place and save as new inserts a fresh custom row`() {
        coEvery { exerciseRepository.getExerciseById(5L) } returns existingExercise()
        coEvery { exerciseRepository.hasHistory(5L) } returns true
        val captured = mutableListOf<Exercise>()
        coEvery { exerciseRepository.insertOrUpdateExercise(capture(captured)) } returns 9L
        viewModel.loadExercise(5L)
        viewModel.setBrand("Gym80")

        viewModel.saveExercise(renameConfirmed = true)
        assertEquals(5L, captured.single().id)
        assertEquals("Gym80", captured.single().brand)

        val other = EditExerciseViewModel(exerciseRepository, SavedStateHandle(), exerciseDao)
        other.loadExercise(5L)
        other.setBrand("Gym80")
        other.saveExercise(asNew = true)
        assertEquals(0L, captured.last().id)
        assertTrue(captured.last().isCustom)
    }

    @Test
    fun `a brand change without history saves directly`() {
        coEvery { exerciseRepository.getExerciseById(5L) } returns existingExercise()
        coEvery { exerciseRepository.hasHistory(5L) } returns false
        coEvery { exerciseRepository.insertOrUpdateExercise(any()) } returns 5L
        viewModel.loadExercise(5L)
        viewModel.setBrand("Gym80")

        viewModel.saveExercise()

        assertFalse(viewModel.uiState.value.showBrandChangeDialog)
        assertTrue(viewModel.uiState.value.isSaved)
    }

    @Test
    fun `a seed brand loads in display form and counts as unchanged`() {
        val seed = existingExercise().copy(brand = "HAMMER_STRENGTH")
        coEvery { exerciseRepository.getExerciseById(5L) } returns seed
        coEvery { exerciseRepository.insertOrUpdateExercise(any()) } returns 5L
        viewModel.loadExercise(5L)

        assertEquals("Hammer Strength", viewModel.uiState.value.brand)
        viewModel.updateName("Bench Press")
        viewModel.saveExercise()

        assertTrue(viewModel.uiState.value.isSaved)
        coVerify(exactly = 0) { exerciseRepository.hasHistory(any()) }
    }

    @Test
    fun `reloading the same exercise keeps unsaved edits and skips the repository`() {
        coEvery { exerciseRepository.getExerciseById(5L) } returns existingExercise()
        viewModel.loadExercise(5L)
        viewModel.updateName("Edited Bench Press")
        viewModel.setEquipment(EquipmentType.MACHINE)
        viewModel.setBrand("Eleiko")
        viewModel.toggleSecondary(MuscleGroup.BICEPS)

        viewModel.loadExercise(5L)

        val state = viewModel.uiState.value
        assertEquals("Edited Bench Press", state.name)
        assertEquals(EquipmentType.MACHINE, state.equipment)
        assertEquals("Eleiko", state.brand)
        assertEquals(setOf(MuscleGroup.TRICEPS, MuscleGroup.BICEPS), state.secondaryMuscles)
        assertTrue(state.isDirty)
        coVerify(exactly = 1) { exerciseRepository.getExerciseById(5L) }
    }

    @Test
    fun `loading a different exercise still replaces the form`() {
        coEvery { exerciseRepository.getExerciseById(5L) } returns existingExercise()
        coEvery { exerciseRepository.getExerciseById(9L) } returns existingExercise().copy(
            id = 9L,
            name = "Squat",
            primaryMuscles = listOf(MuscleGroup.QUADS),
            secondaryMuscles = emptyList()
        )
        viewModel.loadExercise(5L)
        viewModel.updateName("Edited Bench Press")

        viewModel.loadExercise(9L)

        val state = viewModel.uiState.value
        assertEquals("Squat", state.name)
        assertEquals(MuscleGroup.QUADS, state.primaryMuscle)
        assertTrue(state.secondaryMuscles.isEmpty())
        assertFalse(state.isDirty)
    }

    @Test
    fun `edits survive view model recreation through SavedStateHandle`() {
        coEvery { exerciseRepository.getExerciseById(5L) } returns existingExercise()
        val first = EditExerciseViewModel(exerciseRepository, savedStateHandle, exerciseDao)
        first.loadExercise(5L)
        first.updateName("My Bench")
        first.togglePrimary(MuscleGroup.CHEST)
        first.togglePrimary(MuscleGroup.BACK)
        first.toggleSecondary(MuscleGroup.BICEPS)
        first.setEquipment(EquipmentType.MACHINE)
        first.setBrand("Gym80")
        first.setPreferredIncrement(5f)

        val recreated = EditExerciseViewModel(exerciseRepository, savedStateHandle, exerciseDao)

        val restored = recreated.uiState.value
        assertFalse(restored.isLoading)
        assertEquals("My Bench", restored.name)
        assertEquals(MuscleGroup.BACK, restored.primaryMuscle)
        assertEquals(setOf(MuscleGroup.TRICEPS, MuscleGroup.BICEPS), restored.secondaryMuscles)
        assertEquals(EquipmentType.MACHINE, restored.equipment)
        assertEquals("Gym80", restored.brand)
        assertEquals(5f, restored.preferredIncrementKg, 0f)
        assertTrue(restored.isDirty)
        assertFalse(restored.originalIsCustom)

        recreated.loadExercise(5L)

        assertEquals("My Bench", recreated.uiState.value.name)
        coVerify(exactly = 1) { exerciseRepository.getExerciseById(5L) }
    }

    @Test
    fun `a two-primary exercise keeps its extra primary across recreation`() {
        coEvery { exerciseRepository.getExerciseById(5L) } returns existingExercise(
            primaryMuscles = listOf(MuscleGroup.BACK, MuscleGroup.HAMSTRINGS),
            secondaryMuscles = listOf(MuscleGroup.GLUTES)
        )
        val first = EditExerciseViewModel(exerciseRepository, savedStateHandle, exerciseDao)
        first.loadExercise(5L)

        val recreated = EditExerciseViewModel(exerciseRepository, savedStateHandle, exerciseDao)

        val restored = recreated.uiState.value
        assertEquals(MuscleGroup.BACK, restored.primaryMuscle)
        assertEquals(listOf(MuscleGroup.HAMSTRINGS), restored.extraPrimaryMuscles)
        assertEquals(setOf(MuscleGroup.GLUTES), restored.secondaryMuscles)
    }

    // ── duplikat, isDirty og udstyrsskift (R7:LOGIC-011, R8:LOGIC-014, R7:LOGIC-012) ──

    // R8:LOGIC-014
    @Test
    fun `saving an unchanged exercise is refused`() {
        coEvery { exerciseRepository.getExerciseById(5L) } returns existingExercise()
        coEvery { exerciseRepository.insertOrUpdateExercise(any()) } returns 5L
        viewModel.loadExercise(5L)

        val accepted = viewModel.saveExercise()

        assertFalse("gem uden ændringer må ikke skrive", accepted)
        coVerify(exactly = 0) { exerciseRepository.insertOrUpdateExercise(any()) }
    }

    // R7:LOGIC-011
    @Test
    fun `renaming an exercise with history asks before rewriting the logged sets`() {
        coEvery { exerciseRepository.getExerciseById(5L) } returns existingExercise()
        coEvery { exerciseRepository.hasHistory(5L) } returns true
        viewModel.loadExercise(5L)
        viewModel.updateName("Incline Bench Press")

        viewModel.saveExercise()

        assertTrue(viewModel.uiState.value.showBrandChangeDialog)
        assertFalse(viewModel.uiState.value.isSaved)
        coVerify(exactly = 0) { exerciseRepository.insertOrUpdateExercise(any()) }
    }

    // R7:LOGIC-011
    @Test
    fun `confirming the rename keeps the history on the same row`() {
        coEvery { exerciseRepository.getExerciseById(5L) } returns existingExercise()
        coEvery { exerciseRepository.hasHistory(5L) } returns true
        val captured = slot<Exercise>()
        coEvery { exerciseRepository.insertOrUpdateExercise(capture(captured)) } returns 5L
        viewModel.loadExercise(5L)
        viewModel.updateName("Incline Bench Press")

        viewModel.saveExercise(renameConfirmed = true)

        assertEquals(5L, captured.captured.id)
        assertEquals("Incline Bench Press", captured.captured.name)
        assertTrue(viewModel.uiState.value.isSaved)
    }

    // R7:LOGIC-011
    @Test
    fun `saving a new exercise whose signature exists asks to update it instead`() {
        coEvery { exerciseRepository.getAllExercisesWithPerformance() } returns listOf(
            ExerciseWithMeta(
                exercise = Exercise(
                    id = 5L,
                    name = "Squat",
                    primaryMuscles = listOf(MuscleGroup.QUADS)
                ),
                lastWeight = null,
                lastReps = null
            )
        )
        viewModel.loadExercise(-1L)
        viewModel.updateName(" squat ")
        viewModel.togglePrimary(MuscleGroup.QUADS)

        viewModel.saveExercise()

        assertEquals(5L, viewModel.uiState.value.pendingDuplicateId)
        coVerify(exactly = 0) { exerciseRepository.insertOrUpdateExercise(any()) }
    }

    // R7:LOGIC-011
    @Test
    fun `update existing writes to the row the dialog named`() {
        coEvery { exerciseRepository.getExerciseById(5L) } returns Exercise(
            id = 5L,
            name = "Squat",
            primaryMuscles = listOf(MuscleGroup.QUADS)
        )
        coEvery { exerciseRepository.getAllExercisesWithPerformance() } returns listOf(
            ExerciseWithMeta(
                exercise = Exercise(
                    id = 5L,
                    name = "Squat",
                    primaryMuscles = listOf(MuscleGroup.QUADS)
                ),
                lastWeight = null,
                lastReps = null
            )
        )
        val captured = slot<Exercise>()
        coEvery { exerciseRepository.insertOrUpdateExercise(capture(captured)) } returns 5L
        viewModel.loadExercise(-1L)
        viewModel.updateName("Squat")
        viewModel.togglePrimary(MuscleGroup.QUADS)
        viewModel.saveExercise()

        viewModel.updateExistingDuplicate()

        assertEquals(5L, captured.captured.id)
        assertEquals("Squat", captured.captured.name)
        assertNull(viewModel.uiState.value.pendingDuplicateId)
        assertTrue(viewModel.uiState.value.isSaved)
    }

    // DATA-08 / IMPL-07
    @Test
    fun `update existing on built-in duplicate preserves isCustom false`() {
        val captured = slot<Exercise>()
        coEvery { exerciseRepository.insertOrUpdateExercise(capture(captured)) } returns 5L
        coEvery { exerciseRepository.getExerciseById(5L) } returns Exercise(
            id = 5L,
            name = "Squat",
            primaryMuscles = listOf(MuscleGroup.QUADS),
            isCustom = false
        )
        coEvery { exerciseRepository.getAllExercisesWithPerformance() } returns listOf(
            ExerciseWithMeta(
                exercise = Exercise(id = 5L, name = "Squat", primaryMuscles = listOf(MuscleGroup.QUADS), isCustom = false),
                lastWeight = null,
                lastReps = null
            )
        )
        viewModel.loadExercise(-1L)
        viewModel.updateName("Squat")
        viewModel.togglePrimary(MuscleGroup.QUADS)
        viewModel.saveExercise()

        viewModel.updateExistingDuplicate()

        assertEquals(5L, captured.captured.id)
        assertFalse("Built-in duplicate must keep isCustom = false", captured.captured.isCustom)
        assertTrue(viewModel.uiState.value.isSaved)
        assertEquals(5L, viewModel.uiState.value.savedExerciseId)
    }

    // R8:LOGIC-014
    @Test
    fun `cancelling the duplicate dialog keeps the form and writes nothing`() {
        viewModel.loadExercise(-1L)
        viewModel.updateName("Squat")
        viewModel.togglePrimary(MuscleGroup.QUADS)
        coEvery { exerciseRepository.getAllExercisesWithPerformance() } returns listOf(
            ExerciseWithMeta(
                exercise = Exercise(id = 5L, name = "Squat", primaryMuscles = listOf(MuscleGroup.QUADS)),
                lastWeight = null,
                lastReps = null
            )
        )
        viewModel.saveExercise()

        viewModel.dismissDuplicate()

        assertNull(viewModel.uiState.value.pendingDuplicateId)
        assertEquals("Squat", viewModel.uiState.value.name)
        coVerify(exactly = 0) { exerciseRepository.insertOrUpdateExercise(any()) }
    }

    // K3:BUG-10 / R8:LOGIC-015
    @Test
    fun `saving never keeps a secondary that is also an extra primary`() {
        val restored = EditExerciseViewModel(
            exerciseRepository,
            SavedStateHandle(
                mapOf(
                    "ee_has_form" to true,
                    "ee_exercise_id" to 5L,
                    "ee_name" to "Deadlift",
                    "ee_primary_muscle" to "BACK",
                    "ee_extra_primaries" to arrayListOf("HAMSTRINGS"),
                    "ee_secondaries" to arrayListOf("HAMSTRINGS", "GLUTES"),
                    "ee_is_dirty" to true
                )
            ),
            exerciseDao
        )
        val captured = slot<Exercise>()
        coEvery { exerciseRepository.insertOrUpdateExercise(capture(captured)) } returns 5L

        restored.saveExercise()

        assertEquals(listOf(MuscleGroup.GLUTES), captured.captured.secondaryMuscles)
    }

    // R7:LOGIC-012
    @Test
    fun `switching equipment while the step is still the default adopts the new default`() {
        viewModel.setEquipment(EquipmentType.BARBELL)

        viewModel.setEquipment(EquipmentType.DUMBBELL)

        assertEquals(2f, viewModel.uiState.value.preferredIncrementKg, 0f)
    }

    // K3:STATE-07
    @Test
    fun `consuming the error clears it so a recreate cannot replay it`() {
        coEvery { exerciseRepository.getExerciseById(5L) } returns null
        viewModel.loadExercise(5L)
        assertNotNull(viewModel.uiState.value.errorMessage)

        viewModel.consumeError()

        assertNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `loading an existing exercise populates usageCount`() {
        coEvery { exerciseRepository.getExerciseById(5L) } returns existingExercise()
        coEvery { exerciseRepository.getExerciseUsageCount(5L) } returns 3

        viewModel.loadExercise(5L)

        assertEquals(3, viewModel.uiState.value.usageCount)
    }

    @Test
    fun `availableBrands updates from repository flow`() {
        val brandsFlow = MutableStateFlow(listOf("Panatta"))
        every { exerciseRepository.observeDistinctBrands() } returns brandsFlow
        val vm = EditExerciseViewModel(exerciseRepository, SavedStateHandle(), exerciseDao)

        assertEquals(listOf("Panatta"), vm.uiState.value.availableBrands)

        brandsFlow.value = listOf("Panatta", "Watson")
        assertEquals(listOf("Panatta", "Watson"), vm.uiState.value.availableBrands)
    }

    @Test
    fun `barbell exercise defaults startingWeightKg to 20 when stored is 0 or cleared`() {
        coEvery { exerciseRepository.getExerciseById(5L) } returns existingExercise().copy(
            equipment = EquipmentType.BARBELL,
            startingWeightKg = 0f
        )
        val captured = slot<Exercise>()
        coEvery { exerciseRepository.insertOrUpdateExercise(capture(captured)) } returns 5L
        viewModel.loadExercise(5L)

        assertEquals("20", viewModel.uiState.value.startingWeightKg)

        viewModel.setStartingWeight("")
        viewModel.saveExercise()

        assertEquals(20f, captured.captured.startingWeightKg, 0.01f)
    }

    @Test
    fun `barbell exercise saves custom startingWeightKg such as 15`() {
        viewModel.loadExercise(-1L)
        viewModel.updateName("EZ Bar Curl")
        viewModel.togglePrimary(MuscleGroup.BICEPS)
        viewModel.setEquipment(EquipmentType.BARBELL)
        viewModel.setStartingWeight("15")
        val captured = slot<Exercise>()
        coEvery { exerciseRepository.insertOrUpdateExercise(capture(captured)) } returns 11L

        viewModel.saveExercise()

        assertEquals(15f, captured.captured.startingWeightKg, 0.01f)
    }

    @Test
    fun `switching equipment to barbell defaults startingWeightKg to 20`() {
        viewModel.loadExercise(-1L)
        viewModel.setEquipment(EquipmentType.BARBELL)

        assertEquals("20", viewModel.uiState.value.startingWeightKg)
    }
}
