package com.example.mymenuapp.ui.components

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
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

/** DS-007: arkets badge-ikon er et label, ikke en handling; blå er forbeholdt tryk. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class IronLogSheetHeaderTest {

    @get:Rule
    val compose = createComposeRule()

    private data class TintProbe(val scheme: ColorScheme, val tint: Color)

    private fun probe(dark: Boolean): TintProbe {
        var result: TintProbe? = null
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                result = TintProbe(MaterialTheme.colorScheme, sheetHeaderIconTint())
            }
        }
        compose.waitForIdle()
        return requireNotNull(result)
    }

    private fun assertIconIsNeutral(dark: Boolean) {
        val probe = probe(dark)
        assertEquals(probe.scheme.onSurfaceVariant, probe.tint)
        assertNotEquals(probe.scheme.primary, probe.tint)
        assertTrue(
            "ikonet skal maale mindst 4,5:1 paa primaryContainer, var ${contrast(probe.tint, probe.scheme.primaryContainer)}",
            contrast(probe.tint, probe.scheme.primaryContainer) >= 4.5
        )
    }

    @Test
    fun `badge-ikonet er neutralt i lyst tema`() = assertIconIsNeutral(dark = false)

    @Test
    fun `badge-ikonet er neutralt i moerkt tema`() = assertIconIsNeutral(dark = true)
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
