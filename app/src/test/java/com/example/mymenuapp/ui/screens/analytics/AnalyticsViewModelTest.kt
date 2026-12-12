package com.example.mymenuapp.ui.screens.analytics

import androidx.lifecycle.SavedStateHandle
import com.example.mymenuapp.data.local.ProgramDao
import com.example.mymenuapp.data.local.RawPrSet
import com.example.mymenuapp.data.models.ExerciseSlot
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.WorkoutDayTemplate
import com.example.mymenuapp.data.repository.AnalyticsRepository
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.LoggingRepository
import com.example.mymenuapp.data.repository.MuscleGroupTargetRepository
import com.example.mymenuapp.data.repository.MuscleVolumeStats
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.data.repository.UserPreferences
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.BodyweightReading
import com.example.mymenuapp.domain.OneRMCalculator
import com.example.mymenuapp.domain.PrCalculator
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.RpeSample
import com.example.mymenuapp.domain.TimeSource
import com.example.mymenuapp.domain.volume.VolumeRowStatus
import com.example.mymenuapp.testutil.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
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
    private val loggingRepository = mockk<LoggingRepository>(relaxed = true)
    private val exerciseRepository = mockk<ExerciseRepository>(relaxed = true)
    private val trainingProgramRepository = mockk<TrainingProgramRepository>(relaxed = true)
    private val userPreferencesRepository = mockk<UserPreferencesRepository>(relaxed = true)
    private val muscleGroupTargetRepository = mockk<MuscleGroupTargetRepository>(relaxed = true)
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
        every { userPreferencesRepository.userPreferencesFlow } returns flowOf(
            UserPreferences(startDate = null, nextWorkoutIndex = 0, hasSeenAiDisclaimer = false)
        )
        every { muscleGroupTargetRepository.getAllTargetsFlow() } returns flowOf(emptyMap())
        every { analyticsRepository.getMuscleVolume(any(), any()) } returns flowOf(emptyList())
        every { analyticsRepository.getRpeSamples(any(), any()) } returns flowOf(emptyList())
        every { analyticsRepository.getSessionsPerDay(any(), any()) } returns flowOf(emptyMap<LocalDate, Int>())
        every { analyticsRepository.getSession1RMProgression(any(), any()) } returns flowOf(emptyList())
        every { analyticsRepository.getBodyweightInRange(any(), any()) } returns flowOf(emptyList())
        every { exerciseRepository.allExercisesWithPerformance } returns flowOf(emptyList())
        every { loggingRepository.getAllCompletedWorkouts() } returns flowOf(emptyList())

        // Suspend-kald: tomme/mockede returværdier.
        coEvery { analyticsRepository.getAllUsedExerciseIds() } returns emptyList()
        coEvery { analyticsRepository.getSetRowsForPrs() } returns emptyList()
        coEvery { analyticsRepository.getBodyweightOn(any()) } returns null
        coEvery { analyticsRepository.getLatestWeighIn(any()) } returns null
    }

    private fun createVm(savedStateHandle: SavedStateHandle = SavedStateHandle()) = AnalyticsViewModel(
        analyticsRepository = analyticsRepository,
        loggingRepository = loggingRepository,
        exerciseRepository = exerciseRepository,
        trainingProgramRepository = trainingProgramRepository,
        userPreferencesRepository = userPreferencesRepository,
        muscleGroupTargetRepository = muscleGroupTargetRepository,
        timeSource = timeSource,
        ioDispatcher = dispatcher,
        defaultDispatcher = dispatcher,
        savedStateHandle = savedStateHandle
    )

    @Test
    fun `constructs and settles to a non-loading, error-free state with empty data`() {
        val vm = createVm()
        dispatcher.scheduler.runCurrent()

        // isLoading kvitteres først, når hard sets og frequency har emitteret; begge emitter tomt her.
        assertFalse(vm.uiState.value.isLoading)
        assertFalse(vm.uiState.value.loadFailed)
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

    // R8:LOGIC-020
    @Test
    fun `changing period clears the old stats and stays loading until both new flows emit`() {
        val vm = createVm()
        dispatcher.scheduler.runCurrent()
        assertFalse(vm.uiState.value.isLoading)

        every { analyticsRepository.getRpeSamples(any(), any()) } returns
            MutableStateFlow<List<RpeSample>>(emptyList())
        every { analyticsRepository.getSessionsPerDay(any(), any()) } returns
            MutableSharedFlow<Map<LocalDate, Int>>()
        vm.onEvent(AnalyticsEvent.SelectPeriod(ChartPeriod.LAST_4_WEEKS))
        dispatcher.scheduler.runCurrent()

        assertNull(vm.uiState.value.frequency)
        // Det nye RPE-flow er allerede ankommet; spinneren venter fortsat på frequency.
        assertEquals(0, vm.uiState.value.hardSets)
        assertTrue("ét nyt flow må ikke afslutte spinneren alene", vm.uiState.value.isLoading)
    }

    @Test
    fun `recent PRs resolve the exercise name from the library`() {
        coEvery { analyticsRepository.getAllUsedExerciseIds() } returns listOf(1L)
        coEvery { exerciseRepository.getExercisesByIds(any()) } returns listOf(
            com.example.mymenuapp.data.models.Exercise(id = 1L, name = "Bench Press")
        )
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
                rpe = 8f
            )
        )

        val vm = createVm()
        dispatcher.scheduler.runCurrent()

        val pr = vm.uiState.value.recentPrs.single()
        assertEquals("Bench Press", pr.exerciseName)
        assertEquals(today.minusDays(5), pr.date)
        assertEquals(160.0, pr.weight, 0.001)
    }

    @Test
    fun `key lift top set drops outside the selected period while the row stays`() {
        every { userPreferencesRepository.getPinnedKeyLiftIds() } returns flowOf(setOf(1L))
        coEvery { exerciseRepository.getExercisesByIds(any()) } returns listOf(
            com.example.mymenuapp.data.models.Exercise(id = 1L, name = "Back Squat")
        )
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
        assertEquals(1, vm.uiState.value.keyLifts.size)
        assertNotNull(vm.uiState.value.keyLifts.single().topSet)

        vm.onEvent(AnalyticsEvent.SelectPeriod(ChartPeriod.LAST_4_WEEKS))
        dispatcher.scheduler.runCurrent()
        // Fastgjort løft uden data i perioden bliver stående med en tom række (LOGIC-015b).
        assertEquals(1, vm.uiState.value.keyLifts.size)
        assertNull(vm.uiState.value.keyLifts.single().topSet)

        vm.onEvent(AnalyticsEvent.SelectPeriod(ChartPeriod.LAST_12_WEEKS))
        dispatcher.scheduler.runCurrent()
        assertNotNull(vm.uiState.value.keyLifts.single().topSet)
    }

    @Test
    fun `pinned key lift without sets keeps its library name`() {
        every { userPreferencesRepository.getPinnedKeyLiftIds() } returns flowOf(setOf(9L))
        coEvery { exerciseRepository.getExercisesByIds(setOf(9L)) } returns listOf(
            com.example.mymenuapp.data.models.Exercise(id = 9L, name = "Overhead Press")
        )
        coEvery { analyticsRepository.getRawPrSetsForExercises(any()) } returns emptyList()

        val vm = createVm()
        dispatcher.scheduler.runCurrent()

        val row = vm.uiState.value.keyLifts.single()
        assertEquals("Overhead Press", row.exerciseName)
        assertNull(row.topSet)
        assertTrue(row.trend.series.isEmpty())
    }

    @Test
    fun `a single measurement has no delta`() {
        every { userPreferencesRepository.getPinnedKeyLiftIds() } returns flowOf(setOf(1L))
        coEvery { analyticsRepository.getRawPrSetsForExercises(any()) } returns listOf(
            RawPrSet(1L, "Bench Press", weight = 121.0, reps = 1, rpe = 10f, date = today.minusWeeks(2))
        )

        val vm = createVm()
        dispatcher.scheduler.runCurrent()

        val trend = vm.uiState.value.keyLifts.single().trend
        assertEquals(121f, trend.latest ?: 0f, 0.001f)
        assertNull(trend.delta)
    }

    @Test
    fun `sets above twelve reps do not enter the e1RM trend`() {
        every { userPreferencesRepository.getPinnedKeyLiftIds() } returns flowOf(setOf(1L))
        coEvery { analyticsRepository.getRawPrSetsForExercises(any()) } returns listOf(
            RawPrSet(1L, "Bench Press", weight = 100.0, reps = 15, rpe = 8f, date = today.minusWeeks(2)),
            RawPrSet(1L, "Bench Press", weight = 90.0, reps = 10, rpe = 8f, date = today.minusWeeks(1))
        )

        val vm = createVm()
        dispatcher.scheduler.runCurrent()

        val trend = vm.uiState.value.keyLifts.single().trend
        assertEquals(1, trend.series.size)
        assertEquals(
            OneRMCalculator.estimate1RM(90.0, 10, 8f).toFloat(),
            trend.series.single(),
            0.001f
        )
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

        val pr = vm.uiState.value.keyLifts.single().topSet!!
        assertEquals(120.0, pr.weightKg, 0.001)
        assertEquals(5, pr.reps)
    }

    @Test
    fun `key lift is a PR when the shown set beats every earlier set with as many reps`() {
        every { userPreferencesRepository.getPinnedKeyLiftIds() } returns flowOf(setOf(1L))
        coEvery { analyticsRepository.getRawPrSetsForExercises(any()) } returns listOf(
            RawPrSet(1L, "Back Squat", weight = 100.0, reps = 5, rpe = 8f, date = today.minusWeeks(20)),
            RawPrSet(1L, "Back Squat", weight = 105.0, reps = 5, rpe = 8f, date = today.minusWeeks(1))
        )

        val vm = createVm()
        dispatcher.scheduler.runCurrent()

        assertTrue(vm.uiState.value.keyLifts.single().isPr)
    }

    @Test
    fun `a heaviest single is a PR even when an older unrated set had a higher e1RM`() {
        // Ejerens data 2026-11-03: 130x8 uden RPE (e1RM 173) foer vinduet, 150x1 @10 (e1RM 150) i vinduet (#137).
        every { userPreferencesRepository.getPinnedKeyLiftIds() } returns flowOf(setOf(1L))
        coEvery { analyticsRepository.getRawPrSetsForExercises(any()) } returns listOf(
            RawPrSet(1L, "Bench Press", weight = 130.0, reps = 8, rpe = null, date = today.minusWeeks(20)),
            RawPrSet(1L, "Bench Press", weight = 150.0, reps = 1, rpe = 10f, date = today.minusWeeks(1))
        )

        val vm = createVm()
        dispatcher.scheduler.runCurrent()

        val row = vm.uiState.value.keyLifts.single()
        assertEquals(150.0, row.topSet!!.weightKg, 0.001)
        assertTrue(row.isPr)
    }

    @Test
    fun `key lift is not a PR when a heavier set with more reps exists`() {
        every { userPreferencesRepository.getPinnedKeyLiftIds() } returns flowOf(setOf(1L))
        coEvery { analyticsRepository.getRawPrSetsForExercises(any()) } returns listOf(
            RawPrSet(1L, "Bench Press", weight = 155.0, reps = 2, rpe = 9f, date = today.minusWeeks(30)),
            RawPrSet(1L, "Bench Press", weight = 150.0, reps = 1, rpe = 10f, date = today.minusWeeks(1))
        )

        val vm = createVm()
        dispatcher.scheduler.runCurrent()

        assertFalse(vm.uiState.value.keyLifts.single().isPr)
    }

    @Test
    fun `key lift is not a PR when the window only matches the best before it`() {
        every { userPreferencesRepository.getPinnedKeyLiftIds() } returns flowOf(setOf(1L))
        coEvery { analyticsRepository.getRawPrSetsForExercises(any()) } returns listOf(
            RawPrSet(1L, "Back Squat", weight = 100.0, reps = 5, rpe = 8f, date = today.minusWeeks(20)),
            RawPrSet(1L, "Back Squat", weight = 100.0, reps = 5, rpe = 8f, date = today.minusWeeks(1))
        )

        val vm = createVm()
        dispatcher.scheduler.runCurrent()

        assertFalse(vm.uiState.value.keyLifts.single().isPr)
    }

    @Test
    fun `key lift is not a PR without history before the window`() {
        every { userPreferencesRepository.getPinnedKeyLiftIds() } returns flowOf(setOf(1L))
        coEvery { analyticsRepository.getRawPrSetsForExercises(any()) } returns listOf(
            RawPrSet(1L, "Back Squat", weight = 120.0, reps = 3, rpe = 8f, date = today.minusWeeks(1))
        )

        val vm = createVm()
        dispatcher.scheduler.runCurrent()

        assertFalse(vm.uiState.value.keyLifts.single().isPr)
    }

    @Test
    fun `6M period starts the window six calendar months back`() {
        clockDate = LocalDate.of(2026, 10, 29)
        val vm = createVm()

        assertEquals(LocalDate.of(2026, 4, 29), vm.windowStart(ChartPeriod.LAST_6_MONTHS))
    }

    @Test
    fun `week windows still start on a Monday and the yearly one on the first of the month`() {
        clockDate = LocalDate.of(2026, 10, 29)
        val vm = createVm()

        assertEquals(LocalDate.of(2026, 9, 28), vm.windowStart(ChartPeriod.LAST_4_WEEKS))
        assertEquals(LocalDate.of(2026, 8, 3), vm.windowStart(ChartPeriod.LAST_12_WEEKS))
        // The yearly ratio chart plots a month index from the window's start (RelativeStrength.kt:63).
        assertEquals(LocalDate.of(2025, 10, 1), vm.windowStart(ChartPeriod.LAST_YEAR))
    }

    @Test
    fun `the 1RM fetch reaches the yearly window's month edge`() {
        val end = LocalDate.of(2026, 10, 29)
        val yearStart = LocalDate.of(2025, 10, 1)

        val weeks = fetchWeeksForWindow(yearStart, end)

        assertEquals(57, weeks)
        assertTrue(end.minusWeeks(weeks.toLong()) <= yearStart)
        // A Monday-snapped 4W window needs no extra week on top of its own span.
        assertEquals(5, fetchWeeksForWindow(LocalDate.of(2026, 9, 28), end))
    }

    @Test
    fun `key lift e1RM trend reports the half-against-half change inside the period`() {
        every { userPreferencesRepository.getPinnedKeyLiftIds() } returns flowOf(setOf(1L))
        coEvery { analyticsRepository.getRawPrSetsForExercises(any()) } returns listOf(
            RawPrSet(1L, "Bench Press", weight = 121.0, reps = 1, rpe = 10f, date = today.minusWeeks(2)),
            RawPrSet(1L, "Bench Press", weight = 125.0, reps = 1, rpe = 10f, date = today.minusWeeks(1))
        )

        val vm = createVm()
        vm.onEvent(AnalyticsEvent.SelectPeriod(ChartPeriod.LAST_4_WEEKS))
        dispatcher.scheduler.runCurrent()

        val trend = vm.uiState.value.keyLifts.single().trend
        assertEquals(listOf(121f, 125f), trend.series)
        assertEquals(125f, trend.latest ?: 0f, 0.001f)
        assertEquals(4.0f, trend.delta ?: 0f, 0.001f)
    }

    // R9:LOGIC-019
    @Test
    fun `key lift e1RM trend compares half against half, not last against first`() {
        every { userPreferencesRepository.getPinnedKeyLiftIds() } returns flowOf(setOf(1L))
        coEvery { analyticsRepository.getRawPrSetsForExercises(any()) } returns listOf(
            RawPrSet(1L, "Bench Press", weight = 100.0, reps = 1, rpe = 10f, date = today.minusWeeks(4)),
            RawPrSet(1L, "Bench Press", weight = 140.0, reps = 1, rpe = 10f, date = today.minusWeeks(3)),
            RawPrSet(1L, "Bench Press", weight = 100.0, reps = 1, rpe = 10f, date = today.minusWeeks(2)),
            RawPrSet(1L, "Bench Press", weight = 104.0, reps = 1, rpe = 10f, date = today.minusWeeks(1))
        )

        val vm = createVm()
        dispatcher.scheduler.runCurrent()

        val trend = vm.uiState.value.keyLifts.single().trend
        // First half 120 vs last half 102; last minus first would have claimed +4.
        assertEquals(-18.0f, trend.delta ?: 0f, 0.001f)
        assertFalse(trend.isFlat)
    }

    @Test
    fun `a move inside the noise band is flat`() {
        every { userPreferencesRepository.getPinnedKeyLiftIds() } returns flowOf(setOf(1L))
        coEvery { analyticsRepository.getRawPrSetsForExercises(any()) } returns listOf(
            RawPrSet(1L, "Bench Press", weight = 121.0, reps = 1, rpe = 10f, date = today.minusWeeks(2)),
            RawPrSet(1L, "Bench Press", weight = 124.0, reps = 1, rpe = 10f, date = today.minusWeeks(1))
        )

        val vm = createVm()
        dispatcher.scheduler.runCurrent()

        assertTrue(vm.uiState.value.keyLifts.single().trend.isFlat)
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

        val trend = vm.uiState.value.keyLifts.single().trend
        assertEquals(listOf(121f, 125f), trend.series)
        assertEquals(4.0f, trend.delta ?: 0f, 0.001f)
    }

    @Test
    fun `a failed exercise read is a failure with a retry, not an empty library`() {
        var fail = true
        coEvery { analyticsRepository.getAllUsedExerciseIds() } coAnswers {
            if (fail) throw IllegalStateException("database closed") else emptyList()
        }

        val vm = createVm()
        dispatcher.scheduler.runCurrent()

        assertTrue(vm.uiState.value.loadFailed)
        assertFalse(vm.uiState.value.isLoading)

        fail = false
        vm.retryLoad()
        dispatcher.scheduler.runCurrent()

        assertFalse(vm.uiState.value.loadFailed)
        assertFalse(vm.uiState.value.isLoading)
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
    fun `deselecting the last key lift stays empty instead of falling back to the program`() {
        stubActiveProgramWithSlots(10L, 11L)
        val stored = MutableStateFlow<Set<Long>?>(setOf(10L))
        every { userPreferencesRepository.getPinnedKeyLiftIds() } returns stored
        coEvery { userPreferencesRepository.savePinnedKeyLiftIds(any()) } coAnswers {
            stored.value = firstArg()
        }
        coEvery { exerciseRepository.getExercisesByIds(any()) } returns listOf(
            com.example.mymenuapp.data.models.Exercise(id = 10L, name = "Back Squat")
        )

        val vm = createVm()
        dispatcher.scheduler.runCurrent()
        assertEquals(setOf(10L), vm.uiState.value.pinnedKeyLiftIds)

        vm.toggleKeyLiftPinned(10L, false)
        dispatcher.scheduler.runCurrent()

        assertTrue(vm.uiState.value.pinnedKeyLiftIds.isEmpty())
        assertTrue(vm.uiState.value.keyLifts.isEmpty())
        coVerify(exactly = 1) { userPreferencesRepository.savePinnedKeyLiftIds(emptySet()) }
    }

    @Test
    fun `an unconfigured pin set falls back to the program main lifts`() {
        stubActiveProgramWithSlots(10L, 11L)
        every { userPreferencesRepository.getPinnedKeyLiftIds() } returns flowOf<Set<Long>?>(null)
        coEvery { exerciseRepository.getExercisesByIds(any()) } returns listOf(
            com.example.mymenuapp.data.models.Exercise(id = 10L, name = "Back Squat"),
            com.example.mymenuapp.data.models.Exercise(id = 11L, name = "Bench Press")
        )

        val vm = createVm()
        dispatcher.scheduler.runCurrent()

        assertEquals(setOf(10L, 11L), vm.uiState.value.pinnedKeyLiftIds)
        assertEquals(
            listOf("Back Squat", "Bench Press"),
            vm.uiState.value.keyLifts.map { it.exerciseName }
        )
    }

    @Test
    fun `two quick pins both survive`() {
        val vm = createVm()
        dispatcher.scheduler.runCurrent()

        vm.toggleKeyLiftPinned(7L, true)
        vm.toggleKeyLiftPinned(9L, true)
        dispatcher.scheduler.runCurrent()

        assertEquals(setOf(7L, 9L), vm.uiState.value.pinnedKeyLiftIds)
        coVerify(exactly = 1) { userPreferencesRepository.savePinnedKeyLiftIds(setOf(7L, 9L)) }
    }

    @Test
    fun `a snapshot during an in-flight save does not undo the optimistic choice`() {
        val gate = CompletableDeferred<Unit>()
        val stored = MutableStateFlow<Set<Long>?>(setOf(10L))
        every { userPreferencesRepository.getPinnedKeyLiftIds() } returns stored
        coEvery { userPreferencesRepository.savePinnedKeyLiftIds(any()) } coAnswers { gate.await() }

        val vm = createVm()
        dispatcher.scheduler.runCurrent()

        vm.toggleKeyLiftPinned(10L, false)
        coEvery { analyticsRepository.getRawPrSetsForExercises(any()) } returns listOf(
            RawPrSet(10L, "Back Squat", weight = 100.0, reps = 5, rpe = 8f, date = today.minusWeeks(1))
        )
        vm.onEvent(AnalyticsEvent.SelectPeriod(ChartPeriod.LAST_4_WEEKS))
        dispatcher.scheduler.runCurrent()

        // Snapshot bygges stadig på den gamle DataStore-værdi, så valget må ikke følge med tilbage.
        assertTrue(vm.uiState.value.pinnedKeyLiftIds.isEmpty())
        assertEquals(listOf(10L), vm.uiState.value.keyLifts.map { it.exerciseId })

        gate.complete(Unit)
        dispatcher.scheduler.runCurrent()
        stored.value = setOf(9L)
        dispatcher.scheduler.runCurrent()

        // Efter skrivningen er landet, må et legitimt skift slå igennem igen.
        assertEquals(setOf(9L), vm.uiState.value.pinnedKeyLiftIds)
    }

    private fun stubActiveProgramWithSlots(vararg exerciseIds: Long) {
        val program = ProgramTemplate(id = 1L, name = "Program", isActive = true)
        every { trainingProgramRepository.getActiveProgramFlow() } returns flowOf(program)
        every { trainingProgramRepository.getDaysWithSlotsForProgram(1L) } returns flowOf(
            listOf(
                ProgramDao.WorkoutDayWithSlots(
                    WorkoutDayTemplate(id = 1L, programId = 1L, name = "Day 1", orderIndex = 0),
                    exerciseIds.mapIndexed { index, exerciseId ->
                        ExerciseSlot(
                            workoutDayId = 1L,
                            exerciseId = exerciseId,
                            orderIndex = index,
                            progressionPreset = ProgressionPreset.HIT_STANDARD.name
                        )
                    }
                )
            )
        )
    }

    @Test
    fun `opening the sheet loads the weigh-in already logged today`() {
        coEvery { analyticsRepository.getBodyweightOn(today) } returns 82.4
        coEvery { analyticsRepository.getLatestWeighIn(today) } returns BodyweightReading(today, 82.4f)

        val vm = createVm()
        vm.openBodyweightSheet()
        dispatcher.scheduler.runCurrent()

        val sheet = vm.uiState.value.bodyweightSheet
        assertEquals(today, sheet?.date)
        assertEquals(82.4, sheet?.existingKg ?: 0.0, 0.001)
        assertFalse(sheet?.isResolving ?: true)
    }

    @Test
    fun `an earlier date shows the weigh-in logged on that date`() {
        val yesterday = today.minusDays(1)
        coEvery { analyticsRepository.getBodyweightOn(yesterday) } returns 81.5

        val vm = createVm()
        vm.openBodyweightSheet()
        dispatcher.scheduler.runCurrent()
        vm.moveBodyweightDate(-1)
        dispatcher.scheduler.runCurrent()

        assertEquals(yesterday, vm.uiState.value.bodyweightSheet?.date)
        assertEquals(81.5, vm.uiState.value.bodyweightSheet?.existingKg ?: 0.0, 0.001)
    }

    @Test
    fun `a future date cannot be selected`() {
        val vm = createVm()
        vm.openBodyweightSheet()
        dispatcher.scheduler.runCurrent()
        vm.moveBodyweightDate(1)
        dispatcher.scheduler.runCurrent()

        assertEquals(today, vm.uiState.value.bodyweightSheet?.date)
        coVerify(exactly = 1) { analyticsRepository.getBodyweightOn(today) }
    }

    @Test
    fun `saving a weigh-in uses the date shown in the sheet`() {
        val vm = createVm()
        vm.openBodyweightSheet()
        dispatcher.scheduler.runCurrent()
        vm.moveBodyweightDate(-1)
        dispatcher.scheduler.runCurrent()
        vm.logBodyweight(81.0)
        dispatcher.scheduler.runCurrent()

        coVerify(exactly = 1) { analyticsRepository.logBodyweight(today.minusDays(1), 81.0) }
        assertNull(vm.uiState.value.bodyweightSheet)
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
    fun `refreshToday reloads PRs logged earlier the same day`() {
        coEvery { analyticsRepository.getAllUsedExerciseIds() } returns listOf(1L)
        coEvery { exerciseRepository.getExercisesByIds(any()) } returns listOf(
            com.example.mymenuapp.data.models.Exercise(id = 1L, name = "Bench Press")
        )
        var rows = listOf(
            prSet(weight = 100.0, date = today.minusDays(2)),
            prSet(weight = 110.0, date = today.minusDays(1))
        )
        coEvery { analyticsRepository.getSetRowsForPrs() } coAnswers { rows }

        val vm = createVm()
        dispatcher.scheduler.runCurrent()
        assertEquals(110.0, vm.uiState.value.recentPrs.single().weight, 0.001)

        rows = rows + prSet(weight = 120.0, date = today)
        vm.refreshToday()
        dispatcher.scheduler.runCurrent()

        assertEquals(120.0, vm.uiState.value.recentPrs.single().weight, 0.001)
    }

    @Test
    fun `refreshToday reloads key lifts trained earlier the same day`() {
        every { userPreferencesRepository.getPinnedKeyLiftIds() } returns flowOf(setOf(1L))
        coEvery { exerciseRepository.getExercisesByIds(any()) } returns listOf(
            com.example.mymenuapp.data.models.Exercise(id = 1L, name = "Back Squat")
        )
        var sets = listOf(
            RawPrSet(1L, "Back Squat", weight = 100.0, reps = 5, rpe = 8f, date = today)
        )
        coEvery { analyticsRepository.getRawPrSetsForExercises(any()) } coAnswers { sets }

        val vm = createVm()
        dispatcher.scheduler.runCurrent()
        assertEquals(100.0, vm.uiState.value.keyLifts.single().topSet!!.weightKg, 0.001)

        sets = sets + RawPrSet(1L, "Back Squat", weight = 130.0, reps = 5, rpe = 8f, date = today)
        vm.refreshToday()
        dispatcher.scheduler.runCurrent()

        assertEquals(130.0, vm.uiState.value.keyLifts.single().topSet!!.weightKg, 0.001)
    }

    @Test
    fun `library flow reactively updates exercise picker names without redundant refreshToday query`() {
        coEvery { analyticsRepository.getAllUsedExerciseIds() } returns listOf(1L)
        val bench = com.example.mymenuapp.data.models.Exercise(id = 1L, name = "Bench Press")
        val incline = com.example.mymenuapp.data.models.Exercise(id = 1L, name = "Incline Press")
        val libraryFlow = MutableStateFlow(
            listOf(com.example.mymenuapp.data.local.ExerciseDao.ExerciseWithMeta(bench, null, null))
        )
        every { exerciseRepository.allExercisesWithPerformance } returns libraryFlow
        var exercises = listOf(bench)
        coEvery { exerciseRepository.getExercisesByIds(any()) } coAnswers { exercises }

        val vm = createVm()
        dispatcher.scheduler.runCurrent()
        dispatcher.scheduler.advanceTimeBy(301)
        dispatcher.scheduler.runCurrent()
        assertEquals("Bench Press", vm.uiState.value.availableExercises.single().name)

        exercises = listOf(incline)
        libraryFlow.value = listOf(
            com.example.mymenuapp.data.local.ExerciseDao.ExerciseWithMeta(incline, null, null)
        )
        dispatcher.scheduler.runCurrent()
        dispatcher.scheduler.advanceTimeBy(301)
        dispatcher.scheduler.runCurrent()

        assertEquals("Incline Press", vm.uiState.value.availableExercises.single().name)

        vm.refreshToday()
        dispatcher.scheduler.runCurrent()
        coVerify(exactly = 0) { exerciseRepository.getAllExercisesWithPerformance() }
    }

    @Test
    fun `retryLoad reloads PRs as well as the library`() {
        var fail = true
        coEvery { analyticsRepository.getAllUsedExerciseIds() } coAnswers {
            if (fail) throw IllegalStateException("database closed") else listOf(1L)
        }
        coEvery { exerciseRepository.getExercisesByIds(any()) } returns listOf(
            com.example.mymenuapp.data.models.Exercise(id = 1L, name = "Bench Press")
        )
        var rows = listOf(
            prSet(weight = 100.0, date = today.minusDays(2)),
            prSet(weight = 110.0, date = today.minusDays(1))
        )
        coEvery { analyticsRepository.getSetRowsForPrs() } coAnswers { rows }

        val vm = createVm()
        dispatcher.scheduler.runCurrent()
        assertTrue(vm.uiState.value.loadFailed)
        assertTrue(vm.uiState.value.recentPrs.isEmpty())

        rows = rows + prSet(weight = 130.0, date = today)
        fail = false
        vm.retryLoad()
        dispatcher.scheduler.runCurrent()

        assertEquals(130.0, vm.uiState.value.recentPrs.single().weight, 0.001)
    }

    @Test
    fun `retryLoad reloads key lifts as well as the library`() {
        every { userPreferencesRepository.getPinnedKeyLiftIds() } returns flowOf(setOf(1L))
        coEvery { exerciseRepository.getExercisesByIds(any()) } returns listOf(
            com.example.mymenuapp.data.models.Exercise(id = 1L, name = "Back Squat")
        )
        var fail = true
        coEvery { analyticsRepository.getAllUsedExerciseIds() } coAnswers {
            if (fail) throw IllegalStateException("database closed") else listOf(1L)
        }
        var sets = listOf(
            RawPrSet(1L, "Back Squat", weight = 100.0, reps = 5, rpe = 8f, date = today)
        )
        coEvery { analyticsRepository.getRawPrSetsForExercises(any()) } coAnswers { sets }

        val vm = createVm()
        dispatcher.scheduler.runCurrent()
        assertEquals(100.0, vm.uiState.value.keyLifts.single().topSet!!.weightKg, 0.001)

        sets = sets + RawPrSet(1L, "Back Squat", weight = 140.0, reps = 5, rpe = 8f, date = today)
        fail = false
        vm.retryLoad()
        dispatcher.scheduler.runCurrent()

        assertEquals(140.0, vm.uiState.value.keyLifts.single().topSet!!.weightKg, 0.001)
    }

    private fun prSet(weight: Double, date: LocalDate = today.minusDays(1)) =
        com.example.mymenuapp.domain.PrCalculator.SetRow(
            exerciseId = 1L, date = date, weight = weight, reps = 5, rpe = 8f
        )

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
        verify(exactly = 0) { analyticsRepository.getSession1RMProgression(any(), any()) }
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

    @Test
    fun `picker offers the whole library with logged lifts first and flags history`() {
        coEvery { analyticsRepository.getAllUsedExerciseIds() } returns listOf(2L)
        coEvery { exerciseRepository.getExercisesByIds(any()) } returns listOf(
            com.example.mymenuapp.data.models.Exercise(id = 2L, name = "Squat")
        )
        every { exerciseRepository.allExercisesWithPerformance } returns flowOf(
            listOf(
                com.example.mymenuapp.data.local.ExerciseDao.ExerciseWithMeta(
                    com.example.mymenuapp.data.models.Exercise(id = 1L, name = "Arnold Press"), null, null
                ),
                com.example.mymenuapp.data.local.ExerciseDao.ExerciseWithMeta(
                    com.example.mymenuapp.data.models.Exercise(id = 2L, name = "Squat"), null, null
                ),
                com.example.mymenuapp.data.local.ExerciseDao.ExerciseWithMeta(
                    com.example.mymenuapp.data.models.Exercise(id = 3L, name = "Gone", isDeleted = true), null, null
                )
            )
        )

        val vm = createVm()
        dispatcher.scheduler.runCurrent()
        dispatcher.scheduler.advanceTimeBy(301)
        dispatcher.scheduler.runCurrent()

        assertEquals(listOf("Squat", "Arnold Press"), vm.uiState.value.availableExercises.map { it.name })
        assertTrue(vm.uiState.value.availableExercises.first().hasHistory)
        assertTrue(vm.uiState.value.hasHistory)
    }

    @Test
    fun `an empty library reports no history`() {
        val vm = createVm()
        dispatcher.scheduler.runCurrent()

        assertFalse(vm.uiState.value.hasHistory)
    }

    @Test
    fun `opening an exercise fills the sheet from its history and closing clears it`() {
        coEvery { analyticsRepository.getRawPrSetsForExercises(listOf(1L)) } returns listOf(
            RawPrSet(1L, "Bench Press", 100.0, 5, 8f, today.minusDays(2))
        )

        val vm = createVm()
        vm.openExerciseDetail(1L, "Bench Press")
        dispatcher.scheduler.runCurrent()

        val detail = vm.uiState.value.exerciseDetail!!
        assertFalse(detail.isLoading)
        assertEquals(today.minusDays(2), detail.lastDate)
        assertEquals(1, detail.e1rmSeries.size)

        vm.dismissExerciseDetail()
        assertNull(vm.uiState.value.exerciseDetail)
    }

    // R9:LOGIC-020
    @Test
    fun `opening an exercise outside the key lifts resolves its xBW per date`() {
        coEvery { analyticsRepository.getRawPrSetsForExercises(listOf(4L)) } returns listOf(
            RawPrSet(4L, "Barbell Row", 80.0, 8, 8f, today.minusWeeks(2)),
            RawPrSet(4L, "Barbell Row", 85.0, 8, 8f, today.minusDays(2))
        )
        every { analyticsRepository.getBodyweightInRange(any(), any()) } returns flowOf(
            listOf(
                BodyweightReading(today.minusWeeks(2), 80f),
                BodyweightReading(today.minusDays(2), 90f)
            )
        )

        val vm = createVm()
        vm.openExerciseDetail(4L, "Barbell Row")
        dispatcher.scheduler.runCurrent()

        val detail = vm.uiState.value.exerciseDetail!!
        assertEquals(2, detail.relativeSeries!!.size)
        assertEquals(detail.e1rmSeries[0] / 80f, detail.relativeSeries!![0], 0.001f)
        assertEquals(detail.e1rmSeries[1] / 90f, detail.relativeSeries!![1], 0.001f)
    }

    @Test
    fun `saving a weigh-in leaves a confirmation that can be consumed`() {
        val vm = createVm()
        dispatcher.scheduler.runCurrent()
        vm.openBodyweightSheet()
        dispatcher.scheduler.runCurrent()

        vm.logBodyweight(81.0)
        dispatcher.scheduler.runCurrent()

        assertEquals("Logged 81.0 kg", vm.uiState.value.bodyweightConfirmation)
        vm.consumeBodyweightConfirmation()
        assertNull(vm.uiState.value.bodyweightConfirmation)
    }

    @Test
    fun `relative strength toggle switches state on and off`() {
        val vm = createVm()
        dispatcher.scheduler.runCurrent()

        assertFalse(vm.uiState.value.isRelativeStrength)
        vm.setRelativeStrength(true)
        assertTrue(vm.uiState.value.isRelativeStrength)
        vm.toggleRelativeStrength()
        assertFalse(vm.uiState.value.isRelativeStrength)
    }

    @Test
    fun `toggleKeyLiftPinned catches repository exception safely`() {
        coEvery { userPreferencesRepository.savePinnedKeyLiftIds(any()) } throws RuntimeException("DB error")
        val vm = createVm()
        dispatcher.scheduler.runCurrent()

        vm.toggleKeyLiftPinned(10L, true)
        dispatcher.scheduler.runCurrent()

        assertTrue(vm.uiState.value.pinnedKeyLiftIds.contains(10L))
    }

    @Test
    fun `resolveBodyweight catches repository exception safely`() {
        coEvery { analyticsRepository.getBodyweightOn(any()) } throws RuntimeException("DB error")
        val vm = createVm()
        dispatcher.scheduler.runCurrent()

        vm.openBodyweightSheet()
        dispatcher.scheduler.runCurrent()

        val sheet = vm.uiState.value.bodyweightSheet
        assertNotNull(sheet)
        assertFalse(sheet!!.isResolving)
    }

    @Test
    fun `logBodyweight catches repository exception safely`() {
        coEvery { analyticsRepository.logBodyweight(any(), any()) } throws RuntimeException("DB error")
        val vm = createVm()
        dispatcher.scheduler.runCurrent()

        vm.openBodyweightSheet()
        dispatcher.scheduler.runCurrent()

        vm.logBodyweight(82.0)
        dispatcher.scheduler.runCurrent()

        assertNotNull(vm.uiState.value)
        assertFalse(vm.uiState.value.bodyweightSheet!!.isSaving)
        assertEquals("Could not save bodyweight. Please try again.", vm.uiState.value.bodyweightConfirmation)
    }

    @Test
    fun `logBodyweight ignores duplicate taps while saving`() {
        val gate = CompletableDeferred<Unit>()
        coEvery { analyticsRepository.logBodyweight(any(), any()) } coAnswers { gate.await() }
        val vm = createVm()
        dispatcher.scheduler.runCurrent()

        vm.openBodyweightSheet()
        dispatcher.scheduler.runCurrent()
        vm.logBodyweight(82.0)
        vm.logBodyweight(83.0)

        assertTrue(vm.uiState.value.bodyweightSheet!!.isSaving)
        gate.complete(Unit)
        dispatcher.scheduler.runCurrent()

        coVerify(exactly = 1) { analyticsRepository.logBodyweight(today, 82.0) }
        coVerify(exactly = 0) { analyticsRepository.logBodyweight(today, 83.0) }
    }

    @Test
    fun `loadPrs fetches weigh-ins and passes to PrCalculator`() {
        val testDate = LocalDate.of(2026, 3, 1)
        val rawSets = listOf(
            PrCalculator.SetRow(
                exerciseId = 1L,
                date = testDate,
                weight = 100.0,
                reps = 5,
                rpe = 8.0f
            )
        )
        val weighIns = listOf(
            BodyweightReading(date = testDate, kg = 80.0f)
        )
        coEvery { analyticsRepository.getSetRowsForPrs() } returns rawSets
        every { analyticsRepository.getBodyweightInRange(any(), any()) } returns flowOf(weighIns)

        createVm()
        dispatcher.scheduler.runCurrent()

        coVerify { analyticsRepository.getBodyweightInRange(LocalDate.MIN, any()) }
    }

    @Test
    fun `key lift relative trend uses bodyweight carry-forward within 7 days`() {
        val liftDate = LocalDate.of(2026, 3, 2)
        val bwDate = LocalDate.of(2026, 2, 26)
        val weighIns = listOf(BodyweightReading(date = bwDate, kg = 80.0f))
        val rawSets = listOf(
            RawPrSet(
                exerciseId = 1L,
                exerciseName = "Bench Press",
                weight = 100.0,
                reps = 5,
                rpe = 8.0f,
                date = liftDate,
                setNumber = 1
            )
        )

        every { userPreferencesRepository.getPinnedKeyLiftIds() } returns flowOf(setOf(1L))
        coEvery { analyticsRepository.getRawPrSetsForExercises(listOf(1L)) } returns rawSets
        every { analyticsRepository.getBodyweightInRange(any(), any()) } returns flowOf(weighIns)

        val vm = createVm()
        dispatcher.scheduler.runCurrent()

        val keyLift = vm.uiState.value.keyLifts.firstOrNull { it.exerciseId == 1L }
        assertNotNull(keyLift)
        assertFalse(keyLift!!.relativeTrend.series.isEmpty())
        val expectedE1rm = OneRMCalculator.estimate1RM(100.0, 5, 8.0f).toFloat()
        assertEquals(expectedE1rm / 80.0f, keyLift.relativeTrend.series.single(), 0.01f)
    }

    @Test
    fun `All period uses ALL_HISTORY_START_DATE and computes frequency from first logged session`() {
        clockDate = LocalDate.of(2026, 10, 29)
        every { analyticsRepository.getSessionsPerDay(ALL_HISTORY_START_DATE, clockDate) } returns flowOf(
            mapOf(
                clockDate.minusDays(13) to 1,
                clockDate.minusDays(6) to 1,
                clockDate to 1
            )
        )

        val vm = createVm()
        assertEquals(ALL_HISTORY_START_DATE, vm.windowStart(ChartPeriod.ALL))

        vm.onEvent(AnalyticsEvent.SelectPeriod(ChartPeriod.ALL))
        dispatcher.scheduler.runCurrent()

        val freq = vm.uiState.value.frequency!!
        assertEquals(3, freq.sessions)
        assertEquals(14, freq.daysElapsed)
        assertEquals(1.5f, freq.sessionsPerWeek, 0.01f)
    }

    @Test
    fun `deleteBodyweight removes entry, stores undo, and undoDeleteBodyweight restores it`() {
        val entryDate = today.minusDays(1)
        val initialHistory = listOf(
            BodyweightReading(entryDate, 81.5f),
            BodyweightReading(today, 82.0f)
        )
        var currentHistory = initialHistory
        every { analyticsRepository.getBodyweightInRange(any(), any()) } coAnswers { flowOf(currentHistory) }
        coEvery { analyticsRepository.getBodyweightOn(today) } returns 82.0
        coEvery { analyticsRepository.getLatestWeighIn(today) } returns BodyweightReading(today, 82.0f)
        coEvery { analyticsRepository.deleteBodyweight(entryDate) } coAnswers {
            currentHistory = listOf(BodyweightReading(today, 82.0f))
        }
        coEvery { analyticsRepository.logBodyweight(entryDate, 81.5) } coAnswers {
            currentHistory = initialHistory
        }

        val vm = createVm()
        vm.openBodyweightSheetWithHint("Log a weigh-in to unlock ×BW relative strength")
        dispatcher.scheduler.runCurrent()

        assertEquals("Log a weigh-in to unlock ×BW relative strength", vm.uiState.value.bodyweightSheet?.unlockHint)
        assertEquals(2, vm.uiState.value.bodyweightSheet?.history?.size)

        vm.deleteBodyweight(entryDate)
        dispatcher.scheduler.runCurrent()

        coVerify(exactly = 1) { analyticsRepository.deleteBodyweight(entryDate) }
        assertEquals(BodyweightReading(entryDate, 81.5f), vm.uiState.value.bodyweightSheet?.lastDeleted)
        assertEquals(1, vm.uiState.value.bodyweightSheet?.history?.size)

        vm.undoDeleteBodyweight()
        dispatcher.scheduler.runCurrent()

        coVerify(exactly = 1) { analyticsRepository.logBodyweight(entryDate, 81.5) }
        assertNull(vm.uiState.value.bodyweightSheet?.lastDeleted)
        assertEquals(2, vm.uiState.value.bodyweightSheet?.history?.size)
    }

    @Test
    fun `SavedStateHandle persists and restores period, lens, and custom range across process death`() {
        val handle = SavedStateHandle()
        val vm = createVm(handle)
        val customFrom = today.minusDays(20)
        val customTo = today.minusDays(2)

        vm.onEvent(AnalyticsEvent.SelectPeriod(ChartPeriod.LAST_4_WEEKS))
        vm.onEvent(AnalyticsEvent.SelectLens(ProgressLens.VOLUME))
        vm.onEvent(AnalyticsEvent.SelectCustomRange(customFrom, customTo))
        dispatcher.scheduler.runCurrent()

        val restored = createVm(handle)
        dispatcher.scheduler.runCurrent()

        assertEquals(ChartPeriod.LAST_4_WEEKS, restored.uiState.value.selectedPeriod)
        assertEquals(ProgressLens.VOLUME, restored.uiState.value.selectedLens)
        assertEquals(customFrom to customTo, restored.uiState.value.customRange)

        restored.onEvent(AnalyticsEvent.SelectPeriod(ChartPeriod.LAST_6_MONTHS))
        dispatcher.scheduler.runCurrent()
        assertNull(restored.uiState.value.customRange)
        assertEquals(ChartPeriod.LAST_6_MONTHS, restored.uiState.value.selectedPeriod)
    }

    @Test
    fun `Volume lens computes integer sets per week from primary-only getMuscleVolume and effective targets`() {
        val program = ProgramTemplate(
            id = 1L,
            name = "Strength",
            isActive = true,
            isDraft = false,
            blockType = BlockType.ACCUMULATION.name,
            weekInBlock = 1
        )
        every { trainingProgramRepository.getActiveProgramFlow() } returns flowOf(program)
        every { muscleGroupTargetRepository.getAllTargetsFlow() } returns flowOf(
            mapOf(MuscleGroup.CHEST to 10)
        )
        every { userPreferencesRepository.userPreferencesFlow } returns flowOf(
            UserPreferences(
                startDate = null,
                nextWorkoutIndex = 0,
                hasSeenAiDisclaimer = false,
                hiddenMuscleGroups = setOf(MuscleGroup.CALVES)
            )
        )
        every { analyticsRepository.getMuscleVolume(any(), any()) } returns flowOf(
            listOf(
                MuscleVolumeStats(MuscleGroup.CHEST, hardSets = 132, totalSets = 140, volume = 12000.0),
                MuscleVolumeStats(MuscleGroup.BACK, hardSets = 120, totalSets = 130, volume = 11000.0)
            )
        )

        val vm = createVm()
        dispatcher.scheduler.runCurrent()

        val rows = vm.uiState.value.muscleVolumeRows
        assertTrue(rows.none { it.muscleGroup == MuscleGroup.CALVES })
        val chest = rows.first { it.muscleGroup == MuscleGroup.CHEST }
        // 132 hard sets / 12 weeks = 11/wk; baseline 10 * 1.10 Accumulation w1 = 11 -> IN_BAND.
        assertEquals(11, chest.loggedSetsPerWeek)
        assertEquals(11, chest.targetWeeklySets)
        assertEquals(132, chest.totalHardSets)
        assertEquals(VolumeRowStatus.IN_BAND, chest.status)
    }

    @Test
    fun `Recovery lens aggregates check-in fields and stays empty when zero surveys logged`() {
        val emptyVm = createVm()
        dispatcher.scheduler.runCurrent()
        assertTrue(emptyVm.uiState.value.recoverySummary.checkIns.isEmpty())
        assertNull(emptyVm.uiState.value.recoverySummary.avgSleep)

        every { loggingRepository.getAllCompletedWorkouts() } returns flowOf(
            listOf(
                PlannedWorkout(
                    id = 1L,
                    scheduledDate = today.minusDays(5),
                    programId = 1L,
                    dayId = 1L,
                    dayType = "Upper",
                    isCompleted = true,
                    sleepQuality = 4,
                    lifeStress = 2,
                    sessionFatigueRating = 8.0f
                ),
                PlannedWorkout(
                    id = 2L,
                    scheduledDate = today.minusDays(2),
                    programId = 1L,
                    dayId = 2L,
                    dayType = "Lower",
                    isCompleted = true,
                    sleepQuality = 3,
                    lifeStress = 4,
                    sessionFatigueRating = 7.0f
                )
            )
        )
        val populatedVm = createVm()
        dispatcher.scheduler.runCurrent()
        val summary = populatedVm.uiState.value.recoverySummary
        assertEquals(2, summary.checkIns.size)
        assertEquals(3.5f, summary.avgSleep!!, 0.01f)
        assertEquals(3.0f, summary.avgStress!!, 0.01f)
        assertEquals(7.5f, summary.avgSessionFatigue!!, 0.01f)
    }

    @Test
    fun `Overview stats compute avgRpe and streakWeeks`() {
        every { analyticsRepository.getRpeSamples(any(), any()) } returns flowOf(
            listOf(
                RpeSample(today.minusDays(3), 8.0f, 8.0f),
                RpeSample(today.minusDays(1), 9.0f, 8.5f),
                RpeSample(today, null, 8.0f)
            )
        )
        every { analyticsRepository.getSessionsPerDay(any(), any()) } returns flowOf(
            mapOf(
                today to 1,
                today.minusWeeks(1) to 1,
                today.minusWeeks(2) to 1
            )
        )

        val vm = createVm()
        dispatcher.scheduler.runCurrent()

        assertEquals(3, vm.uiState.value.hardSets)
        assertEquals(8.5f, vm.uiState.value.avgRpe!!, 0.01f)
        assertEquals(3, vm.uiState.value.streakWeeks)
    }
}
