package com.example.mymenuapp.ui.screens.training.volume

import com.example.mymenuapp.domain.volume.VolumeRowStatus
import com.example.mymenuapp.domain.volume.VolumeTolerance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VolumeStatusLabelTest {
    @Test fun `IN_BAND på target er On target`() =
        assertEquals("On target", volumeStatusLabel(VolumeRowStatus.IN_BAND, 16, 16))

    @Test fun `IN_BAND under target bærer sæt-difference`() =
        assertEquals("OK −4", volumeStatusLabel(VolumeRowStatus.IN_BAND, 12, 16))

    @Test fun `IN_BAND over target bærer sæt-difference`() =
        assertEquals("OK +3", volumeStatusLabel(VolumeRowStatus.IN_BAND, 19, 16))

    @Test fun `OVER viser overskud i sæt`() =
        assertEquals("Over +9", volumeStatusLabel(VolumeRowStatus.OVER, 25, 16))

    @Test fun `UNDER viser Behind med underskud`() =
        assertEquals("Behind −8", volumeStatusLabel(VolumeRowStatus.UNDER, 8, 16))

    @Test fun `negationsegenskab - OK findes kun i bandet`() {
        for (t in 2..36) for (p in 0..60) {
            val s = VolumeTolerance.statusFor(p, t)
            val l = volumeStatusLabel(s, p, t)
            assertTrue(s == VolumeRowStatus.IN_BAND || !l.startsWith("OK"))
        }
    }

    @Test fun `minus er altid U+2212, aldrig bindestreg`() {
        for (t in 2..36) for (p in 0..60) {
            assertFalse(volumeStatusLabel(VolumeTolerance.statusFor(p, t), p, t).contains('-'))
        }
    }
}
