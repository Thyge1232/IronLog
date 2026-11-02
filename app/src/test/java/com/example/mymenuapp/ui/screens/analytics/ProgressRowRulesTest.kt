package com.example.mymenuapp.ui.screens.analytics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Ren logik bag key-lift-rækken: relativ kolonne og tal (R9:LOGIC-021, R9:UI-012). */
class ProgressRowRulesTest {

    private fun row(
        e1rm: List<Float> = emptyList(),
        relative: List<Float> = emptyList()
    ) = KeyLiftRow(
        exerciseId = 1L,
        exerciseName = "Bench Press",
        topSet = null,
        trend = KeyLiftE1rmTrend(e1rm),
        relativeTrend = KeyLiftE1rmTrend(relative)
    )

    @Test
    fun `et saet uden vejning beder om en vejning`() {
        assertEquals(
            RelativeRowState.MISSING_BODYWEIGHT,
            relativeRowState(row(e1rm = listOf(120f)))
        )
    }

    @Test
    fun `ingen saet i perioden giver tom kolonne, ikke en opfordring til vejning`() {
        assertEquals(RelativeRowState.NO_SETS, relativeRowState(row()))
    }

    @Test
    fun `en relativ serie vises som den er`() {
        assertEquals(
            RelativeRowState.LOADED,
            relativeRowState(row(e1rm = listOf(120f), relative = listOf(1.5f)))
        )
    }

    @Test
    fun `e1rm-delta skrives i hele kg`() {
        assertEquals("+4\u00A0kg", formatDeltaE1rmKg(4.0f))
        assertEquals("\u22124\u00A0kg", formatDeltaE1rmKg(-4.0f))
    }

    @Test
    fun `en aendring under en halv kg skrives som nul`() {
        assertEquals("±0\u00A0kg", formatDeltaE1rmKg(0.4f))
        assertEquals("±0\u00A0kg", formatDeltaE1rmKg(-0.4f))
    }

    @Test
    fun `e1rm vises som heltal`() {
        assertEquals("125", formatE1rm(125.4f))
    }

    // R9:LOGIC-019
    @Test
    fun `en aendring inden for stoejbaandet skrives som flat, ikke som et tal`() {
        val trend = KeyLiftE1rmTrend(listOf(121f, 122f, 124f, 125f))
        assertTrue(trend.isFlat)
        assertEquals("~ flat", formatTrendDeltaKg(trend.delta!!, trend.isFlat))
        assertEquals("~ flat", formatTrendDeltaXbw(0.04f, true))
    }

    @Test
    fun `en aendring uden for baandet beholder hele kg`() {
        val trend = KeyLiftE1rmTrend(listOf(100f, 101f, 110f, 120f))
        assertFalse(trend.isFlat)
        assertEquals("+15\u00A0kg", formatTrendDeltaKg(trend.delta!!, trend.isFlat))
    }

    @Test
    fun `et nuldelta beholder tavlens plus minus nul`() {
        val trend = KeyLiftE1rmTrend(listOf(185f, 185f))
        assertEquals("\u00B10\u00A0kg", formatTrendDeltaKg(trend.delta!!, trend.isFlat))
    }
}
