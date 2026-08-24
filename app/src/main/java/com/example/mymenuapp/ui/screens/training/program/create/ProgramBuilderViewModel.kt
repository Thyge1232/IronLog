package com.example.mymenuapp.ui.screens.training.program.create

import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymenuapp.data.models.ExerciseSlot
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.WorkoutDayTemplate
import com.example.mymenuapp.data.models.computeEffectiveTarget
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.LoggingRepository
import com.example.mymenuapp.data.repository.MuscleGroupTargetRepository
import com.example.mymenuapp.data.repository.ProgramRepository
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.ProgressionEngine
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.domain.volume.CyclePlan
import com.example.mymenuapp.domain.volume.DayInput
import com.example.mymenuapp.domain.volume.ProgramVolumeInputs
import com.example.mymenuapp.domain.volume.SlotInput
import com.example.mymenuapp.domain.volume.VolumeCockpitHost
import com.example.mymenuapp.ui.components.formatWeight
import com.example.mymenuapp.ui.screens.training.volume.VolumeCockpitEditorHost
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Named
import kotlin.math.roundToInt

// ─── TEMP ID GENERATOR ──────────────────────────────────────────────────────
private val tempIdCounter = AtomicLong(-1L)
fun generateTempId(): Long = tempIdCounter.getAndDecrement()
private const val UNDO_LIMIT = 25

/**
 * How long the builder waits after the last edit before writing.
 *
 * Long enough that a stepper held down or a name typed out is one write rather than a dozen, short
 * enough that leaving the screen straight after an edit still lands it.
 */
private const val AUTOSAVE_DEBOUNCE_MS = 1_500L
private data class ProgramSnapshot(
    val days: ImmutableList<WorkoutDayDraft>,
    val programName: String,
    val autoSyncTargets: Boolean,
    val blockType: BlockType,
    val weekInBlock: Int,
    val progressionScheme: String,
    val restDaysPerRotation: Int
)
/** Which operation a RETRY action should repeat. A bare Boolean could not say. */
enum class RetryAction { SAVE, REVERT }

data class BuilderSnackbar(
    val message: String,
    val withUndo: Boolean = false,
    // B-11: save-fejl → synlig retry. Was a Boolean, which named no operation — wiring it to one
    // fixed method would have been right for the save path and silently wrong for the revert.
    val retry: RetryAction? = null
)

/**
 * BLD-06: the in-flight autosave label, shared with the screen rather than written out twice.
 *
 * The top bar has to recognise this exact state to give it precedence over "Unsaved" — and a
 * literal repeated in two files is a rename away from a subtitle that silently stops appearing,
 * with nothing failing to say so.
 */
internal const val SavingLabel = "Saving…"

// ─── UI STATE ───────────────────────────────────────────────────────────────
data class ProgramBuilderUiState(
    val restDaysPerRotation: Int = -1,
    val activeInput: ActiveInputTarget? = null,
    val blockType: BlockType = BlockType.ACCUMULATION,
    val progressionScheme: String = "RPE-based",
    val showPeriodizationSheet: Boolean = false,
    val originalIsActive: Boolean = false,
    val programName: String = "",
    val days: ImmutableList<WorkoutDayDraft> = persistentListOf(),
    val expandedDayId: Long? = null,
    val isSaving: Boolean = false,
    val isLoading: Boolean = false,
    val canSave: Boolean = false,
    val isDirty: Boolean = false,
    val originalProgramId: Long? = null,
    val draftProgramId: Long? = null,
    val lastSavedText: String = "",
    val currentWeek: Int = 1,
    val weekInBlock: Int = 1,
    val autoSyncTargets: Boolean = false,
    val showPlannedVolumeSheet: Boolean = false,
    val muscleGroupTargetBaselines: Map<MuscleGroup, Int> = emptyMap(),
    val muscleGroupTargets: Map<MuscleGroup, Int> = emptyMap(),   // effective (baseline * vol-multiplier)
    val hiddenMuscleGroups: Set<MuscleGroup> = emptySet(),
    val showTargetEditor: Boolean = false,
    val showVolumeCockpit: Boolean = false
) {
    val isEditMode: Boolean get() = originalProgramId != null
}

@Immutable
data class WorkoutDayDraft(
    val id: Long = generateTempId(),
    val name: String = "",
    val exercises: ImmutableList<ExerciseSlotDraft> = persistentListOf()
)

data class ExerciseSlotDraft(
    val id: Long = generateTempId(),
    val exerciseId: Long,
    val exerciseName: String = "",
    val brand: String? = null,
    val equipment: String? = null,
    val sets: String = "1",
    val reps: String = "8",
    val weight: String = "",
    val rpe: String = "9.0",
    val progressionStrategyJson: String? = null,
    val progressionPreset: ProgressionPreset = ProgressionPreset.HIT_STANDARD,
    val notes: String? = null,
    val preferredIncrementKg: Float = 2.5f,
    val primaryMuscles: List<MuscleGroup> = emptyList()
)

// ─── VIEWMODEL ──────────────────────────────────────────────────────────────
@HiltViewModel
class ProgramBuilderViewModel @Inject constructor(
    @Named("ironlog_json") private val json: Json,
    private val repository: ProgramRepository,
    private val exerciseRepository: ExerciseRepository,
    private val trainingProgramRepository: TrainingProgramRepository,
    private val loggingRepository: LoggingRepository,
    private val targetRepository: MuscleGroupTargetRepository,
    private val userPrefsRepository: UserPreferencesRepository,
    @Named("io_dispatcher") private val ioDispatcher: CoroutineDispatcher,
) : ViewModel(), VolumeCockpitHost, VolumeCockpitEditorHost {

    suspend fun getPreviousNotesForExercise(exerciseId: Long): List<Pair<String, String>> {
        return withContext(ioDispatcher) {
            loggingRepository.getPreviousNotesForExercise(exerciseId, LocalDate.now())
        }
    }

    private val _uiState = MutableStateFlow(ProgramBuilderUiState())
    val uiState = _uiState.asStateFlow()

    private val _deleteConfirmDayId = MutableStateFlow<Long?>(null)
    val deleteConfirmDayId: StateFlow<Long?> = _deleteConfirmDayId.asStateFlow()

    private var autoSaveJob: Job? = null

    // ✅ FIX 4: Mutex forhindrer race mellem triggerAutoSave() og saveProgramFinal()
    private val saveMutex = Mutex()

    private val _invalidInputEvent = MutableSharedFlow<Unit>()
    val invalidInputEvent = _invalidInputEvent.asSharedFlow()

    private val _saveSuccess = MutableSharedFlow<Long>(extraBufferCapacity = 1)
    val saveSuccess = _saveSuccess.asSharedFlow()

    val jsonParser: Json = json

    private val _snackbarEvent = MutableSharedFlow<BuilderSnackbar>(extraBufferCapacity = 1)
    val snackbarEvent = _snackbarEvent.asSharedFlow()

    // ─── UNDO (audit #1) — full-state snapshot stack, push on commit, never per keystroke ───
    private val undoStack = ArrayDeque<ProgramSnapshot>()
    private var lastSaveSnapshot: ProgramSnapshot? = null
    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()

    private var nameEditOpen = false

    // ── VOLUME-TARGETS-SSOT (dedupe hvis allerede til stede fra volume-targets-editor-runden) ──
    private val _baselines = MutableStateFlow<Map<MuscleGroup, Int>>(emptyMap())
    private val _hiddenMuscles = MutableStateFlow<Set<MuscleGroup>>(emptySet())

    init {
        viewModelScope.launch {
            targetRepository.getAllTargetsFlow()
                .catch { e -> Log.e("IronLog", "Targets flow crashed", e); emit(emptyMap()) }
                .collect { _baselines.value = it }
        }
        viewModelScope.launch {
            userPrefsRepository.userPreferencesFlow
                .map { it.hiddenMuscleGroups }.distinctUntilChanged()
                .collect { _hiddenMuscles.value = it }
        }
        viewModelScope.launch {
            combine(
                _baselines, _hiddenMuscles,
                _uiState.map { it.blockType to it.weekInBlock }.distinctUntilChanged()
            ) { baselines, hidden, (blockType, weekInBlock) ->
                val multiplier = blockType.weekConfig(weekInBlock).volumeMultiplier
                val effective = MuscleGroup.entries.associateWith { m ->
                    computeEffectiveTarget(m, baselines[m], multiplier)
                }
                Triple(baselines, effective, hidden)
            }.collect { (baselines, effective, hidden) ->
                _uiState.update { it.copy(
                    muscleGroupTargetBaselines = baselines,
                    muscleGroupTargets = effective,
                    hiddenMuscleGroups = hidden
                ) }
            }
        }
    }

    /**
     * The same editor the logging screen opens. Reachable from here because the builder is
     * where "am I hitting my targets" is the live question — but the targets themselves are
     * NOT part of the program: MuscleGroupTarget is keyed on the muscle alone, one row each,
     * shared by every program. Editing them here changes what all your programs are measured
     * against, which is why the row says so and the save is immediate rather than riding along
     * with the program's own save.
     */
    override fun openTargetEditor() { _uiState.update { it.copy(showTargetEditor = true) } }
    fun closeTargetEditor() { _uiState.update { it.copy(showTargetEditor = false) } }

    fun saveMuscleGroupTargets(targets: Map<MuscleGroup, Int>) {
        viewModelScope.launch {
            runCatching { targetRepository.saveTargets(targets) }
                .onFailure { Log.e("IronLog", "Saving muscle targets failed", it) }
        }
    }

    // FUS-3 (fusionsplan §4): cockpittet hoster nu editoren selv — interfacet leverer
    // data og skrivehandlinger fra eksisterende uiState-felter/metoder (ingen ny struktur).
    override fun currentBaselines(): Map<MuscleGroup, Int> = _uiState.value.muscleGroupTargetBaselines
    override fun hiddenMuscles(): Set<MuscleGroup> = _uiState.value.hiddenMuscleGroups
    override fun activeBlock(): BlockType? = _uiState.value.blockType
    override fun volumeMultiplier(): Float? =
        _uiState.value.blockType.weekConfig(_uiState.value.weekInBlock).volumeMultiplier
    override fun saveMuscleTargets(targets: Map<MuscleGroup, Int>) = saveMuscleGroupTargets(targets)
    override fun toggleMuscleVisibility(muscle: MuscleGroup) {
        viewModelScope.launch { userPrefsRepository.toggleMuscleVisibility(muscle) }
    }

    // FUS-5 (fusionsplan §4/B5): CycleStrip er inspektion — her er skriveretten.
    // Opslag i CyclePlan.cycle → eksisterende updatePeriodization (ingen ny struktur).
    override fun setProgramWeekIndex(cycleIndex: Int) {
        val week = CyclePlan.cycle.getOrNull(cycleIndex) ?: return
        updatePeriodization(week.block, _uiState.value.progressionScheme, week.weekInBlock)
    }

    fun openPlannedVolumeSheet() { _uiState.update { it.copy(showPlannedVolumeSheet = true) } }
    fun closePlannedVolumeSheet() { _uiState.update { it.copy(showPlannedVolumeSheet = false) } }

    fun openVolumeCockpit() { _uiState.update { it.copy(showVolumeCockpit = true) } }
    fun closeVolumeCockpit() { _uiState.update { it.copy(showVolumeCockpit = false) } }

    // FIX: Rettede type mismatch. Var tidligere `restDaysPerRotation = s.autoSyncTargets` (Boolean til Int)
    private fun snapshotOf(s: ProgramBuilderUiState) = ProgramSnapshot(
        days = s.days, programName = s.programName, autoSyncTargets = s.autoSyncTargets,
        blockType = s.blockType, weekInBlock = s.weekInBlock, progressionScheme = s.progressionScheme,
        restDaysPerRotation = s.restDaysPerRotation
    )

    override fun setRestDaysPerRotation(days: Int) {
        // This IS persisted on ProgramTemplate, and it decides how long a rotation is for the
        // analytics heatmap as well as for planned volume here — so it has to mark the program
        // dirty like any other structural edit. The old comment claimed it was view-only, which
        // was true only because the save path had been leaving it out.
        pushUndo()
        _uiState.update { it.copy(restDaysPerRotation = days.coerceIn(-1, 7), isDirty = true) }
        triggerAutoSave()
    }

    private fun pushUndo() {
        val snap = snapshotOf(_uiState.value)
        if (undoStack.lastOrNull() == snap) return          // coalesce no-op re-entry
        undoStack.addLast(snap)
        while (undoStack.size > UNDO_LIMIT) undoStack.removeFirst()
        _canUndo.value = true
    }

    private fun finalizeUndo() {                            // drop snapshot if edit changed nothing
        if (undoStack.isNotEmpty() && undoStack.last() == snapshotOf(_uiState.value)) undoStack.removeLast()
        _canUndo.value = undoStack.isNotEmpty()
    }

    fun undo() {
        val snap = undoStack.removeLastOrNull() ?: return
        _canUndo.value = undoStack.isNotEmpty()
        _uiState.update {
            it.copy(
                days = snap.days, programName = snap.programName, autoSyncTargets = snap.autoSyncTargets,
                blockType = snap.blockType, weekInBlock = snap.weekInBlock, progressionScheme = snap.progressionScheme,
                restDaysPerRotation = snap.restDaysPerRotation, // FIX: Tilføjet for at gendanne state korrekt
                activeInput = null, isDirty = true, canSave = evaluateCanSave(snap.programName, snap.days)
            )
        }
        // Undo is now the only way back, so it has to reach the database. Without this it rolled
        // the screen back and left the autosaved version standing — the next edit would then
        // write the undone state's successor over a program the user believed was restored.
        triggerAutoSave()
    }

    fun onNameEditEnd() { if (nameEditOpen) { nameEditOpen = false; finalizeUndo() } }
    private fun clearUndo() { undoStack.clear(); _canUndo.value = false; nameEditOpen = false }

    // ─── RESET ──────────────────────────────────────────────────────────────
    fun resetForNewProgram() {
        autoSaveJob?.cancel()
        _uiState.value = ProgramBuilderUiState()
    }

    // ─── REORDER ────────────────────────────────────────────────────────────
    fun reorderDayByKey(fromDayId: Long, toDayId: Long) {
        if (fromDayId == toDayId) return
        _uiState.update { state ->
            val mutableDays = state.days.toMutableList()
            val fromIndex = mutableDays.indexOfFirst { it.id == fromDayId }
            val toIndex = mutableDays.indexOfFirst { it.id == toDayId }
            if (fromIndex != -1 && toIndex != -1) {
                val item = mutableDays.removeAt(fromIndex)
                mutableDays.add(toIndex, item)
                state.copy(days = mutableDays.toImmutableList(), isDirty = true)
            } else {
                state
            }
        }
        triggerAutoSave()
    }

    fun applyNotes(dayId: Long, slotId: Long, notes: String?) {
        updateExerciseSlot(dayId, slotId) { slot ->
            slot.copy(notes = notes?.takeIf { it.isNotBlank() })
        }
    }

    fun reorderExerciseByKey(fromSlotId: Long, toSlotId: Long) {
        if (fromSlotId == toSlotId) return
        _uiState.update { state ->
            val updatedDays = state.days.map { day ->
                val hasFrom = day.exercises.any { it.id == fromSlotId }
                val hasTo = day.exercises.any { it.id == toSlotId }
                if (hasFrom && hasTo) {
                    val mutableExercises = day.exercises.toMutableList()
                    val fromIndex = mutableExercises.indexOfFirst { it.id == fromSlotId }
                    val toIndex = mutableExercises.indexOfFirst { it.id == toSlotId }
                    val item = mutableExercises.removeAt(fromIndex)
                    mutableExercises.add(toIndex, item)
                    day.copy(exercises = mutableExercises.toImmutableList())
                } else {
                    day
                }
            }.toImmutableList()
            state.copy(days = updatedDays, isDirty = true)
        }
        triggerAutoSave()
    }

    // ─── DELETE DAY ─────────────────────────────────────────────────────────
    fun requestDeleteDay(dayId: Long) {
        _deleteConfirmDayId.value = dayId
    }

    fun confirmDeleteDay() {
        val id = _deleteConfirmDayId.value ?: return
        _deleteConfirmDayId.value = null
        removeDay(id)
    }

    fun cancelDeleteDay() {
        _deleteConfirmDayId.value = null
    }

    // ─── BATCH ADD EXERCISES ────────────────────────────────────────────────
    fun onExercisesBatchSelected(dayId: Long, exerciseIds: List<Long>) {
        viewModelScope.launch {
            val exercises = exerciseRepository.getExercisesByIds(exerciseIds.toSet())
            val exerciseMap = exercises.associateBy { it.id }

            _uiState.update { state ->
                val newSlots = exerciseIds.mapNotNull { id ->
                    val ex = exerciseMap[id] ?: return@mapNotNull null
                    ExerciseSlotDraft(
                        exerciseId = id,
                        exerciseName = ex.name,
                        brand = ex.brand,
                        equipment = ex.equipment?.name,
                        rpe = "%.1f".format(Locale.US, state.blockType.weekConfig(state.weekInBlock).baseRpe),
                        progressionStrategyJson = createBlockDefaultJsonForWeek(
                            json, "8", state.blockType, state.weekInBlock, ex.preferredIncrementKg
                        ),
                        progressionPreset = ProgressionPreset.BLOCK_DEFAULT,
                        preferredIncrementKg = ex.preferredIncrementKg,
                        primaryMuscles = ex.primaryMuscles
                    ).withSetsFromStrategy(previousJson = null)
                }
                val updatedDays = state.days.map { day ->
                    if (day.id == dayId) day.copy(exercises = (day.exercises + newSlots).toImmutableList())
                    else day
                }.toImmutableList()
                state.copy(days = updatedDays, isDirty = true, expandedDayId = dayId)
            }
            triggerAutoSave()
        }
    }

    // ─── AUTO-SAVE ──────────────────────────────────────────────────────────
    /**
     * Persists the edit after a pause in typing.
     *
     * This used to bail out on `originalProgramId != null` — that is, on every program that had
     * ever been saved — so autosave covered new drafts only and editing a real program still hung
     * entirely on the save button. Editing an existing program is the common case, and it was the
     * unprotected one.
     *
     * The draft flag has to be read from the stored row rather than assumed. The old code derived
     * it from `draftProgramId`, which is null for an existing program, and fell back to `true`;
     * running that path against a real program would have marked it a draft and dropped it out of
     * the program list.
     */
    private fun triggerAutoSave() {
        if (!_uiState.value.canSave) return

        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch {
            _uiState.update { it.copy(lastSavedText = SavingLabel) }
            delay(AUTOSAVE_DEBOUNCE_MS)

            val state = _uiState.value
            val storedIsDraft = (state.originalProgramId ?: state.draftProgramId)?.let { id ->
                withContext(ioDispatcher) { repository.getProgramById(id)?.isDraft }
            }
            // Only a program that has never been committed is a draft. An unknown row is one that
            // does not exist yet, which is a new program.
            val isDraft = storedIsDraft ?: (state.originalProgramId == null)

            try {
                performSave(isDraft = isDraft)
                // Locale.US, not getDefault(): this string goes on the screen beside English
                // labels, and the phone's locale is not the app's. CLAUDE.md rule 28 — the same
                // default that put "116,4" next to "152.5" and a Danish month name on a PR card.
                // BLD-06 made this string visible during the write, so it is read more often now.
                val time = SimpleDateFormat("HH:mm", Locale.US).format(Date())
                _uiState.update {
                    it.copy(
                        isDirty = false,
                        lastSavedText = if (isDraft) "Draft saved $time" else "Saved $time"
                    )
                }
            } catch (e: CancellationException) {
                // A newer edit superseded this write. Not a failure, and rethrowing keeps the
                // job's cancellation honest instead of reporting a save error the user caused
                // by typing again.
                throw e
            } catch (e: Exception) {
                Log.e("IronLog", "Autosave failed", e)
                _uiState.update { it.copy(lastSavedText = "Not saved") }
                _snackbarEvent.emit(
                    BuilderSnackbar("Autosave failed. Check storage and retry.", retry = RetryAction.SAVE)
                )
            }
        }
    }

    // ─── CELL TAP / NUMPAD ──────────────────────────────────────────────────
    fun onCellTapped(dayId: Long, slotId: Long, field: SlotField) {
        finalizeUndo()   // close prior cell/name edit (pop if it was a no-op)
        pushUndo()       // before-snapshot for this cell edit (catches numpad keystrokes)
        _uiState.update { it.copy(activeInput = ActiveInputTarget(dayId, slotId, field)) }
    }

    fun onToggleAutoSync(enabled: Boolean) {
        // MS-06 removed the sheet this used to be reached through, so the row is now a
        // one-tap autosaved write with nothing in front of it. Same shape of edit as
        // setRestDaysPerRotation above, and it takes the same snapshot.
        pushUndo()
        _uiState.update { it.copy(autoSyncTargets = enabled, isDirty = true) }
        triggerAutoSave()
    }

    fun onNumpadInput(value: String) {
        val target = _uiState.value.activeInput ?: return

        // ✅ FIX 2: autoSave = false — undgå autosave på hvert tastetryk
        updateExerciseSlot(target.dayId, target.slotId, autoSave = false) { slot ->
            val current = when (target.field) {
                SlotField.WEIGHT -> slot.weight
                SlotField.SETS   -> slot.sets
                SlotField.REPS   -> slot.reps
                SlotField.RPE    -> slot.rpe
            }

            val candidate = if (target.isFirstKeystroke) value else current + value

            val isValid = when (target.field) {
                SlotField.SETS, SlotField.REPS ->
                    candidate.all { it.isDigit() } && (candidate.toIntOrNull() ?: 0) > 0
                SlotField.WEIGHT ->
                    candidate.matches(Regex("^\\d*\\.?\\d*$")) && candidate != "."
                SlotField.RPE ->
                    candidate.matches(Regex("^\\d*\\.?\\d*$")) && candidate != "." &&
                            (candidate.toFloatOrNull() ?: 0f) in 0f..10f
            }

            if (isValid) {
                val shouldShiftToCustom =
                    target.field == SlotField.RPE &&
                            (slot.progressionPreset == ProgressionPreset.BLOCK_DEFAULT ||
                                    slot.progressionPreset == ProgressionPreset.HIT_STANDARD)

                val updatedPreset =
                    if (shouldShiftToCustom) ProgressionPreset.CUSTOM else slot.progressionPreset

                when (target.field) {
                    SlotField.WEIGHT -> slot.copy(weight = candidate, progressionPreset = updatedPreset)
                    SlotField.SETS   -> slot.copy(sets = candidate, progressionPreset = updatedPreset)
                    SlotField.REPS   -> slot.copy(reps = candidate, progressionPreset = updatedPreset)
                    SlotField.RPE    -> slot.copy(rpe = candidate, progressionPreset = updatedPreset)
                }
            } else {
                viewModelScope.launch { _invalidInputEvent.emit(Unit) }
                slot
            }
        }

        // ✅ Efter første tastetryk: skift til append-mode
        if (target.isFirstKeystroke) {
            _uiState.update { it.copy(activeInput = it.activeInput?.copy(isFirstKeystroke = false)) }
        }
    }

    fun onNumpadBackspace() {
        val target = _uiState.value.activeInput ?: return
        updateExerciseSlot(target.dayId, target.slotId) { slot ->
            val shouldShiftToCustom =
                target.field == SlotField.RPE &&
                        (slot.progressionPreset == ProgressionPreset.BLOCK_DEFAULT ||
                                slot.progressionPreset == ProgressionPreset.HIT_STANDARD)
            val updatedPreset =
                if (shouldShiftToCustom) ProgressionPreset.CUSTOM else slot.progressionPreset

            when (target.field) {
                SlotField.WEIGHT -> slot.copy(weight = slot.weight.dropLast(1))
                SlotField.SETS   -> slot.copy(sets = slot.sets.dropLast(1))
                SlotField.REPS   -> slot.copy(reps = slot.reps.dropLast(1), progressionPreset = updatedPreset)
                SlotField.RPE    -> slot.copy(rpe = slot.rpe.dropLast(1), progressionPreset = updatedPreset)
            }
        }
    }

    fun onNumpadDone() {
        finalizeUndo()
        _uiState.update { it.copy(activeInput = null) }
    }

    fun onNumpadNext() {
        val current = _uiState.value.activeInput ?: return
        pushUndo()       // boundary: undo steps field-by-field across NEXT
        val fields = listOf(SlotField.SETS, SlotField.WEIGHT, SlotField.REPS, SlotField.RPE)
        if (current.field == SlotField.RPE) {
            val day = _uiState.value.days.firstOrNull { it.id == current.dayId }
            val exercises = day?.exercises.orEmpty()
            val currentIndex = exercises.indexOfFirst { it.id == current.slotId }
            if (currentIndex != -1 && currentIndex + 1 < exercises.size) {
                val nextSlot = exercises[currentIndex + 1]
                _uiState.update {
                    it.copy(
                        activeInput = ActiveInputTarget(
                            dayId = current.dayId,
                            slotId = nextSlot.id,
                            field = SlotField.SETS,
                            isFirstKeystroke = true
                        )
                    )
                }
            } else {
                onNumpadDone()
            }
        } else {
            val nextIndex = fields.indexOf(current.field) + 1
            if (nextIndex in fields.indices) {
                _uiState.update {
                    it.copy(
                        activeInput = current.copy(
                            field = fields[nextIndex],
                            isFirstKeystroke = true
                        )
                    )
                }
            } else {
                onNumpadDone()
            }
        }
    }

    fun onNumpadContextAdd(target: ActiveInputTarget) { applyStep(target, +1) }
    fun onNumpadContextSub(target: ActiveInputTarget) { applyStep(target, -1) }

    fun onSwipeStep(dayId: Long, slotId: Long, field: SlotField, multiplier: Int) {
        applyStep(ActiveInputTarget(dayId, slotId, field), multiplier)
    }

    private fun applyStep(target: ActiveInputTarget, multiplier: Int) {
        updateExerciseSlot(target.dayId, target.slotId) { slot ->
            val weightStep = _uiState.value.days.firstOrNull { it.id == target.dayId }
                ?.exercises?.firstOrNull { it.id == target.slotId }?.preferredIncrementKg ?: 2.5f
            val step = when (target.field) {
                SlotField.WEIGHT -> weightStep
                SlotField.SETS   -> 1f
                SlotField.REPS   -> 1f
                SlotField.RPE    -> 0.5f
            } * multiplier
            val shouldShiftToCustom =
                target.field == SlotField.RPE &&
                        (slot.progressionPreset == ProgressionPreset.BLOCK_DEFAULT ||
                                slot.progressionPreset == ProgressionPreset.HIT_STANDARD)
            val updatedPreset =
                if (shouldShiftToCustom) ProgressionPreset.CUSTOM else slot.progressionPreset

            when (target.field) {
                SlotField.SETS -> {
                    val current = slot.sets.toFloatOrNull() ?: 0f
                    slot.copy(sets = (current + step).toInt().coerceAtLeast(1).toString())
                }
                SlotField.REPS -> {
                    val current = slot.reps.toFloatOrNull() ?: 0f
                    slot.copy(
                        reps = (current + step).toInt().coerceAtLeast(1).toString(),
                        progressionPreset = updatedPreset
                    )
                }
                SlotField.WEIGHT -> {
                    val current = slot.weight.toFloatOrNull() ?: 0f
                    val newWeight = (current + step).coerceAtLeast(0f)
                    val rounded = (newWeight * 100).roundToInt() / 100f
                    slot.copy(weight = formatWeight(rounded.toDouble()))
                }
                SlotField.RPE -> {
                    val current = slot.rpe.toFloatOrNull() ?: 8.0f
                    val newRpe = (current + step).coerceIn(0f, 10f)
                    slot.copy(
                        rpe = "%.1f".format(Locale.US, newRpe),
                        progressionPreset = updatedPreset
                    )
                }
            }
        }
    }

    // ─── PRESETS ────────────────────────────────────────────────────────────
    fun applyPreset(dayId: Long, slotId: Long, preset: ProgressionPreset) {
        updateExerciseSlot(dayId, slotId) { slot ->
            val currentBlock = _uiState.value.blockType
            val (newJson, newRpe) = when (preset) {
                ProgressionPreset.BLOCK_DEFAULT -> {
                    val currentWeekInBlock = _uiState.value.weekInBlock
                    val rpe = String.format(
                        Locale.US, "%.1f",
                        currentBlock.weekConfig(currentWeekInBlock).baseRpe
                    )
                    createBlockDefaultJsonForWeek(
                        json, slot.reps, currentBlock, currentWeekInBlock, slot.preferredIncrementKg
                    ) to rpe
                }
                ProgressionPreset.HIT_STANDARD -> {
                    val rpe = String.format(Locale.US, "%.1f", 9.0f)
                    createHitStandardJson(json, slot) to rpe
                }
                ProgressionPreset.STRAIGHT_SETS -> {
                    val rpe = slot.rpe.ifEmpty { "8.0" }
                    createStraightSetsJson(json, slot) to rpe
                }
                ProgressionPreset.NONE   -> null to slot.rpe
                ProgressionPreset.CUSTOM -> slot.progressionStrategyJson to slot.rpe
            }
            slot.copy(
                progressionPreset = preset,
                progressionStrategyJson = newJson,
                rpe = newRpe
            ).withSetsFromStrategy(slot.progressionStrategyJson)
        }
        triggerAutoSave()
    }

    /**
     * Re-derives the Sets column from whatever strategy the slot now carries.
     *
     * Must be applied at every site that writes progressionStrategyJson. A slot with back-offs
     * does not use its Sets value at all — LoggingRepository generates one top set and appends the
     * back-offs — so the column was free to drift, and a block transition that zeroed the
     * back-offs handed the plan straight to whatever stale number had been sitting there. Keeping
     * the two in step here is what lets the column be read-only in the UI instead of a lie.
     */
    private fun parseStrategy(raw: String?): ProgressionStrategy? = raw
        ?.let { runCatching { json.decodeFromString<ProgressionStrategy>(it) }.getOrNull() }

    /**
     * Pins the Sets column to the number of sets actually performed at the slot's stated weight,
     * reps and RPE.
     *
     * With back-offs that is one, because the rest of the row is a top-set prescription the
     * back-offs do not follow. Without them the column is the authority and is left alone — the
     * one exception being the moment back-offs are removed, where it would otherwise inherit
     * whatever value had been sitting unused underneath the strategy.
     */
    private fun ExerciseSlotDraft.withSetsFromStrategy(previousJson: String?): ExerciseSlotDraft {
        val next = parseStrategy(progressionStrategyJson)
        return when {
            ProgressionEngine.producesBackoffs(next) ->
                copy(sets = ProgressionEngine.topSetCount(next, sets.toIntOrNull() ?: 1).toString())

            ProgressionEngine.producesBackoffs(parseStrategy(previousJson)) -> copy(sets = "1")

            else -> this
        }
    }

    // ─── PERIODIZATION ──────────────────────────────────────────────────────
    fun onPeriodizationEditClick() {
        _uiState.update { it.copy(showPeriodizationSheet = true) }
    }

    fun onPeriodizationDismiss() {
        _uiState.update { it.copy(showPeriodizationSheet = false) }
    }

    fun updatePeriodization(
        blockType: BlockType,
        progressionScheme: String,
        weekInBlock: Int
    ) {
        _uiState.update { state ->
            val safeWeekInBlock = weekInBlock.coerceIn(1, blockType.maxWeeks)
            val config = blockType.weekConfig(safeWeekInBlock)
            val updatedDays = state.days.map { day ->
                day.copy(exercises = day.exercises.map { slot ->
                    if (slot.progressionPreset == ProgressionPreset.BLOCK_DEFAULT) {
                        val newJson = createBlockDefaultJsonForWeek(
                            json, slot.reps, blockType, safeWeekInBlock, slot.preferredIncrementKg
                        )
                        slot.copy(
                            rpe = "%.1f".format(Locale.US, config.baseRpe),
                            progressionStrategyJson = newJson
                        ).withSetsFromStrategy(slot.progressionStrategyJson)
                    } else slot
                }.toImmutableList())
            }.toImmutableList()
            state.copy(
                blockType = blockType,
                progressionScheme = progressionScheme,
                showPeriodizationSheet = false,
                isDirty = true,
                days = updatedDays,
                weekInBlock = safeWeekInBlock
            )
        }
        triggerAutoSave()
    }

    fun applyCustomStrategy(
        dayId: Long, slotId: Long,
        json: String, rpe: String, reps: String, increment: Float
    ) {
        updateExerciseSlot(dayId, slotId) { slot ->
            slot.copy(
                progressionStrategyJson = json,
                rpe = rpe,
                reps = reps,
                progressionPreset = ProgressionPreset.CUSTOM,
                preferredIncrementKg = increment
            ).withSetsFromStrategy(slot.progressionStrategyJson)
        }
        triggerAutoSave()
    }

    // ─── LOAD PROGRAM ───────────────────────────────────────────────────────
    fun loadProgram(programId: Long) {
        if (_uiState.value.originalProgramId == programId ||
            _uiState.value.draftProgramId == programId
        ) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val program = repository.getProgramById(programId) ?: return@launch
                val blockType = BlockType.fromString(program.blockType ?: "")
                val weekInBlock = program.weekInBlock

                val daysWithSlots =
                    trainingProgramRepository.getDaysWithSlotsForProgram(programId).first()
                val allExerciseIds =
                    daysWithSlots.flatMap { it.slots.map { s -> s.exerciseId } }.toSet()
                val exerciseMap =
                    exerciseRepository.getExercisesByIds(allExerciseIds).associateBy { it.id }

                val dayDrafts = daysWithSlots.map { item ->
                    val exerciseDrafts = item.slots.sortedBy { it.orderIndex }.map { slot ->
                        val exercise = exerciseMap[slot.exerciseId]
                        ExerciseSlotDraft(
                            id = slot.id,
                            exerciseId = slot.exerciseId,
                            exerciseName = exercise?.name ?: "Unknown",
                            brand = exercise?.brand,
                            equipment = exercise?.equipment?.name,
                            sets = slot.targetSets.toString(),
                            reps = slot.targetReps.toString(),
                            weight = slot.targetWeight?.let { formatWeight(it) } ?: "",
                            rpe = slot.targetRpe?.toString() ?: "%.1f".format(
                                Locale.US, blockType.weekConfig(weekInBlock).baseRpe
                            ),
                            progressionStrategyJson = slot.progressionStrategyJson,
                            progressionPreset = resolveProgressionPreset(
                                json, slot.progressionPreset, slot.progressionStrategyJson,
                                blockType, weekInBlock
                            ),
                            notes = slot.notes,
                            preferredIncrementKg = exercise?.preferredIncrementKg ?: 2.5f,
                            primaryMuscles = exercise?.primaryMuscles ?: emptyList()
                        ).withSetsFromStrategy(previousJson = null)
                        // Existing programs were written while the column was free to drift, so
                        // the stored targetSets can disagree with what a session will generate.
                        // Reconciling on load is what stops the cell from being a locked lie.
                    }
                    WorkoutDayDraft(
                        id = item.day.id,
                        name = item.day.name,
                        exercises = exerciseDrafts.toImmutableList()
                    )
                }.toImmutableList()

                _uiState.update { state ->
                    state.copy(
                        programName = program.name,
                        days = dayDrafts,
                        originalProgramId = if (program.isDraft) null else programId,
                        draftProgramId = if (program.isDraft) programId else null,
                        isLoading = false,
                        isDirty = false,
                        canSave = evaluateCanSave(program.name, dayDrafts),
                        lastSavedText = if (program.isDraft) "Draft loaded" else "",
                        originalIsActive = program.isActive,
                        // Was never read back, so reopening a program always reset the rotation
                        // to "auto" no matter what had been set.
                        restDaysPerRotation = program.restDaysPerRotation,
                        progressionScheme = program.progressionScheme ?: "RPE-based",
                        currentWeek = program.currentWeek,
                        weekInBlock = weekInBlock,
                        blockType = blockType,
                        autoSyncTargets = program.autoSyncTargets
                    )
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    // ─── SLOT UPDATE (med autoSave-kontrol) ─────────────────────────────────
    fun updateExerciseSlot(
        dayId: Long,
        slotId: Long,
        autoSave: Boolean = true,
        update: (ExerciseSlotDraft) -> ExerciseSlotDraft
    ) {
        _uiState.update { state ->
            state.copy(
                isDirty = true,
                days = state.days.map { day ->
                    if (day.id != dayId) day
                    else day.copy(exercises = day.exercises.map { slot ->
                        if (slot.id == slotId) update(slot) else slot
                    }.toImmutableList())
                }.toImmutableList()
            )
        }
        if (autoSave) triggerAutoSave()
    }

    // ─── PROGRAM NAME / DAYS ────────────────────────────────────────────────
    fun onProgramNameChange(newName: String) {
        if (!nameEditOpen) { pushUndo(); nameEditOpen = true }
        _uiState.update {
            it.copy(
                programName = newName,
                isDirty = true,
                canSave = evaluateCanSave(newName, it.days)
            )
        }
        triggerAutoSave()
    }

    fun addDay() {
        _uiState.update { state ->
            val newDay = WorkoutDayDraft(name = "Day ${state.days.size + 1}")
            val updatedDays = (state.days + newDay).toImmutableList()
            state.copy(
                days = updatedDays,
                expandedDayId = newDay.id,
                isDirty = true,
                canSave = evaluateCanSave(state.programName, updatedDays)
            )
        }
        triggerAutoSave()
    }

    fun removeDay(dayId: Long) {
        _uiState.update { state ->
            val updatedDays = state.days.filter { it.id != dayId }.toImmutableList()
            state.copy(
                days = updatedDays,
                expandedDayId = if (state.expandedDayId == dayId) null else state.expandedDayId,
                isDirty = true,
                canSave = evaluateCanSave(state.programName, updatedDays)
            )
        }
        triggerAutoSave()
    }

    fun updateDayName(dayId: Long, newName: String) {
        _uiState.update { state ->
            state.copy(
                days = state.days.map { if (it.id == dayId) it.copy(name = newName) else it }
                    .toImmutableList(),
                isDirty = true
            )
        }
        triggerAutoSave()
    }

    fun toggleDayExpanded(dayId: Long) {
        _uiState.update { it.copy(expandedDayId = if (it.expandedDayId == dayId) null else dayId) }
    }

    fun removeExerciseFromDay(dayId: Long, slotId: Long) {
        val slot = _uiState.value.days.find { it.id == dayId }
            ?.exercises?.find { it.id == slotId } ?: return
        pushUndo()
        _uiState.update { state ->
            state.copy(
                days = state.days.map { day ->
                    if (day.id == dayId) day.copy(
                        exercises = day.exercises.filter { it.id != slotId }.toImmutableList()
                    ) else day
                }.toImmutableList(),
                isDirty = true
            )
        }
        viewModelScope.launch { _snackbarEvent.emit(BuilderSnackbar("Deleted: ${slot.exerciseName}", withUndo = true)) }
        triggerAutoSave()
    }

    // ─── PROGRESSION JSON ───────────────────────────────────────────────────
    private fun syncCustomStrategyJson(draft: ExerciseSlotDraft): String? {
        val currentJson = draft.progressionStrategyJson ?: return null
        return try {
            val strategy =
                json.decodeFromString<ProgressionStrategy>(currentJson) as? ProgressionStrategy.RpeAuto
                    ?: return currentJson
            val syncedStrategy = strategy.copy(
                targetReps = draft.reps.toIntOrNull() ?: strategy.targetReps,
                targetRpe = draft.rpe.toFloatOrNull() ?: strategy.targetRpe
            )
            json.encodeToString(ProgressionStrategy.serializer(), syncedStrategy)
        } catch (e: Exception) {
            Log.e("IronLog", "Failed to sync custom strategy JSON.", e)
            currentJson
        }
    }

    private suspend fun generateProgressionJson(draft: ExerciseSlotDraft): String? {
        if (draft.progressionPreset == ProgressionPreset.NONE) return null
        if (draft.progressionPreset == ProgressionPreset.CUSTOM) {
            return syncCustomStrategyJson(draft)
        }
        val reps = draft.reps.ifBlank { "8" }
        return when (draft.progressionPreset) {
            ProgressionPreset.HIT_STANDARD  -> createHitStandardJson(json, draft)
            ProgressionPreset.STRAIGHT_SETS -> createStraightSetsJson(json, draft)
            ProgressionPreset.BLOCK_DEFAULT -> {
                val currentBlock = _uiState.value.blockType
                createBlockDefaultJsonForWeek(
                    json, reps, currentBlock, _uiState.value.weekInBlock, draft.preferredIncrementKg
                )
            }
            else -> null
        }
    }

    private fun evaluateCanSave(name: String, days: List<WorkoutDayDraft>): Boolean =
        name.isNotBlank() && days.isNotEmpty()

    private suspend fun performSave(isDraft: Boolean): Long = saveMutex.withLock {
        withContext(ioDispatcher) {
            val stateAtSave = _uiState.value

            val daysWithSlots = stateAtSave.days.mapIndexed { index, dayDraft ->
                val dayIdToSave = if (dayDraft.id < 0) 0L else dayDraft.id
                WorkoutDayTemplate(
                    id = dayIdToSave,
                    programId = stateAtSave.originalProgramId ?: stateAtSave.draftProgramId ?: 0L,
                    name = dayDraft.name,
                    orderIndex = index
                ) to dayDraft.exercises.mapIndexed { slotIndex, exDraft ->
                    val jsonToSave = generateProgressionJson(exDraft)

                    val strategyRpe: Float?
                    val strategyReps: Int?
                    if (!jsonToSave.isNullOrEmpty()) {
                        val strategy = runCatching {
                            json.decodeFromString<ProgressionStrategy.RpeAuto>(jsonToSave)
                        }.getOrNull()
                        strategyRpe = strategy?.targetRpe
                        strategyReps = strategy?.targetReps
                    } else {
                        strategyRpe = null
                        strategyReps = null
                    }

                    val slotIdToSave = if (exDraft.id < 0) 0L else exDraft.id

                    ExerciseSlot(
                        id = slotIdToSave,
                        workoutDayId = 0,
                        exerciseId = exDraft.exerciseId,
                        orderIndex = slotIndex,
                        targetSets = exDraft.sets.toIntOrNull() ?: 3,
                        targetReps = exDraft.reps.toIntOrNull() ?: strategyReps ?: 8,
                        targetRpe = exDraft.rpe.toFloatOrNull() ?: strategyRpe ?: 8.0f,
                        targetWeight = exDraft.weight.toDoubleOrNull(),
                        notes = exDraft.notes?.takeIf { it.isNotBlank() },
                        progressionStrategyJson = jsonToSave,
                        progressionPreset = exDraft.progressionPreset.name
                    )
                }
            }

            val existingProgram =
                stateAtSave.originalProgramId?.let { repository.getProgramById(it) }

            val program = ProgramTemplate(
                id = stateAtSave.originalProgramId ?: stateAtSave.draftProgramId ?: 0L,
                name = stateAtSave.programName,
                isDraft = isDraft,
                isActive = existingProgram?.isActive ?: stateAtSave.originalIsActive,
                currentWeek = stateAtSave.currentWeek,
                weekInBlock = stateAtSave.weekInBlock,
                blockType = stateAtSave.blockType.name,
                progressionScheme = stateAtSave.progressionScheme,
                autoSyncTargets = stateAtSave.autoSyncTargets,
                // Omitting this meant every save wrote the default -1 back over whatever the
                // lifter had set, and the analytics heatmap — which reads the persisted value —
                // could only ever see "auto". An 8-day rotation was recomputed as 7 on both
                // screens, in the same direction, with nothing on screen to suggest it.
                restDaysPerRotation = stateAtSave.restDaysPerRotation
            )

            val (savedProgramId, generatedIds) = withContext(NonCancellable) {
                val result = repository.saveFullProgram(program, daysWithSlots)
                if (isDraft) {
                    _uiState.update { current ->
                        if (current.draftProgramId == null) current.copy(draftProgramId = result.first)
                        else current
                    }
                }
                result
            }

            val dayIdMap = mutableMapOf<Long, Long>()
            val slotIdMap = mutableMapOf<Long, Long>()

            stateAtSave.days.forEachIndexed { dIndex, draftDay ->
                val realDayId = generatedIds[dIndex].first
                if (draftDay.id < 0) dayIdMap[draftDay.id] = realDayId

                draftDay.exercises.forEachIndexed { sIndex, draftSlot ->
                    val realSlotId = generatedIds[dIndex].second.getOrNull(sIndex) ?: 0L
                    if (draftSlot.id < 0) slotIdMap[draftSlot.id] = realSlotId
                }
            }

            if (dayIdMap.isNotEmpty() || slotIdMap.isNotEmpty()) {
                _uiState.update { currentState ->
                    val updatedDays = currentState.days.map { liveDay ->
                        val mappedDayId = dayIdMap[liveDay.id] ?: liveDay.id
                        liveDay.copy(
                            id = mappedDayId,
                            exercises = liveDay.exercises.map { liveSlot ->
                                val mappedSlotId = slotIdMap[liveSlot.id] ?: liveSlot.id
                                liveSlot.copy(id = mappedSlotId)
                            }.toImmutableList()
                        )
                    }.toImmutableList()
                    currentState.copy(days = updatedDays)
                }
            }

            savedProgramId
        }
    }

    fun saveProgramFinal() {
        if (!_uiState.value.canSave) return
        lastSaveSnapshot = snapshotOf(_uiState.value)   // #1: capture BEFORE any mutation
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            try {
                autoSaveJob?.cancel()
                val savedId = performSave(isDraft = false)
                _uiState.update { current ->
                    current.copy(isSaving = false, isDirty = false, originalProgramId = savedId, draftProgramId = null, lastSavedText = "")
                }
                // The stack used to be cleared here, back when a save was a commit point and the
                // snackbar's UNDO took over as the only revert. With autosave the button is just
                // "write it now", and wiping the history on it would throw away the only route
                // back to where the edit started.
                _saveSuccess.emit(savedId)
            } catch (e: Exception) {
                lastSaveSnapshot = null
                _uiState.update { it.copy(isSaving = false) }
                _snackbarEvent.emit(BuilderSnackbar("Save failed. Check storage and retry.", retry = RetryAction.SAVE))
            }
        }
    }

    // #1 (audit): revert the last committed save — restore pre-save state AND re-persist to DB.
// #1 (audit): revert the last committed save — restore pre-save state AND re-persist to DB.
    fun undoLastSave() {
        val snap = lastSaveSnapshot ?: return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    days = snap.days, programName = snap.programName, autoSyncTargets = snap.autoSyncTargets,
                    blockType = snap.blockType, weekInBlock = snap.weekInBlock, progressionScheme = snap.progressionScheme,
                    restDaysPerRotation = snap.restDaysPerRotation,
                    activeInput = null, isSaving = true
                )
            }
            try {
                performSave(isDraft = false)   // NonCancellable DB-write happens inside performSave (P0)
                // Only now: a snapshot consumed before the write succeeded left RETRY with
                // nothing to revert to, so the retry it offered returned immediately.
                lastSaveSnapshot = null
                _uiState.update { it.copy(isSaving = false, isDirty = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isSaving = false, isDirty = true) }
                _snackbarEvent.emit(BuilderSnackbar("Revert failed. Check storage and retry.", retry = RetryAction.REVERT))
            }
        }
    }

    // ─── DISCARD ────────────────────────────────────────────────────────────
    /**
     * Writes any pending edit immediately instead of waiting out the debounce.
     *
     * Leaving the builder used to raise "Discard Changes?", which was honest while edits lived
     * only in memory. Now they are already on disk within a second and a half, so the dialog would
     * have offered to discard something it could not take back. Leaving flushes instead of asking,
     * and the undo button is what walks an edit back.
     */
    fun flushPendingSave() {
        if (autoSaveJob?.isActive != true) return
        autoSaveJob?.cancel()
        if (!_uiState.value.canSave) return
        viewModelScope.launch {
            val state = _uiState.value
            val storedIsDraft = (state.originalProgramId ?: state.draftProgramId)?.let { id ->
                withContext(ioDispatcher) { repository.getProgramById(id)?.isDraft }
            }
            val isDraft = storedIsDraft ?: (state.originalProgramId == null)
            runCatching { performSave(isDraft = isDraft) }
                .onFailure { Log.e("IronLog", "Flush on exit failed", it) }
        }
    }

    // ─── VOLUME COCKPIT-HOST (Fase 2, G7) — tillæg, intet eksisterende ændret ───────────────

    /** Feature-flag (planens Fase 2 (4)): default ON — arkene ligger bag flagget én release. */
    val volumeCockpitEnabled: Flow<Boolean> = userPrefsRepository.volumeCockpitEnabled

    override val programInputs: Flow<ProgramVolumeInputs> =
        uiState.map { st -> ProgramVolumeInputs(
            days = st.days.mapIndexed { i, d -> DayInput(d.id, d.name, i, isRestDay = false) },
            slots = st.days.flatMap { d -> d.exercises.map { s -> SlotInput(
                slotId = s.id, exerciseId = s.exerciseId, exerciseName = s.exerciseName,
                primaryMuscles = s.primaryMuscles,
                strategyJson = s.progressionStrategyJson, rpe = s.rpe,
                declaredSets = s.sets.toIntOrNull() ?: 0, dayId = d.id
            ) } },
            restDaysPerRotation = st.restDaysPerRotation,
            blockType = st.blockType, weekInBlock = st.weekInBlock,
            hiddenMuscles = st.hiddenMuscleGroups
        ) }.distinctUntilChanged()

    override fun requestFocusDay(dayId: Long, slotId: Long) {
        // Scroll-til-slot er en senere integration — dagen åbnes, så dens øvelser er synlige.
        _uiState.update { it.copy(expandedDayId = dayId) }
    }

    override fun updateSlotSets(dayId: Long, slotId: Long, newSets: Int) {
        val clamped = newSets.coerceAtLeast(1)
        updateExerciseSlot(dayId, slotId) { slot ->
            slot.copy(sets = clamped.toString())
        }
    }
}
