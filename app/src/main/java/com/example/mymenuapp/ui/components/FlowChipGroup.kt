package com.example.mymenuapp.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList

// Efter: FlowChipGroup.kt
@Composable
internal fun <T> FlowChipGroup(
    items: ImmutableList<T>,
    selected: Set<T>,
    onSelect: (T) -> Unit,
    multiSelect: Boolean = false,
    modifier: Modifier = Modifier,
    // K27 + K31: label override so enum-driven groups can show curated UI text
    // (e.g. MetricType.Program_CTX -> "Program Context") instead of the raw
    // toString() transform. Default preserves every existing call-site's output.
    label: (T) -> String = { it.toString().replace("_", " ").lowercase().replaceFirstChar { c -> c.uppercase() } }
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.Start),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.Top)
    ) {
        items.forEach { item ->
            val isSelected = selected.contains(item)
            // Cardinality marker now lives in IronLogFilterChip (single source);
            // FlowChipGroup only forwards multiSelect + the curated label.
            IronLogFilterChip(
                selected = isSelected,
                onClick = { onSelect(item) },
                multiSelect = multiSelect,
                label = { Text(label(item)) }
            )
        }
    }
}
