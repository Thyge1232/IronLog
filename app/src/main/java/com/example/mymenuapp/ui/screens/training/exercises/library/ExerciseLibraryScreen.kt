package com.example.mymenuapp.ui.screens.training.exercises.library

import com.example.mymenuapp.ui.components.LocalBottomBarPadding
import androidx.compose.ui.platform.LocalView
import androidx.navigation.NavController
import androidx.navigation.findNavController
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.ui.components.CompactIndustrialTopBar
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FilterAltOff
import androidx.compose.material.icons.filled.FitnessCenter
import com.example.mymenuapp.ui.components.EmptyStateCompact
import com.example.mymenuapp.ui.components.ExerciseListSkeleton
import com.example.mymenuapp.ui.components.IronLogBottomSheet
import com.example.mymenuapp.ui.components.IronLogFilterChip
import com.example.mymenuapp.ui.components.IronLogRootHeader
import com.example.mymenuapp.ui.components.IronLogSelectableRow
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.ui.components.IronLogSheetSearchField
import com.example.mymenuapp.ui.components.IronLogSheetSection
import com.example.mymenuapp.ui.components.displayName
import com.example.mymenuapp.ui.screens.analytics.ExerciseDetailSheet
import com.example.mymenuapp.ui.screens.analytics.chartPeriodSpanLabel
import com.example.mymenuapp.ui.components.IronLogExtendedFab
import com.example.mymenuapp.ui.components.rememberCollapsingFabExpandedState
import com.example.mymenuapp.ui.components.scrollAwareFadeEdges
import com.example.mymenuapp.ui.components.scrollAwareFadeEdgesVertical
import com.example.mymenuapp.ui.theme.SignalRole
import com.example.mymenuapp.ui.theme.PrimaryActionHeight
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SheetSectionContainer
import com.composables.icons.lucide.Filter
import com.composables.icons.lucide.Lucide
import java.util.Locale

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

    val chipScrollState = rememberLazyListState()
    val canScrollLeft by remember { derivedStateOf { chipScrollState.canScrollBackward } }
    val canScrollRight by remember { derivedStateOf { chipScrollState.canScrollForward } }
    var showMuscleFilterSheet by rememberSaveable { mutableStateOf(false) }

    val fabExpanded by rememberCollapsingFabExpandedState(listState)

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

    // Rul i listen lukker muskelarket: et rul er en handling på et resultat, man ikke kan se hele.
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

    // Ny søgning eller filter starter forfra: listen kan stå langt nede fra det forrige resultat.
    var filterScrollInitialized by remember { mutableStateOf(false) }
    LaunchedEffect(
        uiState.searchQuery,
        uiState.filterMuscle,
        uiState.filterEquipmentType,
        uiState.filterFavoritesOnly
    ) {
        if (filterScrollInitialized) {
            listState.scrollToItem(0)
        } else {
            filterScrollInitialized = true
        }
    }

    // Et filter uden match er ikke et tomt bibliotek.
    val hasFilters = remember(uiState.filterMuscle, uiState.filterEquipmentType, uiState.filterFavoritesOnly, searchQuery) {
        uiState.filterMuscle != null ||
            uiState.filterEquipmentType != null ||
            uiState.filterFavoritesOnly ||
            searchQuery.isNotBlank()
    }

    // Favoritter slået til uden favoritter er hverken tomt filter eller tomt bibliotek.
    val favoritesUnstarted = remember(uiState.filterFavoritesOnly, uiState.favoriteIds, uiState.filterMuscle, uiState.filterEquipmentType, searchQuery) {
        uiState.filterFavoritesOnly &&
            uiState.favoriteIds.isEmpty() &&
            uiState.filterMuscle == null &&
            uiState.filterEquipmentType == null &&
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

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .padding(bottom = 16.dp + LocalBottomBarPadding.current)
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
                                    fontWeight = FontWeight(650)
                                )
                            }
                        }
                    )
                } else {
                    IronLogRootHeader(
                        title = "Exercises",
                        onBack = onBack.takeIf { isBatchAddMode },
                        onOpenSettings = onOpenSettings
                    )
                }

                // First-run: uden øvelser er der intet at søge i eller filtrere (§3-B8c).
                if (!showsEmptyCreateCta) {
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
                        LazyRow(
                            state = chipScrollState,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag(ExerciseLibraryChipRowTag)
                                .scrollAwareFadeEdges(
                                    color = MaterialTheme.colorScheme.background,
                                    canScrollLeft = canScrollLeft,
                                    canScrollRight = canScrollRight,
                                    fadeWidth = 24.dp
                                )
                        ) {
                            item {
                                val muscleLabel = uiState.filterMuscle?.displayName() ?: "All muscles"
                                IronLogFilterChip(
                                    modifier = Modifier.semantics { role = Role.DropdownList },
                                    selected = uiState.filterMuscle != null,
                                    onClick = {
                                        showMuscleFilterSheet = true
                                    },
                                    trailingIcon = {
                                        Icon(
                                            Icons.Default.ArrowDropDown,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    label = { Text(muscleLabel) }
                                )
                            }
                            item {
                                IronLogFilterChip(
                                    selected = uiState.filterFavoritesOnly,
                                    onClick = {
                                        viewModel.setFavoritesOnlyFilter(!uiState.filterFavoritesOnly)
                                    },
                                    leadingIcon = {
                                        Icon(
                                            if (uiState.filterFavoritesOnly) Icons.Default.Star else Icons.Default.StarBorder,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    label = { Text("Favorites") }
                                )
                            }
                            items(EquipmentType.entries, key = { it.name }) { equipment ->
                                IronLogFilterChip(
                                    selected = uiState.filterEquipmentType == equipment,
                                    onClick = {
                                        val next = if (uiState.filterEquipmentType == equipment) null
                                        else equipment
                                        viewModel.setEquipmentTypeFilter(next)
                                    },
                                    label = { Text(equipment.displayName()) }
                                )
                            }
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            if (!showsEmptyCreateCta && !uiState.loadFailed && !selectionMode && !isBatchAddMode) {
                IronLogExtendedFab(
                    expanded = fabExpanded,
                    onClick = onCreateExercise,
                    text = {
                        Text(
                            "Create exercise",
                            style = MaterialTheme.typography.labelLarge
                        )
                    },
                    icon = {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    contentDescription = "Create exercise",
                    modifier = Modifier.padding(bottom = LocalBottomBarPadding.current)
                )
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
                ExerciseListSkeleton(modifier = Modifier.padding(top = 8.dp))
            } else if (uiState.loadFailed) {
                // Fejlet læsning er ikke en tom database; ellers beder skærmen om at oprette den første øvelse.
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
                if (favoritesUnstarted) {
                    EmptyStateCompact(
                        title = "No favorites yet",
                        subtitle = "Open any exercise's ⋮ menu and choose Add favorite.",
                        icon = Icons.Default.StarBorder,
                        actionLabel = "Show all exercises",
                        onAction = { viewModel.setFavoritesOnlyFilter(false) },
                        modifier = Modifier.align(Alignment.Center)
                    )
                } else if (hasFilters) {
                    val summary = activeFilterSummary(
                        query = searchQuery,
                        muscle = uiState.filterMuscle,
                        equipment = uiState.filterEquipmentType,
                        favoritesOnly = uiState.filterFavoritesOnly
                    )
                    // FAB'en er den ene oprettelsesvej; en ekstra knap her gav to indgange til samme handling (UX-042).
                    EmptyStateCompact(
                        title = "No matching exercises",
                        subtitle = summary?.let { "Filtered by $it" },
                        icon = Icons.Default.FilterAltOff,
                        actionLabel = "Clear filters",
                        onAction = {
                            viewModel.setMuscleFilter(null)
                            viewModel.setEquipmentTypeFilter(null)
                            viewModel.setFavoritesOnlyFilter(false)
                            viewModel.onSearchQueryChanged("")
                        },
                        modifier = Modifier
                            .align(Alignment.Center)
                            .fillMaxWidth()
                            .padding(horizontal = ScreenPadding)
                    )
                } else {
                    EmptyStateCompact(
                        title = "No exercises yet",
                        icon = Icons.Default.FitnessCenter,
                        actionLabel = "Create exercise",
                        onAction = onCreateExercise,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag(ExerciseLibraryListTag),
                    contentPadding = PaddingValues(bottom = 108.dp + LocalBottomBarPadding.current) // #17: ≥88dp gulv
                ) {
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

    // Muskel-sheet: eksplicit X + cirkel-radio på alle rækker.
    if (showMuscleFilterSheet) {
        IronLogBottomSheet(
            onDismissRequest = { showMuscleFilterSheet = false },
            header = {
                IronLogSheetHeader(
                    onClose = { showMuscleFilterSheet = false },
                    icon = Lucide.Filter,
                    closeContentDescription = "Close muscle filter"
                ) {
                    Text(text = "Select muscle group", modifier = Modifier.weight(1f))
                }
            }
        ) {
            Spacer(Modifier.height(12.dp))
            val listState = rememberLazyListState()
            IronLogSheetSection(title = null) {
                LazyColumn(
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .scrollAwareFadeEdgesVertical(
                            color = SheetSectionContainer,
                            canScrollUp = listState.canScrollBackward,
                            canScrollDown = listState.canScrollForward
                        )
                ) {
                    item {
                        val isSelected = uiState.filterMuscle == null
                        IronLogSelectableRow(
                            selected = isSelected,
                            onClick = {
                                viewModel.setMuscleFilter(null)
                                showMuscleFilterSheet = false
                            }
                        ) { Text(text = "All muscle groups") }
                    }
                    items(MuscleGroup.entries.toList(), key = { it.name }) { muscle ->
                        val isSelected = uiState.filterMuscle == muscle
                        val label = muscle.name
                            .replace("_", " ")
                            .lowercase(Locale.ENGLISH)
                            .replaceFirstChar { it.uppercase(Locale.ENGLISH) }
                        IronLogSelectableRow(
                            selected = isSelected,
                            onClick = {
                                viewModel.setMuscleFilter(muscle)
                                showMuscleFilterSheet = false
                            }
                        ) { Text(text = label) }
                    }
                }
            }
            Spacer(Modifier.navigationBarsPadding().height(8.dp))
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
    favoritesOnly: Boolean
): String? = listOfNotNull(
    query.trim().takeIf { it.isNotEmpty() }?.let { "\"$it\"" },
    muscle?.displayName(),
    equipment?.displayName(),
    if (favoritesOnly) "Favorites" else null
).joinToString(" · ").ifEmpty { null }
