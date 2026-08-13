package com.example.mymenuapp.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// K22 / U2 SSOT: scroll-aware horizontal edge fade. Promoteret hertil fra
// ProgramBuilderScreen (var screen-lokal) så builder + library deler én implementation.
// fadeFraction 0.14 (var 0.08): 8% var for subtilt når en chip er halvt klippet ved
// kanten — den yderste fjerdedel af chippen tonede ud mens resten stod hårdt klippet.
//
// LX20: en brøkdel af VIEWPORTETS bredde er den forkerte enhed, når det der skal forblive
// læsbart har en bredde i dp. Log-skærmens muskelstribe har items på 72dp med labelen i
// venstre kant; en fade på 0,08 af en 393dp stribe er 31dp og dækker dermed højre tredjedel
// af det yderste item — hvor "4/7" i "TRI 4/7" står. Målt på enheden faldt tallet fra 3,00:1
// ved x=1040 til 1,47:1 ved x=1064 i lyst tema, og 4,28:1 til 1,71:1 i mørkt.
//
// Fraktionen er ikke i sig selv forkert: for en bred chip er den yderste ottendedel tom eller
// redundant. Den er forkert for en smal, venstrestillet label, og det kan et fælles token ikke
// vide. [fadeWidth] lader kaldstedet angive kanten absolut. null bevarer den hidtidige adfærd,
// så alle eksisterende kaldsteder er urørte; kun den stribe der blev ramt, sætter en værdi.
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

// MS-02: the vertical twin. Configure Volume's list is capped at 450dp against twelve rows, so
// it always ends mid-row — measured as QUADS rendering 49px against CHEST's 54px, its subtitle
// absent and its stepper value six pixels tall. Raising the cap was rejected: it wins ~48dp and
// the cut merely moves. A cut that is marked reads as "more below"; an unmarked one reads as a
// broken layout.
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

internal fun Modifier.horizontalFadeEdges(
    color: Color,
    fadeFraction: Float = 0.14f
): Modifier = scrollAwareFadeEdges(
    color = color,
    canScrollLeft = true,
    canScrollRight = true,
    fadeFraction = fadeFraction
)