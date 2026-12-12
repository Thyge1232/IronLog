package com.example.mymenuapp.ui.screens.training.program.create

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

// ─── UNDO — full-state snapshot stack, push on commit, never per keystroke ───
internal class ProgramBuilderUndo(
    private val uiState: MutableStateFlow<ProgramBuilderUiState>,
) {
    private val undoStack = ArrayDeque<ProgramSnapshot>()
    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()

    private var nameEditOpen = false
    private var lastRestDaysPushTime = 0L

    fun pushUndo() {
        val snap = snapshotOf(uiState.value)
        if (undoStack.lastOrNull() == snap) return
        undoStack.addLast(snap)
        while (undoStack.size > UNDO_LIMIT) undoStack.removeFirst()
        _canUndo.value = true
    }

    /** Drops the top snapshot if the edit left state unchanged. */
    fun finalizeUndo() {
        if (undoStack.isNotEmpty() && undoStack.last() == snapshotOf(uiState.value)) {
            undoStack.removeLast()
        }
        _canUndo.value = undoStack.isNotEmpty()
    }

    fun pushUndoForNameEditIfNeeded() {
        if (!nameEditOpen) {
            pushUndo()
            nameEditOpen = true
        }
    }

    fun onNameEditEnd() {
        if (nameEditOpen) {
            nameEditOpen = false
            finalizeUndo()
        }
    }

    /** Coalesces a held stepper into one undo entry within a 1.5s window. */
    fun pushUndoForRestDaysStep(nowMs: Long) {
        if (nowMs - lastRestDaysPushTime > 1_500L) {
            pushUndo()
            lastRestDaysPushTime = nowMs
        }
    }

    fun undo(onApplied: () -> Unit) {
        val snap = undoStack.removeLastOrNull() ?: return
        _canUndo.value = undoStack.isNotEmpty()
        nameEditOpen = false
        lastRestDaysPushTime = 0L
        uiState.update {
            it.copy(
                days = snap.days,
                programName = snap.programName,
                autoSyncTargets = snap.autoSyncTargets,
                blockType = snap.blockType,
                weekInBlock = snap.weekInBlock,
                currentWeek = snap.currentWeek,
                progressionScheme = snap.progressionScheme,
                restDaysPerRotation = snap.restDaysPerRotation,
                activeInput = null,
                isDirty = true,
                canSave = evaluateCanSave(snap.programName, snap.days)
            )
        }
        onApplied()
    }

    fun clear() {
        undoStack.clear()
        _canUndo.value = false
        nameEditOpen = false
        lastRestDaysPushTime = 0L
    }

    /** Snapshots taken before a save carry temp ids; main thread only (ArrayDeque is not thread-safe). */
    fun remapSnapshots(dayIdMap: Map<Long, Long>, slotIdMap: Map<Long, Long>) {
        for (index in undoStack.indices) {
            val snapshot = undoStack[index]
            undoStack[index] = snapshot.copy(days = remapDays(snapshot.days, dayIdMap, slotIdMap))
        }
    }
}
