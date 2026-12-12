package com.example.mymenuapp.ui.components

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.ui.screens.training.program.create.programNamePlaceholderColor
import com.example.mymenuapp.ui.theme.CardContainer
import com.example.mymenuapp.ui.theme.IronLogTheme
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
class IndustrialCardContrastTest {

    @get:Rule
    val compose = createComposeRule()

    private data class Probe(
        val card: Color,
        val expectedCardContainer: Color,
        val content: Color,
        val placeholder: Color,
        val scheme: ColorScheme
    )

    private fun probe(dark: Boolean): Probe {
        var result: Probe? = null
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                var content = Color.Unspecified
                IndustrialSectionCard {
                    content = LocalContentColor.current
                }
                result = Probe(
                    card = industrialSectionCardColor(),
                    expectedCardContainer = CardContainer,
                    content = content,
                    placeholder = programNamePlaceholderColor(),
                    scheme = MaterialTheme.colorScheme
                )
            }
        }
        compose.waitForIdle()
        return requireNotNull(result)
    }

    private fun assertCardUsesContainerSurface(dark: Boolean) {
        val p = probe(dark)
        assertEquals(p.expectedCardContainer, p.card)
        if (dark) {
            assertEquals(p.scheme.surfaceContainer, p.card)
        } else {
            assertEquals(p.scheme.surfaceContainerLowest, p.card)
        }
        assertNotEquals(p.scheme.background, p.card)
    }

    private fun assertCardContentIsOnSurface(dark: Boolean) {
        val p = probe(dark)
        assertEquals(p.scheme.onSurface, p.content)
    }

    private fun assertPlaceholderReadable(dark: Boolean) {
        val p = probe(dark)
        val blended = composite(p.placeholder, p.scheme.surfaceVariant)
        assertTrue(contrast(blended, p.scheme.surfaceVariant) >= 4.5)
    }

    @Test
    fun `kortflade er surfaceContainer i lyst tema`() = assertCardUsesContainerSurface(dark = false)

    @Test
    fun `kortflade er surfaceContainer i moerkt tema`() = assertCardUsesContainerSurface(dark = true)

    @Test
    fun `kortets boern arver onSurface i lyst tema`() = assertCardContentIsOnSurface(dark = false)

    @Test
    fun `kortets boern arver onSurface i moerkt tema`() = assertCardContentIsOnSurface(dark = true)

    @Test
    fun `placeholder maaler mindst 4_5 i lyst tema`() = assertPlaceholderReadable(dark = false)

    @Test
    fun `placeholder maaler mindst 4_5 i moerkt tema`() = assertPlaceholderReadable(dark = true)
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
