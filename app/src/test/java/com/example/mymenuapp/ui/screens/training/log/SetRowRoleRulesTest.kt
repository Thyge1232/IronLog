package com.example.mymenuapp.ui.screens.training.log

import org.junit.Assert.assertEquals
import org.junit.Test

class SetRowRoleRulesTest {

    @Test
    fun `only a hyphenated role title is abbreviated over 1x`() {
        assertEquals("B/O", abbreviateSetRole("Back-off"))
        // "Top set" knækker ikke ved en bindestreg og må derfor ikke blive "T/S" (A11Y-003).
        assertEquals("Top set", abbreviateSetRole("Top set"))
    }

    @Test
    fun `the role subtitle keeps only the percentage`() {
        assertEquals("85%", setRoleSubtitle("set 2 · 85%"))
        assertEquals("set 1", setRoleSubtitle("set 1"))
    }
}
