package com.example.mymenuapp.ui.screens.analytics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AiExportDiffTest {

    @Test
    fun `unchanged fields are hidden from the diff`() {
        val items = targetDiffItems(
            currentWeight = 100.0, newWeight = 100.0,
            currentReps = 3, newReps = 3,
            currentRpe = 8f, newRpe = 8f
        )

        assertTrue(items.isEmpty())
    }

    @Test
    fun `only the changed field is shown with before after and delta`() {
        val items = targetDiffItems(
            currentWeight = 100.0, newWeight = 100.0,
            currentReps = 3, newReps = 3,
            currentRpe = 8f, newRpe = 8.5f
        )

        assertEquals(
            listOf(TargetDiffItem(label = "RPE", before = "@8", after = "@8.5", delta = "+0.5")),
            items
        )
    }

    @Test
    fun `weights show before after and a signed delta`() {
        val items = targetDiffItems(
            currentWeight = 7_243.0, newWeight = 7_250.0,
            currentReps = null, newReps = null,
            currentRpe = null, newRpe = null
        )

        assertEquals(
            listOf(
                TargetDiffItem(
                    label = "Weight",
                    before = "7,243 kg",
                    after = "7,250 kg",
                    delta = "+7 kg"
                )
            ),
            items
        )
    }

    @Test
    fun `a lower target uses the typographic minus`() {
        val items = targetDiffItems(
            currentWeight = 125.0, newWeight = 122.5,
            currentReps = 3, newReps = 2,
            currentRpe = 9f, newRpe = 8.5f
        )

        assertEquals("−2.5 kg", items[0].delta)
        assertEquals("−1 rep", items[1].delta)
        assertEquals("−0.5", items[2].delta)
    }

    @Test
    fun `a field without a current value has no delta`() {
        val items = targetDiffItems(
            currentWeight = null, newWeight = 90.0,
            currentReps = null, newReps = 5,
            currentRpe = null, newRpe = 8f
        )

        assertEquals(listOf("Weight", "Reps", "RPE"), items.map { it.label })
        assertEquals("−", items[0].before)
        assertNull(items[0].delta)
        assertNull(items[1].delta)
        assertNull(items[2].delta)
    }

    @Test
    fun `the apply footer summary counts the actions`() {
        assertEquals("No adjustments selected", applySummary(selected = 0, total = 3))
        assertEquals("1 of 3 adjustments selected", applySummary(selected = 1, total = 3))
        assertEquals("All 3 adjustments selected", applySummary(selected = 3, total = 3))
        assertEquals("1 adjustment selected", applySummary(selected = 1, total = 1))
    }
}
