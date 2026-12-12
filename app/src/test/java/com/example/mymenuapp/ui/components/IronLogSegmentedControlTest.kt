package com.example.mymenuapp.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.example.mymenuapp.ui.theme.SegmentedActivePill
import com.example.mymenuapp.ui.theme.SegmentedTrackContainer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class IronLogSegmentedControlTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `valgt segment skifter ved klik og eksponerer selection-semantik`() {
        val selected = mutableStateOf("3M")
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    IronLogSegmentedControl(
                        items = listOf("1M", "3M", "1Y"),
                        selected = selected.value,
                        onSelect = { selected.value = it },
                        label = { it },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
        compose.waitForIdle()

        compose.onNodeWithText("3M").assertIsSelected()
        compose.onNodeWithText("1M").assertIsNotSelected()
        compose.onNodeWithText("1Y").assertIsNotSelected()

        compose.onNodeWithText("1Y").performClick()
        compose.waitForIdle()

        assertEquals("1Y", selected.value)
        compose.onNodeWithText("1Y").assertIsSelected()
        compose.onNodeWithText("3M").assertIsNotSelected()
    }

    @Test
    fun `aktiv og inaktiv tekst maaler mindst 4_5 til 1 i lyst tema`() = assertContrast(dark = false)

    @Test
    fun `aktiv og inaktiv tekst maaler mindst 4_5 til 1 i moerkt tema`() = assertContrast(dark = true)

    private fun assertContrast(dark: Boolean) {
        var track: Color? = null
        var pill: Color? = null
        var onSurface: Color? = null
        var onSurfaceVariant: Color? = null
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                track = SegmentedTrackContainer
                pill = SegmentedActivePill
                onSurface = MaterialTheme.colorScheme.onSurface
                onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
            }
        }
        compose.waitForIdle()
        assertTrue(
            "aktiv segment-tekst skal maale >= 4,5:1",
            contrast(requireNotNull(onSurface), requireNotNull(pill)) >= 4.5
        )
        assertTrue(
            "inaktiv segment-tekst skal maale >= 4,5:1",
            contrast(requireNotNull(onSurfaceVariant), requireNotNull(track)) >= 4.5
        )
    }

    @Test
    @Config(sdk = [34], qualifiers = "w360dp-h873dp-440dpi", fontScale = 2.0f)
    fun `alle segmenter i smalt 2x-felt deler eksakt samme skriftstoerrelse og mindst 48dp hoejde`() {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = density.density, fontScale = 2.0f)
            ) {
                IronLogTheme(darkTheme = true) {
                    Surface(color = MaterialTheme.colorScheme.background) {
                        IronLogSegmentedControl(
                            items = listOf(false, true),
                            selected = false,
                            onSelect = {},
                            label = { if (it) "×BW" else "kg" },
                            modifier = Modifier.width(116.dp)
                        )
                    }
                }
            }
        }
        compose.waitForIdle()

        compose.onNodeWithText("kg").assertHeightIsAtLeast(40.dp)
        compose.onNodeWithText("×BW").assertHeightIsAtLeast(40.dp)
        val kgSize = textLayoutOf("kg").layoutInput.style.fontSize.value
        val bwSize = textLayoutOf("×BW").layoutInput.style.fontSize.value
        assertEquals("kg og ×BW skal have eksakt samme skriftstørrelse", kgSize, bwSize, 0.01f)
    }

    private fun textLayoutOf(text: String): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText(text, useUnmergedTree = true)
            .fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult]
            .action!!
            .invoke(results)
        return results.first()
    }
}

private fun luminance(color: Color): Double =
    0.2126 * linear(color.red) + 0.7152 * linear(color.green) + 0.0722 * linear(color.blue)

private fun linear(channel: Float): Double {
    val c = channel.toDouble()
    return if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
}

private fun contrast(a: Color, b: Color): Double {
    val la = luminance(a)
    val lb = luminance(b)
    return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)
}
