package com.example.mymenuapp.ui.screens.analytics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Aktie-stil trend- og skala-tests for sparklines (#108, #144.7): kun reel fremgang uden for støjbåndet er grøn. */
class SparklineTrendTest {

    @Test
    fun `sparklineIsGain returns true only when progression exceeds the noise band`() {
        assertTrue(sparklineIsGain(listOf(100f, 105f)))
        assertTrue(sparklineIsGain(listOf(100f, 95f, 110f)))
        assertTrue(sparklineIsGain(listOf(100f, 101f, 110f, 120f)))
    }

    @Test
    fun `sparklineIsGain returns false when series is flat or inside the noise band`() {
        assertFalse(sparklineIsGain(listOf(100f, 100f)))
        assertFalse(sparklineIsGain(listOf(100f, 100f, 100f)))
        assertFalse(sparklineIsGain(listOf(100f, 100.5f)))
        assertFalse(sparklineIsGain(listOf(121f, 122f, 124f, 125f)))
        assertTrue(sparklineIsFlat(listOf(100f, 100f)))
        assertTrue(sparklineIsFlat(listOf(100f, 100.5f)))
        assertTrue(sparklineIsFlat(listOf(121f, 122f, 124f, 125f)))
    }

    @Test
    fun `sparklineIsGain returns false when series goes down`() {
        assertFalse(sparklineIsGain(listOf(105f, 100f)))
        assertFalse(sparklineIsGain(listOf(100f, 110f, 90f)))
        assertFalse(sparklineIsFlat(listOf(110f, 100f)))
    }

    @Test
    fun `sparklineIsGain returns false for single point and empty series`() {
        assertFalse(sparklineIsGain(listOf(100f)))
        assertFalse(sparklineIsGain(emptyList()))
        assertTrue(sparklineIsFlat(listOf(100f)))
        assertTrue(sparklineIsFlat(emptyList()))
    }

    @Test
    fun `sparklineFractions dampens small noise via percentage minimum y-span`() {
        val onePercent = sparklineFractions(listOf(100f, 101f))
        val travel = onePercent.last() - onePercent.first()
        assertTrue("1% noise should stay calm near the center, got travel=$travel", travel < 0.25f)
        assertEquals(0.5f, (onePercent.first() + onePercent.last()) / 2f, 0.0001f)

        val relativeNoise = sparklineFractions(listOf(1.50f, 1.51f))
        assertTrue(relativeNoise.last() - relativeNoise.first() < 0.25f)
    }

    @Test
    fun `sparklineFractions uses full height when real progression exceeds minimum y-span`() {
        val gain = sparklineFractions(listOf(100f, 105f, 115f, 120f))
        assertEquals(0f, gain.first(), 0.0001f)
        assertEquals(0.25f, gain[1], 0.0001f)
        assertEquals(1f, gain.last(), 0.0001f)

        val relativeGain = sparklineFractions(listOf(1.40f, 1.41f, 1.50f, 1.55f))
        assertEquals(0f, relativeGain.first(), 0.0001f)
        assertEquals(1f, relativeGain.last(), 0.0001f)
    }

    @Test
    fun `sparklineFractions centers flat and zero series on the middle line`() {
        assertEquals(listOf(0.5f, 0.5f), sparklineFractions(listOf(185f, 185f)))
        assertEquals(listOf(0.5f, 0.5f), sparklineFractions(listOf(0f, 0f)))
        assertEquals(listOf(0.5f), sparklineFractions(listOf(100f)))
        assertEquals(emptyList<Float>(), sparklineFractions(emptyList()))
    }
}
