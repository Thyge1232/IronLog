package com.example.mymenuapp.ui.screens.training.program.create

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.mymenuapp.data.local.ProgramDao
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.ExerciseSlot
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.WorkoutDayTemplate
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.LoggingRepository
import com.example.mymenuapp.data.repository.MuscleGroupTargetRepository
import com.example.mymenuapp.data.repository.ProgramRepository
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.data.repository.UserPreferences
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.data.seed.ExerciseSeedData
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.domain.ProgressionStrategyParser
import com.example.mymenuapp.domain.StarterSplitId
import com.example.mymenuapp.domain.TimeSource
import com.example.mymenuapp.domain.volume.CyclePlan
import com.example.mymenuapp.domain.volume.PlannedVolumeCalculator
import com.example.mymenuapp.testutil.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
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
    private var wallClockMs = LocalDate.of(2026, 10, 29)
        .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    private val timeSource = object : TimeSource {
        override fun elapsedRealtimeMs(): Long = 0L
        override fun wallClockMs(): Long = wallClockMs
    }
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
        every { userPrefsRepository.observeAllExerciseRestSeconds() } returns flowOf(emptyMap())
        viewModel = ProgramBuilderViewModel(
            json, programRepository, exerciseRepository, trainingProgramRepository,
            loggingRepository, targetRepository, userPrefsRepository, testDispatcher, timeSource
        )
    }

    // ── canSave gating ──────────────────────────────────────────────

    @Test
    fun `a program cannot be saved with days but no name`() {
        viewModel.addDay()

        assertFalse(viewModel.uiState.value.canSave)
    }

    @Test
    fun `a named program is saveable before it has any days`() {
        // Deleting the last day must not freeze autosave with the old days still on disk (#76).
        viewModel.onProgramNameChange("PPL")

        assertTrue(viewModel.uiState.value.canSave)
    }

    @Test
    fun `a program with both a name and at least one day can be saved`() {
        viewModel.onProgramNameChange("PPL")
        viewModel.addDay()

        assertTrue(viewModel.uiState.value.canSave)
    }

    @Test
    fun `removing the last day leaves the empty program saveable`() {
        viewModel.onProgramNameChange("PPL")
        viewModel.addDay()
        val dayId = viewModel.uiState.value.days.single().id

        viewModel.removeDay(dayId)

        assertTrue(viewModel.uiState.value.canSave)
        assertTrue(viewModel.uiState.value.days.isEmpty())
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
    fun `an eighth day is refused with a visible reason`() = runTest(testDispatcher) {
        repeat(MAX_DAYS_PER_ROTATION) { viewModel.addDay() }
        val events = mutableListOf<BuilderSnackbar>()
        backgroundScope.launch { viewModel.snackbarEvent.collect { events.add(it) } }

        viewModel.addDay()
        runCurrent()

        // VolumeCockpit sizes its window from a 14-day rotation, so an eighth training day
        // would silently fall outside every window it can compute.
        assertEquals(MAX_DAYS_PER_ROTATION, viewModel.uiState.value.days.size)
        assertEquals("Day 7", viewModel.uiState.value.days.last().name)
        assertEquals(1, events.count { it.message.contains("at most 7 days") })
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

    @Test
    fun `setting the program week by cycle index keeps the scheme and the macro week`() {
        viewModel.updatePeriodization(BlockType.ACCUMULATION, "RPE-based", weekInBlock = 1)

        viewModel.setProgramWeekIndex(CyclePlan.currentWeekIndex(BlockType.INTENSIFICATION, 2)!!)

        assertEquals(BlockType.INTENSIFICATION, viewModel.uiState.value.blockType)
        assertEquals(2, viewModel.uiState.value.weekInBlock)
        assertEquals("RPE-based", viewModel.uiState.value.progressionScheme)
        assertEquals(1, viewModel.uiState.value.currentWeek)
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

    private fun repsOfFirstSlot(): String =
        viewModel.uiState.value.days.first().exercises.first().reps

    private fun rpeOfFirstSlot(): String =
        viewModel.uiState.value.days.first().exercises.first().rpe

    private suspend fun plannedChestSets(): Int =
        PlannedVolumeCalculator.computeLedger(
            viewModel.programInputs.first(),
            mapOf(MuscleGroup.CHEST to 10),
            CyclePlan.cycle.first()
        ).first { it.muscle == MuscleGroup.CHEST }.planned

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
    fun `losing back-offs hands the column the total they produced`() {
        // The bug this pins: Intensification week 3 zeroes the back-offs and used to collapse the
        // exercise to a single set. The stale cell value must not come back, but the volume the
        // back-offs produced must survive the switch (R4:UX-009).
        addBlockDefaultExercise()
        val dayId = viewModel.uiState.value.days.first().id
        val slotId = viewModel.uiState.value.days.first().exercises.first().id
        viewModel.onCellTapped(dayId, slotId, SlotField.SETS)
        viewModel.onNumpadInput("9")
        assertEquals("the cell is locked in the UI, but the state can still be driven", "9", setsOfFirstSlot())

        viewModel.updatePeriodization(BlockType.INTENSIFICATION, "RPE-based", weekInBlock = 3)

        assertEquals("one top set plus the two back-offs it replaces", "3", setsOfFirstSlot())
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

    // ── cockpit-stepperen skriver der, hvor planen læses ────────────

    @Test
    fun `the cockpit stepper changes a back-off slot's planned sets`() = runTest(testDispatcher) {
        viewModel.updatePeriodization(BlockType.ACCUMULATION, "RPE-based", weekInBlock = 1)
        val dayId = addBlockDefaultExercise()
        val slotId = viewModel.uiState.value.days.first().exercises.first().id
        assertEquals("1 top + 2 back-offs", 3, plannedChestSets())

        viewModel.updateSlotSets(dayId, slotId, 4, BlockType.ACCUMULATION, weekInBlock = 1)

        val strategy = json.decodeFromString<ProgressionStrategy>(
            viewModel.uiState.value.days.first().exercises.first().progressionStrategyJson!!
        ) as ProgressionStrategy.RpeAuto
        assertEquals(
            ProgressionPreset.CUSTOM,
            viewModel.uiState.value.days.first().exercises.first().progressionPreset
        )
        assertEquals(3, strategy.backoffSetCount)
        assertEquals("the top set stays one; the extra sets are back-offs", "1", setsOfFirstSlot())
        assertEquals(4, plannedChestSets())
    }

    @Test
    fun `the cockpit stepper writes the sets column when the slot has no back-offs`() {
        viewModel.updatePeriodization(BlockType.PEAK, "RPE-based", weekInBlock = 1) // no back-offs
        val dayId = addBlockDefaultExercise()
        val slotId = viewModel.uiState.value.days.first().exercises.first().id

        viewModel.updateSlotSets(dayId, slotId, 5, BlockType.PEAK, weekInBlock = 1)

        assertEquals("5", setsOfFirstSlot())
        val strategy = json.decodeFromString<ProgressionStrategy>(
            viewModel.uiState.value.days.first().exercises.first().progressionStrategyJson!!
        ) as ProgressionStrategy.RpeAuto
        assertEquals(0, strategy.backoffSetCount)
    }

    @Test
    fun `the cockpit stepper reads the active week, not the slot's stale JSON`() =
        runTest(testDispatcher) {
            coEvery { programRepository.getProgramById(7L) } returns ProgramTemplate(
                id = 7L, name = "PPL", isDraft = false,
                blockType = BlockType.ACCUMULATION.name, weekInBlock = 1
            )
            coEvery { exerciseRepository.getExercisesByIds(any()) } returns listOf(
                Exercise(id = 3L, name = "Bench Press", primaryMuscles = listOf(MuscleGroup.CHEST))
            )
            coEvery { trainingProgramRepository.getDaysWithSlotsForProgram(7L) } returns flowOf(
                listOf(
                    ProgramDao.WorkoutDayWithSlots(
                        WorkoutDayTemplate(id = 10L, programId = 7L, name = "Day 1", orderIndex = 0),
                        listOf(
                            ExerciseSlot(
                                id = 11L, workoutDayId = 10L, exerciseId = 3L, orderIndex = 0,
                                targetSets = 1, targetReps = 8, targetRpe = 6.5f,
                                progressionStrategyJson =
                                """{"type":"RpeAuto","targetRpe":6.5,"targetReps":8,"backoffPercentage":0.0,"backoffSetCount":0,"smallestIncrementKg":2.5}""",
                                progressionPreset = ProgressionPreset.BLOCK_DEFAULT.name
                            )
                        )
                    )
                )
            )
            viewModel.loadProgram(7L)
            advanceUntilIdle()
            assertEquals("1 top + 2 back-offs from ACC week 1", 3, plannedChestSets())

            viewModel.updateSlotSets(10L, 11L, 4, BlockType.ACCUMULATION, weekInBlock = 1)

            val strategy = json.decodeFromString<ProgressionStrategy>(
                viewModel.uiState.value.days.single().exercises.single().progressionStrategyJson!!
            ) as ProgressionStrategy.RpeAuto
            assertEquals(
                ProgressionPreset.CUSTOM,
                viewModel.uiState.value.days.single().exercises.single().progressionPreset
            )
            assertEquals(3, strategy.backoffSetCount)
            assertEquals(0.85f, strategy.backoffPercentage)
            assertEquals("the top set stays one", "1", setsOfFirstSlot())
            assertEquals(4, plannedChestSets())
        }

    // ── the slot sheet reads the reps the log will start with ──────

    private fun loadTwoBenchSlots() {
        coEvery { programRepository.getProgramById(7L) } returns ProgramTemplate(
            id = 7L, name = "PPL", isDraft = false,
            blockType = BlockType.ACCUMULATION.name, weekInBlock = 1
        )
        coEvery { exerciseRepository.getExercisesByIds(any()) } returns listOf(
            Exercise(id = 3L, name = "Bench Press", primaryMuscles = listOf(MuscleGroup.CHEST))
        )
        coEvery { trainingProgramRepository.getDaysWithSlotsForProgram(7L) } returns flowOf(
            listOf(
                ProgramDao.WorkoutDayWithSlots(
                    WorkoutDayTemplate(id = 10L, programId = 7L, name = "Day 1", orderIndex = 0),
                    listOf(
                        ExerciseSlot(
                            id = 11L, workoutDayId = 10L, exerciseId = 3L, orderIndex = 0,
                            targetSets = 1, targetReps = 6, targetRpe = 8f,
                            progressionPreset = ProgressionPreset.BLOCK_DEFAULT.name
                        ),
                        ExerciseSlot(
                            id = 12L, workoutDayId = 10L, exerciseId = 3L, orderIndex = 1,
                            targetSets = 1, targetReps = 6, targetRpe = 8f,
                            progressionPreset = ProgressionPreset.BLOCK_DEFAULT.name
                        )
                    )
                )
            )
        )
    }

    private fun plannedBench(id: Long, order: Int, nextReps: Int?) = PlannedExercise(
        id = id, exerciseId = 3L, workoutId = 9L, order = order,
        targetSets = 1, targetReps = 6, nextSessionTargetReps = nextReps
    )

    @Test
    fun `the next-session reps come from the matched last row, not the slot`() =
        runTest(testDispatcher) {
            loadTwoBenchSlots()
            coEvery { loggingRepository.getLastCompletedExercisesForDay(10L) } returns listOf(
                plannedBench(id = 22L, order = 1, nextReps = 8),
                plannedBench(id = 21L, order = 0, nextReps = 5)
            )
            viewModel.loadProgram(7L)
            advanceUntilIdle()

            assertEquals(5, viewModel.getNextSessionRepsForSlot(11L))
            assertEquals(8, viewModel.getNextSessionRepsForSlot(12L))
        }

    @Test
    fun `a missing or non-positive next-session target keeps the slot reps`() =
        runTest(testDispatcher) {
            loadTwoBenchSlots()
            coEvery { loggingRepository.getLastCompletedExercisesForDay(10L) } returns listOf(
                plannedBench(id = 21L, order = 0, nextReps = 0)
            )
            viewModel.loadProgram(7L)
            advanceUntilIdle()

            assertNull(viewModel.getNextSessionRepsForSlot(11L))
            assertNull(viewModel.getNextSessionRepsForSlot(12L))
        }

    @Test
    fun `editing a slot's reps drops the carried-over reps for that slot only`() =
        runTest(testDispatcher) {
            loadTwoBenchSlots()
            coEvery { loggingRepository.getLastCompletedExercisesForDay(10L) } returns listOf(
                plannedBench(id = 21L, order = 0, nextReps = 5),
                plannedBench(id = 22L, order = 1, nextReps = 8)
            )
            viewModel.loadProgram(7L)
            advanceUntilIdle()

            viewModel.onSwipeStep(10L, 11L, SlotField.REPS, 1)

            assertNull(viewModel.getNextSessionRepsForSlot(11L))
            assertEquals(8, viewModel.getNextSessionRepsForSlot(12L))
        }

    @Test
    fun `BLOCK_DEFAULT ignores last session's next target RPE so preview matches block week`() =
        runTest(testDispatcher) {
            loadTwoBenchSlots()
            coEvery { loggingRepository.getLastCompletedExercisesForDay(10L) } returns listOf(
                plannedBench(id = 21L, order = 0, nextReps = 5).copy(nextSessionTargetRpe = 7.5f),
                plannedBench(id = 22L, order = 1, nextReps = 8).copy(nextSessionTargetRpe = 8.5f)
            )
            viewModel.loadProgram(7L)
            advanceUntilIdle()

            assertNull(viewModel.getNextSessionRpeForSlot(11L))
            assertNull(viewModel.getNextSessionRpeForSlot(12L))
        }

    @Test
    fun `the next-session RPE comes from the matched last row for non-block presets and ignores zero`() =
        runTest(testDispatcher) {
            coEvery { programRepository.getProgramById(7L) } returns ProgramTemplate(
                id = 7L, name = "PPL", isDraft = false,
                blockType = BlockType.ACCUMULATION.name, weekInBlock = 1
            )
            coEvery { exerciseRepository.getExercisesByIds(any()) } returns listOf(
                Exercise(id = 3L, name = "Bench Press", primaryMuscles = listOf(MuscleGroup.CHEST))
            )
            coEvery { trainingProgramRepository.getDaysWithSlotsForProgram(7L) } returns flowOf(
                listOf(
                    ProgramDao.WorkoutDayWithSlots(
                        WorkoutDayTemplate(id = 10L, programId = 7L, name = "Day 1", orderIndex = 0),
                        listOf(
                            ExerciseSlot(
                                id = 11L, workoutDayId = 10L, exerciseId = 3L, orderIndex = 0,
                                targetSets = 1, targetReps = 6, targetRpe = 8f,
                                progressionPreset = ProgressionPreset.CUSTOM.name
                            ),
                            ExerciseSlot(
                                id = 12L, workoutDayId = 10L, exerciseId = 3L, orderIndex = 1,
                                targetSets = 1, targetReps = 6, targetRpe = 8f,
                                progressionPreset = ProgressionPreset.CUSTOM.name
                            )
                        )
                    )
                )
            )
            coEvery { loggingRepository.getLastCompletedExercisesForDay(10L) } returns listOf(
                plannedBench(id = 21L, order = 0, nextReps = 5).copy(nextSessionTargetRpe = 7.5f),
                plannedBench(id = 22L, order = 1, nextReps = 8).copy(nextSessionTargetRpe = 0f)
            )
            viewModel.loadProgram(7L)
            advanceUntilIdle()

            assertEquals(7.5f, viewModel.getNextSessionRpeForSlot(11L))
            assertNull(viewModel.getNextSessionRpeForSlot(12L))
        }

    @Test
    fun `the notes history asks for the date the injected clock shows`() =
        runTest(testDispatcher) {
            wallClockMs = LocalDate.of(2026, 11, 2)
                .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
            coEvery { loggingRepository.getPreviousNotesForExercise(5L, any()) } returns emptyList()

            viewModel.getPreviousNotesForExercise(5L)

            assertEquals(LocalDate.of(2026, 11, 2), viewModel.today)
            coVerify { loggingRepository.getPreviousNotesForExercise(5L, LocalDate.of(2026, 11, 2)) }
        }

    @Test
    fun `make active saves the program and then activates the saved id`() =
        runTest(testDispatcher) {
            loadTwoBenchSlots()
            coEvery { programRepository.saveFullProgram(any(), any()) } coAnswers {
                val days: List<Pair<*, *>> = secondArg()
                7L to days.map { 10L to emptyList<Long>() }
            }
            viewModel.loadProgram(7L)
            advanceUntilIdle()

            viewModel.activateProgram()
            advanceUntilIdle()

            coVerify { trainingProgramRepository.activateProgram(7L) }
            assertTrue(viewModel.uiState.value.originalIsActive)
        }

    @Test
    fun `make active does nothing while the program cannot be saved`() =
        runTest(testDispatcher) {
            viewModel.addDay()

            viewModel.activateProgram()
            advanceUntilIdle()

            coVerify(exactly = 0) { trainingProgramRepository.activateProgram(any()) }
        }

    @Test
    fun `make active tells the screen only after the activation succeeded`() =
        runTest(testDispatcher) {
            loadTwoBenchSlots()
            coEvery { programRepository.saveFullProgram(any(), any()) } coAnswers {
                val days: List<Pair<*, *>> = secondArg()
                7L to days.map { 10L to emptyList<Long>() }
            }
            viewModel.loadProgram(7L)
            advanceUntilIdle()
            val calls = mutableListOf<String>()
            coEvery { trainingProgramRepository.activateProgram(7L) } coAnswers { calls += "activated" }

            viewModel.activateProgram { calls += "screen:$it" }
            advanceUntilIdle()

            assertEquals(listOf("activated", "screen:7"), calls)
        }

    @Test
    fun `make active keeps the builder open when the program was deleted`() =
        runTest(testDispatcher) {
            coEvery { programRepository.saveFullProgram(any(), any()) } returns null
            viewModel.onProgramNameChange("PPL")
            viewModel.addDay()
            advanceUntilIdle()
            val events = mutableListOf<BuilderSnackbar>()
            backgroundScope.launch { viewModel.snackbarEvent.collect { events.add(it) } }
            var leftTo: Long? = null

            viewModel.activateProgram { leftTo = it }
            advanceUntilIdle()

            assertNull(leftTo)
            assertTrue(events.any { it.message.contains("no longer exists") })
            coVerify(exactly = 0) { trainingProgramRepository.activateProgram(any()) }
        }

    @Test
    fun `a failed activation keeps the builder open and says so`() =
        runTest(testDispatcher) {
            loadTwoBenchSlots()
            coEvery { programRepository.saveFullProgram(any(), any()) } coAnswers {
                val days: List<Pair<*, *>> = secondArg()
                7L to days.map { 10L to emptyList<Long>() }
            }
            viewModel.loadProgram(7L)
            advanceUntilIdle()
            coEvery { trainingProgramRepository.activateProgram(7L) } throws IllegalStateException("db")
            val events = mutableListOf<BuilderSnackbar>()
            backgroundScope.launch { viewModel.snackbarEvent.collect { events.add(it) } }
            var leftTo: Long? = null

            viewModel.activateProgram { leftTo = it }
            advanceUntilIdle()

            assertNull(leftTo)
            assertTrue(events.any { it.message.contains("Could not activate") })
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

    @Test
    fun `the cockpit retry saves and reports success`() = runTest(testDispatcher) {
        coEvery { programRepository.saveFullProgram(any(), any()) } coAnswers {
            val days: List<Pair<*, *>> = secondArg()
            42L to days.map { 100L to emptyList<Long>() }
        }
        viewModel.onProgramNameChange("PPL")
        viewModel.addDay()
        val saved = mutableListOf<Long>()
        backgroundScope.launch { viewModel.saveSuccess.collect { saved.add(it) } }

        viewModel.onSave()
        advanceUntilIdle()

        assertEquals(listOf(42L), saved)
    }

    // ── reset ───────────────────────────────────────────────────────

    @Test
    fun `resetting for a new program clears draft state and starts with Day 1`() {
        viewModel.onProgramNameChange("PPL")
        viewModel.addDay()

        viewModel.resetForNewProgram()

        val state = viewModel.uiState.value
        assertEquals("", state.programName)
        assertEquals(listOf("Day 1"), state.days.map { it.name })
        assertEquals(state.days.single().id, state.expandedDayId)
        assertFalse(state.isDirty)
        assertFalse(state.canSave)
    }

    @Test
    fun `entering a new program a second time keeps the draft`() {
        // Coming back from the exercise library recomposes the screen; the old code wiped the
        // program and made the returned picks land on a day that no longer existed (R3:LOGIC-003).
        viewModel.resetForNewProgram()
        viewModel.onProgramNameChange("PPL")
        viewModel.addDay()
        val dayIds = viewModel.uiState.value.days.map { it.id }

        viewModel.resetForNewProgram()

        assertEquals("PPL", viewModel.uiState.value.programName)
        assertEquals(dayIds, viewModel.uiState.value.days.map { it.id })
    }

    @Test
    fun `picks for a day that is gone are dropped`() {
        // The library hands its picks back asynchronously; when the reset used to wipe the day in
        // between, the batch matched no day and the picks vanished without a word.
        coEvery { exerciseRepository.getExercisesByIds(any()) } returns listOf(
            Exercise(id = 7L, name = "Bench Press")
        )
        viewModel.addDay()
        val dayId = viewModel.uiState.value.days.single().id
        viewModel.removeDay(dayId)

        viewModel.onExercisesBatchSelected(dayId, listOf(7L))

        assertTrue(viewModel.uiState.value.days.isEmpty())
    }

    // ── every builder mutation is undoable ──────────────────────────

    @Test
    fun `adding, renaming and deleting a day can each be undone`() {
        viewModel.addDay()
        val dayId = viewModel.uiState.value.days.single().id

        viewModel.addDay()
        viewModel.undo()
        assertEquals(listOf(dayId), viewModel.uiState.value.days.map { it.id })

        viewModel.updateDayName(dayId, "Push")
        assertEquals("Push", viewModel.uiState.value.days.single().name)
        viewModel.undo()
        assertEquals("Day 1", viewModel.uiState.value.days.single().name)

        viewModel.removeDay(dayId)
        assertTrue(viewModel.uiState.value.days.isEmpty())
        viewModel.undo()
        assertEquals(dayId, viewModel.uiState.value.days.single().id)
    }

    @Test
    fun `reordering days and toggling a rest day can each be undone`() {
        repeat(2) { viewModel.addDay() }
        val ids = viewModel.uiState.value.days.map { it.id }

        viewModel.reorderDayByKey(fromDayId = ids[0], toDayId = ids[1])
        assertEquals(listOf(ids[1], ids[0]), viewModel.uiState.value.days.map { it.id })
        viewModel.undo()
        assertEquals(ids, viewModel.uiState.value.days.map { it.id })

        viewModel.toggleRestDay(ids[1])
        assertTrue(viewModel.uiState.value.days.last().isRestDay)
        viewModel.undo()
        assertFalse(viewModel.uiState.value.days.last().isRestDay)
    }

    @Test
    fun `adding, reordering and removing exercises can each be undone`() {
        coEvery { exerciseRepository.getExercisesByIds(any()) } returns listOf(
            Exercise(id = 7L, name = "Bench Press"),
            Exercise(id = 8L, name = "Incline Press"),
            Exercise(id = 9L, name = "Fly")
        )
        viewModel.addDay()
        val dayId = viewModel.uiState.value.days.single().id
        viewModel.onExercisesBatchSelected(dayId, listOf(7L, 8L))
        val ids = viewModel.uiState.value.days.single().exercises.map { it.id }
        assertEquals(2, ids.size)

        viewModel.reorderExerciseByKey(fromSlotId = ids[0], toSlotId = ids[1])
        assertEquals(listOf(ids[1], ids[0]), viewModel.uiState.value.days.single().exercises.map { it.id })
        viewModel.undo()
        assertEquals(ids, viewModel.uiState.value.days.single().exercises.map { it.id })

        viewModel.onExercisesBatchSelected(dayId, listOf(9L))
        assertEquals(3, viewModel.uiState.value.days.single().exercises.size)
        viewModel.undo()
        assertEquals(2, viewModel.uiState.value.days.single().exercises.size)

        viewModel.removeExerciseFromDay(dayId, ids[0])
        assertEquals(1, viewModel.uiState.value.days.single().exercises.size)
        viewModel.undo()
        assertEquals(2, viewModel.uiState.value.days.single().exercises.size)
    }

    // R9:DS-012 (#125.3): sletningen vises som "<navn> removed" med Undo i builderens snackbar.
    @Test
    fun `removing an exercise names it in an undo snackbar`() = runTest(testDispatcher) {
        coEvery { exerciseRepository.getExercisesByIds(any()) } returns listOf(
            Exercise(id = 7L, name = "Bench Press")
        )
        viewModel.addDay()
        val dayId = viewModel.uiState.value.days.single().id
        viewModel.onExercisesBatchSelected(dayId, listOf(7L))
        val slotId = viewModel.uiState.value.days.single().exercises.single().id
        val events = mutableListOf<BuilderSnackbar>()
        backgroundScope.launch { viewModel.snackbarEvent.collect { events.add(it) } }

        viewModel.removeExerciseFromDay(dayId, slotId)
        runCurrent()

        val removal = events.single { it.message == "Bench Press removed" }
        assertTrue(removal.withUndo)
    }

    @Test
    fun `removing the preset offers undo and restores the strategy`() = runTest(testDispatcher) {
        val dayId = addBlockDefaultExercise()
        val slotId = viewModel.uiState.value.days.first().exercises.first().id
        val events = mutableListOf<BuilderSnackbar>()
        backgroundScope.launch { viewModel.snackbarEvent.collect { events.add(it) } }

        viewModel.applyPreset(dayId, slotId, ProgressionPreset.NONE)
        runCurrent()

        val removal = events.single { it.message == "Progression removed" }
        assertTrue(removal.withUndo)
        assertEquals(
            ProgressionPreset.NONE,
            viewModel.uiState.value.days.first().exercises.first().progressionPreset
        )

        viewModel.undo()
        assertEquals(
            ProgressionPreset.BLOCK_DEFAULT,
            viewModel.uiState.value.days.first().exercises.first().progressionPreset
        )
    }

    @Test
    fun `preset, range and custom strategy edits can each be undone`() {
        val dayId = addBlockDefaultExercise()
        val slotId = viewModel.uiState.value.days.first().exercises.first().id
        val blockJson = viewModel.uiState.value.days.first().exercises.first().progressionStrategyJson

        viewModel.applyPreset(dayId, slotId, ProgressionPreset.STRAIGHT_SETS)
        assertEquals(
            ProgressionPreset.STRAIGHT_SETS,
            viewModel.uiState.value.days.first().exercises.first().progressionPreset
        )
        viewModel.undo()
        assertEquals(
            ProgressionPreset.BLOCK_DEFAULT,
            viewModel.uiState.value.days.first().exercises.first().progressionPreset
        )
        assertEquals(blockJson, viewModel.uiState.value.days.first().exercises.first().progressionStrategyJson)

        viewModel.applyPreset(dayId, slotId, ProgressionPreset.DOUBLE_PROGRESSION)
        viewModel.setDoubleProgressionRange(dayId, slotId, minReps = 6, maxReps = 10)
        assertEquals("6", viewModel.uiState.value.days.first().exercises.first().reps)
        viewModel.undo()
        assertEquals("8", viewModel.uiState.value.days.first().exercises.first().reps)

        val customJson = json.encodeToString(
            ProgressionStrategy.serializer(),
            ProgressionStrategy.RpeAuto(targetRpe = 8f, targetReps = 6, backoffSetCount = 0)
        )
        viewModel.applyCustomStrategy(dayId, slotId, customJson, rpe = "8.0", reps = "6", increment = 2.5f)
        assertEquals(
            ProgressionPreset.CUSTOM,
            viewModel.uiState.value.days.first().exercises.first().progressionPreset
        )
        viewModel.undo()
        assertEquals(
            ProgressionPreset.DOUBLE_PROGRESSION,
            viewModel.uiState.value.days.first().exercises.first().progressionPreset
        )
    }

    @Test
    fun `re-picking the preset a slot already has leaves no undo step`() {
        val dayId = addBlockDefaultExercise()
        val slotId = viewModel.uiState.value.days.first().exercises.first().id
        viewModel.applyPreset(dayId, slotId, ProgressionPreset.STRAIGHT_SETS)
        val canUndoBefore = viewModel.canUndo.value

        viewModel.applyPreset(dayId, slotId, ProgressionPreset.STRAIGHT_SETS)

        assertEquals("a no-op preset pick must not change canUndo", canUndoBefore, viewModel.canUndo.value)
        viewModel.undo()
        assertEquals(
            "one undo must reach the state before the real change, not stop on the no-op",
            ProgressionPreset.BLOCK_DEFAULT,
            viewModel.uiState.value.days.first().exercises.first().progressionPreset
        )
    }

    @Test
    fun `strategy notes can be undone too`() {
        val dayId = addBlockDefaultExercise()
        val slotId = viewModel.uiState.value.days.first().exercises.first().id

        viewModel.applyNotes(dayId, slotId, "Elbows in")
        assertEquals("Elbows in", viewModel.uiState.value.days.first().exercises.first().notes)
        viewModel.undo()
        assertNull(viewModel.uiState.value.days.first().exercises.first().notes)
    }

    // ── RPE on a synced slot asks first ─────────────────────────────

    @Test
    fun `editing RPE on a synced slot asks before the slot goes custom`() {
        val dayId = addBlockDefaultExercise()
        val slotId = viewModel.uiState.value.days.first().exercises.first().id

        viewModel.onCellTapped(dayId, slotId, SlotField.RPE)

        assertEquals(
            ProgressionPreset.BLOCK_DEFAULT,
            viewModel.uiState.value.days.first().exercises.first().progressionPreset
        )
        assertNull(viewModel.uiState.value.activeInput)
        assertEquals(
            PendingRpeCustom(dayId, slotId, opensInput = true),
            viewModel.pendingRpeCustom.value
        )

        viewModel.confirmRpeCustom()

        assertEquals(
            ProgressionPreset.CUSTOM,
            viewModel.uiState.value.days.first().exercises.first().progressionPreset
        )
        assertEquals(SlotField.RPE, viewModel.uiState.value.activeInput?.field)
        assertEquals(slotId, viewModel.uiState.value.activeInput?.slotId)
    }

    @Test
    fun `declining the RPE question leaves the slot on the block`() {
        val dayId = addBlockDefaultExercise()
        val slotId = viewModel.uiState.value.days.first().exercises.first().id
        val before = viewModel.uiState.value.days

        viewModel.onCellTapped(dayId, slotId, SlotField.RPE)
        viewModel.cancelRpeCustom()

        assertEquals(before, viewModel.uiState.value.days)
        assertNull(viewModel.uiState.value.activeInput)
        assertNull(viewModel.pendingRpeCustom.value)
    }

    @Test
    fun `a custom RPE reaches the strategy JSON without waiting for a save`() {
        val dayId = addBlockDefaultExercise()
        val slotId = viewModel.uiState.value.days.first().exercises.first().id
        viewModel.onCellTapped(dayId, slotId, SlotField.RPE)
        viewModel.confirmRpeCustom()

        viewModel.onNumpadInput("9")
        viewModel.onNumpadDone()

        val strategy = json.decodeFromString<ProgressionStrategy>(
            viewModel.uiState.value.days.first().exercises.first().progressionStrategyJson!!
        ) as ProgressionStrategy.RpeAuto
        assertEquals(9.0f, strategy.targetRpe, 0.001f)
    }

    @Test
    fun `closing the numpad persists the typed value`() = runTest(testDispatcher) {
        // Typing runs with autoSave off; without a write on Done the header's "Saved HH:MM" and
        // the database both described the value from before the edit.
        val savedReps = mutableListOf<Int>()
        coEvery { programRepository.saveFullProgram(any(), any()) } coAnswers {
            val days = secondArg<List<Pair<WorkoutDayTemplate, List<ExerciseSlot>>>>()
            savedReps.add(days.first().second.first().targetReps)
            42L to days.mapIndexed { index, _ -> (100L + index) to emptyList<Long>() }
        }
        viewModel.onProgramNameChange("PPL")
        addBlockDefaultExercise()
        advanceUntilIdle()
        val dayId = viewModel.uiState.value.days.first().id
        val slotId = viewModel.uiState.value.days.first().exercises.first().id

        viewModel.onCellTapped(dayId, slotId, SlotField.REPS)
        viewModel.onNumpadInput("5")
        viewModel.onNumpadDone()
        advanceUntilIdle()

        assertEquals("the typed reps must reach the database", 5, savedReps.last())
    }

    // ── load keeps what is stored ──────────────────────────────────

    @Test
    fun `loading a program keeps the stored set count`() = runTest(testDispatcher) {
        coEvery { programRepository.getProgramById(7L) } returns ProgramTemplate(
            id = 7L, name = "PPL", isDraft = false
        )
        coEvery { exerciseRepository.getExercisesByIds(any()) } returns listOf(
            Exercise(id = 3L, name = "Squat")
        )
        coEvery { trainingProgramRepository.getDaysWithSlotsForProgram(7L) } returns flowOf(
            listOf(
                ProgramDao.WorkoutDayWithSlots(
                    WorkoutDayTemplate(id = 10L, programId = 7L, name = "Day 1", orderIndex = 0),
                    listOf(
                        ExerciseSlot(
                            id = 5L,
                            workoutDayId = 10L,
                            exerciseId = 3L,
                            orderIndex = 0,
                            targetSets = 3,
                            progressionStrategyJson =
                            """{"type":"RpeAuto","targetRpe":7.0,"targetReps":8,"backoffPercentage":0.85,"backoffSetCount":2,"smallestIncrementKg":2.5}""",
                            progressionPreset = ProgressionPreset.BLOCK_DEFAULT.name
                        )
                    )
                )
            )
        )

        viewModel.loadProgram(7L)
        advanceUntilIdle()

        assertEquals("3", viewModel.uiState.value.days.single().exercises.single().sets)
    }

    // ── autosave owns the program row ──────────────────────────────

    @Test
    fun `a new program keeps one row across autosaves`() = runTest(testDispatcher) {
        val ids = mutableListOf<Long>()
        coEvery { programRepository.saveFullProgram(any(), any()) } coAnswers {
            ids.add(firstArg<ProgramTemplate>().id)
            val days = secondArg<List<Pair<WorkoutDayTemplate, List<ExerciseSlot>>>>()
            42L to days.mapIndexed { index, _ -> (100L + index) to emptyList<Long>() }
        }
        viewModel.onProgramNameChange("PPL")
        viewModel.addDay()
        advanceUntilIdle()

        viewModel.setRestDaysPerRotation(2)
        advanceUntilIdle()

        assertEquals(listOf(0L, 42L), ids)
        assertEquals(42L, viewModel.uiState.value.originalProgramId)
    }

    @Test
    fun `an edit during an in-flight save preserves isDirty = true`() = runTest(testDispatcher) {
        val saveEntered = CompletableDeferred<Unit>()
        val saveRelease = CompletableDeferred<Unit>()
        var saveCalls = 0
        coEvery { programRepository.saveFullProgram(any(), any()) } coAnswers {
            saveCalls++
            saveEntered.complete(Unit)
            saveRelease.await()
            val days = secondArg<List<Pair<WorkoutDayTemplate, List<ExerciseSlot>>>>()
            42L to days.map { 100L to emptyList<Long>() }
        }

        viewModel.onProgramNameChange("Initial")
        viewModel.addDay()
        viewModel.flushPendingSave()
        saveEntered.await()

        viewModel.onProgramNameChange("Edited During Save")
        assertTrue(viewModel.uiState.value.isDirty)

        saveRelease.complete(Unit)
        runCurrent()

        assertTrue("isDirty must stay true when edited during save", viewModel.uiState.value.isDirty)

        viewModel.flushPendingSave()
        viewModel.flushPendingSave()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isDirty)
        assertEquals("double flushPendingSave on exit must save the new edit once", 2, saveCalls)
    }

    @Test
    fun `reorderExerciseByKey matches by stable uiKey after autosave remaps slot id`() = runTest(testDispatcher) {
        coEvery { exerciseRepository.getExercisesByIds(any()) } returns listOf(
            Exercise(id = 1L, name = "Squat"),
            Exercise(id = 2L, name = "Bench")
        )
        coEvery { programRepository.saveFullProgram(any(), any()) } returns (
            42L to listOf(100L to listOf(501L, 502L))
        )
        viewModel.onProgramNameChange("Strength")
        viewModel.addDay()
        val tempDayId = viewModel.uiState.value.days.first().id
        viewModel.onExercisesBatchSelected(tempDayId, listOf(1L, 2L))
        val initialSlots = viewModel.uiState.value.days.first().exercises
        val uiKey0 = initialSlots[0].uiKey
        val uiKey1 = initialSlots[1].uiKey

        advanceUntilIdle()
        val remappedSlots = viewModel.uiState.value.days.first().exercises
        assertEquals(501L, remappedSlots[0].id)
        assertEquals(uiKey0, remappedSlots[0].uiKey)

        viewModel.reorderExerciseByKey(uiKey0, uiKey1)
        val reordered = viewModel.uiState.value.days.first().exercises
        assertEquals(listOf(502L, 501L), reordered.map { it.id })
    }

    @Test
    fun `pendingAddExerciseDayId is persisted in savedStateHandle`() {
        val handle = SavedStateHandle()
        val vm = ProgramBuilderViewModel(
            json, programRepository, exerciseRepository, trainingProgramRepository,
            loggingRepository, targetRepository, userPrefsRepository, testDispatcher, timeSource, handle
        )
        vm.beginAddExercise(123L)
        assertEquals(123L, handle.get<Long>("pending_add_exercise_day_id"))
        assertEquals(123L, vm.pendingAddExerciseDayId.value)
    }

    @Test
    fun `deleting the last day reaches the database`() = runTest(testDispatcher) {
        val dayCounts = mutableListOf<Int>()
        coEvery { programRepository.saveFullProgram(any(), any()) } coAnswers {
            val days = secondArg<List<Pair<WorkoutDayTemplate, List<ExerciseSlot>>>>()
            dayCounts.add(days.size)
            42L to days.mapIndexed { index, _ -> (100L + index) to emptyList<Long>() }
        }
        viewModel.onProgramNameChange("PPL")
        viewModel.addDay()
        advanceUntilIdle()
        assertEquals(1, dayCounts.last())

        viewModel.removeDay(viewModel.uiState.value.days.single().id)
        advanceUntilIdle()

        assertEquals(0, dayCounts.last())
    }

    // ── autosave ────────────────────────────────────────────────────
    // These cover the ways autosave can damage a real program rather than protect it.

    @Test
    fun `autosave after a deletion writes nothing and stays stopped`() = runTest(testDispatcher) {
        val saves = mutableListOf<Long>()
        coEvery { programRepository.saveFullProgram(any(), any()) } coAnswers {
            val id = firstArg<ProgramTemplate>().id
            saves.add(id)
            val days: List<Pair<*, *>> = secondArg()
            // A real id with no row is what the repository reports for a deleted program.
            if (id == 0L) 42L to days.map { 100L to emptyList<Long>() } else null
        }
        viewModel.onProgramNameChange("PPL")
        viewModel.addDay()
        advanceUntilIdle()
        assertEquals(42L, viewModel.uiState.value.originalProgramId)
        saves.clear()

        viewModel.setRestDaysPerRotation(2)
        advanceUntilIdle()
        viewModel.setRestDaysPerRotation(3)
        advanceUntilIdle()

        assertEquals("only the write that found the row gone", 1, saves.size)
        assertEquals("no copy may be inserted for the deleted program", 0, saves.count { it == 0L })
    }

    @Test
    fun `pressing save after the deletion is reported, not silently dropped`() = runTest(testDispatcher) {
        coEvery { programRepository.saveFullProgram(any(), any()) } returns null
        viewModel.onProgramNameChange("PPL")
        viewModel.addDay()
        advanceUntilIdle()   // autosave is where the row is found to be gone

        val events = mutableListOf<BuilderSnackbar>()
        backgroundScope.launch { viewModel.snackbarEvent.collect { events.add(it) } }
        viewModel.saveProgramFinal()
        advanceUntilIdle()

        assertTrue(
            "the user must be told why nothing was written",
            events.any { it.message.contains("no longer exists") }
        )
        coVerify(exactly = 1) { programRepository.saveFullProgram(any(), any()) }
    }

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

    @Test
    fun `undo of a deleted day saves its original ids so the rows can be found`() = runTest(testDispatcher) {
        val payloads = mutableListOf<List<Pair<WorkoutDayTemplate, List<ExerciseSlot>>>>()
        var nextDayId = 100L
        var nextSlotId = 200L
        val liveDayIds = mutableSetOf<Long>()
        val liveSlotIds = mutableSetOf<Long>()
        coEvery { programRepository.saveFullProgram(any(), any()) } coAnswers {
            val days = secondArg<List<Pair<WorkoutDayTemplate, List<ExerciseSlot>>>>()
            payloads.add(days)
            // Stands in for ProgramDao: a positive id the program no longer holds is inserted anew.
            liveDayIds.retainAll(days.map { it.first.id }.filter { it > 0 }.toSet())
            liveSlotIds.retainAll(days.flatMap { it.second }.map { it.id }.filter { it > 0 }.toSet())
            42L to days.map { (day, slots) ->
                val dayId = if (day.id > 0 && day.id in liveDayIds) day.id
                else (nextDayId++).also { liveDayIds.add(it) }
                dayId to slots.map { slot ->
                    if (slot.id > 0 && slot.id in liveSlotIds) slot.id
                    else (nextSlotId++).also { liveSlotIds.add(it) }
                }
            }
        }
        coEvery { exerciseRepository.getExercisesByIds(any()) } returns
                listOf(Exercise(id = 7L, name = "Bench Press"))
        coEvery { programRepository.getProgramById(42L) } returns
                ProgramTemplate(id = 42L, name = "PPL", isDraft = false)

        viewModel.onProgramNameChange("PPL")
        viewModel.addDay()
        viewModel.onExercisesBatchSelected(viewModel.uiState.value.days.single().id, listOf(7L))
        advanceUntilIdle()
        val savedDayId = viewModel.uiState.value.days.single().id
        val savedSlotId = viewModel.uiState.value.days.single().exercises.single().id

        viewModel.removeDay(savedDayId)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.days.isEmpty())

        viewModel.undo()
        advanceUntilIdle()

        // The undo restores the deleted row's ids; the insert hands out new ones, and the state
        // must take those, or the next save inserts yet another copy.
        val restoredDayId = viewModel.uiState.value.days.single().id
        val restoredSlotId = viewModel.uiState.value.days.single().exercises.single().id
        assertEquals(setOf(restoredDayId), liveDayIds)
        assertEquals(setOf(restoredSlotId), liveSlotIds)
        assertTrue(restoredDayId > 0 && restoredDayId != savedDayId)
        assertEquals(savedDayId, payloads.last().single().first.id)
        assertEquals(savedSlotId, payloads.last().single().second.single().id)
    }

    @Test
    fun `undo after autosaving a new day keeps the ids the save handed out`() = runTest(testDispatcher) {
        val payloads = mutableListOf<List<Pair<WorkoutDayTemplate, List<ExerciseSlot>>>>()
        var nextDayId = 100L
        var nextSlotId = 200L
        coEvery { programRepository.saveFullProgram(any(), any()) } coAnswers {
            val days = secondArg<List<Pair<WorkoutDayTemplate, List<ExerciseSlot>>>>()
            payloads.add(days)
            42L to days.map { (day, slots) ->
                val dayId = day.id.takeIf { it > 0 } ?: nextDayId++
                dayId to slots.map { slot -> slot.id.takeIf { it > 0 } ?: nextSlotId++ }
            }
        }
        coEvery { exerciseRepository.getExercisesByIds(any()) } returns listOf(
            Exercise(id = 7L, name = "Bench Press"),
            Exercise(id = 8L, name = "Incline Press")
        )

        viewModel.onProgramNameChange("PPL")
        viewModel.addDay()
        val tempDayId = viewModel.uiState.value.days.single().id
        viewModel.onExercisesBatchSelected(tempDayId, listOf(7L))
        viewModel.onExercisesBatchSelected(tempDayId, listOf(8L))
        runCurrent()
        viewModel.onCellTapped(
            tempDayId,
            viewModel.uiState.value.days.single().exercises.last().id,
            SlotField.REPS
        )
        advanceUntilIdle()

        val savedDayId = viewModel.uiState.value.days.single().id
        assertEquals(100L, savedDayId)
        assertEquals(savedDayId, viewModel.uiState.value.expandedDayId)
        assertEquals(
            viewModel.uiState.value.days.single().exercises.last().id,
            viewModel.uiState.value.activeInput?.slotId
        )

        viewModel.undo()
        advanceUntilIdle()

        val day = viewModel.uiState.value.days.single()
        assertTrue("state must not keep a temporary day id", day.id > 0)
        assertTrue("state must not keep a temporary slot id", day.exercises.all { it.id > 0 })
        val restored = payloads.last().single()
        assertTrue("a temporary id would make the save insert a duplicate", restored.first.id > 0)
        assertTrue(restored.second.all { it.id > 0 })
    }

    @Test
    fun `undo while a save is in flight leaves no temporary ids behind`() = runTest(testDispatcher) {
        val entered = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        var nextDayId = 100L
        var nextSlotId = 200L
        var firstSave = true
        coEvery { programRepository.saveFullProgram(any(), any()) } coAnswers {
            if (firstSave) {
                firstSave = false
                entered.complete(Unit)
                release.await()
            }
            val days = secondArg<List<Pair<WorkoutDayTemplate, List<ExerciseSlot>>>>()
            42L to days.map { (day, slots) ->
                (day.id.takeIf { it > 0 } ?: nextDayId++) to slots.map { slot ->
                    slot.id.takeIf { it > 0 } ?: nextSlotId++
                }
            }
        }
        coEvery { exerciseRepository.getExercisesByIds(any()) } returns listOf(
            Exercise(id = 7L, name = "Bench Press"),
            Exercise(id = 8L, name = "Incline Press")
        )

        viewModel.onProgramNameChange("PPL")
        viewModel.addDay()
        val tempDayId = viewModel.uiState.value.days.single().id
        viewModel.onExercisesBatchSelected(tempDayId, listOf(7L))
        runCurrent()
        viewModel.onExercisesBatchSelected(tempDayId, listOf(8L))
        runCurrent()

        viewModel.saveProgramFinal()
        assertTrue("the save must be inside the repository before undo runs", entered.isCompleted)

        viewModel.undo()          // mutates the snapshot stack while the save holds the id maps
        release.complete(Unit)    // the save now applies its ids; undo's own autosave follows
        advanceUntilIdle()

        val restored = viewModel.uiState.value.days.single()
        assertEquals(100L, restored.id)
        assertEquals(listOf(200L), restored.exercises.map { it.id })

        viewModel.undo()          // an unremapped snapshot would bring a temporary day id back
        assertEquals(100L, viewModel.uiState.value.days.single().id)
    }

    @Test
    fun `a flush that reached the database lands even when the screen scope is cancelled`() = runTest(testDispatcher) {
        // The row write is wrapped in NonCancellable (performSave): a save already inside the
        // repository must land, or the last edit in the debounce window dies with the screen.
        val entered = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        var writesLanded = 0
        coEvery { programRepository.saveFullProgram(any(), any()) } coAnswers {
            entered.complete(Unit)
            release.await()
            writesLanded++
            val days = secondArg<List<Pair<WorkoutDayTemplate, List<ExerciseSlot>>>>()
            42L to days.map { 100L to emptyList<Long>() }
        }

        viewModel.onProgramNameChange("PPL")
        viewModel.addDay()
        viewModel.flushPendingSave()
        assertTrue("the flush must be inside the repository first", entered.isCompleted)

        viewModel.viewModelScope.cancel()
        release.complete(Unit)
        advanceUntilIdle()

        assertEquals("a cancelled scope must not abort the row write", 1, writesLanded)
        assertEquals(42L, viewModel.uiState.value.originalProgramId)
    }

    @Test
    fun `a pending delete confirmation follows the id the autosave hands out`() = runTest(testDispatcher) {
        coEvery { programRepository.saveFullProgram(any(), any()) } coAnswers {
            val days = secondArg<List<Pair<WorkoutDayTemplate, List<ExerciseSlot>>>>()
            42L to days.mapIndexed { index, _ -> (100L + index) to emptyList<Long>() }
        }

        viewModel.onProgramNameChange("PPL")
        viewModel.addDay()
        viewModel.requestDeleteDay(viewModel.uiState.value.days.single().id)
        advanceUntilIdle()

        val savedDayId = viewModel.uiState.value.days.single().id
        assertEquals(savedDayId, viewModel.deleteConfirmDayId.value)

        viewModel.confirmDeleteDay()

        assertTrue(viewModel.uiState.value.days.isEmpty())
    }

    @Test
    fun `a pending custom RPE question follows the ids the autosave hands out`() = runTest(testDispatcher) {
        coEvery { programRepository.saveFullProgram(any(), any()) } coAnswers {
            val days = secondArg<List<Pair<WorkoutDayTemplate, List<ExerciseSlot>>>>()
            42L to days.mapIndexed { dayIndex, (day, slots) ->
                (if (day.id > 0) day.id else 100L + dayIndex) to
                        slots.mapIndexed { slotIndex, slot ->
                            if (slot.id > 0) slot.id else 200L + slotIndex
                        }
            }
        }
        coEvery { exerciseRepository.getExercisesByIds(any()) } returns
                listOf(Exercise(id = 7L, name = "Bench Press"))

        viewModel.onProgramNameChange("PPL")
        viewModel.addDay()
        val tempDayId = viewModel.uiState.value.days.single().id
        viewModel.onExercisesBatchSelected(tempDayId, listOf(7L))
        viewModel.onCellTapped(
            tempDayId,
            viewModel.uiState.value.days.single().exercises.single().id,
            SlotField.RPE
        )
        advanceUntilIdle()

        val savedDayId = viewModel.uiState.value.days.single().id
        val savedSlotId = viewModel.uiState.value.days.single().exercises.single().id
        assertEquals(
            PendingRpeCustom(savedDayId, savedSlotId, opensInput = true),
            viewModel.pendingRpeCustom.value
        )

        viewModel.confirmRpeCustom()

        assertEquals(
            ProgressionPreset.CUSTOM,
            viewModel.uiState.value.days.single().exercises.single().progressionPreset
        )
        assertEquals(savedSlotId, viewModel.uiState.value.activeInput?.slotId)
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

    private fun viewModelWithBaselines(
        baselines: Map<MuscleGroup, Int>,
        trainingDays: Int = 4,
        restDaysPerRotation: Int = -1
    ): ProgramBuilderViewModel {
        every { targetRepository.getAllTargetsFlow() } returns flowOf(baselines)
        val vm = ProgramBuilderViewModel(
            json, programRepository, exerciseRepository, trainingProgramRepository,
            loggingRepository, targetRepository, userPrefsRepository, testDispatcher, timeSource
        )
        repeat(trainingDays) { vm.addDay() }
        vm.setRestDaysPerRotation(restDaysPerRotation)
        return vm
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

    // ── unnamed programs, presets in the picker, notes ──────────────

    @Test
    fun `an unnamed program with an exercise can be saved and is stored as Untitled program`() = runTest(testDispatcher) {
        val saved = mutableListOf<ProgramTemplate>()
        coEvery { programRepository.saveFullProgram(capture(saved), any()) } coAnswers {
            val days: List<Pair<*, *>> = secondArg()
            42L to days.map { 100L to listOf(200L) }
        }
        addBlockDefaultExercise()
        assertTrue(viewModel.uiState.value.canSave)

        viewModel.onSave()
        advanceUntilIdle()

        assertEquals(UNTITLED_PROGRAM_NAME, saved.last().name)
    }

    @Test
    fun `an unnamed program with only an empty day is still not saveable`() {
        viewModel.addDay()
        assertFalse(viewModel.uiState.value.canSave)
    }

    @Test
    fun `the picker offers four presets and only HIT and Double progression light up Custom`() {
        assertEquals(
            listOf(
                ProgressionPreset.BLOCK_DEFAULT, ProgressionPreset.STRAIGHT_SETS,
                ProgressionPreset.NONE, ProgressionPreset.CUSTOM
            ),
            PICKER_PRESETS
        )
        assertEquals(
            listOf(ProgressionPreset.HIT_STANDARD, ProgressionPreset.DOUBLE_PROGRESSION),
            CUSTOM_SHORTCUT_PRESETS
        )
        assertEquals(ProgressionPreset.STRAIGHT_SETS, ProgressionPreset.STRAIGHT_SETS.pickerChoice())
        assertEquals(ProgressionPreset.NONE, ProgressionPreset.NONE.pickerChoice())
        assertEquals(ProgressionPreset.CUSTOM, ProgressionPreset.HIT_STANDARD.pickerChoice())
        assertEquals(ProgressionPreset.CUSTOM, ProgressionPreset.DOUBLE_PROGRESSION.pickerChoice())
        assertEquals(6, ProgressionPreset.entries.size) // stored names stay untouched (#94.3)
    }

    @Test
    fun `advancing the week says so and offers undo`() = runTest(testDispatcher) {
        addBlockDefaultExercise()
        val events = mutableListOf<BuilderSnackbar>()
        backgroundScope.launch { viewModel.snackbarEvent.collect { events.add(it) } }

        viewModel.advancePeriodization()
        runCurrent()

        assertTrue(events.any { it.withUndo && it.message.startsWith("Advanced to") })
    }

    @Test
    fun `stepping the sets of a block slot warns that back-offs make it custom`() = runTest(testDispatcher) {
        val dayId = addBlockDefaultExercise()
        val slotId = viewModel.uiState.value.days.first().exercises.first().id
        val events = mutableListOf<BuilderSnackbar>()
        backgroundScope.launch { viewModel.snackbarEvent.collect { events.add(it) } }

        viewModel.updateSlotSets(dayId, slotId, 3, BlockType.ACCUMULATION, weekInBlock = 1)
        runCurrent()

        assertTrue(events.any { it.message.contains("makes this exercise Custom") })
    }

    // ── numpad next navigation ──────────────────────────────────────

    @Test
    fun `onNumpadNext advances SETS to REPS to WEIGHT to RPE within same slot`() {
        val dayId = addBlockDefaultExercise()
        val slotId = viewModel.uiState.value.days.first().exercises.first().id
        viewModel.applyPreset(dayId, slotId, ProgressionPreset.STRAIGHT_SETS)

        viewModel.onCellTapped(dayId, slotId, SlotField.SETS)
        assertEquals(SlotField.SETS, viewModel.uiState.value.activeInput?.field)

        // The card lists Sets, Reps, kg, RPE; Next follows the same order (R6:LOGIC-011a).
        val seen = (1..3).map {
            viewModel.onNumpadNext()
            viewModel.uiState.value.activeInput?.field
        }
        assertEquals(listOf(SlotField.REPS, SlotField.WEIGHT, SlotField.RPE), seen)
        assertEquals(slotId, viewModel.uiState.value.activeInput?.slotId)
    }

    // R7:UX-006: blokkens RPE er låst — Next springer den over i stedet for at spørge.
    @Test
    fun `onNumpadNext skips the block-synced RPE`() {
        coEvery { exerciseRepository.getExercisesByIds(any()) } returns listOf(
            Exercise(id = 7L, name = "Bench Press", primaryMuscles = listOf(MuscleGroup.CHEST)),
            Exercise(id = 8L, name = "Incline Press", primaryMuscles = listOf(MuscleGroup.CHEST))
        )
        viewModel.addDay()
        val dayId = viewModel.uiState.value.days.first().id
        viewModel.onExercisesBatchSelected(dayId, listOf(7L, 8L))
        val slots = viewModel.uiState.value.days.first().exercises

        viewModel.onCellTapped(dayId, slots[0].id, SlotField.WEIGHT)
        viewModel.onNumpadNext()

        assertNull("Next må ikke åbne RPE-spørgsmålet", viewModel.pendingRpeCustom.value)
        assertEquals(slots[1].id, viewModel.uiState.value.activeInput?.slotId)
        assertEquals(SlotField.REPS, viewModel.uiState.value.activeInput?.field)
        assertEquals(
            ProgressionPreset.BLOCK_DEFAULT,
            viewModel.uiState.value.days.first().exercises.first().progressionPreset
        )
    }

    @Test
    fun `HIT is a fixed scheme so its RPE cell opens without asking`() {
        val dayId = addBlockDefaultExercise()
        val slotId = viewModel.uiState.value.days.first().exercises.first().id
        viewModel.applyPreset(dayId, slotId, ProgressionPreset.HIT_STANDARD)

        viewModel.onCellTapped(dayId, slotId, SlotField.RPE)

        assertNull(viewModel.pendingRpeCustom.value)
        assertEquals(SlotField.RPE, viewModel.uiState.value.activeInput?.field)
        assertEquals(
            ProgressionPreset.HIT_STANDARD,
            viewModel.uiState.value.days.first().exercises.first().progressionPreset
        )
    }

    @Test
    fun `onNumpadNext into the next slot skips Sets when back-offs own it`() {
        coEvery { exerciseRepository.getExercisesByIds(any()) } returns listOf(
            Exercise(id = 7L, name = "Bench Press", primaryMuscles = listOf(MuscleGroup.CHEST)),
            Exercise(id = 8L, name = "Incline Press", primaryMuscles = listOf(MuscleGroup.CHEST)),
            Exercise(id = 9L, name = "Fly", primaryMuscles = listOf(MuscleGroup.CHEST))
        )
        viewModel.addDay()
        val dayId = viewModel.uiState.value.days.first().id
        viewModel.onExercisesBatchSelected(dayId, listOf(7L, 8L, 9L))
        val slots = viewModel.uiState.value.days.first().exercises
        viewModel.applyPreset(dayId, slots[0].id, ProgressionPreset.STRAIGHT_SETS)
        viewModel.applyPreset(dayId, slots[2].id, ProgressionPreset.STRAIGHT_SETS)

        viewModel.onCellTapped(dayId, slots[0].id, SlotField.RPE)
        viewModel.onNumpadNext()
        // Slot 1 is block-synced with back-offs: Sets is locked, so input starts on Reps.
        assertEquals(slots[1].id, viewModel.uiState.value.activeInput?.slotId)
        assertEquals(SlotField.REPS, viewModel.uiState.value.activeInput?.field)

        viewModel.onCellTapped(dayId, slots[1].id, SlotField.RPE)
        viewModel.confirmRpeCustom()
        viewModel.onNumpadNext()
        // Slot 2 is straight sets: Sets is editable and comes first.
        assertEquals(slots[2].id, viewModel.uiState.value.activeInput?.slotId)
        assertEquals(SlotField.SETS, viewModel.uiState.value.activeInput?.field)
    }

    @Test
    fun `onNumpadNext on RPE jumps to the first editable field of the next exercise`() {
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
        viewModel.confirmRpeCustom() // the synced slot asks before its RPE becomes custom
        assertEquals(SlotField.RPE, viewModel.uiState.value.activeInput?.field)
        assertEquals(firstSlotId, viewModel.uiState.value.activeInput?.slotId)

        viewModel.onNumpadNext()

        val active = viewModel.uiState.value.activeInput
        assertEquals(secondSlotId, active?.slotId)
        assertEquals(SlotField.REPS, active?.field) // Sets is locked by the block back-offs
        assertTrue(active?.isFirstKeystroke == true)
    }

    @Test
    fun `onNumpadNext on RPE on last exercise finishes input`() {
        addBlockDefaultExercise()
        val dayId = viewModel.uiState.value.days.first().id
        val slotId = viewModel.uiState.value.days.first().exercises.first().id

        viewModel.onCellTapped(dayId, slotId, SlotField.RPE)
        viewModel.confirmRpeCustom()
        assertEquals(SlotField.RPE, viewModel.uiState.value.activeInput?.field)
        viewModel.onNumpadNext()

        assertNull(viewModel.uiState.value.activeInput)
    }

    // ── leaving, loading and the library ───────────────────────────

    private fun stubProgram(id: Long, name: String, dayId: Long) {
        coEvery { programRepository.getProgramById(id) } returns ProgramTemplate(
            id = id, name = name, isDraft = false,
            blockType = BlockType.ACCUMULATION.name, weekInBlock = 1
        )
        coEvery { trainingProgramRepository.getDaysWithSlotsForProgram(id) } returns flowOf(
            listOf(
                ProgramDao.WorkoutDayWithSlots(
                    WorkoutDayTemplate(id = dayId, programId = id, name = "Day 1", orderIndex = 0),
                    listOf(
                        ExerciseSlot(
                            id = dayId + 1, workoutDayId = dayId, exerciseId = 3L, orderIndex = 0,
                            targetSets = 3, targetReps = 8, targetRpe = 8f,
                            progressionPreset = ProgressionPreset.BLOCK_DEFAULT.name
                        )
                    )
                )
            )
        )
        coEvery { exerciseRepository.getExercisesByIds(any()) } returns
                listOf(Exercise(id = 3L, name = "Squat"))
    }

    // K3:DATA-02
    @Test
    fun `leaving with an open numpad saves the typed value`() = runTest(testDispatcher) {
        val savedReps = mutableListOf<Int>()
        coEvery { programRepository.saveFullProgram(any(), any()) } coAnswers {
            val days = secondArg<List<Pair<WorkoutDayTemplate, List<ExerciseSlot>>>>()
            savedReps.add(days.first().second.first().targetReps)
            42L to days.mapIndexed { index, _ -> (100L + index) to emptyList<Long>() }
        }
        viewModel.onProgramNameChange("PPL")
        addBlockDefaultExercise()
        advanceUntilIdle()                       // the debounced save has settled: no job is left
        val dayId = viewModel.uiState.value.days.first().id
        val slotId = viewModel.uiState.value.days.first().exercises.first().id
        assertEquals(8, savedReps.last())

        viewModel.onCellTapped(dayId, slotId, SlotField.REPS)
        viewModel.onNumpadInput("5")             // typing never autosaves
        viewModel.flushPendingSave()
        advanceUntilIdle()

        assertNull("flushen skal lukke numpadden", viewModel.uiState.value.activeInput)
        assertEquals("det tastede antal skal nå databasen", 5, savedReps.last())
        assertFalse("flushen skal rydde den ventende ændring", viewModel.uiState.value.isDirty)
        assertTrue(
            "en annulleret autosave må ikke efterlade 'Saving…' i headeren",
            viewModel.uiState.value.lastSavedText.startsWith("Saved ")
        )

        // En flush midt i debounce-vinduet annullerer autosaven og skal selv skrive "Saved".
        viewModel.updateDayName(viewModel.uiState.value.days.first().id, "Push")
        assertEquals(SavingLabel, viewModel.uiState.value.lastSavedText)
        viewModel.flushPendingSave()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.lastSavedText.startsWith("Saved "))
    }

    // K3:DATA-03
    @Test
    fun `loading a program expands its first day so the bottom bar stays hidden`() =
        runTest(testDispatcher) {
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
                        WorkoutDayTemplate(id = 11L, programId = 7L, name = "Day 2", orderIndex = 1),
                        emptyList()
                    )
                )
            )

            viewModel.loadProgram(7L)
            advanceUntilIdle()

            assertEquals(10L, viewModel.uiState.value.expandedDayId)
        }

    // K3:DATA-04
    @Test
    fun `the day picked for the library follows the id the autosave hands out`() =
        runTest(testDispatcher) {
            coEvery { programRepository.saveFullProgram(any(), any()) } coAnswers {
                val days = secondArg<List<Pair<WorkoutDayTemplate, List<ExerciseSlot>>>>()
                42L to days.mapIndexed { index, _ -> (100L + index) to emptyList<Long>() }
            }
            coEvery { exerciseRepository.getExercisesByIds(any()) } returns
                    listOf(Exercise(id = 7L, name = "Bench Press"))

            viewModel.onProgramNameChange("PPL")
            viewModel.addDay()
            val tempDayId = viewModel.uiState.value.days.single().id
            viewModel.beginAddExercise(tempDayId)
            advanceUntilIdle()

            val savedDayId = viewModel.uiState.value.days.single().id
            assertEquals(
                "bibliotekets dag skal følge det gemte id",
                savedDayId,
                viewModel.pendingAddExerciseDayId.value
            )

            viewModel.onExercisesBatchSelected(savedDayId, listOf(7L))
            advanceUntilIdle()

            assertEquals(1, viewModel.uiState.value.days.single().exercises.size)
            assertNull("biblioteksvalget er brugt", viewModel.pendingAddExerciseDayId.value)
        }

    // K3:BUG-04
    @Test
    fun `a backspace makes the next digit continue the number`() = runTest(testDispatcher) {
        stubProgram(7L, "PPL", 10L)
        coEvery { trainingProgramRepository.getDaysWithSlotsForProgram(7L) } returns flowOf(
            listOf(
                ProgramDao.WorkoutDayWithSlots(
                    WorkoutDayTemplate(id = 10L, programId = 7L, name = "Day 1", orderIndex = 0),
                    listOf(
                        ExerciseSlot(
                            id = 11L, workoutDayId = 10L, exerciseId = 3L, orderIndex = 0,
                            targetSets = 3, targetReps = 12, targetRpe = 8f,
                            progressionPreset = ProgressionPreset.STRAIGHT_SETS.name
                        )
                    )
                )
            )
        )
        viewModel.loadProgram(7L)
        advanceUntilIdle()
        viewModel.onCellTapped(10L, 11L, SlotField.REPS)

        viewModel.onNumpadBackspace()            // "12" -> "1"
        viewModel.onNumpadInput("5")             // må ikke erstatte "1"

        assertEquals("15", viewModel.uiState.value.days.single().exercises.single().reps)
    }

    // K3:BUG-04
    @Test
    fun `a backspace does not start an autosave of its own`() = runTest(testDispatcher) {
        val saves = mutableListOf<Int>()
        coEvery { programRepository.saveFullProgram(any(), any()) } coAnswers {
            saves.add(1)
            42L to listOf(100L to emptyList<Long>())
        }
        viewModel.onProgramNameChange("PPL")
        addBlockDefaultExercise()
        advanceUntilIdle()
        saves.clear()
        val dayId = viewModel.uiState.value.days.first().id
        val slotId = viewModel.uiState.value.days.first().exercises.first().id

        viewModel.onCellTapped(dayId, slotId, SlotField.REPS)
        viewModel.onNumpadBackspace()
        advanceUntilIdle()

        assertEquals("et slettet tegn må vente til Done eller exit", 0, saves.size)
    }

    // K3:BUG-04
    @Test
    fun `an emptied field is normalised to the same number the save writes`() =
        runTest(testDispatcher) {
            val savedSets = mutableListOf<Int>()
            coEvery { programRepository.saveFullProgram(any(), any()) } coAnswers {
                val days = secondArg<List<Pair<WorkoutDayTemplate, List<ExerciseSlot>>>>()
                savedSets.add(days.first().second.first().targetSets)
                42L to days.mapIndexed { index, _ -> (100L + index) to emptyList<Long>() }
            }
            viewModel.onProgramNameChange("PPL")
            val dayId = addBlockDefaultExercise()
            val slotId = viewModel.uiState.value.days.first().exercises.first().id
            viewModel.applyPreset(dayId, slotId, ProgressionPreset.STRAIGHT_SETS)
            advanceUntilIdle()

            val savedDayId = viewModel.uiState.value.days.first().id
            viewModel.onCellTapped(savedDayId, slotId, SlotField.SETS)
            repeat(setsOfFirstSlot().length) { viewModel.onNumpadBackspace() }
            assertEquals("", setsOfFirstSlot())
            viewModel.onNumpadDone()
            advanceUntilIdle()

            assertEquals("tomt felt skal vise det tal, der gemmes", "1", setsOfFirstSlot())
            assertEquals(1, savedSets.last())
            assertEquals(
                "cockpittet skal læse samme tal som gemningen",
                1,
                viewModel.programInputs.first().slots.first().declaredSets
            )

            viewModel.onCellTapped(savedDayId, slotId, SlotField.WEIGHT)
            viewModel.onNumpadDone()
            assertEquals(
                "en tom vægt er et gyldigt 'ikke sat'",
                "",
                viewModel.uiState.value.days.first().exercises.first().weight
            )
        }

    // K3:BUG-04
    @Test
    fun `an emptied reps and rpe field lands on the slot defaults, not on zero`() =
        runTest(testDispatcher) {
            val dayId = addBlockDefaultExercise()
            val slotId = viewModel.uiState.value.days.first().exercises.first().id
            viewModel.applyPreset(dayId, slotId, ProgressionPreset.STRAIGHT_SETS)

            viewModel.onCellTapped(dayId, slotId, SlotField.REPS)
            repeat(repsOfFirstSlot().length) { viewModel.onNumpadBackspace() }
            viewModel.onNumpadDone()

            viewModel.onCellTapped(dayId, slotId, SlotField.RPE)
            repeat(rpeOfFirstSlot().length) { viewModel.onNumpadBackspace() }
            viewModel.onNumpadDone()

            assertEquals("samme reps som et nyt slot", "8", repsOfFirstSlot())
            assertEquals(
                "RPE 0 ligger under hard-set-tærsklen og ville tælle nul sæt i cockpittet",
                "9.0",
                rpeOfFirstSlot()
            )
        }

    // K3:BUG-04
    @Test
    fun `a field emptied by Next is normalised before the numpad moves to the next exercise`() =
        runTest(testDispatcher) {
            coEvery { exerciseRepository.getExercisesByIds(any()) } returns listOf(
                Exercise(id = 7L, name = "Bench Press"),
                Exercise(id = 8L, name = "Incline Press")
            )
            viewModel.addDay()
            val dayId = viewModel.uiState.value.days.first().id
            viewModel.onExercisesBatchSelected(dayId, listOf(7L, 8L))
            val slots = viewModel.uiState.value.days.first().exercises

            viewModel.onCellTapped(dayId, slots[0].id, SlotField.REPS)
            repeat(repsOfFirstSlot().length) { viewModel.onNumpadBackspace() }
            viewModel.onNumpadNext()                     // til kg
            viewModel.onNumpadNext()                     // RPE er låst, så videre til næste øvelse

            assertEquals(SlotField.REPS, viewModel.uiState.value.activeInput?.field)
            assertEquals(slots[1].id, viewModel.uiState.value.activeInput?.slotId)
            assertEquals("en tom reps må ikke gemmes som tom", "8", repsOfFirstSlot())
        }

    // K3:BUG-05
    @Test
    fun `the cockpit stepper reads the inspected week, not the builder's active one`() {
        viewModel.updatePeriodization(BlockType.ACCUMULATION, "RPE-based", weekInBlock = 1)
        val dayId = addBlockDefaultExercise()
        val slotId = viewModel.uiState.value.days.first().exercises.first().id

        // Cockpittet står på Intensification uge 3: ingen back-offs.
        viewModel.updateSlotSets(dayId, slotId, 4, BlockType.INTENSIFICATION, weekInBlock = 3)

        assertEquals("4", setsOfFirstSlot())
        assertEquals(
            ProgressionPreset.BLOCK_DEFAULT,
            viewModel.uiState.value.days.first().exercises.first().progressionPreset
        )
    }

    // K3:BUG-05
    @Test
    fun `a back-off slot detaches with the inspected week's count`() {
        viewModel.updatePeriodization(BlockType.INTENSIFICATION, "RPE-based", weekInBlock = 3)
        val dayId = addBlockDefaultExercise()
        val slotId = viewModel.uiState.value.days.first().exercises.first().id

        // Cockpittet står på Accumulation uge 3: tre back-offs.
        viewModel.updateSlotSets(dayId, slotId, 4, BlockType.ACCUMULATION, weekInBlock = 3)

        val strategy = json.decodeFromString<ProgressionStrategy>(
            viewModel.uiState.value.days.first().exercises.first().progressionStrategyJson!!
        ) as ProgressionStrategy.RpeAuto
        assertEquals(
            ProgressionPreset.CUSTOM,
            viewModel.uiState.value.days.first().exercises.first().progressionPreset
        )
        assertEquals(3, strategy.backoffSetCount)
        assertEquals("the top set stays one", "1", setsOfFirstSlot())
    }

    // K3:STATE-06
    @Test
    fun `loading another program cancels the pending write and clears the previous state`() =
        runTest(testDispatcher) {
            val saves = mutableListOf<Long>()
            coEvery { programRepository.saveFullProgram(any(), any()) } coAnswers {
                saves.add(firstArg<ProgramTemplate>().id)
                7L to listOf(10L to emptyList<Long>())
            }
            stubProgram(7L, "PPL", 10L)
            stubProgram(8L, "Upper/Lower", 20L)

            viewModel.loadProgram(7L)
            advanceUntilIdle()
            viewModel.updateDayName(10L, "Push")     // starter den ventende autosave
            viewModel.requestDeleteDay(10L)

            viewModel.loadProgram(8L)
            advanceUntilIdle()

            assertEquals("den ventende skrivning må ikke overleve loadet", 0, saves.size)
            assertFalse("undo hører til den forrige draft", viewModel.canUndo.value)
            assertNull(viewModel.deleteConfirmDayId.value)
            assertNull(viewModel.pendingRpeCustom.value)
            assertNull(viewModel.uiState.value.activeInput)
            assertEquals("Upper/Lower", viewModel.uiState.value.programName)
        }

    // K3:STATE-06
    @Test
    fun `a cancelled load is not reported as finished`() = runTest(testDispatcher) {
        coEvery { programRepository.getProgramById(8L) } coAnswers {
            throw CancellationException("screen left")
        }

        viewModel.loadProgram(8L)
        advanceUntilIdle()

        assertTrue(
            "en afbrudt indlæsning må ikke køre fejl-grenen og melde færdig",
            viewModel.uiState.value.isLoading
        )
    }

    @Test
    fun `flushPendingSaveSuspend awaits saveMutex and completes even if caller job is cancelled`() =
        runTest(testDispatcher) {
            val firstSaveEntered = CompletableDeferred<Unit>()
            val firstSaveRelease = CompletableDeferred<Unit>()
            val savedNames = mutableListOf<String>()
            coEvery { programRepository.saveFullProgram(any(), any()) } coAnswers {
                val program: ProgramTemplate = firstArg()
                savedNames += program.name
                if (savedNames.size == 1) {
                    firstSaveEntered.complete(Unit)
                    firstSaveRelease.await()
                }
                val days: List<Pair<WorkoutDayTemplate, List<ExerciseSlot>>> = secondArg()
                42L to days.mapIndexed { di, (_, slots) ->
                    (100L + di) to slots.indices.map { si -> 200L + si }
                }
            }

            viewModel.onProgramNameChange("First")
            viewModel.addDay()
            viewModel.flushPendingSave()
            firstSaveEntered.await()

            viewModel.onProgramNameChange("Second")
            val exitJob = launch { viewModel.flushPendingSaveSuspend() }
            runCurrent()
            exitJob.cancel()

            firstSaveRelease.complete(Unit)
            advanceUntilIdle()

            assertEquals(listOf("First", "Second"), savedNames)
            assertFalse(viewModel.uiState.value.isDirty)
        }

    @Test
    fun `flushPendingSave falls back to detached scope when viewModelScope is already cancelled`() =
        runTest(testDispatcher) {
            val savedNames = mutableListOf<String>()
            coEvery { programRepository.saveFullProgram(any(), any()) } coAnswers {
                val program: ProgramTemplate = firstArg()
                savedNames += program.name
                val days: List<Pair<WorkoutDayTemplate, List<ExerciseSlot>>> = secondArg()
                42L to days.mapIndexed { di, (_, slots) ->
                    (100L + di) to slots.indices.map { si -> 200L + si }
                }
            }

            viewModel.onProgramNameChange("AfterCancel")
            viewModel.addDay()
            viewModel.viewModelScope.cancel()
            viewModel.flushPendingSave()
            advanceUntilIdle()

            assertEquals(listOf("AfterCancel"), savedNames)
        }

    @Test
    fun `updateExerciseSlot syncs strategy JSON for all presets and preserves block RPE on BLOCK_DEFAULT`() =
        runTest(testDispatcher) {
            coEvery { exerciseRepository.getExercisesByIds(any()) } returns listOf(
                Exercise(id = 1L, name = "Bench Press", preferredIncrementKg = 2.5f)
            )
            viewModel.addDay()
            val dayId = viewModel.uiState.value.days.single().id
            viewModel.onExercisesBatchSelected(dayId, listOf(1L))
            advanceUntilIdle()
            val slotId = viewModel.uiState.value.days.single().exercises.single().id

            // BLOCK_DEFAULT: reps updates, block baseRpe (7.0) stays intact
            viewModel.updateExerciseSlot(dayId, slotId, autoSave = false) {
                it.copy(reps = "12", rpe = "9.5")
            }
            val blockStrategy = ProgressionStrategyParser.parseOrNull(
                viewModel.uiState.value.days.single().exercises.single().progressionStrategyJson,
                json
            ) as ProgressionStrategy.RpeAuto
            assertEquals(12, blockStrategy.targetReps)
            assertEquals(BlockType.ACCUMULATION.weekConfig(1).baseRpe, blockStrategy.targetRpe, 0.001f)

            // STRAIGHT_SETS: syncs reps and rpe
            viewModel.applyPreset(dayId, slotId, ProgressionPreset.STRAIGHT_SETS)
            viewModel.updateExerciseSlot(dayId, slotId, autoSave = false) {
                it.copy(reps = "10", rpe = "8.5")
            }
            val straight = ProgressionStrategyParser.parseOrNull(
                viewModel.uiState.value.days.single().exercises.single().progressionStrategyJson,
                json
            ) as ProgressionStrategy.RpeAuto
            assertEquals(10, straight.targetReps)
            assertEquals(8.5f, straight.targetRpe, 0.001f)

            // DOUBLE_PROGRESSION: clamps maxReps >= minReps
            viewModel.setDoubleProgressionRange(dayId, slotId, 8, 12)
            viewModel.updateExerciseSlot(dayId, slotId, autoSave = false) {
                it.copy(reps = "14", rpe = "8.0")
            }
            val dp = ProgressionStrategyParser.parseOrNull(
                viewModel.uiState.value.days.single().exercises.single().progressionStrategyJson,
                json
            ) as ProgressionStrategy.DoubleProgression
            assertEquals(14, dp.minReps)
            assertEquals(14, dp.maxReps)
            assertEquals(8.0f, dp.targetRpe, 0.001f)

            // HIT_STANDARD: uses slot targetRpe instead of hardcoding 9.0
            viewModel.applyPreset(dayId, slotId, ProgressionPreset.HIT_STANDARD)
            viewModel.updateExerciseSlot(dayId, slotId, autoSave = false) {
                it.copy(reps = "6", rpe = "8.5")
            }
            val hit = ProgressionStrategyParser.parseOrNull(
                viewModel.uiState.value.days.single().exercises.single().progressionStrategyJson,
                json
            ) as ProgressionStrategy.RpeAuto
            assertEquals(6, hit.targetReps)
            assertEquals(8.5f, hit.targetRpe, 0.001f)
        }

    @Test
    fun `onExercisesBatchSelected resolves remapped dayId when autosave completes during lookup`() =
        runTest(testDispatcher) {
            val lookupGate = CompletableDeferred<Unit>()
            coEvery { exerciseRepository.getExercisesByIds(any()) } coAnswers {
                lookupGate.await()
                listOf(Exercise(id = 9L, name = "Squat", preferredIncrementKg = 2.5f))
            }
            coEvery { programRepository.saveFullProgram(any(), any()) } coAnswers {
                val days: List<Pair<WorkoutDayTemplate, List<ExerciseSlot>>> = secondArg()
                42L to days.mapIndexed { di, (_, slots) ->
                    (55L + di) to slots.indices.map { si -> 300L + si }
                }
            }

            viewModel.onProgramNameChange("PPL")
            viewModel.addDay()
            val tempDayId = viewModel.uiState.value.days.single().id
            viewModel.beginAddExercise(tempDayId)
            viewModel.onExercisesBatchSelected(tempDayId, listOf(9L))

            // Autosave remaps tempDayId -> 55L while exercise lookup is suspended
            viewModel.flushPendingSave()
            runCurrent()
            assertEquals(55L, viewModel.uiState.value.days.single().id)

            lookupGate.complete(Unit)
            advanceUntilIdle()

            assertEquals(1, viewModel.uiState.value.days.single().exercises.size)
            assertEquals("Squat", viewModel.uiState.value.days.single().exercises.single().exerciseName)
        }

    @Test
    fun `invalid first keystroke does not dirty state or clear isFirstKeystroke`() =
        runTest(testDispatcher) {
            coEvery { exerciseRepository.getExercisesByIds(any()) } returns listOf(
                Exercise(id = 1L, name = "Squat")
            )
            viewModel.addDay()
            val dayId = viewModel.uiState.value.days.single().id
            viewModel.onExercisesBatchSelected(dayId, listOf(1L))
            advanceUntilIdle()
            val slotId = viewModel.uiState.value.days.single().exercises.single().id
            viewModel.applyPreset(dayId, slotId, ProgressionPreset.STRAIGHT_SETS)

            viewModel.onCellTapped(dayId, slotId, SlotField.SETS)
            val beforeVersionDirty = viewModel.uiState.value.days.single().exercises.single().sets
            viewModel.onNumpadInput("0")

            assertEquals(beforeVersionDirty, viewModel.uiState.value.days.single().exercises.single().sets)
            assertTrue(viewModel.uiState.value.activeInput!!.isFirstKeystroke)

            viewModel.onNumpadInput("4")
            assertEquals("4", viewModel.uiState.value.days.single().exercises.single().sets)
            assertFalse(viewModel.uiState.value.activeInput!!.isFirstKeystroke)
        }

    @Test
    fun `openVolumeCockpit and toggleDayExpanded commit active numpad input`() =
        runTest(testDispatcher) {
            coEvery { exerciseRepository.getExercisesByIds(any()) } returns listOf(
                Exercise(id = 1L, name = "Bench")
            )
            viewModel.addDay()
            val dayId = viewModel.uiState.value.days.single().id
            viewModel.onExercisesBatchSelected(dayId, listOf(1L))
            advanceUntilIdle()
            val slotId = viewModel.uiState.value.days.single().exercises.single().id

            viewModel.onCellTapped(dayId, slotId, SlotField.REPS)
            viewModel.onNumpadBackspace()
            viewModel.openVolumeCockpit()

            assertNull(viewModel.uiState.value.activeInput)
            assertEquals("8", viewModel.uiState.value.days.single().exercises.single().reps)

            viewModel.closeVolumeCockpit()
            viewModel.onCellTapped(dayId, slotId, SlotField.REPS)
            viewModel.onNumpadBackspace()
            viewModel.toggleDayExpanded(dayId)

            assertNull(viewModel.uiState.value.activeInput)
            assertEquals("8", viewModel.uiState.value.days.single().exercises.single().reps)
        }

    @Test
    fun `withBackoffCount updates sets to totalSets when backoffs reach zero and 1 otherwise`() {
        val config = BlockType.ACCUMULATION.weekConfig(1)
        val slot = ExerciseSlotDraft(
            exerciseId = 1L,
            sets = "1",
            reps = "8",
            rpe = "8.0",
            progressionPreset = ProgressionPreset.CUSTOM,
            progressionStrategyJson = json.encodeToString(
                ProgressionStrategy.serializer(),
                ProgressionStrategy.RpeAuto(
                    targetReps = 8,
                    targetRpe = 8.0f,
                    backoffPercentage = 0.85f,
                    backoffSetCount = 2
                )
            )
        )
        val withTwoBackoffs = slot.withBackoffCount(json, totalSets = 3, config = config)
        assertEquals("1", withTwoBackoffs.sets)

        val noBackoffs = slot.withBackoffCount(json, totalSets = 1, config = config)
        assertEquals("1", noBackoffs.sets)
        val parsed = ProgressionStrategyParser.parseOrNull(noBackoffs.progressionStrategyJson, json)
            as ProgressionStrategy.RpeAuto
        assertEquals(0, parsed.backoffSetCount)
    }

    @Test
    fun `resetForNewProgram preserves baselines, targets, and hiddenMuscleGroups`() =
        runTest(testDispatcher) {
            every { targetRepository.getAllTargetsFlow() } returns flowOf(
                mapOf(MuscleGroup.CHEST to 14)
            )
            every { userPrefsRepository.userPreferencesFlow } returns flowOf(
                UserPreferences(
                    startDate = null,
                    nextWorkoutIndex = 0,
                    hasSeenAiDisclaimer = false,
                    hiddenMuscleGroups = setOf(MuscleGroup.CALVES)
                )
            )
            val vm = ProgramBuilderViewModel(
                json, programRepository, exerciseRepository, trainingProgramRepository,
                loggingRepository, targetRepository, userPrefsRepository, testDispatcher, timeSource
            )
            advanceUntilIdle()

            vm.resetForNewProgram()

            assertEquals(mapOf(MuscleGroup.CHEST to 14), vm.uiState.value.muscleGroupTargetBaselines)
            assertTrue(vm.uiState.value.muscleGroupTargets.isNotEmpty())
            assertEquals(setOf(MuscleGroup.CALVES), vm.uiState.value.hiddenMuscleGroups)
        }

    @Test
    fun `loadProgram clears isLoading when repository returns null`() = runTest(testDispatcher) {
        coEvery { programRepository.getProgramById(99L) } returns null

        viewModel.loadProgram(99L)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `saving a manually edited weight clears previousTargetWeight and updates loadedTargetWeight`() =
        runTest(testDispatcher) {
            val program = ProgramTemplate(id = 7L, name = "Upper", isDraft = false, isActive = false)
            val day = WorkoutDayTemplate(id = 10L, programId = 7L, name = "Day 1", orderIndex = 0)
            val slot = ExerciseSlot(
                id = 5L,
                workoutDayId = 10L,
                exerciseId = 3L,
                orderIndex = 0,
                targetWeight = 82.5,
                previousTargetWeight = 80.0,
                progressionPreset = ProgressionPreset.NONE.name
            )
            coEvery { programRepository.getProgramById(7L) } returns program
            every { trainingProgramRepository.getDaysWithSlotsForProgram(7L) } returns flowOf(
                listOf(ProgramDao.WorkoutDayWithSlots(day, listOf(slot)))
            )
            coEvery { exerciseRepository.getExercisesByIds(setOf(3L)) } returns listOf(
                Exercise(id = 3L, name = "Bench")
            )
            coEvery { programRepository.saveFullProgram(any(), any()) } returns (7L to listOf(10L to listOf(5L)))

            viewModel.loadProgram(7L)
            advanceUntilIdle()

            // Editing to "82.50" (numerically equal) preserves previousTargetWeight
            viewModel.updateExerciseSlot(10L, 5L, autoSave = false) { it.copy(weight = "82.50") }
            viewModel.saveProgramFinal()
            advanceUntilIdle()
            assertEquals(80.0, viewModel.uiState.value.days.single().exercises.single().previousTargetWeight!!, 0.0)

            // Editing to "85" and saving clears previousTargetWeight and advances loadedTargetWeight
            viewModel.updateExerciseSlot(10L, 5L, autoSave = false) { it.copy(weight = "85") }
            viewModel.saveProgramFinal()
            advanceUntilIdle()
            val updated = viewModel.uiState.value.days.single().exercises.single()
            assertNull(updated.previousTargetWeight)
            assertEquals(85.0, updated.loadedTargetWeight!!, 0.0)
        }

    @Test
    fun `duplicateDay clones day name as Copy with fresh slots and supports undo`() =
        runTest(testDispatcher) {
            viewModel.addDay()
            val dayId = viewModel.uiState.value.days.single().id
            viewModel.updateDayName(dayId, "Push A")
            coEvery { exerciseRepository.getExercisesByIds(setOf(1L)) } returns listOf(
                Exercise(id = 1L, name = "Bench Press", preferredIncrementKg = 2.5f)
            )
            viewModel.onExercisesBatchSelected(dayId, listOf(1L))
            val origSlotId = viewModel.uiState.value.days.single().exercises.single().id

            viewModel.duplicateDay(dayId)

            val days = viewModel.uiState.value.days
            assertEquals(listOf("Push A", "Push A (Copy)"), days.map { it.name })
            val copy = days[1]
            assertEquals(copy.id, viewModel.uiState.value.expandedDayId)
            assertEquals(1, copy.exercises.size)
            assertEquals("Bench Press", copy.exercises.single().exerciseName)
            assertTrue(copy.exercises.single().id != origSlotId)

            viewModel.undo()
            assertEquals(listOf("Push A"), viewModel.uiState.value.days.map { it.name })
        }

    @Test
    fun `duplicateDay enforces MAX_DAYS_PER_ROTATION`() = runTest(testDispatcher) {
        repeat(MAX_DAYS_PER_ROTATION) { viewModel.addDay() }
        val firstDayId = viewModel.uiState.value.days.first().id

        viewModel.duplicateDay(firstDayId)

        assertEquals(MAX_DAYS_PER_ROTATION, viewModel.uiState.value.days.size)
    }

    @Test
    fun `onExerciseReplaced swaps exercise metadata while preserving sets reps and preset`() =
        runTest(testDispatcher) {
            viewModel.addDay()
            val dayId = viewModel.uiState.value.days.single().id
            coEvery { exerciseRepository.getExercisesByIds(setOf(1L)) } returns listOf(
                Exercise(id = 1L, name = "Bench Press", preferredIncrementKg = 2.5f)
            )
            coEvery { exerciseRepository.getExercisesByIds(setOf(2L)) } returns listOf(
                Exercise(
                    id = 2L,
                    name = "Incline Dumbbell Press",
                    preferredIncrementKg = 2.0f,
                    primaryMuscles = listOf(MuscleGroup.CHEST)
                )
            )
            viewModel.onExercisesBatchSelected(dayId, listOf(1L))
            val slotId = viewModel.uiState.value.days.single().exercises.single().id
            viewModel.applyPreset(dayId, slotId, ProgressionPreset.STRAIGHT_SETS)
            viewModel.updateExerciseSlot(dayId, slotId, autoSave = false) {
                it.copy(sets = "4", reps = "10", weight = "80", previousTargetWeight = 77.5)
            }

            viewModel.beginReplaceExercise(dayId, slotId)
            viewModel.onExerciseReplaced(dayId, slotId, 2L)

            val replaced = viewModel.uiState.value.days.single().exercises.single()
            assertEquals(2L, replaced.exerciseId)
            assertEquals("Incline Dumbbell Press", replaced.exerciseName)
            assertEquals(2.0f, replaced.preferredIncrementKg, 0.001f)
            assertEquals("4", replaced.sets)
            assertEquals("10", replaced.reps)
            assertEquals("80", replaced.weight)
            assertEquals(ProgressionPreset.STRAIGHT_SETS, replaced.progressionPreset)
            assertNull(replaced.previousTargetWeight)
        }

    @Test
    fun `setWeightIncrement updates slot increment and syncs strategy JSON`() =
        runTest(testDispatcher) {
            viewModel.addDay()
            val dayId = viewModel.uiState.value.days.single().id
            coEvery { exerciseRepository.getExercisesByIds(setOf(1L)) } returns listOf(
                Exercise(id = 1L, name = "Lateral Raise", preferredIncrementKg = 2.5f)
            )
            viewModel.onExercisesBatchSelected(dayId, listOf(1L))
            val slotId = viewModel.uiState.value.days.single().exercises.single().id
            viewModel.applyPreset(dayId, slotId, ProgressionPreset.DOUBLE_PROGRESSION)

            viewModel.setWeightIncrement(dayId, slotId, 1.25f)

            val updated = viewModel.uiState.value.days.single().exercises.single()
            assertEquals(1.25f, updated.preferredIncrementKg, 0.001f)
            val parsed = ProgressionStrategyParser.parseOrNull(updated.progressionStrategyJson, json)
                as ProgressionStrategy.DoubleProgression
            assertEquals(1.25f, parsed.smallestIncrementKg, 0.001f)
        }

    @Test
    fun `setExerciseRestSeconds writes through to UserPreferencesRepository`() =
        runTest(testDispatcher) {
            coEvery { userPrefsRepository.setExerciseRestSeconds(any(), any()) } returns Unit

            viewModel.setExerciseRestSeconds(12L, 150)
            advanceUntilIdle()

            coVerify(exactly = 1) { userPrefsRepository.setExerciseRestSeconds(12L, 150) }
        }

    @Test
    fun `applyStarterSplit populates days and BLOCK_DEFAULT slots with block baseRpe`() =
        runTest(testDispatcher) {
            every { exerciseRepository.allExercises } returns flowOf(ExerciseSeedData.allTemplates)
            viewModel.updatePeriodization(BlockType.INTENSIFICATION, "RPE-based", weekInBlock = 2)

            viewModel.applyStarterSplit(StarterSplitId.UPPER_LOWER_4D)
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertEquals("Upper / Lower 4d", state.programName)
            assertEquals(listOf("Upper A", "Lower A", "Upper B", "Lower B"), state.days.map { it.name })
            assertEquals(state.days.first().id, state.expandedDayId)
            assertTrue(state.canSave)
            assertTrue(state.isDirty)
            assertTrue(viewModel.canUndo.value)

            val expectedRpe = BlockType.INTENSIFICATION.weekConfig(2).baseRpe
            state.days.flatMap { it.exercises }.forEach { slot ->
                assertEquals(ProgressionPreset.BLOCK_DEFAULT, slot.progressionPreset)
                assertEquals("8.5", slot.rpe)
                val parsed = ProgressionStrategyParser.parseOrNull(slot.progressionStrategyJson, json)
                    as ProgressionStrategy.RpeAuto
                assertEquals(expectedRpe, parsed.targetRpe, 0.001f)
            }
        }

    @Test
    fun `applyStarterSplit preserves custom programName and can be undone back to empty`() =
        runTest(testDispatcher) {
            every { exerciseRepository.allExercises } returns flowOf(ExerciseSeedData.allTemplates)
            viewModel.onProgramNameChange("My Custom Split")

            viewModel.applyStarterSplit(StarterSplitId.FULL_BODY_3D)
            advanceUntilIdle()

            assertEquals("My Custom Split", viewModel.uiState.value.programName)
            assertEquals(3, viewModel.uiState.value.days.size)

            viewModel.undo()

            assertEquals("My Custom Split", viewModel.uiState.value.programName)
            assertTrue(viewModel.uiState.value.days.isEmpty())
        }

    @Test
    fun `applyStarterSplit is ignored when days already exist`() = runTest(testDispatcher) {
        every { exerciseRepository.allExercises } returns flowOf(ExerciseSeedData.allTemplates)
        viewModel.addDay()

        viewModel.applyStarterSplit(StarterSplitId.PPL_6D)
        advanceUntilIdle()

        assertEquals(listOf("Day 1"), viewModel.uiState.value.days.map { it.name })
    }

    @Test
    fun `applyStarterSplit skips deleted exercises without failing`() = runTest(testDispatcher) {
        every { exerciseRepository.allExercises } returns flowOf(listOf(ExerciseSeedData.barbellSquat))

        viewModel.applyStarterSplit(StarterSplitId.FULL_BODY_3D)
        advanceUntilIdle()

        val days = viewModel.uiState.value.days
        assertEquals(3, days.size)
        assertEquals(listOf("Barbell Back Squat"), days[0].exercises.map { it.exerciseName })
        assertTrue(days[1].exercises.isEmpty())
        assertTrue(days[2].exercises.isEmpty())
    }

    private fun setupMultiPresetProgramInPeak(dropPct: Int): ProgramBuilderViewModel {
        every { userPrefsRepository.userPreferencesFlow } returns flowOf(
            UserPreferences(
                startDate = null,
                nextWorkoutIndex = 0,
                hasSeenAiDisclaimer = false,
                postPeakStraightSetsDropPct = dropPct
            )
        )
        val vm = ProgramBuilderViewModel(
            json, programRepository, exerciseRepository, trainingProgramRepository,
            loggingRepository, targetRepository, userPrefsRepository, testDispatcher, timeSource
        )
        coEvery { exerciseRepository.getExercisesByIds(any()) } returns listOf(
            Exercise(id = 1L, name = "Bench Press", primaryMuscles = listOf(MuscleGroup.CHEST), preferredIncrementKg = 2.5f),
            Exercise(id = 2L, name = "Lateral Raise", primaryMuscles = listOf(MuscleGroup.SHOULDERS), preferredIncrementKg = 2.5f),
            Exercise(id = 3L, name = "Leg Press", primaryMuscles = listOf(MuscleGroup.QUADS), preferredIncrementKg = 2.5f),
            Exercise(id = 4L, name = "Squat", primaryMuscles = listOf(MuscleGroup.QUADS), preferredIncrementKg = 2.5f),
            Exercise(id = 5L, name = "Row", primaryMuscles = listOf(MuscleGroup.BACK), preferredIncrementKg = 2.5f),
            Exercise(id = 6L, name = "Curl", primaryMuscles = listOf(MuscleGroup.BICEPS), preferredIncrementKg = 2.5f),
            Exercise(id = 7L, name = "RDL", primaryMuscles = listOf(MuscleGroup.HAMSTRINGS), preferredIncrementKg = 2.5f),
            Exercise(id = 8L, name = "Face Pull", primaryMuscles = listOf(MuscleGroup.SHOULDERS), preferredIncrementKg = 2.5f)
        )
        vm.updatePeriodization(BlockType.PEAK, "RPE-based", weekInBlock = 2)
        vm.addDay()
        val dayId = vm.uiState.value.days.first().id
        vm.onExercisesBatchSelected(dayId, listOf(1L, 2L, 3L, 4L, 5L, 6L, 7L, 8L))
        val slots = vm.uiState.value.days.first().exercises
        vm.applyPreset(dayId, slots[0].id, ProgressionPreset.STRAIGHT_SETS)
        vm.applyPreset(dayId, slots[1].id, ProgressionPreset.STRAIGHT_SETS) // stays empty weight
        vm.applyPreset(dayId, slots[2].id, ProgressionPreset.HIT_STANDARD)
        vm.applyPreset(dayId, slots[3].id, ProgressionPreset.DOUBLE_PROGRESSION)
        vm.applyPreset(dayId, slots[4].id, ProgressionPreset.BLOCK_DEFAULT)
        vm.applyPreset(dayId, slots[5].id, ProgressionPreset.NONE)
        vm.applyPreset(dayId, slots[6].id, ProgressionPreset.CUSTOM)
        vm.applyPreset(dayId, slots[7].id, ProgressionPreset.STRAIGHT_SETS) // "0" weight

        vm.updateExerciseSlot(dayId, slots[0].id) { it.copy(weight = "102.5") }
        vm.updateExerciseSlot(dayId, slots[2].id) { it.copy(weight = "200") }
        vm.updateExerciseSlot(dayId, slots[3].id) { it.copy(weight = "140") }
        vm.updateExerciseSlot(dayId, slots[4].id) { it.copy(weight = "100") }
        vm.updateExerciseSlot(dayId, slots[5].id) { it.copy(weight = "40") }
        vm.updateExerciseSlot(dayId, slots[6].id) { it.copy(weight = "160") }
        vm.updateExerciseSlot(dayId, slots[7].id) { it.copy(weight = "0") }
        return vm
    }

    @Test
    fun `post-peak straight sets drop applies once on Peak to Deload, never doubles on Deload to Accumulation, and restores on undo`() =
        runTest(testDispatcher) {
            val vm = setupMultiPresetProgramInPeak(dropPct = 10)
            val events = mutableListOf<BuilderSnackbar>()
            backgroundScope.launch { vm.snackbarEvent.collect { events.add(it) } }

            vm.advancePeriodization() // Peak W2 -> Deload W1

            val slotsInDeload = vm.uiState.value.days.first().exercises
            assertEquals(BlockType.DELOAD, vm.uiState.value.blockType)
            assertEquals("90", slotsInDeload[0].weight)   // 102.5 * 0.9 = 92.25 -> floored to 90
            assertEquals("", slotsInDeload[1].weight)     // null/empty untouched
            assertEquals("200", slotsInDeload[2].weight)  // HIT_STANDARD untouched
            assertEquals("140", slotsInDeload[3].weight)  // DOUBLE_PROGRESSION untouched
            assertEquals("100", slotsInDeload[4].weight)  // BLOCK_DEFAULT untouched
            assertEquals("40", slotsInDeload[5].weight)   // NONE untouched
            assertEquals("160", slotsInDeload[6].weight)  // CUSTOM untouched
            assertEquals("0", slotsInDeload[7].weight)    // <= 0.0 untouched
            assertTrue(events.last().message.contains("Straight sets −10%"))

            // Deload W1 -> Accumulation W1 must NOT drop a second time.
            vm.advancePeriodization()
            val slotsInAcc = vm.uiState.value.days.first().exercises
            assertEquals(BlockType.ACCUMULATION, vm.uiState.value.blockType)
            assertEquals("90", slotsInAcc[0].weight)

            // Two undos: Accumulation -> Deload -> Peak restores 102.5.
            vm.undo()
            vm.undo()
            assertEquals(BlockType.PEAK, vm.uiState.value.blockType)
            assertEquals("102.5", vm.uiState.value.days.first().exercises[0].weight)
        }

    @Test
    fun `skipped deload Peak to Accumulation drops straight sets once and formats with US decimal under da-DK locale`() =
        runTest(testDispatcher) {
            val prevLocale = Locale.getDefault()
            Locale.setDefault(Locale.forLanguageTag("da-DK"))
            try {
                val vm = setupMultiPresetProgramInPeak(dropPct = 15)
                val dayId = vm.uiState.value.days.first().id
                val straightId = vm.uiState.value.days.first().exercises[0].id
                vm.updateExerciseSlot(dayId, straightId) { it.copy(weight = "80") }

                vm.updatePeriodization(BlockType.ACCUMULATION, "RPE-based", weekInBlock = 1)

                val newWeight = vm.uiState.value.days.first().exercises[0].weight
                assertEquals("67.5", newWeight)
                assertFalse(newWeight.contains(','))
            } finally {
                Locale.setDefault(prevLocale)
            }
        }

    @Test
    fun `post-peak straight sets drop Off leaves weights untouched`() = runTest(testDispatcher) {
        val vm = setupMultiPresetProgramInPeak(dropPct = 0)

        vm.advancePeriodization()

        assertEquals(BlockType.DELOAD, vm.uiState.value.blockType)
        assertEquals("102.5", vm.uiState.value.days.first().exercises[0].weight)
    }
}
