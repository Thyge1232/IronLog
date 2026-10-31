package com.example.mymenuapp.ui.screens.analytics

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Aktie-stil trendtest for sparklines (#108): stigninger og uændrede niveauer er fremgang. */
class SparklineTrendTest {

    @Test
    fun `sparklineIsGain returns true when series goes up`() {
        assertTrue(sparklineIsGain(listOf(100f, 105f)))
        assertTrue(sparklineIsGain(listOf(100f, 95f, 110f)))
    }

    @Test
    fun `sparklineIsGain returns true when series is flat`() {
        assertTrue(sparklineIsGain(listOf(100f, 100f)))
        assertTrue(sparklineIsGain(listOf(100f, 100f, 100f)))
    }

    @Test
    fun `sparklineIsGain returns false when series goes down`() {
        assertFalse(sparklineIsGain(listOf(105f, 100f)))
        assertFalse(sparklineIsGain(listOf(100f, 110f, 95f)))
    }

    @Test
    fun `sparklineIsGain returns false for single point series`() {
        assertFalse(sparklineIsGain(listOf(100f)))
    }

    @Test
    fun `sparklineIsGain returns false for empty series`() {
        assertFalse(sparklineIsGain(emptyList()))
    }
}
