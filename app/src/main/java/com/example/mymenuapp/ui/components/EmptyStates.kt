package com.example.mymenuapp.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.ui.theme.SheetPadding
import com.example.mymenuapp.ui.theme.SignalRole
import com.example.mymenuapp.ui.theme.signalPalette

/**
 * An empty state for a sheet, picker or list — anywhere too small for the full-screen
 * `EmptyStateLayout` with its 64dp icon and stack of buttons.
 *
 * Deliberately one component rather than the three a draft proposed. A "card" tier would have
 * served only the analytics charts, whose messages already say why they are empty ("Not enough
 * history on this lift yet — Form Gap needs about 8 weeks") and whose remedy — the period
 * selector — is visible at the top of the same screen; a button there would duplicate a control
 * the lifter can already see. An "inline" tier would have been a Text with an icon in front.
 *
 * [subtitle] earns its place only when the cause is not obvious from the title. This app has just
 * had a round of prose removed from it, and an empty state is not an exemption from that: say what
 * is empty, and say what to do about it only when it is not already on screen.
 */
@Composable
fun EmptyStateCompact(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    /**
     * Colours the icon. Nothing here is empty *and* wrong at the same time, so one component
     * serves both: a failure differs from an absence by its glyph, its wording and its tint, not
     * by needing a second layout. Pass [SignalRole.DANGER] when the list is blank because
     * something broke rather than because there is nothing to show.
     */
    role: SignalRole = SignalRole.NEUTRAL
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = SheetPadding, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                // Null: the title beside it already carries the meaning, and a screen reader
                // announcing the glyph as well would say the same thing twice.
                contentDescription = null,
                tint = if (role == SignalRole.NEUTRAL)
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                else signalPalette(role).base,
                modifier = Modifier.size(32.dp)
            )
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
            IronLogSecondaryButton(text = actionLabel, onClick = onAction)
        }
    }
}
