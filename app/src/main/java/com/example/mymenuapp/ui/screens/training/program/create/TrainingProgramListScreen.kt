package com.example.mymenuapp.ui.screens.training.program.create

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.ArrowLeftRight
import com.composables.icons.lucide.Dumbbell
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.TriangleAlert
import com.example.mymenuapp.data.local.ProgramDao.ProgramSummary
import com.example.mymenuapp.domain.StarterSplitId
import com.example.mymenuapp.domain.StarterSplits
import com.example.mymenuapp.ui.components.EmptyStateCompact
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import com.example.mymenuapp.ui.components.IronLogRootHeader
import com.example.mymenuapp.ui.components.IronLogSnackbarHost
import com.example.mymenuapp.ui.components.IronLogTextInputDialog
import com.example.mymenuapp.ui.components.LocalBottomBarPadding
import com.example.mymenuapp.ui.components.ProgramListSkeleton
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SignalRole
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import java.time.LocalDate
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrainingProgramListScreen(
    onNavigateToProgramBuilder: (Long) -> Unit,
    onCreateNewProgram: () -> Unit,
    onOpenSettings: () -> Unit = {},
    onNavigateToToday: () -> Unit = {},
    viewModel: TrainingProgramListViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val today = viewModel.today
    val snackbarHostState = remember { SnackbarHostState() }
    val haptic = LocalHapticFeedback.current

    val listState = rememberLazyListState()
    var openMenuForId by remember { mutableStateOf<Long?>(null) }
    var showNewProgramSheet by rememberSaveable { mutableStateOf(false) }
    var previewStarterSplitIdName by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) {
            openMenuForId = null
        }
    }

    LaunchedEffect(Unit) {
        viewModel.effect.collectLatest { effect ->
            when (effect) {
                is TrainingProgramListEffect.ShowError -> {
                    snackbarHostState.showSnackbar(effect.message)
                }

                is TrainingProgramListEffect.ShowMessage -> {
                    snackbarHostState.showSnackbar(effect.message)
                }

                is TrainingProgramListEffect.NavigateToEdit -> {
                    onNavigateToProgramBuilder(effect.programId)
                }

                is TrainingProgramListEffect.NavigateToToday -> {
                    onNavigateToToday()
                }
            }
        }
    }

    val deleteId = uiState.showDeleteConfirmForId
    if (deleteId != null) {
        val deleteName = uiState.programs
            .find { it.program.id == deleteId }
            ?.program?.name ?: "this program"
        IronLogConfirmDialog(
            title = "Delete program?",
            body = "Permanently delete \"$deleteName\" and all associated training days?",
            confirmLabel = "Delete",
            icon = Lucide.Trash2,
            onConfirm = {
                viewModel.onEvent(TrainingProgramListEvent.OnConfirmDeleteProgram(deleteId))
            },
            onDismiss = { viewModel.onEvent(TrainingProgramListEvent.OnDismissDeleteDialog) }
        )
    }

    val activateId = uiState.showActivateConfirmForId
    if (activateId != null) {
        val activateName = uiState.programs
            .find { it.program.id == activateId }
            ?.program?.name ?: "this program"
        IronLogConfirmDialog(
            title = "Switch active program?",
            body = "Switch to \"$activateName\"? Calendar will update to new schedule.",
            confirmLabel = "Switch",
            icon = Lucide.ArrowLeftRight,
            onConfirm = {
                viewModel.onEvent(TrainingProgramListEvent.OnConfirmActivateProgram(activateId))
            },
            onDismiss = { viewModel.onEvent(TrainingProgramListEvent.OnDismissActivateDialog) },
            destructive = false
        )
    }

    val renameId = uiState.showRenameForId
    if (renameId != null) {
        val currentName = uiState.programs
            .find { it.program.id == renameId }
            ?.program?.name ?: ""
        IronLogTextInputDialog(
            title = "Rename program",
            initialValue = currentName,
            label = "Program name",
            confirmLabel = "Rename",
            onDismiss = { viewModel.onEvent(TrainingProgramListEvent.OnDismissRenameDialog) },
            onConfirm = { newName ->
                viewModel.onEvent(
                    TrainingProgramListEvent.OnConfirmRenameProgram(renameId, newName)
                )
            }
        )
    }

    if (showNewProgramSheet) {
        NewProgramOptionsSheet(
            isCreatingStarter = uiState.isCreatingStarter,
            onCreateBlank = onCreateNewProgram,
            onSelectStarter = { spec -> previewStarterSplitIdName = spec.id.name },
            onDismiss = { showNewProgramSheet = false }
        )
    }

    val previewSplit = previewStarterSplitIdName?.let { name ->
        runCatching { StarterSplitId.valueOf(name) }.getOrNull()?.let { StarterSplits.byId(it) }
    }
    if (previewSplit != null) {
        StarterSplitPreviewSheet(
            split = previewSplit,
            isCreating = uiState.isCreatingStarter,
            onActivateAndGoToToday = { style ->
                previewStarterSplitIdName = null
                viewModel.onEvent(
                    TrainingProgramListEvent.OnCreateFromStarterSplit(
                        splitId = previewSplit.id,
                        progressionStyle = style,
                        activateAndGoToToday = true
                    )
                )
            },
            onCustomizeInBuilder = { style ->
                previewStarterSplitIdName = null
                viewModel.onEvent(
                    TrainingProgramListEvent.OnCreateFromStarterSplit(
                        splitId = previewSplit.id,
                        progressionStyle = style,
                        activateAndGoToToday = false
                    )
                )
            },
            onDismiss = { previewStarterSplitIdName = null }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            IronLogSnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = LocalBottomBarPadding.current)
            )
        },
        topBar = {
            IronLogRootHeader(
                title = "Programs",
                onOpenSettings = onOpenSettings,
                actions = {
                    if (uiState.programs.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                haptic.perform(TouchRole.COMMIT)
                                showNewProgramSheet = true
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Lucide.Plus,
                                contentDescription = "Create program",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (uiState.isLoading) {
            ProgramListSkeleton(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            )
        } else if (uiState.loadError) {
            EmptyStateCompact(
                title = "Failed to load programs",
                subtitle = "Check storage and retry",
                icon = Lucide.TriangleAlert,
                actionLabel = "Retry",
                onAction = { viewModel.onEvent(TrainingProgramListEvent.OnRetryLoad) },
                role = SignalRole.DANGER,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            )
        } else if (uiState.programs.isEmpty()) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp + LocalBottomBarPadding.current),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "empty_header", contentType = "empty_state") {
                    EmptyStateCompact(
                        title = "No programs created",
                        icon = Lucide.Dumbbell,
                        actionLabel = "Create program",
                        onAction = onCreateNewProgram
                    )
                }
                item(key = "starter_section_title", contentType = "section_title") {
                    Text(
                        text = "Quick start templates",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(horizontal = ScreenPadding)
                            .semantics { heading() }
                    )
                }
                items(
                    items = StarterSplits.all,
                    key = { it.id.name },
                    contentType = { "starter_card" }
                ) { split ->
                    StarterSplitCard(
                        split = split,
                        enabled = !uiState.isCreatingStarter,
                        onClick = { previewStarterSplitIdName = split.id.name }
                    )
                }
            }
        } else {
            val sortedPrograms = remember(uiState.programs) {
                val (active, unsortedInactive) = uiState.programs.partition { it.program.isActive }
                val sortedInactive = unsortedInactive.sortedWith(
                    compareBy<ProgramSummary> { it.lastTrainedDate == null }
                        .thenByDescending { it.lastTrainedDate ?: LocalDate.MIN }
                        .thenBy { it.program.name }
                )
                active + sortedInactive
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp + LocalBottomBarPadding.current),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(
                    sortedPrograms,
                    key = { it.program.id },
                    contentType = { "program_card" }
                ) { summary ->
                    ProgramCard(
                        summary = summary,
                        today = today,
                        modifier = Modifier.animateItem(),
                        isMenuOpen = openMenuForId == summary.program.id,
                        onMenuOpen = { openMenuForId = summary.program.id },
                        onMenuDismiss = { openMenuForId = null },
                        onEdit = {
                            viewModel.onEvent(
                                TrainingProgramListEvent.OnEditProgram(summary.program.id)
                            )
                        },
                        onActivate = {
                            viewModel.onEvent(
                                TrainingProgramListEvent.OnActivateProgram(summary.program.id)
                            )
                        },
                        onRename = {
                            viewModel.onEvent(
                                TrainingProgramListEvent.OnRequestRenameProgram(summary.program.id)
                            )
                        },
                        onDuplicate = {
                            viewModel.onEvent(
                                TrainingProgramListEvent.OnDuplicateProgram(summary.program.id)
                            )
                        },
                        onDelete = {
                            viewModel.onEvent(
                                TrainingProgramListEvent.OnRequestDeleteProgram(summary.program.id)
                            )
                        }
                    )
                }
            }
        }
    }
}
