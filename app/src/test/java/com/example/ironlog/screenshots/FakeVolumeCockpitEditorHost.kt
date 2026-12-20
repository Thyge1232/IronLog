package com.example.ironlog.screenshots

import com.example.ironlog.ui.screens.training.volume.VolumeCockpitEditorHost

// Production always uses an editor host; without it goldens do not show chips or editable rows.
internal class FakeVolumeCockpitEditorHost : VolumeCockpitEditorHost {
    override fun setRestDaysPerRotation(days: Int) {}
    override fun requestFocusDay(dayId: Long, slotId: Long) {}
}
