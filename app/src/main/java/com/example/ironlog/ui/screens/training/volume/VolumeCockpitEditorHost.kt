package com.example.ironlog.ui.screens.training.volume

import androidx.compose.runtime.Immutable
import com.example.ironlog.data.models.MuscleGroup
import com.example.ironlog.domain.BlockType
import com.example.ironlog.ui.screens.training.program.create.BuilderSnackbar
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow

// Optional builder-bound capabilities; without an implementation chips are disabled and supplier rows have no deep link.
interface VolumeCockpitEditorHost {

    fun finishSupplierEditSession() {}

    fun setRestDaysPerRotation(days: Int)
    fun requestFocusDay(dayId: Long, slotId: Long)
    fun updateSlotSets(dayId: Long, slotId: Long, newSets: Int) {}

    // The cockpit can inspect another block/week than the active one; set counts are read in that week.
    fun updateSlotSets(dayId: Long, slotId: Long, newSets: Int, blockType: BlockType, weekInBlock: Int) =
        updateSlotSets(dayId, slotId, newSets)

    fun currentBaselines(): Map<MuscleGroup, Int> = emptyMap()
    fun hiddenMuscles(): Set<MuscleGroup> = emptySet()
    fun activeBlock(): BlockType? = null
    fun saveMuscleTargets(targets: Map<MuscleGroup, Int>) {}
    fun toggleMuscleVisibility(muscle: MuscleGroup) {}
    fun setHiddenMuscleGroups(hidden: Set<MuscleGroup>) {
        val current = hiddenMuscles()
        (current - hidden).forEach { toggleMuscleVisibility(it) }
        (hidden - current).forEach { toggleMuscleVisibility(it) }
    }

    // Write surface for (blockType, weekInBlock) via the CyclePlan index; CycleStrip is pure inspection.
    fun setProgramWeekIndex(cycleIndex: Int) {}

    // How many of the selected day's exercises a block/week switch affects; null without builder days.
    fun blockSyncSummary(): BlockSyncSummary? = null

    // Hoisted undo and snackbar wiring; imports BuilderSnackbar from program.create and should move to a shared package later.
    val canUndo: StateFlow<Boolean> get() = MutableStateFlow(false)
    val snackbarEvent: Flow<BuilderSnackbar> get() = emptyFlow()
    fun undo() {}

    // Retry on a failed save; without an implementation Retry is a no-op.
    fun onSave() {}
}

// Number of exercises on today's program that follow the block; omitted when the caller has no days.
@Immutable
data class BlockSyncSummary(
    val syncedCount: Int,
    val totalCount: Int,
    val dayName: String,
    val syncedExerciseNames: List<String> = emptyList()
)
