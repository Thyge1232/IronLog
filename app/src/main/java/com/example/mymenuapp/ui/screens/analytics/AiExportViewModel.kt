package com.example.mymenuapp.ui.screens.analytics

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.mymenuapp.BuildConfig
import androidx.lifecycle.ViewModel
import androidx.core.content.FileProvider
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.example.mymenuapp.data.local.AppDatabase
import com.example.mymenuapp.data.models.ExerciseSlot
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.data.models.displayName
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.domain.ProgressionStrategyParser
import com.example.mymenuapp.domain.TimeSource
import java.time.Instant
import java.time.ZoneId
import com.example.mymenuapp.data.repository.AnalyticsRepository
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.LoggingRepository
import com.example.mymenuapp.data.repository.MuscleGroupTargetRepository
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.data.local.ProgramDao
import com.example.mymenuapp.data.local.WorkoutDao
import com.example.mymenuapp.domain.ai.AiPatchParser
import com.example.mymenuapp.domain.ai.AiPatchValidator
import com.example.mymenuapp.domain.ai.AiReportEngine
import com.example.mymenuapp.domain.ai.ExportConfig
import com.example.mymenuapp.domain.ai.Granularity
import com.example.mymenuapp.domain.ai.MetricType
import com.example.mymenuapp.domain.ai.ValidatedAiAction
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass
import java.io.File
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Named
import kotlin.coroutines.cancellation.CancellationException

@HiltViewModel
class AiExportViewModel @Inject constructor(
    private val analyticsRepository: AnalyticsRepository,
    private val exerciseRepository: ExerciseRepository,
    private val userPrefsRepository: UserPreferencesRepository,
    private val promptEngine: AiReportEngine,
    private val trainingProgramRepository: TrainingProgramRepository,
    private val loggingRepository: LoggingRepository,
    private val targetRepository: MuscleGroupTargetRepository,
    private val programDao: ProgramDao,
    private val workoutDao: WorkoutDao,
    private val db: AppDatabase,
    private val savedStateHandle: SavedStateHandle,
    @ApplicationContext private val context: Context,
    @Named("io_dispatcher") internal val ioDispatcher: CoroutineDispatcher,
    @Named("default_dispatcher") internal val defaultDispatcher: CoroutineDispatcher,
    private val timeSource: TimeSource,
    @Named("ironlog_json") private val json: Json = defaultIronLogJson,
) : ViewModel() {

    internal val _uiState = MutableStateFlow(AiExportUiState(today = today()))
    val uiState: StateFlow<AiExportUiState> = _uiState.asStateFlow()
    private var latestExtendedTrendData: Map<Long, List<Pair<LocalDate, Double>>>? = null
    private var fetchJob: Job? = null
    private var generateJob: Job? = null
    internal var lastImportUndo: AiImportUndo? = null
    private var presetExerciseIds: Set<Long>? = null
    /** The export the lifter asked for before consenting; run once after the dialog is accepted. */
    private var pendingPrivacyAction: (suspend () -> Unit)? = null
    // BUFFERED rather than a one-slot channel: the collector suspends in showSnackbar, so events
    // raised meanwhile would be dropped.
    internal val _events = Channel<ExportEvent>(Channel.BUFFERED)
    val events: Flow<ExportEvent> = _events.receiveAsFlow()

    internal val patchHandler = AiExportPatchHandler(
        programDao = programDao,
        workoutDao = workoutDao,
        db = db,
        trainingProgramRepository = trainingProgramRepository,
        exerciseRepository = exerciseRepository,
        loggingRepository = loggingRepository,
        userPrefsRepository = userPrefsRepository,
        timeSource = timeSource,
        ioDispatcher = ioDispatcher,
        defaultDispatcher = defaultDispatcher,
        json = json,
    )

    private val dataLoader = AiExportDataLoader(
        analyticsRepository = analyticsRepository,
        exerciseRepository = exerciseRepository,
        userPrefsRepository = userPrefsRepository,
        trainingProgramRepository = trainingProgramRepository,
        loggingRepository = loggingRepository,
        targetRepository = targetRepository,
        ioDispatcher = ioDispatcher,
        defaultDispatcher = defaultDispatcher,
        json = json,
    )


    init {
        viewModelScope.launch {
            val prefs = userPrefsRepository.userPreferencesFlow.first()
            _uiState.update { it.copy(hasAcceptedPrivacy = prefs.hasSeenAiDisclaimer) }
        }
        viewModelScope.launch { restoreStoredImportUndo() }
        // Keys match Screen.AiExport's route properties; renaming one there silently drops this.
        presetExerciseIds = savedStateHandle.get<LongArray>("keyLiftIds")?.toSet()?.takeIf { it.isNotEmpty() }
        val initialRange = initialDateRange()
        savedStateHandle["from_epoch_day"] = initialRange.first.toEpochDay()
        savedStateHandle["to_epoch_day"] = initialRange.second.toEpochDay()
        val restoredSearch = savedStateHandle.get<String>("exercise_search_query").orEmpty()
        val restoredPickerVisible = savedStateHandle.get<Boolean>("is_exercise_picker_visible") ?: false
        val initialProgramId = savedStateHandle.get<Long>("selected_program_id")
            ?: savedStateHandle.get<Long>("programId")?.takeIf { it != -1L }
        if (initialProgramId != null) {
            savedStateHandle["selected_program_id"] = initialProgramId
        }
        _uiState.update {
            it.copy(
                config = it.config.copy(dateRange = initialRange),
                exerciseSearchQuery = restoredSearch,
                isExercisePickerVisible = restoredPickerVisible
            )
        }
        loadData(initialRange, prefillFromKeyLifts = true)

        viewModelScope.launch {
            _uiState
                .map { it.config.dateRange }
                .distinctUntilChanged()
                .drop(1)
                .debounce(400)
                .collect { range ->
                    val resolved = range ?: getDefaultDateRange()
                    savedStateHandle["from_epoch_day"] = resolved.first.toEpochDay()
                    savedStateHandle["to_epoch_day"] = resolved.second.toEpochDay()
                    loadData(resolved, isUserInitiated = true)   // #3
                }
        }
    }

    fun onOpenInGeminiClicked() = guardPrivacy {
        refreshForExport(rebuildPrompt = true)
        val prompt = _uiState.value.generatedPrompt
        _events.trySend(ExportEvent.CopyAndOpenGemini(prompt))
    }

    fun updateConfig(block: (ExportConfig) -> ExportConfig) {
        _uiState.update { it.copy(config = block(it.config)) }
        scheduleGeneration()
    }
    // ----------------------------------------------------------------------
    // PRIVACY GUARD
    // ----------------------------------------------------------------------
    private fun guardPrivacy(
        action: AiExportPendingAction = AiExportPendingAction.PROMPT,
        block: suspend () -> Unit
    ) {
        if (!_uiState.value.hasAcceptedPrivacy) {
            pendingPrivacyAction = block
            _uiState.update { it.copy(showPrivacyDialog = true, pendingAction = action) }
            return
        }
        viewModelScope.launch { block() }
    }

    fun toggleExercisePicker(visible: Boolean) {
        savedStateHandle["is_exercise_picker_visible"] = visible
        _uiState.update { it.copy(isExercisePickerVisible = visible) }
    }

    fun setSearchQuery(query: String) {
        savedStateHandle["exercise_search_query"] = query
        _uiState.update { it.copy(exerciseSearchQuery = query) }
    }
    fun onExerciseToggled(id: Long, selected: Boolean) {
        presetExerciseIds = null
        val currentIds = _uiState.value.config.strengthTrendExerciseIds.toMutableSet()
        if (selected) currentIds.add(id) else currentIds.remove(id)
        updateConfig { it.copy(strengthTrendExerciseIds = currentIds) }
        viewModelScope.launch { userPrefsRepository.saveAiSelectedExercises(currentIds) }
        if (!selected) {
            val name = _uiState.value.availableExercises.firstOrNull { it.id == id }?.name
                ?: _uiState.value.orphanExerciseNames[id]
                ?: "Exercise"
            _events.trySend(ExportEvent.ShowUndo("Removed $name", id))
        }
    }

    // Undo re-adds without raising a new undo event, or the snackbar would offer to undo itself.
    fun restoreExercise(id: Long) = onExerciseToggled(id, true)

    // "Select" promises to extend, never to replace (owner_decisions 2026-08-13); the count is logged exercises.
    fun selectActiveExercises() {
        presetExerciseIds = null
        val activeIds = _uiState.value.workouts
            .flatMap { it.exercises }
            .filter { ex -> ex.sets.any { it.isCompleted } } // Only logged sets count.
            .map { it.exercise.exerciseId }
            .toSet()

        val merged = _uiState.value.config.strengthTrendExerciseIds + activeIds
        updateConfig { it.copy(strengthTrendExerciseIds = merged) }
        viewModelScope.launch { userPrefsRepository.saveAiSelectedExercises(merged) }
    }

    // Clear All is the biggest change, so it carries the same undo as a single removal.
    fun clearAllExercises() {
        presetExerciseIds = null
        val previous = _uiState.value.config.strengthTrendExerciseIds
        if (previous.isEmpty()) return
        updateConfig { it.copy(strengthTrendExerciseIds = emptySet()) }
        viewModelScope.launch { userPrefsRepository.saveAiSelectedExercises(emptySet()) }
        _events.trySend(
            ExportEvent.ShowUndoAll("Cleared ${previous.size} exercises", previous)
        )
    }

    fun restoreExercises(ids: Set<Long>) {
        presetExerciseIds = null
        updateConfig { it.copy(strengthTrendExerciseIds = ids) }
        viewModelScope.launch { userPrefsRepository.saveAiSelectedExercises(ids) }
    }

    // Cache copy of the prompt, so the transport can be inspected without the clipboard.
    // Nothing is written before consent: the file is the lifter's history in plain text.
    private suspend fun writePromptToCache(prompt: String) {
        if (!BuildConfig.DEBUG || prompt.isBlank() || !_uiState.value.hasAcceptedPrivacy) return
        runCatching {
            withContext(ioDispatcher) {
                File(context.cacheDir, "ironlog_prompt_latest.txt").writeText(prompt)
            }
        }.onFailure { Log.e("AiExport", "Could not write prompt copy", it) }
    }

    public override fun onCleared() {
        super.onCleared()
        runCatching {
            File(context.cacheDir, "ironlog_prompt_latest.txt").delete()
            File(context.cacheDir, "exports").deleteRecursively()
        }
    }

    internal fun loadData(
        range: Pair<LocalDate, LocalDate>,
        isUserInitiated: Boolean = false,
        prefillFromKeyLifts: Boolean = false,
    ) {   // #3
        fetchJob?.cancel()
        fetchJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val data = dataLoader.load(
                    range = range,
                    currentDateProvider = ::today,
                    presetExerciseIds = { presetExerciseIds },
                )
                latestExtendedTrendData = data.extendedTrendData
                // Only the first load: a list the user clears later stays empty (#86a).
                val trendIds = if (prefillFromKeyLifts && data.savedIds.isEmpty()) {
                    userPrefsRepository.getPinnedKeyLiftIds().first().orEmpty()
                } else data.savedIds
                _uiState.update { it.copy(
                    workouts = data.workouts,
                    availableExercises = data.availableExercises,
                    weeklyVolumeSummary = data.weeklyVolume,
                    activeProgramContext = data.programContext,
                    muscleTargets = data.effectiveTargets,
                    baselineTargets = data.baselineTargets,
                    orphanExerciseNames = data.orphanNames,
                    config = it.config.copy(strengthTrendExerciseIds = trendIds, dateRange = range),
                    isLoading = false
                )}
                if (isUserInitiated && data.droppedTrendCount > 0) {
                    _events.trySend(
                        ExportEvent.ShowInfo("${data.droppedTrendCount} trend exercise(s) have no data in this period — still selected, remove via ×")
                    )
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

    private suspend fun generateCsvToFile(start: LocalDate, end: LocalDate): File = withContext(ioDispatcher) {
        // A completed workout with no planned exercise arrives as one LEFT JOIN row with null ids;
        // it has no name and would otherwise export as `Ex0`.
        val allRows = analyticsRepository.exportWorkoutDataFlow(start, end).first()
            .filter { it.exerciseId != null }
        val allBaseIds = allRows.mapNotNull { it.baseExerciseId }.toSet()
        val nameMap = exerciseRepository.getExercisesByIds(allBaseIds)
            .associate { it.id to it.displayName() }

        val exMaxBySessionExercise: Map<Pair<Long, Long>, Double> = allRows
            .filter { it.setCompleted == true }
            .mapNotNull { row ->
                val baseId = row.baseExerciseId ?: row.exerciseId ?: return@mapNotNull null
                (row.workoutId to baseId) to (row.weight ?: 0.0)
            }
            .groupBy({ it.first }, { it.second })
            .mapValues { (_, weights) -> weights.max() }

        val adherenceByWorkout: Map<Long, Int?> = allRows
            .groupBy { it.workoutId }
            .mapValues { (_, rows) ->
                // Same warm-up rule as the prompt's adherence figure; back-offs are scored
                // against the back-off RPE, so this map must match `rpeAdherence`.
                val samples = rows
                    .filter { row ->
                        val baseId = row.baseExerciseId ?: row.exerciseId
                        row.setId != null && promptEngine.isLoggedSet(
                            isCompleted = row.setCompleted == true,
                            weight = row.weight ?: 0.0,
                            exMax = baseId?.let { exMaxBySessionExercise[row.workoutId to it] } ?: 0.0
                        )
                    }
                    .map { row ->
                        row.rpe to promptEngine.resolveSetTargetRpe(
                            row.progressionStrategyJson,
                            row.targetRpe,
                            row.setNumber ?: 1
                        )
                    }
                promptEngine.computeRpeAdherence(samples)?.percent
            }

        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val csvFile = File(exportDir, "ironlog_export_latest.csv")
        csvFile.bufferedWriter().use { writer ->
            // No trailing `note` column: no screen could write set_inputs.note, so it was always empty.
            writer.write("date,exercise,setNumber,weight,reps,rpe,estimated1RM,volume,sleep,stress,sessionRPE,rpeAdherence,durationMinutes,blockType,weekInBlock\n")

            allRows.forEach { row ->
                buildCsvLine(row, nameMap, adherenceByWorkout)?.let { writer.write(it) }
            }
        }
        csvFile
    }

    private fun scheduleGeneration() {
        generateJob?.cancel()
        generateJob = viewModelScope.launch(defaultDispatcher) {
            _uiState.update { it.copy(isGenerating = true) }
            try {
                delay(300)
                val (prompt, tokens) = buildPrompt()
                _uiState.update { it.copy(generatedPrompt = prompt, tokenCount = tokens) }
                writePromptToCache(prompt)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("AiExport", "Prompt generation failed", e)
                _uiState.update { it.copy(errorMessage = "Prompt generation failed: ${e.message}") }
            } finally {
                _uiState.update { it.copy(isGenerating = false) }
            }
        }
    }

    /** The prompt for the state as it is now; empty when there is nothing to export. */
    private fun buildPrompt(): Pair<String, Int> {
        val state = _uiState.value
        if (state.workouts.isEmpty()) return "" to 0
        return promptEngine.generatePrompt(
            workouts = state.workouts,
            config = state.config,
            activeProgram = state.activeProgramContext,
            weeklyVolume = state.weeklyVolumeSummary,
            extendedTrendData = latestExtendedTrendData,
            muscleTargets = state.muscleTargets,
            baselineTargets = state.baselineTargets,
            today = today(),
        )
    }

    /** The primary CTA copies a lifter's training history out of the app, so it goes through the same gate. */
    fun onCopyPromptClicked() = guardPrivacy {
        refreshForExport(rebuildPrompt = true)
        val prompt = _uiState.value.generatedPrompt
        if (prompt.isBlank()) return@guardPrivacy
        copyPromptToClipboard(context, prompt)
        _events.trySend(ExportEvent.ShowInfo("Prompt copied to clipboard"))
    }

    fun onOpenInChatGptClicked() = guardPrivacy {
        refreshForExport(rebuildPrompt = true)
        val prompt = _uiState.value.generatedPrompt
        _events.trySend(ExportEvent.CopyAndOpenChatGpt(prompt))
    }


    fun onShareCsvClicked() = guardPrivacy(AiExportPendingAction.CSV) {
        refreshForExport(rebuildPrompt = false)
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
            val chooserIntent = Intent.createChooser(shareIntent, "Export CSV").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching {
                context.startActivity(chooserIntent)
            }.onFailure { e ->
                _uiState.update { it.copy(errorMessage = "No app available to export CSV file.") }
            }

        } catch (e: Exception) {
            _uiState.update { it.copy(errorMessage = e.message, isLoading = false) }
        } finally {
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    // ----------------------------------------------------------------------
    // CONFIG UPDATES
    // ----------------------------------------------------------------------

    private fun today(): LocalDate =
        Instant.ofEpochMilli(timeSource.wallClockMs())
            .atZone(ZoneId.systemDefault())
            .toLocalDate()

    /** Re-reads the clock when an export runs, not only on resume; true when the day moved. */
    fun refreshToday(): Boolean {
        val state = _uiState.value
        val now = today()
        if (now == state.today) return false
        // The chips are relative to `today`: a preset must stay selected instead of silently
        // turning into a custom window. A custom window keeps the dates the lifter picked.
        val movedRange = state.config.dateRange
            ?.let { range -> periodPresets(state.today).firstOrNull { it.second == range } }
            ?.let { preset -> periodPresets(now).firstOrNull { it.first == preset.first }?.second }
        _uiState.update {
            it.copy(
                today = now,
                config = if (movedRange != null) it.config.copy(dateRange = movedRange) else it.config
            )
        }
        return true
    }

    /** The day and prompt are recomputed when the export runs, not only when the screen opened. */
    private suspend fun refreshForExport(rebuildPrompt: Boolean) {
        refreshToday()
        if (!rebuildPrompt || _uiState.value.workouts.isEmpty()) return
        val (prompt, tokens) = withContext(defaultDispatcher) { buildPrompt() }
        _uiState.update { it.copy(generatedPrompt = prompt, tokenCount = tokens) }
        writePromptToCache(prompt)
    }

    internal fun getDefaultDateRange(): Pair<LocalDate, LocalDate> {
        val end = today()
        return end.minusWeeks(4) to end
    }

    // The Progress chip sends both ends, so 6M reopens as six calendar months, not 26 weeks.
    private fun initialDateRange(): Pair<LocalDate, LocalDate> {
        val fromEpoch = savedStateHandle.get<Long>("from_epoch_day")
        val toEpoch = savedStateHandle.get<Long>("to_epoch_day")
        if (fromEpoch != null && toEpoch != null && fromEpoch <= toEpoch) {
            return LocalDate.ofEpochDay(fromEpoch) to LocalDate.ofEpochDay(toEpoch)
        }
        val from = routeDate("fromDate")
        val to = routeDate("toDate")
        if (from == null || to == null || from.isAfter(to)) return getDefaultDateRange()
        return from to to
    }

    /** Null when the route carried no date or one that does not parse. */
    private fun routeDate(key: String): LocalDate? =
        savedStateHandle.get<String>(key)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

    fun setCustomDateRange(start: LocalDate, end: LocalDate) {
        savedStateHandle["from_epoch_day"] = start.toEpochDay()
        savedStateHandle["to_epoch_day"] = end.toEpochDay()
        updateConfig { it.copy(dateRange = start to end) }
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

    fun acceptPrivacy() {
        _uiState.update { it.copy(hasAcceptedPrivacy = true, showPrivacyDialog = false, pendingAction = null) }
        val pending = pendingPrivacyAction
        pendingPrivacyAction = null
        viewModelScope.launch {
            userPrefsRepository.setHasSeenAiDisclaimer(true)
            // A prompt generated before consent was never cached; the copy follows the consent.
            writePromptToCache(_uiState.value.generatedPrompt)
            pending?.invoke()
        }
    }

    /** See WorkoutSessionViewModel.clearError — this ViewModel's five error paths were silent too. */
    fun clearError() {
        if (_uiState.value.errorMessage != null) _uiState.update { it.copy(errorMessage = null) }
    }

    fun dismissPrivacyDialog() {
        pendingPrivacyAction = null
        _uiState.update { it.copy(showPrivacyDialog = false, pendingAction = null) }
    }
}
