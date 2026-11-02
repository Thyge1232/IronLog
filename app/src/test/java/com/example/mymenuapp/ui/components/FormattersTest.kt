package com.example.mymenuapp.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class FormattersTest {

    @Test
    fun `positive value that rounds to zero prints no sign`() {
        assertEquals("0.0 kg", formatSignedKg(0.04))
    }

    @Test
    fun `negative value that rounds to zero prints no sign`() {
        assertEquals("0.0 kg", formatSignedKg(-0.04))
    }

    @Test
    fun `positive value that rounds to a tenth gets a plus`() {
        assertEquals("+0.1 kg", formatSignedKg(0.05))
    }

    @Test
    fun `negative value keeps the true minus after rounding`() {
        assertEquals("−1.3 kg", formatSignedKg(-1.26))
    }

    @Test
    fun `editable weight input drops the separator so the text parses back`() {
        assertEquals("1,000", formatWeight(1_000.0))
        assertEquals("1000", formatWeightInput(1_000.0))
        assertEquals("1000.5", formatWeightInput(1_000.5))
        assertEquals(1000.0, "1000".toDoubleOrNull()!!, 0.0)
    }

    @Test
    fun `increment keeps its decimals and never a thousands separator`() {
        assertEquals("1.25", fmtInc(1.25f))
        assertEquals("2.5", fmtInc(2.5f))
        assertEquals("1000", fmtInc(1_000f))
    }

    @Test
    fun `weight drops the trailing zero and groups thousands with Locale US`() {
        assertEquals("7,243", formatWeight(7_243.0))
        assertEquals("1,240.5", formatWeight(1_240.5))
        assertEquals("1.25", formatWeight(1.25))
        assertEquals("82", formatWeight(82.0))
    }

    @Test
    fun `percent has no space and no trailing zero`() {
        assertEquals("83%", formatPercent(83))
        assertEquals("12.5%", formatPercent(12.5))
        assertEquals("8%", formatPercent(8.0f))
    }

    @Test
    fun `RPE is at-sign plus the number, integer when whole`() {
        assertEquals("@8", formatRpeTarget(8.0f))
        assertEquals("@8.5", formatRpeTarget(8.5f))
    }

    @Test
    fun `count groups thousands with Locale US`() {
        assertEquals("3,400", formatCount(3_400))
    }

    @Test
    fun `a stored RPE string follows the same at-sign rule`() {
        assertEquals("@9", formatRpeText("9.0"))
        assertEquals("@8.5", formatRpeText("8.5"))
        assertEquals("n/a", formatRpeText("n/a"))
    }

    @Test
    fun `computed kg keeps one decimal instead of database precision`() {
        assertEquals("123.3", formatComputedKg(123.333))
        assertEquals("137.5", formatComputedKg(137.5))
    }

    @Test
    fun `multiplier keeps two decimals so 1_05 does not print as 1_0`() {
        assertEquals("1.40", formatMultiplier(1.4f))
        assertEquals("1.05", formatMultiplier(1.05f))
    }

    @Test
    fun `a set summary is weight in kg times reps, the one spelling for every surface`() {
        // UI-005: picker said "100×5", the row said "100 kg × 5 @ 8". One spelling, one unit.
        assertEquals("97.5 kg × 6", formatSetSummary(97.5, "6"))
        assertEquals("100 kg × 5", formatSetSummary(100.0, "5"))
        assertEquals("140 kg × 8–12", formatSetSummary(140.0, "8–12"))
    }

    @Test
    fun `a set summary without a weight falls back to the reps alone`() {
        assertEquals("6 reps", formatSetSummary(null, "6"))
        assertEquals("6 reps", formatSetSummary(0.0, "6"))
    }
}
