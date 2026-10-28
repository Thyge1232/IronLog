package com.example.mymenuapp.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** #76 og L51: farve- og højderegler der ellers kun ses i en golden. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class ThemeTokensTest {

    @get:Rule
    val compose = createComposeRule()

    private fun probe(dark: Boolean): Pair<Color, Color> {
        var fill: Color? = null
        var onFill: Color? = null
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                fill = DestructiveFill
                onFill = OnDestructiveFill
            }
        }
        compose.waitForIdle()
        return requireNotNull(fill) to requireNotNull(onFill)
    }

    @Test
    fun `moerk destruktiv flade er EF5350 med moerk tekst`() {
        val (fill, onFill) = probe(dark = true)
        assertEquals(Color(0xFFEF5350), fill)
        assertEquals(Color(0xFF1C2026), onFill)
    }

    @Test
    fun `lys destruktiv flade er uaendret`() {
        val (fill, onFill) = probe(dark = false)
        assertEquals(Color(0xFFC62828), fill)
        assertEquals(Color.White, onFill)
    }

    @Test
    fun `chip-hoejden er 40dp`() {
        assertEquals(40.dp, ChipMinHeight)
    }
}
