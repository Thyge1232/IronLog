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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import com.example.mymenuapp.ui.components.CompactIndustrialTopBar
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FilterAltOff
import androidx.compose.material.icons.filled.FitnessCenter
import com.example.mymenuapp.ui.components.EmptyStateCompact
import com.example.mymenuapp.ui.components.ExerciseListSkeleton
import com.example.mymenuapp.ui.components.IronLogFilterChip
import com.example.mymenuapp.ui.components.IronLogGroupHeader
import com.example.mymenuapp.ui.components.IronLogNeutralExtendedFab
import com.example.mymenuapp.ui.components.IronLogRow
import com.example.mymenuapp.ui.components.IronLogTextField
import com.example.mymenuapp.ui.components.RowCountBadge
import com.example.mymenuapp.ui.components.RowStatus
import com.example.mymenuapp.ui.components.RowSubtitle
import com.example.mymenuapp.ui.components.RowTitle
import com.example.mymenuapp.ui.components.RowTrailingIconButton
import com.example.mymenuapp.ui.components.nestedTreeLine
import com.example.mymenuapp.ui.components.rememberCollapsingFabExpandedState
import com.example.mymenuapp.ui.components.scrollAwareFadeEdges
import com.example.mymenuapp.ui.theme.SignalRole
import com.example.mymenuapp.ui.theme.PrimaryActionHeight
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SetRowHeight
import com.example.mymenuapp.ui.theme.SheetPadding
import java.util.Locale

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

    val chipScrollState = rememberLazyListState()
    val canScrollLeft by remember { derivedStateOf { chipScrollState.canScrollBackward } }
    val canScrollRight by remember { derivedStateOf { chipScrollState.canScrollForward } }
    var showMuscleFilterSheet by rememberSaveable { mutableStateOf(false) }

    val fabExpanded by rememberCollapsingFabExpandedState(listState)

    LaunchedEffect(isBatchAddMode, isSwapMode) {
        if (isBatchAddMode || isSwapMode) {
            viewModel.toggleSelectionMode(true)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .padding(bottom = 16.dp)
                    .windowInsetsPadding(WindowInsets.navigationBars)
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
                    // #11: søg = skærmens primære anker. ≥56dp + stærkere kant + fuld placeholder-kontrast.
                    IronLogTextField(
                        value = searchQuery,
                        onValueChange = viewModel::onSearchQueryChanged,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = PrimaryActionHeight),
                        emphasizedBorder = true,
                        placeholder = {
                            Text(
                                "Search exercises...",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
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
                        state = chipScrollState,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .scrollAwareFadeEdges(
                                MaterialTheme.colorScheme.background,
                                canScrollLeft,
                                canScrollRight
                            )
                    ) {
                        item {
                            val muscleLabel = uiState.filterMuscle?.name
                                ?.replace("_", " ")
                                ?.lowercase()
                                ?.replaceFirstChar { it.uppercase(Locale.ENGLISH) } ?: "All"
                            IronLogFilterChip(
                                selected = uiState.filterMuscle != null,
                                onClick = { showMuscleFilterSheet = true },
                                trailingIcon = {
                                    Icon(
                                        Icons.Default.ArrowDropDown,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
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
                                    val next = if (uiState.filterEquipmentType == EquipmentType.BARBELL) null
                                    else EquipmentType.BARBELL
                                    viewModel.setEquipmentTypeFilter(next)
                                },
                                label = { Text("Barbell") }
                            )
                        }
                        item {
                            IronLogFilterChip(
                                selected = uiState.filterEquipmentType == EquipmentType.DUMBBELL,
                                onClick = {
                                    val next = if (uiState.filterEquipmentType == EquipmentType.DUMBBELL) null
                                    else EquipmentType.DUMBBELL
                                    viewModel.setEquipmentTypeFilter(next)
                                },
                                label = { Text("Dumbbell") }
                            )
                        }
                        item {
                            IronLogFilterChip(
                                selected = uiState.filterEquipmentType == EquipmentType.MACHINE,
                                onClick = {
                                    val next = if (uiState.filterEquipmentType == EquipmentType.MACHINE) null
                                    else EquipmentType.MACHINE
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
                // #10: tonal FAB (primaryContainer), konsistent med MY PROGRAMS.
                IronLogNeutralExtendedFab(
                    expanded = fabExpanded,
                    onClick = onAddExerciseClick,
                    text = {
                        Text(
                            "Create Exercise",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                    },
                    icon = {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    }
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
                IronLogConfirmDialog(
                    title = "Delete Exercise?",
                    body = "This exercise and all associated history will be removed.",
                    confirmLabel = "DELETE",
                    onConfirm = { viewModel.confirmDelete() },
                    onDismiss = { viewModel.cancelDelete() }
                )
            }

            // isLoading was computed in the ViewModel and never read here, so an empty list was
            // reported as "No exercises found" whether or not the search had finished. The search
            // pipeline runs through debounce(300), which delays even the first emission — so the
            // library asserted it had nothing for at least three tenths of a second, every time
            // it opened, and again on every keystroke.
            if (uiState.isLoading) {
                ExerciseListSkeleton(modifier = Modifier.padding(top = 8.dp))
            } else if (uiState.loadFailed) {
                // Before this branch existed, a failed read fell through to the empty state and
                // told the lifter to create their first exercise — while their library sat intact
                // in the database. An absence and a failure are not the same screen.
                EmptyStateCompact(
                    title = "Could not load exercises",
                    subtitle = "Your library is still saved. Try again.",
                    icon = Icons.Default.ErrorOutline,
                    role = SignalRole.DANGER,
                    actionLabel = "Try again",
                    onAction = { viewModel.loadExercises() },
                    modifier = Modifier.align(Alignment.Center)
                )
            } else if (uiState.groupedExercises.isEmpty()) {
                // "No exercises found" covered two states that need opposite responses. With a
                // muscle, equipment or favourites chip active — or a query typed — the library is
                // not empty, the filter is; and the lifter had to remember which of four controls
                // to undo, from a message that named none of them.
                val hasFilters = uiState.filterMuscle != null ||
                        uiState.filterEquipmentType != null ||
                        uiState.filterFavoritesOnly ||
                        searchQuery.isNotBlank()

                // LB1: a third kind of empty. The two above are "the filter is empty" and "the
                // library is empty", and both are answered by undoing something. Favourites-on
                // with nothing ever favourited is neither: the filter is working, the collection
                // is simply unstarted, and the honest answer is how to start it — not "clear
                // filters", which only takes the lifter back to where they were. The star lives
                // in each row's ⋮ menu, which is exactly the kind of thing a first-time state
                // should say out loud.
                val favouritesUnstarted = uiState.filterFavoritesOnly &&
                        uiState.favoriteIds.isEmpty() &&
                        uiState.filterMuscle == null &&
                        uiState.filterEquipmentType == null &&
                        searchQuery.isBlank()

                if (favouritesUnstarted) {
                    EmptyStateCompact(
                        title = "No favourites yet",
                        subtitle = "Open any exercise's ⋮ menu and choose Add Favorite.",
                        icon = Icons.Default.StarBorder,
                        actionLabel = "Show all exercises",
                        onAction = { viewModel.setFavoritesOnlyFilter(false) },
                        modifier = Modifier.align(Alignment.Center)
                    )
                } else if (hasFilters) {
                    EmptyStateCompact(
                        title = "No matching exercises",
                        icon = Icons.Default.FilterAltOff,
                        actionLabel = "Clear filters",
                        onAction = {
                            viewModel.setMuscleFilter(null)
                            viewModel.setEquipmentTypeFilter(null)
                            viewModel.setFavoritesOnlyFilter(false)
                            viewModel.onSearchQueryChanged("")
                        },
                        modifier = Modifier.align(Alignment.Center)
                    )
                } else {
                    EmptyStateCompact(
                        title = "No exercises yet",
                        icon = Icons.Default.FitnessCenter,
                        actionLabel = "Create exercise",
                        onAction = onAddExerciseClick,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 108.dp) // #17: ≥88dp gulv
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
                                        selectedCount = item.variants.count {
                                            selectedIds.contains(it.exercise.id)
                                        },
                                        isSelecting = isSwapMode || isBatchAddMode || selectionMode,
                                        isSingleSelect = isSwapMode,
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

    // #13/#15: muskel-sheet med eksplicit X + cirkel-radio (U3) på ALLE rækker.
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
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "SELECT MUSCLE GROUP",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { showMuscleFilterSheet = false },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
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
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(PrimaryActionHeight)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "All Muscle Groups",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.weight(1f)
                                )
                                SelectionIndicator(isSelected = isSelected, isSingleSelect = true)
                            }
                        }
                    }
                    items(MuscleGroup.entries.toList()) { muscle ->
                        val isSelected = uiState.filterMuscle == muscle
                        val label = muscle.name
                            .replace("_", " ")
                            .lowercase()
                            .replaceFirstChar { it.uppercase(Locale.ENGLISH) }
                        Surface(
                            onClick = {
                                viewModel.setMuscleFilter(muscle)
                                showMuscleFilterSheet = false
                            },
                            shape = MaterialTheme.shapes.medium,
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(PrimaryActionHeight)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.weight(1f)
                                )
                                SelectionIndicator(isSelected = isSelected, isSingleSelect = true)
                            }
                        }
                    }
                }
            }
        }
    }

    // #13/#14: brand-sheet med eksplicit X + adfærdsmatchende undertekst; overflow bevaret (funktionelt, K28).
    activeBrandPickerGroup?.let { group ->
        BrandPickerBottomSheet(
            group = group,
            favoriteIds = uiState.favoriteIds,
            // A grouped exercise has to reach selection the same way a single one does. It used to
            // call onExerciseClick unconditionally, which the program builder's navigation defines
            // as a no-op while picking — so every exercise that had brand variants was impossible
            // to add to a program: the sheet opened, a brand was tapped, the sheet closed, nothing
            // happened. Only exercises without variants could be selected at all.
            isSelecting = isSwapMode || isBatchAddMode || selectionMode,
            isSingleSelect = isSwapMode,
            selectedIds = selectedIds,
            onSelectVariant = { exerciseId ->
                when {
                    isSwapMode -> {
                        viewModel.toggleExerciseSelection(exerciseId, isSwapMode = true)
                        // Swap replaces exactly one exercise, so the choice is complete here.
                        viewModel.closeBrandPicker()
                    }
                    // Stays open: picking two brands of the same movement is a normal thing to
                    // want, and reopening the sheet for each one is the tax for closing it.
                    isBatchAddMode || selectionMode ->
                        viewModel.toggleExerciseSelection(exerciseId, isSwapMode = false)

                    else -> {
                        viewModel.closeBrandPicker()
                        onExerciseClick(exerciseId)
                    }
                }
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
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = group.name.uppercase(Locale.ENGLISH),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                group.variants.forEach { variant ->
                    val brandName = variant.exercise.brand?.ifBlank { "Standard / Custom" } ?: "Standard / Custom"
                    val isFav = variant.exercise.id in favoriteIds
                    val isPicked = isSelecting && variant.exercise.id in selectedIds
                    var showBrandMenu by remember { mutableStateOf(false) }

                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectVariant(variant.exercise.id)
                        },
                        shape = MaterialTheme.shapes.medium,
                        color = if (isPicked) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(
                            1.dp,
                            if (isPicked) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant
                        ),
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
                    // LB2: not null. This star is the ONLY thing that distinguishes a
                    // favourited exercise from any other in the list — it carries state, not
                    // decoration, so a screen reader that skips it cannot tell the two apart
                    // and cannot tell why the Favorites filter kept this row.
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
    IronLogGroupHeader(uppercaseLabel = true, title = title.replace("_", " "), trailing = {
        RowCountBadge(filteredCount)
        Spacer(Modifier.width(4.dp))
        // #12: prose → Inter (RowStatus), ikke mono (RowMeta).
        RowStatus(if (showSplit) "/ $totalCount $unitLabel" else unitLabel)
    })
}

/**
 * @param isPartial some but not all of a group's brands are picked. Drawn as a dash rather than a
 *   tick, so a group row can sit in the same column as the exercise rows without claiming the whole
 *   group is selected. Ignored when [isSingleSelect].
 */
@Composable
private fun SelectionIndicator(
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

// Pre-existing død kode (K5/K6): ingen call-site i filen. Efterladt uændret for at
// holde denne leverance til compile-fix + audit-anvendelse; fjernes ved separat anmodning.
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
            IronLogSheetHeader(onClose = onDismiss) {
                Text(
                    text = meta.exercise.name.uppercase(Locale.ENGLISH),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
            }
            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)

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
    /**
     * How many of this group's brands are currently picked. The row is the only thing left on
     * screen once the brand sheet closes, so without this a selection lands invisibly and the tap
     * is indistinguishable from one that did nothing.
     */
    selectedCount: Int,
    /** Picking rather than browsing — the row then carries an indicator like every other row. */
    isSelecting: Boolean,
    isSingleSelect: Boolean,
    onClick: () -> Unit
) {
    val equipName = group.equipment?.name?.replace("_", " ")?.lowercase()?.replaceFirstChar { it.uppercase(Locale.ENGLISH) }
    val brandsPart = if (equipName != null) "$equipName · ${group.variants.size} brands"
    else "${group.variants.size} brands"
    val subtitle = if (selectedCount > 0) "$brandsPart · $selectedCount selected" else brandsPart

    IronLogRow(
        modifier = Modifier.fillMaxWidth(),
        accentBar = false,
        showDivider = true,
        startPadding = ScreenPadding,
        minHeight = SetRowHeight,
        onClick = onClick,
        leading = if (isSelecting) {
            {
                // State, not a separate control: which brand to pick can only be answered in the
                // sheet, so the whole row — indicator included — opens it. Leaving the slot empty
                // instead put gaps in a column of checkboxes, which read as "this row cannot be
                // selected" — the very thing that made the missing branch hard to spot.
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