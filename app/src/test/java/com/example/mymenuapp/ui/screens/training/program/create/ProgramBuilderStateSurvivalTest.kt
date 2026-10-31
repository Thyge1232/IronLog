package com.example.mymenuapp.ui.screens.training.program.create

import androidx.lifecycle.SavedStateHandle
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.LoggingRepository
import com.example.mymenuapp.data.repository.MuscleGroupTargetRepository
import com.example.mymenuapp.data.repository.ProgramRepository
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.data.repository.UserPreferences
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.domain.TimeSource
import com.example.mymenuapp.testutil.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

// K3:STATE-01
class ProgramBuilderStateSurvivalTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val json = Json { ignoreUnknownKeys = true }
    private val programRepository = mockk<ProgramRepository>(relaxed = true)
    private val exerciseRepository = mockk<ExerciseRepository>(relaxed = true)
    private val trainingProgramRepository = mockk<TrainingProgramRepository>(relaxed = true)
    private val loggingRepository = mockk<LoggingRepository>(relaxed = true)
    private val targetRepository = mockk<MuscleGroupTargetRepository>(relaxed = true)
    private val userPrefsRepository = mockk<UserPreferencesRepository>(relaxed = true)
    private val timeSource = object : TimeSource {
        override fun elapsedRealtimeMs(): Long = 0L
        override fun wallClockMs(): Long = LocalDate.of(2026, 10, 29)
            .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    @Before
    fun setUp() {
        every { targetRepository.getAllTargetsFlow() } returns flowOf(emptyMap())
        every { userPrefsRepository.userPreferencesFlow } returns flowOf(
            UserPreferences(startDate = null, nextWorkoutIndex = 0, hasSeenAiDisclaimer = true)
        )
        coEvery { exerciseRepository.getExercisesByIds(any()) } returns emptyList()
    }

    @Test
    fun `resetForNewProgram reloads autosaved program if present in savedStateHandle`() = runTest(testDispatcher) {
        val handle = SavedStateHandle().apply {
            set("autosaved_program_id", 42L)
        }
        val program = ProgramTemplate(
            id = 42L,
            name = "Autosaved Hypertrophy",
            isDraft = true,
            isActive = false,
            currentWeek = 1,
            weekInBlock = 1,
            blockType = "ACCUMULATION",
            progressionScheme = "RPE-based"
        )
        coEvery { programRepository.getProgramById(42L) } returns program
        every { trainingProgramRepository.getDaysWithSlotsForProgram(42L) } returns flowOf(emptyList())

        val vm = ProgramBuilderViewModel(
            json, programRepository, exerciseRepository, trainingProgramRepository,
            loggingRepository, targetRepository, userPrefsRepository, testDispatcher, timeSource,
            savedStateHandle = handle
        )

        vm.resetForNewProgram()

        coVerify(exactly = 1) { programRepository.getProgramById(42L) }
        assertEquals("Autosaved Hypertrophy", vm.uiState.value.programName)
        assertFalse(vm.uiState.value.isNewProgram)
    }

    @Test
    fun `resetForNewProgram resets to blank new program when no autosaved id exists`() = runTest(testDispatcher) {
        val handle = SavedStateHandle()
        val vm = ProgramBuilderViewModel(
            json, programRepository, exerciseRepository, trainingProgramRepository,
            loggingRepository, targetRepository, userPrefsRepository, testDispatcher, timeSource,
            savedStateHandle = handle
        )

        vm.resetForNewProgram()

        assertTrue(vm.uiState.value.isNewProgram)
        assertEquals("", vm.uiState.value.programName)
    }
}
