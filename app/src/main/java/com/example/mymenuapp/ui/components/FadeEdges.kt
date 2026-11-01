package com.example.mymenuapp.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Scroll-aware horizontal edge fade with optional absolute fadeWidth.
internal fun Modifier.scrollAwareFadeEdges(
    color: Color,
    canScrollLeft: Boolean,
    canScrollRight: Boolean,
    fadeFraction: Float = 0.14f,
    fadeWidth: Dp? = null
): Modifier = drawWithContent {
    drawContent()
    val w = size.width.toFloat()
    val fadePx = fadeWidth?.let { it.toPx() } ?: (w * fadeFraction)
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

// Scroll-aware vertical edge fade marking content that continues beyond bounds.
internal fun Modifier.scrollAwareFadeEdgesVertical(
    color: Color,
    canScrollUp: Boolean,
    canScrollDown: Boolean,
    fadeHeight: Dp = 32.dp
): Modifier = drawWithContent {
    drawContent()
    val h = size.height
    val fadePx = fadeHeight.toPx()
    if (fadePx > 0f && canScrollUp) {
        drawRect(
            brush = Brush.verticalGradient(
                0f to color, 1f to Color.Transparent,
                startY = 0f, endY = fadePx
            )
        )
    }
    if (fadePx > 0f && canScrollDown) {
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color.Transparent, 1f to color,
                startY = h - fadePx, endY = h
            )
        )
    }
}
