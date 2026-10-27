package com.example.mymenuapp.ui.components

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.example.mymenuapp.ui.theme.PressedStateAlpha
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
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
class IndustrialStepperTest {

    @get:Rule
    val compose = createComposeRule()

    private data class RestProbe(val scheme: ColorScheme, val rest: Color)

    private fun probeRest(dark: Boolean): RestProbe {
        var result: RestProbe? = null
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                result = RestProbe(MaterialTheme.colorScheme, industrialStepperContainerColor())
            }
        }
        compose.waitForIdle()
        return requireNotNull(result)
    }

    private data class ValueProbe(val onSurface: Color, val onSurfaceVariant: Color)

    private fun showCard(dark: Boolean): ValueProbe {
        var probe: ValueProbe? = null
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                probe = ValueProbe(
                    onSurface = MaterialTheme.colorScheme.onSurface,
                    onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(color = MaterialTheme.colorScheme.background) {
                    IndustrialStepperCard(
                        label = "Rest",
                        value = "90",
                        onDecrease = {},
                        onIncrease = {}
                    )
                }
            }
        }
        compose.waitForIdle()
        return requireNotNull(probe)
    }

    private fun layoutOf(text: String): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText(text)
            .fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult]
            .action!!
            .invoke(results)
        return results.first()
    }

    private fun assertRestMatchesPressedTone(dark: Boolean) {
        val probe = probeRest(dark)
        assertEquals(probe.scheme.onSurfaceVariant.copy(alpha = PressedStateAlpha), probe.rest)
        assertNotEquals(Color.Transparent, probe.rest)
        val rested = composite(probe.rest, probe.scheme.surfaceVariant)
        assertTrue(
            "minus/plus paa hvilefladen skal maale mindst 4,5:1, var ${contrast(probe.scheme.onSurface, rested)}",
            contrast(probe.scheme.onSurface, rested) >= 4.5
        )
    }

    private fun assertValueIsOnSurface(dark: Boolean) {
        val probe = showCard(dark)
        val color = layoutOf("90").layoutInput.style.color
        assertEquals(probe.onSurface, color)
        assertNotEquals(probe.onSurfaceVariant, color)
    }

    @Test
    fun `hvilefladen er den trykkede tone i lyst tema`() = assertRestMatchesPressedTone(dark = false)

    @Test
    fun `hvilefladen er den trykkede tone i moerkt tema`() = assertRestMatchesPressedTone(dark = true)

    @Test
    fun `vaerdien staar i onSurface i lyst tema`() = assertValueIsOnSurface(dark = false)

    @Test
    fun `vaerdien staar i onSurface i moerkt tema`() = assertValueIsOnSurface(dark = true)
}

private fun composite(foreground: Color, background: Color): Color {
    val alpha = foreground.alpha.toDouble()
    return Color(
        red = (alpha * foreground.red + (1 - alpha) * background.red).toFloat(),
        green = (alpha * foreground.green + (1 - alpha) * background.green).toFloat(),
        blue = (alpha * foreground.blue + (1 - alpha) * background.blue).toFloat()
    )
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
