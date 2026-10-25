package com.example.mymenuapp.ui.screens.analytics

import org.junit.Assert.assertEquals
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
    fun `only the changed field is shown`() {
        val items = targetDiffItems(
            currentWeight = 100.0, newWeight = 100.0,
            currentReps = 3, newReps = 3,
            currentRpe = 8f, newRpe = 8.5f
        )

        assertEquals(listOf(Triple("RPE: ", "@8", "@8.5")), items)
    }

    @Test
    fun `weights use one rule and RPE is at-sign plus number`() {
        val items = targetDiffItems(
            currentWeight = 7_243.0, newWeight = 7_250.0,
            currentReps = null, newReps = null,
            currentRpe = null, newRpe = 8.0f
        )

        assertEquals(
            listOf(
                Triple("Target: ", "7,243 kg", "7,250 kg"),
                Triple("RPE: ", "−", "@8")
            ),
            items
        )
    }
}
