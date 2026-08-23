package com.example.mymenuapp.ui.screens.training.volume

/** Builder-bundne evner — VALGFRI. Uden implementering: chips disabled,
 *  leverandørrækker uden dybde-link (og klik er no-op, ikke pop). */
interface VolumeCockpitEditorHost {
    fun setRestDaysPerRotation(days: Int)
    fun requestFocusDay(dayId: Long, slotId: Long)
    fun openTargetEditor() {}
    fun updateSlotSets(dayId: Long, slotId: Long, newSets: Int) {}

}