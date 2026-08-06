package com.example.mymenuapp.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ChipColors
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.ui.theme.ChipMinHeight

@Composable
internal fun ironLogChipColors(): SelectableChipColors =
    FilterChipDefaults.filterChipColors(
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
        selectedTrailingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
    )



@Composable
internal fun IronLogFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    multiSelect: Boolean = false,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null
) {
    val resolvedLeading: (@Composable () -> Unit)? = leadingIcon ?: if (selected) {
        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
    } else null

    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            // #ID 8: Tvinger 100% vertikal midter-justering af tekst-labelen
            Box(contentAlignment = Alignment.Center) {
                label()
            }
        },
        modifier = modifier.heightIn(min = ChipMinHeight),
        leadingIcon = resolvedLeading,
        trailingIcon = trailingIcon,
        shape = RoundedCornerShape(50),
        colors = ironLogChipColors(),
        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    )
}

@Composable
internal fun ironLogAssistChipColors(): ChipColors =
    AssistChipDefaults.assistChipColors(
        containerColor = MaterialTheme.colorScheme.primaryContainer,
        labelColor = MaterialTheme.colorScheme.onPrimaryContainer,
        trailingIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer
    )

@Composable
internal fun IronLogRemovableChip(
    label: String,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    subLabel: String? = null
) {
    IronLogFilterChip(
        selected = true,
        onClick = onRemove,
        // A#1/B#5: hele chippen er delete-target (se [ANTAGELSE BRUDT]);
        // 48dp min-højde via eksisterende token.
        modifier = modifier.heightIn(min = ChipMinHeight),
        label = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = label)
                if (!subLabel.isNullOrEmpty()) {
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = subLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.6f)
                    )
                }
            }
        },
        trailingIcon = {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Remove $label",
                modifier = Modifier.size(20.dp)
            )
        }
    )
}

@Composable
internal fun ironLogAssistChipOutlineColors(): ChipColors =
    AssistChipDefaults.assistChipColors(
        containerColor = Color.Transparent,
        labelColor = MaterialTheme.colorScheme.primary,
        leadingIconContentColor = MaterialTheme.colorScheme.primary,
        trailingIconContentColor = MaterialTheme.colorScheme.primary
    )
