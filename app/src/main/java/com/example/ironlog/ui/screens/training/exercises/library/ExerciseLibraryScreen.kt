package com.example.ironlog.ui.screens.training.exercises.library

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.findNavController
import com.composables.icons.lucide.CircleAlert
import com.composables.icons.lucide.Dumbbell
import com.composables.icons.lucide.FilterX
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.Star
import com.composables.icons.lucide.TriangleAlert
import com.example.ironlog.data.models.EquipmentType
import com.example.ironlog.data.models.MuscleGroup
import com.example.ironlog.nav.MultiPaneMinWidthBreakpoint
import com.example.ironlog.nav.WideListMaxWidth
import com.example.ironlog.nav.adaptiveMaxWidth
import com.example.ironlog.nav.rememberWindowWidthDp
import com.example.ironlog.ui.components.CompactIndustrialTopBar
import com.example.ironlog.ui.components.EmptyStateCompact
import com.example.ironlog.ui.components.ExerciseFilterBar
import com.example.ironlog.ui.components.ExerciseListSkeleton
import com.example.ironlog.ui.components.IronLogConfirmDialog
import com.example.ironlog.ui.components.IronLogPrimaryButton
import com.example.ironlog.ui.components.IronLogRootHeader
import com.example.ironlog.ui.components.IronLogSheetSearchField
import com.example.ironlog.ui.components.IronLogSnackbarHost
import com.example.ironlog.ui.components.LocalBottomBarPadding
import com.example.ironlog.ui.components.displayName
import com.example.ironlog.ui.screens.analytics.ExerciseDetailSheet
import com.example.ironlog.ui.screens.analytics.chartPeriodSpanLabel
import com.example.ironlog.ui.theme.BottomBarPadding
import com.example.ironlog.ui.theme.PrimaryActionHeight
import com.example.ironlog.ui.theme.ScreenPadding
import com.example.ironlog.ui.theme.SignalRole
import com.example.ironlog.ui.theme.footerTopEdge

// Test tag: the row is scrolled and captured alone in ExerciseLibraryScreenshotTest.
internal const val ExerciseLibraryChipRowTag = "exercise-library-chip-row"
internal const val ExerciseLibraryListTag = "exercise-library-list"

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ExerciseLibraryScreen(
    onBack: () -> Unit,
    onBatchAdd: (List<Long>) -> Unit,
    onAddExerciseClick: () -> Unit,
    onEditExerciseClick: (Long) -> Unit,
    isBatchAddMode: Boolean = false,
    savedExerciseName: String? = null,
    onConsumeSavedExercise: () -> Unit = {},
    hasPendingSavedResult: () -> Boolean = { false },
    onOpenSettings: () -> Unit = {},
    navController: NavController? = null,
    viewModel: ExerciseLibraryViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedIds by viewModel.selectedIds.collectAsStateWithLifecycle()
    val selectionMode by viewModel.selectionMode.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val activeBrandPickerGroup by viewModel.activeBrandPickerGroup.collectAsStateWithLifecycle()
    val deletedExercise by viewModel.deletedExercise.collectAsStateWithLifecycle()
    val exerciseDetail by viewModel.exerciseDetail.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }
    val isWide = rememberWindowWidthDp() >= MultiPaneMinWidthBreakpoint

    val view = LocalView.current
    val effectiveNavController = navController ?: remember(view) {
        try {
            view.findNavController()
        } catch (_: Exception) {
            null
        }
    }

    LaunchedEffect(effectiveNavController) {
        val handle = effectiveNavController?.currentBackStackEntry?.savedStateHandle ?: return@LaunchedEffect
        handle.getStateFlow<Long?>("created_exercise_id", null).collect { createdId ->
            if (createdId != null) {
                viewModel.onCreatedExerciseResult(createdId)
                handle.remove<Long>("created_exercise_id")
            }
        }
    }

    // The editor deletes itself and puts id and name here, so Undo can be offered after it closes.
    LaunchedEffect(effectiveNavController) {
        val handle = effectiveNavController?.currentBackStackEntry?.savedStateHandle ?: return@LaunchedEffect
        handle.getStateFlow<Long?>("deleted_exercise_id", null).collect { deletedId ->
            if (deletedId != null) {
                val name = handle.get<String>("deleted_exercise_name").orEmpty()
                viewModel.onExerciseDeletedFromEditor(deletedId, name)
                handle.remove<Long>("deleted_exercise_id")
                handle.remove<String>("deleted_exercise_name")
            }
        }
    }

    LaunchedEffect(isBatchAddMode) {
        if (isBatchAddMode) {
            viewModel.toggleSelectionMode(true)
        }
    }

    // A new search or filter starts over: the list can sit far down from the previous result.
    var filterScrollInitialized by remember { mutableStateOf(false) }
    LaunchedEffect(
        uiState.searchQuery,
        uiState.filterMuscle,
        uiState.filterEquipmentType,
        uiState.filterFavoritesOnly,
        uiState.filterRecentOnly
    ) {
        if (filterScrollInitialized) {
            listState.scrollToItem(0)
        } else {
            filterScrollInitialized = true
        }
    }

    // A filter with no match is not an empty library.
    val hasFilters = remember(
        uiState.filterMuscle,
        uiState.filterEquipmentType,
        uiState.filterFavoritesOnly,
        uiState.filterRecentOnly,
        searchQuery
    ) {
        uiState.filterMuscle != null ||
            uiState.filterEquipmentType != null ||
            uiState.filterFavoritesOnly ||
            uiState.filterRecentOnly ||
            searchQuery.isNotBlank()
    }

    // Favorites on without favorites is neither an empty filter nor an empty library.
    val favoritesUnstarted = remember(
        uiState.filterFavoritesOnly,
        uiState.favoriteIds,
        uiState.filterMuscle,
        uiState.filterEquipmentType,
        uiState.filterRecentOnly,
        searchQuery
    ) {
        uiState.filterFavoritesOnly &&
            uiState.favoriteIds.isEmpty() &&
            uiState.filterMuscle == null &&
            uiState.filterEquipmentType == null &&
            !uiState.filterRecentOnly &&
            searchQuery.isBlank()
    }

    // Same pattern as the program list: FAB is hidden when the center itself offers creation.
    val showsEmptyCreateCta = remember(uiState.isLoading, uiState.loadFailed, uiState.groupedExercises, hasFilters, favoritesUnstarted) {
        !uiState.isLoading &&
            !uiState.loadFailed &&
            uiState.groupedExercises.isEmpty() &&
            !hasFilters &&
            !favoritesUnstarted
    }

    // In selection mode the new exercise selects itself when it returns from creation.
    val onCreateExercise = {
        viewModel.prepareCreateWhileSelecting()
        onAddExerciseClick()
    }

    // Saved exercise returns from the edit route with the name on savedStateHandle.
    LaunchedEffect(savedExerciseName) {
        val name = savedExerciseName ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(if (selectionMode) "$name saved and selected" else "$name saved")
        onConsumeSavedExercise()
    }

    // Soft delete: Undo restores the row; the snackbar disappears by itself otherwise.
    LaunchedEffect(deletedExercise) {
        val deleted = deletedExercise ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = "${deleted.name} removed",
            actionLabel = "Undo",
            duration = SnackbarDuration.Short
        )
        if (result == SnackbarResult.ActionPerformed) viewModel.undoDelete() else viewModel.consumeDeleted()
    }
    LaunchedEffect(errorMessage) {
        val message = errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.consumeError()
    }

    // Cancelled creation leaves no mark selecting the next exercise; a saved signal returning from the editor keeps the mark, since Room may deliver the id after ON_RESUME.
    val currentSavedName by rememberUpdatedState(savedExerciseName)
    val currentHasPendingSaved by rememberUpdatedState(hasPendingSavedResult)
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (currentSavedName == null && !currentHasPendingSaved()) viewModel.cancelPendingCreate()
    }

    var showDiscardSelectionDialog by rememberSaveable { mutableStateOf(false) }
    val handleSelectionBack = {
        if (selectedIds.isNotEmpty()) {
            showDiscardSelectionDialog = true
        } else if (isBatchAddMode) {
            onBack()
        } else {
            viewModel.toggleSelectionMode(false)
        }
    }
    BackHandler(enabled = selectionMode, onBack = handleSelectionBack)

    if (showDiscardSelectionDialog && selectedIds.isNotEmpty()) {
        IronLogConfirmDialog(
            title = "Discard ${selectedIds.size} selected?",
            body = if (selectedIds.size == 1) "1 selected exercise won't be added."
            else "${selectedIds.size} selected exercises won't be added.",
            confirmLabel = "Discard",
            dismissLabel = "Keep selecting",
            icon = Lucide.TriangleAlert,
            onConfirm = {
                showDiscardSelectionDialog = false
                viewModel.toggleSelectionMode(false)
                if (isBatchAddMode) onBack()
            },
            onDismiss = { showDiscardSelectionDialog = false }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            IronLogSnackbarHost(
                hostState = snackbarHostState,
                modifier = if (selectionMode) {
                    Modifier.padding(bottom = 8.dp)
                } else {
                    Modifier
                        .padding(bottom = 16.dp + LocalBottomBarPadding.current)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                }
            )
        },
        topBar = {
            if (selectionMode) {
                CompactIndustrialTopBar(
                    title = "${selectedIds.size} selected",
                    onBack = handleSelectionBack
                )
            } else {
                IronLogRootHeader(
                    title = "Exercises",
                    onBack = onBack.takeIf { isBatchAddMode },
                    onOpenSettings = onOpenSettings,
                    actions = {
                        if (!showsEmptyCreateCta && !uiState.loadFailed && !isBatchAddMode) {
                            IconButton(
                                onClick = onCreateExercise,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Lucide.Plus,
                                    contentDescription = "Create exercise",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                )
            }
        },
        bottomBar = {
            if (selectionMode) {
                val count = selectedIds.size
                val addLabel = when (count) {
                    0 -> "Select exercises"
                    1 -> "Add 1 exercise"
                    else -> "Add $count exercises"
                }
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 8.dp,
                    modifier = Modifier.footerTopEdge()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(BottomBarPadding)
                    ) {
                        IronLogPrimaryButton(
                            text = addLabel,
                            onClick = {
                                onBatchAdd(selectedIds.toList())
                                viewModel.toggleSelectionMode(false)
                            },
                            enabled = selectedIds.isNotEmpty(),
                            height = PrimaryActionHeight,
                            modifier = if (isWide) {
                                Modifier.adaptiveMaxWidth(WideListMaxWidth)
                            } else {
                                Modifier.fillMaxWidth()
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            // Deletion happens immediately with Undo in the snackbar; skeleton covers debounce(300) so the empty state does not blink.
            if (uiState.isLoading) {
                ExerciseListSkeleton(
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .then(if (isWide) Modifier.adaptiveMaxWidth(WideListMaxWidth) else Modifier)
                )
            } else if (uiState.loadFailed) {
                // A failed read is not an empty database; otherwise the screen asks to create the first exercise.
                EmptyStateCompact(
                    title = "Could not load exercises",
                    subtitle = "Your library is still saved. Try again.",
                    icon = Lucide.CircleAlert,
                    role = SignalRole.DANGER,
                    actionLabel = "Try again",
                    onAction = { viewModel.loadExercises() },
                    modifier = Modifier.align(Alignment.Center)
                )
            } else if (showsEmptyCreateCta) {
                EmptyStateCompact(
                    title = "No exercises yet",
                    icon = Lucide.Dumbbell,
                    actionLabel = "Create exercise",
                    onAction = onCreateExercise,
                    modifier = Modifier.align(Alignment.Center)
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (isWide) Modifier.adaptiveMaxWidth(WideListMaxWidth) else Modifier)
                        .testTag(ExerciseLibraryListTag),
                    contentPadding = PaddingValues(
                        bottom = 24.dp + if (selectionMode) 0.dp else LocalBottomBarPadding.current
                    )
                ) {
                    item(key = "filter_bar", contentType = "filter_bar") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = ScreenPadding, vertical = 8.dp)
                        ) {
                            IronLogSheetSearchField(
                                value = searchQuery,
                                onValueChange = viewModel::onSearchQueryChanged,
                                placeholder = "Search exercises",
                                height = PrimaryActionHeight
                            )
                            Spacer(Modifier.height(8.dp))
                            ExerciseFilterBar(
                                selectedMuscle = uiState.filterMuscle,
                                onSelectMuscle = viewModel::setMuscleFilter,
                                selectedEquipment = uiState.filterEquipmentType,
                                onSelectEquipment = viewModel::setEquipmentTypeFilter,
                                favoritesOnly = uiState.filterFavoritesOnly,
                                onToggleFavoritesOnly = { viewModel.setFavoritesOnlyFilter(!uiState.filterFavoritesOnly) },
                                recentOnly = uiState.filterRecentOnly,
                                onToggleRecentOnly = { viewModel.setRecentOnlyFilter(!uiState.filterRecentOnly) },
                                fadeColor = MaterialTheme.colorScheme.background,
                                modifier = Modifier.testTag(ExerciseLibraryChipRowTag)
                            )
                        }
                    }

                    if (favoritesUnstarted) {
                        item(key = "favorites_empty", contentType = "empty_state") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillParentMaxHeight(0.75f),
                                contentAlignment = Alignment.Center
                            ) {
                                EmptyStateCompact(
                                    title = "No favorites yet",
                                    subtitle = "Open any exercise's ⋮ menu and choose Add favorite.",
                                    icon = Lucide.Star,
                                    actionLabel = "Show all exercises",
                                    onAction = { viewModel.setFavoritesOnlyFilter(false) }
                                )
                            }
                        }
                    } else if (uiState.groupedExercises.isEmpty() && hasFilters) {
                        val summary = activeFilterSummary(
                            query = searchQuery,
                            muscle = uiState.filterMuscle,
                            equipment = uiState.filterEquipmentType,
                            favoritesOnly = uiState.filterFavoritesOnly,
                            recentOnly = uiState.filterRecentOnly
                        )
                        item(key = "no_matching_exercises", contentType = "empty_state") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillParentMaxHeight(0.75f)
                                    .padding(horizontal = ScreenPadding),
                                contentAlignment = Alignment.Center
                            ) {
                                EmptyStateCompact(
                                    title = "No matching exercises",
                                    subtitle = summary?.let { "Filtered by $it" },
                                    icon = Lucide.FilterX,
                                    actionLabel = "Clear filters",
                                    onAction = {
                                        viewModel.setMuscleFilter(null)
                                        viewModel.setEquipmentTypeFilter(null)
                                        viewModel.setFavoritesOnlyFilter(false)
                                        viewModel.setRecentOnlyFilter(false)
                                        viewModel.onSearchQueryChanged("")
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    } else {
                        exerciseLibraryGroups(
                            uiState = uiState,
                            selectedIds = selectedIds,
                            selectionMode = selectionMode,
                            isBatchAddMode = isBatchAddMode,
                            viewModel = viewModel,
                            onOpenDetail = viewModel::openExerciseDetail,
                            onEditExerciseClick = onEditExerciseClick
                        )
                    }
                }
            }
        }
    }

    // Brand sheet: explicit X and a subtitle matching the action.
    activeBrandPickerGroup?.let { group ->
        BrandPickerBottomSheet(
            group = group,
            favoriteIds = uiState.favoriteIds,
            e1RmByExerciseId = uiState.e1RmByExerciseId,
            // Grouped exercises select like single exercises; picking navigation is a no-op.
            isSelecting = isBatchAddMode || selectionMode,
            isSingleSelect = false,
            selectedIds = selectedIds,
            onSelectVariant = { exerciseId ->
                // Stays open: selecting two brands of the same movement is normal.
                if (isBatchAddMode || selectionMode) {
                    viewModel.toggleExerciseSelection(exerciseId)
                } else {
                    viewModel.closeBrandPicker()
                    viewModel.openExerciseDetail(exerciseId)
                }
            },
            onToggleFavorite = { exerciseId ->
                viewModel.toggleFavorite(exerciseId)
            },
            onEditVariant = { exerciseId ->
                viewModel.closeBrandPicker()
                onEditExerciseClick(exerciseId)
            },
            onDeleteVariant = { exerciseId ->
                viewModel.closeBrandPicker()
                viewModel.deleteExercise(exerciseId)
            },
            onAddBrand = { brandName -> viewModel.addBrandToGroup(group, brandName) },
            initialAddingBrand = uiState.brandPickerStartAdding,
            onDismiss = { viewModel.closeBrandPicker() }
        )
    }

    // History and e1RM for one exercise; the editor is reached from the row's ⋮ or the sheet footer.
    exerciseDetail?.let { detail ->
        ExerciseDetailSheet(
            detail = detail,
            span = chartPeriodSpanLabel(LibraryDetailPeriod),
            onEditExercise = {
                viewModel.dismissExerciseDetail()
                onEditExerciseClick(detail.exerciseId)
            },
            onDismiss = viewModel::dismissExerciseDetail
        )
    }
}

// Names the active filters so an empty result does not leave the user wondering why.
internal fun activeFilterSummary(
    query: String,
    muscle: MuscleGroup?,
    equipment: EquipmentType?,
    favoritesOnly: Boolean,
    recentOnly: Boolean = false
): String? = listOfNotNull(
    query.trim().takeIf { it.isNotEmpty() }?.let { "\"$it\"" },
    muscle?.displayName(),
    equipment?.displayName(),
    if (favoritesOnly) "Favorites" else null,
    if (recentOnly) "Recent" else null
).joinToString(" · ").ifEmpty { null }
