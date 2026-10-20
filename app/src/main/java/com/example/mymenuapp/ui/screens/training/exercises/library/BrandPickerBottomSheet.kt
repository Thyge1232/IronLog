package com.example.mymenuapp.ui.screens.training.exercises.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.graphics.compositeOver
import com.example.mymenuapp.ui.theme.HighlightAlpha
import com.example.mymenuapp.ui.components.IronLogOverflowMenu
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.Pencil
import com.composables.icons.lucide.Star
import com.composables.icons.lucide.StarOff
import com.composables.icons.lucide.Lucide
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.ui.components.RowTrailingIconButton
import com.example.mymenuapp.ui.components.scrollAwareFadeEdgesVertical
import com.example.mymenuapp.ui.theme.PrimaryActionHeight
import com.example.mymenuapp.ui.theme.SheetPadding
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BrandPickerBottomSheet(
    group: ExerciseListItem.VariantGroup,
    favoriteIds: Set<Long>,
    /** Picking for a program or a swap rather than browsing — the sheet then toggles, not navigates. */
    isSelecting: Boolean,
    /** Swap replaces one exercise; batch-add collects many. Drives radio vs checkbox. */
    isSingleSelect: Boolean,
    selectedIds: Set<Long>,
    onSelectVariant: (Long) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onEditVariant: (Long) -> Unit,
    onDeleteVariant: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SheetPadding)
                .padding(bottom = 16.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = group.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f).semantics { heading() }
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Close brand picker",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            val listState = rememberLazyListState()
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .scrollAwareFadeEdgesVertical(
                        color = MaterialTheme.colorScheme.surface,
                        canScrollUp = listState.canScrollBackward,
                        canScrollDown = listState.canScrollForward
                    )
            ) {
                items(group.variants, key = { it.exercise.id }) { variant ->
                    val brandName = variant.exercise.brand?.ifBlank { "Standard / Custom" } ?: "Standard / Custom"
                    val isFav = variant.exercise.id in favoriteIds
                    val isPicked = isSelecting && variant.exercise.id in selectedIds
                    var showBrandMenu by remember { mutableStateOf(false) }

                    Surface(
                        onClick = {
                            haptic.perform(TouchRole.TICK)
                            onSelectVariant(variant.exercise.id)
                        },
                        shape = MaterialTheme.shapes.medium,
                        color = if (showBrandMenu) MaterialTheme.colorScheme.primary.copy(alpha = HighlightAlpha)
                            .compositeOver(MaterialTheme.colorScheme.surfaceContainerHigh)
                        else if (isPicked) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(PrimaryActionHeight)
                            .semantics {
                                stateDescription = if (isPicked) "Selected" else "Not selected"
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = 16.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                if (isSelecting) {
                                    // The same indicator the muscle-filter sheet and the exercise
                                    // rows use, rather than a third way of drawing a tick.
                                    SelectionIndicator(
                                        isSelected = isPicked,
                                        isSingleSelect = isSingleSelect
                                    )
                                    Spacer(Modifier.width(12.dp))
                                }
                                if (isFav) {
                                    Icon(
                                        Icons.Default.Star,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                }
                                Text(
                                    text = brandName,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isPicked) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            }

                            Box {
                                RowTrailingIconButton(
                                    onClick = { showBrandMenu = true },
                                    icon = Icons.Default.MoreVert,
                                    contentDescription = "Brand options"
                                )
                                IronLogOverflowMenu(
                                    expanded = showBrandMenu,
                                    onDismissRequest = { showBrandMenu = false },
                                    header = brandName
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(if (isFav) "Remove Favorite" else "Add Favorite") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = if (isFav) Lucide.StarOff else Lucide.Star,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        },
                                        onClick = {
                                            haptic.perform(if (isFav) TouchRole.TOGGLE_OFF else TouchRole.TOGGLE_ON)
                                            showBrandMenu = false
                                            onToggleFavorite(variant.exercise.id)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Edit Exercise") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Lucide.Pencil,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurface
                                            )
                                        },
                                        onClick = {
                                            showBrandMenu = false
                                            onDismiss()
                                            onEditVariant(variant.exercise.id)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                "Delete Exercise",
                                                color = MaterialTheme.colorScheme.error,
                                                fontWeight = FontWeight.Bold
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Lucide.Trash2,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        },
                                        onClick = {
                                            showBrandMenu = false
                                            onDismiss()
                                            onDeleteVariant(variant.exercise.id)
                                        }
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
