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
import com.example.mymenuapp.data.local.WorkoutExerciseSetJoin
import com.example.mymenuapp.data.models.ExerciseSlot
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.WorkoutDayTemplate
import com.example.mymenuapp.data.models.computeEffectiveTarget
import com.example.mymenuapp.data.models.displayName
import com.example.mymenuapp.domain.RotationCalculator
import com.example.mymenuapp.domain.RotationRange
import com.example.mymenuapp.domain.RotationSession
import com.example.mymenuapp.domain.TimeSource
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import com.example.mymenuapp.data.repository.AnalyticsRepository
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.LoggingRepository
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.HardSetConstants
import com.example.mymenuapp.data.local.ProgramDao
import com.example.mymenuapp.data.local.WorkoutDao
import com.example.mymenuapp.domain.ai.AiPatchParser
import com.example.mymenuapp.domain.ai.AiPatchValidator
import com.example.mymenuapp.domain.ai.AiReportEngine
import com.example.mymenuapp.domain.ai.ExerciseWithSetsManual
import com.example.mymenuapp.domain.ai.ExportConfig
import com.example.mymenuapp.domain.ai.Granularity
import com.example.mymenuapp.domain.ai.MetricType
import com.example.mymenuapp.domain.ai.PromptLocale
import com.example.mymenuapp.domain.ai.ValidatedAiAction
import com.example.mymenuapp.domain.ai.ValidatedAiPatch
import com.example.mymenuapp.domain.ai.WeeklyVolumeData
import com.example.mymenuapp.domain.ai.WorkoutWithExercisesAndSetsManual
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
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
import java.io.File
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Named
import kotlin.coroutines.cancellation.CancellationException

sealed class ExportEvent {
    data class SharePrompt(val prompt: String) : ExportEvent()
    data class CopyAndOpenChatGpt(val prompt: String) : ExportEvent()
    data class CopyAndOpenGemini(val prompt: String) : ExportEvent()
    data class ShowInfo(val message: String) : ExportEvent()
    data class ShowUndo(val message: String, val exerciseId: Long) : ExportEvent() // A#2: Tilføjet for undo Snackbar

    // A2: samme mekanik for en handling der rammer hele mængden. Den kunne ikke
    // udtrykkes med ShowUndo, som kun bærer ét id — og det er netop derfor
    // "Clear All" endte uden fortrydelse, mens enkelt-fjern havde den.
    data class ShowUndoAll(val message: String, val exerciseIds: Set<Long>) : ExportEvent()
    data class ShowImportUndo(val message: String) : ExportEvent()
}

data class AiExportUiState(
    val today: LocalDate,
    val lastExportDestination: String? = null,
    val availableExercises: List<ExerciseOption> = emptyList(),
    val muscleTargets: Map<MuscleGroup, Int> = emptyMap(),
    val baselineTargets: Map<MuscleGroup, Int> = emptyMap(),
    val weeklyVolumeSummary: Map<Int, WeeklyVolumeData> = emptyMap(),
    val isLoading: Boolean = false,
    val isGenerating: Boolean = false,
    val config: ExportConfig = ExportConfig(),
    val workouts: List<WorkoutWithExercisesAndSetsManual> = emptyList(),
    val generatedPrompt: String = "",
    val tokenCount: Int = 0,
    val showPrivacyDialog: Boolean = false,
    val hasAcceptedPrivacy: Boolean = false,
    val errorMessage: String? = null,
    val activeProgramContext: AiReportEngine.ActiveProgramContext? = null,
    val isExercisePickerVisible: Boolean = false,
    val exerciseSearchQuery: String = "",
    val orphanExerciseNames: Map<Long, String> = emptyMap(),
    val importedRawText: String = "",
    val parsedPatch: ValidatedAiPatch? = null,
    val selectedActionIds: Set<String> = emptySet(),
    val isImporting: Boolean = false
)

internal data class AiImportUndo(
    val plannedExercises: Map<Long, PlannedExercise>,
    val slots: Map<Long, ExerciseSlot>
)


@HiltViewModel
class AiExportViewModel @Inject constructor(
    private val analyticsRepository: AnalyticsRepository,
    private val exerciseRepository: ExerciseRepository,
    private val userPrefsRepository: UserPreferencesRepository,
    private val promptEngine: AiReportEngine,
    private val trainingProgramRepository: TrainingProgramRepository,
    private val loggingRepository: LoggingRepository,
    private val targetRepository: com.example.mymenuapp.data.repository.MuscleGroupTargetRepository,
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
    private var cachedFrequencyData: Map<Int, List<LocalDate>>? = null
    private var latestExtendedTrendData: Map<Long, List<Pair<LocalDate, Double>>>? = null
    private var fetchJob: Job? = null
    private var generateJob: Job? = null
    private var lastImportUndo: AiImportUndo? = null
    private var presetExerciseIds: Set<Long>? = null
    // Channel, not SharedFlow: the collector suspends inside showSnackbar, so a one-slot buffer
    // dropped whatever was raised meanwhile — including Open in Gemini, which then did nothing.
    private val _events = Channel<ExportEvent>(Channel.BUFFERED)
    val events: Flow<ExportEvent> = _events.receiveAsFlow()


    init {
        viewModelScope.launch {
            userPrefsRepository.lastExportDestination.collect { dest ->
                _uiState.update { it.copy(lastExportDestination = dest) }
            }
        }
        viewModelScope.launch {
            val prefs = userPrefsRepository.userPreferencesFlow.first()
            _uiState.update { it.copy(hasAcceptedPrivacy = prefs.hasSeenAiDisclaimer) }
        }
        // Keys match Screen.AiExport's route properties; renaming one there silently drops this.
        presetExerciseIds = savedStateHandle.get<LongArray>("keyLiftIds")?.toSet()?.takeIf { it.isNotEmpty() }
        val initialRange = initialDateRange()
        _uiState.update { it.copy(config = it.config.copy(dateRange = initialRange)) }
        loadData(initialRange)

        viewModelScope.launch {
            _uiState
                .map { it.config.dateRange }
                .distinctUntilChanged()
                .drop(1)
                .debounce(400)
                .collect { range ->
                    loadData(range ?: getDefaultDateRange(), isUserInitiated = true)   // #3
                }
        }
    }

    private var cachedSplitDescription: String? = null
    private var cachedSplitProgramId: Long? = null

    fun onOpenInGeminiClicked() = guardPrivacy {
        val prompt = _uiState.value.generatedPrompt
        _events.trySend(ExportEvent.CopyAndOpenGemini(prompt))
    }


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

    // A#2: undo genskaber exercise; display-order er derived (known + orphans sorted),
// så positionen gendannes deterministisk. Preview regenereres via updateConfig.
    fun restoreExercise(id: Long) = onExerciseToggled(id, true)

    // A#3: persistér sidst brugte export-destination.
    fun recordExportDestination(destination: String) {
        viewModelScope.launch { userPrefsRepository.saveLastExportDestination(destination) }
    }

    // A2: labelen lover "Select", så knappen udvider og kan ikke koste et manuelt valg
    // (ejerbeslutning 2026-08-13). Tælleren er antallet af LOGGEDE øvelser.
    fun selectActiveExercises() {
        presetExerciseIds = null
        val activeIds = _uiState.value.workouts
            .flatMap { it.exercises }
            .filter { ex -> ex.sets.any { it.isCompleted } } // ✅ Kun gennemførte sæt
            .map { it.exercise.exerciseId }
            .toSet()

        val merged = _uiState.value.config.strengthTrendExerciseIds + activeIds
        updateConfig { it.copy(strengthTrendExerciseIds = merged) }
        viewModelScope.launch { userPrefsRepository.saveAiSelectedExercises(merged) }
    }

    // A2: "Clear All" er den mest indgribende handling, så den har undo som
    // enkelt-fjernelse (ejerbeslutning 2026-08-13).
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

    // Sætter mængden tilbage uden selv at udsende en ny undo — ellers ville en
    // fortrydelse tilbyde at fortryde sig selv.
    fun restoreExercises(ids: Set<Long>) {
        presetExerciseIds = null
        updateConfig { it.copy(strengthTrendExerciseIds = ids) }
        viewModelScope.launch { userPrefsRepository.saveAiSelectedExercises(ids) }
    }




    // Cache copy of the prompt as the engine produced it, so the transport can be
    // inspected without the clipboard. Cache dir, so the system cleans it up.
    private suspend fun writePromptToCache(prompt: String) {
        runCatching {
            withContext(ioDispatcher) {
                File(context.cacheDir, "ironlog_prompt_latest.txt").writeText(prompt)
            }
        }.onFailure { Log.e("AiExport", "Could not write prompt copy", it) }
    }

    // `nextSessionTargetWeight` is what the session will be created with; the slot's
    // `targetWeight` only tracks it with auto-sync on and is the fallback, not a prediction.
    private suspend fun buildNextSession(
        program: ProgramTemplate?,
        history: List<WorkoutWithExercisesAndSetsManual>,
        exerciseLookup: Map<Long, Exercise>,
    ): AiReportEngine.NextSession? {
        val programId = program?.id ?: return null
        val days = withContext(ioDispatcher) {
            trainingProgramRepository.getDaysWithSlotsForProgram(programId).first()
        }.filter { !it.day.isRestDay }
        if (days.isEmpty()) return null

        val nextDayId = withContext(ioDispatcher) { loggingRepository.getNextScheduledDayId() }
        val day = days.firstOrNull { it.day.id == nextDayId } ?: days.first()

        // Latest computed target per exercise, newest session wins.
        val progressed = history
            .sortedBy { it.workout.scheduledDate }
            .flatMap { it.exercises }
            .mapNotNull { ex ->
                ex.exercise.nextSessionTargetWeight
                    ?.takeIf { it > 0.0 }
                    ?.let { ex.exercise.exerciseId to it }
            }
            .toMap()

        // The lookup only holds exercises that were logged in the window. A slot the lifter has
        // not trained recently would otherwise print as "Exercise 41" — and the whole point of
        // this section is the lifts that are coming, including ones they have been skipping.
        val missing = day.slots.map { it.exerciseId }.toSet() - exerciseLookup.keys
        val names = if (missing.isEmpty()) exerciseLookup else exerciseLookup +
                withContext(ioDispatcher) {
                    exerciseRepository.getExercisesByIds(missing).associateBy { it.id }
                }

        return AiReportEngine.NextSession(
            dayName = day.day.name,
            slots = day.slots.sortedBy { it.orderIndex }.map { slot ->
                val computed = progressed[slot.exerciseId]
                AiReportEngine.NextSessionSlot(
                    exerciseName = names[slot.exerciseId]?.displayName()
                        ?: "Exercise ${slot.exerciseId}",
                    sets = slot.targetSets,
                    reps = slot.targetReps,
                    rpe = slot.targetRpe,
                    weightKg = computed ?: slot.targetWeight,
                    weightIsProgressed = computed != null,
                    progressionStrategyJson = slot.progressionStrategyJson,
                    progressionPreset = slot.progressionPreset
                )
            }
        )
    }

    /** Maps a session date onto the rotation it belongs to. */
    private class RotationSlicer(
        val lengthDays: Int,
        private val sessions: List<RotationSession>,
        private val trainingDays: Int,
        private val restDaysPerRotation: Int,
        private val restDaysInList: Int,
        private val today: LocalDate,
    ) {
        private val cache = mutableMapOf<LocalDate, RotationRange>()

        private fun rangeFor(date: LocalDate): RotationRange = cache.getOrPut(date) {
            RotationCalculator.windowContaining(
                sessions = sessions,
                trainingDays = trainingDays,
                restDaysPerRotation = restDaysPerRotation,
                restDaysInList = restDaysInList,
                date = date,
                today = today
            )
        }

        /** Ordered key: the rotation's first day, so sorting the map sorts chronologically. */
        fun keyFor(date: LocalDate): Int = rangeFor(date).start.toEpochDay().toInt()

        fun labelFor(date: LocalDate): String {
            val r = rangeFor(date)
            val partial = if (r.isCurrent) " · in progress" else ""
            return "Rotation ${r.start.format(dateLabel)}–${r.end.format(dateLabel)}$partial"
        }

        private companion object {
            val dateLabel: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)
        }
    }

    // Null when the export must stay on calendar weeks: no active program, or a rotation
    // boundary that could not be inferred from the logged sessions.
    private suspend fun buildRotationSlicer(
        program: ProgramTemplate?,
        today: LocalDate,
    ): RotationSlicer? {
        val programId = program?.id ?: return null
        val days = withContext(ioDispatcher) {
            trainingProgramRepository.getWorkoutDaysForProgram(programId).first()
        }
        val trainingDays = days.count { !it.isRestDay }
        if (trainingDays <= 0) return null

        val sessions = withContext(ioDispatcher) {
            analyticsRepository.getCompletedSessionDays(programId, today.minusDays(120)).first()
        }
        if (sessions.isEmpty()) return null

        val restDaysInList = days.count { it.isRestDay }
        val probe = RotationCalculator.windowContaining(
            sessions = sessions,
            trainingDays = trainingDays,
            restDaysPerRotation = program.restDaysPerRotation,
            restDaysInList = restDaysInList,
            date = today,
            today = today
        )
        if (!probe.anchored) return null

        return RotationSlicer(
            lengthDays = probe.lengthDays,
            sessions = sessions,
            trainingDays = trainingDays,
            restDaysPerRotation = program.restDaysPerRotation,
            restDaysInList = restDaysInList,
            today = today
        )
    }

    // ----------------------------------------------------------------------
    // DATA LOADING (til prompt – aggregat)
    // ----------------------------------------------------------------------
    private fun loadData(range: Pair<LocalDate, LocalDate>, isUserInitiated: Boolean = false) {   // #3
        fetchJob?.cancel()
        fetchJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                // Room-kald kører allerede på IO dispatcher internt
                val aggregates = analyticsRepository.getCompletedWorkoutsAggregated(range.first, range.second)
                val allBaseIds = aggregates.flatMap { it.exercises }.map { it.exercise.exerciseId }.toSet()

                val now = today()
                val frequencyEnd = range.second
                val frequencyStart = minOf(range.first, now.minusWeeks(8))

                val exerciseLookupDeferred = async { exerciseRepository.getExercisesByIds(allBaseIds).associateBy { it.id } }
                val savedIdsDeferred = async { userPrefsRepository.getAiSelectedExercises().first() }
                val frequencyDeferred = async(ioDispatcher) { analyticsRepository.getCompletedWorkoutDatesInRange(frequencyStart, frequencyEnd) }
                val activeProgramDeferred = async(ioDispatcher) { trainingProgramRepository.getActiveProgramFlow().first() }
                val baselineTargetsDeferred = async(ioDispatcher) { targetRepository.getAllTargetsFlow().first() }

                val exerciseLookup = exerciseLookupDeferred.await()
                val sessionCountMap = mutableMapOf<Long, Int>()
                aggregates.forEach { w ->
                    w.exercises.map { it.exercise.exerciseId }.distinct().forEach { id ->
                        sessionCountMap[id] = (sessionCountMap[id] ?: 0) + 1
                    }
                }

                val availableOptions = aggregates
                    .flatMap { it.exercises }
                    .map { it.exercise.exerciseId }
                    .distinct()
                    .mapNotNull { exId ->
                        val ex = exerciseLookup[exId] ?: return@mapNotNull null
                        ExerciseOption(
                            id = exId,
                            name = ex.name,
                            sessionCount = sessionCountMap[exId] ?: 0,
                            equipment = ex.equipment?.name,
                            brand = ex.brand
                        )
                    }
                    .groupBy { Triple(it.name, it.equipment, it.brand) }
                    .map { (_, group) ->
                        ExerciseOption(
                            id = group.maxByOrNull { it.sessionCount }?.id ?: group.first().id,
                            name = group.first().name,
                            sessionCount = group.sumOf { it.sessionCount },
                            equipment = group.first().equipment,
                            brand = group.first().brand
                        )
                    }
                    .sortedBy { it.name }

                val workoutsForUi = aggregates.map { aggregate ->
                    WorkoutWithExercisesAndSetsManual(
                        workout = aggregate.workout,
                        exercises = aggregate.exercises.map { exAgg ->
                            ExerciseWithSetsManual(
                                exercise = exAgg.exercise,
                                exerciseName = exerciseLookup[exAgg.exercise.exerciseId]
                                    ?.displayName() ?: "Exercise",
                                sets = exAgg.sets
                            )
                        }
                    )
                }

                // Rotation slicing matches the app's balance measure; ISO weeks is the fallback
                // when no active program or no inferable rotation boundary exists.
                val rotationSlicer = buildRotationSlicer(activeProgramDeferred.await(), now)

                // CPU-tung aggregation - kør på Default dispatcher
                val weeklyVolume = withContext(defaultDispatcher) {
                    workoutsForUi.groupBy { workout ->
                        val d = workout.workout.scheduledDate
                        rotationSlicer?.keyFor(d) ?: run {
                            val weekYear = d.get(java.time.temporal.IsoFields.WEEK_BASED_YEAR)
                            val week = d.get(java.time.temporal.IsoFields.WEEK_OF_WEEK_BASED_YEAR)
                            weekYear * 100 + week
                        }
                    }.mapValues { (_, weekWorkouts) ->
                        val primary = mutableMapOf<MuscleGroup, Double>()
                        val secondary = mutableMapOf<MuscleGroup, Double>()
                        val rpeList = mutableListOf<Float>()

                        weekWorkouts.forEach { w ->
                            w.exercises.forEach { ex ->
                                val hardSets = ex.sets.filter { HardSetConstants.isHardSet(it) }
                                hardSets.forEach { set ->
                                    set.rpe?.let { rpeList.add(it) }
                                    val details = exerciseLookup[ex.exercise.exerciseId]
                                    // Kept in separate buckets — see WeeklyVolumeData. Summing
                                    // them and comparing the total to a primary-only target is
                                    // what made the prompt and the heatmap disagree.
                                    details?.primaryMuscles?.forEach { m ->
                                        primary[m] = (primary[m] ?: 0.0) + 1.0
                                    }
                                    details?.secondaryMuscles?.forEach { m ->
                                        secondary[m] = (secondary[m] ?: 0.0) + 0.5
                                    }
                                }
                            }
                        }
                        val avgRpe = if (rpeList.isNotEmpty()) rpeList.average().toFloat() else null
                        val anyDate = weekWorkouts.first().workout.scheduledDate
                        WeeklyVolumeData(
                            muscleVolumes = primary,
                            secondaryVolumes = secondary,
                            avgRpe = avgRpe,
                            label = rotationSlicer?.labelFor(anyDate),
                            windowDays = rotationSlicer?.lengthDays ?: 7
                        )
                    }
                }

                val savedIds = presetExerciseIds ?: savedIdsDeferred.await()
                val validSavedIds = savedIds.intersect(availableOptions.map { it.id }.toSet())
                val availableIdSet = availableOptions.map { it.id }.toSet()
                val orphanIds = savedIds - availableIdSet
                val orphanNames = if (orphanIds.isNotEmpty()) {
                    withContext(ioDispatcher) {
                        exerciseRepository.getExercisesByIds(orphanIds).associate { it.id to it.name }
                    }
                } else emptyMap()
                val trendStart = minOf(range.first, now.minusWeeks(4))

                val extendedTrendData = if (validSavedIds.isNotEmpty()) {
                    analyticsRepository.getExtended1RMTrendData(validSavedIds, trendStart, range.second)
                } else null
                latestExtendedTrendData = extendedTrendData

                val extendedFrequencyDays = frequencyDeferred.await()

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

                val activeProgram = activeProgramDeferred.await()
                val programContext = activeProgram?.let { program ->
                    val splitDesc = cachedSplitDescription?.takeIf { cachedSplitProgramId == program.id }
                        ?: run {
                            val days = withContext(ioDispatcher) {
                                trainingProgramRepository.getWorkoutDaysForProgram(program.id).first()
                            }
                            buildSplitDescription(days)
                        }
                    cachedSplitDescription = splitDesc
                    cachedSplitProgramId = program.id
                    val nextSession = buildNextSession(program, workoutsForUi, exerciseLookup)

                    AiReportEngine.ActiveProgramContext(
                        name = program.name,
                        blockType = BlockType.fromString(program.blockType),
                        week = program.weekInBlock.coerceAtLeast(1), // FIX BUG-005: Brug weekInBlock til scaling
                        splitDescription = splitDesc,
                        programId = program.id,
                        extendedFrequencyWeeks = cachedFrequencyData,
                        nextSession = nextSession,
                    )
                }

                val baselineTargets = baselineTargetsDeferred.await()
                val volumeMultiplier = programContext?.blockType?.weekConfig(programContext.week)?.volumeMultiplier
                val effectiveTargets = com.example.mymenuapp.data.models.MuscleGroup.entries.associateWith { muscle ->
                    computeEffectiveTarget(muscle, baselineTargets[muscle], volumeMultiplier)
                }

                val droppedTrendCount = savedIds.size - validSavedIds.size
                _uiState.update { it.copy(
                    workouts = workoutsForUi,
                    availableExercises = availableOptions,
                    weeklyVolumeSummary = weeklyVolume,
                    activeProgramContext = programContext,
                    muscleTargets = effectiveTargets,
                    baselineTargets = baselineTargets,
                    orphanExerciseNames = orphanNames,
                    config = it.config.copy(strengthTrendExerciseIds = savedIds, dateRange = range),
                    isLoading = false
                )}
                if (isUserInitiated && droppedTrendCount > 0) {
                    _events.trySend(
                        ExportEvent.ShowInfo("$droppedTrendCount trend exercise(s) have no data in this period — still selected, remove via ×")   // A: ærlig tekst (valgene BEVARES)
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



    // I generateCsvToFile funktionen:
    private suspend fun generateCsvToFile(start: LocalDate, end: LocalDate): File = withContext(ioDispatcher) {
        val allRows = analyticsRepository.exportWorkoutDataFlow(start, end).first()
        val allBaseIds = allRows.map { it.baseExerciseId }.toSet()
        val nameMap = exerciseRepository.getExercisesByIds(allBaseIds)
            .associate { it.id to it.displayName() }

        val adherenceByWorkout: Map<Long, Int?> = allRows
            .groupBy { it.workoutId }
            .mapValues { (_, rows) ->
                // Same two corrections as the prompt's adherence figure; back-offs are scored
                // against the back-off RPE, so this map must match `rpeAdherence`.
                val samples = rows
                    .filter { it.setCompleted == true && it.setId != null }
                    .map { row ->
                        row.rpe to promptEngine.resolveSetTargetRpe(
                            row.progressionStrategyJson,
                            row.targetRpe,
                            row.setNumber ?: 1
                        )
                    }
                promptEngine.computeRpeAdherence(samples)?.percent
            }

        val csvFile = File(context.cacheDir, "ironlog_export_latest.csv")
        csvFile.bufferedWriter().use { writer ->
            // AC1: the trailing `note` column is gone. It carried set_inputs.note, which no
            // screen could write, so every row exported an empty final field.
            writer.write("date,exercise,setNumber,weight,reps,rpe,estimated1RM,volume,sleep,stress,sessionRPE,rpeAdherence,durationMinutes,blockType,weekInBlock\n")

            // FIX BUG-001: Skriv faktiske datarækker
            allRows.forEach { row ->
                writer.write(buildCsvLine(row, nameMap, adherenceByWorkout))
            }
        }
        csvFile
    }

// I loadData funktionen (ActiveProgramContext oprettelse):
// FØR: week = program.currentWeek
// EFTER:

    private fun buildCsvLine(
        row: WorkoutExerciseSetJoin,
        nameMap: Map<Long, String>,
        adherenceByWorkout: Map<Long, Int?>
    ): String {
        val exerciseName = nameMap[row.baseExerciseId] ?: "Ex${row.baseExerciseId}"
        return buildString {
            append("${row.scheduledDate},")
            append(escapeCsv(exerciseName)); append(',')
            append("${row.setNumber ?: ""},")
            append("${row.weight ?: ""},")
            append("${row.reps ?: ""},")
            append("${row.rpe ?: ""},")
            append("${row.estimated1RM ?: ""},")
            append("${row.volume ?: ""},")
            append("${row.sleepQuality ?: ""},")
            append("${row.lifeStress ?: ""},")
            append("${row.sessionFatigueRating ?: ""},")
            append("${adherenceByWorkout[row.workoutId] ?: ""},")
            append("${row.durationMinutes ?: ""},")
            append(escapeCsv(row.blockType)); append(',')
            append("${row.weekInBlock ?: ""}")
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


    private fun scheduleGeneration() {
        generateJob?.cancel()
        generateJob = viewModelScope.launch(defaultDispatcher) {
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
                        muscleTargets = currentState.muscleTargets,
                        baselineTargets = currentState.baselineTargets
                    )
                    _uiState.update { it.copy(generatedPrompt = prompt, tokenCount = tokens) }
                    writePromptToCache(prompt)
                } else {
                    _uiState.update { it.copy(generatedPrompt = "", tokenCount = 0) }
                }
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

    fun onSharePromptClicked() = guardPrivacy {
        val prompt = _uiState.value.generatedPrompt
        _events.trySend(ExportEvent.SharePrompt(prompt))
    }

    fun onOpenInChatGptClicked() = guardPrivacy {
        val prompt = _uiState.value.generatedPrompt
        _events.trySend(ExportEvent.CopyAndOpenChatGpt(prompt))
    }


    fun onShareCsvClicked() = guardPrivacy {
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

    private fun getDefaultDateRange(): Pair<LocalDate, LocalDate> {
        val end = today()
        return end.minusWeeks(4) to end
    }

    private fun initialDateRange(): Pair<LocalDate, LocalDate> {
        val routeWeeks = savedStateHandle.get<Int>("weeks") ?: 0
        if (routeWeeks <= 0) return getDefaultDateRange()
        val today = today()
        return today.minusWeeks(routeWeeks.toLong()) to today
    }

    fun setCustomDateRange(start: LocalDate, end: LocalDate) {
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

    fun setLocale(locale: PromptLocale) {
        updateConfig { it.copy(locale = locale) }
    }




    fun acceptPrivacy() {
        _uiState.update { it.copy(hasAcceptedPrivacy = true, showPrivacyDialog = false) }
        viewModelScope.launch {
            userPrefsRepository.setHasSeenAiDisclaimer(true)
        }
    }

    /** See WorkoutSessionViewModel.clearError — this ViewModel's five error paths were silent too. */
    fun clearError() {
        if (_uiState.value.errorMessage != null) _uiState.update { it.copy(errorMessage = null) }
    }

    fun dismissPrivacyDialog() {
        _uiState.update { it.copy(showPrivacyDialog = false) }
    }

    // ----------------------------------------------------------------------
    // AI IMPORT & DIFF PREVIEW
    // ----------------------------------------------------------------------

    fun onImportTextChanged(text: String) {
        _uiState.update { it.copy(importedRawText = text) }
    }

    fun parseImportedText() {
        val text = _uiState.value.importedRawText
        if (text.isBlank()) return

        viewModelScope.launch(defaultDispatcher) {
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
                val latestWorkouts = _uiState.value.workouts
                    .sortedByDescending { it.workout.scheduledDate }
                val latestPlanned = latestWorkouts
                    .flatMap { it.exercises }
                    .map { it.exercise }
                    .distinctBy { it.exerciseId }
                    .associateBy { it.exerciseId }
                val latestPlannedByDay = latestWorkouts
                    .flatMap { workout ->
                        workout.exercises.map {
                            (workout.workout.dayId to it.exercise.exerciseId) to it.exercise
                        }
                    }
                    .distinctBy { it.first }
                    .toMap()

                val validationContext = AiPatchValidator.ValidationContext(
                    activeProgram = program,
                    dayTemplates = dayTemplates,
                    exerciseSlots = exerciseSlots,
                    exercises = exercises,
                    latestPlannedExercises = latestPlanned,
                    latestPlannedByDay = latestPlannedByDay
                )

                val validated = AiPatchValidator.validate(rawPatch, validationContext)
                _uiState.update {
                    it.copy(
                        parsedPatch = validated,
                        selectedActionIds = validated.actions.map { a -> a.id }.toSet()
                    )
                }
                if (validated.actions.isEmpty() && validated.unresolvableErrors.isNotEmpty()) {
                    _events.trySend(ExportEvent.ShowInfo("Could not resolve actions: ${validated.unresolvableErrors.first()}"))
                }
            }.onFailure {
                _events.trySend(ExportEvent.ShowInfo("No valid JSON patch found in text."))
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
        val patch = _uiState.value.parsedPatch ?: return
        val selectedIds = _uiState.value.selectedActionIds
        val actionsToApply = patch.actions.filter { it.id in selectedIds }
        if (actionsToApply.isEmpty()) return

        viewModelScope.launch(ioDispatcher) {
            _uiState.update { it.copy(isImporting = true) }
            try {
                lastImportUndo = db.withTransaction {
                    val plannedExercises = linkedMapOf<Long, PlannedExercise>()
                    val slots = linkedMapOf<Long, ExerciseSlot>()

                    actionsToApply.forEach { action ->
                        when (action) {
                            is ValidatedAiAction.AdjustTarget -> {
                                val dayId = action.dayId
                                val slotId = action.slotId
                                if (dayId != null && slotId != null) {
                                    workoutDao.getOpenPlannedExercisesForExerciseAndDay(action.exerciseId, dayId)
                                        .forEach { plannedExercises.getOrPut(it.id) { it } }
                                    programDao.getSlotById(slotId)?.let { slots.getOrPut(it.id) { it } }
                                } else {
                                    workoutDao.getOpenPlannedExercisesForExercise(action.exerciseId)
                                        .forEach { plannedExercises.getOrPut(it.id) { it } }
                                    programDao.getActiveProgramSlotsForExercise(action.exerciseId)
                                        .forEach { slots.getOrPut(it.id) { it } }
                                }
                            }
                            is ValidatedAiAction.AdjustSets -> programDao.getSlotById(action.slotId)
                                ?.let { slots.getOrPut(it.id) { it } }
                            is ValidatedAiAction.SwapExercise -> programDao.getSlotById(action.slotId)
                                ?.let { slots.getOrPut(it.id) { it } }
                        }
                    }

                    actionsToApply.forEach { action ->
                        when (action) {
                            is ValidatedAiAction.AdjustTarget -> {
                                val dayId = action.dayId
                                val slotId = action.slotId
                                if (dayId != null && slotId != null) {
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
                                } else {
                                    action.newTargetWeight?.let { weight ->
                                        workoutDao.updateOpenPlannedExerciseWeight(action.exerciseId, weight)
                                        programDao.updateActiveProgramSlotWeightByExerciseId(action.exerciseId, weight)
                                    }
                                    action.newTargetRpe?.let { rpe ->
                                        workoutDao.updateOpenPlannedExerciseRpe(action.exerciseId, rpe)
                                        programDao.updateActiveProgramSlotRpeByExerciseId(action.exerciseId, rpe)
                                    }
                                    action.newTargetReps?.let { reps ->
                                        workoutDao.updateOpenPlannedExerciseReps(action.exerciseId, reps)
                                        programDao.updateActiveProgramSlotRepsByExerciseId(action.exerciseId, reps)
                                    }
                                }
                            }
                            is ValidatedAiAction.AdjustSets -> {
                                programDao.updateSlotSetsDirect(action.slotId, action.newSets)
                            }
                            is ValidatedAiAction.SwapExercise -> {
                                programDao.updateSlotExerciseIdDirect(action.slotId, action.replacementExerciseId)
                            }
                        }
                    }

                    AiImportUndo(plannedExercises, slots)
                }
                _events.trySend(ExportEvent.ShowImportUndo("Applied ${actionsToApply.size} AI adjustments"))
                _uiState.update {
                    it.copy(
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
                    }
                }
                lastImportUndo = null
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

