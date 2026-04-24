package com.example.mymenuapp.ui.screens.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.data.repository.AnalyticsRepository
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.domain.BlockType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import javax.inject.Inject

data class WorkoutWithExercisesAndSetsManual(
    val workout: PlannedWorkout,
    val exercises: List<ExerciseWithSetsManual>
)

data class ExerciseWithSetsManual(
    val exercise: PlannedExercise,
    val exerciseName: String = "",
    val sets: List<SetInput>
)
sealed class ExportEvent {
    data class SharePrompt(val prompt: String) : ExportEvent()
    data class CopyAndOpenChatGpt(val prompt: String) : ExportEvent()
    data class ShareCsv(val csvContent: String) : ExportEvent()
}

data class AiExportUiState(
    val isLoading: Boolean = false,
    val isGenerating: Boolean = false,               // ny – spinner / disable knapper
    val config: ExportConfig = ExportConfig(),
    val workouts: List<WorkoutWithExercisesAndSetsManual> = emptyList(),
    val generatedPrompt: String = "",
    val generatedCsv: String = "",
    val tokenCount: Int = 0,
    val showPrivacyDialog: Boolean = false,
    val hasAcceptedPrivacy: Boolean = false,
    val errorMessage: String? = null,
    val activeProgramContext: AiReportEngine.ActiveProgramContext? = null
)

@HiltViewModel
class AiExportViewModel @Inject constructor(
    private val analyticsRepository: AnalyticsRepository,
    private val exerciseRepository: ExerciseRepository,
    private val userPrefsRepository: UserPreferencesRepository,
    private val trainingProgramRepository: TrainingProgramRepository,
    private val promptEngine: AiReportEngine
) : ViewModel() {

    private val _uiState = MutableStateFlow(AiExportUiState())
    val uiState: StateFlow<AiExportUiState> = _uiState.asStateFlow()

    // separate jobs for fetch and generation – kun én af hver ad gangen
    private var fetchJob: Job? = null
    private var generateJob: Job? = null
    private val _events = MutableSharedFlow<ExportEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<ExportEvent> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            val prefs = userPrefsRepository.userPreferencesFlow.first()
            _uiState.update { it.copy(hasAcceptedPrivacy = prefs.hasSeenAiDisclaimer) }

            // Reaktivt aktivt program
            viewModelScope.launch {
                trainingProgramRepository.getActiveProgramFlow()
                    .collect { program ->
                        val context = program?.let {
                            AiReportEngine.ActiveProgramContext(
                                name = it.name,
                                blockType = BlockType.fromString(it.blockType)
                                    ?: BlockType.ACCUMULATION,
                                week = it.currentWeek,
                                scheme = it.progressionScheme ?: "RPE-based"
                            )
                        }
                        _uiState.update { it.copy(activeProgramContext = context) }
                        scheduleGeneration()   // prompt skal opdateres når program skifter
                    }
            }

            // Indlæs startdata
            loadData(LocalDate.now().minusWeeks(4) to LocalDate.now())
        }
    }

    private fun guardPrivacy(block: suspend () -> Unit) {
        if (!_uiState.value.hasAcceptedPrivacy) {
            _uiState.update { it.copy(showPrivacyDialog = true) }
            return
        }
    }

    // ──────────────────────────────────────
    // DATA LOADING
    // ──────────────────────────────────────
    private fun loadData(range: Pair<LocalDate, LocalDate>) {
        fetchJob?.cancel()
        fetchJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val aggregates = withContext(Dispatchers.IO) {
                    analyticsRepository.getCompletedWorkoutsAggregated(range.first, range.second)
                }
                val workoutsForUi = aggregates.map { aggregate ->
                    WorkoutWithExercisesAndSetsManual(
                        workout = aggregate.workout,
                        exercises = aggregate.exercises.map { exAgg ->
                            val exerciseName = exerciseRepository.getExerciseById(exAgg.exercise.exerciseId)?.name
                                ?: "Exercise ${exAgg.exercise.exerciseId}"
                            ExerciseWithSetsManual(
                                exercise = exAgg.exercise,
                                exerciseName = exerciseName,
                                sets = exAgg.sets
                            )
                        }
                    )
                }
                _uiState.update { it.copy(workouts = workoutsForUi, isLoading = false) }
                scheduleGeneration()   // ny data klar → generér nyt output
            } catch (e: Exception) {
                if (isActive) {
                    _uiState.update { it.copy(isLoading = false, errorMessage = e.message) }
                }
            }
        }
    }

    // ──────────────────────────────────────
    // DEBOUNCED GENERATION
    // ──────────────────────────────────────
    private fun scheduleGeneration() {
        generateJob?.cancel()
        generateJob = viewModelScope.launch(Dispatchers.Default) {
            _uiState.update { it.copy(isGenerating = true) }
            delay(300)   // vent 300 ms på yderligere ændringer
            val currentState = _uiState.value
            // Kun generer hvis der overhovedet er data
            if (currentState.workouts.isNotEmpty()) {
                val (prompt, tokens) = promptEngine.generatePrompt(
                    currentState.workouts,
                    currentState.config,
                    currentState.activeProgramContext
                )
                val csv = if (currentState.config.outputMode == OutputMode.CSV) {
                    promptEngine.generateCsv(
                        currentState.workouts,
                        currentState.config,
                        currentState.activeProgramContext
                    )
                } else ""

                _uiState.update {
                    it.copy(
                        generatedPrompt = prompt,
                        generatedCsv = csv,
                        tokenCount = tokens,
                        isGenerating = false
                    )
                }
            } else {
                _uiState.update { it.copy(isGenerating = false) }
            }
        }
    }

    // ──────────────────────────────────────
    // CONFIG UPDATES (ingen direkte generering)
    // ──────────────────────────────────────
    fun updateConfig(block: (ExportConfig) -> ExportConfig) {
        val oldConfig = _uiState.value.config
        val newConfig = block(oldConfig)
        _uiState.update { it.copy(config = newConfig) }

        if (newConfig.dateRange != oldConfig.dateRange) {
            loadData(newConfig.dateRange ?: getDefaultDateRange())
        } else {
            scheduleGeneration()
        }
    }

    private fun getDefaultDateRange(): Pair<LocalDate, LocalDate> {
        val end = LocalDate.now()
        return end.minusWeeks(4) to end
    }

    fun setCustomDateRange(start: LocalDate, end: LocalDate) {
        updateConfig { it.copy(dateRange = start to end) }
    }



    fun onFocusChanged(focus: AiCoachingFocus) {
        updateConfig { it.copy(focus = focus) }
    }

    fun toggleMetric(metric: MetricType) {
        updateConfig { config ->
            val newMetrics = if (metric in config.includedMetrics) {
                config.includedMetrics - metric
            } else {
                config.includedMetrics + metric
            }
            config.copy(includedMetrics = newMetrics)
        }
    }

    fun setGranularity(granularity: Granularity) {
        updateConfig { it.copy(granularity = granularity) }
    }

    fun setOutputMode(mode: OutputMode) {
        updateConfig { it.copy(outputMode = mode) }
    }

    // ──────────────────────────────────────
    // PRIVACY & EXPORT (uændret)
    // ──────────────────────────────────────
    fun acceptPrivacy() {
        viewModelScope.launch {
            userPrefsRepository.setHasSeenAiDisclaimer(true)
            _uiState.update { it.copy(hasAcceptedPrivacy = true, showPrivacyDialog = false) }
        }
    }

    fun dismissPrivacyDialog() {
        _uiState.update { it.copy(showPrivacyDialog = false) }
    }


    fun onSharePromptClicked() = guardPrivacy {
        val prompt = _uiState.value.generatedPrompt
        _events.tryEmit(ExportEvent.SharePrompt(prompt))
    }

    fun onOpenInChatGptClicked() = guardPrivacy {
        val prompt = _uiState.value.generatedPrompt
        _events.tryEmit(ExportEvent.CopyAndOpenChatGpt(prompt))
    }

    fun onShareCsvClicked() = guardPrivacy {
        val csv = _uiState.value.generatedCsv
        _events.tryEmit(ExportEvent.ShareCsv(csv))
    }

}