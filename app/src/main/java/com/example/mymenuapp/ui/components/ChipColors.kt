// Efter (korrigeret)
package com.example.mymenuapp.ui.components
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ChipColors
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableChipColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.ui.theme.CardHairline

@Composable
internal fun ironLogChipColors(): SelectableChipColors =
    FilterChipDefaults.filterChipColors(
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
        selectedTrailingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
    )

// Efter: ChipColors.kt
// Efter: ui/components/ChipColors.kt — IronLogFilterChip
@Composable
internal fun IronLogFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    multiSelect: Boolean = false,
    leadingIcon: @Composable (() -> Unit)? = null
) {
    // ROLLBACK AI-3-SCOPED (owner device decision): single-select chips carry NO
    // auto-marker again — the global circle+dot read as noise on single-only screens
    // (library muscle/equipment filters, analytics period, increment, brand, AI
    // period/language/granularity). U24 restored to its original wording: single-select
    // groups have NO leadingIcon; the circle+dot stays ONLY on rows (SelectionIndicator,
    // U3). Multi-select keeps its square+check (U24 requirement), drawn HERE when the
    // caller supplies no leadingIcon, so it works whether FlowChipGroup delegates
    // multiSelect or draws the marker inline. A caller-supplied leadingIcon (e.g.
    // CalendarMonth on "Custom") still wins verbatim. `multiSelect` param kept on
    // purpose — do not remove it (FlowChipGroup forwards it).
    val resolvedLeading: (@Composable () -> Unit)? = leadingIcon ?: if (multiSelect) {
        {
            if (selected) {
                Icon(Icons.Default.Check, null, Modifier.size(18.dp))
            } else {
                Box(
                    Modifier
                        .size(18.dp)
                        .border(2.dp, MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.shapes.small)
                )
            }
        }
    } else {
        null
    }
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = label,
        modifier = modifier,
        leadingIcon = resolvedLeading,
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
