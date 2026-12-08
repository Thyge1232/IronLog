package com.example.mymenuapp.ui.screens.training.program.create

import com.example.mymenuapp.domain.ProgressionEngine
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.ui.components.formatWeightInput
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

/** The slice of [ProgramBuilderViewModel] the extracted helpers call back into. */
internal interface ProgramBuilderEditHost {
    fun pushUndo()
    fun finalizeUndo()
    fun triggerAutoSave()
    fun notify(message: String, withUndo: Boolean = false)
    fun updateExerciseSlot(
        dayId: Long,
        slotId: Long,
        autoSave: Boolean = true,
        update: (ExerciseSlotDraft) -> ExerciseSlotDraft
    )
}

private val DECIMAL_INPUT_REGEX = Regex("^\\d*\\.?\\d*$")

// ─── CELL TAP / NUMPAD ──────────────────────────────────────────────────
internal class ProgramBuilderNumpad(
    private val uiState: MutableStateFlow<ProgramBuilderUiState>,
    private val pendingRpeCustom: MutableStateFlow<PendingRpeCustom?>,
    private val invalidInputEvent: MutableSharedFlow<Unit>,
    private val scope: CoroutineScope,
    private val json: Json,
    private val host: ProgramBuilderEditHost,
) {
    private var bufferedRpeStep = 0

    fun onCellTapped(dayId: Long, slotId: Long, field: SlotField) {
        host.finalizeUndo()
        if (field == SlotField.RPE && isBlockSynced(dayId, slotId)) {
            bufferedRpeStep = 0
            pendingRpeCustom.value = PendingRpeCustom(dayId, slotId, opensInput = true)
            uiState.update { it.copy(activeInput = null) }
            return
        }
        host.pushUndo()
        uiState.update { it.copy(activeInput = ActiveInputTarget(dayId, slotId, field)) }
    }

    private fun isBlockSynced(dayId: Long, slotId: Long): Boolean {
        val preset = uiState.value.days.firstOrNull { it.id == dayId }
            ?.exercises?.firstOrNull { it.id == slotId }?.progressionPreset ?: return false
        return preset == ProgressionPreset.BLOCK_DEFAULT   // HIT is a fixed scheme, not block-synced (#93.3)
    }

    /** Same test as the card: a back-off strategy owns the Sets cell, so it is not editable. */
    private fun isSetsLocked(slot: ExerciseSlotDraft): Boolean =
        ProgressionEngine.producesBackoffs(parseStrategy(json, slot.progressionStrategyJson))

    /** Custom RPE detaches the slot from the block, so it is a confirmed choice (#76). */
    fun confirmRpeCustom() {
        val pending = pendingRpeCustom.value ?: return
        pendingRpeCustom.value = null
        host.pushUndo()
        host.updateExerciseSlot(pending.dayId, pending.slotId) {
            it.copy(progressionPreset = ProgressionPreset.CUSTOM)
        }
        if (pending.opensInput) {
            uiState.update {
                it.copy(activeInput = ActiveInputTarget(pending.dayId, pending.slotId, SlotField.RPE))
            }
            return
        }
        val step = bufferedRpeStep
        bufferedRpeStep = 0
        if (step != 0) applyStep(ActiveInputTarget(pending.dayId, pending.slotId, SlotField.RPE), step)
    }

    fun cancelRpeCustom() {
        val pending = pendingRpeCustom.value
        pendingRpeCustom.value = null
        bufferedRpeStep = 0
        if (pending?.opensInput == true) uiState.update { it.copy(activeInput = null) }
        host.finalizeUndo()
    }

    fun onNumpadInput(value: String) {
        val target = uiState.value.activeInput ?: return
        if (target.field == SlotField.RPE && isBlockSynced(target.dayId, target.slotId)) {
            pendingRpeCustom.value = PendingRpeCustom(target.dayId, target.slotId, opensInput = false)
            return
        }

        val slot = uiState.value.days.firstOrNull { it.id == target.dayId }
            ?.exercises?.firstOrNull { it.id == target.slotId } ?: return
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
                DECIMAL_INPUT_REGEX.matches(candidate) && candidate != "."
            SlotField.RPE ->
                DECIMAL_INPUT_REGEX.matches(candidate) && candidate != "." &&
                    (candidate.toFloatOrNull() ?: 0f) in 0f..10f
        }
        if (!isValid) {
            scope.launch { invalidInputEvent.emit(Unit) }
            return
        }

        host.updateExerciseSlot(target.dayId, target.slotId, autoSave = false) { currentSlot ->
            when (target.field) {
                SlotField.WEIGHT -> currentSlot.copy(weight = candidate)
                SlotField.SETS   -> currentSlot.copy(sets = candidate)
                SlotField.REPS   -> currentSlot.copy(reps = candidate)
                SlotField.RPE    -> currentSlot.copy(rpe = candidate)
            }
        }

        if (target.isFirstKeystroke) {
            uiState.update { it.copy(activeInput = it.activeInput?.copy(isFirstKeystroke = false)) }
        }
    }

    fun onNumpadBackspace() {
        val target = uiState.value.activeInput ?: return
        if (target.field == SlotField.RPE && isBlockSynced(target.dayId, target.slotId)) {
            pendingRpeCustom.value = PendingRpeCustom(target.dayId, target.slotId, opensInput = false)
            return
        }
        host.updateExerciseSlot(target.dayId, target.slotId, autoSave = false) { slot ->
            when (target.field) {
                SlotField.WEIGHT -> slot.copy(weight = slot.weight.dropLast(1))
                SlotField.SETS   -> slot.copy(sets = slot.sets.dropLast(1))
                SlotField.REPS   -> slot.copy(reps = slot.reps.dropLast(1))
                SlotField.RPE    -> slot.copy(rpe = slot.rpe.dropLast(1))
            }
        }
        // A deleted digit is an edit: the next key must continue the number, not replace it.
        if (target.isFirstKeystroke) {
            uiState.update { it.copy(activeInput = it.activeInput?.copy(isFirstKeystroke = false)) }
        }
    }

    fun onNumpadDone() {
        commitActiveInput()
        // Typing runs with autoSave off, so the session end is what lands the value on disk.
        host.triggerAutoSave()
    }

    /** Closes the numpad with a real number in every numeric field, so screen and save agree. */
    fun commitActiveInput() {
        val target = uiState.value.activeInput ?: return
        normalizeSlot(target.dayId, target.slotId)
        host.finalizeUndo()
        uiState.update { it.copy(activeInput = null) }
    }

    /** An emptied field must not reach the save; it lands on the same number a new slot starts with. */
    private fun normalizeSlot(dayId: Long, slotId: Long) {
        val slot = uiState.value.days.firstOrNull { it.id == dayId }
            ?.exercises?.firstOrNull { it.id == slotId } ?: return
        if (slot.withNormalizedNumbers() == slot) return
        host.updateExerciseSlot(dayId, slotId, autoSave = false) { it.withNormalizedNumbers() }
    }

    fun onNumpadNext() {
        val current = uiState.value.activeInput ?: return
        // The field being left follows the numpad when it moves on to the next exercise.
        normalizeSlot(current.dayId, current.slotId)
        host.pushUndo()
        val order = listOf(SlotField.SETS, SlotField.REPS, SlotField.WEIGHT, SlotField.RPE)
        val nextIndex = order.indexOf(current.field) + 1
        // The block owns the RPE; a Next must not detach the slot (R7:UX-006).
        val skipsLockedRpe = nextIndex in order.indices &&
            order[nextIndex] == SlotField.RPE &&
            isBlockSynced(current.dayId, current.slotId)
        if (nextIndex in order.indices && !skipsLockedRpe) {
            val next = order[nextIndex]
            uiState.update { it.copy(activeInput = current.copy(field = next, isFirstKeystroke = true)) }
            return
        }
        val exercises = uiState.value.days.firstOrNull { it.id == current.dayId }?.exercises.orEmpty()
        val currentIndex = exercises.indexOfFirst { it.id == current.slotId }
        val nextSlot = if (currentIndex == -1) null else exercises.getOrNull(currentIndex + 1)
        if (nextSlot == null) {
            onNumpadDone()
            return
        }
        val first = if (isSetsLocked(nextSlot)) SlotField.REPS else SlotField.SETS
        uiState.update {
            it.copy(activeInput = ActiveInputTarget(current.dayId, nextSlot.id, first, isFirstKeystroke = true))
        }
    }

    fun onNumpadContextAdd(target: ActiveInputTarget) { applyStep(target, +1) }
    fun onNumpadContextSub(target: ActiveInputTarget) { applyStep(target, -1) }

    fun onSwipeStep(dayId: Long, slotId: Long, field: SlotField, multiplier: Int) {
        val exists = uiState.value.days.any { day ->
            day.id == dayId && day.exercises.any { it.id == slotId }
        }
        if (!exists) return
        host.pushUndo()
        applyStep(ActiveInputTarget(dayId, slotId, field), multiplier)
    }

    private fun applyStep(target: ActiveInputTarget, multiplier: Int) {
        if (target.field == SlotField.RPE && isBlockSynced(target.dayId, target.slotId)) {
            bufferedRpeStep = multiplier
            pendingRpeCustom.value = PendingRpeCustom(target.dayId, target.slotId, opensInput = false)
            return
        }
        host.updateExerciseSlot(target.dayId, target.slotId) { slot ->
            val weightStep = uiState.value.days.firstOrNull { it.id == target.dayId }
                ?.exercises?.firstOrNull { it.id == target.slotId }?.preferredIncrementKg ?: 2.5f
            val step = when (target.field) {
                SlotField.WEIGHT -> weightStep
                SlotField.SETS   -> 1f
                SlotField.REPS   -> 1f
                SlotField.RPE    -> 0.5f
            } * multiplier

            when (target.field) {
                SlotField.SETS -> {
                    val current = slot.sets.toFloatOrNull() ?: 0f
                    slot.copy(sets = (current + step).toInt().coerceAtLeast(1).toString())
                }
                SlotField.REPS -> {
                    val current = slot.reps.toFloatOrNull() ?: 0f
                    slot.copy(reps = (current + step).toInt().coerceAtLeast(1).toString())
                }
                SlotField.WEIGHT -> {
                    val current = slot.weight.toFloatOrNull() ?: 0f
                    val newWeight = (current + step).coerceAtLeast(0f)
                    val rounded = (newWeight * 100).roundToInt() / 100f
                    slot.copy(weight = formatWeightInput(rounded.toDouble()))
                }
                SlotField.RPE -> {
                    val current = slot.rpe.toFloatOrNull() ?: 8.0f
                    val newRpe = (current + step).coerceIn(0f, 10f)
                    slot.copy(rpe = "%.1f".format(Locale.US, newRpe))
                }
            }
        }
    }
}

/** An emptied field saves as 3 sets while the cockpit reads 0; it lands on the slot defaults instead
 *  ([ExerciseSlotDraft] in ProgramBuilderModel.kt). RPE 0 in particular is below the hard-set
 *  threshold, so the cockpit would count the set as zero hard sets. */
internal fun ExerciseSlotDraft.withNormalizedNumbers(): ExerciseSlotDraft = copy(
    sets = sets.ifBlank { "1" },
    reps = reps.ifBlank { "8" },
    rpe = rpe.ifBlank { "9.0" }
)
