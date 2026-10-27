package com.example.mymenuapp.ui.screens.analytics

import com.example.mymenuapp.ui.components.equipmentFullName
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class AiExportPresentationTest {

    @Test
    fun `the period ends with the year`() {
        assertEquals(
            "Aug 3 – Oct 24, 2026 · 114 sessions",
            periodSummary(LocalDate.of(2026, 8, 3), LocalDate.of(2026, 10, 24), 114)
        )
    }

    @Test
    fun `a period across new year shows both years`() {
        assertEquals(
            "Dec 28, 2025 – Jan 4, 2026 · 8 sessions",
            periodSummary(LocalDate.of(2025, 12, 28), LocalDate.of(2026, 1, 4), 8)
        )
    }

    @Test
    fun `three sessions are called a thin basis`() {
        assertEquals(
            "Sep 28 – Oct 4, 2026 · 3 sessions · thin basis",
            periodSummary(LocalDate.of(2026, 9, 28), LocalDate.of(2026, 10, 4), 3)
        )
        assertEquals(
            "Sep 28 – Oct 4, 2026 · 1 session · thin basis",
            periodSummary(LocalDate.of(2026, 9, 28), LocalDate.of(2026, 10, 4), 1)
        )
    }

    @Test
    fun `four sessions are enough not to warn`() {
        assertEquals(
            "Sep 28 – Oct 4, 2026 · 4 sessions",
            periodSummary(LocalDate.of(2026, 9, 28), LocalDate.of(2026, 10, 4), 4)
        )
    }

    @Test
    fun `equipment codes have full names`() {
        assertEquals("Barbell", equipmentFullName("BARBELL"))
        assertEquals("Dumbbell", equipmentFullName("DUMBBELL"))
        assertEquals("Cable", equipmentFullName("CABLE"))
        assertEquals("Machine", equipmentFullName("MACHINE"))
        assertEquals("Band", equipmentFullName("BAND"))
    }
}
