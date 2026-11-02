package com.example.mymenuapp.ui.components

import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.ui.theme.IronLogTheme
import kotlinx.collections.immutable.persistentListOf
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** DS-004: kun flervalg viser flueben; enkeltvalg bærer valget i pill-formen alene. */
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
        // Ingen 18 dp fluebensplads; 8 dp taaler at cifret skifter vaegt (650 mod normal).
        assertTrue(
            "enkeltvalg maa ikke reservere fluebensplads, var ${selected.width - unselected.width}",
            selected.width - unselected.width < 8.dp
        )
    }
}
