package com.example.mymenuapp.ui.screens.training.program.create

import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.LoggingRepository
import com.example.mymenuapp.data.repository.MuscleGroupTargetRepository
import com.example.mymenuapp.data.repository.ProgramRepository
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.data.repository.UserPreferences
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.testutil.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class ProgramBuilderViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val json = Json { ignoreUnknownKeys = true }
    private val programRepository = mockk<ProgramRepository>(relaxed = true)
    private val exerciseRepository = mockk<ExerciseRepository>(relaxed = true)
    private val trainingProgramRepository = mockk<TrainingProgramRepository>(relaxed = true)
    private val loggingRepository = mockk<LoggingRepository>(relaxed = true)
    private val targetRepository = mockk<MuscleGroupTargetRepository>()
    private val userPrefsRepository = mockk<UserPreferencesRepository>()
    private lateinit var viewModel: ProgramBuilderViewModel

    @Before
    fun setUp() {
        every { targetRepository.getAllTargetsFlow() } returns flowOf(emptyMap())
        every { userPrefsRepository.userPreferencesFlow } returns flowOf(
            UserPreferences(
                startDate = null,
                nextWorkoutIndex = 0,
                hasSeenAiDisclaimer = false,
                barbellWeight = 20.0
            )
        )
        viewModel = ProgramBuilderViewModel(
            json, programRepository, exerciseRepository, trainingProgramRepository,
            loggingRepository, targetRepository, userPrefsRepository, testDispatcher
        )
    }

    // ── canSave gating ──────────────────────────────────────────────

    @Test
    fun `a program cannot be saved with days but no name`() {
        viewModel.addDay()

        assertFalse(viewModel.uiState.value.canSave)
    }

    @Test
    fun `a program cannot be saved with a name but no days`() {
        viewModel.onProgramNameChange("PPL")

        assertFalse(viewModel.uiState.value.canSave)
    }

    @Test
    fun `a program with both a name and at least one day can be saved`() {
        viewModel.onProgramNameChange("PPL")
        viewModel.addDay()

        assertTrue(viewModel.uiState.value.canSave)
    }

    @Test
    fun `removing the last day revokes canSave again`() {
        viewModel.onProgramNameChange("PPL")
        viewModel.addDay()
        val dayId = viewModel.uiState.value.days.single().id

        viewModel.removeDay(dayId)

        assertFalse(viewModel.uiState.value.canSave)
    }

    // ── day management ──────────────────────────────────────────────

    @Test
    fun `added days are auto-named by their position and start expanded`() {
        viewModel.addDay()
        viewModel.addDay()

        val days = viewModel.uiState.value.days
        assertEquals(listOf("Day 1", "Day 2"), days.map { it.name })
        assertEquals(days.last().id, viewModel.uiState.value.expandedDayId)
    }

    @Test
    fun `removing the currently expanded day collapses the panel instead of leaving a dangling id`() {
        viewModel.addDay()
        val dayId = viewModel.uiState.value.days.single().id

        viewModel.removeDay(dayId)

        assertNull(viewModel.uiState.value.expandedDayId)
    }

    @Test
    fun `removing a non-expanded day leaves the expanded one alone`() {
        viewModel.addDay()
        val firstId = viewModel.uiState.value.days.single().id
        viewModel.addDay()
        val secondId = viewModel.uiState.value.days.last().id // this one is expanded

        viewModel.removeDay(firstId)

        assertEquals(secondId, viewModel.uiState.value.expandedDayId)
    }

    @Test
    fun `toggling an already-expanded day collapses it`() {
        viewModel.addDay()
        val dayId = viewModel.uiState.value.days.single().id

        viewModel.toggleDayExpanded(dayId) // already expanded from addDay -> collapse

        assertNull(viewModel.uiState.value.expandedDayId)
    }

    // ── delete confirmation ─────────────────────────────────────────

    @Test
    fun `cancelling a day deletion keeps the day`() {
        viewModel.addDay()
        val dayId = viewModel.uiState.value.days.single().id
        viewModel.requestDeleteDay(dayId)
        assertEquals(dayId, viewModel.deleteConfirmDayId.value)

        viewModel.cancelDeleteDay()

        assertNull(viewModel.deleteConfirmDayId.value)
        assertEquals(1, viewModel.uiState.value.days.size)
    }

    @Test
    fun `confirming a day deletion removes it and clears the confirmation`() {
        viewModel.addDay()
        val dayId = viewModel.uiState.value.days.single().id
        viewModel.requestDeleteDay(dayId)

        viewModel.confirmDeleteDay()

        assertNull(viewModel.deleteConfirmDayId.value)
        assertTrue(viewModel.uiState.value.days.isEmpty())
    }

    @Test
    fun `confirming with no pending deletion is a no-op`() {
        viewModel.addDay()

        viewModel.confirmDeleteDay()

        assertEquals(1, viewModel.uiState.value.days.size)
    }

    // ── reordering ──────────────────────────────────────────────────

    @Test
    fun `reordering moves a day to the target position`() {
        repeat(3) { viewModel.addDay() }
        val ids = viewModel.uiState.value.days.map { it.id }

        viewModel.reorderDayByKey(fromDayId = ids[0], toDayId = ids[2])

        assertEquals(listOf(ids[1], ids[2], ids[0]), viewModel.uiState.value.days.map { it.id })
    }

    @Test
    fun `reordering a day onto itself changes nothing`() {
        repeat(2) { viewModel.addDay() }
        val before = viewModel.uiState.value.days.map { it.id }

        viewModel.reorderDayByKey(fromDayId = before[0], toDayId = before[0])

        assertEquals(before, viewModel.uiState.value.days.map { it.id })
    }

    @Test
    fun `reordering with an unknown day id leaves the order untouched`() {
        repeat(2) { viewModel.addDay() }
        val before = viewModel.uiState.value.days.map { it.id }

        viewModel.reorderDayByKey(fromDayId = before[0], toDayId = 99999L)

        assertEquals(before, viewModel.uiState.value.days.map { it.id })
    }

    // ── rest days ───────────────────────────────────────────────────

    @Test
    fun `rest days per rotation is clamped to the valid range`() {
        viewModel.setRestDaysPerRotation(99)
        assertEquals(7, viewModel.uiState.value.restDaysPerRotation)

        viewModel.setRestDaysPerRotation(-50)
        assertEquals(-1, viewModel.uiState.value.restDaysPerRotation)
    }

    @Test
    fun `changing rest days marks the program dirty so the rotation is actually saved`() {
        // This test used to assert the opposite — that rest days were "view-only" and left the
        // program clean. That was true, and it was the bug: the save path omitted the field, so
        // every save wrote the default back and the analytics heatmap, which reads the persisted
        // value, could only ever see "auto". A lifter on an 8-day rotation had it computed as 7
        // on both screens.
        viewModel.setRestDaysPerRotation(3)

        assertEquals(3, viewModel.uiState.value.restDaysPerRotation)
        assertTrue("rest days define the rotation; it has to persist", viewModel.uiState.value.isDirty)
    }

    // ── the Sets column follows the strategy that owns it ───────────

    private fun addBlockDefaultExercise(): Long {
        coEvery { exerciseRepository.getExercisesByIds(any()) } returns listOf(
            Exercise(id = 7L, name = "Bench Press", primaryMuscles = listOf(MuscleGroup.CHEST))
        )
        viewModel.addDay()
        val dayId = viewModel.uiState.value.days.first().id
        viewModel.onExercisesBatchSelected(dayId, listOf(7L))
        return dayId
    }

    private fun setsOfFirstSlot(): String =
        viewModel.uiState.value.days.first().exercises.first().sets

    @Test
    fun `a back-off slot shows one set, because the rest of the row describes that one set`() {
        // The Kg, Reps and RPE cells are a top-set prescription. A back-off runs at a percentage
        // of that weight and a lower RPE, so it is not covered by them — putting the total here
        // would make the row read as two sets at the top weight. Volume counts the back-offs
        // separately; see PlannedVolumeSummaryTest.
        viewModel.updatePeriodization(BlockType.ACCUMULATION, "RPE-based", weekInBlock = 1)
        addBlockDefaultExercise()

        assertEquals("1", setsOfFirstSlot())
    }

    @Test
    fun `more back-offs do not change the number of top sets`() {
        addBlockDefaultExercise()

        // Accumulation week 3 raises back-offs from two to three. The top set is still one.
        viewModel.updatePeriodization(BlockType.ACCUMULATION, "RPE-based", weekInBlock = 3)

        assertEquals("1", setsOfFirstSlot())
    }

    @Test
    fun `losing back-offs does not revive a value that was sitting unused`() {
        // The bug this pins. Intensification week 3 zeroes the back-offs, handing the column back
        // its authority. Whatever number had been ignored underneath the strategy must not become
        // the plan at that moment.
        addBlockDefaultExercise()
        val dayId = viewModel.uiState.value.days.first().id
        val slotId = viewModel.uiState.value.days.first().exercises.first().id
        viewModel.onCellTapped(dayId, slotId, SlotField.SETS)
        viewModel.onNumpadInput("9")
        assertEquals("the cell is locked in the UI, but the state can still be driven", "9", setsOfFirstSlot())

        viewModel.updatePeriodization(BlockType.INTENSIFICATION, "RPE-based", weekInBlock = 3)

        assertEquals("kun hovedsæt, not the stale 9", "1", setsOfFirstSlot())
    }

    @Test
    fun `a custom strategy takes the column over on the same terms as a block one`() {
        // The lock hangs on the strategy, not on the preset label, so Custom must behave
        // identically. It matters more here than elsewhere: CustomProgressionBottomSheet coerces
        // the back-off count to at least one, so a Custom slot always has back-offs and its Sets
        // cell is permanently derived.
        addBlockDefaultExercise()
        val dayId = viewModel.uiState.value.days.first().id
        val slotId = viewModel.uiState.value.days.first().exercises.first().id
        val customJson = json.encodeToString(
            ProgressionStrategy.serializer(),
            ProgressionStrategy.RpeAuto(targetRpe = 8f, targetReps = 6, backoffSetCount = 3)
        )

        viewModel.applyCustomStrategy(dayId, slotId, customJson, rpe = "8.0", reps = "6", increment = 2.5f)

        val slot = viewModel.uiState.value.days.first().exercises.first()
        assertEquals(ProgressionPreset.CUSTOM, slot.progressionPreset)
        assertEquals("still one top set, three back-offs on top", "1", slot.sets)
    }

    @Test
    fun `a slot that never had back-offs keeps its own count`() {
        // Straight Sets is the case where the column is the only source of truth. Sweeping it up
        // in the sync would silently rewrite every plain exercise in the program.
        viewModel.updatePeriodization(BlockType.PEAK, "RPE-based", weekInBlock = 1) // no back-offs
        addBlockDefaultExercise()
        val dayId = viewModel.uiState.value.days.first().id
        val slotId = viewModel.uiState.value.days.first().exercises.first().id
        viewModel.onCellTapped(dayId, slotId, SlotField.SETS)
        viewModel.onNumpadInput("5")

        viewModel.updatePeriodization(BlockType.PEAK, "RPE-based", weekInBlock = 2)

        assertEquals("5", setsOfFirstSlot())
    }

    // ── a failed save offers a retry that knows what to repeat ──────

    @Test
    fun `a failed save asks to retry the save, not something else`() = runTest(testDispatcher) {
        // withRetry used to be a bare Boolean. Wiring it to one fixed method would have been
        // right for this path and silently wrong for the revert, which needs its own.
        coEvery { programRepository.saveFullProgram(any(), any()) } throws IllegalStateException("disk full")
        viewModel.onProgramNameChange("PPL")
        viewModel.addDay()

        val events = mutableListOf<BuilderSnackbar>()
        backgroundScope.launch { viewModel.snackbarEvent.collect { events.add(it) } }

        viewModel.saveProgramFinal()

        assertEquals(RetryAction.SAVE, events.last().retry)
    }

    // ── reset ───────────────────────────────────────────────────────

    @Test
    fun `resetting for a new program clears all builder state`() {
        viewModel.onProgramNameChange("PPL")
        viewModel.addDay()

        viewModel.resetForNewProgram()

        val state = viewModel.uiState.value
        assertEquals("", state.programName)
        assertTrue(state.days.isEmpty())
        assertFalse(state.isDirty)
        assertFalse(state.canSave)
    }
}
