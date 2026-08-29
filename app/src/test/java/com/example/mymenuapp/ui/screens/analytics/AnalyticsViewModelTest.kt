package com.example.mymenuapp.ui.screens.analytics

import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.repository.AnalyticsRepository
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.MuscleGroupTargetRepository
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.data.repository.WorkoutRepository
import com.example.mymenuapp.testutil.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Fokuseret smoke-test for `AnalyticsViewModel` — ikke udtømmende dækning.
 *
 * VM'en har 14+ flow-pipelines i sin `init` og ~25 repository-afhængigheder; med tomme data er
 * kun en håndfuld af dem nåelige. Denne test beviser den ene egenskab der ellers er uafdækket:
 * at hele init-pipelinen kører mod tomme repositories uden at kaste (regel 10's fejlklasse —
 * en manglende Flow-stub eksploderer her i stedet for i en anden testklasse).
 *
 * De rene KPI-beregninger (OneRmTrend, FormGap, RpeAdherence, RelativeStrength osv.) er allerede
 * enhedstestet i `domain/`; flow-wiringen herover er den del en fremtidig, udvidet dækning skal
 * tage.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AnalyticsViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(dispatcher)

    private val analyticsRepository = mockk<AnalyticsRepository>(relaxed = true)
    private val workoutRepository = mockk<WorkoutRepository>(relaxed = true)
    private val exerciseRepository = mockk<ExerciseRepository>(relaxed = true)
    private val targetRepository = mockk<MuscleGroupTargetRepository>(relaxed = true)
    private val trainingProgramRepository = mockk<TrainingProgramRepository>(relaxed = true)
    private val blockOutcomeLoader = mockk<BlockOutcomeLoader>(relaxed = true)
    private val userPreferencesRepository = mockk<UserPreferencesRepository>(relaxed = true)

    @Before
    fun setUp() {
        // Flow-stubs er obligatoriske: en relaxed mock returnerer en MOCK-Flow der kaster ved
        // collect (regel 10). Hver Flow init'en samler på, stubbes her med tomme data.
        every { trainingProgramRepository.getActiveProgramFlow() } returns flowOf(null)
        every { targetRepository.getAllTargetsFlow() } returns flowOf(emptyMap<MuscleGroup, Int>())
        every { userPreferencesRepository.getPinnedKeyLiftIds() } returns flowOf(emptySet<Long>())
        every { analyticsRepository.getSessionReadiness(any(), any()) } returns flowOf(emptyList())
        every { analyticsRepository.getRpeSamples(any(), any()) } returns flowOf(emptyList())
        every { analyticsRepository.getSessionsPerDay(any(), any()) } returns flowOf(emptyMap<LocalDate, Int>())
        every { analyticsRepository.getSessionDurations(any(), any()) } returns flowOf(emptyList())
        every { analyticsRepository.getVolumeChartData(any(), any(), any()) } returns flowOf(emptyList())
        every { analyticsRepository.getMuscleVolume(any(), any()) } returns flowOf(emptyList())
        every { analyticsRepository.getSession1RMProgression(any(), any()) } returns flowOf(emptyList())
        every { analyticsRepository.getBodyweightInRange(any(), any()) } returns flowOf(emptyList())
        every { analyticsRepository.getSession1RMProgressionFull(any()) } returns flowOf(emptyList())

        // Suspend-kald: tomme/mockede returværdier.
        coEvery { analyticsRepository.getAllUsedExerciseIds() } returns emptyList()
        coEvery { analyticsRepository.getSetRowsForPrs() } returns emptyList()
        coEvery { analyticsRepository.getMeasuredSingle(any()) } returns null
        coEvery { analyticsRepository.comparePeriods(any(), any(), any()) } returns mockk(relaxed = true)
        coEvery { analyticsRepository.comparePeriodsForExercise(any(), any(), any(), any()) } returns mockk(relaxed = true)
        coEvery { analyticsRepository.detectStagnation(any(), any(), any()) } returns mockk(relaxed = true)
        coEvery { blockOutcomeLoader.load(any(), any(), any()) } returns mockk(relaxed = true)
    }

    private fun createVm() = AnalyticsViewModel(
        analyticsRepository = analyticsRepository,
        workoutRepository = workoutRepository,
        exerciseRepository = exerciseRepository,
        targetRepository = targetRepository,
        trainingProgramRepository = trainingProgramRepository,
        blockOutcomeLoader = blockOutcomeLoader,
        userPreferencesRepository = userPreferencesRepository,
        ioDispatcher = dispatcher,
        defaultDispatcher = dispatcher
    )

    @Test
    fun `constructs and settles to a non-loading, error-free state with empty data`() {
        val vm = createVm()
        dispatcher.scheduler.runCurrent()

        // loadAvailableExercises flipper isLoading true -> false i finally. Kommer vi hertil uden
        // en kastet exception, har hele init-pipelinen (alle setup*-flows) samlet tomme data.
        assertFalse(vm.uiState.value.isLoading)
        assertNull(vm.uiState.value.errorMessage)
    }
}
