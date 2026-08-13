package com.example.mymenuapp.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.RectangleShape

// Matches the scrim used by TrainingProgramListScreen. Public so other screens can reuse it.
private val MenuScrimColor = Color.Black
private const val MenuScrimAlpha = 0.50f

fun Modifier.menuScrim(
    dimmed: Boolean,
    shape: Shape = RectangleShape
): Modifier = if (!dimmed) {
    this
} else {
    this.drawWithContent {
        drawContent()
        drawOutline(
            outline = shape.createOutline(size, layoutDirection, this),
            color = MenuScrimColor,
            alpha = MenuScrimAlpha
        )
    }
}
