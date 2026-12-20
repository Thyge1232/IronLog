package com.example.ironlog.ui.components

import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.ironlog.ui.theme.IronLogTheme
import kotlinx.collections.immutable.persistentListOf
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

// Only multi-select shows a checkmark; single-select carries the choice in the pill shape alone.
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class FlowChipGroupTest {

    @get:Rule
    val compose = createComposeRule()

    private fun show(multiSelect: Boolean) {
        compose.setContent {
            IronLogTheme {
                FlowChipGroup(
                    items = persistentListOf("1", "2"),
                    selected = setOf("1"),
                    onSelect = {},
                    multiSelect = multiSelect,
                    label = { it }
                )
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun `flervalg giver den valgte chip fluebensplads`() {
        show(multiSelect = true)
        val selected = compose.onNodeWithText("1").getUnclippedBoundsInRoot()
        val unselected = compose.onNodeWithText("2").getUnclippedBoundsInRoot()
        assertTrue(
            "valgt flervalgs-chip ${selected.width} skal vaere mindst 16dp bredere end den uvalgte ${unselected.width}",
            selected.width - unselected.width >= 16.dp
        )
    }

    @Test
    fun `enkeltvalg har intet flueben`() {
        show(multiSelect = false)
        val selected = compose.onNodeWithText("1").getUnclippedBoundsInRoot()
        val unselected = compose.onNodeWithText("2").getUnclippedBoundsInRoot()
        // No 18 dp checkmark space; 8 dp tolerates the digit changing weight (650 vs normal).
        assertTrue(
            "enkeltvalg maa ikke reservere fluebensplads, var ${selected.width - unselected.width}",
            selected.width - unselected.width < 8.dp
        )
    }
}
