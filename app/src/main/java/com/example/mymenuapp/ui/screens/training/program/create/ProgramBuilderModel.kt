package com.example.mymenuapp.ui.screens.training.program.create

import androidx.compose.runtime.Immutable
import com.example.mymenuapp.data.local.ProgramDao
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.ExerciseSlot
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.ProgressionEngine
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.domain.ProgressionStrategyParser
import com.example.mymenuapp.domain.volume.DayInput
import com.example.mymenuapp.domain.volume.ProgramVolumeInputs
import com.example.mymenuapp.domain.volume.SlotInput
import com.example.mymenuapp.ui.components.formatWeightInput
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.serialization.json.Json

enum class SlotField { WEIGHT, SETS, REPS, RPE }

@Immutable
data class ActiveInputTarget(
    val dayId: Long,
    val slotId: Long,
    val field: SlotField,
    val isFirstKeystroke: Boolean = true
)

/** Action callbacks for [ProgramBuilderContent]; defaults are no-ops for testing. */
@Immutable
class ProgramBuilderActions(
    val onBack: () -> Unit = {},
    val onUndo: () -> Unit = {},
    val onConfirmRpeCustom: () -> Unit = {},
    val onCancelRpeCustom: () -> Unit = {},
    val onProgramNameChange: (String) -> Unit = {},
    val onNameEditEnd: () -> Unit = {},
    val onOpenVolumeCockpit: () -> Unit = {},
    val onToggleDayExpanded: (Long) -> Unit = {},
    val onUpdateDayName: (Long, String) -> Unit = { _, _ -> },
    val onToggleRestDay: (Long) -> Unit = {},
    val onAddExercise: (Long) -> Unit = {},
    val onRequestDeleteDay: (Long) -> Unit = {},
    val onConfirmDeleteDay: () -> Unit = {},
    val onCancelDeleteDay: () -> Unit = {},
    val onReorderDay: (Long, Long) -> Unit = { _, _ -> },
    val onReorderExercise: (Long, Long) -> Unit = { _, _ -> },
    val onCellTapped: (Long, Long, SlotField) -> Unit = { _, _, _ -> },
    val onSwipeStep: (Long, Long, SlotField, Int) -> Unit = { _, _, _, _ -> },
    val onApplyPreset: (Long, Long, ProgressionPreset) -> Unit = { _, _, _ -> },
    val onSetDoubleProgressionRange: (Long, Long, Int, Int) -> Unit = { _, _, _, _ -> },
    val onRemoveExercise: (Long, Long) -> Unit = { _, _ -> },
    val onApplyCustomStrategy: (Long, Long, String, String, String, Float) -> Unit = { _, _, _, _, _, _ -> },
    val onApplyNotes: (Long, Long, String?) -> Unit = { _, _, _ -> },
    val onFetchHistoryNotes: suspend (Long) -> List<Pair<String, String>> = { emptyList() },
    val onFetchNextSessionReps: suspend (Long) -> Int? = { null },
    val onFetchNextSessionRpe: suspend (Long) -> Float? = { null },
    val onActivateProgram: () -> Unit = {},
    val onNavigateToLog: () -> Unit = {},
    val onAddDay: () -> Unit = {},
    val onToggleSlotExpanded: (Long) -> Unit = {},
    val onSlotDragStarted: () -> Unit = {},
    val onNumpadInput: (String) -> Unit = {},
    val onNumpadBackspace: () -> Unit = {},
    val onNumpadContextAdd: (ActiveInputTarget) -> Unit = {},
    val onNumpadContextSub: (ActiveInputTarget) -> Unit = {},
    val onNumpadNext: () -> Unit = {},
    val onNumpadDone: () -> Unit = {},
    val onNumpadCancel: () -> Unit = {}
)

private val tempIdCounter = AtomicLong(-1L)
fun generateTempId(): Long = tempIdCounter.getAndDecrement()
internal const val UNDO_LIMIT = 25

/** VolumeCockpit sizes its window from 7 training days + up to 7 rest days (`VolumeCockpitViewModel.kt:219`). */
internal const val MAX_DAYS_PER_ROTATION = 7

/** Long enough that a held stepper is one write; short enough that leaving right after an edit lands it. */
internal const val AUTOSAVE_DEBOUNCE_MS = 1_500L
internal data class ProgramSnapshot(
    val days: ImmutableList<WorkoutDayDraft>,
    val programName: String,
    val autoSyncTargets: Boolean,
    val blockType: BlockType,
    val weekInBlock: Int,
    val currentWeek: Int,
    val progressionScheme: String,
    val restDaysPerRotation: Int
)

/** Which operation a RETRY action should repeat. */
enum class RetryAction { SAVE }

data class BuilderSnackbar(
    val message: String,
    val withUndo: Boolean = false,
    val retry: RetryAction? = null
)

/** BLD-06: shared with the top bar, whose "Saving…" precedence must not drift from this constant. */
internal const val SavingLabel = "Saving…"

/** A block-synced slot asks before an RPE edit turns it into a custom prescription (#76). */
data class PendingRpeCustom(
    val dayId: Long,
    val slotId: Long,
    val opensInput: Boolean
)

data class ProgramBuilderUiState(
    val restDaysPerRotation: Int = -1,
    val activeInput: ActiveInputTarget? = null,
    val blockType: BlockType = BlockType.ACCUMULATION,
    val progressionScheme: String = "RPE-based",
    val originalIsActive: Boolean = false,
    val programName: String = "",
    val days: ImmutableList<WorkoutDayDraft> = persistentListOf(),
    val expandedDayId: Long? = null,
    val isLoading: Boolean = false,
    val isNewProgram: Boolean = false,
    val canSave: Boolean = false,
    val isDirty: Boolean = false,
    val originalProgramId: Long? = null,
    val draftProgramId: Long? = null,
    val lastSavedText: String = "",
    val currentWeek: Int = 1,
    val weekInBlock: Int = 1,
    val autoSyncTargets: Boolean = false,
    val muscleGroupTargetBaselines: Map<MuscleGroup, Int> = emptyMap(),
    val muscleGroupTargets: Map<MuscleGroup, Int> = emptyMap(),   // effective (baseline * vol-multiplier)
    val hiddenMuscleGroups: Set<MuscleGroup> = emptySet(),
    val showVolumeCockpit: Boolean = false,
    val expandedSlotUiKey: Long? = null
) {
    // A new program keeps its create-mode chrome after autosave has given it an id.
    val isEditMode: Boolean get() = !isNewProgram && originalProgramId != null
}

@Immutable
data class WorkoutDayDraft(
    val id: Long = generateTempId(),
    val name: String = "",
    val isRestDay: Boolean = false,
    val exercises: ImmutableList<ExerciseSlotDraft> = persistentListOf(),
    val uiKey: Long = id
)

data class ExerciseSlotDraft(
    val id: Long = generateTempId(),
    val uiKey: Long = id,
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
    val primaryMuscles: List<MuscleGroup> = emptyList(),
    /** Set only by a finished session; a save keeps it unless this slot's weight was edited. */
    val previousTargetWeight: Double? = null,
    /** The slot weight as loaded; the baseline that tells a weight edit from an untouched slot. */
    val loadedTargetWeight: Double? = null,
    /** The reps as loaded; a differing draft means the last session's carried-over reps no longer apply. */
    val loadedReps: String? = null
)

internal fun snapshotOf(s: ProgramBuilderUiState) = ProgramSnapshot(
    days = s.days, programName = s.programName, autoSyncTargets = s.autoSyncTargets,
    blockType = s.blockType, weekInBlock = s.weekInBlock, currentWeek = s.currentWeek,
    progressionScheme = s.progressionScheme, restDaysPerRotation = s.restDaysPerRotation
)

/** Saved under this name when the user has built something but never named it (R5:UX-004). */
internal const val UNTITLED_PROGRAM_NAME = "Untitled program"

internal fun hasContent(days: List<WorkoutDayDraft>): Boolean = days.any { it.exercises.isNotEmpty() }

internal fun evaluateCanSave(name: String, days: List<WorkoutDayDraft> = emptyList()): Boolean =
    name.isNotBlank() || hasContent(days)

internal fun parseStrategy(json: Json, raw: String?): ProgressionStrategy? =
    ProgressionStrategyParser.parseOrNull(raw, json)

/** Keeps the Sets column and the strategy in step: one top set under back-offs, the total they produced when they go. */
internal fun ExerciseSlotDraft.withSetsFromStrategy(
    json: Json,
    previousJson: String?
): ExerciseSlotDraft {
    val next = parseStrategy(json, progressionStrategyJson)
    val previous = parseStrategy(json, previousJson)
    val declaredSets = sets.toIntOrNull() ?: 1
    return when {
        ProgressionEngine.producesBackoffs(next) ->
            copy(sets = ProgressionEngine.topSetCount(next, declaredSets).toString())

        ProgressionEngine.producesBackoffs(previous) ->
            copy(sets = ProgressionEngine.generatedSetCount(previous, declaredSets).toString())

        else -> this
    }
}

internal fun syncCustomStrategyJson(json: Json, draft: ExerciseSlotDraft): String? {
    val currentJson = draft.progressionStrategyJson ?: return null
    val strategy =
        ProgressionStrategyParser.parseOrNull(currentJson, json) as? ProgressionStrategy.RpeAuto
            ?: return currentJson
    val syncedStrategy = strategy.copy(
        targetReps = draft.reps.toIntOrNull() ?: strategy.targetReps,
        targetRpe = draft.rpe.toFloatOrNull() ?: strategy.targetRpe
    )
    return json.encodeToString(ProgressionStrategy.serializer(), syncedStrategy)
}

internal fun generateProgressionJson(
    json: Json,
    draft: ExerciseSlotDraft,
    blockType: BlockType,
    weekInBlock: Int
): String? {
    if (draft.progressionPreset == ProgressionPreset.NONE) return null
    if (draft.progressionPreset == ProgressionPreset.CUSTOM) {
        return syncCustomStrategyJson(json, draft)
    }
    val reps = draft.reps.ifBlank { "8" }
    return when (draft.progressionPreset) {
        ProgressionPreset.HIT_STANDARD  -> createHitStandardJson(json, draft)
        ProgressionPreset.STRAIGHT_SETS -> createStraightSetsJson(json, draft)
        ProgressionPreset.BLOCK_DEFAULT -> createBlockDefaultJsonForWeek(
            json, reps, blockType, weekInBlock, draft.preferredIncrementKg
        )
        ProgressionPreset.DOUBLE_PROGRESSION -> {
            val current =
                parseStrategy(json, draft.progressionStrategyJson) as? ProgressionStrategy.DoubleProgression
            val minReps = draft.reps.toIntOrNull() ?: current?.minReps ?: 8
            createDoubleProgressionJson(
                json,
                minReps,
                maxOf(current?.maxReps ?: minReps + 4, minReps),
                draft.rpe.toFloatOrNull() ?: current?.targetRpe ?: 8.0f,
                current?.smallestIncrementKg ?: draft.preferredIncrementKg
            )
        }
        else -> null
    }
}

internal fun isSameTargetWeight(a: Double?, b: Double?): Boolean =
    if (a == null || b == null) {
        a == null && b == null
    } else {
        kotlin.math.abs(a - b) < 1e-9
    }

internal fun ExerciseSlotDraft.toExerciseSlot(
    json: Json,
    slotIndex: Int,
    blockType: BlockType,
    weekInBlock: Int
): ExerciseSlot {
    val jsonToSave = generateProgressionJson(json, this, blockType, weekInBlock)

    val strategyRpe: Float?
    val strategyReps: Int?
    if (!jsonToSave.isNullOrEmpty()) {
        val strategy = parseStrategy(json, jsonToSave)
        strategyRpe = when (strategy) {
            is ProgressionStrategy.RpeAuto -> strategy.targetRpe
            is ProgressionStrategy.DoubleProgression -> strategy.targetRpe
            null -> null
        }
        strategyReps = when (strategy) {
            is ProgressionStrategy.RpeAuto -> strategy.targetReps
            is ProgressionStrategy.DoubleProgression -> strategy.minReps
            null -> null
        }
    } else {
        strategyRpe = null
        strategyReps = null
    }

    val slotIdToSave = if (id < 0) 0L else id
    val savedWeight = weight.toDoubleOrNull()
    val weightUnchanged = isSameTargetWeight(savedWeight, loadedTargetWeight)

    return ExerciseSlot(
        id = slotIdToSave,
        workoutDayId = 0,
        exerciseId = exerciseId,
        orderIndex = slotIndex,
        targetSets = sets.toIntOrNull() ?: 3,
        targetReps = reps.toIntOrNull() ?: strategyReps ?: 8,
        targetRpe = if (progressionPreset == ProgressionPreset.BLOCK_DEFAULT) {
            strategyRpe ?: blockType.weekConfig(weekInBlock).baseRpe
        } else {
            rpe.toFloatOrNull() ?: strategyRpe ?: 8.0f
        },
        targetWeight = savedWeight,
        notes = notes?.takeIf { it.isNotBlank() },
        progressionStrategyJson = jsonToSave,
        progressionPreset = progressionPreset.name,
        // Only an edit of this slot's own weight clears the marker; any other save keeps it.
        previousTargetWeight = previousTargetWeight.takeIf { weightUnchanged }
    )
}

internal fun buildDayDrafts(
    daysWithSlots: List<ProgramDao.WorkoutDayWithSlots>,
    exerciseMap: Map<Long, Exercise>,
    blockType: BlockType,
    weekInBlock: Int
): ImmutableList<WorkoutDayDraft> = daysWithSlots.map { item ->
    val exerciseDrafts = item.slots.sortedBy { it.orderIndex }.map { slot ->
        val exercise = exerciseMap[slot.exerciseId]
        val preset = ProgressionPreset.fromStored(slot.progressionPreset)
        // The stored row is already the builder's own output; re-deriving the sets here rewrote
        // legacy counts on every open (R4:UX-013b).
        ExerciseSlotDraft(
            id = slot.id,
            exerciseId = slot.exerciseId,
            exerciseName = exercise?.name ?: "Unknown",
            brand = exercise?.brand,
            equipment = exercise?.equipment?.name,
            sets = slot.targetSets.toString(),
            reps = slot.targetReps.toString(),
            weight = slot.targetWeight?.let { formatWeightInput(it) } ?: "",
            rpe = if (preset == ProgressionPreset.BLOCK_DEFAULT) {
                "%.1f".format(Locale.US, blockType.weekConfig(weekInBlock).baseRpe)
            } else {
                slot.targetRpe?.toString() ?: "%.1f".format(
                    Locale.US, blockType.weekConfig(weekInBlock).baseRpe
                )
            },
            progressionStrategyJson = slot.progressionStrategyJson,
            progressionPreset = preset,
            notes = slot.notes,
            preferredIncrementKg = exercise?.preferredIncrementKg ?: 2.5f,
            primaryMuscles = exercise?.primaryMuscles ?: emptyList(),
            previousTargetWeight = slot.previousTargetWeight,
            loadedTargetWeight = slot.targetWeight,
            loadedReps = slot.targetReps.toString()
        )
    }
    WorkoutDayDraft(
        id = item.day.id,
        name = item.day.name,
        isRestDay = item.day.isRestDay,
        exercises = exerciseDrafts.toImmutableList()
    )
}.toImmutableList()

internal fun ProgramBuilderUiState.toProgramVolumeInputs(): ProgramVolumeInputs =
    ProgramVolumeInputs(
        days = days.mapIndexed { i, d -> DayInput(d.id, d.name, i, isRestDay = d.isRestDay) },
        slots = days.flatMap { d -> d.exercises.map { s -> SlotInput(
            slotId = s.id, exerciseId = s.exerciseId, exerciseName = s.exerciseName,
            primaryMuscles = s.primaryMuscles,
            strategyJson = s.progressionStrategyJson, rpe = s.rpe,
            declaredSets = s.sets.toIntOrNull() ?: 0, dayId = d.id,
            followsWeekConfig = s.progressionPreset == ProgressionPreset.BLOCK_DEFAULT,
            slotUiKey = s.uiKey
        ) } },
        restDaysPerRotation = restDaysPerRotation,
        blockType = blockType, weekInBlock = weekInBlock,
        hiddenMuscles = hiddenMuscleGroups
    )
