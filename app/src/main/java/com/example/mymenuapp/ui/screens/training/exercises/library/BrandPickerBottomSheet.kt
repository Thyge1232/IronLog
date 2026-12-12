package com.example.mymenuapp.ui.screens.training.exercises.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.selection.selectable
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.EllipsisVertical
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Pencil
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.Search
import com.composables.icons.lucide.Star
import com.composables.icons.lucide.StarOff
import com.composables.icons.lucide.Trash2
import com.example.mymenuapp.data.local.ExerciseDao
import com.example.mymenuapp.ui.components.EmptyStateCompact
import com.example.mymenuapp.ui.components.IronLogBottomSheet
import com.example.mymenuapp.ui.components.IronLogOverflowMenu
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IronLogSelectableRow
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.ui.components.IronLogSheetSearchField
import com.example.mymenuapp.ui.components.IronLogSheetSection
import com.example.mymenuapp.ui.components.IronLogTertiaryButton
import com.example.mymenuapp.ui.components.IronLogTextField
import com.example.mymenuapp.ui.components.RowTrailingIconButton
import com.example.mymenuapp.ui.components.displayName
import com.example.mymenuapp.ui.components.fmtInc
import com.example.mymenuapp.ui.components.scrollAwareFadeEdgesVertical
import com.example.mymenuapp.ui.theme.HighlightAlpha
import com.example.mymenuapp.ui.theme.PillShape
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SelectedOutline
import com.example.mymenuapp.ui.theme.SheetContainer
import com.example.mymenuapp.ui.theme.SheetSectionContainer
import com.example.mymenuapp.ui.theme.SheetSectionShape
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
    e1RmByExerciseId: Map<Long, Double> = emptyMap(),
    onAddBrand: (String) -> Unit = {},
    initialAddingBrand: Boolean = false
) {
    val haptic = LocalHapticFeedback.current
    var query by rememberSaveable { mutableStateOf("") }
    var addingBrand by rememberSaveable(group.groupKey, initialAddingBrand) {
        mutableStateOf(initialAddingBrand)
    }
    var newBrandName by rememberSaveable { mutableStateOf("") }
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
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .heightIn(max = 360.dp)
                    .scrollAwareFadeEdgesVertical(
                        color = SheetContainer,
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
        Spacer(Modifier.height(12.dp))
        AddBrandSection(
            adding = addingBrand,
            brandName = newBrandName,
            onBrandNameChange = { newBrandName = it },
            onStartAdding = {
                haptic.perform(TouchRole.TICK)
                addingBrand = true
            },
            onCancel = {
                newBrandName = ""
                addingBrand = false
            },
            onConfirm = {
                val trimmed = newBrandName.trim()
                if (trimmed.isNotEmpty()) {
                    haptic.perform(TouchRole.COMMIT)
                    onAddBrand(trimmed)
                    newBrandName = ""
                    addingBrand = false
                }
            }
        )
    }
}

@Composable
private fun AddBrandSection(
    adding: Boolean,
    brandName: String,
    onBrandNameChange: (String) -> Unit,
    onStartAdding: () -> Unit,
    onCancel: () -> Unit,
    onConfirm: () -> Unit
) {
    if (!adding) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = SecondaryActionHeight)
                .clip(SheetSectionShape)
                .background(SheetSectionContainer)
                .clickable(onClick = onStartAdding)
                .semantics { role = Role.Button }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Lucide.Plus,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "Add brand",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight(650),
                color = MaterialTheme.colorScheme.primary
            )
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(SheetSectionShape)
                .background(SheetSectionContainer)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IronLogTextField(
                value = brandName,
                onValueChange = onBrandNameChange,
                placeholder = { Text("Brand name (e.g. Cybex)") },
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IronLogTertiaryButton(
                    text = "Cancel",
                    onClick = onCancel,
                    modifier = Modifier.weight(1f)
                )
                IronLogPrimaryButton(
                    text = "Save brand",
                    onClick = onConfirm,
                    enabled = brandName.trim().isNotEmpty(),
                    modifier = Modifier.weight(1f)
                )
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
    val colors = MaterialTheme.colorScheme
    var showBrandMenu by remember { mutableStateOf(false) }
    val brandName = brandDisplayName(variant.exercise.brand).ifBlank { "No brand" }
    val step = "Weight step ${fmtInc(variant.exercise.preferredIncrementKg)}\u00A0kg"
    val supporting = if (e1RmKg != null) "$step · ${e1RmKg.roundToInt()}\u00A0kg e1RM" else step

    val rowBackground = when {
        isPicked -> colors.secondaryContainer
        showBrandMenu -> colors.primary.copy(alpha = HighlightAlpha)
        else -> SheetSectionContainer
    }
    val rowContentColor = if (isPicked) colors.onSecondaryContainer else colors.onSurface
    val rowSubtitleColor = if (isPicked) colors.onSecondaryContainer else colors.onSurfaceVariant

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(SheetSectionShape)
            .background(rowBackground)
            .then(
                if (isPicked) Modifier.border(1.dp, SelectedOutline, SheetSectionShape)
                else Modifier
            )
    ) {
        // Fuldbredde valgrække uden boks-i-boks; afkrydsningen holdes tydeligt fri af ⋮ (UX-21).
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 56.dp)
                .selectable(
                    selected = isPicked,
                    role = if (isSelecting) {
                        if (isSingleSelect) Role.RadioButton else Role.Checkbox
                    } else {
                        Role.Button
                    },
                    onClick = {
                        haptic.perform(TouchRole.TICK)
                        onSelect()
                    }
                )
                .padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                val density = LocalDensity.current
                val titleText = remember(brandName, isFavorite) {
                    if (!isFavorite) buildAnnotatedString { append(brandName) }
                    else buildAnnotatedString {
                        append(brandName)
                        appendInlineContent("fav", " ")
                    }
                }
                val inlineContent = remember(isFavorite, colors.primary, density) {
                    if (!isFavorite) emptyMap()
                    else mapOf(
                        "fav" to InlineTextContent(
                            Placeholder(
                                width = with(density) { 20.dp.toSp() },
                                height = with(density) { 16.dp.toSp() },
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
                                    tint = colors.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    )
                }
                Text(
                    text = titleText,
                    inlineContent = inlineContent,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = rowContentColor
                )
                Text(
                    text = supporting,
                    style = MaterialTheme.typography.bodySmall,
                    color = rowSubtitleColor
                )
            }
            if (isSelecting) {
                Spacer(Modifier.width(12.dp))
                ExerciseSelectionCircle(
                    selected = isPicked,
                    idleTint = colors.outline
                )
            }
        }
        Box {
            RowTrailingIconButton(
                onClick = { showBrandMenu = true },
                icon = Lucide.EllipsisVertical,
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

/** Deduplikerer database-brands og standard-presets case-insensitivt i display-form. */
internal fun mergeBrandNames(
    dbBrands: List<String>,
    presets: List<String> = brandPresets
): List<String> = (dbBrands.map(::brandDisplayName) + presets.map(::brandDisplayName))
    .filter { it.isNotBlank() }
    .distinctBy { it.lowercase(Locale.ENGLISH) }
    .sortedBy { it.lowercase(Locale.ENGLISH) }

/** Databasedrevet brand-ark med live søgning og mulighed for at bruge en nyindtastet brandværdi. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BrandNamePickerSheet(
    selectedBrand: String,
    dbBrands: List<String>,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    val allBrands = remember(dbBrands) { mergeBrandNames(dbBrands) }
    val trimmedQuery = query.trim()
    val filteredBrands = remember(allBrands, trimmedQuery) {
        if (trimmedQuery.isEmpty()) allBrands
        else allBrands.filter { it.contains(trimmedQuery, ignoreCase = true) }
    }
    val hasExactMatch = trimmedQuery.isEmpty() || allBrands.any {
        brandDisplayName(it).equals(brandDisplayName(trimmedQuery), ignoreCase = true)
    }
    val sheetListState = rememberLazyListState()

    IronLogBottomSheet(
        onDismissRequest = onDismiss,
        header = {
            IronLogSheetHeader(
                onClose = onDismiss,
                closeContentDescription = "Close brand picker"
            ) {
                Text(text = "Choose brand", modifier = Modifier.weight(1f))
            }
        }
    ) {
        Spacer(Modifier.height(12.dp))
        IronLogSheetSearchField(
            value = query,
            onValueChange = { query = it },
            placeholder = "Search or enter brand",
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        IronLogSheetSection(title = null) {
            LazyColumn(
                state = sheetListState,
                contentPadding = PaddingValues(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .scrollAwareFadeEdgesVertical(
                        color = SheetSectionContainer,
                        canScrollUp = { sheetListState.canScrollBackward },
                        canScrollDown = { sheetListState.canScrollForward }
                    ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!hasExactMatch) {
                    item(key = "use_custom_brand", contentType = "use_custom") {
                        IronLogSelectableRow(
                            selected = false,
                            showTrailingCheck = false,
                            leading = {
                                Icon(
                                    imageVector = Lucide.Plus,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                onPick(trimmedQuery)
                                onDismiss()
                            }
                        ) {
                            Text(
                                text = "Use \"$trimmedQuery\"",
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight(650)
                            )
                        }
                    }
                }
                if (trimmedQuery.isEmpty() || "no brand".contains(trimmedQuery, ignoreCase = true)) {
                    item(key = "no_brand", contentType = "brand_option") {
                        IronLogSelectableRow(
                            selected = selectedBrand.isBlank(),
                            onClick = {
                                onPick("")
                                onDismiss()
                            }
                        ) { Text(text = "No brand") }
                    }
                }
                items(filteredBrands, key = { it }, contentType = { "brand_option" }) { brand ->
                    val isPicked = brandDisplayName(brand).equals(
                        brandDisplayName(selectedBrand),
                        ignoreCase = true
                    )
                    IronLogSelectableRow(
                        selected = isPicked,
                        onClick = {
                            onPick(brand)
                            onDismiss()
                        }
                    ) { Text(text = brand) }
                }
            }
        }
        Spacer(Modifier.navigationBarsPadding().height(8.dp))
    }
}
