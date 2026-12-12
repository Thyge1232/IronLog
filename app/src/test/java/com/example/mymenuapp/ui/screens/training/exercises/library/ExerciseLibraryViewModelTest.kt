package com.example.mymenuapp.ui.screens.training.exercises.library

import com.example.mymenuapp.data.local.ExerciseDao.ExerciseWithMeta
import com.example.mymenuapp.data.local.RawPrSet
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.repository.AnalyticsRepository
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.LoggingRepository
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.domain.TimeSource
import com.example.mymenuapp.testutil.MainDispatcherRule
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import androidx.lifecycle.SavedStateHandle
import java.time.LocalDate

class ExerciseLibraryViewModelTest {

    // One shared dispatcher/scheduler for Main, io, default, AND runTest's own body —
    // otherwise advanceUntilIdle() only advances runTest's private scheduler and the
    // combine() pipeline's debounce(300), running on a *different* island, never fires.
    private val testDispatcher = UnconfinedTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val exerciseRepository = mockk<ExerciseRepository>()
    private val analyticsRepository = mockk<AnalyticsRepository>()
    private val trainingProgramRepository = mockk<TrainingProgramRepository>()
    private val loggingRepository = mockk<LoggingRepository>()
    private val userPrefsRepository = mockk<UserPreferencesRepository>()
    private val timeSource = mockk<TimeSource>()
    private lateinit var viewModel: ExerciseLibraryViewModel

    private fun meta(
        id: Long,
        name: String,
        muscle: MuscleGroup = MuscleGroup.CHEST,
        equipment: EquipmentType? = EquipmentType.BARBELL,
        brand: String? = null,
        lastWeight: Double? = null,
        lastReps: Int? = null,
        lastPerformedAt: Long? = null
    ) = ExerciseWithMeta(
        exercise = Exercise(
            id = id,
            name = name,
            primaryMuscles = listOf(muscle),
            equipment = equipment,
            brand = brand
        ),
        lastWeight = lastWeight,
        lastReps = lastReps,
        lastPerformedAt = lastPerformedAt
    )

    private fun setUp(
        exercises: List<ExerciseWithMeta>,
        favoriteIds: Set<Long> = emptySet(),
        rawSets: List<RawPrSet> = emptyList(),
        exercisesFlow: Flow<List<ExerciseWithMeta>> = flowOf(exercises),
        savedStateHandle: SavedStateHandle = SavedStateHandle()
    ) {
        every { exerciseRepository.allExercisesWithPerformance } returns exercisesFlow
        coEvery { analyticsRepository.getRawPrSetsForExercises(any()) } returns rawSets
        every { userPrefsRepository.getFavoriteExerciseIds() } returns flowOf(favoriteIds)
        coEvery { userPrefsRepository.toggleFavoriteExercise(any()) } just Runs
        coEvery { exerciseRepository.softDeleteExercise(any()) } just Runs
        viewModel = ExerciseLibraryViewModel(
            exerciseRepository,
            analyticsRepository,
            trainingProgramRepository,
            loggingRepository,
            userPrefsRepository,
            timeSource,
            testDispatcher,
            testDispatcher,
            savedStateHandle
        )
    }

    @Before
    fun defaultSetUp() {
        setUp(emptyList())
    }

    @Test
    fun `starting a selection with an item enables selection mode and selects it`() {
        viewModel.startSelectionWithItem(7L)

        assertTrue(viewModel.selectionMode.value)
        assertEquals(setOf(7L), viewModel.selectedIds.value)
    }

    @Test
    fun `turning off selection mode clears the selected ids`() {
        viewModel.startSelectionWithItem(7L)

        viewModel.toggleSelectionMode(false)

        assertFalse(viewModel.selectionMode.value)
        assertTrue(viewModel.selectedIds.value.isEmpty())
    }

    @Test
    fun `toggling selection adds and removes ids normally`() {
        viewModel.toggleExerciseSelection(1L)
        viewModel.toggleExerciseSelection(2L)
        assertEquals(setOf(1L, 2L), viewModel.selectedIds.value)

        viewModel.toggleExerciseSelection(1L) // already selected -> removed

        assertEquals(setOf(2L), viewModel.selectedIds.value)
    }

    // `swap mode always replaces the selection with a single id` stod her og er slettet med
    // SWP-01: den bevogtede `toggleExerciseSelection(id, isSwapMode = true)`, en gren kun
    // bibliotekets swap-mode kunne nå — og den mode kunne aldrig blive sand.

    // R9:DS-012 / #125.3 — sletning sker straks; Undo er tilbuddet i stedet for en dialog.
    @Test
    fun `deleting soft-deletes at once and offers undo by name`() = runTest(testDispatcher) {
        setUp(listOf(meta(9L, "Squat")))

        viewModel.deleteExercise(9L)
        advanceUntilIdle()

        assertEquals(LibraryDeleteRequest(9L, "Squat"), viewModel.deletedExercise.value)
        coVerify { exerciseRepository.softDeleteExercise(9L) }
    }

    @Test
    fun `undo restores the deleted exercise and clears the undo offer`() = runTest(testDispatcher) {
        setUp(listOf(meta(9L, "Squat")))
        coEvery { exerciseRepository.restoreExercise(9L) } just Runs
        viewModel.deleteExercise(9L)
        advanceUntilIdle()

        viewModel.undoDelete()
        advanceUntilIdle()

        coVerify { exerciseRepository.restoreExercise(9L) }
        assertNull(viewModel.deletedExercise.value)
    }

    @Test
    fun `a failing delete reports an error and offers no undo`() = runTest(testDispatcher) {
        setUp(listOf(meta(9L, "Squat")))
        coEvery { exerciseRepository.softDeleteExercise(9L) } throws IllegalStateException("db")

        viewModel.deleteExercise(9L)
        advanceUntilIdle()

        assertNull(viewModel.deletedExercise.value)
        assertEquals("Failed to delete: db", viewModel.errorMessage.value)
    }

    @Test
    fun `a delete handed back from the editor offers undo without deleting again`() = runTest(testDispatcher) {
        setUp(listOf(meta(9L, "Squat")))

        viewModel.onExerciseDeletedFromEditor(9L, "Squat")
        advanceUntilIdle()

        assertEquals(LibraryDeleteRequest(9L, "Squat"), viewModel.deletedExercise.value)
        coVerify(exactly = 0) { exerciseRepository.softDeleteExercise(any()) }
    }

    @Test
    fun `toggling favorite delegates straight to the preferences repository`() {
        viewModel.toggleFavorite(42L)

        coVerify { userPrefsRepository.toggleFavoriteExercise(42L) }
    }

    @Test
    fun `opening and closing the brand picker updates the active group`() {
        val group = ExerciseListItem.VariantGroup(
            groupKey = "bench_BARBELL",
            name = "Bench Press",
            equipment = null,
            variants = emptyList()
        )

        viewModel.openBrandPicker(group)
        assertEquals(group, viewModel.activeBrandPickerGroup.value)

        viewModel.closeBrandPicker()
        assertNull(viewModel.activeBrandPickerGroup.value)
    }

    // ── uiState pipeline (search/filter/group/favorites) ────────────

    @Test
    fun `a new exercise in the database flow reaches the library without reloading`() = runTest(testDispatcher) {
        val exercises = MutableStateFlow(listOf(meta(1L, "Bench Press")))
        setUp(exercises = emptyList(), exercisesFlow = exercises)
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        exercises.value = exercises.value + meta(2L, "Squat", muscle = MuscleGroup.QUADS)
        advanceUntilIdle()

        val names = viewModel.uiState.value.groupedExercises.values.flatten()
            .map { (it as ExerciseListItem.Single).meta.exercise.name }
        assertTrue(names.contains("Squat"))
    }

    @Test
    fun `exercises with the same name and equipment collapse into a variant group`() = runTest(testDispatcher) {
        setUp(
            listOf(
                meta(1L, "Bench Press", equipment = EquipmentType.BARBELL, brand = "Rogue"),
                meta(2L, "Bench Press", equipment = EquipmentType.BARBELL, brand = "Eleiko"),
                meta(3L, "Squat", equipment = EquipmentType.BARBELL)
            )
        )
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        val items = viewModel.uiState.value.groupedExercises[MuscleGroup.CHEST].orEmpty()

        val variantGroup = items.filterIsInstance<ExerciseListItem.VariantGroup>().single()
        assertEquals("Bench Press", variantGroup.name)
        assertEquals(2, variantGroup.variants.size)
        assertTrue(items.any { it is ExerciseListItem.Single && it.meta.exercise.name == "Squat" })
    }

    @Test
    fun `search matches by name, brand, and equipment, case-insensitively`() = runTest(testDispatcher) {
        setUp(
            listOf(
                meta(1L, "Bench Press", brand = "Rogue"),
                meta(2L, "Squat", brand = "Eleiko"),
                meta(3L, "Deadlift", equipment = EquipmentType.MACHINE)
            )
        )
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        viewModel.onSearchQueryChanged("rogue")
        advanceUntilIdle() // let the 300ms search debounce elapse in virtual time

        val allItems = viewModel.uiState.value.groupedExercises.values.flatten()
        assertEquals(1, allItems.size)
        assertTrue(allItems.any { it is ExerciseListItem.Single && it.meta.exercise.name == "Bench Press" })
    }

    @Test
    fun `search matches a muscle name as well as name, brand, and equipment`() = runTest(testDispatcher) {
        setUp(
            listOf(
                meta(1L, "Bench Press", muscle = MuscleGroup.CHEST, brand = "Rogue"),
                meta(2L, "Squat", muscle = MuscleGroup.QUADS, brand = "Eleiko"),
                meta(3L, "Deadlift", muscle = MuscleGroup.BACK, equipment = EquipmentType.MACHINE)
            )
        )
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        viewModel.onSearchQueryChanged("quads")
        advanceUntilIdle()

        val allItems = viewModel.uiState.value.groupedExercises.values.flatten()
        assertEquals(1, allItems.size)
        assertTrue(allItems.any { it is ExerciseListItem.Single && it.meta.exercise.name == "Squat" })
    }

    @Test
    fun `search matches the title-cased brand shown in the UI`() = runTest(testDispatcher) {
        setUp(listOf(meta(1L, "Chest Press", equipment = EquipmentType.MACHINE, brand = "HAMMER_STRENGTH")))
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        viewModel.onSearchQueryChanged("Hammer Strength")
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.groupedExercises.values.flatten().size)
    }

    @Test
    fun `muscle and equipment filters combine with AND semantics`() = runTest(testDispatcher) {
        setUp(
            listOf(
                meta(1L, "Bench Press", muscle = MuscleGroup.CHEST, equipment = EquipmentType.BARBELL),
                meta(2L, "Chest Fly", muscle = MuscleGroup.CHEST, equipment = EquipmentType.MACHINE),
                meta(3L, "Squat", muscle = MuscleGroup.QUADS, equipment = EquipmentType.BARBELL)
            )
        )
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        viewModel.setMuscleFilter(MuscleGroup.CHEST)
        viewModel.setEquipmentTypeFilter(EquipmentType.BARBELL)

        val allItems = viewModel.uiState.value.groupedExercises.values.flatten()
        assertEquals(1, allItems.size)
        assertTrue(allItems.any { it is ExerciseListItem.Single && it.meta.exercise.name == "Bench Press" })
    }

    @Test
    fun `favorites-only filter keeps a variant group if any variant is favorited`() = runTest(testDispatcher) {
        setUp(
            exercises = listOf(
                meta(1L, "Bench Press", equipment = EquipmentType.BARBELL, brand = "Rogue"),
                meta(2L, "Bench Press", equipment = EquipmentType.BARBELL, brand = "Eleiko"),
                meta(3L, "Squat")
            ),
            favoriteIds = setOf(2L) // only the Eleiko variant is favorited
        )
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        viewModel.setFavoritesOnlyFilter(true)

        val allItems = viewModel.uiState.value.groupedExercises.values.flatten()
        val variantGroup = allItems.filterIsInstance<ExerciseListItem.VariantGroup>().single()
        assertEquals(2, variantGroup.variants.size) // the group itself isn't filtered internally
        assertTrue(allItems.none { it is ExerciseListItem.Single && it.meta.exercise.name == "Squat" })
    }

    @Test
    fun `favorited items sort before non-favorited ones within a muscle group`() = runTest(testDispatcher) {
        setUp(
            exercises = listOf(
                meta(1L, "Ab Wheel", muscle = MuscleGroup.CORE),
                meta(2L, "Zzz Crunch", muscle = MuscleGroup.CORE)
            ),
            favoriteIds = setOf(2L) // alphabetically last, but favorited
        )
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        val items = viewModel.uiState.value.groupedExercises[MuscleGroup.CORE].orEmpty()

        assertEquals("Zzz Crunch", (items.first() as ExerciseListItem.Single).meta.exercise.name)
    }

    // K3:BUG-10 / R8:LOGIC-015
    @Test
    fun `deleting a selected exercise drops its id from the selection`() = runTest(testDispatcher) {
        setUp(listOf(meta(9L, "Squat")))
        viewModel.startSelectionWithItem(9L)

        viewModel.deleteExercise(9L)
        advanceUntilIdle()

        assertTrue(viewModel.selectedIds.value.isEmpty())
    }

    // R7:LOGIC-010 / R8:LOGIC-008
    @Test
    fun `a two-primary exercise is listed under every primary muscle`() = runTest(testDispatcher) {
        setUp(listOf(meta(1L, "Deadlift", muscle = MuscleGroup.BACK).let {
            it.copy(exercise = it.exercise.copy(
                primaryMuscles = listOf(MuscleGroup.BACK, MuscleGroup.HAMSTRINGS)
            ))
        }))
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        val grouped = viewModel.uiState.value.groupedExercises
        assertEquals(1, grouped[MuscleGroup.BACK].orEmpty().size)
        assertEquals(1, grouped[MuscleGroup.HAMSTRINGS].orEmpty().size)
    }

    // R7:LOGIC-010 / R8:LOGIC-008
    @Test
    fun `an active muscle filter keeps a two-primary exercise in one group only`() = runTest(testDispatcher) {
        setUp(listOf(meta(1L, "Deadlift", muscle = MuscleGroup.BACK).let {
            it.copy(exercise = it.exercise.copy(
                primaryMuscles = listOf(MuscleGroup.BACK, MuscleGroup.HAMSTRINGS)
            ))
        }))
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        viewModel.setMuscleFilter(MuscleGroup.HAMSTRINGS)

        assertEquals(listOf(MuscleGroup.HAMSTRINGS), viewModel.uiState.value.groupedExercises.keys.toList())
    }

    @Test
    fun `exercises with no primary muscle are grouped under CORE`() = runTest(testDispatcher) {
        setUp(listOf(meta(1L, "Farmer's Carry", muscle = MuscleGroup.CORE).let {
            it.copy(exercise = it.exercise.copy(primaryMuscles = emptyList()))
        }))
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        val items = viewModel.uiState.value.groupedExercises[MuscleGroup.CORE].orEmpty()

        assertEquals(1, items.size)
    }

    @Test
    fun `a secondary primary muscle filter groups the exercise under the filtered muscle`() =
        runTest(testDispatcher) {
            setUp(listOf(meta(1L, "Squat", muscle = MuscleGroup.QUADS).let {
                it.copy(exercise = it.exercise.copy(
                    primaryMuscles = listOf(MuscleGroup.QUADS, MuscleGroup.GLUTES)
                ))
            }))
            backgroundScope.launch { viewModel.uiState.collect {} }
            advanceUntilIdle()

            viewModel.setMuscleFilter(MuscleGroup.GLUTES)

            val grouped = viewModel.uiState.value.groupedExercises
            assertEquals(listOf(MuscleGroup.GLUTES), grouped.keys.toList())
            assertEquals(1, grouped[MuscleGroup.GLUTES].orEmpty().size)
        }

    @Test
    fun `a two-primary exercise counts towards the total of every primary muscle`() =
        runTest(testDispatcher) {
            setUp(listOf(meta(1L, "Deadlift", muscle = MuscleGroup.BACK).let {
                it.copy(exercise = it.exercise.copy(
                    primaryMuscles = listOf(MuscleGroup.BACK, MuscleGroup.HAMSTRINGS)
                ))
            }))
            backgroundScope.launch { viewModel.uiState.collect {} }
            advanceUntilIdle()

            val totals = viewModel.uiState.value.totalExerciseCountByMuscle
            assertEquals(1, totals[MuscleGroup.BACK])
            assertEquals(1, totals[MuscleGroup.HAMSTRINGS])
        }

    @Test
    fun `an exercise created while selecting is selected when it appears`() =
        runTest(testDispatcher) {
            val flow = MutableStateFlow(listOf(meta(1L, "Squat", muscle = MuscleGroup.QUADS)))
            setUp(emptyList(), exercisesFlow = flow)
            backgroundScope.launch { viewModel.uiState.collect {} }
            advanceUntilIdle()
            viewModel.toggleSelectionMode(true)
            viewModel.toggleExerciseSelection(1L)

            viewModel.onCreatedExerciseResult(2L)
            flow.value = flow.value + meta(2L, "Leg Press", muscle = MuscleGroup.QUADS)
            advanceUntilIdle()

            assertEquals(setOf(1L, 2L), viewModel.selectedIds.value)
        }

    @Test
    fun `a cancelled create does not select the next exercise that appears`() =
        runTest(testDispatcher) {
            val flow = MutableStateFlow(listOf(meta(1L, "Squat", muscle = MuscleGroup.QUADS)))
            setUp(emptyList(), exercisesFlow = flow)
            backgroundScope.launch { viewModel.uiState.collect {} }
            advanceUntilIdle()
            viewModel.toggleSelectionMode(true)

            viewModel.onCreatedExerciseResult(null)
            flow.value = flow.value + meta(2L, "Leg Press", muscle = MuscleGroup.QUADS)
            advanceUntilIdle()

            assertTrue(viewModel.selectedIds.value.isEmpty())
        }

    @Test
    fun `a saved create selects the exercise even when its id arrives after resume`() =
        runTest(testDispatcher) {
            val flow = MutableStateFlow(listOf(meta(1L, "Squat", muscle = MuscleGroup.QUADS)))
            setUp(emptyList(), exercisesFlow = flow)
            backgroundScope.launch { viewModel.uiState.collect {} }
            advanceUntilIdle()
            viewModel.toggleSelectionMode(true)

            viewModel.onReturnedFromCreate(2L)
            advanceUntilIdle()
            flow.value = flow.value + meta(2L, "Leg Press", muscle = MuscleGroup.QUADS)
            advanceUntilIdle()

            assertEquals(setOf(2L), viewModel.selectedIds.value)
        }

    @Test
    fun `an exercise created outside selection mode is not selected`() =
        runTest(testDispatcher) {
            val flow = MutableStateFlow(listOf(meta(1L, "Squat", muscle = MuscleGroup.QUADS)))
            setUp(emptyList(), exercisesFlow = flow)
            backgroundScope.launch { viewModel.uiState.collect {} }
            advanceUntilIdle()

            viewModel.onCreatedExerciseResult(2L)
            flow.value = flow.value + meta(2L, "Leg Press", muscle = MuscleGroup.QUADS)
            advanceUntilIdle()

            assertTrue(viewModel.selectedIds.value.isEmpty())
        }

    // CACHE-06
    @Test
    fun `an existing duplicate updated while in selection mode is auto-selected`() =
        runTest(testDispatcher) {
            val flow = MutableStateFlow(listOf(meta(1L, "Squat", muscle = MuscleGroup.QUADS)))
            setUp(emptyList(), exercisesFlow = flow)
            backgroundScope.launch { viewModel.uiState.collect {} }
            advanceUntilIdle()
            viewModel.toggleSelectionMode(true)

            viewModel.onCreatedExerciseResult(1L)
            advanceUntilIdle()

            assertEquals(setOf(1L), viewModel.selectedIds.value)
        }

    // CACHE-06
    @Test
    fun `created_exercise_id via savedStateHandle is auto-selected in selection mode`() =
        runTest(testDispatcher) {
            val flow = MutableStateFlow(listOf(meta(1L, "Squat", muscle = MuscleGroup.QUADS)))
            val handle = SavedStateHandle(mapOf("selection_mode" to true))
            setUp(emptyList(), exercisesFlow = flow, savedStateHandle = handle)
            backgroundScope.launch { viewModel.uiState.collect {} }
            advanceUntilIdle()

            handle["created_exercise_id"] = 2L
            advanceUntilIdle()

            assertEquals(setOf(2L), viewModel.selectedIds.value)
            assertNull(handle.get<Long>("created_exercise_id"))
        }

    @Test
    fun `the muscle total counts rows, so brands of one exercise count once`() =
        runTest(testDispatcher) {
            setUp(
                listOf(
                    meta(1L, "Lat Pulldown", muscle = MuscleGroup.BACK, brand = "Gym80"),
                    meta(2L, "Lat Pulldown", muscle = MuscleGroup.BACK, brand = "Hammer"),
                    meta(3L, "Row", muscle = MuscleGroup.BACK)
                )
            )
            backgroundScope.launch { viewModel.uiState.collect {} }
            advanceUntilIdle()

            assertEquals(2, viewModel.uiState.value.totalExerciseCountByMuscle[MuscleGroup.BACK])
        }

    @Test
    fun `muscle groups are ordered by muscle, not by the database name order`() =
        runTest(testDispatcher) {
            setUp(
                listOf(
                    meta(1L, "Squat", muscle = MuscleGroup.QUADS),
                    meta(2L, "Plank", muscle = MuscleGroup.CORE),
                    meta(3L, "Bench Press", muscle = MuscleGroup.CHEST)
                )
            )
            backgroundScope.launch { viewModel.uiState.collect {} }
            advanceUntilIdle()

            assertEquals(
                listOf(MuscleGroup.CHEST, MuscleGroup.QUADS, MuscleGroup.CORE),
                viewModel.uiState.value.groupedExercises.keys.toList()
            )
        }

    // ── e1RM-badge (L49, on-demand via openBrandPicker) ────────────

    private fun brandGroup(vararg variants: ExerciseWithMeta) = ExerciseListItem.VariantGroup(
        groupKey = "${variants.first().exercise.name.lowercase(java.util.Locale.ENGLISH)}_${variants.first().exercise.equipment?.name}",
        name = variants.first().exercise.name,
        equipment = variants.first().exercise.equipment,
        variants = variants.toList()
    )

    @Test
    fun `the best reliable set wins over a lighter latest back-off set`() = runTest(testDispatcher) {
        val bench = meta(1L, "Bench Press", lastWeight = 80.0, lastReps = 5)
        setUp(
            exercises = listOf(bench),
            rawSets = listOf(
                RawPrSet(1L, "Bench Press", weight = 100.0, reps = 3, rpe = 9f, date = LocalDate.of(2026, 10, 20)),
                RawPrSet(1L, "Bench Press", weight = 80.0, reps = 5, rpe = 8f, date = LocalDate.of(2026, 10, 27))
            )
        )
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()
        viewModel.openBrandPicker(brandGroup(bench))
        advanceUntilIdle()

        // 100 kg x 3 @9 = 109.1; the old lastWeight/lastReps path (80 x 5, no RPE) reads 90.0.
        assertEquals(109.1, viewModel.uiState.value.e1RmByExerciseId[1L]!!, 0.05)
    }

    @Test
    fun `rpe on the set changes the e1RM exactly as estimate1RM does`() = runTest(testDispatcher) {
        val bench = meta(1L, "Bench Press")
        setUp(
            exercises = listOf(bench),
            rawSets = listOf(
                RawPrSet(1L, "Bench Press", weight = 100.0, reps = 5, rpe = 9.5f, date = LocalDate.of(2026, 10, 27))
            )
        )
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()
        viewModel.openBrandPicker(brandGroup(bench))
        advanceUntilIdle()

        // 100 kg x 5 @9.5 = 100 / (1.0278 - 0.0278 * 5.5) = 114.3; a missing RPE (DEFAULT_RPE 8) reads 120.0.
        assertEquals(114.3, viewModel.uiState.value.e1RmByExerciseId[1L]!!, 0.05)
    }

    @Test
    fun `a set without rpe is scored as a working set, not a max effort`() = runTest(testDispatcher) {
        val bench = meta(1L, "Bench Press")
        setUp(
            exercises = listOf(bench),
            rawSets = listOf(
                RawPrSet(1L, "Bench Press", weight = 100.0, reps = 5, rpe = null, date = LocalDate.of(2026, 10, 27))
            )
        )
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()
        viewModel.openBrandPicker(brandGroup(bench))
        advanceUntilIdle()

        // 100 kg x 5 with no RPE = DEFAULT_RPE 8 -> 5 + 2 effective reps = 120.0; a max effort reads 112.5.
        assertEquals(120.0, viewModel.uiState.value.e1RmByExerciseId[1L]!!, 0.05)
    }

    @Test
    fun `brand variants e1RM is read on-demand when opening the brand picker`() = runTest(testDispatcher) {
        val v1 = meta(1L, "Chest Press", brand = "Gym80")
        val v2 = meta(2L, "Chest Press", brand = "Hammer")
        val other = meta(3L, "Squat", muscle = MuscleGroup.QUADS)
        setUp(listOf(v1, v2, other))
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        coVerify(exactly = 0) { analyticsRepository.getRawPrSetsForExercises(any()) }

        viewModel.openBrandPicker(brandGroup(v1, v2))
        advanceUntilIdle()

        coVerify(exactly = 1) { analyticsRepository.getRawPrSetsForExercises(listOf(1L, 2L)) }
    }

    @Test
    fun `an exercise without a logged set has no e1RM badge value`() = runTest(testDispatcher) {
        val bench = meta(1L, "Bench Press")
        setUp(listOf(bench))
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()
        viewModel.openBrandPicker(brandGroup(bench))
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.e1RmByExerciseId.isEmpty())
    }

    @Test
    fun `an exercise without reliable sets has no e1RM badge value`() = runTest(testDispatcher) {
        val bench = meta(1L, "Bench Press", lastWeight = 60.0, lastReps = 15)
        setUp(
            exercises = listOf(bench),
            rawSets = listOf(
                RawPrSet(1L, "Bench Press", weight = 60.0, reps = 15, rpe = 9f, date = LocalDate.of(2026, 10, 20)),
                RawPrSet(1L, "Bench Press", weight = 0.0, reps = 5, rpe = 9f, date = LocalDate.of(2026, 10, 27))
            )
        )
        backgroundScope.launch { viewModel.uiState.collect {} }
        advanceUntilIdle()
        viewModel.openBrandPicker(brandGroup(bench))
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.e1RmByExerciseId.isEmpty())
    }

    // R9:UX-022 — historikken nås fra biblioteket i stedet for editoren.
    @Test
    fun `opening an exercise detail fills the last session and the e1RM series`() = runTest(testDispatcher) {
        setUp(listOf(meta(1L, "Bench Press")))
        every { timeSource.wallClockMs() } returns java.time.Instant.parse("2026-10-28T12:00:00Z").toEpochMilli()
        every { trainingProgramRepository.getActiveProgramFlow() } returns flowOf(null)
        coEvery { analyticsRepository.getRawPrSetsForExercises(listOf(1L)) } returns listOf(
            RawPrSet(1L, "Bench Press", weight = 100.0, reps = 3, rpe = 9f, date = LocalDate.of(2026, 10, 27), setNumber = 1)
        )

        viewModel.openExerciseDetail(1L)
        advanceUntilIdle()

        val detail = viewModel.exerciseDetail.value!!
        assertEquals("Bench Press", detail.exerciseName)
        assertFalse(detail.isLoading)
        assertEquals(com.example.mymenuapp.ui.screens.analytics.ExerciseDetailSet(100.0, 3, 9f), detail.lastSets.single())
        assertEquals(1, detail.e1rmSeries.size)
    }

    @Test
    fun `a failing history read leaves the detail sheet open without data`() = runTest(testDispatcher) {
        setUp(listOf(meta(1L, "Bench Press")))
        every { timeSource.wallClockMs() } returns java.time.Instant.parse("2026-10-28T12:00:00Z").toEpochMilli()
        coEvery { analyticsRepository.getRawPrSetsForExercises(any()) } throws IllegalStateException("db")

        viewModel.openExerciseDetail(1L)
        advanceUntilIdle()

        val detail = viewModel.exerciseDetail.value!!
        assertFalse(detail.isLoading)
        assertTrue(detail.lastSets.isEmpty())
    }

    @Test
    fun `dismissing the detail sheet clears it`() = runTest(testDispatcher) {
        setUp(listOf(meta(1L, "Bench Press")))
        every { timeSource.wallClockMs() } returns java.time.Instant.parse("2026-10-28T12:00:00Z").toEpochMilli()
        coEvery { analyticsRepository.getRawPrSetsForExercises(any()) } returns emptyList()
        every { trainingProgramRepository.getActiveProgramFlow() } returns flowOf(null)
        viewModel.openExerciseDetail(1L)
        advanceUntilIdle()

        viewModel.dismissExerciseDetail()

        assertNull(viewModel.exerciseDetail.value)
    }

    // K3:STATE-01
    @Test
    fun `library state survives process death via SavedStateHandle`() = runTest(testDispatcher) {
        val handle = SavedStateHandle().apply {
            set("search_query", "bench")
            set("filter_muscle", "CHEST")
            set("filter_equipment_type", "BARBELL")
            set("filter_favorites_only", true)
            set("selection_mode", true)
            set("selected_ids", longArrayOf(10L, 20L))
        }
        every { exerciseRepository.allExercisesWithPerformance } returns flowOf(emptyList())
        every { userPrefsRepository.getFavoriteExerciseIds() } returns flowOf(emptySet())
        val restoredVm = ExerciseLibraryViewModel(
            exerciseRepository,
            analyticsRepository,
            trainingProgramRepository,
            loggingRepository,
            userPrefsRepository,
            timeSource,
            testDispatcher,
            testDispatcher,
            savedStateHandle = handle
        )
        backgroundScope.launch { restoredVm.uiState.collect {} }
        advanceUntilIdle()

        assertEquals("bench", restoredVm.searchQuery.value)
        assertEquals(MuscleGroup.CHEST, restoredVm.uiState.value.filterMuscle)
        assertEquals(EquipmentType.BARBELL, restoredVm.uiState.value.filterEquipmentType)
        assertTrue(restoredVm.uiState.value.filterFavoritesOnly)
        assertTrue(restoredVm.selectionMode.value)
        assertEquals(setOf(10L, 20L), restoredVm.selectedIds.value)
    }

    // R8:LOGIC-015
    @Test
    fun `undoDeleteExercise restores deleted exercise and clears deletedExercise`() = runTest(testDispatcher) {
        setUp(listOf(meta(1L, "Bench Press")))
        coEvery { exerciseRepository.restoreExercise(1L) } just Runs
        val deleteReq = LibraryDeleteRequest(1L, "Bench Press")
        viewModel.deleteExercise(1L)
        advanceUntilIdle()

        assertEquals(deleteReq, viewModel.deletedExercise.value)
        viewModel.undoDeleteExercise()
        advanceUntilIdle()

        coVerify(exactly = 1) { exerciseRepository.restoreExercise(1L) }
        assertNull(viewModel.deletedExercise.value)
    }

    // R8:DS-012
    @Test
    fun `sortKey uses lowercase with English locale`() {
        val previous = java.util.Locale.getDefault()
        try {
            java.util.Locale.setDefault(java.util.Locale.forLanguageTag("tr-TR"))
            val single = ExerciseListItem.Single(meta(1L, "INCLINE BENCH PRESS"))
            assertEquals("incline bench press", single.sortKey)

            val group = ExerciseListItem.VariantGroup("key", "INCLINE PRESS", EquipmentType.BARBELL, emptyList())
            assertEquals("incline press", group.sortKey)
        } finally {
            java.util.Locale.setDefault(previous)
        }
    }

    @Test
    fun `recent-only filter keeps only exercises performed within 30 days and sorts newest first`() =
        runTest(testDispatcher) {
            val nowMs = java.time.Instant.parse("2026-10-28T12:00:00Z").toEpochMilli()
            val threeDaysAgo = java.time.Instant.parse("2026-10-25T12:00:00Z").toEpochMilli()
            val tenDaysAgo = java.time.Instant.parse("2026-10-18T12:00:00Z").toEpochMilli()
            val fortyDaysAgo = java.time.Instant.parse("2026-09-18T12:00:00Z").toEpochMilli()
            every { timeSource.wallClockMs() } returns nowMs
            setUp(
                listOf(
                    meta(1L, "Bench Press", lastPerformedAt = tenDaysAgo),
                    meta(2L, "Incline Press", lastPerformedAt = threeDaysAgo),
                    meta(3L, "Chest Fly", lastPerformedAt = fortyDaysAgo),
                    meta(4L, "Cable Fly", lastPerformedAt = null)
                )
            )
            backgroundScope.launch { viewModel.uiState.collect {} }
            advanceUntilIdle()

            viewModel.setRecentOnlyFilter(true)

            val items = viewModel.uiState.value.groupedExercises[MuscleGroup.CHEST].orEmpty()
                .map { (it as ExerciseListItem.Single).meta.exercise.name }
            assertEquals(listOf("Incline Press", "Bench Press"), items)
            assertTrue(viewModel.uiState.value.filterRecentOnly)
        }

    @Test
    fun `addBrandToGroup creates a custom variant and updates activeBrandPickerGroup`() =
        runTest(testDispatcher) {
            val v1 = meta(1L, "Lat Pulldown", muscle = MuscleGroup.BACK, equipment = EquipmentType.MACHINE, brand = "Gym80")
            val v2 = meta(2L, "Lat Pulldown", muscle = MuscleGroup.BACK, equipment = EquipmentType.MACHINE, brand = "Matrix")
            val group = ExerciseListItem.VariantGroup(
                groupKey = "lat pulldown_MACHINE",
                name = "Lat Pulldown",
                equipment = EquipmentType.MACHINE,
                variants = listOf(v1, v2)
            )
            setUp(listOf(v1, v2))
            coEvery { exerciseRepository.insertOrUpdateExercise(any()) } returns 99L
            viewModel.toggleSelectionMode(true)
            viewModel.openBrandPicker(group)
            advanceUntilIdle()

            viewModel.addBrandToGroup(group, "Cybex")
            advanceUntilIdle()

            coVerify(exactly = 1) {
                exerciseRepository.insertOrUpdateExercise(
                    match {
                        it.id == 0L &&
                            it.name == "Lat Pulldown" &&
                            it.brand == "Cybex" &&
                            it.equipment == EquipmentType.MACHINE &&
                            it.isCustom
                    }
                )
            }
            assertTrue(99L in viewModel.selectedIds.value)
            val updatedBrands = viewModel.activeBrandPickerGroup.value?.variants
                ?.mapNotNull { it.exercise.brand }
                .orEmpty()
            assertTrue("Cybex" in updatedBrands)
        }

    @Test
    fun `openBrandPickerForSingle opens brand picker for 1-variant exercise with startAdding`() =
        runTest(testDispatcher) {
            val single = meta(10L, "Chest Press", muscle = MuscleGroup.CHEST, equipment = EquipmentType.MACHINE, brand = "Matrix")
            setUp(listOf(single))
            backgroundScope.launch { viewModel.uiState.collect {} }
            advanceUntilIdle()

            viewModel.openBrandPickerForSingle(single)
            advanceUntilIdle()

            val group = viewModel.activeBrandPickerGroup.value!!
            assertEquals("Chest Press", group.name)
            assertEquals(listOf(single), group.variants)
            assertTrue(viewModel.uiState.value.brandPickerStartAdding)

            viewModel.closeBrandPicker()
            assertFalse(viewModel.uiState.value.brandPickerStartAdding)
        }

    @Test
    fun `search debounce keeps previous items visible and isLoading false during 300ms window`() =
        runTest {
            val stdDispatcher = StandardTestDispatcher(testScheduler)
            every { exerciseRepository.allExercisesWithPerformance } returns flowOf(
                listOf(
                    meta(1L, "Bench Press"),
                    meta(2L, "Squat", muscle = MuscleGroup.QUADS)
                )
            )
            coEvery { analyticsRepository.getRawPrSetsForExercises(any()) } returns emptyList()
            every { userPrefsRepository.getFavoriteExerciseIds() } returns flowOf(emptySet())
            val vm = ExerciseLibraryViewModel(
                exerciseRepository,
                analyticsRepository,
                trainingProgramRepository,
                loggingRepository,
                userPrefsRepository,
                timeSource,
                stdDispatcher,
                stdDispatcher,
                SavedStateHandle()
            )
            backgroundScope.launch(stdDispatcher) { vm.uiState.collect {} }
            runCurrent()
            advanceTimeBy(301)
            runCurrent()
            assertFalse(vm.uiState.value.isLoading)
            assertEquals(2, vm.uiState.value.groupedExercises.values.flatten().size)

            vm.onSearchQueryChanged("squat")
            advanceTimeBy(150)
            runCurrent()

            // During the 300ms debounce, previous list remains visible with no loading skeleton flash.
            assertFalse(vm.uiState.value.isLoading)
            assertEquals(2, vm.uiState.value.groupedExercises.values.flatten().size)

            advanceTimeBy(200)
            runCurrent()
            assertFalse(vm.uiState.value.isLoading)
            assertEquals(1, vm.uiState.value.groupedExercises.values.flatten().size)
        }
}
