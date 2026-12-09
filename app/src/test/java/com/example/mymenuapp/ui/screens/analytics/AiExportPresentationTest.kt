package com.example.mymenuapp.ui.screens.analytics

import com.example.mymenuapp.domain.ai.ValidatedAiAction
import com.example.mymenuapp.ui.components.equipmentBrandText
import com.example.mymenuapp.ui.components.equipmentFullName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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
    fun `three sessions warn of limited data for trends`() {
        assertEquals(
            "Sep 28 – Oct 4, 2026 · 3 sessions · Limited data for trends",
            periodSummary(LocalDate.of(2026, 9, 28), LocalDate.of(2026, 10, 4), 3)
        )
        assertEquals(
            "Sep 28 – Oct 4, 2026 · 1 session · Limited data for trends",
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

    @Test
    fun `key lift subtitle uses full names and drops Machine when a brand is set`() {
        assertEquals("Barbell", equipmentBrandText("BARBELL", ""))
        assertEquals("Hammer Strength", equipmentBrandText("MACHINE", "Hammer Strength"))
        assertEquals("Machine", equipmentBrandText("MACHINE", ""))
        assertEquals("Cable · Life Fitness", equipmentBrandText("CABLE", "Life Fitness"))
        assertNull(equipmentBrandText(null, ""))
    }

    @Test
    fun `the period chips are the four decided windows`() {
        val today = LocalDate.of(2026, 10, 28)

        assertEquals(
            listOf(
                "4W" to (LocalDate.of(2026, 9, 30) to today),
                "12W" to (LocalDate.of(2026, 8, 5) to today),
                "6M" to (LocalDate.of(2026, 4, 28) to today),
                "1Y" to (LocalDate.of(2025, 10, 28) to today)
            ),
            periodPresets(today)
        )
        // The custom window is its own chip in PeriodPresetsRow, not a fifth preset.
        assertFalse(periodPresets(today).any { it.first == "7 days" || it.first == "YTD" })
    }

    @Test
    fun `every action title is name and day`() {
        val target = ValidatedAiAction.AdjustTarget(
            id = "c", dayName = "Push A", exerciseId = 3, exerciseName = "Bench Press",
            currentTargetWeight = null, newTargetWeight = null, currentTargetReps = null,
            newTargetReps = null, currentTargetRpe = null, newTargetRpe = null, reason = null
        )
        val sets = ValidatedAiAction.AdjustSets("a", 1, 2, "Push A", 3, "Bench Press", 3, 4, null)
        val swap = ValidatedAiAction.SwapExercise("b", 1, 2, "Push A", 3, "Bench Press", 4, "Incline Press", null)
        assertEquals("Bench Press (Push A)", actionTitle(target))
        assertEquals("Bench Press (Push A)", actionTitle(sets))
        assertEquals("Bench Press (Push A)", actionTitle(swap))
    }

    @Test
    fun `the hard set rule includes the sets without a logged RPE`() {
        // Volume counts an unrated set at DEFAULT_RPE (8), so "RPE ≥ 7" alone made the export
        // read as if a user who skips RPE gets no credit for the work.
        assertEquals("Hard set = RPE ≥ 7, or no RPE logged", hardSetRuleText())
    }

    @Test
    fun `a target action without a resolved day shows the name alone`() {
        val target = ValidatedAiAction.AdjustTarget(
            id = "c", exerciseId = 3, exerciseName = "Bench Press",
            currentTargetWeight = null, newTargetWeight = null, currentTargetReps = null,
            newTargetReps = null, currentTargetRpe = null, newTargetRpe = null, reason = null
        )

        assertEquals("Bench Press", actionTitle(target))
    }
}
