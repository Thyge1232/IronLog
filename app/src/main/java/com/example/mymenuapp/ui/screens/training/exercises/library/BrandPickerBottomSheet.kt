package com.example.mymenuapp.ui.screens.training.exercises.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.example.mymenuapp.ui.theme.HighlightAlpha
import com.example.mymenuapp.ui.components.IronLogOverflowMenu
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.Pencil
import com.composables.icons.lucide.Star
import com.composables.icons.lucide.StarOff
import com.composables.icons.lucide.Tag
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
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.ui.components.IronLogBottomSheet
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.ui.components.IronLogSheetSection
import com.example.mymenuapp.ui.components.RowTrailingIconButton
import com.example.mymenuapp.ui.components.scrollAwareFadeEdgesVertical
import com.example.mymenuapp.ui.theme.PrimaryActionHeight
import com.example.mymenuapp.ui.theme.SheetSectionContainer
import com.example.mymenuapp.ui.theme.SheetSectionShape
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

    IronLogBottomSheet(
        onDismissRequest = onDismiss,
        header = {
            IronLogSheetHeader(
                onClose = onDismiss,
                icon = Lucide.Tag,
                closeContentDescription = "Close brand picker"
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "Choose brand")
                    Text(
                        text = group.name,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    ) {
        Spacer(Modifier.height(12.dp))
        val listState = rememberLazyListState()
        IronLogSheetSection(title = null) {
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .scrollAwareFadeEdgesVertical(
                        color = SheetSectionContainer,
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
                        shape = SheetSectionShape,
                        color = when {
                            showBrandMenu -> MaterialTheme.colorScheme.primary.copy(alpha = HighlightAlpha)
                                .compositeOver(SheetSectionContainer)
                            isPicked -> MaterialTheme.colorScheme.primaryContainer
                            else -> Color.Transparent
                        },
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
                                        text = { Text(if (isFav) "Remove favorite" else "Add favorite") },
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
                                        text = { Text("Edit exercise") },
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
                                                "Delete exercise",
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
        Spacer(Modifier.navigationBarsPadding().height(8.dp))
    }
}
