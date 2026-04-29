package com.example.mymenuapp.ui.screens.analytics

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymenuapp.data.local.WorkoutExerciseSetJoin
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.data.repository.AnalyticsRepository
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.domain.BlockType
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import javax.inject.Inject

data class WorkoutWithExercisesAndSetsManual(
    val workout: PlannedWorkout,
    val exercises: List<ExerciseWithSetsManual>
)
data class WeeklyVolumeData(
    val muscleVolumes: Map<MuscleGroup, Double>,
    val avgRpe: Float?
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
    val availableExercises: List<ExerciseOption> = emptyList(), // ✅ TILFØJET (Løser fejlen)

    val weeklyVolumeSummary: Map<Int, WeeklyVolumeData> = emptyMap(), // ✅ Rettet type    val availableExercises: List<ExerciseOption> = emptyList(),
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
    val activeProgramContext: AiReportEngine.ActiveProgramContext? = null,
    val isExercisePickerVisible: Boolean = false,
    val exerciseSearchQuery: String = ""
)

@HiltViewModel
class AiExportViewModel @Inject constructor(
    private val analyticsRepository: AnalyticsRepository,
    private val exerciseRepository: ExerciseRepository,
    private val userPrefsRepository: UserPreferencesRepository,
    private val promptEngine: AiReportEngine,
    private val trainingProgramRepository: TrainingProgramRepository, // ← genindsat

    @ApplicationContext private val context: Context  // ← TILFØJET
) : ViewModel() {

    private val _uiState = MutableStateFlow(AiExportUiState())
    val uiState: StateFlow<AiExportUiState> = _uiState.asStateFlow()

    private var fetchJob: Job? = null
    private var generateJob: Job? = null
    private val _events = MutableSharedFlow<ExportEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<ExportEvent> = _events.asSharedFlow()

    // Cache til øvelsesnavne (undgå gentagne DB-kald under streaming)
    private val exerciseNameCache = mutableMapOf<Long, String>()

    // ----------------------------------------------------------------------
    // PRIVACY GUARD
    // ----------------------------------------------------------------------
    private fun guardPrivacy(block: suspend () -> Unit) {
        if (!_uiState.value.hasAcceptedPrivacy) {
            _uiState.update { it.copy(showPrivacyDialog = true) }
            return
        }
        viewModelScope.launch { block() }
    }

    // ✅ FIX: toggleExercisePicker metoden
    fun toggleExercisePicker(visible: Boolean) {
        _uiState.update { it.copy(isExercisePickerVisible = visible) }
    }

    // ✅ FIX: setSearchQuery metoden
    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(exerciseSearchQuery = query) }
    }
    // Opdateret onExerciseToggled (Uden double-trigger)
    fun onExerciseToggled(id: Long, selected: Boolean) {
        val currentIds = _uiState.value.config.strengthTrendExerciseIds.toMutableSet()
        if (selected) currentIds.add(id) else currentIds.remove(id)

        updateConfig { it.copy(strengthTrendExerciseIds = currentIds) }

        // Fire-and-forget persistens
        viewModelScope.launch { userPrefsRepository.saveAiSelectedExercises(currentIds) }
    }

    fun selectActiveExercises() {
        val activeIds = _uiState.value.workouts
            .flatMap { it.exercises }
            .filter { ex -> ex.sets.any { it.isCompleted } } // ✅ Kun gennemførte sæt
            .map { it.exercise.exerciseId }
            .toSet()

        updateConfig { it.copy(strengthTrendExerciseIds = activeIds) }
        viewModelScope.launch { userPrefsRepository.saveAiSelectedExercises(activeIds) }
    }

    fun clearAllExercises() {
        updateConfig { it.copy(strengthTrendExerciseIds = emptySet()) }
        viewModelScope.launch { userPrefsRepository.saveAiSelectedExercises(emptySet()) }
    }




    // ----------------------------------------------------------------------
    // DATA LOADING (til prompt – aggregat)
    // ----------------------------------------------------------------------
    private fun loadData(range: Pair<LocalDate, LocalDate>) {
        fetchJob?.cancel()
        fetchJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val aggregates = analyticsRepository.getCompletedWorkoutsAggregated(range.first, range.second)

                // 1. Data-opsamling (Navne og detaljer)
                val allBaseIds = aggregates.flatMap { it.exercises }.map { it.exercise.exerciseId }.toSet()
                val exerciseLookup = exerciseRepository.getExercisesByIds(allBaseIds).associateBy { it.id }


                val workoutsForUi = aggregates.map { aggregate ->
                    WorkoutWithExercisesAndSetsManual(
                        workout = aggregate.workout,
                        exercises = aggregate.exercises.map { exAgg ->
                            ExerciseWithSetsManual(
                                exercise = exAgg.exercise,
                                exerciseName = exerciseLookup[exAgg.exercise.exerciseId]?.name ?: "Exercise",
                                sets = exAgg.sets
                            )
                        }
                    )
                }

                // 2. Ugentlig aggregering (In-Memory)
                val weeklyVolume = workoutsForUi.groupBy {
                    it.workout.scheduledDate.get(java.time.temporal.IsoFields.WEEK_OF_WEEK_BASED_YEAR)
                }.mapValues { (_, weekWorkouts) ->
                    val acc = mutableMapOf<MuscleGroup, Double>()
                    val rpeList = mutableListOf<Float>()

                    weekWorkouts.forEach { w ->
                        w.exercises.forEach { ex ->
                            // Tæl kun hårde sæt (RPE >= 7 eller null-fallback)
                            val hardSets = ex.sets.filter { it.isCompleted && (it.rpe ?: 9f) >= 7f }

                            hardSets.forEach { set ->
                                set.rpe?.let { rpeList.add(it) } // Kun ægte logget RPE til snit

                                val details = exerciseLookup[ex.exercise.exerciseId]
                                // Vægtet volumen: 1.0 Primary, 0.5 Secondary
                                details?.primaryMuscles?.forEach { m -> acc[m] = (acc[m] ?: 0.0) + 1.0 }
                                details?.secondaryMuscles?.forEach { m -> acc[m] = (acc[m] ?: 0.0) + 0.5 }
                            }
                        }
                    }
                    val avgRpe = if (rpeList.isNotEmpty()) rpeList.average().toFloat() else null
                    WeeklyVolumeData(acc, avgRpe)
                }
                val activeProgram = withContext(Dispatchers.IO) {
                    trainingProgramRepository.getActiveProgramFlow().first()
                }?.let { program ->
                    AiReportEngine.ActiveProgramContext(
                        name = program.name,
                        blockType = BlockType.fromString(program.blockType),
                        week = program.currentWeek,
                        scheme = program.progressionScheme ?: ""
                    )
                }

                // 3. Persistens Sync
                val savedIds = userPrefsRepository.getAiSelectedExercises().first()
                val availableOptions = workoutsForUi.flatMap { it.exercises }
                    .distinctBy { it.exercise.exerciseId }
                    .map { ExerciseOption(it.exercise.exerciseId, it.exerciseName) }
                    .sortedBy { it.name }
                val validSavedIds = savedIds.intersect(availableOptions.map { it.id }.toSet())

                // 4. ÉN SAMLET STATE UPDATE (Vigtigt!)
                _uiState.update { it.copy(
                    workouts = workoutsForUi,
                    availableExercises = availableOptions,
                    weeklyVolumeSummary = weeklyVolume,
                    activeProgramContext = activeProgram,

                    config = it.config.copy(strengthTrendExerciseIds = validSavedIds),

                    isLoading = false
                )}

                scheduleGeneration()
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, errorMessage = e.message) }
            }
        }
    }

    fun toggleStrengthTrendExercise(exerciseId: Long) {
        updateConfig { config ->
            val current = config.strengthTrendExerciseIds
            val updated = if (exerciseId in current) current - exerciseId else current + exerciseId
            config.copy(strengthTrendExerciseIds = updated)
        }
    }
    // ----------------------------------------------------------------------
    // CSV GENERERING – STREAMING TIL FIL (OOM‑SIKKER)
    // ----------------------------------------------------------------------
    private suspend fun generateCsvToFile(
        start: LocalDate,
        end: LocalDate
    ): File {
        val cacheDir = context.cacheDir
        val csvFile = File(cacheDir, "ironlog_export_${System.currentTimeMillis()}.csv")

        csvFile.bufferedWriter().use { writer ->
            writer.write("date;exercise;setNumber;weight;reps;rpe;estimated1RM;volume;sleep;stress;sessionRPE;painLevel;painLocation;note\n")

            analyticsRepository.exportWorkoutDataFlow(start, end).collect { rows ->
                rows.forEach { row ->
                    val line = buildCsvLine(row)
                    writer.write(line)
                }
            }
        } // ← denne manglede

        return csvFile
    }

    private suspend fun buildCsvLine(row: WorkoutExerciseSetJoin): String {
        val exerciseName = exerciseNameCache.getOrPut(row.baseExerciseId) {
            exerciseRepository.getExerciseById(row.baseExerciseId)?.name ?: "Ex${row.baseExerciseId}"
        }
        return buildString {
            append("${row.scheduledDate};")
            append(escapeCsv(exerciseName)); append(';')
            append("${row.setNumber};")
            append("${row.weight};")
            append("${row.reps};")
            append("${row.rpe ?: ""};")
            append("${row.estimated1RM};")
            append("${row.volume};")
            append("${row.sleepQuality ?: ""};")
            append("${row.lifeStress ?: ""};")
            append("${row.sessionFatigueRating ?: ""};")
            append("${row.painLevel ?: ""};")
            append(escapeCsv(row.painLocation)); append(';')
            append(escapeCsv(row.setNote))
            append('\n')
        }
    }

    private fun escapeCsv(value: String?): String {
        if (value.isNullOrEmpty()) return ""
        return if (value.contains(";") || value.contains("\n") || value.contains("\"")) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }

    // ----------------------------------------------------------------------
    // PROMPT GENERERING (debounced)
    // ----------------------------------------------------------------------
    private fun scheduleGeneration() {
        generateJob?.cancel()
        generateJob = viewModelScope.launch(Dispatchers.Default) {
            _uiState.update { it.copy(isGenerating = true) }
            delay(300)
            val currentState = _uiState.value
            if (currentState.workouts.isNotEmpty()) {
                // ✅ Her sendes det 4. argument (weeklyVolumeSummary) med
                val (prompt, tokens) = promptEngine.generatePrompt(
                    currentState.workouts,
                    currentState.config,
                    currentState.activeProgramContext,
                    currentState.weeklyVolumeSummary
                )
                _uiState.update {
                    it.copy(
                        generatedPrompt = prompt,
                        tokenCount = tokens,
                        isGenerating = false
                    )
                }
            } else {
                _uiState.update { it.copy(isGenerating = false) }
            }
        }
    }

    // ----------------------------------------------------------------------
    // EXPORT HANDLERS
    // ----------------------------------------------------------------------
    fun onSharePromptClicked() = guardPrivacy {
        val prompt = _uiState.value.generatedPrompt
        _events.tryEmit(ExportEvent.SharePrompt(prompt))
    }

    fun onOpenInChatGptClicked() = guardPrivacy {
        val prompt = _uiState.value.generatedPrompt
        _events.tryEmit(ExportEvent.CopyAndOpenChatGpt(prompt))
    }

    // NY: CSV eksporteres som fil (ikke via event)
    fun onShareCsvClicked() = guardPrivacy {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val config = _uiState.value.config
                val range = config.dateRange ?: getDefaultDateRange()
                val csvFile = generateCsvToFile(range.first, range.second)

                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    csvFile
                )
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/csv"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(shareIntent, "Export CSV"))
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = e.message, isLoading = false) }
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    // ----------------------------------------------------------------------
    // CONFIG UPDATES
    // ----------------------------------------------------------------------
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

    // ----------------------------------------------------------------------
    // PRIVACY DIALOG
    // ----------------------------------------------------------------------
    fun acceptPrivacy() {
        viewModelScope.launch {
            userPrefsRepository.setHasSeenAiDisclaimer(true)
            _uiState.update { it.copy(hasAcceptedPrivacy = true, showPrivacyDialog = false) }
        }
    }

    fun dismissPrivacyDialog() {
        _uiState.update { it.copy(showPrivacyDialog = false) }
    }
}