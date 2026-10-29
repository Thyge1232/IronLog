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

    @Test
    fun `the target badge names the delta as planned against target`() {
        assertEquals("On target", kpiTargetDeltaLabel(0))
        assertEquals("vs target +1", kpiTargetDeltaLabel(1))
        assertEquals("vs target −4", kpiTargetDeltaLabel(-4))
    }

    @Test
    fun `the week line uses the week-to-week delta`() {
        assertEquals("same as week 1", weekOneDeltaLabel(0))
        assertEquals("+5 sets vs week 1", weekOneDeltaLabel(5))
        assertEquals("−3 sets vs week 1", weekOneDeltaLabel(-3))
    }
}
