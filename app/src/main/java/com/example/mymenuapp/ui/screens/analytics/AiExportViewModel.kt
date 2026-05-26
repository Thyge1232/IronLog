package com.example.mymenuapp.ui.screens.analytics

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymenuapp.data.local.WorkoutExerciseSetJoin
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.data.models.WorkoutDayTemplate
import com.example.mymenuapp.data.repository.AnalyticsRepository
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.HardSetConstants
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
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.roundToInt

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

private data class LoadDataResult(
    val workoutsForUi: List<WorkoutWithExercisesAndSetsManual>,
    val availableOptions: List<ExerciseOption>,
    val weeklyVolume: Map<Int, WeeklyVolumeData>,
    val extendedTrendData: Map<Long, List<Pair<LocalDate, Double>>>?,
    val extendedFrequencyWeeks: Map<Int, List<LocalDate>>,
    val programContext: AiReportEngine.ActiveProgramContext?,
    val validSavedIds: Set<Long>
)
sealed class ExportEvent {
    data class SharePrompt(val prompt: String) : ExportEvent()
    data class CopyAndOpenChatGpt(val prompt: String) : ExportEvent()
    data class ShareCsv(val csvContent: String) : ExportEvent()
}

data class AiExportUiState(
    val availableExercises: List<ExerciseOption> = emptyList(),
    val muscleTargets: Map<MuscleGroup, Int> = emptyMap(), // ✅ NY

    val weeklyVolumeSummary: Map<Int, WeeklyVolumeData> = emptyMap(),
    val isLoading: Boolean = false,
    val isGenerating: Boolean = false,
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
    private val trainingProgramRepository: TrainingProgramRepository,
    private val targetRepository: com.example.mymenuapp.data.repository.MuscleGroupTargetRepository, // ✅ NY
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(AiExportUiState())
    val uiState: StateFlow<AiExportUiState> = _uiState.asStateFlow()
    private var cachedFrequencyData: Map<Int, List<LocalDate>>? = null
    private var latestExtendedTrendData: Map<Long, List<Pair<LocalDate, Double>>>? = null
    private var fetchJob: Job? = null
    private var generateJob: Job? = null
    private val _events = MutableSharedFlow<ExportEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<ExportEvent> = _events.asSharedFlow()


    init {
        // 1. Kør første load synkront for at undgå 400ms forsinkelse ved koldstart
        loadData(getDefaultDateRange())

        // 2. Overvåg fremtidige ændringer
        viewModelScope.launch {
            _uiState
                .map { it.config.dateRange }
                .distinctUntilChanged()
                .drop(1) // ✅ FIX: Ignorerer den første emission (null/default), som allerede er loadet ovenfor
                .debounce(400)
                .collect { range ->
                    loadData(range ?: getDefaultDateRange())
                }
        }
    }

    private var cachedSplitDescription: String? = null
    private var cachedSplitProgramId: Long? = null


    private fun buildSplitDescription(days: List<WorkoutDayTemplate>): String {
        if (days.isEmpty()) return "Program has no workout days defined"
        val sorted = days.sortedBy { it.orderIndex }
        return sorted.joinToString(", ") { day ->
            val label = if (day.isRestDay) "Rest" else day.name
            "Day ${day.orderIndex + 1}: $label"
        }
    }

    fun updateConfig(block: (ExportConfig) -> ExportConfig) {
        _uiState.update { it.copy(config = block(it.config)) }
        scheduleGeneration()
    }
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

    fun toggleExercisePicker(visible: Boolean) {
        _uiState.update { it.copy(isExercisePickerVisible = visible) }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(exerciseSearchQuery = query) }
    }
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
                // Room-kald kører allerede på IO dispatcher internt
                val aggregates = analyticsRepository.getCompletedWorkoutsAggregated(range.first, range.second)

                val allBaseIds = aggregates.flatMap { it.exercises }.map { it.exercise.exerciseId }.toSet()
                val exerciseLookup = exerciseRepository.getExercisesByIds(allBaseIds).associateBy { it.id }

                val sessionCountMap = mutableMapOf<Long, Int>()
                aggregates.forEach { w ->
                    w.exercises.map { it.exercise.exerciseId }.distinct().forEach { id ->
                        sessionCountMap[id] = (sessionCountMap[id] ?: 0) + 1
                    }
                }

                val availableOptions = aggregates
                    .flatMap { it.exercises }
                    .distinctBy { it.exercise.exerciseId }
                    .map { exAgg ->
                        val ex = exerciseLookup[exAgg.exercise.exerciseId]
                        ExerciseOption(
                            id = exAgg.exercise.exerciseId,
                            name = ex?.name ?: "Exercise",
                            sessionCount = sessionCountMap[exAgg.exercise.exerciseId] ?: 0,
                            equipment = ex?.equipment?.name,
                            brand = ex?.brand
                        )
                    }
                    .sortedBy { it.name }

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

                // CPU-tung aggregation - kør på Default dispatcher
                val weeklyVolume = withContext(Dispatchers.Default) {
                    workoutsForUi.groupBy { workout ->
                        val d = workout.workout.scheduledDate
                        val weekYear = d.get(java.time.temporal.IsoFields.WEEK_BASED_YEAR)
                        val week = d.get(java.time.temporal.IsoFields.WEEK_OF_WEEK_BASED_YEAR)
                        weekYear * 100 + week
                    }.mapValues { (_, weekWorkouts) ->
                        val acc = mutableMapOf<MuscleGroup, Double>()
                        val rpeList = mutableListOf<Float>()

                        weekWorkouts.forEach { w ->
                            w.exercises.forEach { ex ->
                                val hardSets = ex.sets.filter { HardSetConstants.isHardSet(it) }
                                hardSets.forEach { set ->
                                    set.rpe?.let { rpeList.add(it) }
                                    val details = exerciseLookup[ex.exercise.exerciseId]
                                    details?.primaryMuscles?.forEach { m -> acc[m] = (acc[m] ?: 0.0) + 1.0 }
                                    details?.secondaryMuscles?.forEach { m -> acc[m] = (acc[m] ?: 0.0) + 0.5 }
                                }
                            }
                        }
                        val avgRpe = if (rpeList.isNotEmpty()) rpeList.average().toFloat() else null
                        WeeklyVolumeData(acc, avgRpe)
                    }
                }

                val savedIds = userPrefsRepository.getAiSelectedExercises().first()
                val validSavedIds = savedIds.intersect(availableOptions.map { it.id }.toSet())
                val now = LocalDate.now()
                val trendStart = minOf(range.first, now.minusWeeks(4))

                val extendedTrendData = if (validSavedIds.isNotEmpty()) {
                    analyticsRepository.getExtended1RMTrendData(validSavedIds, trendStart, range.second)
                } else null

                val frequencyEnd = range.second
                val frequencyStart = minOf(range.first, now.minusWeeks(8))
                val extendedFrequencyDays = withContext(Dispatchers.IO) {
                    analyticsRepository.getCompletedWorkoutDatesInRange(frequencyStart, frequencyEnd)
                }

                // ✅ FIX 2: Pad missing weeks to prevent statistical bias (De "Forsvundne Uger")
                val groupedDays = extendedFrequencyDays.groupBy { d ->
                    val weekYear = d.get(java.time.temporal.IsoFields.WEEK_BASED_YEAR)
                    val week = d.get(java.time.temporal.IsoFields.WEEK_OF_WEEK_BASED_YEAR)
                    weekYear * 100 + week
                }
                val paddedFrequencyWeeks = mutableMapOf<Int, List<LocalDate>>()
                var currentDate = frequencyStart.with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY))
                while (!currentDate.isAfter(frequencyEnd)) {
                    val weekYear = currentDate.get(java.time.temporal.IsoFields.WEEK_BASED_YEAR)
                    val week = currentDate.get(java.time.temporal.IsoFields.WEEK_OF_WEEK_BASED_YEAR)
                    val key = weekYear * 100 + week
                    paddedFrequencyWeeks[key] = groupedDays[key] ?: emptyList()
                    currentDate = currentDate.plusWeeks(1)
                }
                cachedFrequencyData = paddedFrequencyWeeks

                val activeProgram = withContext(Dispatchers.IO) {
                    trainingProgramRepository.getActiveProgramFlow().first()
                }
                val programContext = activeProgram?.let { program ->
                    val splitDesc = cachedSplitDescription?.takeIf { cachedSplitProgramId == program.id }
                        ?: run {
                            val days = withContext(Dispatchers.IO) {
                                trainingProgramRepository.getWorkoutDaysForProgram(program.id).first()
                            }
                            buildSplitDescription(days)
                        }
                    cachedSplitDescription = splitDesc
                    cachedSplitProgramId = program.id

                    AiReportEngine.ActiveProgramContext(
                        name = program.name,
                        blockType = BlockType.fromString(program.blockType),
                        week = program.currentWeek,
                        scheme = program.progressionScheme ?: " ",
                        splitDescription = splitDesc,
                        programId = program.id,
                        extendedFrequencyWeeks = cachedFrequencyData,
                    )
                }

                // ✅ FIX 1: Hent og beregn effektive volumen-targets (Kontekst-blindhed)
                val baselineTargets = withContext(Dispatchers.IO) {
                    targetRepository.getAllTargetsFlow().first()
                }
                val volumeMultiplier = programContext?.blockType?.weekConfig(programContext.week)?.volumeMultiplier ?: 1.0f
                val effectiveTargets = com.example.mymenuapp.data.models.MuscleGroup.entries.associateWith { muscle ->
                    val baseline = baselineTargets[muscle] ?: 12 // Fallback default
                    (baseline * volumeMultiplier).roundToInt().coerceIn(2, 36)
                }

                _uiState.update { it.copy(
                    workouts = workoutsForUi,
                    availableExercises = availableOptions,
                    weeklyVolumeSummary = weeklyVolume,
                    activeProgramContext = programContext,
                    muscleTargets = effectiveTargets, // ✅ Sendes med til UI state
                    config = it.config.copy(strengthTrendExerciseIds = validSavedIds),
                    isLoading = false
                )}

                // Sync kun config hvis der er en reel ændring
                val currentIds = _uiState.value.config.strengthTrendExerciseIds
                if (currentIds != validSavedIds && validSavedIds.isNotEmpty()) {
                    updateConfig { it.copy(strengthTrendExerciseIds = validSavedIds) }
                }

                scheduleGeneration()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("AiExport", "Data loading failed", e)
                _uiState.update { it.copy(isLoading = false, errorMessage = e.message) }
            }
        }
    }


    // ----------------------------------------------------------------------
    // CSV GENERERING – STREAMING TIL FIL (OOM‑SIKKER)
    // ----------------------------------------------------------------------
    private suspend fun generateCsvToFile(start: LocalDate, end: LocalDate): File {
        val allRows = analyticsRepository.exportWorkoutDataFlow(start, end).first()
        val allBaseIds = allRows.map { it.baseExerciseId }.toSet()
        val nameMap = exerciseRepository.getExercisesByIds(allBaseIds)
            .associate { it.id to it.name }

        val csvFile = File(context.cacheDir, "ironlog_export_latest.csv")
        csvFile.bufferedWriter().use { writer ->
            writer.write("date,exercise,setNumber,weight,reps,rpe,estimated1RM,volume,sleep,stress,sessionRPE,painLevel,painLocation,note\n")
            allRows.forEach { row -> writer.write(buildCsvLine(row, nameMap)) }
        }
        return csvFile
    }
    // Ikke længere suspend — kun map-opslag
    private fun buildCsvLine(row: WorkoutExerciseSetJoin, nameMap: Map<Long, String>): String {
        val exerciseName = nameMap[row.baseExerciseId] ?: "Ex${row.baseExerciseId}"
        return buildString {
            append("${row.scheduledDate},")
            append(escapeCsv(exerciseName)); append(',')
            append("${row.setNumber},")
            append("${row.weight},")
            append("${row.reps},")
            append("${row.rpe ?: ""},")
            append("${row.estimated1RM},")
            append("${row.volume},")
            append("${row.sleepQuality ?: ""},")
            append("${row.lifeStress ?: ""},")
            append("${row.sessionFatigueRating ?: ""},")
            append("${row.painLevel ?: ""},")
            append(escapeCsv(row.painLocation)); append(',')
            append(escapeCsv(row.setNote))
            append('\n')
        }
    }

    private fun escapeCsv(value: String?): String {
        if (value.isNullOrEmpty()) return ""
        return if (value.contains(",") || value.contains("\n") || value.contains("\"")) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }

    // PROMPT GENERERING (debounced)
    // ----------------------------------------------------------------------
    private fun scheduleGeneration() {
        generateJob?.cancel()
        generateJob = viewModelScope.launch(Dispatchers.Default) {
            _uiState.update { it.copy(isGenerating = true) }
            try {
                delay(300)
                val currentState = _uiState.value
                if (currentState.workouts.isNotEmpty()) {
                    val extendedDataSnapshot = latestExtendedTrendData

                    val (prompt, tokens) = promptEngine.generatePrompt(
                        workouts = currentState.workouts,
                        config = currentState.config,
                        activeProgram = currentState.activeProgramContext,
                        weeklyVolume = currentState.weeklyVolumeSummary,
                        extendedTrendData = extendedDataSnapshot,
                        muscleTargets = currentState.muscleTargets
                    )

                    _uiState.update { it.copy(
                        generatedPrompt = prompt,
                        tokenCount = tokens,
                        isGenerating = false
                    )}
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("AiExport", "Prompt generation failed", e)
                _uiState.update { it.copy(
                    errorMessage = "Prompt generation failed: ${e.message}",
                    isGenerating = false
                )}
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
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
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

}