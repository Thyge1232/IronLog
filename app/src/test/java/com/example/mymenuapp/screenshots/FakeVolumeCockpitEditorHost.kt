package com.example.mymenuapp.screenshots

import com.example.mymenuapp.ui.screens.training.volume.VolumeCockpitEditorHost

/** Produktion bruger altid en editor-host; goldens uden den viser ikke chips og redigér-rækker. */
internal class FakeVolumeCockpitEditorHost : VolumeCockpitEditorHost {
    override fun setRestDaysPerRotation(days: Int) {}
    override fun requestFocusDay(dayId: Long, slotId: Long) {}
}
