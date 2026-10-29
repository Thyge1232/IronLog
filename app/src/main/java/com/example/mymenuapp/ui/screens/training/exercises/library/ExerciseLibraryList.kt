package com.example.mymenuapp.ui.screens.training.exercises.library

import androidx.compose.foundation.ExperimentalFoundationApi
import com.example.mymenuapp.ui.components.RowEmphasis
import com.example.mymenuapp.ui.components.IronLogOverflowMenu
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.Pencil
import com.composables.icons.lucide.Star
import com.composables.icons.lucide.StarOff
import com.composables.icons.lucide.Lucide
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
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
import com.example.mymenuapp.ui.components.IronLogSelectableRow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.foundation.layout.padding
import kotlin.math.roundToInt
import com.composables.icons.lucide.ChevronRight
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
import androidx.compose.foundation.lazy.LazyListScope

@OptIn(ExperimentalFoundationApi::class)
internal fun LazyListScope.exerciseLibraryGroups(
    uiState: ExerciseLibraryUiState,
    selectedIds: Set<Long>,
    selectionMode: Boolean,
    isBatchAddMode: Boolean,
    viewModel: ExerciseLibraryViewModel,
    onExerciseClick: (Long) -> Unit,
    onEditExerciseClick: (Long) -> Unit
) {
    uiState.groupedExercises.forEach { (muscleGroup, rowItems) ->
        val brandCount = rowItems.sumOf { item ->
            (item as? ExerciseListItem.VariantGroup)?.variants?.size ?: 0
        }
        stickyHeader(key = muscleGroup) {
            MuscleGroupHeader(
                title = muscleGroup.displayName(),
                filteredCount = rowItems.size,
                totalCount = uiState.totalExerciseCountByMuscle[muscleGroup],
                brandCount = brandCount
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
                            e1RmKg = uiState.e1RmByExerciseId[meta.exercise.id],
                            selectionMode = selectionMode,
                            isSelected = selectedIds.contains(meta.exercise.id),
                            isFavorite = uiState.favoriteIds.contains(meta.exercise.id),
                            onToggleFavorite = { viewModel.toggleFavorite(meta.exercise.id) },
                            onEdit = { onEditExerciseClick(meta.exercise.id) },
                            onDelete = { viewModel.requestDelete(meta.exercise.id) },
                            // Langt tryk starter kun multi-select hvor "Add (N)" faktisk tilføjer.
                            onLongClick = if (isBatchAddMode) {
                                { viewModel.startSelectionWithItem(meta.exercise.id) }
                            } else null,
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
                            e1RmKg = item.variants.mapNotNull { uiState.e1RmByExerciseId[it.exercise.id] }.maxOrNull(),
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
    /** Null når langt tryk ikke har en handling (fx browse-mode, hvor "Add (N)" er en no-op). */
    onLongClick: (() -> Unit)?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSingleSelect: Boolean = false,
    variantOf: String? = null,
    /** Tavlen viser e1RM til højre på rækken; null = ingen badge (aldrig løftet). */
    e1RmKg: Double? = null
) {
    val haptic = LocalHapticFeedback.current
    var showRowMenu by remember { mutableStateOf(false) }

    val primaryText = if (variantOf != null) {
        brandDisplayName(meta.exercise.brand).ifBlank { meta.exercise.name }
    } else meta.exercise.name

    val metaLabel = if (variantOf == null) {
        listOfNotNull(
            meta.exercise.equipment?.displayName(),
            brandDisplayName(meta.exercise.brand).takeIf { it.isNotBlank() }
        ).joinToString(" · ").ifEmpty { null }
    } else null

    val rowModifier = if (variantOf != null) {
        modifier.nestedTreeLine(
            indent = 16.dp,
            lineColor = MaterialTheme.colorScheme.outlineVariant
        )
    } else modifier

    if (selectionMode) {
        IronLogSelectableRow(
            selected = isSelected,
            onClick = onClick,
            supportingText = metaLabel,
            role = if (isSingleSelect) Role.RadioButton else Role.Checkbox,
            modifier = rowModifier.padding(horizontal = 4.dp)
        ) { SelectableRowTitle(primaryText, isFavorite) }
        return
    }

    IronLogRow(
        modifier = rowModifier,
        emphasis = if (showRowMenu) RowEmphasis.MenuOpen else RowEmphasis.Normal,
        accentBar = false,
        showDivider = false,
        startPadding = ScreenPadding,
        minHeight = SetRowHeight,
        onClick = onClick,
        onLongClick = onLongClick?.let { callback ->
            {
                haptic.perform(TouchRole.GRAB)
                callback()
            }
        },
        trailing = {
            if (e1RmKg != null) {
                Spacer(Modifier.width(8.dp))
                E1RmBadge(e1RmKg)
            }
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
                            showRowMenu = false
                            onDelete()
                        }
                    )
                }
            }
        }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (isFavorite) {
                Icon(
                    Icons.Default.Star,
                    // LB2: not null — stjernen bærer favorit-tilstand, ikke dekoration.
                    contentDescription = "Favorite",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(FavoriteStarSize)
                )
                Spacer(Modifier.width(4.dp))
            }
            RowTitle(
                primaryText,
                fontWeight = if (variantOf != null) FontWeight.Medium else FontWeight(650)
            )
        }
        if (metaLabel != null) TitleAlignedSubtitle(metaLabel, indented = isFavorite)
    }
}

/** Tallet før enheden, som tavlen: 16/800 på `titleMedium`, enheden i `labelSmall` 12/500 og dæmpet. */
@Composable
private fun E1RmBadge(kg: Double) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = kg.roundToInt().toString(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight(800),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = "e1RM",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
fun MuscleGroupHeader(title: String, filteredCount: Int, totalCount: Int? = null, brandCount: Int = 0) {
    val showSplit = totalCount != null && totalCount != filteredCount
    val unitLabel = remember(filteredCount, totalCount, showSplit) {
        if ((if (showSplit) totalCount!! else filteredCount) == 1) "exercise" else "exercises"
    }
    IronLogGroupHeader(title = title.replace("_", " "), trailing = {
        RowCountBadge(filteredCount)
        Spacer(Modifier.width(4.dp))
        val countLabel = if (showSplit) "/ $totalCount\u00A0$unitLabel" else unitLabel
        RowStatus(if (brandCount > 0) "$countLabel · $brandCount\u00A0brands" else countLabel)
    })
}

private val FavoriteStarSize = 14.dp

@Composable
private fun SelectableRowTitle(text: String, isFavorite: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (isFavorite) {
            Icon(
                Icons.Default.Star,
                contentDescription = "Favorite",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(FavoriteStarSize)
            )
            Spacer(Modifier.width(4.dp))
        }
        Text(text)
    }
}

/** Undertitlen står under titlens kant: skubbes forbi stjernen, når den er der. */
@Composable
private fun TitleAlignedSubtitle(text: String, indented: Boolean) {
    Box(Modifier.padding(start = if (indented) FavoriteStarSize + 4.dp else 0.dp)) {
        RowSubtitle(text)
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
    /** Højeste e1RM blandt brands; null = ingen har løftet. */
    e1RmKg: Double?,
    onClick: () -> Unit
) {
    val equipName = group.equipment?.displayName()
    val brandsPart = if (equipName != null) "${group.variants.size}\u00A0brands · $equipName"
    else "${group.variants.size}\u00A0brands"
    val subtitle = if (selectedCount > 0) "$brandsPart · $selectedCount\u00A0selected" else brandsPart

    if (isSelecting) {
        // Hele rækken åbner brand-sheetet; "N selected" i undertitlen viser delvist valg.
        IronLogSelectableRow(
            selected = selectedCount == group.variants.size,
            onClick = onClick,
            supportingText = subtitle,
            role = if (isSingleSelect) Role.RadioButton else Role.Checkbox,
            modifier = Modifier
                .padding(horizontal = 4.dp)
                .semantics {
                    // Delvist valg læses højt; selected alene siger kun "ikke valgt".
                    if (selectedCount in 1 until group.variants.size) {
                        stateDescription = "$selectedCount of ${group.variants.size} selected"
                    }
                }
        ) { SelectableRowTitle(group.name, isFavorite) }
        return
    }

    IronLogRow(
        modifier = Modifier.fillMaxWidth(),
        accentBar = false,
        showDivider = false,
        startPadding = ScreenPadding,
        minHeight = SetRowHeight,
        onClick = onClick,
        trailing = {
            if (e1RmKg != null) {
                Spacer(Modifier.width(8.dp))
                E1RmBadge(e1RmKg)
            }
            RowTrailingIconButton(
                onClick = onClick,
                icon = Lucide.ChevronRight,
                contentDescription = "Choose brand for ${group.name}"
            )
        }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (isFavorite) {
                Icon(
                    Icons.Default.Star,
                    contentDescription = "Favorite",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(FavoriteStarSize)
                )
                Spacer(Modifier.width(4.dp))
            }
            RowTitle(group.name, fontWeight = FontWeight(650))
        }
        TitleAlignedSubtitle(subtitle, indented = isFavorite)
    }
}
