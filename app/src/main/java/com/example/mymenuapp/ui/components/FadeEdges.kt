package com.example.mymenuapp.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// K22 / U2 SSOT: scroll-aware horizontal edge fade. Promoteret hertil fra
// ProgramBuilderScreen (var screen-lokal) så builder + library deler én implementation.
// fadeFraction 0.14 (var 0.08): 8% var for subtilt når en chip er halvt klippet ved
// kanten — den yderste fjerdedel af chippen tonede ud mens resten stod hårdt klippet.
internal fun Modifier.scrollAwareFadeEdges(
    color: Color,
    canScrollLeft: Boolean,
    canScrollRight: Boolean,
    fadeFraction: Float = 0.14f
): Modifier = drawWithContent {
    drawContent()
    val w = size.width.toFloat()
    val fadePx = w * fadeFraction
    if (fadePx > 0f && canScrollLeft) {
        drawRect(
            brush = Brush.horizontalGradient(
                0f to color, 1f to Color.Transparent,
                startX = 0f, endX = fadePx
            )
        )
    }
    if (fadePx > 0f && canScrollRight) {
        drawRect(
            brush = Brush.horizontalGradient(
                0f to Color.Transparent, 1f to color,
                startX = w - fadePx, endX = w
            )
        )
    }
}

internal fun Modifier.horizontalFadeEdges(
    color: Color,
    fadeFraction: Float = 0.14f
): Modifier = scrollAwareFadeEdges(
    color = color,
    canScrollLeft = true,
    canScrollRight = true,
    fadeFraction = fadeFraction
)