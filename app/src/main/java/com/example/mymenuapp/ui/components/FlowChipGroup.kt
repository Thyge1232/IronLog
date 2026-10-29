package com.example.mymenuapp.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import java.util.Locale

@Composable
internal fun <T> FlowChipGroup(
    items: ImmutableList<T>,
    selected: Set<T>,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    label: (T) -> String = { it.toString().replace("_", " ").lowercase().replaceFirstChar { c -> c.uppercase(Locale.ENGLISH) } }
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.Start),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.Top)
    ) {
        items.forEach { item ->
            val isSelected = selected.contains(item)

            IronLogFilterChip(
                selected = isSelected,
                onClick = { onSelect(item) },
                label = { Text(label(item)) }
            )
        }
    }
}
