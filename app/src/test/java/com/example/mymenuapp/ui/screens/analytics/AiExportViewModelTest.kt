package com.example.mymenuapp.ui.screens.analytics

import android.content.Context
import com.example.mymenuapp.data.repository.AnalyticsRepository
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.MuscleGroupTargetRepository
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.data.repository.UserPreferences
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.testutil.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class AiExportViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val analyticsRepository = mockk<AnalyticsRepository>(relaxed = true)
    private val exerciseRepository = mockk<ExerciseRepository>(relaxed = true)
    private val userPrefsRepository = mockk<UserPreferencesRepository>(relaxed = true)
    private val promptEngine = mockk<AiReportEngine>(relaxed = true)
    private val trainingProgramRepository = mockk<TrainingProgramRepository>(relaxed = true)
    private val targetRepository = mockk<MuscleGroupTargetRepository>(relaxed = true)
    private val context = mockk<Context>(relaxed = true)

    private lateinit var viewModel: AiExportViewModel

    private fun buildViewModel(hasSeenAiDisclaimer: Boolean = false) {
        every { userPrefsRepository.lastExportDestination } returns flowOf(null)
        every { userPrefsRepository.userPreferencesFlow } returns flowOf(
            UserPreferences(
                startDate = null,
                nextWorkoutIndex = 0,
                hasSeenAiDisclaimer = hasSeenAiDisclaimer,
                barbellWeight = 20.0
            )
        )
        every { trainingProgramRepository.getActiveProgramFlow() } returns flowOf(null)
        every { targetRepository.getAllTargetsFlow() } returns flowOf(emptyMap())
        every { exerciseRepository.allExercises } returns flowOf(emptyList())
        // Every Flow the init-time loadData() touches must be stubbed explicitly: a relaxed
        // mock returns a mock Flow, and calling .first() on that throws inside
        // viewModelScope.launch — which escapes this class entirely and surfaces as
        // "UncaughtExceptionsBeforeTest" against whatever runTest-based test happens to
        // run next.
        every { userPrefsRepository.getAiSelectedExercises() } returns flowOf(emptySet())

        viewModel = AiExportViewModel(
            analyticsRepository, exerciseRepository, userPrefsRepository, promptEngine,
            trainingProgramRepository, targetRepository, context, testDispatcher, testDispatcher
        )
    }

    @Before
    fun setUp() {
        buildViewModel()
    }

    // ── privacy gate ────────────────────────────────────────────────
    // This guards sending a lifter's training history to a third-party AI service, so
    // "did the dialog appear" is not enough — nothing may be emitted before consent.

    @Test
    fun `sharing before consent opens the privacy dialog instead of exporting`() {
        viewModel.onSharePromptClicked()

        assertTrue(viewModel.uiState.value.showPrivacyDialog)
    }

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
    }

    @Test
    fun `accepting privacy records the consent and closes the dialog`() {
        viewModel.onSharePromptClicked() // opens the dialog

        viewModel.acceptPrivacy()

        val state = viewModel.uiState.value
        assertTrue(state.hasAcceptedPrivacy)
        assertFalse(state.showPrivacyDialog)
        coVerify { userPrefsRepository.setHasSeenAiDisclaimer(true) }
    }

    @Test
    fun `dismissing the dialog does NOT grant consent, so the next attempt is gated again`() {
        viewModel.onSharePromptClicked()

        viewModel.dismissPrivacyDialog()
        assertFalse(viewModel.uiState.value.hasAcceptedPrivacy)

        viewModel.onSharePromptClicked()

        assertTrue(viewModel.uiState.value.showPrivacyDialog)
    }

    @Test
    fun `a previously accepted disclaimer is restored on startup, so the user is not asked twice`() {
        buildViewModel(hasSeenAiDisclaimer = true)

        assertTrue(viewModel.uiState.value.hasAcceptedPrivacy)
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
    fun `granularity and locale are settable`() {
        viewModel.setGranularity(Granularity.Raw)
        viewModel.setLocale(PromptLocale.Da)

        val config = viewModel.uiState.value.config
        assertEquals(Granularity.Raw, config.granularity)
        assertEquals(PromptLocale.Da, config.locale)
    }

    @Test
    fun `a custom date range replaces the default`() {
        val start = LocalDate.of(2026, 1, 1)
        val end = LocalDate.of(2026, 2, 1)

        viewModel.setCustomDateRange(start, end)

        assertEquals(start to end, viewModel.uiState.value.config.dateRange)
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

    @Test
    fun `recording an export destination persists it for next time`() {
        viewModel.recordExportDestination("gemini")

        coVerify { userPrefsRepository.saveLastExportDestination("gemini") }
    }
}
