package com.example.mymenuapp.ui.screens.analytics

import android.content.Context
import androidx.core.content.FileProvider
import androidx.lifecycle.SavedStateHandle
import androidx.room.withTransaction
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.local.AppDatabase
import com.example.mymenuapp.data.local.ExerciseAggregate
import com.example.mymenuapp.data.local.ProgramDao
import com.example.mymenuapp.data.local.WorkoutAggregate
import com.example.mymenuapp.data.local.WorkoutDao
import com.example.mymenuapp.data.local.WorkoutExerciseSetJoin
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.ExerciseSlot
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.data.models.WorkoutDayTemplate
import com.example.mymenuapp.data.repository.AiExportRepository
import com.example.mymenuapp.data.repository.AnalyticsRepository
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.LoggingRepository
import com.example.mymenuapp.data.repository.MuscleGroupTargetRepository
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.data.repository.UserPreferences
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.domain.TimeSource
import com.example.mymenuapp.domain.ai.AiReportEngine
import com.example.mymenuapp.domain.ai.ExportConfig
import com.example.mymenuapp.domain.ai.Granularity
import com.example.mymenuapp.domain.ai.MetricType
import com.example.mymenuapp.domain.ai.ValidatedAiAction
import com.example.mymenuapp.testutil.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.serialization.json.Json
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate
import java.time.ZoneId

class AiExportViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    /** cacheDir er rigtig mappe her, så prompt-filen og CSV-filen kan tælles på disken. */
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val analyticsRepository = mockk<AnalyticsRepository>(relaxed = true)
    private val exerciseRepository = mockk<ExerciseRepository>(relaxed = true)
    private val userPrefsRepository = mockk<UserPreferencesRepository>(relaxed = true)
    private val promptEngine = mockk<AiReportEngine>(relaxed = true)
    /** The real engine in the cache tests: a relaxed mock cannot promise a non-blank prompt. */
    private val realEngine = AiReportEngine(Json { ignoreUnknownKeys = true })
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

    private fun millis(date: LocalDate): Long =
        date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    /** A clock the test can move forward, so midnight can be crossed without sleeping. */
    private class AdjustableClock(var nowMs: Long) : TimeSource {
        override fun elapsedRealtimeMs(): Long = 0L
        override fun wallClockMs(): Long = nowMs
    }

    private lateinit var viewModel: AiExportViewModel

    private fun buildViewModel(
        hasSeenAiDisclaimer: Boolean = false,
        savedState: SavedStateHandle = SavedStateHandle(),
        savedExerciseIds: Set<Long> = emptySet(),
        pinnedKeyLiftIds: Set<Long>? = null,
        workoutAggregates: List<WorkoutAggregate> = emptyList(),
        timeSource: TimeSource = this.timeSource,
        engine: AiReportEngine = promptEngine,
        storedImportUndoJson: String? = null
    ) {
        every { userPrefsRepository.userPreferencesFlow } returns flowOf(
            UserPreferences(
                startDate = null,
                nextWorkoutIndex = 0,
                hasSeenAiDisclaimer = hasSeenAiDisclaimer
            )
        )
        every { trainingProgramRepository.getActiveProgramFlow() } returns flowOf(null)
        every { targetRepository.getAllTargetsFlow() } returns flowOf(emptyMap())
        every { exerciseRepository.allExercises } returns flowOf(emptyList())
        coEvery { analyticsRepository.getCompletedWorkoutsAggregated(any(), any()) } returns workoutAggregates
        coEvery { analyticsRepository.getCompletedWorkoutDatesInRange(any(), any()) } returns emptyList()
        coEvery { exerciseRepository.getExercisesByIds(any()) } returns emptyList()
        // Every Flow the init-time loadData() touches must be stubbed: a relaxed mock returns
        // a mock Flow, and .first() on it throws inside viewModelScope.launch.
        every { userPrefsRepository.getAiSelectedExercises() } returns flowOf(savedExerciseIds)
        every { userPrefsRepository.getPinnedKeyLiftIds() } returns flowOf(pinnedKeyLiftIds)
        every { userPrefsRepository.aiImportUndoJson } returns flowOf(storedImportUndoJson)
        every { context.cacheDir } returns temporaryFolder.root

        val repository = AiExportRepository(
            analyticsRepository = analyticsRepository,
            exerciseRepository = exerciseRepository,
            userPrefsRepository = userPrefsRepository,
            promptEngine = engine,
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
        viewModel = AiExportViewModel(repository, savedState)
    }

    @Before
    fun setUp() {
        buildViewModel()
        mockkStatic("androidx.room.RoomDatabaseKt")
        coEvery { db.withTransaction<Any?>(any()) } coAnswers {
            secondArg<suspend () -> Any?>().invoke()
        }
    }

    // `events` er en SharedFlow uden replay, så en test der kalder først og kigger
    // bagefter ser ingenting. Scopet er Unconfined og abonnerer derfor færdigt inde i
    // launch'et, før kaldet under test når at emitte.
    private val emitted = mutableListOf<ExportEvent>()
    private var eventScope: CoroutineScope? = null

    private fun collectEvents() {
        eventScope = CoroutineScope(testDispatcher).also { scope ->
            scope.launch { viewModel.events.collect { emitted += it } }
        }
    }

    @After
    fun tearDown() {
        eventScope?.cancel()
        unmockkStatic("androidx.room.RoomDatabaseKt")
    }

    // ── date from the injected clock ────────────────────────────────

    @Test
    fun `ui state today is the day reported by the time source`() {
        assertEquals(today, viewModel.uiState.value.today)
    }

    @Test
    fun `today follows the clock past midnight`() {
        var now = today.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val clock = object : TimeSource {
            override fun elapsedRealtimeMs(): Long = 0L
            override fun wallClockMs(): Long = now
        }
        buildViewModel(timeSource = clock)

        now += java.time.Duration.ofDays(1).toMillis()
        viewModel.refreshToday()

        assertEquals(today.plusDays(1), viewModel.uiState.value.today)
    }

    @Test
    fun `a preset period moves with the clock past midnight`() {
        val clock = AdjustableClock(millis(today))
        buildViewModel(timeSource = clock)
        assertEquals(
            "the 4W preset is the default window",
            today.minusWeeks(4) to today,
            viewModel.uiState.value.config.dateRange
        )

        clock.nowMs += java.time.Duration.ofDays(1).toMillis()
        viewModel.refreshToday()

        // A range left on yesterday no longer matches any chip, so the row would flip to Custom.
        assertEquals(
            today.plusDays(1).minusWeeks(4) to today.plusDays(1),
            viewModel.uiState.value.config.dateRange
        )
    }

    @Test
    fun `a custom window keeps the dates the lifter picked`() {
        val clock = AdjustableClock(millis(today))
        buildViewModel(timeSource = clock)
        val custom = today.minusDays(10) to today.minusDays(1)
        viewModel.setCustomDateRange(custom.first, custom.second)

        clock.nowMs += java.time.Duration.ofDays(1).toMillis()
        viewModel.refreshToday()

        assertEquals(custom, viewModel.uiState.value.config.dateRange)
        assertEquals(today.plusDays(1), viewModel.uiState.value.today)
    }

    @Test
    fun `the CSV export writes the day it runs on, not the day the screen opened`() {
        val clock = AdjustableClock(millis(today))
        buildViewModel(hasSeenAiDisclaimer = true, timeSource = clock)
        every { analyticsRepository.exportWorkoutDataFlow(any(), any(), any()) } returns
            flowOf(emptyList())
        // Den rigtige FileProvider læser sin XML gennem den relaxed Context-mock, hvis
        // parser.next() aldrig når END_DOCUMENT — løkken optog ~800k mockk-kald og gik OOM.
        mockkStatic(FileProvider::class)
        every { FileProvider.getUriForFile(any(), any(), any<File>()) } returns mockk(relaxed = true)
        clock.nowMs += java.time.Duration.ofDays(1).toMillis()

        try {
            viewModel.onShareCsvClicked()
        } finally {
            unmockkStatic(FileProvider::class)
        }

        // The 4W preset must end on the new day, or the CSV silently stops at yesterday.
        assertEquals(today.plusDays(1), viewModel.uiState.value.today)
        verify {
            analyticsRepository.exportWorkoutDataFlow(
                today.plusDays(1).minusWeeks(4),
                today.plusDays(1),
                any()
            )
        }
    }

    @Test
    fun `a prompt shared after midnight is rebuilt on the new day`() {
        val clock = AdjustableClock(millis(today))
        val days = mutableListOf<LocalDate>()
        val configs = mutableListOf<ExportConfig>()
        every {
            promptEngine.generatePrompt(
                any(), capture(configs), any(), any(), any(), any(), any(), capture(days)
            )
        } answers {
            if (days.last() == today) "before midnight" to 1 else "after midnight" to 2
        }
        buildViewModelWithPrompt(
            hasSeenAiDisclaimer = true,
            timeSource = clock,
            engine = promptEngine
        )

        clock.nowMs += java.time.Duration.ofDays(1).toMillis()
        collectEvents()
        viewModel.onOpenInChatGptClicked()

        assertEquals(listOf(today, today.plusDays(1)), days)
        assertEquals(
            today.plusDays(1).minusWeeks(4) to today.plusDays(1),
            configs.last().dateRange
        )
        assertEquals(
            "after midnight",
            emitted.filterIsInstance<ExportEvent.CopyAndOpenChatGpt>().single().prompt
        )
    }

    // ── privacy gate ────────────────────────────────────────────────
    // This guards sending a lifter's training history to a third-party AI service, so
    // "did the dialog appear" is not enough — nothing may be emitted before consent.

    @Test
    fun `opening in ChatGPT before consent is also gated`() {
        viewModel.onOpenInChatGptClicked()

        assertTrue(viewModel.uiState.value.showPrivacyDialog)
    }

    @Test
    fun `opening in Gemini before consent is also gated`() {
        viewModel.onOpenInGeminiClicked()

        assertTrue(viewModel.uiState.value.showPrivacyDialog)
    }

    @Test
    fun `sharing the CSV before consent is also gated`() {
        viewModel.onShareCsvClicked()

        assertTrue(viewModel.uiState.value.showPrivacyDialog)
        assertEquals(AiExportPendingAction.CSV, viewModel.uiState.value.pendingAction)
    }

    @Test
    fun `copying the prompt sets pendingAction to PROMPT`() {
        viewModel.onCopyPromptClicked()

        assertTrue(viewModel.uiState.value.showPrivacyDialog)
        assertEquals(AiExportPendingAction.PROMPT, viewModel.uiState.value.pendingAction)
    }

    @Test
    fun `accepting privacy records the consent and closes the dialog`() {
        viewModel.onCopyPromptClicked() // opens the dialog

        viewModel.acceptPrivacy()

        val state = viewModel.uiState.value
        assertTrue(state.hasAcceptedPrivacy)
        assertFalse(state.showPrivacyDialog)
        coVerify { userPrefsRepository.setHasSeenAiDisclaimer(true) }
    }

    @Test
    fun `dismissing the dialog does NOT grant consent, so the next attempt is gated again`() {
        viewModel.onCopyPromptClicked()

        viewModel.dismissPrivacyDialog()
        assertFalse(viewModel.uiState.value.hasAcceptedPrivacy)

        viewModel.onCopyPromptClicked()

        assertTrue(viewModel.uiState.value.showPrivacyDialog)
    }

    @Test
    fun `accepting the dialog runs the blocked export exactly once`() {
        buildViewModelWithPrompt(hasSeenAiDisclaimer = false)
        collectEvents()
        val prompt = viewModel.uiState.value.generatedPrompt

        viewModel.onOpenInChatGptClicked()
        assertTrue("nothing is shared before consent", emitted.isEmpty())

        viewModel.acceptPrivacy()

        // Accepting is the tap: the CTA must not have to be pressed a second time.
        assertEquals(1, emitted.filterIsInstance<ExportEvent.CopyAndOpenChatGpt>().count { it.prompt == prompt })

        // A double tap on Continue must not replay the stored export.
        viewModel.acceptPrivacy()

        assertEquals(1, emitted.filterIsInstance<ExportEvent.CopyAndOpenChatGpt>().count { it.prompt == prompt })
    }

    @Test
    fun `dismissing the dialog drops the blocked export, so later consent runs nothing`() {
        buildViewModelWithPrompt(hasSeenAiDisclaimer = false)
        collectEvents()

        viewModel.onOpenInChatGptClicked()
        viewModel.dismissPrivacyDialog()
        viewModel.acceptPrivacy()

        assertTrue("a declined export must not fire when consent arrives later", emitted.isEmpty())
    }

    @Test
    fun `a previously accepted disclaimer is restored on startup, so the user is not asked twice`() {
        buildViewModel(hasSeenAiDisclaimer = true)

        assertTrue(viewModel.uiState.value.hasAcceptedPrivacy)
    }

    @Test
    fun `copying the prompt before consent opens the privacy dialog instead of copying`() {
        collectEvents()

        viewModel.onCopyPromptClicked()

        assertTrue(viewModel.uiState.value.showPrivacyDialog)
        assertTrue("nothing may leave the app before consent", emitted.isEmpty())
    }

    @Test
    fun `copying an empty prompt neither copies nor confirms`() {
        buildViewModel(hasSeenAiDisclaimer = true)
        collectEvents()

        viewModel.onCopyPromptClicked()

        assertFalse(viewModel.uiState.value.showPrivacyDialog)
        assertTrue(emitted.isEmpty())
    }

    // ── prompt cache (R2-SEC-02) ────────────────────────────────────
    // Prompten er træningshistorik i klartekst, så filen må først opstå efter samtykket.

    private fun promptCacheFile() = File(temporaryFolder.root, "ironlog_prompt_latest.txt")

    /** One logged session, so scheduleGeneration() actually calls the engine. */
    private fun buildViewModelWithPrompt(
        hasSeenAiDisclaimer: Boolean,
        timeSource: TimeSource = this.timeSource,
        engine: AiReportEngine = realEngine
    ) {
        buildViewModel(
            hasSeenAiDisclaimer = hasSeenAiDisclaimer,
            workoutAggregates = listOf(
                WorkoutAggregate(
                    workout = PlannedWorkout(
                        id = 100L,
                        scheduledDate = LocalDate.of(2026, 2, 20),
                        programId = 1L,
                        dayId = 5L,
                        dayType = null,
                        isCompleted = true
                    ),
                    exercises = listOf(
                        ExerciseAggregate(
                            openPlannedExercise,
                            listOf(
                                SetInput(
                                    plannedExerciseId = 11L,
                                    setNumber = 1,
                                    reps = 5,
                                    rpe = 7.0f,
                                    weight = 90.0,
                                    volume = 450.0,
                                    estimated1RM = 0.0,
                                    isCompleted = true
                                )
                            )
                        )
                    )
                )
            ),
            timeSource = timeSource,
            engine = engine
        )
        // scheduleGeneration() waits 300 ms to collect rapid taps; skip the wait.
        testDispatcher.scheduler.advanceUntilIdle()
    }

    @Test
    fun `no prompt copy touches the disk before consent`() {
        buildViewModelWithPrompt(hasSeenAiDisclaimer = false)

        assertTrue(
            "precondition: the engine produced a prompt",
            viewModel.uiState.value.generatedPrompt.isNotBlank()
        )
        assertFalse(promptCacheFile().exists())
        assertTrue(
            "nothing may be written to the cache dir before consent",
            temporaryFolder.root.listFiles().isNullOrEmpty()
        )
    }

    @Test
    fun `with consent the prompt copy is written to the cache`() {
        buildViewModelWithPrompt(hasSeenAiDisclaimer = true)

        val prompt = viewModel.uiState.value.generatedPrompt
        assertTrue(prompt.isNotBlank())
        assertTrue(promptCacheFile().exists())
        assertEquals(prompt, promptCacheFile().readText())
    }

    @Test
    fun `consent given after the prompt was generated still writes the copy`() {
        buildViewModelWithPrompt(hasSeenAiDisclaimer = false)
        assertFalse(promptCacheFile().exists())

        viewModel.acceptPrivacy()

        assertEquals(viewModel.uiState.value.generatedPrompt, promptCacheFile().readText())
    }

    // ── exercise selection ──────────────────────────────────────────

    @Test
    fun `toggling an exercise on adds it to the config and persists the selection`() {
        viewModel.onExerciseToggled(7L, selected = true)

        assertEquals(setOf(7L), viewModel.uiState.value.config.strengthTrendExerciseIds)
        coVerify { userPrefsRepository.saveAiSelectedExercises(setOf(7L)) }
    }

    @Test
    fun `toggling an exercise off removes it`() {
        viewModel.onExerciseToggled(7L, selected = true)

        viewModel.onExerciseToggled(7L, selected = false)

        assertTrue(viewModel.uiState.value.config.strengthTrendExerciseIds.isEmpty())
    }

    @Test
    fun `restoring an exercise re-adds it, which is what the undo action calls`() {
        viewModel.onExerciseToggled(7L, selected = true)
        viewModel.onExerciseToggled(7L, selected = false)

        viewModel.restoreExercise(7L)

        assertEquals(setOf(7L), viewModel.uiState.value.config.strengthTrendExerciseIds)
    }

    @Test
    fun `clearing all exercises empties the selection and persists that`() {
        viewModel.onExerciseToggled(1L, selected = true)
        viewModel.onExerciseToggled(2L, selected = true)

        viewModel.clearAllExercises()

        assertTrue(viewModel.uiState.value.config.strengthTrendExerciseIds.isEmpty())
        coVerify { userPrefsRepository.saveAiSelectedExercises(emptySet()) }
    }

    // ── ejerbeslutninger 2026-08-13 ─────────────────────────────────
    // Ændrer hvad skærmen gør ved brugerens GEMTE valg (docs/arkiv/2026-10-24/gammelt-design/ai-studio/owner_decisions.md).
    // Begge stod uden test indtil 2026-08-13.

    @Test
    fun `Select Logged adds to the selection instead of replacing it`() {
        viewModel.onExerciseToggled(99L, selected = true)

        viewModel.selectActiveExercises()

        // Ingen loggede pas i denne opsætning: den gamle adfærd satte markeringen LIG med
        // de loggede og tømte den her, så tilfældet afslører forskellen.
        assertEquals(setOf(99L), viewModel.uiState.value.config.strengthTrendExerciseIds)
        coVerify { userPrefsRepository.saveAiSelectedExercises(setOf(99L)) }
    }

    @Test
    fun `clearing all emits an undo carrying the whole previous selection`() {
        collectEvents()
        viewModel.onExerciseToggled(1L, selected = true)
        viewModel.onExerciseToggled(2L, selected = true)

        viewModel.clearAllExercises()

        val undo = emitted.filterIsInstance<ExportEvent.ShowUndoAll>().single()
        assertEquals(setOf(1L, 2L), undo.exerciseIds)
    }

    @Test
    fun `undoing a clear puts the whole selection back`() {
        collectEvents()
        viewModel.onExerciseToggled(1L, selected = true)
        viewModel.onExerciseToggled(2L, selected = true)
        viewModel.clearAllExercises()

        viewModel.restoreExercises(
            emitted.filterIsInstance<ExportEvent.ShowUndoAll>().single().exerciseIds
        )

        assertEquals(setOf(1L, 2L), viewModel.uiState.value.config.strengthTrendExerciseIds)
        coVerify { userPrefsRepository.saveAiSelectedExercises(setOf(1L, 2L)) }
    }

    @Test
    fun `clearing an already empty selection neither writes nor offers an undo`() {
        collectEvents()

        viewModel.clearAllExercises()

        assertTrue(emitted.isEmpty())
        coVerify(exactly = 0) { userPrefsRepository.saveAiSelectedExercises(emptySet()) }
    }

    @Test
    fun `restoring does not itself offer an undo`() {
        collectEvents()
        viewModel.onExerciseToggled(1L, selected = true)
        viewModel.clearAllExercises()
        emitted.clear()

        viewModel.restoreExercises(setOf(1L))

        assertTrue(emitted.isEmpty())
    }

    // ── config toggles ──────────────────────────────────────────────

    @Test
    fun `metrics start all-on and toggle off individually`() {
        val initial = viewModel.uiState.value.config.includedMetrics
        assertEquals(MetricType.entries.toSet(), initial)

        viewModel.toggleMetric(MetricType.Notes)

        assertFalse(MetricType.Notes in viewModel.uiState.value.config.includedMetrics)
    }

    @Test
    fun `toggling a metric twice returns it to the original set`() {
        viewModel.toggleMetric(MetricType.Volume)
        viewModel.toggleMetric(MetricType.Volume)

        assertTrue(MetricType.Volume in viewModel.uiState.value.config.includedMetrics)
    }

    @Test
    fun `granularity is settable`() {
        viewModel.setGranularity(Granularity.Raw)

        assertEquals(Granularity.Raw, viewModel.uiState.value.config.granularity)
    }

    @Test
    fun `a custom date range replaces the default`() {
        val start = LocalDate.of(2026, 1, 1)
        val end = LocalDate.of(2026, 2, 1)

        viewModel.setCustomDateRange(start, end)

        assertEquals(start to end, viewModel.uiState.value.config.dateRange)
    }

    // ── route arv fra Progress ─────────────────────────────────────

    @Test
    fun `a route with dates opens the export on exactly that span`() {
        buildViewModel(
            savedState = SavedStateHandle(
                mapOf("fromDate" to "2026-02-27", "toDate" to "2026-03-02")
            )
        )

        assertEquals(LocalDate.of(2026, 2, 27) to today, viewModel.uiState.value.config.dateRange)
    }

    @Test
    fun `a route whose span runs backwards falls back to the default four weeks`() {
        buildViewModel(
            savedState = SavedStateHandle(
                mapOf("fromDate" to "2026-03-02", "toDate" to "2026-02-27")
            )
        )

        assertEquals(today.minusWeeks(4) to today, viewModel.uiState.value.config.dateRange)
    }

    @Test
    fun `a route without dates falls back to the default four weeks`() {
        assertEquals(today.minusWeeks(4) to today, viewModel.uiState.value.config.dateRange)
    }

    @Test
    fun `a route with an unreadable date falls back to the default four weeks`() {
        buildViewModel(
            savedState = SavedStateHandle(mapOf("fromDate" to "not-a-date", "toDate" to "2026-03-02"))
        )

        assertEquals(today.minusWeeks(4) to today, viewModel.uiState.value.config.dateRange)
    }

    @Test
    fun `an empty saved list starts from the pinned key lifts`() {
        buildViewModel(pinnedKeyLiftIds = setOf(3L, 4L))

        assertEquals(setOf(3L, 4L), viewModel.uiState.value.config.strengthTrendExerciseIds)
    }

    @Test
    fun `a saved list is not replaced by the pinned key lifts`() {
        buildViewModel(savedExerciseIds = setOf(7L), pinnedKeyLiftIds = setOf(3L, 4L))

        assertEquals(setOf(7L), viewModel.uiState.value.config.strengthTrendExerciseIds)
    }

    @Test
    fun `a route with key lifts preselects them instead of the saved selection`() {
        buildViewModel(
            savedState = SavedStateHandle(mapOf("keyLiftIds" to longArrayOf(2L, 1L))),
            savedExerciseIds = setOf(9L)
        )

        assertEquals(setOf(1L, 2L), viewModel.uiState.value.config.strengthTrendExerciseIds)
        coVerify(exactly = 0) { userPrefsRepository.saveAiSelectedExercises(any()) }
    }

    @Test
    fun `without route values the export keeps the default period and the saved selection`() {
        buildViewModel(savedExerciseIds = setOf(7L))

        assertEquals(
            LocalDate.of(2026, 2, 2) to LocalDate.of(2026, 3, 2),
            viewModel.uiState.value.config.dateRange
        )
        assertEquals(setOf(7L), viewModel.uiState.value.config.strengthTrendExerciseIds)
    }

    // ── picker / misc state ─────────────────────────────────────────

    @Test
    fun `the exercise picker opens and closes`() {
        viewModel.toggleExercisePicker(true)
        assertTrue(viewModel.uiState.value.isExercisePickerVisible)

        viewModel.toggleExercisePicker(false)

        assertFalse(viewModel.uiState.value.isExercisePickerVisible)
    }

    @Test
    fun `the search query is stored as typed`() {
        viewModel.setSearchQuery("bench")

        assertEquals("bench", viewModel.uiState.value.exerciseSearchQuery)
    }

    // ── AI patch application (PR-05) ───────────────────────────────

    private val day = WorkoutDayTemplate(id = 5L, programId = 1L, name = "Day 1", orderIndex = 0)
    private val slot = ExerciseSlot(
        id = 21L,
        workoutDayId = 5L,
        exerciseId = 7L,
        orderIndex = 0,
        targetSets = 3,
        targetReps = 5,
        targetWeight = 90.0,
        targetRpe = 7.0f,
        progressionPreset = "CUSTOM"
    )
    private val openPlannedExercise = PlannedExercise(
        id = 11L,
        exerciseId = 7L,
        workoutId = 100L,
        order = 0,
        targetSets = 3,
        targetReps = 5,
        targetWeight = 90.0,
        targetRpe = 7.0f
    )
    private val day2 = WorkoutDayTemplate(id = 6L, programId = 1L, name = "Day 2", orderIndex = 1)
    private val slot2 = slot.copy(id = 22L, workoutDayId = 6L, targetWeight = 80.0, targetRpe = 6.5f)
    private val openPlannedExercise2 = openPlannedExercise.copy(
        id = 12L,
        workoutId = 200L,
        targetWeight = 80.0,
        targetRpe = 6.5f
    )

    private val completedPlannedExercise = openPlannedExercise.copy(
        id = 31L,
        workoutId = 300L,
        targetWeight = 90.0,
        targetReps = 5,
        targetRpe = 7.0f,
        nextSessionTargetWeight = 95.0,
        nextSessionTargetReps = 5,
        nextSessionTargetRpe = 8.0f
    )

    private fun stubCompletedPlan(dayId: Long = 5L, workoutId: Long = 300L) {
        coEvery { workoutDao.getLastCompletedWorkoutByDayId(dayId) } returns PlannedWorkout(
            id = workoutId,
            scheduledDate = LocalDate.of(2026, 2, 26),
            programId = 1L,
            dayId = dayId,
            dayType = null,
            isCompleted = true
        )
        coEvery { workoutDao.getExercisesForWorkoutDirect(workoutId) } returns
            listOf(completedPlannedExercise)
    }

    private fun stubAdjustTargetImport() {
        val program = ProgramTemplate(id = 1L, name = "Program", isActive = true)
        every { trainingProgramRepository.getActiveProgramFlow() } returns flowOf(program)
        every { trainingProgramRepository.getDaysWithSlotsForProgram(1L) } returns
            flowOf(listOf(ProgramDao.WorkoutDayWithSlots(day, listOf(slot))))
        every { exerciseRepository.allExercises } returns
            flowOf(listOf(Exercise(id = 7L, name = "Bench Press")))
        coEvery { workoutDao.getOpenPlannedExercisesForExerciseAndDay(7L, 5L) } returns
            listOf(openPlannedExercise)
        coEvery { programDao.getSlotById(21L) } returns slot
    }

    private fun stubSwapImport(
        extraOpenRow: PlannedExercise? = null,
        previousTargetWeight: Double? = null
    ) {
        val program = ProgramTemplate(id = 1L, name = "Program", isActive = true)
        val squatSlot = slot.copy(id = 23L, targetWeight = 150.0, previousTargetWeight = previousTargetWeight)
        val squat = openPlannedExercise.copy(id = 13L, targetWeight = 150.0)
        every { trainingProgramRepository.getActiveProgramFlow() } returns flowOf(program)
        every { trainingProgramRepository.getDaysWithSlotsForProgram(1L) } returns
            flowOf(listOf(ProgramDao.WorkoutDayWithSlots(day, listOf(squatSlot))))
        every { exerciseRepository.allExercises } returns flowOf(
            listOf(Exercise(id = 7L, name = "Back Squat"), Exercise(id = 8L, name = "Front Squat"))
        )
        coEvery { workoutDao.getOpenPlannedExercisesForExerciseAndDay(7L, 5L) } returns
            listOfNotNull(squat, extraOpenRow)
        coEvery { programDao.getSlotById(23L) } returns squatSlot
    }

    private fun parseAndApplyAdjustTarget() {
        viewModel.onImportTextChanged(
            """{"summary":"S","actions":[{"type":"ADJUST_TARGET","day":"Day 1","exercise":"Bench Press","targetWeightKg":100.0,"targetReps":6,"targetRpe":8.0}]}"""
        )
        viewModel.parseImportedText()
        viewModel.applySelectedActions()
    }

    private fun stubTwoDayAdjustTargetImport() {
        val program = ProgramTemplate(id = 1L, name = "Program", isActive = true)
        every { trainingProgramRepository.getActiveProgramFlow() } returns flowOf(program)
        every { trainingProgramRepository.getDaysWithSlotsForProgram(1L) } returns
            flowOf(
                listOf(
                    ProgramDao.WorkoutDayWithSlots(day, listOf(slot)),
                    ProgramDao.WorkoutDayWithSlots(day2, listOf(slot2))
                )
            )
        every { exerciseRepository.allExercises } returns
            flowOf(listOf(Exercise(id = 7L, name = "Bench Press")))
    }

    private fun stubDayTwoRows() {
        stubTwoDayAdjustTargetImport()
        coEvery { workoutDao.getOpenPlannedExercisesForExerciseAndDay(7L, 6L) } returns
            listOf(openPlannedExercise2)
        coEvery { programDao.getSlotById(22L) } returns slot2
    }

    private fun parseAndApplyDayScopedAdjustTarget() {
        viewModel.onImportTextChanged(
            """{"summary":"S","actions":[{"type":"ADJUST_TARGET","day":"Day 2","exercise":"Bench Press","targetWeightKg":100.0,"targetReps":6,"targetRpe":8.0}]}"""
        )
        viewModel.parseImportedText()
        viewModel.applySelectedActions()
    }

    @Test
    fun `a target without a day is rejected even when several days carry the exercise`() {
        val older = WorkoutAggregate(
            workout = PlannedWorkout(
                id = 100L,
                scheduledDate = LocalDate.of(2026, 2, 20),
                programId = 1L,
                dayId = 5L,
                dayType = null
            ),
            exercises = listOf(
                ExerciseAggregate(openPlannedExercise.copy(targetWeight = 80.0), emptyList())
            )
        )
        val newer = WorkoutAggregate(
            workout = PlannedWorkout(
                id = 101L,
                scheduledDate = LocalDate.of(2026, 2, 25),
                programId = 1L,
                dayId = 5L,
                dayType = null
            ),
            exercises = listOf(
                ExerciseAggregate(
                    openPlannedExercise.copy(id = 13L, workoutId = 101L, targetWeight = 85.0),
                    emptyList()
                )
            )
        )

        buildViewModel(workoutAggregates = listOf(older, newer))
        stubAdjustTargetImport()
        collectEvents()

        viewModel.onImportTextChanged(
            """{"summary":"S","actions":[{"type":"ADJUST_TARGET","exercise":"Bench Press","targetWeightKg":100.0,"targetReps":6,"targetRpe":8.0}]}"""
        )
        viewModel.parseImportedText()

        val patch = viewModel.uiState.value.parsedPatch!!
        assertTrue(patch.actions.isEmpty())
        assertEquals(1, patch.unresolvableErrors.size)
        assertTrue(patch.unresolvableErrors.single().contains("day"))
        assertTrue(emitted.filterIsInstance<ExportEvent.ShowInfo>().isEmpty())

        viewModel.applySelectedActions()

        coVerify(exactly = 0) { workoutDao.updatePlannedExercise(any()) }
        coVerify(exactly = 0) { workoutDao.updateOpenPlannedExerciseWeightForDay(any(), any(), any()) }
    }

    @Test
    fun `an adjust target writes the named day's slot and open plan, never another day`() {
        stubAdjustTargetImport()

        parseAndApplyAdjustTarget()

        coVerify {
            workoutDao.updatePlannedExercise(
                match {
                    it.id == 11L &&
                        it.targetWeight == 100.0 &&
                        it.targetReps == 6 &&
                        it.targetRpe == 8.0f
                }
            )
        }
        coVerify { programDao.updateSlotWeightDirect(21L, 100.0) }
        coVerify { programDao.updateSlotRepsDirect(21L, 6) }
        coVerify { programDao.updateSlotRpeDirect(21L, 8.0f) }
        // Snapshot reads open rows once and reuses matched rows inside the transaction; only day 5 is asked for.
        coVerify(exactly = 1) { workoutDao.getOpenPlannedExercisesForExerciseAndDay(7L, 5L) }
        coVerify(exactly = 0) { workoutDao.getOpenPlannedExercisesForExerciseAndDay(any(), 6L) }
        coVerify(exactly = 2) { programDao.getSlotById(21L) }
        coVerify(exactly = 0) { programDao.getSlotById(22L) }
        coVerify(exactly = 0) { workoutDao.updateOpenPlannedExerciseWeight(any(), any()) }
        coVerify(exactly = 0) { programDao.updateActiveProgramSlotWeightByExerciseId(any(), any()) }
    }

    @Test
    fun `an adjust target writes the open workout's unfinished sets`() {
        stubAdjustTargetImport()
        val openSet = SetInput(
            id = 51L,
            plannedExerciseId = 11L,
            setNumber = 1,
            reps = 5,
            rpe = 7.0f,
            weight = 90.0,
            volume = 450.0,
            estimated1RM = 0.0
        )
        coEvery { workoutDao.getSetsForExerciseDirect(11L) } returns listOf(openSet)

        parseAndApplyAdjustTarget()

        coVerify {
            workoutDao.updateSetPrescription(
                id = 51L,
                weight = 100.0,
                reps = 6,
                rpe = 8.0f,
                volume = any(),
                estimated1RM = any(),
                now = any()
            )
        }
    }

    @Test
    fun `a weight-only target falls back to the slot's rpe for the open sets`() {
        stubAdjustTargetImport()
        coEvery { workoutDao.getOpenPlannedExercisesForExerciseAndDay(7L, 5L) } returns
            listOf(openPlannedExercise.copy(targetRpe = null))
        val openSet = SetInput(
            id = 52L,
            plannedExerciseId = 11L,
            setNumber = 1,
            reps = 5,
            rpe = null,
            weight = 90.0,
            volume = 450.0,
            estimated1RM = 0.0
        )
        coEvery { workoutDao.getSetsForExerciseDirect(11L) } returns listOf(openSet)

        viewModel.onImportTextChanged(
            """{"summary":"S","actions":[{"type":"ADJUST_TARGET","day":"Day 1","exercise":"Bench Press","targetWeightKg":100.0}]}"""
        )
        viewModel.parseImportedText()
        viewModel.applySelectedActions()

        coVerify {
            workoutDao.updateSetPrescription(
                id = 52L,
                weight = 100.0,
                reps = 5,
                rpe = 7.0f,
                volume = any(),
                estimated1RM = any(),
                now = any()
            )
        }
    }

    @Test
    fun `an rpe-only target leaves the open sets' weight for coalesce`() {
        stubAdjustTargetImport()
        val openSet = SetInput(
            id = 53L,
            plannedExerciseId = 11L,
            setNumber = 1,
            reps = 5,
            rpe = 7.0f,
            weight = 90.0,
            volume = 450.0,
            estimated1RM = 0.0
        )
        coEvery { workoutDao.getSetsForExerciseDirect(11L) } returns listOf(openSet)

        viewModel.onImportTextChanged(
            """{"summary":"S","actions":[{"type":"ADJUST_TARGET","day":"Day 1","exercise":"Bench Press","targetRpe":8.0}]}"""
        )
        viewModel.parseImportedText()
        viewModel.applySelectedActions()

        coVerify {
            workoutDao.updateSetPrescription(
                id = 53L,
                weight = 90.0,
                reps = 5,
                rpe = 8.0f,
                volume = any(),
                estimated1RM = any(),
                now = any()
            )
        }
    }

    @Test
    fun `a weight-only target keeps the open row's rpe over the slot's`() {
        stubAdjustTargetImport()
        coEvery { workoutDao.getOpenPlannedExercisesForExerciseAndDay(7L, 5L) } returns
            listOf(openPlannedExercise.copy(targetRpe = 6.5f))
        val openSet = SetInput(
            id = 54L,
            plannedExerciseId = 11L,
            setNumber = 1,
            reps = 5,
            rpe = 7.0f,
            weight = 90.0,
            volume = 450.0,
            estimated1RM = 0.0
        )
        coEvery { workoutDao.getSetsForExerciseDirect(11L) } returns listOf(openSet)

        viewModel.onImportTextChanged(
            """{"summary":"S","actions":[{"type":"ADJUST_TARGET","day":"Day 1","exercise":"Bench Press","targetWeightKg":100.0}]}"""
        )
        viewModel.parseImportedText()
        viewModel.applySelectedActions()

        coVerify {
            workoutDao.updateSetPrescription(
                id = 54L,
                weight = 100.0,
                reps = 5,
                rpe = 6.5f,
                volume = any(),
                estimated1RM = any(),
                now = any()
            )
        }
    }

    @Test
    fun `a swap turns every open row of the day into the new lift`() {
        stubSwapImport(
            extraOpenRow = openPlannedExercise.copy(id = 14L, workoutId = 101L, targetWeight = 140.0)
        )

        viewModel.onImportTextChanged(
            """{"summary":"S","actions":[{"type":"SWAP_EXERCISE","day":"Day 1","currentExercise":"Back Squat","replacementExercise":"Front Squat"}]}"""
        )
        viewModel.parseImportedText()
        viewModel.applySelectedActions()

        coVerify { loggingRepository.swapExerciseInWorkout(13L, 8L) }
        coVerify { loggingRepository.swapExerciseInWorkout(14L, 8L) }
    }

    @Test
    fun `a swap drops the old lift's weight on the slot and in the open plan`() {
        stubSwapImport()

        viewModel.onImportTextChanged(
            """{"summary":"S","actions":[{"type":"SWAP_EXERCISE","day":"Day 1","currentExercise":"Back Squat","replacementExercise":"Front Squat"}]}"""
        )
        viewModel.parseImportedText()
        viewModel.applySelectedActions()

        coVerify { programDao.updateSlot(match { it.id == 23L && it.exerciseId == 8L && it.targetWeight == null }) }
        coVerify { loggingRepository.swapExerciseInWorkout(13L, 8L) }
    }

    @Test
    fun `undo after a swap restores the open plan's lift and sets`() {
        stubSwapImport()
        val squatSet = SetInput(
            plannedExerciseId = 13L,
            setNumber = 1,
            reps = 5,
            rpe = 7.0f,
            weight = 150.0,
            volume = 750.0,
            estimated1RM = 0.0
        )
        coEvery { workoutDao.getSetsForExerciseDirect(13L) } returns listOf(squatSet)

        viewModel.onImportTextChanged(
            """{"summary":"S","actions":[{"type":"SWAP_EXERCISE","day":"Day 1","currentExercise":"Back Squat","replacementExercise":"Front Squat"}]}"""
        )
        viewModel.parseImportedText()
        viewModel.applySelectedActions()
        viewModel.undoLastImport()

        coVerify { workoutDao.deleteSetsByPlannedExercise(13L) }
        coVerify { workoutDao.insertSets(listOf(squatSet)) }
        coVerify { workoutDao.updatePlannedExercise(openPlannedExercise.copy(id = 13L, targetWeight = 150.0)) }
        coVerify { programDao.restoreSlotTargets(23L, 150.0, 7.0f, 5, 3, 7L) }
    }

    @Test
    fun `undo restores the set rows an adjust target rewrote`() {
        stubAdjustTargetImport()
        val openSet = SetInput(
            plannedExerciseId = 11L,
            setNumber = 1,
            reps = 5,
            rpe = 7.0f,
            weight = 90.0,
            volume = 450.0,
            estimated1RM = 0.0
        )
        coEvery { workoutDao.getSetsForExerciseDirect(11L) } returns listOf(
            openSet,
            openSet.copy(setNumber = 2, isCompleted = true),
            openSet.copy(setNumber = 3, isAutoGenerated = true)
        )

        parseAndApplyAdjustTarget()
        viewModel.undoLastImport()

        coVerify { workoutDao.updateSets(listOf(openSet)) }
    }

    @Test
    fun `an applied target also rewrites the last completed plan's next-session values`() {
        stubAdjustTargetImport()
        stubCompletedPlan()

        parseAndApplyAdjustTarget()

        // Without this the next session keeps the previous session's computed reps and RPE.
        coVerify {
            workoutDao.updateNextSessionTargets(31L, 100.0, 6, 8.0f, 0, any())
        }
    }

    @Test
    fun `undo only restores the rows the scoped queries returned`() {
        stubAdjustTargetImport()

        parseAndApplyAdjustTarget()
        viewModel.undoLastImport()

        coVerify(exactly = 1) { workoutDao.restorePlannedExerciseTargets(any(), any(), any(), any()) }
        coVerify(exactly = 1) { programDao.restoreSlotTargets(any(), any(), any(), any(), any(), any()) }
        coVerify(exactly = 1) { workoutDao.restorePlannedExerciseTargets(11L, 90.0, 7.0f, 5) }
    }

    @Test
    fun `applying an import stores its undo and shows the confirmation line`() {
        stubAdjustTargetImport()

        parseAndApplyAdjustTarget()

        val stored = io.mockk.slot<String>()
        coVerify { userPrefsRepository.saveAiImportUndoJson(capture(stored)) }
        val undo = Json.decodeFromString<AiImportUndo>(stored.captured)
        assertEquals(1, undo.appliedCount)
        assertEquals(setOf(11L), undo.plannedExercises.keys)
        assertEquals("Applied 1 AI adjustment", viewModel.uiState.value.importConfirmation)
    }

    @Test
    fun `a stored undo is restored on entry and undoing it clears the stored copy`() {
        stubAdjustTargetImport()
        parseAndApplyAdjustTarget()
        val stored = io.mockk.slot<String>()
        coVerify { userPrefsRepository.saveAiImportUndoJson(capture(stored)) }

        buildViewModel(storedImportUndoJson = stored.captured)
        assertEquals("Applied 1 AI adjustment", viewModel.uiState.value.importConfirmation)
        viewModel.undoLastImport()

        coVerify { workoutDao.restorePlannedExerciseTargets(11L, 90.0, 7.0f, 5) }
        coVerify { userPrefsRepository.clearAiImportUndo() }
        assertNull(viewModel.uiState.value.importConfirmation)
    }

    @Test
    fun `keeping an import drops the stored undo`() {
        stubAdjustTargetImport()
        parseAndApplyAdjustTarget()

        viewModel.dismissImportConfirmation()
        viewModel.undoLastImport()

        coVerify { userPrefsRepository.clearAiImportUndo() }
        coVerify(exactly = 0) { workoutDao.restorePlannedExerciseTargets(any(), any(), any(), any()) }
        assertNull(viewModel.uiState.value.importConfirmation)
    }

    @Test
    fun `a stored undo older than 24 hours is dropped and cannot be applied`() {
        stubAdjustTargetImport()
        parseAndApplyAdjustTarget()
        val stored = io.mockk.slot<String>()
        coVerify { userPrefsRepository.saveAiImportUndoJson(capture(stored)) }
        val later = AdjustableClock(timeSource.wallClockMs() + 24L * 60 * 60 * 1000 + 1)

        buildViewModel(storedImportUndoJson = stored.captured, timeSource = later)
        viewModel.undoLastImport()

        assertNull(viewModel.uiState.value.importConfirmation)
        coVerify { userPrefsRepository.clearAiImportUndo() }
        coVerify(exactly = 0) { workoutDao.restorePlannedExerciseTargets(any(), any(), any(), any()) }
    }

    @Test
    fun `undoing an import writes the previous targets back`() {
        stubAdjustTargetImport()
        parseAndApplyAdjustTarget()

        viewModel.undoLastImport()

        coVerify { workoutDao.restorePlannedExerciseTargets(11L, 90.0, 7.0f, 5) }
        coVerify { programDao.restoreSlotTargets(21L, 90.0, 7.0f, 5, 3, 7L) }
    }

    @Test
    fun `applying and undoing each run inside a room transaction`() {
        stubAdjustTargetImport()
        parseAndApplyAdjustTarget()

        coVerify(exactly = 1) { db.withTransaction<Any?>(any()) }

        viewModel.undoLastImport()

        coVerify(exactly = 2) { db.withTransaction<Any?>(any()) }
    }

    @Test
    fun `an adjust target with a day only touches that day's slot and open planned exercise`() {
        stubDayTwoRows()

        parseAndApplyDayScopedAdjustTarget()

        coVerify(exactly = 1) {
            workoutDao.updatePlannedExercise(
                match {
                    it.id == 12L &&
                        it.targetWeight == 100.0 &&
                        it.targetReps == 6 &&
                        it.targetRpe == 8.0f
                }
            )
        }
        coVerify(exactly = 0) { workoutDao.updatePlannedExercise(match { it.id == 11L }) }
        coVerify { programDao.updateSlotWeightDirect(22L, 100.0) }
        coVerify { programDao.updateSlotRepsDirect(22L, 6) }
        coVerify { programDao.updateSlotRpeDirect(22L, 8.0f) }
        coVerify(exactly = 1) { programDao.updateSlotWeightDirect(any(), any()) }
        coVerify(exactly = 0) { workoutDao.updateOpenPlannedExerciseWeight(any(), any()) }
        coVerify(exactly = 0) { programDao.updateActiveProgramSlotWeightByExerciseId(any(), any()) }
        coVerify(exactly = 0) { programDao.getActiveProgramSlotsForExercise(any()) }
    }

    @Test
    fun `undo after a day-scoped import restores only that day's rows`() {
        stubDayTwoRows()
        parseAndApplyDayScopedAdjustTarget()

        viewModel.undoLastImport()

        coVerify(exactly = 1) { workoutDao.restorePlannedExerciseTargets(12L, 80.0, 6.5f, 5) }
        coVerify(exactly = 1) { programDao.restoreSlotTargets(22L, 80.0, 6.5f, 5, 3, 7L) }
        coVerify(exactly = 0) { workoutDao.restorePlannedExerciseTargets(11L, any(), any(), any()) }
        coVerify(exactly = 0) { programDao.restoreSlotTargets(21L, any(), any(), any(), any(), any()) }
    }

    @Test
    fun `a target without a day writes nothing, so undo has nothing to restore`() {
        stubDayTwoRows()

        viewModel.onImportTextChanged(
            """{"summary":"S","actions":[{"type":"ADJUST_TARGET","exercise":"Bench Press","targetWeightKg":100.0}]}"""
        )
        viewModel.parseImportedText()
        viewModel.applySelectedActions()

        assertTrue(viewModel.uiState.value.parsedPatch!!.actions.isEmpty())
        coVerify(exactly = 0) { workoutDao.updatePlannedExercise(any()) }
        coVerify(exactly = 0) { workoutDao.updateOpenPlannedExerciseWeightForDay(any(), any(), any()) }
        coVerify(exactly = 0) { programDao.updateSlotWeightDirect(any(), any()) }
        coVerify(exactly = 0) { workoutDao.restorePlannedExerciseTargets(any(), any(), any(), any()) }
        coVerify(exactly = 0) { programDao.restoreSlotTargets(any(), any(), any(), any(), any(), any()) }
    }

    @Test
    fun `undo restores the next-session values the patch rewrote`() {
        stubAdjustTargetImport()
        stubCompletedPlan()
        parseAndApplyAdjustTarget()

        viewModel.undoLastImport()

        coVerify {
            workoutDao.updateNextSessionTargets(31L, 95.0, 5, 8.0f, 0, any())
        }
    }

    @Test
    fun `every unresolved error is surfaced while valid actions stay applyable`() {
        val program = ProgramTemplate(id = 1L, name = "Program", isActive = true)
        every { trainingProgramRepository.getActiveProgramFlow() } returns flowOf(program)
        every { trainingProgramRepository.getDaysWithSlotsForProgram(1L) } returns
                flowOf(listOf(ProgramDao.WorkoutDayWithSlots(day, listOf(slot))))
        every { exerciseRepository.allExercises } returns
                flowOf(listOf(Exercise(id = 7L, name = "Bench Press")))

        collectEvents()
        emitted.clear()

        viewModel.onImportTextChanged(
            """{"summary":"S","actions":[
                {"type":"ADJUST_SETS","exercise":"Bench Press","day":"Day 1","targetSets":0},
                {"type":"ADJUST_SETS","exercise":"Bench Press","day":"Upper","targetSets":4},
                {"type":"ADJUST_SETS","exercise":"Bench Press","day":"Day 1","targetSets":4}
            ]}"""
        )
        viewModel.parseImportedText()

        val patch = viewModel.uiState.value.parsedPatch!!
        assertEquals(1, patch.actions.size)
        assertEquals(2, patch.unresolvableErrors.size)
        // S08B: uløselige handlinger vises som grå kort, ikke som snackbar.
        assertTrue(emitted.filterIsInstance<ExportEvent.ShowInfo>().isEmpty())

        viewModel.applySelectedActions()

        coVerify { programDao.updateSlotSetsDirect(21L, 4) }
    }

    private fun stubProgramWithSlot(stubbedSlot: ExerciseSlot) {
        val program = ProgramTemplate(id = 1L, name = "Program", isActive = true)
        every { trainingProgramRepository.getActiveProgramFlow() } returns flowOf(program)
        every { trainingProgramRepository.getDaysWithSlotsForProgram(1L) } returns
            flowOf(listOf(ProgramDao.WorkoutDayWithSlots(day, listOf(stubbedSlot))))
        every { exerciseRepository.allExercises } returns
            flowOf(listOf(Exercise(id = 7L, name = "Bench Press")))
    }

    @Test
    fun `an adjust sets on a locked slot is rejected and never written`() {
        val lockedSlot = slot.copy(
            progressionStrategyJson = Json.encodeToString(
                ProgressionStrategy.serializer(),
                ProgressionStrategy.RpeAuto(backoffPercentage = 0.85f, backoffSetCount = 2)
            )
        )
        stubProgramWithSlot(lockedSlot)
        collectEvents()
        emitted.clear()

        viewModel.onImportTextChanged(
            """{"summary":"S","actions":[{"type":"ADJUST_SETS","exercise":"Bench Press","day":"Day 1","targetSets":4}]}"""
        )
        viewModel.parseImportedText()

        val patch = viewModel.uiState.value.parsedPatch!!
        assertTrue(patch.actions.isEmpty())
        assertEquals(1, patch.unresolvableErrors.size)
        assertTrue(emitted.filterIsInstance<ExportEvent.ShowInfo>().isEmpty())

        viewModel.applySelectedActions()

        coVerify(exactly = 0) { programDao.updateSlotSetsDirect(any(), any()) }
    }

    @Test
    fun `an adjust sets on an unlocked slot is still applied`() {
        stubProgramWithSlot(slot)

        viewModel.onImportTextChanged(
            """{"summary":"S","actions":[{"type":"ADJUST_SETS","exercise":"Bench Press","day":"Day 1","targetSets":4}]}"""
        )
        viewModel.parseImportedText()
        assertEquals(1, viewModel.uiState.value.parsedPatch?.actions?.size)

        viewModel.applySelectedActions()

        coVerify(exactly = 1) { programDao.updateSlotSetsDirect(21L, 4) }
    }

    // K3:DATA-09
    @Test
    fun `an adjust sets rewrites the open plan and undo restores its set count`() {
        stubProgramWithSlot(slot)
        val openRow = openPlannedExercise.copy(targetSets = 3)
        coEvery { workoutDao.getOpenPlannedExercisesForExerciseAndDay(7L, 5L) } returns listOf(openRow)

        viewModel.onImportTextChanged(
            """{"summary":"S","actions":[{"type":"ADJUST_SETS","exercise":"Bench Press","day":"Day 1","targetSets":4}]}"""
        )
        viewModel.parseImportedText()
        viewModel.applySelectedActions()

        val updates = mutableListOf<PlannedExercise>()
        coVerify { workoutDao.updatePlannedExercise(capture(updates)) }
        assertEquals(4, updates.single().targetSets)

        viewModel.undoLastImport()

        coVerify(exactly = 2) { workoutDao.updatePlannedExercise(capture(updates)) }
        assertEquals("undo must put the old set count back", 3, updates.last().targetSets)
    }

    // K3:DATA-09
    @Test
    fun `a swap clears the old lift's previous target weight`() {
        stubSwapImport(previousTargetWeight = 145.0)

        viewModel.onImportTextChanged(
            """{"summary":"S","actions":[{"type":"SWAP_EXERCISE","day":"Day 1","currentExercise":"Back Squat","replacementExercise":"Front Squat"}]}"""
        )
        viewModel.parseImportedText()
        viewModel.applySelectedActions()

        val updated = io.mockk.slot<ExerciseSlot>()
        coVerify { programDao.updateSlot(capture(updated)) }
        assertEquals(8L, updated.captured.exerciseId)
        assertNull(updated.captured.targetWeight)
        assertNull("the new lift has no history to show as a previous target", updated.captured.previousTargetWeight)
    }

    // K3:DATA-09
    @Test
    fun `an adjust target rewrites the reps and rpe inside the strategy json`() {
        val strategyJson = Json.encodeToString(
            ProgressionStrategy.serializer(),
            ProgressionStrategy.RpeAuto(targetRpe = 7.0f, targetReps = 5, backoffSetCount = 0)
        )
        val strategySlot = slot.copy(progressionStrategyJson = strategyJson)
        val strategyRow = openPlannedExercise.copy(progressionStrategyJson = strategyJson)
        stubProgramWithSlot(strategySlot)
        coEvery { programDao.getSlotById(21L) } returns strategySlot
        coEvery { workoutDao.getOpenPlannedExercisesForExerciseAndDay(7L, 5L) } returns listOf(strategyRow)

        parseAndApplyAdjustTarget()

        val updatedSlot = io.mockk.slot<ExerciseSlot>()
        coVerify { programDao.updateSlot(capture(updatedSlot)) }
        val slotStrategy = Json.decodeFromString<ProgressionStrategy>(
            updatedSlot.captured.progressionStrategyJson!!
        ) as ProgressionStrategy.RpeAuto
        assertEquals(6, slotStrategy.targetReps)
        assertEquals(8.0f, slotStrategy.targetRpe, 0.001f)

        val updatedRow = io.mockk.slot<PlannedExercise>()
        coVerify { workoutDao.updatePlannedExercise(capture(updatedRow)) }
        val rowStrategy = Json.decodeFromString<ProgressionStrategy>(
            updatedRow.captured.progressionStrategyJson!!
        ) as ProgressionStrategy.RpeAuto
        assertEquals(6, rowStrategy.targetReps)
        assertEquals(8.0f, rowStrategy.targetRpe, 0.001f)
    }

    // K3:DATA-10
    @Test
    fun `an adjust target rewrites a legacy strategy json too`() {
        val legacyJson = """{"targetRpe":7.0,"targetReps":5,"backoffPercentage":0.85,""" +
            """"backoffSetCount":0,"smallestIncrementKg":2.5}"""
        val strategySlot = slot.copy(progressionStrategyJson = legacyJson)
        val strategyRow = openPlannedExercise.copy(progressionStrategyJson = legacyJson)
        stubProgramWithSlot(strategySlot)
        coEvery { programDao.getSlotById(21L) } returns strategySlot
        coEvery { workoutDao.getOpenPlannedExercisesForExerciseAndDay(7L, 5L) } returns listOf(strategyRow)

        parseAndApplyAdjustTarget()

        val updatedSlot = io.mockk.slot<ExerciseSlot>()
        coVerify { programDao.updateSlot(capture(updatedSlot)) }
        val slotStrategy = Json.decodeFromString<ProgressionStrategy>(
            updatedSlot.captured.progressionStrategyJson!!
        ) as ProgressionStrategy.RpeAuto
        assertEquals(6, slotStrategy.targetReps)
        assertEquals(8.0f, slotStrategy.targetRpe, 0.001f)
    }

    // R7:LOGIC-015 / R8:LOGIC-011
    @Test
    fun `the before target comes from the newest completed plan in the database`() {
        stubAdjustTargetImport()
        stubCompletedPlan()

        viewModel.onImportTextChanged(
            """{"summary":"S","actions":[{"type":"ADJUST_TARGET","day":"Day 1","exercise":"Bench Press","targetWeightKg":100.0,"targetReps":6,"targetRpe":8.0}]}"""
        )
        viewModel.parseImportedText()

        val action = viewModel.uiState.value.parsedPatch?.actions?.single() as ValidatedAiAction.AdjustTarget
        assertEquals(
            "a plan outside the export window must still be the before value",
            95.0,
            action.currentTargetWeight!!,
            0.0
        )
    }

    // K3:CACHE-05
    @Test
    fun `the split description is read again on every load instead of cached`() {
        val program = ProgramTemplate(id = 1L, name = "Program", isActive = true)
        every { trainingProgramRepository.getActiveProgramFlow() } returns flowOf(program)
        every { trainingProgramRepository.getWorkoutDaysForProgram(1L) } returns flowOf(listOf(day))
        every { trainingProgramRepository.getDaysWithSlotsForProgram(1L) } returns
            flowOf(listOf(ProgramDao.WorkoutDayWithSlots(day, listOf(slot))))
        every { analyticsRepository.getCompletedSessionDays(1L, any()) } returns flowOf(emptyList())

        viewModel.setCustomDateRange(today.minusDays(5), today)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.setCustomDateRange(today.minusDays(6), today)
        testDispatcher.scheduler.advanceUntilIdle()

        // Once for the program context (split description) on each load; rotation slicer and next session read daysWithSlots.
        verify(exactly = 2) { trainingProgramRepository.getWorkoutDaysForProgram(1L) }
        verify(exactly = 4) { trainingProgramRepository.getDaysWithSlotsForProgram(1L) }
    }

    // K4:IMPL-08
    @Test
    fun `parseImportedText deduplicates day and exercise pairs and queries completed workout once per day`() {
        val duplicateSlot = slot.copy(id = 22L, orderIndex = 1)
        val otherExSlot = slot.copy(id = 23L, exerciseId = 8L, orderIndex = 2)
        val program = ProgramTemplate(id = 1L, name = "Program", isActive = true)
        every { trainingProgramRepository.getActiveProgramFlow() } returns flowOf(program)
        every { trainingProgramRepository.getDaysWithSlotsForProgram(1L) } returns
            flowOf(listOf(ProgramDao.WorkoutDayWithSlots(day, listOf(slot, duplicateSlot, otherExSlot))))
        every { exerciseRepository.allExercises } returns flowOf(
            listOf(
                Exercise(id = 7L, name = "Bench Press"),
                Exercise(id = 8L, name = "Incline Press")
            )
        )
        stubCompletedPlan()

        viewModel.onImportTextChanged(
            """{"summary":"S","actions":[{"type":"ADJUST_TARGET","day":"Day 1","exercise":"Bench Press","targetWeightKg":100.0,"targetReps":6,"targetRpe":8.0}]}"""
        )
        viewModel.parseImportedText()

        coVerify(exactly = 1) { workoutDao.getLastCompletedWorkoutByDayId(5L) }
        coVerify(exactly = 1) { workoutDao.getExercisesForWorkoutDirect(300L) }
    }

    // K4:DATA-09
    @Test
    fun `syncStrategyJson updates DoubleProgression expanding min and max reps and setting rpe`() {
        val initialJson = Json.encodeToString(
            ProgressionStrategy.serializer(),
            ProgressionStrategy.DoubleProgression(minReps = 8, maxReps = 12, targetRpe = 7.5f)
        )

        val updatedLow = viewModel.patchHandler.syncStrategyJson(initialJson, reps = 6, rpe = 8.5f)
        val strategyLow = Json.decodeFromString<ProgressionStrategy>(updatedLow!!)
            as ProgressionStrategy.DoubleProgression
        assertEquals(6, strategyLow.minReps)
        assertEquals(12, strategyLow.maxReps)
        assertEquals(8.5f, strategyLow.targetRpe, 0.001f)

        val updatedHigh = viewModel.patchHandler.syncStrategyJson(initialJson, reps = 14, rpe = null)
        val strategyHigh = Json.decodeFromString<ProgressionStrategy>(updatedHigh!!)
            as ProgressionStrategy.DoubleProgression
        assertEquals(8, strategyHigh.minReps)
        assertEquals(14, strategyHigh.maxReps)
        assertEquals(7.5f, strategyHigh.targetRpe, 0.001f)
    }

    // K4:DATA-09 / HYG-03
    @Test
    fun `syncStrategyJson preserves default values via encodeDefaults`() {
        val defaultStrategy = ProgressionStrategy.RpeAuto(
            targetRpe = 8.0f,
            targetReps = 8,
            backoffPercentage = 0.85f,
            backoffSetCount = 2,
            smallestIncrementKg = 2.5f
        )
        val json = Json.encodeToString(ProgressionStrategy.serializer(), defaultStrategy)
        val synced = viewModel.patchHandler.syncStrategyJson(json, reps = 10, rpe = 8.0f)

        assertTrue("synced json must contain targetRpe even though it equals default 8.0", synced!!.contains("\"targetRpe\":8.0"))
    }

    // K4:DATA-09
    @Test
    fun `an adjust target rewrites DoubleProgression inside the strategy json`() {
        val strategyJson = Json.encodeToString(
            ProgressionStrategy.serializer(),
            ProgressionStrategy.DoubleProgression(minReps = 8, maxReps = 12, targetRpe = 7.0f)
        )
        val strategySlot = slot.copy(progressionStrategyJson = strategyJson)
        val strategyRow = openPlannedExercise.copy(progressionStrategyJson = strategyJson)
        stubProgramWithSlot(strategySlot)
        coEvery { programDao.getSlotById(21L) } returns strategySlot
        coEvery { workoutDao.getOpenPlannedExercisesForExerciseAndDay(7L, 5L) } returns listOf(strategyRow)

        parseAndApplyAdjustTarget()

        val updatedSlot = io.mockk.slot<ExerciseSlot>()
        coVerify { programDao.updateSlot(capture(updatedSlot)) }
        val slotStrategy = Json.decodeFromString<ProgressionStrategy>(
            updatedSlot.captured.progressionStrategyJson!!
        ) as ProgressionStrategy.DoubleProgression
        assertEquals(6, slotStrategy.minReps)
        assertEquals(12, slotStrategy.maxReps)
        assertEquals(8.0f, slotStrategy.targetRpe, 0.001f)

        val updatedRow = io.mockk.slot<PlannedExercise>()
        coVerify { workoutDao.updatePlannedExercise(capture(updatedRow)) }
        val rowStrategy = Json.decodeFromString<ProgressionStrategy>(
            updatedRow.captured.progressionStrategyJson!!
        ) as ProgressionStrategy.DoubleProgression
        assertEquals(6, rowStrategy.minReps)
        assertEquals(12, rowStrategy.maxReps)
        assertEquals(8.0f, rowStrategy.targetRpe, 0.001f)
    }

    @Test
    fun `adjust target on duplicate same-exercise slots only touches the matched occurrence`() {
        val secondSlot = slot.copy(id = 25L, orderIndex = 2, targetWeight = 70.0)
        val firstRow = openPlannedExercise.copy(id = 11L, workoutId = 100L, order = 0, targetWeight = 90.0)
        val secondRow = openPlannedExercise.copy(id = 15L, workoutId = 100L, order = 2, targetWeight = 70.0)
        val secondSet = SetInput(
            id = 61L,
            plannedExerciseId = 15L,
            setNumber = 1,
            reps = 5,
            rpe = 7.0f,
            weight = 70.0,
            volume = 350.0,
            estimated1RM = 0.0
        )
        val firstSet = secondSet.copy(id = 60L, plannedExerciseId = 11L, weight = 90.0)
        val program = ProgramTemplate(id = 1L, name = "Program", isActive = true)
        every { trainingProgramRepository.getActiveProgramFlow() } returns flowOf(program)
        every { trainingProgramRepository.getDaysWithSlotsForProgram(1L) } returns
            flowOf(listOf(ProgramDao.WorkoutDayWithSlots(day, listOf(slot, secondSlot))))
        coEvery { programDao.getSlotsForDay(5L) } returns listOf(slot, secondSlot)
        coEvery { programDao.getSlotById(25L) } returns secondSlot
        coEvery { workoutDao.getOpenPlannedExercisesForExerciseAndDay(7L, 5L) } returns
            listOf(secondRow, firstRow)
        coEvery { workoutDao.getSetsForExerciseDirect(11L) } returns listOf(firstSet)
        coEvery { workoutDao.getSetsForExerciseDirect(15L) } returns listOf(secondSet)

        val action = ValidatedAiAction.AdjustTarget(
            id = "a1",
            exerciseId = 7L,
            exerciseName = "Bench Press",
            dayId = 5L,
            dayName = "Day 1",
            slotId = 25L,
            currentTargetWeight = 70.0,
            newTargetWeight = 75.0,
            currentTargetReps = 5,
            newTargetReps = 6,
            currentTargetRpe = 7.0f,
            newTargetRpe = 8.0f,
            reason = null
        )

        lateinit var undo: AiImportUndo
        kotlinx.coroutines.test.runTest(testDispatcher) {
            undo = viewModel.patchHandler.applyActions(listOf(action))
        }

        assertEquals(setOf(15L), undo.plannedExercises.keys)
        assertEquals(setOf(15L), undo.touchedSets.keys)
        coVerify(exactly = 1) { workoutDao.updatePlannedExercise(match { it.id == 15L && it.targetWeight == 75.0 }) }
        coVerify(exactly = 0) { workoutDao.updatePlannedExercise(match { it.id == 11L }) }
        coVerify(exactly = 1) { workoutDao.updateSetPrescription(id = 61L, weight = 75.0, reps = 6, rpe = 8.0f, volume = any(), estimated1RM = any(), now = any()) }
        coVerify(exactly = 0) { workoutDao.updateSetPrescription(60L, any(), any(), any(), any(), any(), any()) }
    }

    @Test
    fun `failed undo restores lastImportUndo and clears isImporting`() {
        stubAdjustTargetImport()
        parseAndApplyAdjustTarget()
        coEvery { db.withTransaction<Any?>(any()) } throws IllegalStateException("disk full")

        viewModel.undoLastImport()

        assertFalse(viewModel.uiState.value.isImporting)
        assertTrue(viewModel.lastImportUndo != null)
        assertTrue(viewModel.uiState.value.errorMessage?.contains("disk full") == true)
    }

    @Test
    fun `onSharePromptClicked emits SharePrompt event when prompt is under 120 KB`() {
        buildViewModel(hasSeenAiDisclaimer = true)
        collectEvents()
        viewModel._uiState.value = viewModel._uiState.value.copy(generatedPrompt = "Bench 100 kg x 5")

        viewModel.onSharePromptClicked()

        assertTrue(emitted.any { it is ExportEvent.SharePrompt && it.prompt == "Bench 100 kg x 5" })
    }
}

/** R2-SEC-02: kun CSV-eksporten i `cacheDir/exports` er eksponeret via file_paths.xml.
 *  Testen bruger den rigtige provider, så en for snæver rod (CSV) eller en for bred rod (prompt) fejler her. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class AiExportCsvFileProviderTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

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

    private lateinit var context: Context
    private lateinit var viewModel: AiExportViewModel

    private val today = LocalDate.of(2026, 3, 2)
    private val timeSource = object : TimeSource {
        override fun elapsedRealtimeMs(): Long = 0L
        override fun wallClockMs(): Long =
            today.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    private val loggedSet = WorkoutExerciseSetJoin(
        workoutId = 1L,
        scheduledDate = LocalDate.of(2026, 3, 2),
        programId = 1L,
        dayId = 1L,
        dayType = null,
        workoutCompleted = true,
        sleepQuality = null,
        lifeStress = null,
        sessionFatigueRating = null,
        bodyweightKg = null,
        durationMinutes = null,
        blockType = null,
        weekInBlock = null,
        sessionStartedAt = null,
        exerciseId = 7L,
        baseExerciseId = 7L,
        workoutIdRef = 1L,
        order = 0,
        targetSets = 3,
        targetReps = 5,
        targetWeight = 100.0,
        targetRpe = 7.0f,
        exerciseNotes = null,
        progressionStrategyJson = null,
        nextSessionTargetWeight = null,
        nextSessionTargetReps = null,
        nextSessionTargetRpe = null,
        consecutiveFailures = null,
        setId = 1L,
        setNumber = 1,
        reps = 5,
        rpe = 7.0f,
        weight = 100.0,
        setCompleted = true,
        isAutoGenerated = false,
        volume = 500.0,
        estimated1RM = 0.0
    )

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext<Context>()
        every { userPrefsRepository.userPreferencesFlow } returns flowOf(
            UserPreferences(startDate = null, nextWorkoutIndex = 0, hasSeenAiDisclaimer = true)
        )
        every { trainingProgramRepository.getActiveProgramFlow() } returns flowOf(null)
        every { targetRepository.getAllTargetsFlow() } returns flowOf(emptyMap())
        every { exerciseRepository.allExercises } returns flowOf(emptyList())
        every { userPrefsRepository.getAiSelectedExercises() } returns flowOf(emptySet())
        every { userPrefsRepository.getPinnedKeyLiftIds() } returns flowOf(null)
        coEvery { analyticsRepository.getCompletedWorkoutsAggregated(any(), any()) } returns emptyList()
        coEvery { analyticsRepository.getCompletedWorkoutDatesInRange(any(), any()) } returns emptyList()
        coEvery { exerciseRepository.getExercisesByIds(any()) } returns emptyList()
        every { analyticsRepository.exportWorkoutDataFlow(any(), any(), any()) } returns
            flowOf(listOf(loggedSet))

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
        viewModel = AiExportViewModel(repository, SavedStateHandle())
    }

    @Test
    fun `the CSV export still writes a cache file FileProvider can hand out`() {
        viewModel.clearError()

        viewModel.onShareCsvClicked()

        val csv = File(File(context.cacheDir, "exports"), "ironlog_export_latest.csv")
        assertTrue("the CSV must still be written to the app cache", csv.exists())
        assertTrue(csv.readLines().first().startsWith("date,exercise,setNumber,"))
        assertTrue(
            "the logged set must survive into the CSV",
            csv.readLines()[1].startsWith("2026-03-02,Ex7,1,")
        )
        // FileProvider-rod-opløsningen kan ikke måles i Robolectric (ingen rod matcher selv `path="."`);
        // delingen verificeres på telefonen, se plan-fase3-telefon §[UMÅLT].
    }

    @Test
    fun `the prompt cache is not exposed through the provider`() {
        val prompt = File(context.cacheDir, "ironlog_prompt_latest.txt")
            .apply { writeText("2026-03-02 Back Squat 100 kg") }

        assertThrows(
            "prompt-cachen maa ikke kunne deles via FileProvider",
            IllegalArgumentException::class.java
        ) {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", prompt)
        }
    }

    // K4:BUG-01
    @Test
    fun `CSV export calculates exMax per session exercise instead of globally across all sessions`() {
        val rowSession1 = loggedSet.copy(
            workoutId = 10L,
            baseExerciseId = 7L,
            exerciseId = 7L,
            weight = 80.0,
            setCompleted = true
        )
        val rowSession1Max = loggedSet.copy(
            workoutId = 10L,
            baseExerciseId = 7L,
            exerciseId = 7L,
            weight = 100.0,
            setCompleted = true
        )
        val rowSession2Max = loggedSet.copy(
            workoutId = 20L,
            baseExerciseId = 7L,
            exerciseId = 7L,
            weight = 150.0,
            setCompleted = true
        )

        every { analyticsRepository.exportWorkoutDataFlow(any(), any(), any()) } returns
            flowOf(listOf(rowSession1, rowSession1Max, rowSession2Max))

        val capturedExMax = mutableListOf<Double>()
        every {
            promptEngine.isLoggedSet(
                isCompleted = any(),
                weight = any(),
                exMax = capture(capturedExMax)
            )
        } returns true

        viewModel.onShareCsvClicked()

        assertTrue("exMax for session 1 must be 100.0 instead of global 150.0", capturedExMax.contains(100.0))
        assertTrue("exMax for session 2 must be 150.0", capturedExMax.contains(150.0))
    }

    // K4:SEC-02 + AP-31: 24h TTL cleanup replaces aggressive onCleared deletion of exports/.
    @Test
    fun `onCleared deletes prompt cache while preserving exports younger than 24h`() {
        val prompt = File(context.cacheDir, "ironlog_prompt_latest.txt")
            .apply { writeText("cached prompt") }
        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val csv = File(exportsDir, "ironlog_export_latest.csv")
            .apply {
                writeText("date,exercise,...")
                setLastModified(timeSource.wallClockMs() - 60_000L)
            }

        assertTrue(prompt.exists())
        assertTrue(csv.exists())

        viewModel.onCleared()

        assertFalse("prompt cache must be deleted on cleared", prompt.exists())
        assertTrue("exports younger than 24h must NOT be deleted on cleared", csv.exists())
    }

    @Test
    fun `cleanupExpiredExportFiles deletes files older than 24h and keeps newer ones`() {
        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val stale = File(exportsDir, "stale.csv").apply {
            writeText("old")
            setLastModified(timeSource.wallClockMs() - 25L * 60 * 60 * 1000L)
        }
        val fresh = File(exportsDir, "fresh.csv").apply {
            writeText("new")
            setLastModified(timeSource.wallClockMs() - 2L * 60 * 60 * 1000L)
        }

        viewModel.cleanupExpiredExportFiles(nowMs = timeSource.wallClockMs())

        assertFalse("files older than 24h must be purged", stale.exists())
        assertTrue("files younger than 24h must survive", fresh.exists())
    }

    @Test
    fun `CSV export skips LEFT JOIN rows without a logged set`() {
        val emptySetRow = loggedSet.copy(
            workoutId = 2L,
            setId = null,
            setNumber = null,
            weight = null,
            reps = null,
            setCompleted = null
        )
        every { analyticsRepository.exportWorkoutDataFlow(any(), any(), any()) } returns
            flowOf(listOf(emptySetRow, loggedSet))

        viewModel.onShareCsvClicked()

        val csv = File(File(context.cacheDir, "exports"), "ironlog_export_latest.csv")
        assertEquals(2, csv.readLines().size)
    }
}
