package com.example.mymenuapp.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun <T> FlowChipGroup(
    items: ImmutableList<T>,
    selected: Set<T>,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    /** DS-004: flervalg = 8 dp + flueben, enkeltvalg = pill uden (docs/redesign/owner_decisions.md #126.4). */
    multiSelect: Boolean = false,
    maxVisibleRows: Int = Int.MAX_VALUE,
    label: (T) -> String = { it.toString().replace("_", " ").lowercase(Locale.ENGLISH).replaceFirstChar { c -> c.uppercase(Locale.ENGLISH) } }
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val effectiveMaxLines = if (expanded) Int.MAX_VALUE else maxVisibleRows

    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.Start),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.Top),
        maxLines = effectiveMaxLines
    ) {
        items.forEach { item ->
            val isSelected = selected.contains(item)

            IronLogFilterChip(
                selected = isSelected,
                onClick = { onSelect(item) },
                label = { Text(label(item)) },
                multiSelect = multiSelect
            )
        }
        if (maxVisibleRows < Int.MAX_VALUE) {
            val hiddenCount = (items.size - maxVisibleRows * 3).coerceAtLeast(0)
            val expandLabel = if (hiddenCount > 0) "Show all (+$hiddenCount)" else "Show more"
            IronLogFilterChip(
                selected = expanded,
                onClick = { expanded = !expanded },
                label = { Text(if (expanded) "Show less" else expandLabel) }
            )
        }
    }
}
