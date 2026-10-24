package com.example.mymenuapp.ui.screens.training.program.create

import com.example.mymenuapp.data.local.ProgramDao
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.ExerciseSlot
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.WorkoutDayTemplate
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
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
        // FUS-9a: volumeCockpitEnabled-stubben er væk — flaget er slettet i VM (WP9a).
        every { userPrefsRepository.userPreferencesFlow } returns flowOf(
            UserPreferences(
                startDate = null,
                nextWorkoutIndex = 0,
                hasSeenAiDisclaimer = false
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
        viewModel.setRestDaysPerRotation(3)

        assertEquals(3, viewModel.uiState.value.restDaysPerRotation)
        assertTrue("rest days define the rotation; it has to persist", viewModel.uiState.value.isDirty)
    }

    // ── advancing the block week ────────────────────────────────────

    @Test
    fun `advancing from week two moves the macro week forward`() {
        viewModel.updatePeriodization(BlockType.ACCUMULATION, "RPE-based", weekInBlock = 2)

        viewModel.advancePeriodization()

        assertEquals(3, viewModel.uiState.value.weekInBlock)
        assertEquals(2, viewModel.uiState.value.currentWeek)
    }

    @Test
    fun `advancing from the last week rolls into the next block`() {
        viewModel.updatePeriodization(BlockType.ACCUMULATION, "RPE-based", weekInBlock = 4)

        viewModel.advancePeriodization()

        assertEquals(BlockType.INTENSIFICATION, viewModel.uiState.value.blockType)
        assertEquals(1, viewModel.uiState.value.weekInBlock)
        assertEquals(2, viewModel.uiState.value.currentWeek)
    }

    @Test
    fun `applying a block edit leaves the macro week where it is`() {
        viewModel.updatePeriodization(BlockType.ACCUMULATION, "RPE-based", weekInBlock = 2)
        viewModel.advancePeriodization()

        viewModel.updatePeriodization(BlockType.INTENSIFICATION, "RPE-based", weekInBlock = 2)

        assertEquals(2, viewModel.uiState.value.currentWeek)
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

    private fun doubleProgressionOfFirstSlot(): ProgressionStrategy.DoubleProgression =
        json.decodeFromString<ProgressionStrategy>(
            viewModel.uiState.value.days.first().exercises.first().progressionStrategyJson!!
        ) as ProgressionStrategy.DoubleProgression

    @Test
    fun `a back-off slot shows one set, because the rest of the row describes that one set`() {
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
    fun `choosing double progression stores a range around the slot's reps`() {
        val dayId = addBlockDefaultExercise()
        val slotId = viewModel.uiState.value.days.first().exercises.first().id

        viewModel.applyPreset(dayId, slotId, ProgressionPreset.DOUBLE_PROGRESSION)

        val slot = viewModel.uiState.value.days.first().exercises.first()
        assertEquals(ProgressionPreset.DOUBLE_PROGRESSION, slot.progressionPreset)
        val strategy = doubleProgressionOfFirstSlot()
        assertEquals(8, strategy.minReps)
        assertEquals(12, strategy.maxReps)
        assertEquals(slot.rpe.toFloat(), strategy.targetRpe)
    }

    @Test
    fun `a range that puts min above max is ignored`() {
        val dayId = addBlockDefaultExercise()
        val slotId = viewModel.uiState.value.days.first().exercises.first().id
        viewModel.applyPreset(dayId, slotId, ProgressionPreset.DOUBLE_PROGRESSION)

        viewModel.setDoubleProgressionRange(dayId, slotId, minReps = 10, maxReps = 8)

        val strategy = doubleProgressionOfFirstSlot()
        assertEquals(8, strategy.minReps)
        assertEquals(12, strategy.maxReps)
        assertEquals("8", viewModel.uiState.value.days.first().exercises.first().reps)
    }

    @Test
    fun `a range edit moves the strategy and the reps column together`() {
        val dayId = addBlockDefaultExercise()
        val slotId = viewModel.uiState.value.days.first().exercises.first().id
        viewModel.applyPreset(dayId, slotId, ProgressionPreset.DOUBLE_PROGRESSION)

        viewModel.setDoubleProgressionRange(dayId, slotId, minReps = 6, maxReps = 10)

        val strategy = doubleProgressionOfFirstSlot()
        assertEquals(6, strategy.minReps)
        assertEquals(10, strategy.maxReps)
        assertEquals("6", viewModel.uiState.value.days.first().exercises.first().reps)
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

    // ── autosave ────────────────────────────────────────────────────
    // These two cover the ways autosave can damage a real program rather than protect it.

    /** Drives the builder to a saved, non-draft program and returns every write made after that. */
    private suspend fun TestScope.savedProgramWrites(): MutableList<ProgramTemplate> {
        val writes = mutableListOf<ProgramTemplate>()
        coEvery { programRepository.saveFullProgram(any(), any()) } coAnswers {
            writes.add(firstArg())
            // One generated id per day, since performSave indexes this list by day position.
            val days: List<Pair<*, *>> = secondArg()
            42L to days.map { 100L to emptyList<Long>() }
        }
        viewModel.onProgramNameChange("PPL")
        viewModel.addDay()
        viewModel.saveProgramFinal()
        advanceUntilIdle()

        coEvery { programRepository.getProgramById(42L) } returns ProgramTemplate(
            id = 42L, name = "PPL", isDraft = false
        )
        writes.clear()
        return writes
    }

    @Test
    fun `editing a saved program autosaves it instead of waiting for the button`() = runTest(testDispatcher) {
        val writes = savedProgramWrites()

        viewModel.setRestDaysPerRotation(5)
        advanceUntilIdle()

        // Autosave used to bail out on `originalProgramId != null`, so an existing program — the
        // common case — was never written until the save button was pressed.
        assertTrue("an edit to a saved program must reach the database", writes.isNotEmpty())
        assertEquals(5, writes.last().restDaysPerRotation)
        assertFalse(viewModel.uiState.value.isDirty)
    }

    @Test
    fun `autosaving a real program does not demote it to a draft`() = runTest(testDispatcher) {
        val writes = savedProgramWrites()

        viewModel.setRestDaysPerRotation(5)
        advanceUntilIdle()

        // The draft flag was derived from draftProgramId, which is null for a saved program, and
        // fell back to true. Running that against a real program would have marked it a draft and
        // dropped it out of the program list.
        assertTrue(writes.isNotEmpty())
        assertFalse("a saved program must stay out of the draft state", writes.last().isDraft)
    }

    @Test
    fun `undo writes the restored state back rather than only the screen`() = runTest(testDispatcher) {
        val writes = savedProgramWrites()

        viewModel.setRestDaysPerRotation(5)
        advanceUntilIdle()
        writes.clear()

        viewModel.undo()
        advanceUntilIdle()

        // Undo replaced the discard dialog, so it is the only route back. Rolling the screen back
        // without persisting would leave the autosaved value standing on disk.
        assertEquals(-1, viewModel.uiState.value.restDaysPerRotation)
        assertTrue("undo must reach the database", writes.isNotEmpty())
        assertEquals(-1, writes.last().restDaysPerRotation)
    }

    // ── rest days ───────────────────────────────────────────────────

    @Test
    fun `an empty day marked as rest day is saved as rest and leaves the training days`() =
        runTest(testDispatcher) {
            val savedDays = mutableListOf<WorkoutDayTemplate>()
            coEvery { programRepository.saveFullProgram(any(), any()) } coAnswers {
                val days = secondArg<List<Pair<WorkoutDayTemplate, List<ExerciseSlot>>>>()
                savedDays.addAll(days.map { it.first })
                42L to days.mapIndexed { index, _ -> (100L + index) to emptyList<Long>() }
            }
            viewModel.onProgramNameChange("PPL")
            viewModel.addDay()
            viewModel.addDay()
            assertEquals(2, viewModel.programInputs.first().trainingDaysPerRotation)

            viewModel.toggleRestDay(viewModel.uiState.value.days.last().id)
            assertEquals(1, viewModel.programInputs.first().trainingDaysPerRotation)

            viewModel.saveProgramFinal()
            advanceUntilIdle()

            assertTrue(savedDays.last { it.name == "Day 2" }.isRestDay)
        }

    @Test
    fun `loading a program keeps its rest days marked`() = runTest(testDispatcher) {
        coEvery { programRepository.getProgramById(7L) } returns ProgramTemplate(
            id = 7L, name = "PPL", isDraft = false
        )
        coEvery { exerciseRepository.getExercisesByIds(any()) } returns emptyList()
        coEvery { trainingProgramRepository.getDaysWithSlotsForProgram(7L) } returns flowOf(
            listOf(
                ProgramDao.WorkoutDayWithSlots(
                    WorkoutDayTemplate(id = 10L, programId = 7L, name = "Day 1", orderIndex = 0),
                    emptyList()
                ),
                ProgramDao.WorkoutDayWithSlots(
                    WorkoutDayTemplate(
                        id = 11L, programId = 7L, name = "Rest", orderIndex = 1, isRestDay = true
                    ),
                    emptyList()
                )
            )
        )

        viewModel.loadProgram(7L)
        advanceUntilIdle()

        assertEquals(listOf(false, true), viewModel.uiState.value.days.map { it.isRestDay })
    }

    @Test
    fun `a day with exercises cannot be marked as a rest day`() {
        val dayId = addBlockDefaultExercise()

        viewModel.toggleRestDay(dayId)

        assertFalse(viewModel.uiState.value.days.first().isRestDay)
    }

    @Test
    fun `adding an exercise to a rest day turns it back into a training day`() {
        coEvery { exerciseRepository.getExercisesByIds(any()) } returns listOf(
            Exercise(id = 7L, name = "Bench Press", primaryMuscles = listOf(MuscleGroup.CHEST))
        )
        viewModel.addDay()
        val dayId = viewModel.uiState.value.days.first().id
        viewModel.toggleRestDay(dayId)
        assertTrue(viewModel.uiState.value.days.first().isRestDay)

        viewModel.onExercisesBatchSelected(dayId, listOf(7L))

        assertFalse(viewModel.uiState.value.days.first().isRestDay)
    }

    // ── PR-10: the effective target map is built by computeEffectiveTarget ──

    private fun viewModelWithBaselines(baselines: Map<MuscleGroup, Int>): ProgramBuilderViewModel {
        every { targetRepository.getAllTargetsFlow() } returns flowOf(baselines)
        return ProgramBuilderViewModel(
            json, programRepository, exerciseRepository, trainingProgramRepository,
            loggingRepository, targetRepository, userPrefsRepository, testDispatcher
        )
    }

    @Test
    fun `a muscle with no saved baseline is still scaled by the block multiplier`() {
        // The elvis caught the whole `baseline?.times(multiplier)` expression, so a missing
        // baseline dropped out into the raw default and skipped the multiplier entirely.
        val vm = viewModelWithBaselines(emptyMap())

        vm.updatePeriodization(BlockType.ACCUMULATION, "RPE-based", weekInBlock = 4) // ×1.50

        assertEquals(15, vm.uiState.value.muscleGroupTargets[MuscleGroup.BACK])
    }

    @Test
    fun `the same missing baseline scales down in a Peak week`() {
        // Both directions, because at exactly 1.0 the bug is invisible — and a Peak week asking
        // for the same number as an overreach week is what it looked like from the screen.
        val vm = viewModelWithBaselines(emptyMap())

        vm.updatePeriodization(BlockType.PEAK, "RPE-based", weekInBlock = 1) // ×0.55

        assertEquals(6, vm.uiState.value.muscleGroupTargets[MuscleGroup.BACK])
    }

    @Test
    fun `a saved baseline keeps the number it had before`() {
        val vm = viewModelWithBaselines(mapOf(MuscleGroup.BACK to 8))

        vm.updatePeriodization(BlockType.ACCUMULATION, "RPE-based", weekInBlock = 4) // ×1.50

        assertEquals(12, vm.uiState.value.muscleGroupTargets[MuscleGroup.BACK])
    }

    // ── numpad next navigation ──────────────────────────────────────

    @Test
    fun `onNumpadNext advances through SETS to WEIGHT to REPS to RPE within same slot`() {
        addBlockDefaultExercise()
        val dayId = viewModel.uiState.value.days.first().id
        val slotId = viewModel.uiState.value.days.first().exercises.first().id

        viewModel.onCellTapped(dayId, slotId, SlotField.SETS)
        assertEquals(SlotField.SETS, viewModel.uiState.value.activeInput?.field)

        viewModel.onNumpadNext()
        assertEquals(SlotField.WEIGHT, viewModel.uiState.value.activeInput?.field)
        assertEquals(slotId, viewModel.uiState.value.activeInput?.slotId)

        viewModel.onNumpadNext()
        assertEquals(SlotField.REPS, viewModel.uiState.value.activeInput?.field)
        assertEquals(slotId, viewModel.uiState.value.activeInput?.slotId)

        viewModel.onNumpadNext()
        assertEquals(SlotField.RPE, viewModel.uiState.value.activeInput?.field)
        assertEquals(slotId, viewModel.uiState.value.activeInput?.slotId)
    }

    @Test
    fun `onNumpadNext on RPE jumps to SETS of next exercise on same day`() {
        coEvery { exerciseRepository.getExercisesByIds(any()) } returns listOf(
            Exercise(id = 7L, name = "Bench Press", primaryMuscles = listOf(MuscleGroup.CHEST)),
            Exercise(id = 8L, name = "Incline Dumbbell Press", primaryMuscles = listOf(MuscleGroup.CHEST))
        )
        viewModel.addDay()
        val dayId = viewModel.uiState.value.days.first().id
        viewModel.onExercisesBatchSelected(dayId, listOf(7L, 8L))

        val firstSlotId = viewModel.uiState.value.days.first().exercises[0].id
        val secondSlotId = viewModel.uiState.value.days.first().exercises[1].id

        viewModel.onCellTapped(dayId, firstSlotId, SlotField.RPE)
        assertEquals(SlotField.RPE, viewModel.uiState.value.activeInput?.field)
        assertEquals(firstSlotId, viewModel.uiState.value.activeInput?.slotId)

        viewModel.onNumpadNext()

        val active = viewModel.uiState.value.activeInput
        assertEquals(secondSlotId, active?.slotId)
        assertEquals(SlotField.SETS, active?.field)
        assertTrue(active?.isFirstKeystroke == true)
    }

    @Test
    fun `onNumpadNext on RPE on last exercise finishes input`() {
        addBlockDefaultExercise()
        val dayId = viewModel.uiState.value.days.first().id
        val slotId = viewModel.uiState.value.days.first().exercises.first().id

        viewModel.onCellTapped(dayId, slotId, SlotField.RPE)
        viewModel.onNumpadNext()

        assertNull(viewModel.uiState.value.activeInput)
    }
}
