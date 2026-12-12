package com.example.mymenuapp.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.ui.theme.CardHairline
import com.example.mymenuapp.ui.theme.LocalIsDarkTheme
import com.example.mymenuapp.ui.theme.SheetPadding
import com.example.mymenuapp.ui.theme.SpacingLarge
import com.example.mymenuapp.ui.theme.SignalRole
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import com.example.mymenuapp.ui.theme.signalPalette

@Composable
private fun Modifier.cardBorder(dark: Boolean): Modifier =
    border(
        BorderStroke(1.dp, if (dark) MaterialTheme.colorScheme.outline else CardHairline),
        CircleShape
    )

/** Tom-tilstand til sheet, picker eller liste; [subtitle] kun når årsagen ikke står i [title]. */
@Composable
fun EmptyStateCompact(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    primaryAction: Boolean = false,
    /** Farver ikonet; [SignalRole.DANGER] når listen er tom pga. fejl. */
    role: SignalRole = SignalRole.NEUTRAL
) {
    val dark = LocalIsDarkTheme.current ?: isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = SheetPadding, vertical = SpacingLarge),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .background(
                        if (dark) MaterialTheme.colorScheme.surfaceContainerHigh
                        else MaterialTheme.colorScheme.surfaceContainer,
                        CircleShape
                    )
                    .cardBorder(dark),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = signalPalette(role).base,
                    modifier = Modifier.size(32.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(16.dp))
            if (primaryAction) {
                IronLogPrimaryButton(
                    text = actionLabel,
                    onClick = {
                        haptic.perform(TouchRole.TICK)
                        onAction()
                    }
                )
            } else {
                IronLogSecondaryButton(
                    text = actionLabel,
                    onClick = {
                        haptic.perform(TouchRole.TICK)
                        onAction()
                    }
                )
            }
        }
    }
}
