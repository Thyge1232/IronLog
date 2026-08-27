package com.example.mymenuapp.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.ui.theme.SecondaryActionHeight

/**
 * One grammar for a labelled setting: icon, label, optional subtitle, and whatever states or
 * changes the value on the right.
 *
 * Written for the program builder's command-centre rows (PB8) and promoted here when the
 * settings screen needed the same shape (AC3/AC4). It is deliberately shared rather than
 * copied: `CompactTimerButton` existed twice in this repo, one live and one dead with a better
 * comment, and the dead one is the one that got improved.
 *
 * The trailing slot is a slot and not a value type on purpose — these rows end in a chevron, a
 * switch, a number, or a pill depending on what the setting does, and enumerating those in a
 * parameter list would only push each new case into an `if`.
 */
@Composable
internal fun IronLogSettingRow(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onClickLabel: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = SecondaryActionHeight)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        onClickLabel = onClickLabel,
                        onClick = onClick
                    )
                } else Modifier
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        // A Row, not a Box. It was a `Box(contentAlignment = CenterEnd)`, which stacks its
        // children — so the first trailing slot to hold two things (B2's "Never" beside the
        // Backup chevron) drew them on top of each other, and it shipped that way because the
        // row was written and never looked at.
        //
        // Identical for the single-child case every other caller uses: the outer Row already
        // places this at the end, so all either arranges is the vertical centring. The
        // difference is only that a caller passing two composables now gets two composables.
        Row(verticalAlignment = Alignment.CenterVertically) { trailing() }
    }
}