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
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mymenuapp.data.local.ExerciseDao
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import com.example.mymenuapp.ui.components.CompactIndustrialTopBar
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FilterAltOff
import androidx.compose.material.icons.filled.FitnessCenter
import com.example.mymenuapp.ui.components.EmptyStateCompact
import com.example.mymenuapp.ui.components.ExerciseListSkeleton
import com.example.mymenuapp.ui.components.IronLogFilterChip
import com.example.mymenuapp.ui.components.IronLogGroupHeader
import com.example.mymenuapp.ui.components.displayName
import com.example.mymenuapp.ui.components.IronLogExtendedFab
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
import com.example.mymenuapp.ui.components.scrollAwareFadeEdgesVertical
import com.example.mymenuapp.ui.theme.SignalRole
import com.example.mymenuapp.ui.theme.PrimaryActionHeight
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SetRowHeight
import com.example.mymenuapp.ui.theme.SheetPadding
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ExerciseLibraryScreen(
    onBack: () -> Unit,
    onExerciseClick: (Long) -> Unit,
    onBatchAdd: (List<Long>) -> Unit,
    onAddExerciseClick: () -> Unit,
    onEditExerciseClick: ((Long) -> Unit)? = null,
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
    val haptic = LocalHapticFeedback.current

    // Muskelfilteret lukkes ved første scroll i listen bagved. Arket dækker en liste hvis indhold
    // det selv bestemmer, så et rul under et åbent filter er en handling på et resultat man ikke
    // kan se hele.
    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) {
            showMuscleFilterSheet = false
        }
    }

    LaunchedEffect(isBatchAddMode) {
        if (isBatchAddMode) {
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
                        title = "${selectedIds.size} selected",
                        onBack = {
                            if (isBatchAddMode) onBack()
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
                                    "Add (${selectedIds.size})",
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    )
                } else {
                    CompactIndustrialTopBar(
                        title = "Exercise Library",
                        onBack = onBack
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = ScreenPadding, vertical = 8.dp)
                ) {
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
                                "Search exercise library",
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
                                MaterialTheme.colorScheme.surface,
                                canScrollLeft,
                                canScrollRight
                            )
                    ) {
                        item {
                            val muscleLabel = uiState.filterMuscle?.displayName() ?: "All"
                            IronLogFilterChip(
                                selected = uiState.filterMuscle != null,
                                onClick = {
                                    haptic.perform(TouchRole.TICK)
                                    showMuscleFilterSheet = true
                                },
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
                                onClick = {
                                    haptic.perform(TouchRole.TICK)
                                    viewModel.setFavoritesOnlyFilter(!uiState.filterFavoritesOnly)
                                },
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
                                    haptic.perform(TouchRole.TICK)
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
                                    haptic.perform(TouchRole.TICK)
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
                                    haptic.perform(TouchRole.TICK)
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
                IronLogExtendedFab(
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
                    },
                    contentDescription = "Create Exercise"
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
                    title = "Delete exercise from library?",
                    body = "Historical logs will be preserved.",
                    confirmLabel = "Delete",
                    onConfirm = { viewModel.confirmDelete() },
                    onDismiss = { viewModel.cancelDelete() }
                )
            }

            // isLoading gates the skeleton: debounce(300) delays the first emission, so without
            // this the empty state flashed on open and on every keystroke.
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
                // A filter that matches nothing is not an empty library; the lifter had to guess
                // which of four controls to undo from a message that named none of them.
                val hasFilters = uiState.filterMuscle != null ||
                        uiState.filterEquipmentType != null ||
                        uiState.filterFavoritesOnly ||
                        searchQuery.isNotBlank()

                // LB1: favourites-on with nothing favourited is neither an empty filter nor an
                // empty library; the honest state says where the star lives (each row's ⋮ menu).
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
                    exerciseLibraryGroups(
                        uiState = uiState,
                        selectedIds = selectedIds,
                        selectionMode = selectionMode,
                        isBatchAddMode = isBatchAddMode,
                        viewModel = viewModel,
                        onExerciseClick = onExerciseClick,
                        onEditExerciseClick = onEditExerciseClick
                    )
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
                    .padding(bottom = 16.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "SELECT MUSCLE GROUP",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f).semantics { heading() }
                    )
                    IconButton(
                        onClick = { showMuscleFilterSheet = false },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Close muscle filter",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                val listState = rememberLazyListState()
                LazyColumn(
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .scrollAwareFadeEdgesVertical(
                            color = MaterialTheme.colorScheme.surface,
                            canScrollUp = listState.canScrollBackward,
                            canScrollDown = listState.canScrollForward
                        )
                ) {
                    item {
                        val isSelected = uiState.filterMuscle == null
                        Surface(
                            onClick = {
                                haptic.perform(TouchRole.TICK)
                                viewModel.setMuscleFilter(null)
                                showMuscleFilterSheet = false
                            },
                            shape = MaterialTheme.shapes.medium,
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(PrimaryActionHeight)
                                .semantics {
                                    stateDescription = if (isSelected) "Selected" else "Not selected"
                                }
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
                    items(MuscleGroup.entries.toList(), key = { it.name }) { muscle ->
                        val isSelected = uiState.filterMuscle == muscle
                        val label = muscle.name
                            .replace("_", " ")
                            .lowercase()
                            .replaceFirstChar { it.uppercase(Locale.ENGLISH) }
                        Surface(
                            onClick = {
                                haptic.perform(TouchRole.TICK)
                                viewModel.setMuscleFilter(muscle)
                                showMuscleFilterSheet = false
                            },
                            shape = MaterialTheme.shapes.medium,
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(PrimaryActionHeight)
                                .semantics {
                                    stateDescription = if (isSelected) "Selected" else "Not selected"
                                }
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
            // Grupperede øvelser skal kunne vælges som enkeltøvelser; program builderens
            // navigation gør onExerciseClick til en no-op under picking.
            isSelecting = isBatchAddMode || selectionMode,
            isSingleSelect = false,
            selectedIds = selectedIds,
            onSelectVariant = { exerciseId ->
                // Stays open: picking two brands of the same movement is a normal thing to
                // want, and reopening the sheet for each one is the tax for closing it.
                if (isBatchAddMode || selectionMode) {
                    viewModel.toggleExerciseSelection(exerciseId)
                } else {
                    viewModel.closeBrandPicker()
                    onExerciseClick(exerciseId)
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
