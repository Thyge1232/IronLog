package com.example.mymenuapp.ui.screens.analytics

import android.content.Context
import android.content.Intent
import android.util.Log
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
    @Named("io_dispatcher") private val ioDispatcher: CoroutineDispatcher,
    @Named("default_dispatcher") private val defaultDispatcher: CoroutineDispatcher,
    private val timeSource: TimeSource,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AiExportUiState(today = today()))
    val uiState: StateFlow<AiExportUiState> = _uiState.asStateFlow()
    private var latestExtendedTrendData: Map<Long, List<Pair<LocalDate, Double>>>? = null
    private var fetchJob: Job? = null
    private var generateJob: Job? = null
    private var lastImportUndo: AiImportUndo? = null
    private var presetExerciseIds: Set<Long>? = null
    /** The export the lifter asked for before consenting; run once after the dialog is accepted. */
    private var pendingPrivacyAction: (suspend () -> Unit)? = null
    // BUFFERED rather than a one-slot channel: the collector suspends in showSnackbar, so events
    // raised meanwhile would be dropped.
    private val _events = Channel<ExportEvent>(Channel.BUFFERED)
    val events: Flow<ExportEvent> = _events.receiveAsFlow()

    private val dataLoader = AiExportDataLoader(
        analyticsRepository = analyticsRepository,
        exerciseRepository = exerciseRepository,
        userPrefsRepository = userPrefsRepository,
        trainingProgramRepository = trainingProgramRepository,
        loggingRepository = loggingRepository,
        targetRepository = targetRepository,
        ioDispatcher = ioDispatcher,
        defaultDispatcher = defaultDispatcher,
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
        if (prompt.isBlank() || !_uiState.value.hasAcceptedPrivacy) return
        runCatching {
            withContext(ioDispatcher) {
                File(context.cacheDir, "ironlog_prompt_latest.txt").writeText(prompt)
            }
        }.onFailure { Log.e("AiExport", "Could not write prompt copy", it) }
    }

    private fun loadData(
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

        val exMaxByExercise: Map<Long, Double> = allRows
            .filter { it.setCompleted == true }
            .mapNotNull { row ->
                val baseId = row.baseExerciseId ?: row.exerciseId ?: return@mapNotNull null
                baseId to (row.weight ?: 0.0)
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
                            exMax = baseId?.let { exMaxByExercise[it] } ?: 0.0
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

    fun onSharePromptClicked() = guardPrivacy {
        refreshForExport(rebuildPrompt = true)
        val prompt = _uiState.value.generatedPrompt
        _events.trySend(ExportEvent.SharePrompt(prompt))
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

    private fun getDefaultDateRange(): Pair<LocalDate, LocalDate> {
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

    // ----------------------------------------------------------------------
    // AI IMPORT & DIFF PREVIEW
    // ----------------------------------------------------------------------

    fun onImportTextChanged(text: String) {
        _uiState.update { it.copy(importedRawText = text) }
    }

    fun parseImportedText() {
        val text = _uiState.value.importedRawText
        if (text.isBlank() || _uiState.value.isImporting || _uiState.value.isAnalyzing) return

        // Set before the coroutine starts: the button is only disabled on the next frame, so two
        // taps in the same frame would otherwise both parse and race for `parsedPatch`.
        _uiState.update { it.copy(isAnalyzing = true) }
        viewModelScope.launch(defaultDispatcher) {
            try {
                val parseResult = AiPatchParser.parse(text)
                parseResult.onSuccess { rawPatch ->
                    val program = withContext(ioDispatcher) {
                        trainingProgramRepository.getActiveProgramFlow().first()
                    }
                    val daysWithSlots = program?.let { p ->
                        withContext(ioDispatcher) {
                            trainingProgramRepository.getDaysWithSlotsForProgram(p.id).first()
                        }
                    } ?: emptyList()
                    val dayTemplates = daysWithSlots.map { it.day }
                    val exerciseSlots = daysWithSlots.flatMap { it.slots }
                    val exercises = withContext(ioDispatcher) {
                        exerciseRepository.allExercises.first()
                    }
                    val latestPlannedByDay = withContext(ioDispatcher) {
                        daysWithSlots
                            .flatMap { dayWithSlots ->
                                dayWithSlots.slots.map { slot -> dayWithSlots.day.id to slot.exerciseId }
                            }
                            .distinct()
                            .mapNotNull { (dayId, exerciseId) ->
                                latestCompletedPlanned(dayId, exerciseId)
                                    ?.let { row -> (dayId to exerciseId) to row }
                            }
                            .toMap()
                    }

                    val validationContext = AiPatchValidator.ValidationContext(
                        activeProgram = program,
                        dayTemplates = dayTemplates,
                        exerciseSlots = exerciseSlots,
                        exercises = exercises,
                        latestPlannedByDay = latestPlannedByDay
                    )

                    val validated = AiPatchValidator.validate(rawPatch, validationContext)
                    _uiState.update {
                        it.copy(
                            parsedPatch = validated,
                            selectedActionIds = validated.actions.map { a -> a.id }.toSet()
                        )
                    }
                }.onFailure {
                    _events.trySend(ExportEvent.ShowInfo("No valid JSON patch found in text."))
                }
            } finally {
                _uiState.update { it.copy(isAnalyzing = false) }
            }
        }
    }

    fun toggleActionSelected(actionId: String) {
        _uiState.update { current ->
            val newSelection = if (actionId in current.selectedActionIds) {
                current.selectedActionIds - actionId
            } else {
                current.selectedActionIds + actionId
            }
            current.copy(selectedActionIds = newSelection)
        }
    }

    fun applySelectedActions() {
        val state = _uiState.value
        if (state.isImporting || state.isAnalyzing) return
        val patch = state.parsedPatch ?: return
        val actionsToApply = patch.actions.filter { it.id in state.selectedActionIds }
        if (actionsToApply.isEmpty()) return

        // Same reason as `parseImportedText`: a second tap before the disabled state lands would
        // snapshot the rows the first tap already changed, and undo would restore the wrong values.
        _uiState.update { it.copy(isImporting = true) }
        viewModelScope.launch(ioDispatcher) {
            try {
                lastImportUndo = db.withTransaction {
                    val plannedExercises = linkedMapOf<Long, PlannedExercise>()
                    val slots = linkedMapOf<Long, ExerciseSlot>()
                    val nextTargets = linkedMapOf<Long, PlannedExercise>()
                    val nextTargetRowByDay = mutableMapOf<Pair<Long, Long>, PlannedExercise>()
                    val touchedSets = linkedMapOf<Long, List<SetInput>>()
                    val swaps = linkedMapOf<Long, AiSwapUndo>()

                    // Snapshot before any write, so undo restores the rows the patch actually touched.
                    actionsToApply.forEach { action ->
                        when (action) {
                            is ValidatedAiAction.AdjustTarget -> {
                                val dayId = action.dayId ?: return@forEach
                                val slotId = action.slotId ?: return@forEach
                                val openRows = workoutDao
                                    .getOpenPlannedExercisesForExerciseAndDay(action.exerciseId, dayId)
                                openRows.forEach { plannedExercises.getOrPut(it.id) { it } }
                                openRows.forEach { row ->
                                    touchedSets[row.id] = workoutDao.getSetsForExerciseDirect(row.id)
                                        .filter { !it.isCompleted && !it.isAutoGenerated }
                                }
                                programDao.getSlotById(slotId)?.let { slots.getOrPut(it.id) { it } }
                                latestCompletedPlanned(dayId, action.exerciseId)
                                    ?.takeIf { it.carriesNextTarget() }
                                    ?.let { row ->
                                        nextTargetRowByDay[dayId to action.exerciseId] = row
                                        nextTargets.getOrPut(row.id) { row }
                                    }
                            }
                            is ValidatedAiAction.AdjustSets -> {
                                programDao.getSlotById(action.slotId)
                                    ?.let { slots.getOrPut(it.id) { it } }
                                val openRows = workoutDao.getOpenPlannedExercisesForExerciseAndDay(
                                    action.exerciseId,
                                    action.dayId
                                )
                                openRows.forEach { plannedExercises.getOrPut(it.id) { it } }
                            }
                            is ValidatedAiAction.SwapExercise -> {
                                programDao.getSlotById(action.slotId)
                                    ?.let { slots.getOrPut(it.id) { it } }
                                val openRows = workoutDao.getOpenPlannedExercisesForExerciseAndDay(
                                    action.currentExerciseId,
                                    action.dayId
                                )
                                openRows.forEach { row ->
                                    swaps.getOrPut(row.id) {
                                        AiSwapUndo(row, workoutDao.getSetsForExerciseDirect(row.id))
                                    }
                                }
                            }
                        }
                    }

                    actionsToApply.forEach { action ->
                        when (action) {
                            is ValidatedAiAction.AdjustTarget -> {
                                val dayId = action.dayId ?: return@forEach
                                val slotId = action.slotId ?: return@forEach
                                action.newTargetWeight?.let { weight ->
                                    workoutDao.updateOpenPlannedExerciseWeightForDay(action.exerciseId, dayId, weight)
                                    programDao.updateSlotWeightDirect(slotId, weight)
                                }
                                action.newTargetRpe?.let { rpe ->
                                    workoutDao.updateOpenPlannedExerciseRpeForDay(action.exerciseId, dayId, rpe)
                                    programDao.updateSlotRpeDirect(slotId, rpe)
                                }
                                action.newTargetReps?.let { reps ->
                                    workoutDao.updateOpenPlannedExerciseRepsForDay(action.exerciseId, dayId, reps)
                                    programDao.updateSlotRepsDirect(slotId, reps)
                                }
                                // Read again: an earlier action in the same patch may already have
                                // changed this slot or its open rows, and a snapshot copy would undo it.
                                val openRows = workoutDao.getOpenPlannedExercisesForExerciseAndDay(
                                    action.exerciseId,
                                    dayId
                                )
                                val openRow = openRows.firstOrNull()
                                val slot = programDao.getSlotById(slotId)
                                // The strategy JSON carries its own reps/RPE; leaving it stale would
                                // make Today show the old target the AI just replaced.
                                val syncedSlotJson = syncStrategyJson(
                                    json = slot?.progressionStrategyJson,
                                    reps = action.newTargetReps,
                                    rpe = action.newTargetRpe
                                )
                                if (slot != null && syncedSlotJson != slot.progressionStrategyJson) {
                                    programDao.updateSlot(
                                        slot.copy(
                                            targetWeight = action.newTargetWeight ?: slot.targetWeight,
                                            targetReps = action.newTargetReps ?: slot.targetReps,
                                            targetRpe = action.newTargetRpe ?: slot.targetRpe,
                                            progressionStrategyJson = syncedSlotJson
                                        )
                                    )
                                }
                                openRows.forEach { row ->
                                    val rowJson = syncStrategyJson(
                                        json = row.progressionStrategyJson ?: slot?.progressionStrategyJson,
                                        reps = action.newTargetReps,
                                        rpe = action.newTargetRpe
                                    )
                                    if (rowJson != row.progressionStrategyJson) {
                                        workoutDao.updatePlannedExercise(
                                            row.copy(
                                                targetWeight = action.newTargetWeight ?: row.targetWeight,
                                                targetReps = action.newTargetReps ?: row.targetReps,
                                                targetRpe = action.newTargetRpe ?: row.targetRpe,
                                                progressionStrategyJson = rowJson,
                                                updatedAt = timeSource.wallClockMs()
                                            )
                                        )
                                    }
                                }
                                val setReps = action.newTargetReps ?: openRow?.targetReps ?: slot?.targetReps
                                if (setReps != null) {
                                    workoutDao.updateOpenSetInputsForDay(
                                        exerciseId = action.exerciseId,
                                        dayId = dayId,
                                        weight = action.newTargetWeight,
                                        reps = setReps,
                                        rpe = action.newTargetRpe ?: openRow?.targetRpe ?: slot?.targetRpe,
                                        now = timeSource.wallClockMs(),
                                    )
                                }
                                nextTargetRowByDay[dayId to action.exerciseId]?.let { row ->
                                    val rpe = action.newTargetRpe ?: row.nextSessionTargetRpe ?: return@let
                                    workoutDao.updateNextSessionTargets(
                                        plannedExerciseId = row.id,
                                        weight = (action.newTargetWeight ?: row.nextSessionTargetWeight)
                                            ?.takeIf { it > 0.0 },
                                        reps = action.newTargetReps ?: row.nextSessionTargetReps ?: row.targetReps,
                                        rpe = rpe,
                                        failures = row.consecutiveFailures,
                                        now = timeSource.wallClockMs(),
                                    )
                                }
                            }
                            is ValidatedAiAction.AdjustSets -> {
                                programDao.updateSlotSetsDirect(action.slotId, action.newSets)
                                workoutDao
                                    .getOpenPlannedExercisesForExerciseAndDay(action.exerciseId, action.dayId)
                                    .forEach { row ->
                                        workoutDao.updatePlannedExercise(
                                            row.copy(
                                                targetSets = action.newSets,
                                                updatedAt = timeSource.wallClockMs()
                                            )
                                        )
                                    }
                            }
                            is ValidatedAiAction.SwapExercise -> {
                                val slot = programDao.getSlotById(action.slotId)
                                if (slot != null) {
                                    // The new lift has no history, so the old lift's marker must not
                                    // survive to be shown as "previous target" for it.
                                    programDao.updateSlot(
                                        slot.copy(
                                            exerciseId = action.replacementExerciseId,
                                            targetWeight = null,
                                            previousTargetWeight = null
                                        )
                                    )
                                } else {
                                    programDao.updateSlotExerciseIdDirect(action.slotId, action.replacementExerciseId)
                                    programDao.updateSlotWeightDirect(action.slotId, null)
                                }
                                workoutDao
                                    .getOpenPlannedExercisesForExerciseAndDay(
                                        action.currentExerciseId,
                                        action.dayId
                                    )
                                    .forEach { row ->
                                        loggingRepository.swapExerciseInWorkout(
                                            row.id,
                                            action.replacementExerciseId
                                        )
                                    }
                            }
                        }
                    }

                    AiImportUndo(plannedExercises, slots, nextTargets, touchedSets, swaps, actionsToApply.size, timeSource.wallClockMs())
                }
                lastImportUndo?.let { saveImportUndo(it) }
                _uiState.update {
                    it.copy(
                        importConfirmation = importConfirmationText(actionsToApply.size),
                        isImporting = false,
                        parsedPatch = null,
                        importedRawText = "",
                        selectedActionIds = emptySet()
                    )
                }
                val currentRange = _uiState.value.config.dateRange ?: getDefaultDateRange()
                loadData(currentRange, isUserInitiated = false)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("AiExport", "Failed applying actions", e)
                _uiState.update { it.copy(isImporting = false, errorMessage = "Failed to apply adjustments: ${e.message}") }
            }
        }
    }

    /** The newest completed plan for one day — the same two queries `createSessionFromTemplate` reads. */
    private suspend fun latestCompletedPlanned(dayId: Long, exerciseId: Long): PlannedExercise? {
        val workoutId = workoutDao.getLastCompletedWorkoutByDayId(dayId)?.id ?: return null
        return workoutDao.getExercisesForWorkoutDirect(workoutId)
            .firstOrNull { it.exerciseId == exerciseId }
    }

    /** Only a row that already holds a computed target can be rewritten and restored exactly. */
    private fun PlannedExercise.carriesNextTarget(): Boolean =
        nextSessionTargetReps != null && nextSessionTargetRpe != null

    /** Keeps an RpeAuto strategy's embedded reps/RPE in step with the columns the AI rewrote. */
    private fun syncStrategyJson(json: String?, reps: Int?, rpe: Float?): String? {
        if (json.isNullOrBlank() || (reps == null && rpe == null)) return json
        val strategy = ProgressionStrategyParser.parseOrNull(json, strategyJson)
        val rpeAuto = strategy as? ProgressionStrategy.RpeAuto ?: return json
        return strategyJson.encodeToString(
            ProgressionStrategy.serializer(),
            rpeAuto.copy(
                targetReps = reps ?: rpeAuto.targetReps,
                targetRpe = rpe ?: rpeAuto.targetRpe
            )
        )
    }

    /** The lifter keeps the applied changes; the stored undo is dropped. */
    fun dismissImportConfirmation() {
        viewModelScope.launch(ioDispatcher) { clearImportUndo() }
    }

    private suspend fun clearImportUndo() {
        lastImportUndo = null
        _uiState.update { it.copy(importConfirmation = null) }
        userPrefsRepository.clearAiImportUndo()
    }

    private suspend fun saveImportUndo(undo: AiImportUndo) {
        try {
            userPrefsRepository.saveAiImportUndoJson(undoJson.encodeToString(undo))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("AiExport", "Could not store import undo", e)
        }
    }

    /** Undo outlives the screen: a stored snapshot is read back on entry; an unreadable one is dropped. */
    private suspend fun restoreStoredImportUndo() {
        val json = try {
            userPrefsRepository.aiImportUndoJson.first()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        } ?: return
        val undo = try {
            undoJson.decodeFromString<AiImportUndo>(json)
        } catch (e: SerializationException) {
            Log.e("AiExport", "Dropping unreadable stored import undo", e)
            userPrefsRepository.clearAiImportUndo()
            return
        }
        if (lastImportUndo != null) return
        // Rows may have been edited since; an old snapshot would overwrite them.
        val age = timeSource.wallClockMs() - undo.appliedAtMs
        if (undo.appliedAtMs <= 0L || age < 0L || age > IMPORT_UNDO_MAX_AGE_MS) {
            userPrefsRepository.clearAiImportUndo()
            return
        }
        lastImportUndo = undo
        _uiState.update { it.copy(importConfirmation = importConfirmationText(undo.appliedCount)) }
    }

    fun undoLastImport() {
        val undo = lastImportUndo ?: return
        viewModelScope.launch(ioDispatcher) {
            try {
                db.withTransaction {
                    undo.plannedExercises.values.forEach {
                        workoutDao.restorePlannedExerciseTargets(
                            id = it.id,
                            weight = it.targetWeight,
                            rpe = it.targetRpe,
                            reps = it.targetReps
                        )
                        // Also restores targetSets and the strategy JSON an AdjustSets/AdjustTarget rewrote.
                        workoutDao.updatePlannedExercise(it)
                    }
                    undo.swaps.values.forEach { swap ->
                        workoutDao.deleteSetsByPlannedExercise(swap.row.id)
                        workoutDao.insertSets(swap.sets)
                        workoutDao.updatePlannedExercise(swap.row)
                    }
                    undo.touchedSets.forEach { (plannedExerciseId, sets) ->
                        if (plannedExerciseId !in undo.swaps && sets.isNotEmpty()) {
                            workoutDao.updateSets(sets)
                        }
                    }
                    undo.nextTargets.values.forEach {
                        val rpe = it.nextSessionTargetRpe ?: return@forEach
                        workoutDao.updateNextSessionTargets(
                            plannedExerciseId = it.id,
                            weight = it.nextSessionTargetWeight,
                            reps = it.nextSessionTargetReps ?: it.targetReps,
                            rpe = rpe,
                            failures = it.consecutiveFailures,
                            now = timeSource.wallClockMs(),
                        )
                    }
                    undo.slots.values.forEach {
                        programDao.restoreSlotTargets(
                            id = it.id,
                            weight = it.targetWeight,
                            rpe = it.targetRpe,
                            reps = it.targetReps,
                            sets = it.targetSets,
                            restoredExerciseId = it.exerciseId
                        )
                        // Also restores previousTargetWeight and the strategy JSON, which the
                        // targeted restore above does not carry.
                        programDao.updateSlot(it)
                    }
                }
                clearImportUndo()
                _events.trySend(ExportEvent.ShowInfo("Import undone"))
                val currentRange = _uiState.value.config.dateRange ?: getDefaultDateRange()
                loadData(currentRange, isUserInitiated = false)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("AiExport", "Failed undoing import", e)
                _uiState.update { it.copy(errorMessage = "Failed to undo import: ${e.message}") }
            }
        }
    }
}


private const val IMPORT_UNDO_MAX_AGE_MS = 24L * 60 * 60 * 1000

private val undoJson = Json { ignoreUnknownKeys = true }
private val strategyJson = Json { ignoreUnknownKeys = true; isLenient = true }

internal fun importConfirmationText(count: Int): String =
    "Applied $count AI adjustment" + if (count == 1) "" else "s"
