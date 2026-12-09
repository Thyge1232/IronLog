package com.example.mymenuapp.ui.screens.analytics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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
    fun `en aendring under en halv kg skrives som rent nul`() {
        assertEquals("0\u00A0kg", formatDeltaE1rmKg(0.4f))
        assertEquals("0\u00A0kg", formatDeltaE1rmKg(-0.4f))
    }

    @Test
    fun `e1rm vises som heltal`() {
        assertEquals("125", formatE1rm(125.4f))
    }

    // #144.7: eksakt taldelta også i støjbåndet (farven forbliver neutral).
    @Test
    fun `en aendring inden for stoejbaandet viser eksakt taldelta i stedet for flat`() {
        val trend = KeyLiftE1rmTrend(listOf(121f, 122f, 124f, 125f))
        assertTrue(trend.isFlat)
        assertEquals("+3\u00A0kg", formatTrendDeltaKg(trend.delta!!, trend.isFlat))
        assertEquals("+0.04\u00D7BW", formatTrendDeltaXbw(0.04f, true))
        assertEquals("\u22120.05\u00D7BW", formatTrendDeltaXbw(-0.05f, true))
        assertEquals("0.00\u00D7BW", formatTrendDeltaXbw(0f, true))
    }

    @Test
    fun `en aendring uden for baandet beholder hele kg`() {
        val trend = KeyLiftE1rmTrend(listOf(100f, 101f, 110f, 120f))
        assertFalse(trend.isFlat)
        assertEquals("+15\u00A0kg", formatTrendDeltaKg(trend.delta!!, trend.isFlat))
    }

    @Test
    fun `et nuldelta skrives som rent 0 kg uden plus minus`() {
        val trend = KeyLiftE1rmTrend(listOf(185f, 185f))
        assertEquals("0\u00A0kg", formatTrendDeltaKg(trend.delta!!, trend.isFlat))
    }

    @Test
    fun `bodyweightSub viser rent delta uden periode-suffix og null ved een vejning`() {
        assertEquals("\u22120.8\u00A0kg", bodyweightSub(listOf(83.2f, 82.4f)))
        assertEquals("0.0\u00A0kg", bodyweightSub(listOf(82.4f, 82.4f)))
        assertNull(bodyweightSub(listOf(82.4f)))
    }
}
