package com.example.mymenuapp.ui.screens.training.exercises.library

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
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.nav.MultiPaneMinWidthBreakpoint
import com.example.mymenuapp.nav.WideListMaxWidth
import com.example.mymenuapp.nav.adaptiveMaxWidth
import com.example.mymenuapp.nav.rememberWindowWidthDp
import com.example.mymenuapp.ui.components.CompactIndustrialTopBar
import com.example.mymenuapp.ui.components.EmptyStateCompact
import com.example.mymenuapp.ui.components.ExerciseFilterBar
import com.example.mymenuapp.ui.components.ExerciseListSkeleton
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IronLogRootHeader
import com.example.mymenuapp.ui.components.IronLogSheetSearchField
import com.example.mymenuapp.ui.components.IronLogSnackbarHost
import com.example.mymenuapp.ui.components.LocalBottomBarPadding
import com.example.mymenuapp.ui.components.displayName
import com.example.mymenuapp.ui.screens.analytics.ExerciseDetailSheet
import com.example.mymenuapp.ui.screens.analytics.chartPeriodSpanLabel
import com.example.mymenuapp.ui.theme.BottomBarPadding
import com.example.mymenuapp.ui.theme.PrimaryActionHeight
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SignalRole
import com.example.mymenuapp.ui.theme.footerTopEdge

// Testhåndtag: rækken rulles og fanges alene i ExerciseLibraryScreenshotTest.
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

    // Editoren sletter selv og lægger id og navn her, så Undo kan tilbydes efter den er lukket (DS-012).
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

    // Ny søgning eller filter starter forfra: listen kan stå langt nede fra det forrige resultat.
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

    // Et filter uden match er ikke et tomt bibliotek.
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

    // Favoritter slået til uden favoritter er hverken tomt filter eller tomt bibliotek.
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

    // Samme mønster som programlisten: FAB skjules, når midten selv tilbyder oprettelse.
    val showsEmptyCreateCta = remember(uiState.isLoading, uiState.loadFailed, uiState.groupedExercises, hasFilters, favoritesUnstarted) {
        !uiState.isLoading &&
            !uiState.loadFailed &&
            uiState.groupedExercises.isEmpty() &&
            !hasFilters &&
            !favoritesUnstarted
    }

    // I valgtilstand vælges den nye øvelse selv, når den kommer tilbage fra oprettelsen.
    val onCreateExercise = {
        viewModel.prepareCreateWhileSelecting()
        onAddExerciseClick()
    }

    // Gemt-øvelse kommer tilbage fra edit-ruten med navnet på savedStateHandle.
    LaunchedEffect(savedExerciseName) {
        val name = savedExerciseName ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(if (selectionMode) "$name saved and selected" else "$name saved")
        onConsumeSavedExercise()
    }

    // Blød sletning: Undo gendanner rækken; snackbaren forsvinder af sig selv ellers.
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

    // Annulleret oprettelse efterlader ikke et mærke, der vælger den næste øvelse. Kom der et gemt-signal
    // tilbage fra editoren (navnet), må mærket blive: Room-flowet kan levere id'et efter ON_RESUME.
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
            // Sletning sker straks med Undo i snackbaren; ingen bekræftelsesdialog (#125.3).
            // Skeleton mens debounce(300) løber; ellers blinker tom-tilstanden ved hvert tastetryk.
            if (uiState.isLoading) {
                ExerciseListSkeleton(
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .then(if (isWide) Modifier.adaptiveMaxWidth(WideListMaxWidth) else Modifier)
                )
            } else if (uiState.loadFailed) {
                // Fejlet læsning er ikke en tom database; ellers beder skærmen om at oprette den første øvelse.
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

    // Brand-arket: eksplicit X og en undertekst, der matcher handlingen.
    activeBrandPickerGroup?.let { group ->
        BrandPickerBottomSheet(
            group = group,
            favoriteIds = uiState.favoriteIds,
            e1RmByExerciseId = uiState.e1RmByExerciseId,
            // Grupperede øvelser vælges som enkeltøvelser; picking-navigation er en no-op.
            isSelecting = isBatchAddMode || selectionMode,
            isSingleSelect = false,
            selectedIds = selectedIds,
            onSelectVariant = { exerciseId ->
                // Bliver åben: at vælge to brands af samme bevægelse er normalt.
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

    // UX-022: historik og e1RM for én øvelse; editoren nås fra rækkens ⋮ eller arkets footer.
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

/** Navngiver de aktive filtre, så et tomt resultat ikke efterlader brugeren i tvivl om hvorfor. */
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
