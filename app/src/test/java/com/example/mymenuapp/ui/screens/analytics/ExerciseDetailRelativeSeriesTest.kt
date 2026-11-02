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
    fun `en serie der ikke daekker samme dage bruges ikke`() {
        val plot = relativeSeriesForSheet(
            e1rmSeries = listOf(121f),
            rowRelativeSeries = listOf(1.40f, 1.60f),
            bodyweightKg = 82.4
        )!!
        assertEquals(1, plot.size)
        assertEquals(121f / 82.4f, plot[0], 0.0001f)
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
