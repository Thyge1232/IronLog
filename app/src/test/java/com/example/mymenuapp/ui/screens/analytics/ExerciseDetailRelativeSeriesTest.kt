package com.example.mymenuapp.ui.screens.analytics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Arket skal vise samme ×BW som rækken, ét tryk væk (R9:LOGIC-020). */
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
}
