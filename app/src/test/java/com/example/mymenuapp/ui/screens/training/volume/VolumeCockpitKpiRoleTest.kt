package com.example.mymenuapp.ui.screens.training.volume

import com.example.mymenuapp.ui.theme.SignalRole
import org.junit.Assert.assertEquals
import org.junit.Test

class VolumeCockpitKpiRoleTest {

    @Test
    fun `exact target match is success`() {
        assertEquals(SignalRole.SUCCESS, kpiDiffRole(0))
    }

    @Test
    fun `a one-set deviation is neutral`() {
        assertEquals(SignalRole.NEUTRAL, kpiDiffRole(1))
        assertEquals(SignalRole.NEUTRAL, kpiDiffRole(-1))
    }

    @Test
    fun `larger deviations are neutral`() {
        assertEquals(SignalRole.NEUTRAL, kpiDiffRole(8))
        assertEquals(SignalRole.NEUTRAL, kpiDiffRole(-8))
    }
}
