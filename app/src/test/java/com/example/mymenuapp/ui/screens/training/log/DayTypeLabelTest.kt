package com.example.mymenuapp.ui.screens.training.log

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The day-type label under each date in the strip. Owner's cap: seven characters.
 *
 * These exist because this one line has been wrong before. LX18 removed a `take(5)` that cut
 * without a mark — "FULLBODY" reached the screen as "FULLB", and the owner's own UPPER/LOWER names
 * hid it because both are exactly five characters. The number is the owner's; the invariant these
 * tests pin is that a cut is never silent.
 */
class DayTypeLabelTest {

    @Test
    fun `a label at the cap is untouched and carries no ellipsis`() {
        assertEquals("UPPER 2", capDayTypeLabel("UPPER 2"))
    }

    @Test
    fun `a longer label keeps seven characters and gains a visible mark`() {
        // The owner's real data. Seven happens to land on the half that identifies the day.
        assertEquals("UPPER 2…", capDayTypeLabel("UPPER 2 - VOLUME"))
        assertEquals("LOWER 2…", capDayTypeLabel("LOWER 2 - HINGE"))
    }

    @Test
    fun `the LX18 case cannot come back silently`() {
        // "FULLBODY" is eight characters: one over. It must not read as a complete word.
        val result = capDayTypeLabel("FULLBODY")

        assertEquals("FULLBOD…", result)
        assertTrue("a cut label must be marked", result.endsWith("…"))
    }

    @Test
    fun `a short label is returned as-is`() {
        assertEquals("PUSH", capDayTypeLabel("PUSH"))
        assertEquals("", capDayTypeLabel(""))
    }

    @Test
    fun `the cap counts content, not the mark`() {
        // Eight glyphs on screen, seven of them label. Stated as a test so a later reading of
        // "max 7" as "7 including the ellipsis" is a deliberate change rather than a silent one.
        val result = capDayTypeLabel("ABCDEFGHIJ")

        assertEquals(8, result.length)
        assertEquals("ABCDEFG", result.dropLast(1))
    }
}
