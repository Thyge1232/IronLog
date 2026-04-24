package com.example.mymenuapp.ui.screens.analytics

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.data.repository.AnalyticsRepository
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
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
    val exerciseName: String = "", // 🆕

    val sets: List<SetInput>
)

data class AiExportUiState(
    val isLoading: Boolean = false,
    val config: ExportConfig = ExportConfig(),
    val workouts: List<WorkoutWithExercisesAndSetsManual> = emptyList(),   // ✅ ændret
    val generatedPrompt: String = "",
    val generatedCsv: String = "",
    val tokenCount: Int = 0,
    val showPrivacyDialog: Boolean = false,
    val hasAcceptedPrivacy: Boolean = false,
    val errorMessage: String? = null
)

@HiltViewModel
class AiExportViewModel @Inject constructor(
    private val analyticsRepository: AnalyticsRepository,
    private val exerciseRepository: ExerciseRepository,
    private val userPrefsRepository: UserPreferencesRepository,
    private val promptEngine: AiReportEngine
) : ViewModel() {

    private val _uiState = MutableStateFlow(AiExportUiState())
    val uiState: StateFlow<AiExportUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val prefs = userPrefsRepository.userPreferencesFlow.first()
            _uiState.update { it.copy(hasAcceptedPrivacy = prefs.hasSeenAiDisclaimer) }
            loadData(getDefaultDateRange())
        }
    }

    private fun getDefaultDateRange(): Pair<LocalDate, LocalDate> {
        val end = LocalDate.now()
        return end.minusWeeks(4) to end
    }

    // I AiExportViewModel - denne er faktisk OK som den er:
    fun updateConfig(block: (ExportConfig) -> ExportConfig) {
        val newConfig = block(_uiState.value.config)
        _uiState.update { it.copy(config = newConfig) }
        loadData(newConfig.dateRange ?: getDefaultDateRange()) // ← bevarer range hvis sat
    }

    // I AiExportViewModel
    private fun loadData(range: Pair<LocalDate, LocalDate>) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val aggregates = withContext(Dispatchers.IO) {
                    analyticsRepository.getCompletedWorkoutsAggregated(range.first, range.second)
                }
                // Konverter til det format UI/ReportEngine forventer
                val workoutsForUi = aggregates.map { aggregate ->
                    WorkoutWithExercisesAndSetsManual(
                        workout = aggregate.workout,
                        exercises = aggregate.exercises.map { exAgg ->
                            val exerciseName = exerciseRepository.getExerciseById(exAgg.exercise.exerciseId)?.name
                                ?: "Exercise ${exAgg.exercise.exerciseId}"
                            ExerciseWithSetsManual(
                                exercise = exAgg.exercise,
                                exerciseName = exerciseName, // 🆕
                                sets = exAgg.sets
                            )
                        }
                    )
                }
                _uiState.update { it.copy(workouts = workoutsForUi, isLoading = false) }
                generateOutputs()
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, errorMessage = e.message) }
            }
        }
    }

    private fun generateOutputs() {
        val state = _uiState.value
        val config = state.config
        val workouts = state.workouts

        val (prompt, tokens) = promptEngine.generatePrompt(workouts, config)
        val csv = if (config.outputMode == OutputMode.CSV) {
            promptEngine.generateCsv(workouts, config)
        } else ""

        _uiState.update {
            it.copy(
                generatedPrompt = prompt,
                generatedCsv = csv,
                tokenCount = tokens
            )
        }
    }

    fun setCustomDateRange(start: LocalDate, end: LocalDate) {
        updateConfig { it.copy(dateRange = start to end) }
    }

    fun resetToDefaultDateRange() {
        updateConfig { it.copy(dateRange = null) }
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

    fun acceptPrivacy() {
        viewModelScope.launch {
            userPrefsRepository.setHasSeenAiDisclaimer(true)
            _uiState.update { it.copy(hasAcceptedPrivacy = true, showPrivacyDialog = false) }
        }
    }

    fun dismissPrivacyDialog() {
        _uiState.update { it.copy(showPrivacyDialog = false) }
    }

    fun prepareExport(onReady: () -> Unit) {
        if (!_uiState.value.hasAcceptedPrivacy) {
            _uiState.update { it.copy(showPrivacyDialog = true) }
        } else {
            onReady()
        }
    }

    fun sharePrompt(context: Context) {
        prepareExport {
            val prompt = _uiState.value.generatedPrompt
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, prompt)
            }
            context.startActivity(Intent.createChooser(intent, "Share AI Prompt"))
        }
    }

    fun openInChatGPT(context: Context) {
        prepareExport {
            val prompt = _uiState.value.generatedPrompt
            // Kopier til clipboard
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip = ClipData.newPlainText("IronLog Prompt", prompt)
            clipboard.setPrimaryClip(clip)

            // Åbn ChatGPT i browser (deep link med prompt virker ikke teknisk)
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://chat.openai.com"))
            context.startActivity(intent)
        }
    }

    fun shareCsv(context: Context) {
        prepareExport {
            val csv = _uiState.value.generatedCsv
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_TEXT, csv)
                putExtra(Intent.EXTRA_SUBJECT, "IronLog Export ${LocalDate.now()}")
            }
            context.startActivity(Intent.createChooser(intent, "Export CSV"))
        }
    }
}