package com.example.mymenuapp.ui.screens.training.log

import org.junit.Assert.assertEquals
import org.junit.Test

class SetRowRoleRulesTest {

    @Test
    fun `a role title is abbreviated to its initials over 1x`() {
        assertEquals("B/O", abbreviateSetRole("Back-off"))
        assertEquals("T/S", abbreviateSetRole("Top set"))
    }

    @Test
    fun `the role subtitle keeps only the percentage`() {
        assertEquals("85%", setRoleSubtitle("set 2 · 85%"))
        assertEquals("set 1", setRoleSubtitle("set 1"))
    }
}
