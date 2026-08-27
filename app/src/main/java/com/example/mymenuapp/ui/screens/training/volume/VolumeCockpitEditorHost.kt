package com.example.mymenuapp.ui.screens.training.volume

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

    fun currentBaselines(): Map<MuscleGroup, Int> = emptyMap()
    fun hiddenMuscles(): Set<MuscleGroup> = emptySet()
    fun activeBlock(): BlockType? = null
    fun volumeMultiplier(): Float? = null
    fun saveMuscleTargets(targets: Map<MuscleGroup, Int>) {}
    fun toggleMuscleVisibility(muscle: MuscleGroup) {}

    /**
     * FUS-5 (fase 1-accept: blok/uge redigerbart fra cockpittet): sæt programmets
     * (blockType, weekInBlock) ud fra en CyclePlan-indeks. Default no-op — INSPECT-
     * fladen er ren læsning. CycleStrip forbliver inspektion (skema-rum); dette er
     * skriveretten, adskilt fra læsningen.
     */
    fun setProgramWeekIndex(cycleIndex: Int) {}

    // #1: Hoisted undo og snackbar-forbindelse til cockpittet
    // [ARCHITECTURE RISK: LOW] Importerer BuilderSnackbar fra program.create for at undgå
    // at skulle opdatere ProgramBuilderViewModel.kt. Bør refaktoreres til en fælles pakke senere.
    val canUndo: StateFlow<Boolean> get() = MutableStateFlow(false)
    val snackbarEvent: Flow<BuilderSnackbar> get() = emptyFlow()
    fun undo() {}
}