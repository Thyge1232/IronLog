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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.data.local.ExerciseDao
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
import kotlin.math.roundToInt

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

/** Arket vælger eller åbner historikken; teksten må ikke love en handling, rækketrykket ikke gør (UX-043). */
internal fun brandPickerModeHint(isSingleSelect: Boolean, isSelecting: Boolean): String = when {
    isSingleSelect -> "tap a brand to choose it"
    isSelecting -> "tap one or more brands"
    else -> "tap a brand to see its history"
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
    onDismiss: () -> Unit,
    /** Bedste e1RM pr. øvelse; vises pr. brand når den findes. */
    e1RmByExerciseId: Map<Long, Double> = emptyMap()
) {
    val haptic = LocalHapticFeedback.current
    var query by rememberSaveable { mutableStateOf("") }
    val (variants, favorites, others) = remember(group.variants, query, favoriteIds) {
        val filtered = if (query.isBlank()) {
            group.variants
        } else {
            val trimmed = query.trim()
            group.variants.filter {
                brandDisplayName(it.exercise.brand).contains(trimmed, ignoreCase = true)
            }
        }
        val (favs, rest) = filtered.partition { it.exercise.id in favoriteIds }
        Triple(filtered, favs, rest)
    }

    val modeHint = brandPickerModeHint(isSingleSelect = isSingleSelect, isSelecting = isSelecting)

    IronLogBottomSheet(
        onDismissRequest = onDismiss,
        header = {
            IronLogSheetHeader(
                onClose = onDismiss,
                subtitle = listOfNotNull(group.equipment?.displayName(), modeHint).joinToString(" · "),
                closeContentDescription = "Close brand picker"
            ) {
                Text(text = group.name)
            }
        },
        // Browsing navigerer ved tryk; kun valgtilstand har noget at bekræfte.
        footer = if (isSelecting) {
            {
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
        } else null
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
                    contentPadding = PaddingValues(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .scrollAwareFadeEdgesVertical(
                            color = SheetSectionContainer,
                            canScrollUp = { listState.canScrollBackward },
                            canScrollDown = { listState.canScrollForward }
                        )
                ) {
                    if (favorites.isNotEmpty()) {
                        item(key = "favorites_header") { BrandSectionLabel("FAVORITES") }
                        items(favorites, key = { it.exercise.id }) { variant ->
                            BrandVariantRow(
                                variant = variant,
                                isFavorite = true,
                                isPicked = isSelecting && variant.exercise.id in selectedIds,
                                isSelecting = isSelecting,
                                isSingleSelect = isSingleSelect,
                                e1RmKg = e1RmByExerciseId[variant.exercise.id],
                                onSelect = { onSelectVariant(variant.exercise.id) },
                                onToggleFavorite = { onToggleFavorite(variant.exercise.id) },
                                onEdit = { onEditVariant(variant.exercise.id) },
                                onDelete = { onDeleteVariant(variant.exercise.id) }
                            )
                        }
                    }
                    if (others.isNotEmpty()) {
                        item(key = "all_brands_header") { BrandSectionLabel("ALL BRANDS") }
                        items(others, key = { it.exercise.id }) { variant ->
                            BrandVariantRow(
                                variant = variant,
                                isFavorite = false,
                                isPicked = isSelecting && variant.exercise.id in selectedIds,
                                isSelecting = isSelecting,
                                isSingleSelect = isSingleSelect,
                                e1RmKg = e1RmByExerciseId[variant.exercise.id],
                                onSelect = { onSelectVariant(variant.exercise.id) },
                                onToggleFavorite = { onToggleFavorite(variant.exercise.id) },
                                onEdit = { onEditVariant(variant.exercise.id) },
                                onDelete = { onDeleteVariant(variant.exercise.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BrandSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 4.dp)
    )
}

@Composable
private fun BrandVariantRow(
    variant: ExerciseDao.ExerciseWithMeta,
    isFavorite: Boolean,
    isPicked: Boolean,
    isSelecting: Boolean,
    isSingleSelect: Boolean,
    e1RmKg: Double?,
    onSelect: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var showBrandMenu by remember { mutableStateOf(false) }
    val brandName = brandDisplayName(variant.exercise.brand).ifBlank { "No brand" }
    val step = "Weight step ${fmtInc(variant.exercise.preferredIncrementKg)}\u00A0kg"
    val supporting = if (e1RmKg != null) "$step · ${e1RmKg.roundToInt()}\u00A0kg e1RM" else step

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
        // Hele rækken vælger; kun overflow-knappen har sin egen handling.
        IronLogSelectableRow(
            selected = isPicked,
            onClick = onSelect,
            supportingText = supporting,
            role = if (isSelecting) {
                if (isSingleSelect) Role.RadioButton else Role.Checkbox
            } else {
                Role.Button
            },
            modifier = Modifier.weight(1f)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isFavorite) {
                    Icon(
                        Icons.Default.Star,
                        contentDescription = "Favorite",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(text = brandName)
            }
        }
        Box {
            RowTrailingIconButton(
                onClick = { showBrandMenu = true },
                icon = Icons.Default.MoreVert,
                contentDescription = "More options for $brandName"
            )
            IronLogOverflowMenu(
                expanded = showBrandMenu,
                onDismissRequest = { showBrandMenu = false },
                header = brandName
            ) {
                DropdownMenuItem(
                    text = { Text(if (isFavorite) "Remove favorite" else "Add favorite") },
                    leadingIcon = {
                        Icon(
                            imageVector = if (isFavorite) Lucide.StarOff else Lucide.Star,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    onClick = {
                        haptic.perform(if (isFavorite) TouchRole.TOGGLE_OFF else TouchRole.TOGGLE_ON)
                        showBrandMenu = false
                        onToggleFavorite()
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
                        onEdit()
                    }
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            "Delete exercise",
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight(650)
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
                        onDelete()
                    }
                )
            }
        }
    }
}
