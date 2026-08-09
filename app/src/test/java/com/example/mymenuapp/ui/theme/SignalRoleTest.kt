package com.example.mymenuapp.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The palette names colours by how they look, so nothing in it could ever assert what a number
 * means. `KgDeltaChip(positive = delta > 0.0)` collapsed three states into two, and when the chip
 * was refactored the losing branch disappeared with no test to notice — a loss and a dead heat had
 * always rendered identically anyway.
 *
 * These pin the meaning. The colours themselves are a rendering concern and are not asserted here.
 */
class SignalRoleTest {

    @Test
    fun `a gain is success and a loss is danger when higher is better`() {
        assertEquals(SignalRole.SUCCESS, signalRoleForDelta(2.5))
        assertEquals(SignalRole.DANGER, signalRoleForDelta(-2.5))
    }

    @Test
    fun `matching a previous best is neutral, not success`() {
        // Equalling a best is not beating it. Zero used to fall on the wrong side of a boolean
        // and read as a win.
        assertEquals(SignalRole.NEUTRAL, signalRoleForDelta(0.0))
        assertEquals(SignalRole.NEUTRAL, signalRoleForDelta(-0.0))
    }

    @Test
    fun `the direction flips for measures where less is better`() {
        // More kilos on the bar is progress; a larger form gap is fatigue. Both are deltas, and
        // only the call site knows which kind it is holding.
        assertEquals(SignalRole.DANGER, signalRoleForDelta(2.5, higherIsBetter = false))
        assertEquals(SignalRole.SUCCESS, signalRoleForDelta(-2.5, higherIsBetter = false))
        assertEquals(SignalRole.NEUTRAL, signalRoleForDelta(0.0, higherIsBetter = false))
    }

    @Test
    fun `every role is distinct so none can silently stand in for another`() {
        assertEquals(4, SignalRole.entries.size)
        assertEquals(SignalRole.entries.size, SignalRole.entries.toSet().size)
    }
}
