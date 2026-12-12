package com.example.mymenuapp.ui.screens.training.program.create

import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.LoggingRepository
import com.example.mymenuapp.data.repository.MuscleGroupTargetRepository
import com.example.mymenuapp.data.repository.ProgramRepository
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.data.repository.UserPreferences
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.TimeSource
import com.example.mymenuapp.testutil.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class ProgramBuilderSpor3BViewModelTest {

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
    private val wallClockMs = LocalDate.of(2026, 12, 12)
        .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    private val timeSource = object : TimeSource {
        override fun elapsedRealtimeMs(): Long = 0L
        override fun wallClockMs(): Long = wallClockMs
    }
    private lateinit var viewModel: ProgramBuilderViewModel

    @Before
    fun setUp() {
        every { targetRepository.getAllTargetsFlow() } returns flowOf(emptyMap())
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

    private fun seedDayWithSquat(): Pair<Long, ExerciseSlotDraft> {
        coEvery { exerciseRepository.getExercisesByIds(any()) } returns listOf(
            Exercise(id = 1L, name = "Squat")
        )
        viewModel.addDay()
        val dayId = viewModel.uiState.value.days.single().id
        viewModel.onExercisesBatchSelected(dayId, listOf(1L))
        val slot = viewModel.uiState.value.days.single().exercises.single()
        viewModel.applyPreset(dayId, slot.id, ProgressionPreset.MANUAL)
        return dayId to viewModel.uiState.value.days.single().exercises.single()
    }

    @Test
    fun `resetForNewProgram auto-creates Day 1`() {
        viewModel.resetForNewProgram()

        val state = viewModel.uiState.value
        assertEquals(listOf("Day 1"), state.days.map { it.name })
        assertEquals(state.days.single().id, state.expandedDayId)
    }

    @Test
    fun `onProgramNameChange strips newlines`() {
        viewModel.onProgramNameChange("Upper\nLower\rSplit")

        assertEquals("UpperLowerSplit", viewModel.uiState.value.programName)
    }

    @Test
    fun `cancelActiveInput rolls back edited field to initial snapshot`() {
        val (dayId, slot) = seedDayWithSquat()
        val initialWeight = slot.weight

        viewModel.onCellTapped(dayId, slot.id, SlotField.WEIGHT)
        viewModel.onNumpadInput("1")
        viewModel.onNumpadInput("8")
        viewModel.onNumpadInput("5")
        assertEquals("185", viewModel.uiState.value.days.single().exercises.single().weight)

        viewModel.cancelActiveInput()

        assertNull(viewModel.uiState.value.activeInput)
        assertEquals(initialWeight, viewModel.uiState.value.days.single().exercises.single().weight)
    }

    @Test
    fun `context step clears isFirstKeystroke so subsequent digit appends`() {
        val (dayId, slot) = seedDayWithSquat()
        viewModel.onCellTapped(dayId, slot.id, SlotField.REPS)
        val activeBefore = viewModel.uiState.value.activeInput!!
        viewModel.onNumpadContextAdd(activeBefore)
        assertFalse(viewModel.uiState.value.activeInput!!.isFirstKeystroke)
    }

    @Test
    fun `rpe input rejects below 1_0 and step clamps within 1_0 to 10_0`() = runTest(testDispatcher) {
        val (dayId, slot) = seedDayWithSquat()
        val invalid = mutableListOf<Unit>()
        backgroundScope.launch { viewModel.invalidInputEvent.collect { invalid += it } }

        viewModel.onCellTapped(dayId, slot.id, SlotField.RPE)
        viewModel.onNumpadInput("0")
        runCurrent()
        assertEquals(1, invalid.size)

        repeat(10) {
            viewModel.uiState.value.activeInput?.let { viewModel.onNumpadContextAdd(it) }
        }
        assertEquals("10.0", viewModel.uiState.value.days.single().exercises.single().rpe)

        repeat(25) {
            viewModel.uiState.value.activeInput?.let { viewModel.onNumpadContextSub(it) }
        }
        assertEquals("1.0", viewModel.uiState.value.days.single().exercises.single().rpe)
    }

    @Test
    fun `onSlotDragStarted and toggleDayExpanded auto-commit numpad and collapse expanded slot`() =
        runTest(testDispatcher) {
            val (dayId, slot) = seedDayWithSquat()
            viewModel.addDay()
            val day2Id = viewModel.uiState.value.days[1].id
            viewModel.toggleDayExpanded(dayId)

            viewModel.toggleSlotExpanded(slot.uiKey)
            assertEquals(slot.uiKey, viewModel.uiState.value.expandedSlotUiKey)

            viewModel.onCellTapped(dayId, slot.id, SlotField.REPS)
            viewModel.onNumpadInput("6")
            viewModel.onSlotDragStarted()
            advanceUntilIdle()

            assertNull(viewModel.uiState.value.activeInput)
            assertNull(viewModel.uiState.value.expandedSlotUiKey)
            assertEquals("6", viewModel.uiState.value.days.first().exercises.single().reps)

            viewModel.toggleSlotExpanded(slot.uiKey)
            viewModel.onCellTapped(dayId, slot.id, SlotField.SETS)
            viewModel.onNumpadInput("4")
            viewModel.toggleDayExpanded(day2Id)
            advanceUntilIdle()

            assertNull(viewModel.uiState.value.activeInput)
            assertNull(viewModel.uiState.value.expandedSlotUiKey)
            assertEquals("4", viewModel.uiState.value.days.first().exercises.single().sets)
        }
}
