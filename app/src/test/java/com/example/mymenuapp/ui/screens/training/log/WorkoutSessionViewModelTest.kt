package com.example.mymenuapp.ui.screens.training.log

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import com.example.mymenuapp.data.local.ExerciseDao
import com.example.mymenuapp.data.local.ProgramDao
import com.example.mymenuapp.data.models.DayLabel
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.ExerciseSlot
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.WorkoutDayTemplate
import com.example.mymenuapp.data.repository.AnalyticsRepository
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.LoggingRepository
import com.example.mymenuapp.data.repository.MuscleGroupTargetRepository
import com.example.mymenuapp.data.repository.ProgramRepository
import com.example.mymenuapp.data.repository.SessionStats
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.data.repository.UserPreferences
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.data.repository.WorkoutRepository
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.domain.RotationCalculator
import com.example.mymenuapp.domain.TimerManager
import com.example.mymenuapp.domain.TimeSource
import com.example.mymenuapp.testutil.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** Numpad/active-input paths operate on pure state, so they need no page cache or DB. */
class WorkoutSessionViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val loggingRepository = mockk<LoggingRepository>(relaxed = true)
    private val userPrefsRepository = mockk<UserPreferencesRepository>(relaxed = true)
    private val trainingProgramRepository = mockk<TrainingProgramRepository>(relaxed = true)
    private val exerciseRepository = mockk<ExerciseRepository>(relaxed = true)
    private val programRepository = mockk<ProgramRepository>(relaxed = true)
    private val targetRepository = mockk<MuscleGroupTargetRepository>(relaxed = true)
    private val analyticsRepository = mockk<AnalyticsRepository>(relaxed = true)
    private val workoutRepository = mockk<WorkoutRepository>(relaxed = true)
    private val timerManager = mockk<TimerManager>(relaxed = true)
    private val context = mockk<Context>(relaxed = true)

    private val activeProgram = MutableStateFlow<ProgramTemplate?>(null)
    private val latestCompletedWorkoutId = MutableStateFlow<Long?>(null)

    /** Settable wall clock, so midnight can be crossed without touching the machine's clock. */
    private class AdjustableTimeSource(var wallClock: Long) : TimeSource {
        override fun elapsedRealtimeMs() = 0L
        override fun wallClockMs() = wallClock
    }

    private fun wallClockAt(localDateTime: String): Long =
        LocalDateTime.parse(localDateTime)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

    private val clock = AdjustableTimeSource(wallClockAt("2026-10-28T12:00:00"))

    /** Survives a rebuilt ViewModel in the same test, the way the real handle survives process death. */
    private val savedStateHandle = SavedStateHandle()

    private lateinit var viewModel: WorkoutSessionViewModel

    /** Field-held so the finish test can put a page in the cache; see `WorkoutSessionPageTest`. */
    private val pageLoader = FakeWorkoutPageLoader()

    /** Stands in for the screen; `scaffoldUiState` is `WhileSubscribed` and runs nothing alone. */
    private val collectors = CoroutineScope(testDispatcher)

    @After
    fun tearDownCollectors() {
        collectors.cancel()
    }

    /** Runs what is queued now, without moving the clock into `init`'s midnight loop (rule 27). */
    private fun settle() = testDispatcher.scheduler.runCurrent()

    /** Advances past the picker search's 250ms debounce, then drains what it queued (rule 27-safe). */
    private fun settleSearch() {
        testDispatcher.scheduler.advanceTimeBy(250)
        testDispatcher.scheduler.runCurrent()
    }

    @Before
    fun setUp() {
        every { userPrefsRepository.userPreferencesFlow } returns flowOf(
            UserPreferences(
                startDate = null,
                nextWorkoutIndex = 0,
                hasSeenAiDisclaimer = false
            )
        )
        every { userPrefsRepository.getSessionStart() } returns flowOf(null)
        every { userPrefsRepository.getExerciseRestSeconds(any()) } returns flowOf(null)
        every { userPrefsRepository.observeAllExerciseRestSeconds() } returns flowOf(emptyMap())
        every { targetRepository.getAllTargetsFlow() } returns flowOf(emptyMap())
        every { trainingProgramRepository.getActiveProgramFlow() } returns activeProgram
        every { trainingProgramRepository.getWorkoutDaysForProgram(any()) } returns flowOf(emptyList())
        every { analyticsRepository.getMuscleVolume(any(), any()) } returns flowOf(emptyList())
        every { timerManager.timerState } returns MutableStateFlow(com.example.mymenuapp.domain.TimerState())
        every { loggingRepository.observeLatestCompletedWorkoutId() } returns latestCompletedWorkoutId
        coEvery { loggingRepository.getNextScheduledDayId() } returns null

        viewModel = buildViewModel()
    }

    /** Built after the per-test stubs, because `init` reads the session start immediately. */
    private fun buildViewModel() = WorkoutSessionViewModel(
        loggingRepository, userPrefsRepository, trainingProgramRepository,
        exerciseRepository, programRepository, targetRepository, analyticsRepository,
        workoutRepository, pageLoader, timerManager,
        Json { ignoreUnknownKeys = true }, context,
        testDispatcher, testDispatcher, testDispatcher,
        clock, savedStateHandle
    )

    private fun activateWeightInput(initialValue: String = "100") {
        viewModel.setActiveInput(1L, 10L, AdjustType.WEIGHT, initialValue)
    }

    @Test
    fun `a planned future day and a completed day keep different label status`() {
        val plannedDate = LocalDate.of(2026, 10, 21)
        val completedDate = LocalDate.of(2026, 10, 20)
        coEvery { analyticsRepository.getDayLabelsInRange(any(), any()) } returns mapOf(
            plannedDate to DayLabel("Upper 3 - Speed", isCompleted = false),
            completedDate to DayLabel("Lower 1", isCompleted = true)
        )

        viewModel.preloadDates(setOf(plannedDate, completedDate))
        settle()

        val labels = viewModel.state.value.dayLabels
        assertEquals(DayLabel("Upper 3 - Speed", isCompleted = false), labels[plannedDate])
        assertEquals(DayLabel("Lower 1", isCompleted = true), labels[completedDate])
    }

    // ── setting / clearing the active input ─────────────────────────

    @Test
    fun `creating a session from a template labels the date from the loaded page`() {
        val day = LocalDate.of(2026, 10, 21)
        pageLoader.givePage(testPage(day))
        coEvery {
            loggingRepository.createSessionFromTemplate(any(), any(), any(), any())
        } returns LoggingRepository.CreateSessionResult.Success(workoutId = 1L)

        viewModel.requestCreateWorkoutFromTemplate(templateDayId = 1L, date = day)
        settle()

        assertEquals(DayLabel("PUSH", isCompleted = false), viewModel.state.value.dayLabels[day])
    }

    @Test
    fun `deleting a workout still drops the label the page put there`() {
        val day = LocalDate.of(2026, 10, 20)
        pageLoader.givePage(testPage(day))
        viewModel.preloadDates(setOf(day))
        settle()
        assertEquals(DayLabel("PUSH", isCompleted = false), viewModel.state.value.dayLabels[day])

        viewModel.deleteWorkout(day)
        settle()

        assertNull(viewModel.state.value.dayLabels[day])
    }

    @Test
    fun `resume drops off-screen pages and rebuilds the visible one from the database`() {
        val day = LocalDate.of(2026, 3, 4)
        val offScreen = day.minusDays(5)
        val strategy = ProgressionStrategy.RpeAuto(
            targetReps = 5, targetRpe = 8f, backoffPercentage = 0.85f,
            backoffSetCount = 2, smallestIncrementKg = 2.5f
        )
        pageLoader.givePage(testPage(day))
        pageLoader.givePage(testPage(offScreen))
        viewModel.setCurrentPageDate(day)
        viewModel.preloadDates(setOf(day, offScreen))
        settle()
        pageLoader.caches.putTemplates(mapOf(10L to Exercise(id = 10L, name = "Bench Press")))
        pageLoader.caches.putPersonalRecords(1L, mapOf(10L to 140.0))
        pageLoader.caches.putParsedStrategy("live", strategy)
        pageLoader.caches.assignClientId(100L, "keep")
        pageLoader.givePage(testPage(day, exercises = listOf(testExercise(name = "Incline Press"))))

        viewModel.onResume()
        settle()

        assertNull(
            "an off-screen page must not keep serving stale exercise data",
            viewModel.state.value.pageCache[offScreen]
        )
        assertEquals(
            "Incline Press",
            viewModel.state.value.pageCache[day]?.exercises?.single()?.template?.name
        )
        assertTrue(
            "a renamed exercise must be fetched again after an edit or restore",
            pageLoader.caches.templateSnapshot().isEmpty()
        )
        assertEquals(0.0, pageLoader.caches.personalRecord(1L, 10L), 0.001)
        assertNotNull("the strategy cache survives a refresh", pageLoader.caches.parsedStrategy("live"))
        assertEquals("keep", pageLoader.caches.clientIdFor(100L))
    }

    @Test
    fun `activating an input records the target and defaults the weight increment to 2·5kg`() {
        // No page cache is loaded, so there is no exercise template to read a preferred
        // increment from — it must fall back rather than crash or read as zero.
        viewModel.setActiveInput(exerciseId = 1L, setId = 10L, type = AdjustType.WEIGHT, initialValue = "100")

        val input = viewModel.activeInput.value!!
        assertEquals(1L, input.exerciseId)
        assertEquals(10L, input.setId)
        assertEquals(AdjustType.WEIGHT, input.type)
        assertEquals("100", input.currentValue)
        assertEquals(2.5, input.weightIncrement, 0.0)
        assertTrue(input.isFirstKeystroke)
    }

    @Test
    fun `clearing the active input drops it entirely`() {
        activateWeightInput()

        viewModel.clearActiveInput()

        assertNull(viewModel.activeInput.value)
    }

    // ── committing on cell switch (LOGIC-001) ───────────────────────

    private fun pageWithOneSet(day: LocalDate) {
        pageLoader.givePage(
            testPage(day, exercises = listOf(testExercise(sets = listOf(testSet(id = 1000L)))))
        )
        viewModel.setCurrentPageDate(day)
        viewModel.preloadDates(setOf(day))
        settle()
    }

    @Test
    fun `switching to another field on the same set commits the typed weight`() {
        val day = LocalDate.of(2026, 3, 4)
        pageWithOneSet(day)

        viewModel.setActiveInput(100L, 1000L, AdjustType.WEIGHT, "")
        "102.5".forEach { viewModel.onNumpadKeyPress(it.toString()) }
        viewModel.setActiveInput(100L, 1000L, AdjustType.REPS, "5")

        assertEquals(
            102.5,
            viewModel.state.value.pageCache[day]!!.exercises.single().sets.single().weight,
            0.001
        )
        assertEquals(AdjustType.REPS, viewModel.activeInput.value!!.type)
    }

    @Test
    fun `re-tapping the same field keeps the typed digits instead of resetting them`() {
        // The digits are not committed by a re-tap, so throwing them away would lose them silently.
        val day = LocalDate.of(2026, 3, 4)
        pageWithOneSet(day)

        viewModel.setActiveInput(100L, 1000L, AdjustType.WEIGHT, "")
        "102.5".forEach { viewModel.onNumpadKeyPress(it.toString()) }
        viewModel.setActiveInput(100L, 1000L, AdjustType.WEIGHT, "100")

        assertEquals(
            100.0,
            viewModel.state.value.pageCache[day]!!.exercises.single().sets.single().weight,
            0.001
        )
        assertEquals("102.5", viewModel.activeInput.value!!.currentValue)
    }

    // ── numpad keystrokes ───────────────────────────────────────────

    @Test
    fun `the first keystroke REPLACES the prefilled value rather than appending to it`() {
        // This is the core tired-brain affordance: tapping a set showing 100kg and typing
        // "8" must mean 8, not 1008.
        activateWeightInput("100")

        viewModel.onNumpadKeyPress("8")

        assertEquals("8", viewModel.activeInput.value!!.currentValue)
        assertFalse(viewModel.activeInput.value!!.isFirstKeystroke)
    }

    @Test
    fun `subsequent keystrokes append`() {
        activateWeightInput("100")

        viewModel.onNumpadKeyPress("8")
        viewModel.onNumpadKeyPress("5")

        assertEquals("85", viewModel.activeInput.value!!.currentValue)
    }

    @Test
    fun `a second decimal point is rejected instead of producing an unparseable value`() {
        activateWeightInput("100")
        viewModel.onNumpadKeyPress("8")
        viewModel.onNumpadKeyPress(".")
        viewModel.onNumpadKeyPress("5")

        viewModel.onNumpadKeyPress(".")

        assertEquals("8.5", viewModel.activeInput.value!!.currentValue)
    }

    @Test
    fun `a leading decimal point is allowed as the first keystroke`() {
        activateWeightInput("100")

        viewModel.onNumpadKeyPress(".")

        assertEquals(".", viewModel.activeInput.value!!.currentValue)
    }

    @Test
    fun `keystrokes with no active input are ignored`() {
        viewModel.onNumpadKeyPress("5")

        assertNull(viewModel.activeInput.value)
    }

    // ── backspace ───────────────────────────────────────────────────

    @Test
    fun `backspace removes the last character`() {
        activateWeightInput("100")
        viewModel.onNumpadKeyPress("8")
        viewModel.onNumpadKeyPress("5")

        viewModel.onNumpadBackspace()

        assertEquals("8", viewModel.activeInput.value!!.currentValue)
    }

    @Test
    fun `backspacing to empty re-arms the first-keystroke replace behaviour`() {
        // Otherwise the next digit would append to an empty string but leave the field in
        // "already typing" mode, which matters if the user then backs out and retypes.
        activateWeightInput("100")
        viewModel.onNumpadKeyPress("8")

        viewModel.onNumpadBackspace()

        val input = viewModel.activeInput.value!!
        assertEquals("", input.currentValue)
        assertTrue(input.isFirstKeystroke)
    }

    @Test
    fun `backspace on an already-empty value is a no-op`() {
        viewModel.setActiveInput(1L, 10L, AdjustType.WEIGHT, "")

        viewModel.onNumpadBackspace()

        assertEquals("", viewModel.activeInput.value!!.currentValue)
    }

    // ── context +/- stepping ────────────────────────────────────────

    @Test
    fun `weight steps by the increment`() {
        activateWeightInput("100")

        viewModel.onContextAdd()

        assertEquals("102.5", viewModel.activeInput.value!!.currentValue)
    }

    @Test
    fun `an empty weight steps from the weight the row shows, not the slot target`() {
        val day = LocalDate.of(2026, 3, 4)
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    testExercise(
                        sets = listOf(testSet(id = 1000L, weight = 0.0)),
                        suggestedWeight = 60.0
                    )
                )
            )
        )
        viewModel.setCurrentPageDate(day)
        viewModel.preloadDates(setOf(day))
        settle()
        viewModel.setActiveInput(100L, 1000L, AdjustType.WEIGHT, "")

        viewModel.onContextAdd()

        assertEquals("62.5", viewModel.activeInput.value!!.currentValue)
    }

    @Test
    fun `reps step by whole numbers and render without a decimal`() {
        viewModel.setActiveInput(1L, 10L, AdjustType.REPS, "8")

        viewModel.onContextAdd()

        assertEquals("9", viewModel.activeInput.value!!.currentValue)
    }

    @Test
    fun `RPE steps by the 0·5 domain convention`() {
        viewModel.setActiveInput(1L, 10L, AdjustType.RPE, "8")

        viewModel.onContextAdd()

        assertEquals("8.5", viewModel.activeInput.value!!.currentValue)
    }

    @Test
    fun `stepping down subtracts the same increment`() {
        activateWeightInput("100")

        viewModel.onContextSub()

        assertEquals("97.5", viewModel.activeInput.value!!.currentValue)
    }

    @Test
    fun `stepping below zero clamps at zero rather than going negative`() {
        activateWeightInput("1")

        viewModel.onContextSub()

        assertEquals("0", viewModel.activeInput.value!!.currentValue)
    }

    @Test
    fun `a whole-number weight renders without a trailing decimal`() {
        activateWeightInput("97.5")

        viewModel.onContextAdd()

        assertEquals("100", viewModel.activeInput.value!!.currentValue)
    }

    @Test
    fun `steppers clamp weight, reps, and RPE to valid bounds and format without thousands separator`() {
        activateWeightInput("499")
        viewModel.onContextAdd()
        assertEquals("500", viewModel.activeInput.value!!.currentValue)

        viewModel.clearActiveInput()
        viewModel.setActiveInput(1L, 10L, AdjustType.REPS, "1")
        viewModel.onContextSub()
        assertEquals("1", viewModel.activeInput.value!!.currentValue)

        viewModel.clearActiveInput()
        viewModel.setActiveInput(1L, 10L, AdjustType.RPE, "1")
        viewModel.onContextSub()
        assertEquals("1", viewModel.activeInput.value!!.currentValue)
        viewModel.clearActiveInput()
        viewModel.setActiveInput(1L, 10L, AdjustType.RPE, "10")
        viewModel.onContextAdd()
        assertEquals("10", viewModel.activeInput.value!!.currentValue)

        assertEquals("1002.5", displayedText(1002.5, AdjustType.WEIGHT))
    }

    @Test
    fun `stepping marks the value as typed, so the next keystroke appends instead of replacing`() {
        activateWeightInput("100")

        viewModel.onContextAdd()

        assertFalse(viewModel.activeInput.value!!.isFirstKeystroke)
    }

    @Test
    fun `stepping with no active input does nothing`() {
        viewModel.onContextAdd()
        viewModel.onContextSub()

        assertNull(viewModel.activeInput.value)
    }

    // ── commit ──────────────────────────────────────────────────────

    @Test
    fun `committing always clears the active input, even when the page is not cached`() {
        // Guards against the numpad staying stuck open if the commit target has gone away.
        activateWeightInput("100")

        viewModel.commitActiveInput(LocalDate.of(2026, 1, 1))

        assertNull(viewModel.activeInput.value)
    }

    // K3:BUG-01 / R7:LOGIC-002
    @Test
    fun `switching day commits an open numpad on the day being left`() {
        val previous = LocalDate.of(2026, 3, 4)
        val next = previous.plusDays(1)
        pageLoader.givePage(
            testPage(
                previous,
                exercises = listOf(
                    testExercise(sets = listOf(testSet(id = 1000L, weight = 100.0)))
                )
            )
        )
        viewModel.setCurrentPageDate(previous)
        viewModel.preloadDates(setOf(previous))
        settle()
        viewModel.setActiveInput(100L, 1000L, AdjustType.WEIGHT, "120")

        viewModel.setCurrentPageDate(next)
        settle()

        assertNull(viewModel.activeInput.value)
        assertEquals(
            120.0,
            viewModel.state.value.pageCache[previous]!!.exercises.single().sets.single().weight,
            0.001
        )
    }

    // LOGIC-026: the process can be killed while stopped, so ON_STOP commits what was typed.
    @Test
    fun `stopping the screen commits the typed value so process death cannot lose it`() {
        val day = LocalDate.of(2026, 3, 4)
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    testExercise(sets = listOf(testSet(id = 1000L, weight = 100.0)))
                )
            )
        )
        viewModel.setCurrentPageDate(day)
        viewModel.preloadDates(setOf(day))
        settle()
        viewModel.setActiveInput(100L, 1000L, AdjustType.WEIGHT, "120")

        viewModel.onScreenStopped()
        settle()

        assertNull(viewModel.activeInput.value)
        assertEquals(
            120.0,
            viewModel.state.value.pageCache[day]!!.exercises.single().sets.single().weight,
            0.001
        )
        coVerify { loggingRepository.updateSetAtomically(1000L, 120.0, any(), any()) }
    }

    @Test
    fun `Done commits weights with and without decimals and refuses one above 500 kg`() {
        val day = LocalDate.of(2026, 3, 4)
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    testExercise(
                        sets = listOf(
                            testSet(id = 1000L, setNumber = 1, weight = 900.0),
                            testSet(id = 1001L, setNumber = 2, weight = 900.0)
                        )
                    )
                )
            )
        )
        viewModel.setCurrentPageDate(day)
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.setActiveInput(100L, 1000L, AdjustType.WEIGHT, "1000")
        viewModel.commitActiveInput(day)
        settle()
        viewModel.setActiveInput(100L, 1001L, AdjustType.WEIGHT, "450.5")
        viewModel.commitActiveInput(day)
        settle()

        val sets = viewModel.state.value.pageCache[day]!!.exercises.single().sets
        assertEquals("1000 kg is an echo error: the row keeps its weight", 900.0, sets.first { it.id == 1000L }.weight, 0.001)
        assertEquals(450.5, sets.first { it.id == 1001L }.weight, 0.001)
        coVerify(exactly = 0) { loggingRepository.updateSetAtomically(1000L, any(), any(), any()) }
        coVerify { loggingRepository.updateSetAtomically(1001L, 450.5, any(), any()) }
    }

    @Test
    fun `Next commits a weight with decimals, refuses one above 500 kg and moves to reps`() {
        val day = LocalDate.of(2026, 3, 4)
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    testExercise(
                        sets = listOf(
                            testSet(id = 1000L, setNumber = 1, weight = 900.0),
                            testSet(id = 1001L, setNumber = 2, weight = 900.0)
                        )
                    )
                )
            )
        )
        viewModel.setCurrentPageDate(day)
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.setActiveInput(100L, 1000L, AdjustType.WEIGHT, "1000")
        viewModel.onNumpadNext(day)
        settle()
        assertEquals(AdjustType.REPS, viewModel.activeInput.value!!.type)

        viewModel.setActiveInput(100L, 1001L, AdjustType.WEIGHT, "450.5")
        viewModel.onNumpadNext(day)
        settle()

        val sets = viewModel.state.value.pageCache[day]!!.exercises.single().sets
        assertEquals("1000 kg is an echo error: the row keeps its weight", 900.0, sets.first { it.id == 1000L }.weight, 0.001)
        assertEquals(450.5, sets.first { it.id == 1001L }.weight, 0.001)
        assertEquals(AdjustType.REPS, viewModel.activeInput.value!!.type)
    }

    // ── exercise picker ─────────────────────────────────────────────

    private fun exercise(
        id: Long,
        name: String,
        muscle: MuscleGroup = MuscleGroup.CHEST,
        equipment: EquipmentType? = EquipmentType.BARBELL,
        brand: String? = null
    ) = Exercise(
        id = id,
        name = name,
        primaryMuscles = listOf(muscle),
        equipment = equipment,
        brand = brand
    )

    // Pickeren læser nu ExerciseWithMeta, ikke Exercise: samme øvelser, plus de tre
    // præstationskolonner swap-arkets "Last: …"-linje bruger.
    private fun stubPickerLibrary(vararg exercises: Exercise) {
        coEvery { exerciseRepository.getAllExercisesWithPerformance() } returns
                exercises.map { ExerciseDao.ExerciseWithMeta(it, lastWeight = null, lastReps = null) }
    }

    @Test
    fun `a blank picker query returns the whole library, grouped by primary muscle`() {
        stubPickerLibrary(
            exercise(1L, "Bench Press", MuscleGroup.CHEST),
            exercise(2L, "Squat", MuscleGroup.QUADS)
        )

        viewModel.filterExercisePicker("")
        settleSearch()

        val results = viewModel.state.value.exercisePickerResults
        assertEquals(1, results[MuscleGroup.CHEST]?.size)
        assertEquals(1, results[MuscleGroup.QUADS]?.size)
    }

    @Test
    fun `the picker matches on exercise name, case-insensitively`() {
        stubPickerLibrary(
            exercise(1L, "Bench Press"),
            exercise(2L, "Squat", MuscleGroup.QUADS)
        )

        viewModel.filterExercisePicker("bench")
        settleSearch()

        val all = viewModel.state.value.exercisePickerResults.values.flatten()
        assertEquals(listOf("Bench Press"), all.map { it.exercise.name })
    }

    @Test
    fun `the picker also matches on brand, equipment, and muscle name`() {
        stubPickerLibrary(
            exercise(1L, "Press", brand = "Rogue"),
            exercise(2L, "Curl", equipment = EquipmentType.CABLE, muscle = MuscleGroup.BICEPS),
            exercise(3L, "Extension", muscle = MuscleGroup.TRICEPS, equipment = null)
        )

        viewModel.filterExercisePicker("rogue")
        settleSearch()
        assertEquals(listOf("Press"), viewModel.state.value.exercisePickerResults.values.flatten().map { it.exercise.name })

        viewModel.filterExercisePicker("cable")
        settleSearch()
        assertEquals(listOf("Curl"), viewModel.state.value.exercisePickerResults.values.flatten().map { it.exercise.name })

        viewModel.filterExercisePicker("triceps")
        settleSearch()
        assertEquals(listOf("Extension"), viewModel.state.value.exercisePickerResults.values.flatten().map { it.exercise.name })
    }

    @Test
    fun `picker query whitespace is trimmed before matching`() {
        stubPickerLibrary(exercise(1L, "Bench Press"))

        viewModel.filterExercisePicker("   bench   ")
        settleSearch()

        assertEquals(1, viewModel.state.value.exercisePickerResults.values.flatten().size)
    }

    @Test
    fun `the raw query is kept in state so the search field keeps showing what was typed`() {
        stubPickerLibrary(exercise(1L, "Bench Press"))

        viewModel.filterExercisePicker("  bench  ")
        settleSearch()

        assertEquals("  bench  ", viewModel.state.value.exercisePickerQuery)
    }

    @Test
    fun `exercises with no primary muscle are grouped under CORE`() {
        stubPickerLibrary(Exercise(id = 1L, name = "Farmer's Carry", primaryMuscles = emptyList()))

        viewModel.filterExercisePicker("")
        settleSearch()

        assertEquals(1, viewModel.state.value.exercisePickerResults[MuscleGroup.CORE]?.size)
    }

    @Test
    fun `toggling picker selection adds then removes an id`() {
        viewModel.toggleExercisePicker(5L)
        assertEquals(setOf(5L), viewModel.state.value.exercisePickerSelected)

        viewModel.toggleExercisePicker(5L)

        assertTrue(viewModel.state.value.exercisePickerSelected.isEmpty())
    }

    @Test
    fun `multiple picker selections accumulate`() {
        viewModel.toggleExercisePicker(1L)
        viewModel.toggleExercisePicker(2L)

        assertEquals(setOf(1L, 2L), viewModel.state.value.exercisePickerSelected)
    }

    @Test
    fun `single-select replaces the whole selection, for the swap flow`() {
        viewModel.toggleExercisePicker(1L)
        viewModel.toggleExercisePicker(2L)

        viewModel.selectSingleExercisePicker(9L)

        assertEquals(setOf(9L), viewModel.state.value.exercisePickerSelected)
    }

    @Test
    fun `clearing the picker selection empties it`() {
        viewModel.toggleExercisePicker(1L)

        viewModel.clearExercisePickerSelection()

        assertTrue(viewModel.state.value.exercisePickerSelected.isEmpty())
    }

    // ── undo safety net ─────────────────────────────────────────────

    @Test
    fun `deleting an exercise arms the undo snackbar with the target and date`() {
        val date = LocalDate.of(2026, 1, 1)

        viewModel.deleteExercise(plannedExerciseId = 5L, date = date)

        val state = viewModel.state.value
        assertTrue(state.showUndoSnackbar)
        assertEquals(5L, state.deletedExerciseId)
        assertEquals(date, state.deletedDate)
    }

    // K3:STATE-04
    @Test
    fun `a delete reaches the screen as one event carrying the exercise`() {
        val date = LocalDate.of(2026, 3, 4)
        pageLoader.givePage(
            testPage(
                date,
                exercises = listOf(
                    testExercise(plannedId = 100L, sets = listOf(testSet(id = 1000L)))
                )
            )
        )
        viewModel.preloadDates(setOf(date))
        settle()
        var event: DeletedExerciseInfo? = null
        collectors.launch { event = viewModel.exerciseDeletedEvent.first() }
        settle()

        viewModel.deleteExercise(plannedExerciseId = 100L, date = date)
        settle()

        assertEquals("Bench Press", event?.exercise?.template?.name)
        assertEquals(0, event?.index)
        assertEquals(date, event?.date)
    }

    @Test
    fun `undoing an exercise delete restores it and disarms the snackbar`() {
        val date = LocalDate.of(2026, 1, 1)
        viewModel.deleteExercise(plannedExerciseId = 5L, date = date)

        viewModel.undoDeleteExercise()

        coVerify { loggingRepository.restoreExercise(5L) }
        val state = viewModel.state.value
        assertFalse(state.showUndoSnackbar)
        assertNull(state.deletedExerciseId)
        assertNull(state.deletedDate)
    }

    @Test
    fun `undoing with nothing pending does not call the repository`() {
        viewModel.undoDeleteExercise()

        coVerify(exactly = 0) { loggingRepository.restoreExercise(any()) }
    }

    @Test
    fun `dismissing the snackbar clears the pending undo so it cannot be triggered later`() {
        viewModel.deleteExercise(plannedExerciseId = 5L, date = LocalDate.of(2026, 1, 1))

        viewModel.dismissUndoSnackbar()

        val state = viewModel.state.value
        assertFalse(state.showUndoSnackbar)
        assertNull(state.deletedExerciseId)
        assertNull(state.deletedDate)
    }

    // `undoing a set delete with nothing pending does not restore anything` lived here until the
    // undo payload moved onto the event. There is no longer a pending-or-not field to be wrong
    // about — undoSetDelete takes its payload, so the compiler rules the case out.

    @Test
    fun `deleting a set on a page that is not cached is a no-op rather than a crash`() {
        viewModel.deleteSetWithUndo(setId = 99L, date = LocalDate.of(2026, 1, 1))

        coVerify(exactly = 0) { loggingRepository.deleteSet(any()) }
    }

    // ── simple UI state toggles ─────────────────────────────────────

    @Test
    fun `the target editor opens and closes`() {
        viewModel.openTargetEditor()
        assertTrue(viewModel.state.value.showTargetEditor)

        viewModel.closeTargetEditor()

        assertFalse(viewModel.state.value.showTargetEditor)
    }

    @Test
    fun `the finish request opens and closes`() {
        viewModel.openSurvey()
        assertTrue(viewModel.state.value.showSurvey)

        viewModel.closeSurvey()

        assertFalse(viewModel.state.value.showSurvey)
    }

    @Test
    fun `a newly completed workout recomputes the next day template`() {
        var nextDayId = 10L
        coEvery { loggingRepository.getNextScheduledDayId() } answers { nextDayId }
        activeProgram.value = ProgramTemplate(id = 7L, name = "Test Program", isActive = true)
        settle()
        assertEquals(10L, viewModel.state.value.nextDayTemplateId)

        nextDayId = 20L
        latestCompletedWorkoutId.value = 1L
        settle()

        assertEquals(20L, viewModel.state.value.nextDayTemplateId)
    }

    @Test
    fun `editing a completed session is an explicit opt-in`() {
        assertFalse(viewModel.state.value.isEditingCompletedSession)

        viewModel.setEditCompletedSession(true)

        assertTrue(viewModel.state.value.isEditingCompletedSession)
    }

    /** #128.2: Done editing must recompute the targets the corrected session wrote. */
    @Test
    fun `leaving edit mode recalculates the targets of the edited session`() {
        // Same week as today, so changing the page does not preload a week of pages.
        val day = LocalDate.of(2026, 10, 27)
        viewModel.setCurrentPageDate(day)
        viewModel.setEditCompletedSession(true)
        viewModel.setEditCompletedSession(false)
        settle()

        coVerify(exactly = 1) { loggingRepository.getWorkoutByDate(day) }
    }

    /** PSM-12: the report must not leave Edit Sets/Delete Workout reachable over the session it saved. */
    @Test
    fun `finishing a session does not leave the edit path open`() {
        val day = LocalDate.of(2026, 3, 4)
        collectors.launch { viewModel.pageCacheFlow.collect {} }
        collectors.launch { viewModel.scaffoldUiState.collect {} }
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    testExercise(
                        sets = listOf(
                            testSet(id = 1000L, weight = 100.0, reps = 5, isCompleted = true)
                        ),
                        historicalBest1RM = 100.0
                    )
                )
            )
        )
        viewModel.setCurrentPageDate(day)
        viewModel.preloadDates(setOf(day))
        settle()
        // The gate is open on a completed page that is NOT showing its report — the state a
        // session logged against the wrong date is in, and the reason the two items exist.
        viewModel.finishWorkout(day, sleep = 7, stress = 3, fatigueRating = 6f)
        settle()

        val scaffold = viewModel.scaffoldUiState.value
        assertTrue("the report is up", viewModel.state.value.isSessionFinished)
        assertTrue("the page is completed", scaffold.isCurrentPageCompleted)
        assertFalse("Edit Sets must not be offered over the report", scaffold.canEditSets)
        assertFalse("Delete Workout must not be offered over the report", scaffold.canDeleteWorkout)

        // And it cannot be reached the long way either: unlocking the session while the report
        // stands must not put the red action back on the menu.
        viewModel.setEditCompletedSession(true)
        settle()

        assertFalse(
            "unlocking under the report must not expose Delete Workout",
            viewModel.scaffoldUiState.value.canDeleteWorkout
        )

        // Dismissing the report is what reopens both — the page is still completed.
        viewModel.dismissSessionSummary()
        settle()

        val afterDismiss = viewModel.scaffoldUiState.value
        assertTrue("Edit Sets comes back off the report", afterDismiss.canEditSets)
        assertTrue("and so does Delete Workout, behind it", afterDismiss.canDeleteWorkout)
    }

    @Test
    fun `finishing skips an exercise with no completed sets when writing target updates`() {
        val day = LocalDate.of(2026, 3, 4)
        val strategyJson = Json { ignoreUnknownKeys = true }.encodeToString(
            ProgressionStrategy.serializer(),
            ProgressionStrategy.RpeAuto(
                targetRpe = 7f,
                targetReps = 5,
                backoffPercentage = 0f,
                backoffSetCount = 0,
                smallestIncrementKg = 2.5f
            )
        )

        // The unperformed exercise's strategy parses on purpose: only the completed-set guard keeps it out.
        fun exerciseWithStrategy(plannedId: Long, isCompleted: Boolean): ExerciseWithSets {
            val built = testExercise(
                plannedId = plannedId,
                sets = listOf(
                    testSet(
                        id = plannedId * 10,
                        plannedExerciseId = plannedId,
                        weight = 100.0,
                        reps = 5,
                        rpe = 7f,
                        isCompleted = isCompleted
                    )
                )
            )
            return built.copy(
                exercise = built.exercise.copy(progressionStrategyJson = strategyJson)
            )
        }

        collectors.launch { viewModel.pageCacheFlow.collect {} }
        collectors.launch { viewModel.scaffoldUiState.collect {} }
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    exerciseWithStrategy(plannedId = 100L, isCompleted = true),
                    exerciseWithStrategy(plannedId = 200L, isCompleted = false)
                )
            )
        )
        viewModel.setCurrentPageDate(day)
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.finishWorkout(day, sleep = 7, stress = 3, fatigueRating = 6f)
        settle()

        val captured = mutableListOf<List<LoggingRepository.TargetUpdate>>()
        coVerify {
            loggingRepository.completeWorkoutAndProgressTargets(
                workoutId = any(), sleep = any(), stress = any(), fatigueRating = any(),
                bodyweightKg = any(), targetUpdates = capture(captured), slotUpdates = any(),
                durationMinutes = any(), blockType = any(), weekInBlock = any(),
                sessionStartedAt = any()
            )
        }
        assertEquals(listOf(100L), captured.single().map { it.plannedExerciseId })
    }

    // ── injected clock and midnight (DATA-20) ───────────────────────

    @Test
    fun `a session started before midnight is still restored after midnight`() {
        val start = wallClockAt("2026-06-15T23:30:00")
        clock.wallClock = wallClockAt("2026-06-16T00:30:00")
        every { userPrefsRepository.getSessionStart() } returns flowOf(
            start to LocalDate.of(2026, 6, 15)
        )
        viewModel = buildViewModel()
        settle()

        assertEquals(start, viewModel.state.value.sessionStartTime)
        coVerify(exactly = 0) { userPrefsRepository.clearSessionStart() }
    }

    @Test
    fun `a session started more than six hours ago is dropped`() {
        clock.wallClock = wallClockAt("2026-06-16T00:30:00")
        every { userPrefsRepository.getSessionStart() } returns flowOf(
            wallClockAt("2026-06-15T17:00:00") to LocalDate.of(2026, 6, 15)
        )
        viewModel = buildViewModel()
        settle()

        assertEquals(0L, viewModel.state.value.sessionStartTime)
        coVerify { userPrefsRepository.clearSessionStart() }
    }

    @Test
    fun `a session crossing midnight is measured on the injected clock`() {
        val day = LocalDate.of(2026, 6, 15)
        val start = wallClockAt("2026-06-15T23:59:00")
        clock.wallClock = start
        every { userPrefsRepository.getSessionStart() } returns flowOf(start to day)
        // Hung in the loader before the ViewModel exists: `init` preloads today() on the injected
        // clock, which here IS the session day, and `preloadDates` never reloads a cached page.
        // Handed over later, the cache would keep the empty page from that first preload.
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    testExercise(
                        sets = listOf(testSet(id = 1000L, weight = 100.0, reps = 5))
                    )
                )
            )
        )
        viewModel = buildViewModel()
        settle()
        // Without the workout, finishWorkout returns at its page guard; without the set, at the
        // "nothing to finish" guard — both before the repository call, with no hint in the failure.
        assertEquals(
            "the cached page must carry the set the session logs",
            listOf(1000L),
            viewModel.state.value.pageCache[day]?.exercises?.flatMap { it.sets }?.map { it.id }
        )
        viewModel.preloadDates(setOf(day))
        settle()

        // The set is logged after midnight; the start was stamped before it.
        clock.wallClock = wallClockAt("2026-06-16T00:29:00")
        viewModel.toggleSetCompleted(setId = 1000L, isCompleted = true, date = day)
        settle()
        assertTrue(
            "the toggle must land on the cached page, or finish sees no logged work",
            viewModel.state.value.pageCache[day]?.exercises?.flatMap { it.sets }
                ?.firstOrNull { it.id == 1000L }?.isCompleted == true
        )
        viewModel.finishWorkout(day, sleep = 7, stress = 3, fatigueRating = 6f)
        settle()

        coVerify {
            loggingRepository.completeWorkoutAndProgressTargets(
                workoutId = any(), sleep = any(), stress = any(), fatigueRating = any(),
                bodyweightKg = any(), targetUpdates = any(), slotUpdates = any(),
                durationMinutes = 30L, blockType = any(), weekInBlock = any(),
                sessionStartedAt = start
            )
        }
    }

    // ── finish guard (R4:LOGIC-001b) ─────────────────────────────────

    @Test
    fun `finishing a session with no logged sets reports it and writes nothing`() {
        val day = LocalDate.of(2026, 3, 4)
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    testExercise(sets = listOf(testSet(id = 1000L, isCompleted = false)))
                )
            )
        )
        viewModel.setCurrentPageDate(day)
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.finishWorkout(day, sleep = 7, stress = 3, fatigueRating = 6f)
        settle()

        assertNotNull(
            "the lifter must be told why nothing was saved",
            viewModel.state.value.errorMessage
        )
        assertFalse(viewModel.state.value.isSessionFinished)
        coVerify(exactly = 0) {
            loggingRepository.completeWorkoutAndProgressTargets(
                any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any()
            )
        }
        coVerify(exactly = 0) { userPrefsRepository.clearSessionStart() }
    }

    // ── the tick logs what was typed (R4:LOGIC-002) ──────────────────

    @Test
    fun `ticking a set logs the value typed into its field`() {
        val day = LocalDate.of(2026, 3, 4)
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    testExercise(
                        sets = listOf(
                            testSet(id = 1000L, weight = 100.0, reps = 5, rpe = 8f)
                        )
                    )
                )
            )
        )
        viewModel.setCurrentPageDate(day)
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.setActiveInput(
            exerciseId = 100L, setId = 1000L, type = AdjustType.WEIGHT, initialValue = "137.5"
        )
        viewModel.toggleSetCompleted(setId = 1000L, isCompleted = true, date = day)
        settle()

        val logged = viewModel.state.value.pageCache[day]!!.exercises.single().sets.single()
        assertEquals(137.5, logged.weight, 0.001)
        coVerify { loggingRepository.updateSetAtomically(1000L, 137.5, any(), any()) }
        coVerify { loggingRepository.updateSetCompleted(1000L, true) }
    }

    // ── a failed set write reaches the shared error channel ──────────

    @Test
    fun `a failed set write reaches the snackbar exactly once`() {
        val day = LocalDate.of(2026, 3, 4)
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(testExercise(sets = listOf(testSet(id = 1000L))))
            )
        )
        viewModel.setCurrentPageDate(day)
        viewModel.preloadDates(setOf(day))
        settle()

        val messages = mutableListOf<String>()
        collectors.launch { viewModel.dbSyncError.collect { messages.add(it) } }
        coEvery { loggingRepository.updateSetCompleted(1000L, true) } throws
            IllegalStateException("disk full")

        viewModel.toggleSetCompleted(setId = 1000L, isCompleted = true, date = day)
        settle()

        assertEquals(
            "one message per failed write, no double emission",
            listOf("Set not saved — try again"),
            messages
        )
    }

    @Test
    fun `a successful set write does not raise the snackbar`() {
        val day = LocalDate.of(2026, 3, 4)
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(testExercise(sets = listOf(testSet(id = 1000L))))
            )
        )
        viewModel.setCurrentPageDate(day)
        viewModel.preloadDates(setOf(day))
        settle()

        val messages = mutableListOf<String>()
        collectors.launch { viewModel.dbSyncError.collect { messages.add(it) } }

        viewModel.toggleSetCompleted(setId = 1000L, isCompleted = true, date = day)
        settle()

        assertTrue("a saved set must not report an error", messages.isEmpty())
    }

    // ── Next on RPE logs the set (owner #76) ─────────────────────────

    @Test
    fun `Next on the RPE field logs the set and moves the focus to the next one`() {
        val day = LocalDate.of(2026, 3, 4)
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    testExercise(
                        sets = listOf(
                            testSet(id = 1000L, setNumber = 1, rpe = 8f),
                            testSet(id = 1001L, setNumber = 2, rpe = 8f)
                        )
                    )
                )
            )
        )
        viewModel.setCurrentPageDate(day)
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.setActiveInput(
            exerciseId = 100L, setId = 1000L, type = AdjustType.RPE, initialValue = "9.5"
        )
        viewModel.onNumpadNext(day)
        settle()

        val sets = viewModel.state.value.pageCache[day]!!.exercises.single().sets
        val logged = sets.first { it.id == 1000L }
        assertTrue("Next on RPE is the log action", logged.isCompleted)
        assertEquals(9.5f, logged.rpe)
        assertFalse(sets.first { it.id == 1001L }.isCompleted)
        assertEquals(2, viewModel.activeFocusTarget.value?.setNumber)
        coVerify { loggingRepository.updateSetCompleted(1000L, true) }
    }

    @Test
    fun `Next on RPE for an already-logged set does not log it again`() {
        val day = LocalDate.of(2026, 3, 4)
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    testExercise(sets = listOf(testSet(id = 1000L, isCompleted = true)))
                )
            )
        )
        viewModel.setCurrentPageDate(day)
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.setActiveInput(
            exerciseId = 100L, setId = 1000L, type = AdjustType.RPE, initialValue = "9.5"
        )
        viewModel.onNumpadNext(day)
        settle()

        val logged = viewModel.state.value.pageCache[day]!!.exercises.single().sets.single()
        assertEquals("only the re-log is skipped; a new RPE is still committed", 9.5f, logged.rpe)
        coVerify { loggingRepository.updateSetAtomically(1000L, any(), any(), 9.5f) }
        coVerify(exactly = 0) { loggingRepository.updateSetCompleted(any(), any()) }
        assertFalse(
            "re-logging the last set must not offer the survey again",
            viewModel.state.value.showSurvey
        )
    }

    @Test
    fun `Next on RPE for an already-logged top set creates no new backoffs`() {
        val day = LocalDate.of(2026, 3, 4)
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    testExercise(
                        sets = listOf(
                            testSet(id = 1000L, setNumber = 1, isCompleted = true),
                            testSet(id = 1001L, setNumber = 2, isCompleted = true)
                        ),
                        strategy = ProgressionStrategy.RpeAuto(
                            backoffPercentage = 0.85f, backoffSetCount = 2
                        )
                    )
                )
            )
        )
        viewModel.setCurrentPageDate(day)
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.setActiveInput(
            exerciseId = 100L, setId = 1000L, type = AdjustType.RPE, initialValue = "9.5"
        )
        viewModel.onNumpadNext(day)
        settle()

        coVerify(exactly = 0) { loggingRepository.addSetToExerciseAndReturnId(any(), any()) }
        assertFalse(viewModel.state.value.showSurvey)
    }

    @Test
    fun `Next on a preview back-off keeps REPS after the row is materialized`() {
        val day = LocalDate.of(2026, 3, 4)
        val previewId = -100_000_002L
        coEvery { loggingRepository.addSetToExerciseAndReturnId(100L, any()) } returns 2001L
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    testExercise(
                        sets = listOf(
                            testSet(
                                id = 1000L, setNumber = 1, weight = 100.0, isCompleted = true
                            ),
                            testSet(
                                id = previewId,
                                setNumber = 2,
                                weight = 85.0,
                                isAutoGenerated = true
                            )
                        ),
                        strategy = ProgressionStrategy.RpeAuto(
                            targetRpe = 8f,
                            targetReps = 5,
                            backoffPercentage = 0.85f,
                            backoffSetCount = 2,
                            smallestIncrementKg = 2.5f
                        )
                    )
                )
            )
        )
        viewModel.setCurrentPageDate(day)
        viewModel.preloadDates(setOf(day))
        settle()

        viewModel.setActiveInput(
            exerciseId = 100L, setId = previewId, type = AdjustType.WEIGHT, initialValue = "90"
        )
        viewModel.onNumpadNext(day)
        settle()

        assertEquals(
            "the input must follow the row to its database id",
            2001L,
            viewModel.activeInput.value!!.setId
        )
        assertEquals(AdjustType.REPS, viewModel.activeInput.value!!.type)

        viewModel.onNumpadKeyPress("8")
        viewModel.onNumpadNext(day)
        settle()

        val logged = viewModel.state.value.pageCache[day]!!.exercises.single()
            .sets.first { it.id == 2001L }
        assertEquals("REPS typed after the materialization is not lost", 8, logged.reps)
        coVerify { loggingRepository.updateSetAtomically(2001L, 90.0, 8, 8f) }
    }

    @Test
    fun `editing the weight of the second set updates the page volume`() {
        val day = LocalDate.of(2026, 3, 4)
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    testExercise(
                        sets = listOf(
                            testSet(
                                id = 1000L, setNumber = 1, weight = 100.0, reps = 5,
                                isCompleted = true
                            ),
                            testSet(
                                id = 1001L, setNumber = 2, weight = 100.0, reps = 5,
                                isCompleted = true
                            )
                        )
                    )
                )
            )
        )
        viewModel.setCurrentPageDate(day)
        viewModel.preloadDates(setOf(day))
        settle()
        assertEquals(1000.0, viewModel.state.value.pageCache[day]!!.totalVolume, 0.001)

        viewModel.setActiveInput(
            exerciseId = 100L, setId = 1001L, type = AdjustType.WEIGHT, initialValue = "120"
        )
        viewModel.onNumpadNext(day)
        settle()

        val set = viewModel.state.value.pageCache[day]!!.exercises.single()
            .sets.first { it.id == 1001L }
        assertEquals(600.0, set.volume, 0.001)
        assertEquals(
            "set 2 counts too, even while its row is still being typed into",
            1100.0,
            viewModel.state.value.pageCache[day]!!.totalVolume,
            0.001
        )
    }

    @Test
    fun `editing the RPE of a 15-rep set does not make it a session PR`() {
        // With Next skipping the re-log, this optimistic update is the only meta refresh left;
        // it must judge the session by the same two rules as the stored record (#78).
        val day = LocalDate.of(2026, 3, 4)
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    testExercise(
                        plannedId = 100L,
                        templateId = 10L,
                        sets = listOf(
                            testSet(
                                id = 1000L, setNumber = 1, weight = 200.0, reps = 10,
                                isCompleted = true
                            )
                        )
                    ),
                    testExercise(
                        plannedId = 110L,
                        templateId = 11L,
                        historicalBest1RM = 100.0,
                        sets = listOf(
                            testSet(
                                id = 1001L, setNumber = 1, weight = 200.0, reps = 10,
                                isCompleted = false
                            )
                        )
                    )
                )
            )
        )
        pageLoader.caches.putPersonalRecords(1L, mapOf(10L to 100.0, 11L to 100.0))
        viewModel.setCurrentPageDate(day)
        viewModel.preloadDates(setOf(day))
        settle()

        fun prFlag(plannedId: Long): Boolean = viewModel.state.value.pageCache[day]!!
            .exercises.first { it.exercise.id == plannedId }.isPrInSession

        assertFalse("the fixture starts out without the flag", prFlag(100L))

        viewModel.setActiveInput(
            exerciseId = 100L, setId = 1000L, type = AdjustType.RPE, initialValue = "9.5"
        )
        viewModel.onNumpadNext(day)
        settle()
        assertTrue("a completed 10-rep set above the record is a PR", prFlag(100L))

        viewModel.setActiveInput(
            exerciseId = 100L, setId = 1000L, type = AdjustType.REPS, initialValue = "15"
        )
        viewModel.onNumpadNext(day)
        settle()
        assertFalse(
            "a 15-rep e1RM must not out-claim the 12-rep-capped record",
            prFlag(100L)
        )

        // No stored record: there is no bar to clear, however valid the set is.
        pageLoader.caches.putPersonalRecords(1L, mapOf(10L to 0.0))
        viewModel.setActiveInput(
            exerciseId = 100L, setId = 1000L, type = AdjustType.REPS, initialValue = "10"
        )
        viewModel.onNumpadNext(day)
        settle()
        assertFalse("an exercise without a record cannot claim a PR", prFlag(100L))

        // Uncompleted sets are not logged work and must stay out of the peak. REPS, not RPE:
        // Next on RPE logs the set, and a logged 10-rep set here is a real PR (#76/#78).
        viewModel.setActiveInput(
            exerciseId = 110L, setId = 1001L, type = AdjustType.REPS, initialValue = "8"
        )
        viewModel.onNumpadNext(day)
        settle()
        assertFalse("an uncompleted set is not a session PR", prFlag(110L))
    }

    // ── swap keeps the program's prescription (#R3:LOGIC-008a) ───────

    @Test
    fun `swapping an exercise keeps the prescription and the strategy on screen`() {
        val day = LocalDate.of(2026, 3, 4)
        val strategy = ProgressionStrategy.RpeAuto(
            targetReps = 6,
            targetRpe = 9.5f,
            backoffPercentage = 0.9f,
            backoffSetCount = 1,
            smallestIncrementKg = 2.5f
        )
        val prescribed = testExercise(
            plannedId = 100L,
            sets = listOf(
                testSet(id = 1000L, setNumber = 1),
                testSet(id = 1001L, setNumber = 2)
            ),
            strategy = strategy
        ).let { ex ->
            ex.copy(exercise = ex.exercise.copy(targetReps = 6, targetRpe = 9.5f))
        }
        pageLoader.givePage(testPage(day, exercises = listOf(prescribed)))
        viewModel.setCurrentPageDate(day)
        viewModel.preloadDates(setOf(day))
        settle()
        coEvery { trainingProgramRepository.getExercise(999L) } returns Exercise(
            id = 999L, name = "Incline Press", primaryMuscles = listOf(MuscleGroup.CHEST)
        )
        coEvery { loggingRepository.swapKeepingLogged(100L, 999L) } returns
                LoggingRepository.SwapResult(null, listOf(2001L, 2002L), emptyList(), 0)

        viewModel.confirmSwapFromLibrary(plannedExerciseId = 100L, newTemplateId = 999L, date = day)
        settle()

        val swapped = viewModel.state.value.pageCache[day]!!.exercises.single()
        assertEquals(999L, swapped.exercise.exerciseId)
        assertEquals(strategy, swapped.progressionStrategy)
        assertEquals(6, swapped.exercise.targetReps)
        assertEquals(9.5f, swapped.exercise.targetRpe)
        assertEquals(listOf(6, 6), swapped.sets.map { it.reps })
        assertEquals(listOf(9.5f, 9.5f), swapped.sets.map { it.rpe })
    }

    // K3:DATA-08: the in-place swap changes the lift under the same row; its history and record
    // must be fetched again instead of showing the old lift's numbers.
    @Test
    fun `an in-place swap fetches the new lift's history and record`() {
        val day = LocalDate.of(2026, 3, 4)
        pageLoader.givePage(testPage(day, exercises = listOf(testExercise(plannedId = 100L))))
        viewModel.setCurrentPageDate(day)
        viewModel.preloadDates(setOf(day))
        settle()
        coEvery { trainingProgramRepository.getExercise(999L) } returns Exercise(
            id = 999L, name = "Incline Press", primaryMuscles = listOf(MuscleGroup.CHEST)
        )
        coEvery { loggingRepository.swapKeepingLogged(100L, 999L) } returns
            LoggingRepository.SwapResult(null, listOf(2001L), emptyList(), 0)
        val previous = testSet(id = 5000L, weight = 80.0, reps = 5, isCompleted = true)
        coEvery { loggingRepository.getExercisesHistory(listOf(999L), day) } returns
            mapOf(999L to listOf(previous))
        coEvery { loggingRepository.getPersonalRecordsForExercises(listOf(999L), 1L) } returns
            mapOf(999L to 123.0)

        viewModel.confirmSwapFromLibrary(plannedExerciseId = 100L, newTemplateId = 999L, date = day)
        settle()

        val swapped = viewModel.state.value.pageCache[day]!!.exercises.single()
        assertEquals(123.0, swapped.historicalBest1RM, 0.001)
        assertEquals(listOf(5000L), swapped.history.map { it.id })
        coVerify { loggingRepository.getExercisesHistory(listOf(999L), day) }
    }

    // ── muscle bar (R4:UX-003) ──────────────────────────────────────

    @Test
    fun `the muscle bar shows only today's muscles, not every seeded baseline`() {
        val day = LocalDate.of(2026, 3, 4)
        every { targetRepository.getAllTargetsFlow() } returns flowOf(
            MuscleGroup.entries.associateWith { 12 }
        )
        every { analyticsRepository.getMuscleVolume(any(), any()) } returns flowOf(
            listOf(
                com.example.mymenuapp.data.repository.MuscleVolumeStats(
                    muscleGroup = MuscleGroup.CHEST, hardSets = 4, totalSets = 6, volume = 4000.0
                )
            )
        )
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    testExercise(
                        sets = listOf(testSet(id = 1000L, weight = 100.0, reps = 5))
                    )
                )
            )
        )
        viewModel.setCurrentPageDate(day)
        viewModel.preloadDates(setOf(day))
        settle()

        val shown = viewModel.muscleVolumes.value.map { it.muscleGroup }
        assertEquals(listOf(MuscleGroup.CHEST), shown)
    }

    // ── exercise picker tabs (R3:LOGIC-012c) ────────────────────────

    @Test
    fun `an exercise with two primary muscles appears under both tabs`() {
        coEvery { exerciseRepository.getAllExercisesWithPerformance() } returns listOf(
            ExerciseDao.ExerciseWithMeta(
                exercise = Exercise(
                    id = 1L,
                    name = "Dips",
                    primaryMuscles = listOf(MuscleGroup.CHEST, MuscleGroup.TRICEPS)
                ),
                lastWeight = null,
                lastReps = null
            )
        )

        viewModel.filterExercisePicker("")
        settleSearch()

        val results = viewModel.state.value.exercisePickerResults
        assertEquals(listOf("Dips"), results[MuscleGroup.CHEST]?.map { it.exercise.name })
        assertEquals(listOf("Dips"), results[MuscleGroup.TRICEPS]?.map { it.exercise.name })
    }

    @Test
    fun `rotation length follows an eight-day program rotation`() {
        every { trainingProgramRepository.getWorkoutDaysForProgram(any()) } returns flowOf(
            (1..8).map { index ->
                WorkoutDayTemplate(
                    id = index.toLong(),
                    programId = 7L,
                    name = "Day $index",
                    orderIndex = index
                )
            }
        )
        every { analyticsRepository.getCompletedSessionDays(any(), any()) } returns flowOf(emptyList())
        activeProgram.value = ProgramTemplate(
            id = 7L, name = "Test Program", isActive = true, restDaysPerRotation = 0
        )

        settle()

        assertEquals(8, viewModel.rotationLengthDays.value)
    }

    // K3:STATE-05: the window may not run past the injected clock just because the machine says so.
    @Test
    fun `the muscle window ends at the TimeSource's today, not the machine date`() {
        val windows = mutableListOf<Pair<LocalDate, LocalDate>>()
        every { analyticsRepository.getMuscleVolume(any(), any()) } answers {
            windows += firstArg<LocalDate>() to secondArg()
            flowOf(emptyList())
        }
        every { trainingProgramRepository.getWorkoutDaysForProgram(7L) } returns flowOf(
            (1..4).map { index ->
                WorkoutDayTemplate(
                    id = index.toLong(), programId = 7L, name = "Day $index", orderIndex = index
                )
            }
        )
        every { analyticsRepository.getCompletedSessionDays(any(), any()) } returns flowOf(emptyList())
        activeProgram.value = ProgramTemplate(
            id = 7L, name = "Test Program", isActive = true, restDaysPerRotation = 0
        )
        clock.wallClock = wallClockAt("2030-06-01T12:00:00")
        viewModel.refreshToday()
        settle()

        viewModel.setCurrentPageDate(LocalDate.of(2030, 6, 10))
        settle()

        assertEquals(
            LocalDate.of(2030, 6, 1),
            windows.last().second
        )
    }

    @Test
    fun `rotation length falls back to a week without a rotation window`() {
        settle()

        assertEquals(RotationCalculator.DEFAULT_LENGTH_DAYS, viewModel.rotationLengthDays.value)
    }

    @Test
    fun `loading recent sessions stores each session's exercise count and volume`() {
        val first = PlannedWorkout(
            id = 11L,
            scheduledDate = LocalDate.of(2026, 10, 20),
            programId = 1L,
            dayId = 1L,
            dayType = null,
            isCompleted = true
        )
        val second = PlannedWorkout(
            id = 22L,
            scheduledDate = LocalDate.of(2026, 10, 18),
            programId = 1L,
            dayId = 2L,
            dayType = null,
            isCompleted = true
        )
        coEvery { loggingRepository.getRecentCompletedSessions(15) } returns listOf(first, second)
        coEvery { loggingRepository.getSessionStats(listOf(11L, 22L)) } returns mapOf(
            11L to SessionStats(exerciseCount = 3, totalVolumeKg = 12_340.0),
            22L to SessionStats(exerciseCount = 2, totalVolumeKg = 8_000.0)
        )

        viewModel.loadRecentCompletedSessions()
        settle()

        val summaries = viewModel.state.value.recentSessionSummaries
        assertEquals(SessionStats(3, 12_340.0), summaries[11L])
        assertEquals(SessionStats(2, 8_000.0), summaries[22L])
        assertEquals(2, summaries.size)
    }

    @Test
    fun `clearing recent sessions also drops their summaries`() {
        coEvery { loggingRepository.getRecentCompletedSessions(15) } returns listOf(
            PlannedWorkout(
                id = 11L,
                scheduledDate = LocalDate.of(2026, 10, 20),
                programId = 1L,
                dayId = 1L,
                dayType = null,
                isCompleted = true
            )
        )
        coEvery { loggingRepository.getSessionStats(listOf(11L)) } returns mapOf(
            11L to SessionStats(exerciseCount = 3, totalVolumeKg = 12_340.0)
        )
        viewModel.loadRecentCompletedSessions()
        settle()

        viewModel.clearRecentCompletedSessions()
        settle()

        assertTrue(viewModel.state.value.recentSessionSummaries.isEmpty())
        assertTrue(viewModel.state.value.recentCompletedSessions.isEmpty())
    }

    // ── process death (R1-STATE-06) ─────────────────────────────────

    @Test
    fun `the viewed date survives process death through SavedStateHandle`() {
        val viewedDay = LocalDate.of(2026, 10, 20)

        viewModel.setCurrentPageDate(viewedDay)
        settle()

        // Same handle, new ViewModel: what Android hands back after the process was killed.
        val recreated = buildViewModel()
        settle()

        assertEquals(viewedDay, recreated.state.value.currentPageDate)
    }

    @Test
    fun `a first launch with no saved date opens on the injected clock's today`() {
        settle()

        assertEquals(LocalDate.of(2026, 10, 28), viewModel.state.value.currentPageDate)
    }

    @Test
    fun `scaffoldUiState exposes loggedSetCount and everySetLogged from the current page`() {
        val day = LocalDate.of(2026, 10, 27)
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    testExercise(
                        sets = listOf(
                            testSet(id = 1000L, setNumber = 1, isCompleted = true),
                            testSet(id = 1001L, setNumber = 2, isCompleted = false)
                        )
                    )
                )
            )
        )
        collectors.launch { viewModel.scaffoldUiState.collect {} }
        viewModel.setCurrentPageDate(day)
        viewModel.preloadDates(setOf(day))
        settle()

        assertEquals(1, viewModel.scaffoldUiState.value.loggedSetCount)
        assertFalse(viewModel.scaffoldUiState.value.everySetLogged)

        viewModel.toggleSetCompleted(1001L, isCompleted = true, date = day)
        settle()

        assertEquals(2, viewModel.scaffoldUiState.value.loggedSetCount)
        assertTrue(viewModel.scaffoldUiState.value.everySetLogged)
    }

    @Test
    fun `filterExercisePicker updates query synchronously and clearExercisePickerSelection resets query`() {
        stubPickerLibrary(exercise(1L, "Bench Press"))
        collectors.launch { viewModel.exercisePickerStateFlow.collect {} }
        settle()

        viewModel.filterExercisePicker("ben")

        assertEquals("ben", viewModel.state.value.exercisePickerQuery)
        assertEquals("ben", viewModel.exercisePickerStateFlow.value.query)

        viewModel.clearExercisePickerSelection()
        settle()

        assertEquals("", viewModel.state.value.exercisePickerQuery)
        assertEquals("", viewModel.exercisePickerStateFlow.value.query)
    }

    @Test
    fun `undoDeleteExercise matches by exerciseId and date without FIFO-LIFO desync`() {
        val date = LocalDate.of(2026, 3, 4)
        pageLoader.givePage(
            testPage(
                date,
                exercises = listOf(
                    testExercise(plannedId = 100L, name = "Bench Press", sets = listOf(testSet(id = 1000L))),
                    testExercise(plannedId = 200L, name = "Squat", sets = listOf(testSet(id = 2000L)))
                )
            )
        )
        viewModel.preloadDates(setOf(date))
        settle()

        val events = mutableListOf<DeletedExerciseInfo>()
        collectors.launch { viewModel.exerciseDeletedEvent.collect { events.add(it) } }
        settle()

        viewModel.deleteExercise(100L, date)
        viewModel.deleteExercise(200L, date)
        settle()

        assertEquals(listOf(100L, 200L), events.map { it.plannedExerciseId })
        assertEquals(100L, viewModel.state.value.deletedExerciseId)

        viewModel.undoDeleteExercise(exerciseId = 200L, date = date)
        settle()

        coVerify(exactly = 1) { loggingRepository.restoreExercise(200L) }
        assertEquals(100L, viewModel.state.value.deletedExerciseId)
        assertTrue(viewModel.state.value.showUndoSnackbar)
    }

    @Test
    fun `nextUpPreviewFlow loads exercises, planned sets, and target muscles for the next scheduled day`() {
        val program = ProgramTemplate(id = 1L, name = "PPL", isActive = true, isDraft = false, restDaysPerRotation = 1)
        val pushDay = WorkoutDayTemplate(id = 10L, programId = 1L, name = "Push A", orderIndex = 0)
        val pullDay = WorkoutDayTemplate(id = 11L, programId = 1L, name = "Pull A", orderIndex = 1)
        val slots = listOf(
            ExerciseSlot(id = 1L, workoutDayId = 11L, exerciseId = 101L, orderIndex = 0, targetSets = 3, targetReps = 8),
            ExerciseSlot(id = 2L, workoutDayId = 11L, exerciseId = 102L, orderIndex = 1, targetSets = 4, targetReps = 10)
        )
        coEvery { loggingRepository.getNextScheduledDayId() } returns 11L
        every { trainingProgramRepository.getDaysWithSlotsForProgram(1L) } returns flowOf(
            listOf(
                ProgramDao.WorkoutDayWithSlots(pushDay, emptyList()),
                ProgramDao.WorkoutDayWithSlots(pullDay, slots)
            )
        )
        coEvery { exerciseRepository.getExercisesByIds(setOf(101L, 102L)) } returns listOf(
            Exercise(id = 101L, name = "Barbell Row", primaryMuscles = listOf(MuscleGroup.BACK)),
            Exercise(id = 102L, name = "Curl", primaryMuscles = listOf(MuscleGroup.BICEPS))
        )

        collectors.launch { viewModel.nextUpPreviewFlow.collect {} }
        activeProgram.value = program
        settle()

        val preview = viewModel.nextUpPreviewFlow.value
        assertNotNull(preview)
        assertEquals(11L, preview!!.dayId)
        assertEquals("Pull A", preview.dayName)
        assertEquals(2, preview.exercises.size)
        assertEquals("Barbell Row", preview.exercises[0].name)
        assertEquals(3, preview.exercises[0].targetSets)
        assertEquals(8, preview.exercises[0].targetReps)
        assertEquals(listOf(MuscleGroup.BACK, MuscleGroup.BICEPS), preview.targetMuscles)
    }

    @Test
    fun `updatePinnedExerciseNotes updates template cache, page cache setupCue, and persists via ExerciseRepository`() {
        val day = LocalDate.of(2026, 10, 28)
        val tpl = Exercise(id = 55L, name = "Leg Press", equipment = EquipmentType.MACHINE, notes = null)
        pageLoader.caches.putTemplate(55L, tpl)
        pageLoader.givePage(
            testPage(
                day,
                exercises = listOf(
                    testExercise(plannedId = 500L, templateId = 55L, name = "Leg Press")
                        .copy(template = tpl)
                )
            )
        )
        viewModel.preloadDates(setOf(day))
        settle()

        val messages = mutableListOf<String>()
        collectors.launch { viewModel.notesSaved.collect { messages.add(it) } }

        viewModel.updatePinnedExerciseNotes(55L, "Seat height 4", day)
        settle()

        coVerify(exactly = 1) { exerciseRepository.updateExerciseNotes(55L, "Seat height 4") }
        assertEquals("Seat height 4", viewModel.state.value.pageCache[day]?.exercises?.single()?.setupCue)
        assertEquals("Seat height 4", pageLoader.caches.template(55L)?.notes)
        assertEquals(listOf("Pinned note saved to Leg Press"), messages)
    }
}
