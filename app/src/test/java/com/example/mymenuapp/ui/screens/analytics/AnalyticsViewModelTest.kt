package com.example.mymenuapp.ui.screens.analytics

import com.example.mymenuapp.data.local.BlockSetRow
import com.example.mymenuapp.data.local.RawPrSet
import com.example.mymenuapp.data.repository.AnalyticsRepository
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.data.repository.WorkoutRepository
import com.example.mymenuapp.domain.BodyweightReading
import com.example.mymenuapp.domain.RpeSample
import com.example.mymenuapp.domain.TimeSource
import com.example.mymenuapp.testutil.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Smoke-test for `AnalyticsViewModel`: init-pipelinen mod tomme repositories. */
@OptIn(ExperimentalCoroutinesApi::class)
class AnalyticsViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(dispatcher)

    private val analyticsRepository = mockk<AnalyticsRepository>(relaxed = true)
    private val workoutRepository = mockk<WorkoutRepository>(relaxed = true)
    private val exerciseRepository = mockk<ExerciseRepository>(relaxed = true)
    private val trainingProgramRepository = mockk<TrainingProgramRepository>(relaxed = true)
    private val userPreferencesRepository = mockk<UserPreferencesRepository>(relaxed = true)
    private val today = LocalDate.of(2026, 3, 2)
    private var clockDate = today
    private val timeSource = object : TimeSource {
        override fun elapsedRealtimeMs(): Long = 0L
        override fun wallClockMs(): Long =
            clockDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    @Before
    fun setUp() {
        // Flow-stubs er obligatoriske: en relaxed mock returnerer en MOCK-Flow der kaster ved
        // collect (regel 10). Hver Flow init'en samler på, stubbes her med tomme data.
        every { trainingProgramRepository.getActiveProgramFlow() } returns flowOf(null)
        every { userPreferencesRepository.getPinnedKeyLiftIds() } returns flowOf(emptySet<Long>())
        every { analyticsRepository.getRpeSamples(any(), any()) } returns flowOf(emptyList())
        every { analyticsRepository.getSessionsPerDay(any(), any()) } returns flowOf(emptyMap<LocalDate, Int>())
        every { analyticsRepository.getSession1RMProgression(any(), any()) } returns flowOf(emptyList())
        every { analyticsRepository.getBodyweightInRange(any(), any()) } returns flowOf(emptyList())

        // Suspend-kald: tomme/mockede returværdier.
        coEvery { analyticsRepository.getAllUsedExerciseIds() } returns emptyList()
        coEvery { analyticsRepository.getSetRowsForPrs() } returns emptyList()
        coEvery { analyticsRepository.getBlockSetsForExercises(any()) } returns emptyList()
    }

    private fun createVm() = AnalyticsViewModel(
        analyticsRepository = analyticsRepository,
        workoutRepository = workoutRepository,
        exerciseRepository = exerciseRepository,
        trainingProgramRepository = trainingProgramRepository,
        userPreferencesRepository = userPreferencesRepository,
        timeSource = timeSource,
        ioDispatcher = dispatcher,
        defaultDispatcher = dispatcher
    )

    @Test
    fun `constructs and settles to a non-loading, error-free state with empty data`() {
        val vm = createVm()
        dispatcher.scheduler.runCurrent()

        // isLoading kvitteres først, når hard sets og frequency har emitteret; begge emitter tomt her.
        assertFalse(vm.uiState.value.isLoading)
        assertNull(vm.uiState.value.errorMessage)
        assertEquals(ChartPeriod.LAST_12_WEEKS, vm.uiState.value.selectedPeriod)
    }

    @Test
    fun `stays loading until hard sets have emitted`() {
        every { analyticsRepository.getRpeSamples(any(), any()) } returns emptyFlow()

        val vm = createVm()
        dispatcher.scheduler.runCurrent()

        assertTrue(vm.uiState.value.isLoading)
    }

    @Test
    fun `stays loading until frequency has emitted`() {
        every { analyticsRepository.getSessionsPerDay(any(), any()) } returns emptyFlow()

        val vm = createVm()
        dispatcher.scheduler.runCurrent()

        assertTrue(vm.uiState.value.isLoading)
    }

    @Test
    fun `loadPrs reactively recalculates PRs with bodyweight when new weigh-in is emitted`() {
        val weighInFlow = kotlinx.coroutines.flow.MutableStateFlow<List<com.example.mymenuapp.domain.BodyweightReading>>(emptyList())
        every { analyticsRepository.getBodyweightInRange(any(), any()) } returns weighInFlow
        coEvery { exerciseRepository.getExercisesByIds(any()) } returns listOf(
            com.example.mymenuapp.data.models.Exercise(id = 1L, name = "Bench Press")
        )
        coEvery { analyticsRepository.getAllUsedExerciseIds() } returns listOf(1L)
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
    fun `key lift PRs drop records dated outside the selected period`() {
        every { userPreferencesRepository.getPinnedKeyLiftIds() } returns flowOf(setOf(1L))
        coEvery { analyticsRepository.getRawPrSetsForExercises(any()) } returns listOf(
            RawPrSet(
                exerciseId = 1L,
                exerciseName = "Back Squat",
                weight = 140.0,
                reps = 3,
                rpe = 8f,
                date = today.minusWeeks(8)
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
            RawPrSet(1L, "Back Squat", weight = 150.0, reps = 3, rpe = 9f, date = today.minusWeeks(8)),
            RawPrSet(1L, "Back Squat", weight = 120.0, reps = 5, rpe = 8f, date = today.minusWeeks(1))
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
        val expected = today.minusWeeks(26)
            .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

        assertEquals(expected, vm.windowStart(ChartPeriod.LAST_6_MONTHS))
    }

    @Test
    fun `key lift e1RM trend reports last minus first inside the period`() {
        every { userPreferencesRepository.getPinnedKeyLiftIds() } returns flowOf(setOf(1L))
        coEvery { analyticsRepository.getRawPrSetsForExercises(any()) } returns listOf(
            RawPrSet(1L, "Bench Press", weight = 121.0, reps = 1, rpe = 10f, date = today.minusWeeks(2)),
            RawPrSet(1L, "Bench Press", weight = 125.0, reps = 1, rpe = 10f, date = today.minusWeeks(1))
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
            RawPrSet(1L, "Bench Press", weight = 200.0, reps = 1, rpe = 10f, date = today.minusWeeks(8)),
            RawPrSet(1L, "Bench Press", weight = 121.0, reps = 1, rpe = 10f, date = today.minusWeeks(2)),
            RawPrSet(1L, "Bench Press", weight = 125.0, reps = 1, rpe = 10f, date = today.minusWeeks(1))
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
    fun `one improving key lift in a completed block publishes a verdict`() {
        every { userPreferencesRepository.getPinnedKeyLiftIds() } returns flowOf(setOf(1L))
        coEvery { analyticsRepository.getBlockSetsForExercises(any()) } returns listOf(
            blockSet(1L, LocalDate.of(2026, 2, 2), weekInBlock = 1, weight = 100.0),
            blockSet(2L, LocalDate.of(2026, 2, 23), weekInBlock = 4, weight = 110.0),
            blockSet(3L, LocalDate.of(2026, 3, 2), weekInBlock = 1, weight = 110.0, blockType = "INTENSIFICATION")
        )

        val vm = createVm()
        dispatcher.scheduler.runCurrent()

        val verdict = vm.uiState.value.blockVerdict
        assertNotNull(verdict)
        assertEquals(1, verdict!!.up)
    }

    @Test
    fun `pinning a key lift saves the id`() {
        val vm = createVm()
        dispatcher.scheduler.runCurrent()

        vm.toggleKeyLiftPinned(7L, true)
        dispatcher.scheduler.runCurrent()

        coVerify(exactly = 1) { userPreferencesRepository.savePinnedKeyLiftIds(setOf(7L)) }
    }

    @Test
    fun `logging bodyweight without a date uses the injected clock`() {
        val vm = createVm()
        dispatcher.scheduler.runCurrent()

        vm.logBodyweight(80.0)
        dispatcher.scheduler.runCurrent()

        assertEquals(today, vm.uiState.value.today)
        coVerify(exactly = 1) { analyticsRepository.logBodyweight(today, 80.0) }
    }

    @Test
    fun `refreshToday moves the screen date when the clock crossed midnight`() {
        val vm = createVm()
        dispatcher.scheduler.runCurrent()

        clockDate = today.plusDays(1)
        vm.refreshToday()
        dispatcher.scheduler.runCurrent()

        assertEquals(today.plusDays(1), vm.uiState.value.today)
        coVerify(exactly = 1) { analyticsRepository.getRpeSamples(any(), today.plusDays(1)) }
    }

    @Test
    fun `relative strength keeps weigh-ins when no exercise is selected`() {
        every { analyticsRepository.getBodyweightInRange(any(), any()) } returns flowOf(
            listOf(
                BodyweightReading(today.minusDays(20), 81.0f),
                BodyweightReading(today.minusDays(6), 80.0f)
            )
        )

        val vm = createVm()
        dispatcher.scheduler.runCurrent()

        assertEquals(2, vm.uiState.value.relativeStrength.weighInY.size)
    }

    @Test
    fun `hard sets count only the period and treat a missing RPE as hard`() {
        every { analyticsRepository.getRpeSamples(any(), any()) } returns flowOf(
            listOf(
                RpeSample(date = today.minusDays(1), actualRpe = 8f, targetRpe = 8f),
                RpeSample(date = today.minusDays(2), actualRpe = null, targetRpe = 8f),
                RpeSample(date = today.minusDays(3), actualRpe = 5f, targetRpe = 8f),
                RpeSample(date = today.minusWeeks(6), actualRpe = 9f, targetRpe = 8f)
            )
        )

        val vm = createVm()
        vm.onEvent(AnalyticsEvent.SelectPeriod(ChartPeriod.LAST_4_WEEKS))
        dispatcher.scheduler.runCurrent()

        assertEquals(2, vm.uiState.value.hardSets)
    }

    private fun blockSet(
        workoutId: Long,
        date: LocalDate,
        weekInBlock: Int,
        weight: Double,
        blockType: String = "ACCUMULATION"
    ) = BlockSetRow(
        workoutId = workoutId,
        scheduledDate = date,
        blockType = blockType,
        weekInBlock = weekInBlock,
        exerciseId = 1L,
        weight = weight,
        reps = 5,
        rpe = 8f,
        isAutoGenerated = false
    )
}
