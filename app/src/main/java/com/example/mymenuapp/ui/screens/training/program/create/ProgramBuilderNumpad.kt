package com.example.mymenuapp.ui.screens.training.program.create

import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.ui.components.formatWeightInput
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** The slice of [ProgramBuilderViewModel] the extracted helpers call back into. */
internal interface ProgramBuilderEditHost {
    fun pushUndo()
    fun finalizeUndo()
    fun triggerAutoSave()
    fun updateExerciseSlot(
        dayId: Long,
        slotId: Long,
        autoSave: Boolean = true,
        update: (ExerciseSlotDraft) -> ExerciseSlotDraft
    )
}

// ─── CELL TAP / NUMPAD ──────────────────────────────────────────────────
internal class ProgramBuilderNumpad(
    private val uiState: MutableStateFlow<ProgramBuilderUiState>,
    private val pendingRpeCustom: MutableStateFlow<PendingRpeCustom?>,
    private val invalidInputEvent: MutableSharedFlow<Unit>,
    private val scope: CoroutineScope,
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
        return preset == ProgressionPreset.BLOCK_DEFAULT || preset == ProgressionPreset.HIT_STANDARD
    }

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

        host.updateExerciseSlot(target.dayId, target.slotId, autoSave = false) { slot ->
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
                when (target.field) {
                    SlotField.WEIGHT -> slot.copy(weight = candidate)
                    SlotField.SETS   -> slot.copy(sets = candidate)
                    SlotField.REPS   -> slot.copy(reps = candidate)
                    SlotField.RPE    -> slot.copy(rpe = candidate)
                }
            } else {
                scope.launch { invalidInputEvent.emit(Unit) }
                slot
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
        host.updateExerciseSlot(target.dayId, target.slotId) { slot ->
            when (target.field) {
                SlotField.WEIGHT -> slot.copy(weight = slot.weight.dropLast(1))
                SlotField.SETS   -> slot.copy(sets = slot.sets.dropLast(1))
                SlotField.REPS   -> slot.copy(reps = slot.reps.dropLast(1))
                SlotField.RPE    -> slot.copy(rpe = slot.rpe.dropLast(1))
            }
        }
    }

    fun onNumpadDone() {
        host.finalizeUndo()
        uiState.update { it.copy(activeInput = null) }
        // Typing runs with autoSave off, so the session end is what lands the value on disk.
        host.triggerAutoSave()
    }

    fun onNumpadNext() {
        val current = uiState.value.activeInput ?: return
        host.pushUndo()
        val fields = listOf(SlotField.SETS, SlotField.WEIGHT, SlotField.REPS, SlotField.RPE)
        if (current.field == SlotField.RPE) {
            val day = uiState.value.days.firstOrNull { it.id == current.dayId }
            val exercises = day?.exercises.orEmpty()
            val currentIndex = exercises.indexOfFirst { it.id == current.slotId }
            if (currentIndex != -1 && currentIndex + 1 < exercises.size) {
                val nextSlot = exercises[currentIndex + 1]
                uiState.update {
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
                uiState.update {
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
