package com.example.mymenuapp.ui.screens.analytics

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
import com.example.mymenuapp.ui.components.equipmentBrandText
import com.example.mymenuapp.ui.screens.training.exercises.library.brandDisplayName
import com.example.mymenuapp.ui.components.IronLogBottomSheet
import com.example.mymenuapp.ui.components.IronLogSelectableRow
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
    val filtered = remember(searchQuery, exercises, pinnedIds) {
        val matches = if (searchQuery.isBlank()) exercises
        else exercises.filter { it.name.contains(searchQuery, ignoreCase = true) }
        matches.sortedByDescending { pinnedIds.contains(it.id) }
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
                            canScrollUp = { listState.canScrollBackward },
                            canScrollDown = { listState.canScrollForward }
                        ),
                    // design-rules:allow GRID-4dp — 6dp compact picker list gap
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filtered, key = { it.id }) { ex ->
                        val isPinned = pinnedIds.contains(ex.id)
                        val subtitle = equipmentBrandText(ex.equipment, brandDisplayName(ex.brand))
                        IronLogSelectableRow(
                            selected = isPinned,
                            onClick = { onTogglePinned(ex.id, !isPinned) },
                            role = Role.Checkbox,
                            supportingText = subtitle,
                            modifier = Modifier.semantics {
                                stateDescription = if (isPinned) "Pinned" else "Not pinned"
                            }
                        ) {
                            Text(
                                text = ex.name,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
