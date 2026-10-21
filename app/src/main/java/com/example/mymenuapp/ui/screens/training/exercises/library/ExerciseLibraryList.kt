package com.example.mymenuapp.ui.screens.training.exercises.library

import androidx.compose.foundation.ExperimentalFoundationApi
import com.example.mymenuapp.ui.components.RowEmphasis
import com.example.mymenuapp.ui.components.IronLogOverflowMenu
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.Pencil
import com.composables.icons.lucide.Star
import com.composables.icons.lucide.StarOff
import com.composables.icons.lucide.Lucide
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.data.local.ExerciseDao
import com.example.mymenuapp.ui.components.IronLogGroupHeader
import com.example.mymenuapp.ui.components.displayName
import com.example.mymenuapp.ui.components.GroupedCardItem
import com.example.mymenuapp.ui.components.IronLogRow
import com.example.mymenuapp.ui.components.RowCountBadge
import com.example.mymenuapp.ui.components.RowStatus
import com.example.mymenuapp.ui.components.RowSubtitle
import com.example.mymenuapp.ui.components.RowTitle
import com.example.mymenuapp.ui.components.RowTrailingIconButton
import com.example.mymenuapp.ui.components.nestedTreeLine
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SetRowHeight
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import java.util.Locale
import androidx.compose.foundation.lazy.LazyListScope

@OptIn(ExperimentalFoundationApi::class)
internal fun LazyListScope.exerciseLibraryGroups(
    uiState: ExerciseLibraryUiState,
    selectedIds: Set<Long>,
    selectionMode: Boolean,
    isBatchAddMode: Boolean,
    viewModel: ExerciseLibraryViewModel,
    onExerciseClick: (Long) -> Unit,
    onEditExerciseClick: ((Long) -> Unit)?
) {
    uiState.groupedExercises.forEach { (muscleGroup, rowItems) ->
        val totalCount = rowItems.sumOf { item ->
            when (item) {
                is ExerciseListItem.Single -> 1
                is ExerciseListItem.VariantGroup -> item.variants.size
            }
        }
        stickyHeader(key = muscleGroup) {
            MuscleGroupHeader(
                title = muscleGroup.displayName(),
                filteredCount = totalCount,
                totalCount = uiState.totalExerciseCountByMuscle[muscleGroup]
            )
        }
        itemsIndexed(
            items = rowItems,
            key = { _, item ->
                when (item) {
                    is ExerciseListItem.Single -> "${muscleGroup.name}_${item.meta.exercise.id}"
                    is ExerciseListItem.VariantGroup -> "${muscleGroup.name}_${item.groupKey}"
                }
            }
        ) { index, item ->
            GroupedCardItem(index = index, count = rowItems.size, modifier = Modifier.animateItem()) {
                when (item) {
                    is ExerciseListItem.Single -> {
                        val meta = item.meta
                        ExerciseLibraryRow(
                            meta = meta,
                            selectionMode = selectionMode,
                            isSelected = selectedIds.contains(meta.exercise.id),
                            isFavorite = uiState.favoriteIds.contains(meta.exercise.id),
                            onToggleFavorite = { viewModel.toggleFavorite(meta.exercise.id) },
                            onEdit = { onEditExerciseClick?.invoke(meta.exercise.id) ?: onExerciseClick(meta.exercise.id) },
                            onDelete = { viewModel.requestDelete(meta.exercise.id) },
                            onLongClick = {
                                if (!selectionMode && !isBatchAddMode) {
                                    viewModel.startSelectionWithItem(meta.exercise.id)
                                }
                            },
                            onClick = {
                                if (isBatchAddMode || selectionMode) {
                                    viewModel.toggleExerciseSelection(meta.exercise.id)
                                } else {
                                    onExerciseClick(meta.exercise.id)
                                }
                            }
                        )
                    }
                    is ExerciseListItem.VariantGroup -> {
                        val groupIsFavorite = item.variants.any { uiState.favoriteIds.contains(it.exercise.id) }
                        FlatVariantGroupRow(
                            group = item,
                            isFavorite = groupIsFavorite,
                            selectedCount = item.variants.count {
                                selectedIds.contains(it.exercise.id)
                            },
                            isSelecting = isBatchAddMode || selectionMode,
                            isSingleSelect = false,
                            onClick = { viewModel.openBrandPicker(item) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ExerciseLibraryRow(
    meta: ExerciseDao.ExerciseWithMeta,
    selectionMode: Boolean,
    isSelected: Boolean,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onLongClick: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSingleSelect: Boolean = false,
    variantOf: String? = null
) {
    val haptic = LocalHapticFeedback.current
    var showRowMenu by remember { mutableStateOf(false) }

    val primaryText = if (variantOf != null) {
        meta.exercise.brand?.trim()?.takeIf { it.isNotBlank() } ?: meta.exercise.name
    } else meta.exercise.name

    val metaLabel = if (variantOf == null) {
        meta.exercise.equipment?.let { equip ->
            val equipName =
                equip.name.replace("_", " ").lowercase().replaceFirstChar { c -> c.uppercase(Locale.ENGLISH) }
            buildString {
                append(equipName)
                meta.exercise.brand?.takeIf { it.isNotBlank() }
                    ?.let { brand -> append(" · $brand") }
            }
        }
    } else null

    val rowModifier = if (variantOf != null) {
        modifier.nestedTreeLine(
            indent = 16.dp,
            lineColor = MaterialTheme.colorScheme.outlineVariant
        )
    } else modifier

    IronLogRow(
        modifier = rowModifier,
        emphasis = if (showRowMenu) RowEmphasis.Focused else RowEmphasis.Normal,
        accentBar = false,
        showDivider = false,
        startPadding = ScreenPadding,
        minHeight = SetRowHeight,
        onClick = onClick,
        onLongClick = { haptic.perform(TouchRole.GRAB); onLongClick() },
        leading = {
            if (selectionMode) {
                SelectionIndicator(isSelected = isSelected, isSingleSelect = isSingleSelect)
                Spacer(Modifier.width(12.dp))
            }
        },
        trailing = {
            if (!selectionMode) {
                Box {
                    RowTrailingIconButton(
                        onClick = { showRowMenu = true },
                        icon = Icons.Default.MoreVert,
                        contentDescription = "More options for ${meta.exercise.name}"
                    )
                    IronLogOverflowMenu(
                        expanded = showRowMenu,
                        onDismissRequest = { showRowMenu = false },
                        header = meta.exercise.name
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
                                showRowMenu = false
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
                                showRowMenu = false
                                onEdit()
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
                                showRowMenu = false
                                onDelete()
                            }
                        )
                    }
                }
            }
        }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (isFavorite) {
                Icon(
                    Icons.Default.Star,
                    // LB2: not null — stjernen bærer favorit-tilstand, ikke dekoration.
                    contentDescription = "Favourite",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(4.dp))
            }
            RowTitle(
                primaryText,
                fontWeight = if (variantOf != null) FontWeight.Medium else FontWeight.Bold
            )
        }
        if (metaLabel != null) RowSubtitle(metaLabel)
    }
}

@Composable
fun MuscleGroupHeader(title: String, filteredCount: Int, totalCount: Int? = null) {
    val showSplit = totalCount != null && totalCount != filteredCount
    val unitLabel = remember(filteredCount, totalCount, showSplit) {
        if ((if (showSplit) totalCount!! else filteredCount) == 1) "exercise" else "exercises"
    }
    IronLogGroupHeader(title = title.replace("_", " "), trailing = {
        RowCountBadge(filteredCount)
        Spacer(Modifier.width(4.dp))
        // #12: prose → Inter (RowStatus), ikke mono (RowMeta).
        RowStatus(if (showSplit) "/ $totalCount\u00A0$unitLabel" else unitLabel)
    })
}

/** @param isPartial nogle men ikke alle brands i gruppen er valgt (tegnes som streg). Ignoreres ved [isSingleSelect]. */
@Composable
internal fun SelectionIndicator(
    isSelected: Boolean,
    isSingleSelect: Boolean,
    isPartial: Boolean = false,
) {
    if (!isSingleSelect && isPartial && !isSelected) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .background(
                    MaterialTheme.colorScheme.primaryContainer,
                    MaterialTheme.shapes.small
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(width = 10.dp, height = 2.dp)
                    .background(MaterialTheme.colorScheme.onPrimaryContainer)
            )
        }
        return
    }
    if (isSingleSelect) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .border(
                    width = 2.dp,
                    color = if (isSelected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                )
            }
        }
    } else {
        if (isSelected) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .background(
                        MaterialTheme.colorScheme.primaryContainer,
                        MaterialTheme.shapes.small
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(14.dp)
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .border(
                        2.dp,
                        MaterialTheme.colorScheme.onSurfaceVariant,
                        MaterialTheme.shapes.small
                    )
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FlatVariantGroupRow(
    group: ExerciseListItem.VariantGroup,
    isFavorite: Boolean,
    /** Antal valgte brands — rækken er eneste synlige spor af valget, når brand-sheetet lukker. */
    selectedCount: Int,
    /** Picking rather than browsing — the row then carries an indicator like every other row. */
    isSelecting: Boolean,
    isSingleSelect: Boolean,
    onClick: () -> Unit
) {
    val equipName = group.equipment?.name?.replace("_", " ")?.lowercase()?.replaceFirstChar { it.uppercase(Locale.ENGLISH) }
    val brandsPart = if (equipName != null) "$equipName · ${group.variants.size}\u00A0brands"
    else "${group.variants.size}\u00A0brands"
    val subtitle = if (selectedCount > 0) "$brandsPart · $selectedCount\u00A0selected" else brandsPart

    IronLogRow(
        modifier = Modifier.fillMaxWidth(),
        accentBar = false,
        showDivider = false,
        startPadding = ScreenPadding,
        minHeight = SetRowHeight,
        onClick = onClick,
        leading = if (isSelecting) {
            {
                // Tilstand, ikke separat kontrol: hele rækken åbner brand-sheetet; tom slot lignede "kan ikke vælges".
                SelectionIndicator(
                    isSelected = selectedCount == group.variants.size,
                    isSingleSelect = isSingleSelect,
                    isPartial = selectedCount > 0
                )
                Spacer(Modifier.width(12.dp))
            }
        } else null,
        trailing = {
            RowTrailingIconButton(
                onClick = onClick,
                icon = Icons.Default.MoreVert,
                contentDescription = "Options"
            )
        }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (isFavorite) {
                Icon(
                    Icons.Default.Star,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(4.dp))
            }
            RowTitle(group.name, fontWeight = FontWeight.Bold)
        }
        RowSubtitle(subtitle)
    }
}
