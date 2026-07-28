package com.example.mymenuapp.ui.screens.training.exercises.library

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mymenuapp.data.local.ExerciseDao
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.ui.components.CompactIndustrialTopBar
import com.example.mymenuapp.ui.components.IndustrialSectionCard
import com.example.mymenuapp.ui.components.IronLogFilterChip
import com.example.mymenuapp.ui.components.IronLogGroupHeader
import com.example.mymenuapp.ui.components.IronLogRow
import com.example.mymenuapp.ui.components.RowChevron
import com.example.mymenuapp.ui.components.RowCountBadge
import com.example.mymenuapp.ui.components.RowMeta
import com.example.mymenuapp.ui.components.RowSubtitle
import com.example.mymenuapp.ui.components.RowTitle
import com.example.mymenuapp.ui.components.RowTrailingIconButton
import com.example.mymenuapp.ui.screens.training.program.create.scrollAwareFadeEdges
import com.example.mymenuapp.ui.theme.ScreenPadding

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ExerciseLibraryScreen(
    onBack: () -> Unit,
    onExerciseClick: (Long) -> Unit,
    onBatchAdd: (List<Long>) -> Unit,
    onAddExerciseClick: () -> Unit,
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
    val listState = rememberLazyListState()
    val deleteConfirmId by viewModel.deleteConfirmId.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(savedExerciseName) {
        savedExerciseName?.let {
            snackbarHostState.showSnackbar("$it saved")
            onConsumeSavedExercise()
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.loadExercises()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(isSwapMode, isBatchAddMode) {
        if (isSwapMode || isBatchAddMode) viewModel.toggleSelectionMode(true)
    }
// Efter: ExerciseLibraryScreen.kt
// #6b: start sammenfoldet. Filtre starter altid null (VM init), så activeFilterCount == 0
// ved ankomst. Søgefeltet ligger UDEN for AnimatedVisibility → forbliver synligt.
    var filtersExpanded by remember { mutableStateOf(false) }
    val activeFilterCount =
        (if (uiState.filterMuscle != null) 1 else 0) +
                (if (uiState.filterEquipmentType != null) 1 else 0) +
                (if (searchQuery.isNotBlank()) 1 else 0)

// Efter: ExerciseLibraryScreen.kt (samme sted)
    val muscleFilterState = rememberLazyListState()
    val muscleCanLeft by remember { derivedStateOf { muscleFilterState.canScrollBackward } }
    val muscleCanRight by remember { derivedStateOf { muscleFilterState.canScrollForward } }

// #4b: equip-state løftet til funktionsniveau (K4 — var lokal i AnimatedVisibility,
// mistede scroll-state ved collapse/expand). Gør LaunchedEffect-reference stabil.
    val equipFilterState = rememberLazyListState()
    val equipCanLeft by remember { derivedStateOf { equipFilterState.canScrollBackward } }
    val equipCanRight by remember { derivedStateOf { equipFilterState.canScrollForward } }

// #4b: scroll valgt chip ind i viewport. +1 = "All"-item ligger først i LazyRow.
    LaunchedEffect(uiState.filterMuscle) {
        val target = uiState.filterMuscle ?: return@LaunchedEffect
        val index = MuscleGroup.entries.indexOf(target) + 1
        if (index > 0) muscleFilterState.animateScrollToItem(index)
    }
    LaunchedEffect(uiState.filterEquipmentType) {
        val target = uiState.filterEquipmentType ?: return@LaunchedEffect
        val index = EquipmentType.entries.indexOf(target) + 1
        if (index > 0) equipFilterState.animateScrollToItem(index)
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
                                if (isSwapMode) {
                                    Icon(Icons.Default.SwapHoriz, null, Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("SWAP", fontWeight = FontWeight.ExtraBold)
                                } else {
                                    Text(
                                        "ADD (${selectedIds.size})",
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    )
                } else {
                    CompactIndustrialTopBar(
                        title = "EXERCISE LIBRARY",
                        onBack = onBack,
                        actions = {
                            Button(
                                onClick = onAddExerciseClick,
                                shape = MaterialTheme.shapes.small,
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    "CREATE",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                        }
                    )
                }

                IndustrialSectionCard(
                    title = "FILTERS",
                    modifier = Modifier.padding(horizontal = ScreenPadding, vertical = 8.dp),
                    onHeaderClick = { filtersExpanded = !filtersExpanded },
                    trailing = {
                        if (activeFilterCount > 0) {
                            RowCountBadge(count = activeFilterCount)
                            Spacer(Modifier.width(6.dp))
                        }
                        Icon(
                            if (filtersExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = viewModel::onSearchQueryChanged,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = {
                            Text(
                                text = "Search exercises...",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = { Icon(Icons.Default.Search, null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.onSearchQueryChanged("") }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        )
                    )
                    AnimatedVisibility(visible = filtersExpanded) {
                        Column(modifier = Modifier.padding(top = 12.dp)) {
                            Text(
                                text = "MUSCLE GROUP",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                            LazyRow(
                                state = muscleFilterState,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .scrollAwareFadeEdges(
                                        MaterialTheme.colorScheme.surfaceVariant,
                                        muscleCanLeft,
                                        muscleCanRight,
                                        fadeFraction = 0.18f
                                    ),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                item {
                                    IronLogFilterChip(
                                        selected = uiState.filterMuscle == null,
                                        onClick = { viewModel.setMuscleFilter(null) },
                                        label = { Text("All") }
                                    )
                                }
                                items(MuscleGroup.entries.toList()) { muscle ->
                                    IronLogFilterChip(
                                        selected = uiState.filterMuscle == muscle,
                                        onClick = {
                                            val newFilter =
                                                if (uiState.filterMuscle == muscle) null else muscle
                                            viewModel.setMuscleFilter(newFilter)
                                        },
                                        label = {
                                            Text(
                                                muscle.name.replace("_", " ").lowercase()
                                                    .replaceFirstChar { it.uppercase() })
                                        }
                                    )
                                }
                            }
                            Text(
                                text = "EQUIPMENT",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                            )
                            LazyRow(

                                state = equipFilterState,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .scrollAwareFadeEdges(
                                        MaterialTheme.colorScheme.surfaceVariant,
                                        equipCanLeft,
                                        equipCanRight,
                                        fadeFraction = 0.18f
                                    ),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                item {
                                    IronLogFilterChip(
                                        selected = uiState.filterEquipmentType == null,
                                        onClick = { viewModel.setEquipmentTypeFilter(null) },
                                        label = { Text("All") }
                                    )
                                }
                                items(EquipmentType.entries.toList()) { equip ->
                                    val label = equip.name.replace("_", " ").lowercase()
                                        .replaceFirstChar { it.uppercase() }
                                    IronLogFilterChip(
                                        selected = uiState.filterEquipmentType == equip,
                                        onClick = {
                                            val newFilter =
                                                if (uiState.filterEquipmentType == equip) null else equip
                                            viewModel.setEquipmentTypeFilter(newFilter)
                                        },
                                        label = { Text(label) }
                                    )
                                }
                            }
                        }
                    }
                }
                HorizontalDivider(
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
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
                    title = { Text("Delete Exercise?") },
                    text = { Text("This exercise and all associated history will be removed.") },
                    confirmButton = {
                        TextButton(onClick = { viewModel.confirmDelete() }) {
                            Text("DELETE", color = MaterialTheme.colorScheme.error)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { viewModel.cancelDelete() }) { Text("Cancel") }
                    })
            }
            if (uiState.isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else if (uiState.groupedExercises.isEmpty()) {
                Text(
                    "No exercises found",
                    modifier = Modifier.align(Alignment.Center),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val expandedGroupKey by viewModel.expandedGroupKey.collectAsStateWithLifecycle()

                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    uiState.groupedExercises.forEach { (muscleGroup, rowItems) ->
                        val totalCount = rowItems.sumOf { item ->
                            when (item) {
                                is ExerciseListItem.Single -> 1
                                is ExerciseListItem.VariantGroup -> item.variants.size
                            }
                        }
                        stickyHeader(key = muscleGroup) {
                            MuscleGroupHeader(title = muscleGroup.name, count = totalCount)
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
                                        onDelete = { viewModel.requestDelete(meta.exercise.id) },
                                        onToggleFavorite = { viewModel.toggleFavorite(meta.exercise.id) },
                                        onLongClick = {
                                            if (!selectionMode && !isSwapMode && !isBatchAddMode) viewModel.startSelectionWithItem(
                                                meta.exercise.id
                                            )
                                        },
                                        onClick = {
                                            when {
                                                isSwapMode -> viewModel.toggleExerciseSelection(
                                                    id = meta.exercise.id,
                                                    isSwapMode = true
                                                )

                                                isBatchAddMode || selectionMode -> viewModel.toggleExerciseSelection(
                                                    id = meta.exercise.id,
                                                    isSwapMode = false
                                                )

                                                else -> onExerciseClick(meta.exercise.id)
                                            }
                                        }
                                    )
                                }

                                is ExerciseListItem.VariantGroup -> {
                                    val isExpanded = expandedGroupKey == item.groupKey
                                    val groupIsFavorite =
                                        item.variants.any { uiState.favoriteIds.contains(it.exercise.id) }
                                    Column {
                                        ExerciseGroupHeaderRow(
                                            group = item,
                                            isExpanded = isExpanded,
                                            isFavorite = groupIsFavorite,
                                            onClick = { viewModel.toggleGroupExpanded(item.groupKey) }
                                        )
                                        AnimatedVisibility(
                                            visible = isExpanded,
                                            enter = expandVertically() + fadeIn(tween(150)),   // U20-pattern
                                            exit = shrinkVertically() + fadeOut(tween(150))
                                        ) {
                                            Column {
                                                item.variants.forEach { meta ->
                                                    ExerciseLibraryRow(
                                                        meta = meta,
                                                        selectionMode = selectionMode,
                                                        isSingleSelect = isSwapMode,
                                                        isSelected = selectedIds.contains(meta.exercise.id),
                                                        isFavorite = uiState.favoriteIds.contains(
                                                            meta.exercise.id
                                                        ),
                                                        onDelete = { viewModel.requestDelete(meta.exercise.id) },
                                                        onToggleFavorite = {
                                                            viewModel.toggleFavorite(
                                                                meta.exercise.id
                                                            )
                                                        },
                                                        onLongClick = {
                                                            if (!selectionMode && !isSwapMode && !isBatchAddMode) viewModel.startSelectionWithItem(
                                                                meta.exercise.id
                                                            )
                                                        },
                                                        onClick = {
                                                            when {
                                                                isSwapMode -> viewModel.toggleExerciseSelection(
                                                                    id = meta.exercise.id,
                                                                    isSwapMode = true
                                                                )

                                                                isBatchAddMode || selectionMode -> viewModel.toggleExerciseSelection(
                                                                    id = meta.exercise.id,
                                                                    isSwapMode = false
                                                                )

                                                                else -> onExerciseClick(meta.exercise.id)
                                                            }
                                                        },
                                                        variantOf = item.name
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
            }
        }
    }
}

@Composable
fun ExerciseGroupHeaderRow(
    group: ExerciseListItem.VariantGroup,
    isExpanded: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val equipName = group.equipment?.name?.replace("_", " ")?.lowercase()
        ?.replaceFirstChar { it.uppercase() }
    val subtitle = if (equipName != null) "$equipName · ${group.variants.size} brands"
    else "${group.variants.size} brands"
    IronLogGroupHeader(
        modifier = modifier,
        tonal = false,                       // K13: nested gruppe-header lettere end muscle-header (ingen dobbelt-bånding)
        expanded = null,                     // slår primitive'ens auto-chevron fra — chevron leveres i trailing (LIB-FLUGT)
        onClick = onClick,
        trailing = {
            Box(                                   // width (ikke size) → 48dp bred, 20dp høj = 0 højde-Δ
                modifier = Modifier.width(48.dp),  // samme boks-bredde som RowTrailingIconButton → chevron-center = MoreVert-center
                contentAlignment = Alignment.Center
            ) {
                RowChevron(isExpanded)             // rotate-animation bevaret
            }
        },
        content = {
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
                RowTitle(group.name)
            }
            RowSubtitle(subtitle)
        }
    )
}

// Efter: ExerciseLibraryScreen.kt
@Composable
fun MuscleGroupHeader(title: String, count: Int) {
    val unitLabel = remember(count) { if (count == 1) "exercise" else "exercises" }
    IronLogGroupHeader(
        uppercaseLabel = true,
        title = title.replace("_", " "),
        trailing = {
            RowCountBadge(count)
            Spacer(Modifier.width(4.dp))
            RowMeta(unitLabel)
        }
    )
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


@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ExerciseLibraryRow(
    meta: ExerciseDao.ExerciseWithMeta,
    selectionMode: Boolean,
    isSelected: Boolean,
    isFavorite: Boolean,
    onDelete: () -> Unit,
    onToggleFavorite: () -> Unit,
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

    val variantStartPadding = ScreenPadding + if (variantOf != null) 8.dp else 0.dp
    IronLogRow(
        modifier = modifier,
        accentBar = variantOf != null,
        startPadding = variantStartPadding,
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
                        onDismissRequest = { showRowMenu = false }) {
                        DropdownMenuItem(
                            text = { Text(if (isFavorite) "Remove from Favorites" else "Add to Favorites") },
                            leadingIcon = {
                                Icon(
                                    if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                                    null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = { showRowMenu = false; onToggleFavorite() }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Delete,
                                    null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = { showRowMenu = false; onDelete() }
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
            )  // U26/K13
        }
        if (metaLabel != null) RowSubtitle(metaLabel)
    }
}