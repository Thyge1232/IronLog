package com.example.mymenuapp.ui.components

import androidx.compose.ui.unit.Density
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SetStatusShapeTest {

    private val density = Density(density = 2.75f, fontScale = 1f)

    @Test
    fun `fluebenets streg er 3dp ved 20dp-ikonet`() {
        assertEquals(3f, SetStatusCheckStrokeWidth.value, 0.001f)
        assertEquals(3f * density.density, setStatusCheckStroke(density).width, 0.001f)
    }

    @Test
    fun `den tykkere streg holdes inden for 20dp-rammen`() {
        val glyphPx = with(density) { SetStatusCheckGlyphSize.toPx() }
        val scale = glyphPx / SetStatusCheckViewport
        val halfStroke = setStatusCheckStroke(density).width / 2f

        val left = SetStatusCheckPoints.minOf { it.x } * scale - halfStroke
        val top = SetStatusCheckPoints.minOf { it.y } * scale - halfStroke
        val right = SetStatusCheckPoints.maxOf { it.x } * scale + halfStroke
        val bottom = SetStatusCheckPoints.maxOf { it.y } * scale + halfStroke

        assertTrue("venstre kant klippes: $left < 0", left >= 0f)
        assertTrue("top klippes: $top < 0", top >= 0f)
        assertTrue("hoejre kant klippes: $right > $glyphPx", right <= glyphPx)
        assertTrue("bund klippes: $bottom > $glyphPx", bottom <= glyphPx)
    }
}
