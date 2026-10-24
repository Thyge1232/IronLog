package com.example.mymenuapp.ui.screens.training.program.create

import androidx.compose.runtime.Immutable
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.ProgressionPreset

enum class SlotField { WEIGHT, SETS, REPS, RPE }

@Immutable
data class ActiveInputTarget(
    val dayId: Long,
    val slotId: Long,
    val field: SlotField,
    val isFirstKeystroke: Boolean = true
)

/** Action callbacks for [ProgramBuilderContent]; defaults are no-ops for testing. */
class ProgramBuilderActions(
    val onBack: () -> Unit = {},
    val onUndo: () -> Unit = {},
    val onSaveProgramFinal: () -> Unit = {},
    val onProgramNameChange: (String) -> Unit = {},
    val onNameEditEnd: () -> Unit = {},
    val onPeriodizationEditClick: () -> Unit = {},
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
    val onAddDay: () -> Unit = {},
    val onPeriodizationDismiss: () -> Unit = {},
    val onUpdatePeriodization: (BlockType, String, Int) -> Unit = { _, _, _ -> },
    val onAdvancePeriodization: () -> Unit = {},
    val onNumpadInput: (String) -> Unit = {},
    val onNumpadBackspace: () -> Unit = {},
    val onNumpadContextAdd: (ActiveInputTarget) -> Unit = {},
    val onNumpadContextSub: (ActiveInputTarget) -> Unit = {},
    val onNumpadNext: () -> Unit = {},
    val onNumpadDone: () -> Unit = {}
)
