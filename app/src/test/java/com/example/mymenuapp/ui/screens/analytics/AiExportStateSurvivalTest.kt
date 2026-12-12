package com.example.mymenuapp.ui.screens.analytics

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import com.example.mymenuapp.data.local.AppDatabase
import com.example.mymenuapp.data.local.ProgramDao
import com.example.mymenuapp.data.local.WorkoutDao
import com.example.mymenuapp.data.repository.AiExportRepository
import com.example.mymenuapp.data.repository.AnalyticsRepository
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.LoggingRepository
import com.example.mymenuapp.data.repository.MuscleGroupTargetRepository
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.data.repository.UserPreferences
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.domain.TimeSource
import com.example.mymenuapp.domain.ai.AiReportEngine
import com.example.mymenuapp.testutil.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.time.LocalDate
import java.time.ZoneId

// K3:STATE-01
class AiExportStateSurvivalTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val analyticsRepository = mockk<AnalyticsRepository>(relaxed = true)
    private val exerciseRepository = mockk<ExerciseRepository>(relaxed = true)
    private val userPrefsRepository = mockk<UserPreferencesRepository>(relaxed = true)
    private val promptEngine = mockk<AiReportEngine>(relaxed = true)
    private val trainingProgramRepository = mockk<TrainingProgramRepository>(relaxed = true)
    private val loggingRepository = mockk<LoggingRepository>(relaxed = true)
    private val targetRepository = mockk<MuscleGroupTargetRepository>(relaxed = true)
    private val programDao = mockk<ProgramDao>(relaxed = true)
    private val workoutDao = mockk<WorkoutDao>(relaxed = true)
    private val db = mockk<AppDatabase>(relaxed = true)
    private val context = mockk<Context>(relaxed = true)
    private val today = LocalDate.of(2026, 3, 2)
    private val timeSource = object : TimeSource {
        override fun elapsedRealtimeMs(): Long = 0L
        override fun wallClockMs(): Long =
            today.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    private fun createViewModel(handle: SavedStateHandle): AiExportViewModel {
        every { userPrefsRepository.userPreferencesFlow } returns flowOf(
            UserPreferences(startDate = null, nextWorkoutIndex = 0, hasSeenAiDisclaimer = true)
        )
        every { trainingProgramRepository.getActiveProgramFlow() } returns flowOf(null)
        every { targetRepository.getAllTargetsFlow() } returns flowOf(emptyMap())
        every { exerciseRepository.allExercises } returns flowOf(emptyList())
        every { exerciseRepository.allExercisesWithPerformance } returns flowOf(emptyList())
        every { userPrefsRepository.getAiSelectedExercises() } returns flowOf(emptySet())
        every { userPrefsRepository.getPinnedKeyLiftIds() } returns flowOf(null)
        every { userPrefsRepository.aiImportUndoJson } returns flowOf(null)
        every { context.cacheDir } returns tempFolder.root
        coEvery { analyticsRepository.getCompletedWorkoutsAggregated(any(), any()) } returns emptyList()
        coEvery { analyticsRepository.getCompletedWorkoutDatesInRange(any(), any()) } returns emptyList()
        coEvery { exerciseRepository.getExercisesByIds(any()) } returns emptyList()
        val repository = AiExportRepository(
            analyticsRepository = analyticsRepository,
            exerciseRepository = exerciseRepository,
            userPrefsRepository = userPrefsRepository,
            promptEngine = promptEngine,
            trainingProgramRepository = trainingProgramRepository,
            loggingRepository = loggingRepository,
            targetRepository = targetRepository,
            programDao = programDao,
            workoutDao = workoutDao,
            db = db,
            context = context,
            ioDispatcher = testDispatcher,
            defaultDispatcher = testDispatcher,
            timeSource = timeSource
        )
        return AiExportViewModel(
            repository = repository,
            savedStateHandle = handle
        )
    }

    @Test
    fun `ai export state survives process death via SavedStateHandle`() = runTest(testDispatcher) {
        val start = LocalDate.of(2026, 1, 1)
        val end = LocalDate.of(2026, 2, 1)
        val handle = SavedStateHandle().apply {
            set("from_epoch_day", start.toEpochDay())
            set("to_epoch_day", end.toEpochDay())
            set("selected_program_id", 88L)
            set("exercise_search_query", "squat")
            set("is_exercise_picker_visible", true)
        }

        val vm = createViewModel(handle)

        assertEquals(start to end, vm.uiState.value.config.dateRange)
        assertEquals("squat", vm.uiState.value.exerciseSearchQuery)
        assertTrue(vm.uiState.value.isExercisePickerVisible)
        assertEquals(88L, handle.get<Long>("selected_program_id"))
    }

    @Test
    fun `updating search query and picker visibility persists to SavedStateHandle`() = runTest(testDispatcher) {
        val handle = SavedStateHandle()
        val vm = createViewModel(handle)

        vm.setSearchQuery("deadlift")
        vm.toggleExercisePicker(true)

        assertEquals("deadlift", handle.get<String>("exercise_search_query"))
        assertEquals(true, handle.get<Boolean>("is_exercise_picker_visible"))
    }
}
