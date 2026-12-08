package com.example.mymenuapp.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Scroll-aware horizontal edge fade; caches gradient brushes and reads scroll state in draw phase.
internal fun Modifier.scrollAwareFadeEdgesHorizontal(
    color: Color,
    canScrollStart: () -> Boolean,
    canScrollEnd: () -> Boolean,
    fadeFraction: Float = 0.14f,
    fadeWidth: Dp? = null
): Modifier = drawWithCache {
    val w = size.width
    val fadePx = fadeWidth?.toPx() ?: (w * fadeFraction)
    val startBrush = if (fadePx > 0f && w > 0f) {
        Brush.horizontalGradient(
            0f to color,
            1f to Color.Transparent,
            startX = 0f,
            endX = fadePx
        )
    } else null
    val endBrush = if (fadePx > 0f && w > 0f) {
        Brush.horizontalGradient(
            0f to Color.Transparent,
            1f to color,
            startX = w - fadePx,
            endX = w
        )
    } else null
    onDrawWithContent {
        drawContent()
        if (startBrush != null && canScrollStart()) {
            drawRect(brush = startBrush)
        }
        if (endBrush != null && canScrollEnd()) {
            drawRect(brush = endBrush)
        }
    }
}

internal fun Modifier.scrollAwareFadeEdges(
    color: Color,
    canScrollLeft: () -> Boolean,
    canScrollRight: () -> Boolean,
    fadeFraction: Float = 0.14f,
    fadeWidth: Dp? = null
): Modifier = scrollAwareFadeEdgesHorizontal(
    color = color,
    canScrollStart = canScrollLeft,
    canScrollEnd = canScrollRight,
    fadeFraction = fadeFraction,
    fadeWidth = fadeWidth
)

internal fun Modifier.scrollAwareFadeEdges(
    color: Color,
    canScrollLeft: Boolean,
    canScrollRight: Boolean,
    fadeFraction: Float = 0.14f,
    fadeWidth: Dp? = null
): Modifier = scrollAwareFadeEdgesHorizontal(
    color = color,
    canScrollStart = { canScrollLeft },
    canScrollEnd = { canScrollRight },
    fadeFraction = fadeFraction,
    fadeWidth = fadeWidth
)

// Scroll-aware vertical edge fade; caches gradient brushes and reads scroll state in draw phase.
internal fun Modifier.scrollAwareFadeEdgesVertical(
    color: Color,
    canScrollUp: () -> Boolean,
    canScrollDown: () -> Boolean,
    fadeHeight: Dp = 32.dp
): Modifier = drawWithCache {
    val h = size.height
    val fadePx = fadeHeight.toPx()
    val topBrush = if (fadePx > 0f && h > 0f) {
        Brush.verticalGradient(
            0f to color,
            1f to Color.Transparent,
            startY = 0f,
            endY = fadePx
        )
    } else null
    val bottomBrush = if (fadePx > 0f && h > 0f) {
        Brush.verticalGradient(
            0f to Color.Transparent,
            1f to color,
            startY = h - fadePx,
            endY = h
        )
    } else null
    onDrawWithContent {
        drawContent()
        if (topBrush != null && canScrollUp()) {
            drawRect(brush = topBrush)
        }
        if (bottomBrush != null && canScrollDown()) {
            drawRect(brush = bottomBrush)
        }
    }
}

internal fun Modifier.scrollAwareFadeEdgesVertical(
    color: Color,
    canScrollUp: Boolean,
    canScrollDown: Boolean,
    fadeHeight: Dp = 32.dp
): Modifier = scrollAwareFadeEdgesVertical(
    color = color,
    canScrollUp = { canScrollUp },
    canScrollDown = { canScrollDown },
    fadeHeight = fadeHeight
)
