package com.example.mymenuapp.ui.screens.training.exercises.library

import androidx.compose.foundation.layout.Arrangement
import com.example.mymenuapp.ui.components.IronLogOverflowMenu
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.Pencil
import com.composables.icons.lucide.Star
import com.composables.icons.lucide.StarOff
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Search
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.ui.components.EmptyStateCompact
import com.example.mymenuapp.ui.components.IronLogBottomSheet
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IronLogSelectableRow
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import com.example.mymenuapp.ui.components.displayName
import com.example.mymenuapp.ui.components.fmtInc
import com.example.mymenuapp.ui.theme.HighlightAlpha
import com.example.mymenuapp.ui.theme.PillShape
import com.example.mymenuapp.ui.theme.SheetSectionShape
import androidx.compose.ui.semantics.Role
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.ui.components.IronLogSheetSearchField
import com.example.mymenuapp.ui.components.IronLogSheetSection
import com.example.mymenuapp.ui.components.RowTrailingIconButton
import com.example.mymenuapp.ui.components.scrollAwareFadeEdgesVertical
import com.example.mymenuapp.ui.theme.SheetSectionContainer
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import java.util.Locale

/** "HAMMER_STRENGTH" → "Hammer Strength"; ord med blandet case bevares som brugeren skrev dem. */
internal fun brandDisplayName(brand: String?): String =
    brand.orEmpty()
        .trim()
        .split('_', ' ')
        .filter { it.isNotBlank() }
        .joinToString(" ") { word ->
            if (word.length > 1 && word.none { it.isLowerCase() }) {
                word.lowercase(Locale.ENGLISH).replaceFirstChar { it.uppercase(Locale.ENGLISH) }
            } else {
                word
            }
        }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BrandPickerBottomSheet(
    group: ExerciseListItem.VariantGroup,
    favoriteIds: Set<Long>,
    /** Picking toggler; browsing navigerer. */
    isSelecting: Boolean,
    /** Swap vælger én; batch tilføjer mange. Styrer valgrollen. */
    isSingleSelect: Boolean,
    selectedIds: Set<Long>,
    onSelectVariant: (Long) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onEditVariant: (Long) -> Unit,
    onDeleteVariant: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var query by rememberSaveable { mutableStateOf("") }
    val variants = if (query.isBlank()) {
        group.variants
    } else {
        group.variants.filter { it.exercise.brand?.contains(query.trim(), ignoreCase = true) == true }
    }

    IronLogBottomSheet(
        onDismissRequest = onDismiss,
        header = {
            IronLogSheetHeader(
                onClose = onDismiss,
                subtitle = listOfNotNull(
                    group.equipment?.displayName(),
                    "sets the weight step for this exercise"
                ).joinToString(" · "),
                closeContentDescription = "Close brand picker"
            ) {
                Text(text = "Choose brand")
            }
        },
        footer = {
            IronLogPrimaryButton(
                text = "Done",
                onClick = {
                    haptic.perform(TouchRole.TICK)
                    onDismiss()
                },
                shape = PillShape,
                modifier = Modifier.fillMaxWidth()
            )
        }
    ) {
        Spacer(Modifier.height(12.dp))
        IronLogSheetSearchField(
            value = query,
            onValueChange = { query = it },
            placeholder = "Search brands"
        )
        Spacer(Modifier.height(12.dp))
        if (variants.isEmpty()) {
            EmptyStateCompact(title = "No brands match", icon = Lucide.Search)
        } else {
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
                    items(variants, key = { it.exercise.id }) { variant ->
                        val brandName = brandDisplayName(variant.exercise.brand).ifBlank { "Standard / custom" }
                        val supporting = variant.exercise.equipment?.displayName()
                        val isFav = variant.exercise.id in favoriteIds
                        val isPicked = isSelecting && variant.exercise.id in selectedIds
                        var showBrandMenu by remember { mutableStateOf(false) }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (showBrandMenu) MaterialTheme.colorScheme.primary.copy(alpha = HighlightAlpha)
                                    else Color.Transparent,
                                    SheetSectionShape
                                )
                        ) {
                            IronLogSelectableRow(
                                selected = isPicked,
                                onClick = { onSelectVariant(variant.exercise.id) },
                                supportingText = supporting,
                                role = if (isSingleSelect) Role.RadioButton else Role.Checkbox,
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (isFav) {
                                        Icon(
                                            Icons.Default.Star,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                    }
                                    Text(text = brandName)
                                }
                            }
                            Text(
                                text = "${fmtInc(variant.exercise.preferredIncrementKg)} kg",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.End,
                                maxLines = 1,
                                // "1.25 kg" måler 56,7dp ved fontScale 1,3; 60dp klipper ikke.
                                modifier = Modifier.widthIn(min = 60.dp)
                            )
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
    }
}
