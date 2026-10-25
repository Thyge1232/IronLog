package com.example.mymenuapp.ui.screens.training.volume

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class VolumeStatusLabelTest {
    @Test fun `lig med target er On target`() =
        assertEquals("On target", volumeDeltaLabel(16, 16))

    @Test fun `over target navngiver overskuddet`() =
        assertEquals("+3 above target", volumeDeltaLabel(19, 16))

    @Test fun `under target baerer saet-forskellen`() =
        assertEquals("−4 sets", volumeDeltaLabel(12, 16))

    @Test fun `On target siges kun ved nul forskel`() {
        for (t in 2..36) for (p in 0..60) {
            if (p != t) assertFalse(volumeDeltaLabel(p, t) == "On target")
        }
    }

    @Test fun `minus er altid U+2212, aldrig bindestreg`() {
        for (t in 2..36) for (p in 0..60) {
            assertFalse(volumeDeltaLabel(p, t).contains('-'))
        }
    }
}
