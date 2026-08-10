package com.example.mymenuapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier

/**
 * Scrim behind an open menu. Placed AFTER the screen content and BEFORE the popup layer.
 *
 * Previously lived at the bottom of `BrandSelectorField.kt`, whose namesake component had no call
 * site anywhere in the app. Deleting the dead component would have left a file named after
 * nothing, so the survivor moved here instead. Same package, so no call site changed.
 */
@Composable
internal fun MenuScrimOverlay(visible: Boolean, onDismiss: () -> Unit) {
    if (visible) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onDismiss() }
        )
    }
}
