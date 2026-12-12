package com.example.mymenuapp.ui.screens.training.exercises.library

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.EllipsisVertical
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Pencil
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.Star
import com.composables.icons.lucide.StarOff
import com.composables.icons.lucide.Trash2
import com.example.mymenuapp.data.local.ExerciseDao
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.ui.components.GroupedCardItem
import com.example.mymenuapp.ui.components.IronLogGroupHeader
import com.example.mymenuapp.ui.components.IronLogOverflowMenu
import com.example.mymenuapp.ui.components.IronLogRow
import com.example.mymenuapp.ui.components.RowCountBadge
import com.example.mymenuapp.ui.components.RowEmphasis
import com.example.mymenuapp.ui.components.RowStatus
import com.example.mymenuapp.ui.components.RowSubtitle
import com.example.mymenuapp.ui.components.RowTrailingIconButton
import com.example.mymenuapp.ui.components.displayName
import com.example.mymenuapp.ui.components.nestedTreeLine
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SetRowHeight
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform

@OptIn(ExperimentalFoundationApi::class)
internal fun LazyListScope.exerciseLibraryGroups(
    uiState: ExerciseLibraryUiState,
    selectedIds: Set<Long>,
    selectionMode: Boolean,
    isBatchAddMode: Boolean,
    viewModel: ExerciseLibraryViewModel,
    onOpenDetail: (Long) -> Unit,
    onEditExerciseClick: (Long) -> Unit
) {
    uiState.groupedExercises.forEach { (muscleGroup, rowItems) ->
        val brandCount = rowItems.sumOf { item ->
            (item as? ExerciseListItem.VariantGroup)?.variants?.size ?: 0
        }
        val hasFilter = uiState.hasActiveFilter()
        stickyHeader(key = muscleGroup, contentType = "header") {
            MuscleGroupHeader(
                title = muscleGroup.displayName(),
                filteredCount = rowItems.size,
                // Uden filter er hele gruppen vist; "/N" ville gentage rækketallet med en anden enhed (UI-010).
                totalCount = if (hasFilter) uiState.totalExerciseCountByMuscle[muscleGroup] else null,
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
            },
            contentType = { _, item ->
                when (item) {
                    is ExerciseListItem.Single -> "single"
                    is ExerciseListItem.VariantGroup -> "variant_group"
                }
            }
        ) { index, item ->
            GroupedCardItem(index = index, count = rowItems.size, modifier = Modifier.animateItem()) {
                when (item) {
                    is ExerciseListItem.Single -> {
                        val meta = item.meta
                        val supportsBrand = meta.exercise.equipment == EquipmentType.MACHINE ||
                            meta.exercise.equipment == EquipmentType.CABLE
                        ExerciseLibraryRow(
                            meta = meta,
                            selectionMode = selectionMode,
                            isSelected = selectedIds.contains(meta.exercise.id),
                            isFavorite = uiState.favoriteIds.contains(meta.exercise.id),
                            onToggleFavorite = { viewModel.toggleFavorite(meta.exercise.id) },
                            onEdit = { onEditExerciseClick(meta.exercise.id) },
                            onDelete = { viewModel.deleteExercise(meta.exercise.id) },
                            onAddBrandVariant = if (supportsBrand) {
                                { viewModel.openBrandPickerForSingle(meta) }
                            } else null,
                            // Langt tryk starter kun multi-select hvor "Add (N)" faktisk tilføjer.
                            onLongClick = if (isBatchAddMode) {
                                { viewModel.startSelectionWithItem(meta.exercise.id) }
                            } else null,
                            onClick = {
                                if (isBatchAddMode || selectionMode) {
                                    viewModel.toggleExerciseSelection(meta.exercise.id)
                                } else {
                                    onOpenDetail(meta.exercise.id)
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
    /** Null når langt tryk ikke har en handling (fx browse-mode, hvor "Add (N)" er en no-op). */
    onLongClick: (() -> Unit)?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSingleSelect: Boolean = false,
    variantOf: String? = null,
    onAddBrandVariant: (() -> Unit)? = null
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
        GroupedSelectableRow(
            selected = isSelected,
            onClick = onClick,
            supportingText = metaLabel,
            role = if (isSingleSelect) Role.RadioButton else Role.Checkbox,
            modifier = rowModifier
        ) {
            ExerciseTitleWithFavorite(
                text = primaryText,
                isFavorite = isFavorite,
                fontWeight = if (variantOf != null) FontWeight.Medium else FontWeight(650)
            )
        }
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
            Box {
                RowTrailingIconButton(
                    onClick = { showRowMenu = true },
                    icon = Lucide.EllipsisVertical,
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
                    if (onAddBrandVariant != null) {
                        DropdownMenuItem(
                            text = { Text("Add brand variant") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Lucide.Plus,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            onClick = {
                                showRowMenu = false
                                onAddBrandVariant()
                            }
                        )
                    }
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
        ExerciseTitleWithFavorite(
            text = primaryText,
            isFavorite = isFavorite,
            fontWeight = if (variantOf != null) FontWeight.Medium else FontWeight(650)
        )
        if (metaLabel != null) RowSubtitle(metaLabel)
    }
}

@Composable
fun MuscleGroupHeader(title: String, filteredCount: Int, totalCount: Int? = null, brandCount: Int = 0) {
    IronLogGroupHeader(title = title.replace("_", " "), trailing = {
        RowCountBadge(filteredCount)
        Spacer(Modifier.width(4.dp))
        RowStatus(
            muscleGroupCountStatus(
                rows = filteredCount,
                totalRows = totalCount,
                brandCount = brandCount
            )
        )
    })
}

/** "/N" hører kun til et filtreret resultat; uden filter er rækketallet hele sandheden (UI-010). */
internal fun ExerciseLibraryUiState.hasActiveFilter(): Boolean =
    filterMuscle != null ||
        filterEquipmentType != null ||
        filterFavoritesOnly ||
        filterRecentOnly ||
        searchQuery.isNotBlank()

/** Overskriftens tælling: rækker, valgfrit "/N" og gruppens antal brands. */
internal fun muscleGroupCountStatus(rows: Int, totalRows: Int?, brandCount: Int): String {
    val unit = if ((totalRows ?: rows) == 1) "exercise" else "exercises"
    val count = if (totalRows != null && totalRows != rows) "/ $totalRows\u00A0$unit" else unit
    val brands = when {
        brandCount <= 0 -> null
        brandCount == 1 -> "1\u00A0brand"
        else -> "$brandCount\u00A0brands"
    }
    return listOfNotNull(count, brands).joinToString(" · ")
}

/** Udstyr først, som enkeltøvelsens "Barbell · Eleiko"; brandantallet kommer bagefter (UI-010). */
internal fun variantGroupSubtitle(equipment: EquipmentType?, brandCount: Int, selectedCount: Int): String {
    val brands = if (brandCount == 1) "1\u00A0brand" else "$brandCount\u00A0brands"
    val parts = listOfNotNull(equipment?.displayName(), brands).toMutableList()
    if (selectedCount > 0) parts += "$selectedCount\u00A0selected"
    return parts.joinToString(" · ")
}

private val FavoriteStarSize = 14.dp

/** Indlejrer favoritstjernen inline, så ★ følger sidste ord ved linjeombrydning. */
@Composable
private fun ExerciseTitleWithFavorite(
    text: String,
    isFavorite: Boolean,
    fontWeight: FontWeight = FontWeight(650)
) {
    val density = LocalDensity.current
    val maxLines = if (density.fontScale >= 1.3f) 2 else 1
    val annotatedTitle = remember(text, isFavorite) {
        if (!isFavorite) buildAnnotatedString { append(text) }
        else buildAnnotatedString {
            append(text)
            appendInlineContent("fav", " ")
        }
    }
    val starTint = MaterialTheme.colorScheme.primary
    val inlineContent = remember(isFavorite, starTint, density) {
        if (!isFavorite) emptyMap()
        else mapOf(
            "fav" to InlineTextContent(
                Placeholder(
                    width = with(density) { (FavoriteStarSize + 4.dp).toSp() },
                    height = with(density) { FavoriteStarSize.toSp() },
                    placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter
                )
            ) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(start = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Lucide.Star,
                        contentDescription = "Favorite",
                        tint = starTint,
                        modifier = Modifier.size(FavoriteStarSize)
                    )
                }
            }
        )
    }
    Text(
        text = annotatedTitle,
        inlineContent = inlineContent,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = fontWeight,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis
    )
}

/** Flad valgrække inde i `GroupedCardItem`: ingen indre 16dp-boks eller dobbelt ramme over divideren. */
@Composable
private fun GroupedSelectableRow(
    selected: Boolean,
    onClick: () -> Unit,
    supportingText: String?,
    role: Role,
    modifier: Modifier = Modifier,
    title: @Composable () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = SetRowHeight)
            .background(if (selected) colors.secondaryContainer else Color.Transparent)
            .selectable(
                selected = selected,
                role = role,
                onClick = {
                    haptic.perform(TouchRole.TICK)
                    onClick()
                }
            )
            .padding(horizontal = ScreenPadding, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            // design-rules:allow GRID-4dp — matches IronLogRow internal title-to-subtitle gap (2dp)
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            title()
            if (supportingText != null) {
                RowSubtitle(supportingText)
            }
        }
        Spacer(Modifier.width(8.dp))
        ExerciseSelectionCircle(
            selected = selected,
            idleTint = colors.outline,
            modifier = Modifier.testTag(SelectionIndicatorTag)
        )
    }
}

internal const val SelectionIndicatorTag = "exercise-library-selection-indicator"

private val SelectionIndicatorSize = 24.dp
private val SelectionIndicatorStroke = 2.dp
private val SelectionCheckIconSize = 14.dp

/** Filled primary circle with check when selected; outlined circle when unselected (UX-20 / #144.11). */
@Composable
internal fun ExerciseSelectionCircle(
    selected: Boolean,
    idleTint: Color = MaterialTheme.colorScheme.outline,
    modifier: Modifier = Modifier
) {
    if (selected) {
        Box(
            modifier = modifier
                .size(SelectionIndicatorSize)
                .background(MaterialTheme.colorScheme.primary, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Lucide.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(SelectionCheckIconSize)
            )
        }
    } else {
        Box(
            modifier = modifier
                .size(SelectionIndicatorSize)
                .border(SelectionIndicatorStroke, idleTint, CircleShape)
        )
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
    val subtitle = variantGroupSubtitle(
        equipment = group.equipment,
        brandCount = group.variants.size,
        selectedCount = selectedCount
    )

    if (isSelecting) {
        // Hele rækken åbner brand-sheetet; "N selected" i undertitlen viser delvist valg.
        GroupedSelectableRow(
            selected = selectedCount == group.variants.size,
            onClick = onClick,
            supportingText = subtitle,
            role = if (isSingleSelect) Role.RadioButton else Role.Checkbox,
            modifier = Modifier.semantics {
                // Delvist valg læses højt; selected alene siger kun "ikke valgt".
                if (selectedCount in 1 until group.variants.size) {
                    stateDescription = "$selectedCount of ${group.variants.size} selected"
                }
            }
        ) { ExerciseTitleWithFavorite(group.name, isFavorite = isFavorite) }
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
            RowTrailingIconButton(
                onClick = onClick,
                icon = Lucide.ChevronRight,
                contentDescription = "Choose brand for ${group.name}"
            )
        }
    ) {
        ExerciseTitleWithFavorite(group.name, isFavorite = isFavorite)
        RowSubtitle(subtitle)
    }
}
