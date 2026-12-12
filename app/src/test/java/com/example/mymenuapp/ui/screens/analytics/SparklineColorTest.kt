package com.example.mymenuapp.ui.screens.analytics

import com.example.mymenuapp.ui.theme.SignalRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Sync tests for E1rmSparkline & deltaSignalRole per Ejer #145.5. */
class SparklineColorTest {

    @Test
    fun `positive rounded endpoint delta signals tertiary success even inside old noise band`() {
        assertTrue(sparklineIsGain(listOf(121f, 122f, 124f, 125f)))
        assertEquals(SignalRole.SUCCESS, deltaSignalRole(3f, isFlat = true))
        assertTrue(sparklineIsGain(listOf(1.50f, 1.51f), isRelativeStrength = true))
        assertEquals(SignalRole.SUCCESS, deltaSignalRole(0.01f, isFlat = true, isRelativeStrength = true))
    }

    @Test
    fun `zero or sub-rounding delta stays neutral gray`() {
        assertFalse(sparklineIsGain(listOf(100f, 100.4f)))
        assertEquals(SignalRole.NEUTRAL, deltaSignalRole(0.4f, isFlat = true))
        assertFalse(sparklineIsGain(listOf(1.500f, 1.504f), isRelativeStrength = true))
        assertEquals(SignalRole.NEUTRAL, deltaSignalRole(0.004f, isFlat = true, isRelativeStrength = true))
    }

    @Test
    fun `negative delta stays neutral gray and never triggers error red`() {
        assertFalse(sparklineIsGain(listOf(110f, 100f)))
        val role = deltaSignalRole(-10f, isFlat = false)
        assertEquals(SignalRole.NEUTRAL, role)
        assertNotEquals(SignalRole.DANGER, role)

        val relRole = deltaSignalRole(-0.08f, isFlat = false, isRelativeStrength = true)
        assertEquals(SignalRole.NEUTRAL, relRole)
        assertNotEquals(SignalRole.DANGER, relRole)
    }

    @Test
    fun `rebounding series ending below start stays neutral at endpoint despite positive peak`() {
        assertFalse(sparklineIsGain(listOf(100f, 110f, 95f)))
        assertEquals(SignalRole.NEUTRAL, deltaSignalRole(-5f, isFlat = false))
    }
}
