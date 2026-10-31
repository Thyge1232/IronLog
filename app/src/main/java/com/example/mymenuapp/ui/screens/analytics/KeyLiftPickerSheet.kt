package com.example.mymenuapp.ui.screens.analytics

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import com.example.mymenuapp.ui.theme.SelectedOutline
import com.example.mymenuapp.ui.theme.SheetSectionShape
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Star
import com.example.mymenuapp.ui.components.EmptyStateCompact
import com.example.mymenuapp.ui.components.IronLogBottomSheet
import com.example.mymenuapp.ui.components.IronLogSheetFooter
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.ui.components.IronLogSheetSearchField
import com.example.mymenuapp.ui.components.scrollAwareFadeEdgesVertical
import com.example.mymenuapp.ui.theme.SheetContainer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun KeyLiftPickerSheet(
    exercises: List<ExerciseOption>,
    pinnedIds: Set<Long>,
    onTogglePinned: (Long, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val filtered = remember(searchQuery, exercises) {
        if (searchQuery.isBlank()) exercises
        else exercises.filter { it.name.contains(searchQuery, ignoreCase = true) }
    }

    IronLogBottomSheet(
        onDismissRequest = onDismiss,
        header = {
            IronLogSheetHeader(
                onClose = onDismiss,
                icon = Lucide.Star,
                subtitle = "${pinnedIds.size} selected",
                closeContentDescription = "Close key lifts"
            ) {
                Text(
                    text = "Key lifts",
                    modifier = Modifier.semantics { heading() }
                )
            }
        },
        footer = {
            IronLogSheetFooter(
                primaryText = "Done",
                onPrimaryClick = onDismiss
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IronLogSheetSearchField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = "Search exercises"
            )

            if (filtered.isEmpty()) {
                EmptyStateCompact(
                    title = if (searchQuery.isBlank()) {
                        "No exercises in your library yet"
                    } else {
                        "No match for \"$searchQuery\""
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                val listState = rememberLazyListState()
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(max = 480.dp)
                        .scrollAwareFadeEdgesVertical(
                            color = SheetContainer,
                            canScrollUp = listState.canScrollBackward,
                            canScrollDown = listState.canScrollForward
                        ),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filtered, key = { it.id }) { ex ->
                        val isPinned = pinnedIds.contains(ex.id)
                        val haptic = LocalHapticFeedback.current
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .clip(SheetSectionShape)
                                .background(if (isPinned) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                                .then(
                                    if (isPinned) {
                                        Modifier.border(BorderStroke(1.dp, SelectedOutline), SheetSectionShape)
                                    } else {
                                        Modifier
                                    }
                                )
                                .toggleable(
                                    value = isPinned,
                                    role = Role.Checkbox,
                                    onValueChange = { checked ->
                                        haptic.perform(TouchRole.TICK)
                                        onTogglePinned(ex.id, checked)
                                    }
                                )
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .semantics {
                                    stateDescription = if (isPinned) "Pinned" else "Not pinned"
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isPinned,
                                onCheckedChange = null,
                                colors = CheckboxDefaults.colors(
                                    checkedColor = MaterialTheme.colorScheme.primary,
                                    checkmarkColor = MaterialTheme.colorScheme.onPrimary
                                )
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ex.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isPinned) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (ex.brand != null) {
                                    Text(
                                        text = ex.brand,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isPinned) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
