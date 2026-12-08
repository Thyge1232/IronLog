package com.example.mymenuapp.ui.screens.training.volume

import androidx.compose.runtime.Immutable
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.ui.screens.training.program.create.BuilderSnackbar
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow

/** Builder-bundne evner — VALGFRI. Uden implementering: chips disabled,
 *  leverandørrækker uden dybde-link (og klik er no-op, ikke pop). */
interface VolumeCockpitEditorHost {

    fun finishSupplierEditSession() {}

    fun setRestDaysPerRotation(days: Int)
    fun requestFocusDay(dayId: Long, slotId: Long)
    fun updateSlotSets(dayId: Long, slotId: Long, newSets: Int) {}

    /** Cockpittet kan inspicere en anden blok/uge end den aktive; sæt-tallene læses i den uge. */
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

    /** FUS-5: skriveret for (blockType, weekInBlock) via CyclePlan-indeks; CycleStrip er ren inspektion. */
    fun setProgramWeekIndex(cycleIndex: Int) {}

    /** Hvor mange af den valgte dags øvelser en blok/uge-skift rammer; null uden builder-dage. */
    fun blockSyncSummary(): BlockSyncSummary? = null

    // #1: Hoisted undo og snackbar-forbindelse til cockpittet
    // [ARCHITECTURE RISK: LOW] Importerer BuilderSnackbar fra program.create for at undgå
    // at skulle opdatere ProgramBuilderViewModel.kt. Bør refaktoreres til en fælles pakke senere.
    val canUndo: StateFlow<Boolean> get() = MutableStateFlow(false)
    val snackbarEvent: Flow<BuilderSnackbar> get() = emptyFlow()
    fun undo() {}

    /** Retry på en mislykket gemning; uden implementering er Retry en no-op. */
    fun onSave() {}
}

/** Antal øvelser på dagens program, der følger blokken; udelades når kalderen ikke har dagene. */
@Immutable
data class BlockSyncSummary(
    val syncedCount: Int,
    val totalCount: Int,
    val dayName: String,
    val syncedExerciseNames: List<String> = emptyList()
)
