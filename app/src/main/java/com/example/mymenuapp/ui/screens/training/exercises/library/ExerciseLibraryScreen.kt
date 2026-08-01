package com.example.mymenuapp.ui.screens.training.exercises.library


import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mymenuapp.data.local.ExerciseDao
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.ui.components.CompactIndustrialTopBar
import com.example.mymenuapp.ui.components.IronLogFilterChip
import com.example.mymenuapp.ui.components.IronLogGroupHeader
import com.example.mymenuapp.ui.components.IronLogRow
import com.example.mymenuapp.ui.components.IronLogTextField
import com.example.mymenuapp.ui.components.RowCountBadge
import com.example.mymenuapp.ui.components.RowMeta
import com.example.mymenuapp.ui.components.RowSubtitle
import com.example.mymenuapp.ui.components.RowTitle
import com.example.mymenuapp.ui.components.RowTrailingIconButton
import com.example.mymenuapp.ui.components.nestedTreeLine
import com.example.mymenuapp.ui.theme.PrimaryActionHeight
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SetRowHeight
import com.example.mymenuapp.ui.theme.SheetPadding


@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ExerciseLibraryScreen(
    onBack: () -> Unit,
    onExerciseClick: (Long) -> Unit,
    onBatchAdd: (List<Long>) -> Unit,
    onAddExerciseClick: () -> Unit,
    onEditExerciseClick: ((Long) -> Unit)? = null,
    isSwapMode: Boolean = false,
    isBatchAddMode: Boolean = false,
    savedExerciseName: String? = null,
    onConsumeSavedExercise: () -> Unit = {},
    viewModel: ExerciseLibraryViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedIds by viewModel.selectedIds.collectAsStateWithLifecycle()
    val selectionMode by viewModel.selectionMode.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val activeBrandPickerGroup by viewModel.activeBrandPickerGroup.collectAsStateWithLifecycle()
    val deleteConfirmId by viewModel.deleteConfirmId.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }

    var showMuscleFilterSheet by remember { mutableStateOf(false) }

    val fabExpanded by remember {
        derivedStateOf {
            !listState.isScrollInProgress || listState.firstVisibleItemIndex == 0
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = 80.dp)
            )
        },
        topBar = {
            Column {
                if (selectionMode) {
                    CompactIndustrialTopBar(
                        title = if (isSwapMode) "SELECT TO SWAP" else "${selectedIds.size} SELECTED",
                        onBack = {
                            if (isSwapMode || isBatchAddMode) onBack()
                            else viewModel.toggleSelectionMode(false)
                        },
                        actions = {
                            TextButton(
                                onClick = {
                                    onBatchAdd(selectedIds.toList())
                                    viewModel.toggleSelectionMode(false)
                                },
                                enabled = selectedIds.isNotEmpty()
                            ) {
                                Text(
                                    if (isSwapMode) "SWAP" else "ADD (${selectedIds.size})",
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    )
                } else {
                    CompactIndustrialTopBar(
                        title = "EXERCISE LIBRARY",
                        onBack = onBack
                    )
                }

                Column(modifier = Modifier.padding(horizontal = ScreenPadding, vertical = 8.dp)) {
                    IronLogTextField(
                        value = searchQuery,
                        onValueChange = viewModel::onSearchQueryChanged,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Search exercises...") },
                        leadingIcon = { Icon(Icons.Default.Search, null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.onSearchQueryChanged("") }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear search")
                                }
                            }
                        }
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        item {
                            val muscleLabel = uiState.filterMuscle?.name?.replace("_", " ")?.lowercase()?.replaceFirstChar { it.uppercase() } ?: "All"
                            IronLogFilterChip(
                                selected = uiState.filterMuscle != null,
                                onClick = { showMuscleFilterSheet = true },
                                trailingIcon = {
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.size(18.dp))
                                },
                                label = { Text("Muscle: $muscleLabel") }
                            )
                        }
                        item {
                            IronLogFilterChip(
                                selected = uiState.filterFavoritesOnly,
                                onClick = { viewModel.setFavoritesOnlyFilter(!uiState.filterFavoritesOnly) },
                                leadingIcon = {
                                    Icon(
                                        if (uiState.filterFavoritesOnly) Icons.Default.Star else Icons.Default.StarBorder,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text("Favorites") }
                            )
                        }
                        item {
                            IronLogFilterChip(
                                selected = uiState.filterEquipmentType == EquipmentType.BARBELL,
                                onClick = {
                                    val next = if (uiState.filterEquipmentType == EquipmentType.BARBELL) null else EquipmentType.BARBELL
                                    viewModel.setEquipmentTypeFilter(next)
                                },
                                label = { Text("Barbell") }
                            )
                        }
                        item {
                            IronLogFilterChip(
                                selected = uiState.filterEquipmentType == EquipmentType.DUMBBELL,
                                onClick = {
                                    val next = if (uiState.filterEquipmentType == EquipmentType.DUMBBELL) null else EquipmentType.DUMBBELL
                                    viewModel.setEquipmentTypeFilter(next)
                                },
                                label = { Text("Dumbbell") }
                            )
                        }
                        item {
                            IronLogFilterChip(
                                selected = uiState.filterEquipmentType == EquipmentType.MACHINE,
                                onClick = {
                                    val next = if (uiState.filterEquipmentType == EquipmentType.MACHINE) null else EquipmentType.MACHINE
                                    viewModel.setEquipmentTypeFilter(next)
                                },
                                label = { Text("Machine") }
                            )
                        }
                    }
                }
                HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
            }
        },
        floatingActionButton = {
            if (!selectionMode) {
                ExtendedFloatingActionButton(
                    expanded = fabExpanded,
                    onClick = onAddExerciseClick,
                    icon = { Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(24.dp)) },
                    text = { Text("Create Exercise", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.height(SecondaryActionHeight)
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            if (deleteConfirmId != null) {
                AlertDialog(
                    onDismissRequest = { viewModel.cancelDelete() },
                    title = { Text("Delete Exercise?", fontWeight = FontWeight.Bold) },
                    text = { Text("This exercise and all associated history will be removed.") },
                    confirmButton = {
                        TextButton(onClick = { viewModel.confirmDelete() }) {
                            Text("DELETE", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { viewModel.cancelDelete() }) { Text("CANCEL") }
                    }
                )
            }

            if (uiState.groupedExercises.isEmpty()) {
                Text(
                    "No exercises found",
                    modifier = Modifier.align(Alignment.Center),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 108.dp)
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
                                title = muscleGroup.name,
                                filteredCount = totalCount,
                                totalCount = uiState.totalExerciseCountByMuscle[muscleGroup]
                            )
                        }
                        items(
                            items = rowItems,
                            key = { item ->
                                when (item) {
                                    is ExerciseListItem.Single -> "${muscleGroup.name}_${item.meta.exercise.id}"
                                    is ExerciseListItem.VariantGroup -> "${muscleGroup.name}_${item.groupKey}"
                                }
                            }
                        ) { item ->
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
                                            if (!selectionMode && !isSwapMode && !isBatchAddMode) {
                                                viewModel.startSelectionWithItem(meta.exercise.id)
                                            }
                                        },
                                        onClick = {
                                            when {
                                                isSwapMode -> viewModel.toggleExerciseSelection(meta.exercise.id, isSwapMode = true)
                                                isBatchAddMode || selectionMode -> viewModel.toggleExerciseSelection(meta.exercise.id, isSwapMode = false)
                                                else -> onExerciseClick(meta.exercise.id)
                                            }
                                        }
                                    )
                                }
                                is ExerciseListItem.VariantGroup -> {
                                    val groupIsFavorite = item.variants.any { uiState.favoriteIds.contains(it.exercise.id) }
                                    FlatVariantGroupRow(
                                        group = item,
                                        isFavorite = groupIsFavorite,
                                        onClick = { viewModel.openBrandPicker(item) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showMuscleFilterSheet) {
        ModalBottomSheet(
            onDismissRequest = { showMuscleFilterSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SheetPadding)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "SELECT MUSCLE GROUP",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(4.dp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                ) {
                    item {
                        val isSelected = uiState.filterMuscle == null
                        Surface(
                            onClick = {
                                viewModel.setMuscleFilter(null)
                                showMuscleFilterSheet = false
                            },
                            shape = MaterialTheme.shapes.medium,
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(PrimaryActionHeight)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "All Muscle Groups",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                                if (isSelected) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                    items(MuscleGroup.entries.toList()) { muscle ->
                        val isSelected = uiState.filterMuscle == muscle
                        val label = muscle.name.replace("_", " ").lowercase().replaceFirstChar { it.uppercase() }
                        Surface(
                            onClick = {
                                viewModel.setMuscleFilter(muscle)
                                showMuscleFilterSheet = false
                            },
                            shape = MaterialTheme.shapes.medium,
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(PrimaryActionHeight)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    label,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                                if (isSelected) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // ID #11: Brand Picker Bottom Sheet med forankret `more_vert` DropdownMenu pr. brand-kort
    activeBrandPickerGroup?.let { group ->
        BrandPickerBottomSheet(
            group = group,
            favoriteIds = uiState.favoriteIds,
            onSelectVariant = { exerciseId ->
                viewModel.closeBrandPicker()
                onExerciseClick(exerciseId)
            },
            onToggleFavorite = { exerciseId ->
                viewModel.toggleFavorite(exerciseId)
            },
            onEditVariant = { exerciseId ->
                viewModel.closeBrandPicker()
                onEditExerciseClick?.invoke(exerciseId) ?: onExerciseClick(exerciseId)
            },
            onDeleteVariant = { exerciseId ->
                viewModel.closeBrandPicker()
                viewModel.requestDelete(exerciseId)
            },
            onDismiss = { viewModel.closeBrandPicker() }
        )
    }
}

// M3 Brand Picker Bottom Sheet med forankret `more_vert` DropdownMenu på hvert brand-kort
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BrandPickerBottomSheet(
    group: ExerciseListItem.VariantGroup,
    favoriteIds: Set<Long>,
    onSelectVariant: (Long) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onEditVariant: (Long) -> Unit,
    onDeleteVariant: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SheetPadding)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = group.name.uppercase(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Select machine brand for this exercise:",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                group.variants.forEach { variant ->
                    val brandName = variant.exercise.brand?.ifBlank { "Standard / Custom" } ?: "Standard / Custom"
                    val isFav = variant.exercise.id in favoriteIds
                    var showBrandMenu by remember { mutableStateOf(false) }

                    Surface(
                        onClick = { onSelectVariant(variant.exercise.id) },
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(PrimaryActionHeight)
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
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            // more_vert IconButton med DropdownMenu forankret direkte på mærke-kortet
                            Box {
                                RowTrailingIconButton(
                                    onClick = { showBrandMenu = true },
                                    icon = Icons.Default.MoreVert,
                                    contentDescription = "Brand options"
                                )
                                DropdownMenu(
                                    expanded = showBrandMenu,
                                    onDismissRequest = { showBrandMenu = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(if (isFav) "Remove Favorite" else "Add Favorite") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = if (isFav) Icons.Default.Star else Icons.Default.StarBorder,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        },
                                        onClick = {
                                            showBrandMenu = false
                                            onToggleFavorite(variant.exercise.id)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Edit Exercise") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.Edit,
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
                                                imageVector = Icons.Default.Delete,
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
                equip.name.replace("_", " ").lowercase().replaceFirstChar { c -> c.uppercase() }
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
        accentBar = false,
        startPadding = ScreenPadding,
        minHeight = SetRowHeight,
        onClick = onClick,
        onLongClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); onLongClick() },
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
                        contentDescription = "More options"
                    )
                    DropdownMenu(
                        expanded = showRowMenu,
                        onDismissRequest = { showRowMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(if (isFavorite) "Remove Favorite" else "Add Favorite") },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            onClick = {
                                showRowMenu = false
                                onToggleFavorite()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Edit Exercise") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Edit,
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
                                    "Delete Exercise",
                                    color = MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Delete,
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
                    null,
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
    IronLogGroupHeader(uppercaseLabel = true, title = title.replace("_", " "), trailing = {
        RowCountBadge(filteredCount)
        Spacer(Modifier.width(4.dp))
        RowMeta(if (showSplit) "/ $totalCount $unitLabel" else unitLabel)
    })
}

@Composable
private fun SelectionIndicator(isSelected: Boolean, isSingleSelect: Boolean) {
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


// ID #11: M3 Modal Bottom Sheet for more_vert handlinger (Historik/PR udeladt)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExerciseOptionsBottomSheet(
    meta: ExerciseDao.ExerciseWithMeta,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SheetPadding)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = meta.exercise.name.uppercase(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.primary
            )
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

            // Handling 1: ★ Favorit toggle
            Surface(
                onClick = onToggleFavorite,
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(SecondaryActionHeight)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        if (isFavorite) "Remove from Favorites" else "Add to Favorites",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Handling 2: ✏️ Redigér Øvelse
            Surface(
                onClick = onEdit,
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(SecondaryActionHeight)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        "Edit Exercise",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Handling 3: 🗑️ Slet Øvelse (Error-rød tone)
            Surface(
                onClick = onDelete,
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(SecondaryActionHeight)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        "Delete Exercise",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun FlatVariantGroupRow(
    group: ExerciseListItem.VariantGroup,
    isFavorite: Boolean,
    onClick: () -> Unit
) {
    val equipName = group.equipment?.name?.replace("_", " ")?.lowercase()?.replaceFirstChar { it.uppercase() }
    val subtitle = if (equipName != null) "$equipName · ${group.variants.size} brands" else "${group.variants.size} brands"

    IronLogRow(
        modifier = Modifier.fillMaxWidth(),
        accentBar = false,
        showDivider = true,
        startPadding = ScreenPadding,
        minHeight = SetRowHeight,
        onClick = onClick,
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


