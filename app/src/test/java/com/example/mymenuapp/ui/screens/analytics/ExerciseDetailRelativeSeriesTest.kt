package com.example.mymenuapp.ui.screens.analytics

import com.example.mymenuapp.domain.ai.E1rmTrendCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Arket skal vise samme ×BW og støjbånd som rækken, ét tryk væk (R9:LOGIC-019/020). */
class ExerciseDetailRelativeSeriesTest {

    @Test
    fun `raekkens serie bruges naar den daekker arkets dage`() {
        assertEquals(
            listOf(1.40f, 1.60f),
            relativeSeriesForSheet(
                e1rmSeries = listOf(121f, 125f),
                rowRelativeSeries = listOf(1.40f, 1.60f),
                bodyweightKg = 82.4
            )
        )
    }

    @Test
    fun `uden raekke falder arket tilbage til seneste vejning`() {
        val plot = relativeSeriesForSheet(
            e1rmSeries = listOf(121f, 125f),
            rowRelativeSeries = null,
            bodyweightKg = 82.4
        )!!
        assertEquals(121f / 82.4f, plot[0], 0.0001f)
        assertEquals(125f / 82.4f, plot[1], 0.0001f)
    }

    @Test
    fun `raekkens serie bruges ogsaa naar den har faerre dage end arket`() {
        // En vejning der mangler på en dag må ikke skifte divisor: deltaet skal blive rækkens.
        assertEquals(
            listOf(1.40f, 1.60f),
            relativeSeriesForSheet(
                e1rmSeries = listOf(121f, 123f, 125f),
                rowRelativeSeries = listOf(1.40f, 1.60f),
                bodyweightKg = 82.4
            )
        )
    }

    @Test
    fun `raekke uden daekkende vejning giver ingen relativ serie`() {
        assertNull(
            relativeSeriesForSheet(
                e1rmSeries = listOf(121f, 125f),
                rowRelativeSeries = emptyList(),
                bodyweightKg = 82.4
            )
        )
    }

    @Test
    fun `uden vejning og uden raekke er der ingen relativ serie`() {
        assertNull(
            relativeSeriesForSheet(
                e1rmSeries = listOf(121f, 125f),
                rowRelativeSeries = null,
                bodyweightKg = null
            )
        )
    }

    @Test
    fun `en aendring inde i stoejbaandet viser eksakt taldelta med neutral farve`() {
        val trend = E1rmTrendCalculator.of(listOf(100.0, 100.5))!!
        assertEquals(E1rmTrendCalculator.Direction.FLAT, trend.direction)
        assertEquals("+1\u00A0kg", formatTrendDeltaKg(trend.delta.toFloat(), isFlat = true))
    }

    @Test
    fun `relativt stoejbaand viser eksakt taldelta og nul uden plus minus`() {
        assertEquals("+0.01\u00D7BW", formatTrendDeltaXbw(0.01f, isFlat = true))
        assertEquals("0.00\u00D7BW", formatTrendDeltaXbw(0f, isFlat = true))
        assertEquals("0\u00A0kg", formatTrendDeltaKg(0f, isFlat = true))
    }
}
