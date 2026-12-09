package com.example.mymenuapp.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
