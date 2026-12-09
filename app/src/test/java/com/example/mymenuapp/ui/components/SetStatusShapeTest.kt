package com.example.mymenuapp.ui.components

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

    @Test
    fun `clipShape returnerer rektangel ved nul-dimension uden at kaste`() {
        val zeroSizes = listOf(Size.Zero, Size(0f, 56f), Size(56f, 0f))
        SetStatus.entries.forEach { status ->
            zeroSizes.forEach { size ->
                val outline = status.clipShape().createOutline(size, LayoutDirection.Ltr, density)
                assertTrue(
                    "$status med $size skal give Outline.Rectangle, var $outline",
                    outline is Outline.Rectangle
                )
            }
        }
    }

    @Test
    fun `reduceret bevaegelse slaar baade morph og flueben-animation fra`() {
        val morph = requireNotNull(
            statusMorph(from = SetStatus.Active, target = SetStatus.Done, animationsEnabled = false)
        )
        assertFalse(morph.animate)
        assertFalse(shouldDrawTick(morph, motionEnabled = false))
        assertFalse(shouldDrawTick(morph, motionEnabled = true))

        val animated = requireNotNull(
            statusMorph(from = SetStatus.Active, target = SetStatus.Done, animationsEnabled = true)
        )
        assertTrue(animated.animate)
        assertTrue(shouldDrawTick(animated, motionEnabled = true))
        assertFalse(shouldDrawTick(animated, motionEnabled = false))
    }

    @Test
    fun `aktivt saet har subtilt fyld og daempet flueben mens faerdigt saet bevarer boelgebadge`() {
        assertTrue("ActiveFillAlpha skal vaere subtilt > 0", ActiveFillAlpha in 0.05f..0.25f)
        assertTrue("ActiveTickAlpha skal vaere synligt men daempet", ActiveTickAlpha in 0.35f..0.75f)
        assertEquals(0.09f, DoneWaveAmplitude, 0.0001f)
        assertEquals(0.16f, DoneWaveFillAlpha, 0.0001f)
    }
}
