package com.example.mymenuapp.ui.components

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.ui.theme.InputShape
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.example.mymenuapp.ui.theme.PillShape
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** DS-004: formen bærer antallet — pill = enkeltvalg, 8 dp + flueben = flervalg. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class IronLogChipShapeTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `enkeltvalg er pill`() {
        assertEquals(PillShape, ironLogChipShape(multiSelect = false))
    }

    @Test
    fun `flervalg er input-radius`() {
        assertEquals(InputShape, ironLogChipShape(multiSelect = true))
    }

    /** UI-003: lige brede periodechips skal centrere labelen, ikke venstrestille den. */
    @Test
    fun `periodechip centrerer labelen i chippen`() {
        val periods = listOf("1M", "3M", "1Y")
        compose.setContent {
            IronLogTheme {
                PeriodChips(
                    items = periods,
                    selected = "1M",
                    onSelect = {},
                    label = { it }
                )
            }
        }

        periods.forEach { period ->
            val chip = compose.onNodeWithText(period).getUnclippedBoundsInRoot()
            val label = compose.onNodeWithText(period, useUnmergedTree = true)
                .getUnclippedBoundsInRoot()
            val chipCenter = (chip.left + chip.right) / 2
            val labelCenter = (label.left + label.right) / 2
            assertEquals(
                "labelen '$period' skal stå midt i chippen",
                chipCenter.value,
                labelCenter.value,
                1f
            )
        }
    }

    @Test
    @Config(sdk = [34], qualifiers = "w360dp-h873dp-440dpi", fontScale = 2.0f)
    fun `periode-segmenter beholder ligelig fuld bredde ved 2x`() {
        val periods = listOf("4W", "12W", "6M", "1Y")
        compose.setContent {
            val density = LocalDensity.current
            androidx.compose.runtime.CompositionLocalProvider(
                LocalDensity provides Density(density = density.density, fontScale = 2.0f)
            ) {
                IronLogTheme {
                    PeriodChips(
                        items = periods,
                        selected = "12W",
                        onSelect = {},
                        label = { it }
                    )
                }
            }
        }

        val widths = periods.map { period ->
            val b = compose.onNodeWithText(period).getUnclippedBoundsInRoot()
            (b.right - b.left).value
        }
        val firstBounds = compose.onNodeWithText("4W").getUnclippedBoundsInRoot()
        val lastBounds = compose.onNodeWithText("1Y").getUnclippedBoundsInRoot()
        assertTrue("Alle 4 segmenter skal have ens bredde: $widths", widths.max() - widths.min() <= 2f)
        assertTrue("Segmenterne må ikke klumpe sammen i en FlowRow", lastBounds.top == firstBounds.top)
        assertTrue("Segmenterne skal strække sig til højre kant", lastBounds.right.value > 340f)
    }
}
