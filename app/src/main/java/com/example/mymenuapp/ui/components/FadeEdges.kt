package com.example.mymenuapp.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// K22 / U2 SSOT: scroll-aware horizontal edge fade. Flyttet hertil fra
// ProgramBuilderScreen så builder + library deler én implementation.
internal fun Modifier.scrollAwareFadeEdges(
    color: Color, canScrollLeft: Boolean, canScrollRight: Boolean, fadeFraction: Float = 0.08f
): Modifier = drawWithContent {
    drawContent()
    val w = size.width.toFloat()
    val fadePx = w * fadeFraction
    if (fadePx > 0f && canScrollLeft) drawRect(Brush.horizontalGradient(0f to color, 1f to Color.Transparent, startX = 0f, endX = fadePx))
    if (fadePx > 0f && canScrollRight) drawRect(Brush.horizontalGradient(0f to Color.Transparent, 1f to color, startX = w - fadePx, endX = w))
}
internal fun Modifier.horizontalFadeEdges(color: Color, fadeFraction: Float = 0.08f): Modifier =
    scrollAwareFadeEdges(color, canScrollLeft = true, canScrollRight = true, fadeFraction = fadeFraction)