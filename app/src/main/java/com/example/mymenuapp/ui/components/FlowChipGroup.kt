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

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun <T> FlowChipGroup(
    items: ImmutableList<T>,
    selected: Set<T>,
    onSelect: (T) -> Unit,
    multiSelect: Boolean = false,
    modifier: Modifier = Modifier
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.Start),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.Top)
    ) {
        items.forEach { item ->
            val isSelected = selected.contains(item)
            val label = item.toString().replace("_", " ").lowercase().replaceFirstChar { it.uppercase() }
            FilterChip(
                selected = isSelected,
                onClick = { onSelect(item) },
                leadingIcon = if (multiSelect) {
                    {
                        if (isSelected) {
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
                },
                label = { Text(label) },
                colors = ironLogChipColors()
            )
        }
    }
}
