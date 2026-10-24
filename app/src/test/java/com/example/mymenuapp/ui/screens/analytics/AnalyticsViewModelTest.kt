package com.example.mymenuapp.ui.screens.analytics

import com.example.mymenuapp.data.local.AnalyticsChunk
import com.example.mymenuapp.data.local.RawPrSet
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.repository.AnalyticsRepository
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.MuscleGroupTargetRepository
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.data.repository.WorkoutRepository
import com.example.mymenuapp.domain.RpeSample
import com.example.mymenuapp.testutil.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Smoke-test for `AnalyticsViewModel`: init-pipelinen mod tomme repositories plus volume-ugeserien.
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
        coEvery { analyticsRepository.getBlockSetsForExercises(any()) } returns emptyList()
        coEvery { analyticsRepository.comparePeriods(any(), any(), any()) } returns mockk(relaxed = true)
        coEvery { analyticsRepository.comparePeriodsForExercise(any(), any(), any(), any()) } returns mockk(relaxed = true)
        coEvery { analyticsRepository.detectStagnation(any(), any(), any()) } returns mockk(relaxed = true)
    }

    private fun createVm() = AnalyticsViewModel(
        analyticsRepository = analyticsRepository,
        workoutRepository = workoutRepository,
        exerciseRepository = exerciseRepository,
        targetRepository = targetRepository,
        trainingProgramRepository = trainingProgramRepository,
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
        assertEquals(ChartPeriod.LAST_12_WEEKS, vm.uiState.value.selectedPeriod)
    }

    @Test
    fun `loadPrs reactively recalculates PRs with bodyweight when new weigh-in is emitted`() {
        val weighInFlow = kotlinx.coroutines.flow.MutableStateFlow<List<com.example.mymenuapp.domain.BodyweightReading>>(emptyList())
        every { analyticsRepository.getBodyweightInRange(any(), any()) } returns weighInFlow
        coEvery { exerciseRepository.getExercisesByIds(any()) } returns listOf(
            com.example.mymenuapp.data.models.Exercise(id = 1L, name = "Bench Press")
        )
        coEvery { analyticsRepository.getAllUsedExerciseIds() } returns listOf(1L)
        val today = LocalDate.now()
        coEvery { analyticsRepository.getSetRowsForPrs() } returns listOf(
            com.example.mymenuapp.domain.PrCalculator.SetRow(
                exerciseId = 1L,
                date = today.minusDays(15),
                weight = 100.0,
                reps = 5,
                rpe = 8f
            ),
            com.example.mymenuapp.domain.PrCalculator.SetRow(
                exerciseId = 1L,
                date = today.minusDays(5),
                weight = 160.0,
                reps = 5,
                rpe = 8f,
                bodyweightKg = null
            )
        )

        val vm = createVm()
        dispatcher.scheduler.runCurrent()

        // Initially with empty weigh-ins, PR on day-5 has no bodyweight
        val initialPr = vm.uiState.value.recentPrs.firstOrNull()
        assertNotNull(initialPr)
        assertEquals("Bench Press", initialPr?.exerciseName)
        assertNull(initialPr?.bodyweightMultiple)

        // New weigh-in logged on day-5 with 80.0 kg
        weighInFlow.value = listOf(com.example.mymenuapp.domain.BodyweightReading(today.minusDays(5), 80.0f))
        dispatcher.scheduler.runCurrent()

        // PR is reactively recalculated with bodyweight multiple = 160.0 / 80.0 = 2.0
        val updatedPr = vm.uiState.value.recentPrs.firstOrNull()
        assertNotNull(updatedPr)
        assertEquals(2.0, updatedPr?.bodyweightMultiple!!, 0.001)
    }

    @Test
    fun `weekly volume series keeps a Monday chunk in its own week and includes the current week`() {
        val start = LocalDate.of(2026, 9, 21)
        val today = LocalDate.of(2026, 10, 23)
        val data = mapOf(
            LocalDate.of(2026, 9, 28) to 3000f,
            LocalDate.of(2026, 10, 19) to 5000f
        )

        val (xs, ys) = weeklyVolumeSeries(start, today, data)

        assertEquals(listOf(0f, 7f, 14f, 21f, 28f), xs)
        assertEquals(listOf(0f, 3000f, 0f, 0f, 5000f), ys)
    }

    @Test
    fun `volume chart surfaces the current week's Monday tonnage`() {
        val currentMonday = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        every { analyticsRepository.getVolumeChartData(any(), any(), any()) } returns flowOf(
            listOf(
                AnalyticsChunk(
                    periodStartDate = currentMonday.minusWeeks(1),
                    workoutCount = 1,
                    totalSets = 10,
                    totalVolume = 3000.0,
                    avgRpe = 8.0,
                    avgWorkingSet1RM = 100.0
                ),
                AnalyticsChunk(
                    periodStartDate = currentMonday,
                    workoutCount = 1,
                    totalSets = 12,
                    totalVolume = 5000.0,
                    avgRpe = 8.0,
                    avgWorkingSet1RM = 100.0
                )
            )
        )

        val vm = createVm()
        dispatcher.scheduler.runCurrent()

        assertEquals(5000f, vm.uiState.value.latestVolumeTonnage!!, 0.001f)
    }

    @Test
    fun `key lift PRs drop records dated outside the selected period`() {
        every { userPreferencesRepository.getPinnedKeyLiftIds() } returns flowOf(setOf(1L))
        coEvery { analyticsRepository.getRawPrSetsForExercises(any()) } returns listOf(
            RawPrSet(
                exerciseId = 1L,
                exerciseName = "Back Squat",
                weight = 140.0,
                reps = 3,
                rpe = 8f,
                date = LocalDate.now().minusWeeks(8)
            )
        )

        val vm = createVm()
        dispatcher.scheduler.runCurrent()
        assertEquals(1, vm.uiState.value.keyLiftPrs.size)

        vm.onEvent(AnalyticsEvent.SelectPeriod(ChartPeriod.LAST_4_WEEKS))
        dispatcher.scheduler.runCurrent()
        assertEquals(0, vm.uiState.value.keyLiftPrs.size)

        vm.onEvent(AnalyticsEvent.SelectPeriod(ChartPeriod.LAST_12_WEEKS))
        dispatcher.scheduler.runCurrent()
        assertEquals(1, vm.uiState.value.keyLiftPrs.size)
    }

    @Test
    fun `key lifts show the best lift inside the period when the all-time best is older`() {
        every { userPreferencesRepository.getPinnedKeyLiftIds() } returns flowOf(setOf(1L))
        coEvery { analyticsRepository.getRawPrSetsForExercises(any()) } returns listOf(
            RawPrSet(1L, "Back Squat", weight = 150.0, reps = 3, rpe = 9f, date = LocalDate.now().minusWeeks(8)),
            RawPrSet(1L, "Back Squat", weight = 120.0, reps = 5, rpe = 8f, date = LocalDate.now().minusWeeks(1))
        )

        val vm = createVm()
        vm.onEvent(AnalyticsEvent.SelectPeriod(ChartPeriod.LAST_4_WEEKS))
        dispatcher.scheduler.runCurrent()

        val pr = vm.uiState.value.keyLiftPrs.single()
        assertEquals(120.0, pr.weightKg, 0.001)
        assertEquals(5, pr.reps)
    }

    @Test
    fun `6M period starts the window 26 weeks back on a Monday`() {
        val vm = createVm()
        val expected = LocalDate.now().minusWeeks(26)
            .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

        assertEquals(expected, vm.windowStart(ChartPeriod.LAST_6_MONTHS))
    }

    @Test
    fun `key lift e1RM trend reports last minus first inside the period`() {
        every { userPreferencesRepository.getPinnedKeyLiftIds() } returns flowOf(setOf(1L))
        coEvery { analyticsRepository.getRawPrSetsForExercises(any()) } returns listOf(
            RawPrSet(1L, "Bench Press", weight = 121.0, reps = 1, rpe = 10f, date = LocalDate.now().minusWeeks(2)),
            RawPrSet(1L, "Bench Press", weight = 125.0, reps = 1, rpe = 10f, date = LocalDate.now().minusWeeks(1))
        )

        val vm = createVm()
        vm.onEvent(AnalyticsEvent.SelectPeriod(ChartPeriod.LAST_4_WEEKS))
        dispatcher.scheduler.runCurrent()

        val trend = vm.uiState.value.keyLiftE1rm.getValue(1L)
        assertEquals(listOf(121f, 125f), trend.series)
        assertEquals(125f, trend.latest, 0.001f)
        assertEquals(4.0f, trend.delta, 0.001f)
    }

    @Test
    fun `key lift e1RM trend ignores sets outside the selected period`() {
        every { userPreferencesRepository.getPinnedKeyLiftIds() } returns flowOf(setOf(1L))
        coEvery { analyticsRepository.getRawPrSetsForExercises(any()) } returns listOf(
            RawPrSet(1L, "Bench Press", weight = 200.0, reps = 1, rpe = 10f, date = LocalDate.now().minusWeeks(8)),
            RawPrSet(1L, "Bench Press", weight = 121.0, reps = 1, rpe = 10f, date = LocalDate.now().minusWeeks(2)),
            RawPrSet(1L, "Bench Press", weight = 125.0, reps = 1, rpe = 10f, date = LocalDate.now().minusWeeks(1))
        )

        val vm = createVm()
        vm.onEvent(AnalyticsEvent.SelectPeriod(ChartPeriod.LAST_4_WEEKS))
        dispatcher.scheduler.runCurrent()

        val trend = vm.uiState.value.keyLiftE1rm.getValue(1L)
        assertEquals(listOf(121f, 125f), trend.series)
        assertEquals(4.0f, trend.delta, 0.001f)
    }

    @Test
    fun `no completed block leaves blockVerdict null`() {
        every { userPreferencesRepository.getPinnedKeyLiftIds() } returns flowOf(setOf(1L))
        coEvery { analyticsRepository.getRawPrSetsForExercises(any()) } returns emptyList()
        coEvery { analyticsRepository.getBlockSetsForExercises(any()) } returns emptyList()

        val vm = createVm()
        dispatcher.scheduler.runCurrent()

        assertNull(vm.uiState.value.blockVerdict)
    }

    @Test
    fun `hard sets count only the period and treat a missing RPE as hard`() {
        every { analyticsRepository.getRpeSamples(any(), any()) } returns flowOf(
            listOf(
                RpeSample(date = LocalDate.now().minusDays(1), actualRpe = 8f, targetRpe = 8f),
                RpeSample(date = LocalDate.now().minusDays(2), actualRpe = null, targetRpe = 8f),
                RpeSample(date = LocalDate.now().minusDays(3), actualRpe = 5f, targetRpe = 8f),
                RpeSample(date = LocalDate.now().minusWeeks(6), actualRpe = 9f, targetRpe = 8f)
            )
        )

        val vm = createVm()
        vm.onEvent(AnalyticsEvent.SelectPeriod(ChartPeriod.LAST_4_WEEKS))
        dispatcher.scheduler.runCurrent()

        assertEquals(2, vm.uiState.value.hardSets)
    }
}
