package com.example.mymenuapp.ui.screens.training.program.create

import com.example.mymenuapp.ui.components.LocalBottomBarPadding
import com.example.mymenuapp.ui.components.IronLogOverflowMenu
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.CaseSensitive
import com.composables.icons.lucide.Settings
import com.composables.icons.lucide.SlidersHorizontal
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.Lucide
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.example.mymenuapp.ui.components.EmptyStateCompact
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mymenuapp.data.local.ProgramDao.ProgramSummary
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.RotationCalculator
import com.example.mymenuapp.ui.components.IndustrialSectionCard
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import com.example.mymenuapp.ui.components.IronLogExtendedFab
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IronLogTertiaryButton
import com.example.mymenuapp.ui.components.IronLogTextField
import com.example.mymenuapp.ui.components.ProgramListSkeleton
import com.example.mymenuapp.ui.components.formatRecencyBucket
import com.example.mymenuapp.ui.components.rememberCollapsingFabExpandedState
import com.example.mymenuapp.ui.theme.DialogShape
import com.example.mymenuapp.ui.theme.PillShape
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SheetContainer
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import kotlinx.coroutines.flow.collectLatest
import java.time.LocalDate
import java.time.temporal.ChronoUnit

private fun formatRecency(lastTrainedDate: LocalDate?): String? {
    if (lastTrainedDate == null) return null
    val days = ChronoUnit.DAYS.between(lastTrainedDate, LocalDate.now())
    return if (days <= 0L) "Trained today" else "Last trained ${formatRecencyBucket(days)}"
}

/** "8-day rotation · 3 training days · Intensification week 1/3" — tavlens ordlyd. */
private fun programMeta(summary: ProgramSummary): String {
    val rotationDays = RotationCalculator.rotationLength(
        trainingDays = summary.daysCount,
        restDaysPerRotation = summary.program.restDaysPerRotation
    )
    val block = BlockType.fromString(summary.program.blockType)
    return buildString {
        append(rotationDays)
        append("-day rotation · ")
        append(summary.daysCount)
        append(if (summary.daysCount == 1) " training day · " else " training days · ")
        append(block.displayName)
        append(" week ")
        append(summary.program.weekInBlock)
        append('/')
        append(block.maxWeeks)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrainingProgramListScreen(
    onBack: () -> Unit,
    onNavigateToProgramBuilder: (Long) -> Unit,
    onCreateNewProgram: () -> Unit,
    onStartWorkout: (Long) -> Unit,
    onOpenSettings: () -> Unit = {},
    viewModel: TrainingProgramListViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val haptic = LocalHapticFeedback.current

    val listState = rememberLazyListState()
    val fabExpanded by rememberCollapsingFabExpandedState(listState)

    // Transient: dies with this composition, not with the programs it controls.
    var openMenuForId by remember { mutableStateOf<Long?>(null) }

    // The row menu is anchored to the screen, so the first scroll closes it.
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

                is TrainingProgramListEffect.NavigateToEdit -> {
                    onNavigateToProgramBuilder(effect.programId)
                }
            }
        }
    }

    if (uiState.showDeleteConfirmForId != null) {
        // The menu names its program but closes on Delete; the dialog carries the name onward.
        val deleteName = uiState.programs
            .find { it.program.id == uiState.showDeleteConfirmForId }
            ?.program?.name ?: "this program"
        IronLogConfirmDialog(
            title = "Delete program?",
            body = "Permanently delete \"$deleteName\" and all associated training days?",
            confirmLabel = "Delete",
            onConfirm = {
                viewModel.onEvent(TrainingProgramListEvent.OnConfirmDeleteProgram(uiState.showDeleteConfirmForId!!))
            },
            onDismiss = { viewModel.onEvent(TrainingProgramListEvent.OnDismissDeleteDialog) }
        )
    }

    if (uiState.showActivateConfirmForId != null) {
        val activateName = uiState.programs
            .find { it.program.id == uiState.showActivateConfirmForId }
            ?.program?.name ?: "this program"
        // Activating loses nothing, so the dialog keeps the primary tint on its confirm.
        IronLogConfirmDialog(
            title = "Switch active program?",
            body = "Switch to \"$activateName\"? Calendar will update to new schedule.",
            confirmLabel = "Switch",
            onConfirm = {
                viewModel.onEvent(TrainingProgramListEvent.OnConfirmActivateProgram(uiState.showActivateConfirmForId!!))
            },
            onDismiss = { viewModel.onEvent(TrainingProgramListEvent.OnDismissActivateDialog) },
            destructive = false
        )
    }

    // Rename in a dialog keeps the list and scroll position instead of opening the builder.
    val renameId = uiState.showRenameForId
    if (renameId != null) {
        val currentName = uiState.programs
            .find { it.program.id == renameId }
            ?.program?.name ?: ""
        RenameProgramDialog(
            currentName = currentName,
            onDismiss = { viewModel.onEvent(TrainingProgramListEvent.OnDismissRenameDialog) },
            onConfirm = { newName ->
                viewModel.onEvent(
                    TrainingProgramListEvent.OnConfirmRenameProgram(renameId, newName)
                )
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = 80.dp + LocalBottomBarPadding.current)
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    actionColor = MaterialTheme.colorScheme.primary,
                    shape = MaterialTheme.shapes.large
                )
            }
        },
        topBar = {
            ProgramHeader(onBack = onBack, onOpenSettings = onOpenSettings)
        },
        floatingActionButton = {
            if (uiState.programs.isNotEmpty()) {
                IronLogExtendedFab(
                    expanded = fabExpanded,
                    onClick = {
                        haptic.perform(TouchRole.COMMIT)
                        onCreateNewProgram()
                    },
                    text = {
                        Text(
                            "Create program",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                    },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    contentDescription = "Create program",
                    modifier = Modifier.padding(bottom = LocalBottomBarPadding.current)
                )
            }
        }
    ) { innerPadding ->
        if (uiState.isLoading) {
            ProgramListSkeleton(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            )
        } else if (uiState.programs.isEmpty()) {
            EmptyStateCompact(
                title = "No programs created",
                icon = Icons.Default.FitnessCenter,
                actionLabel = "Create program",
                onAction = onCreateNewProgram,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            )
        } else {
            val (activePrograms, unsortedInactive) = uiState.programs.partition { it.program.isActive }

            // Inactive programs sort most recently trained first, never-trained last by name.
            val inactivePrograms = remember(unsortedInactive) {
                unsortedInactive.sortedWith(
                    compareBy<ProgramSummary> { it.lastTrainedDate == null }
                        .thenByDescending { it.lastTrainedDate ?: LocalDate.MIN }
                        .thenBy { it.program.name }
                )
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp + LocalBottomBarPadding.current),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(activePrograms + inactivePrograms, key = { it.program.id }) { summary ->
                    ProgramCard(
                        summary = summary,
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
                        onDelete = {
                            viewModel.onEvent(
                                TrainingProgramListEvent.OnRequestDeleteProgram(summary.program.id)
                            )
                        },
                        onStartWorkout = { programId -> onStartWorkout(programId) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ProgramHeader(
    onBack: () -> Unit,
    onOpenSettings: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = 8.dp,
                top = 16.dp,
                end = 8.dp,
                bottom = 8.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                modifier = Modifier.size(22.dp)
            )
        }
        Text(
            text = "Program",
            style = MaterialTheme.typography.displaySmall,
            modifier = Modifier.weight(1f)
        )
        Box {
            IconButton(onClick = { showMenu = true }, modifier = Modifier.size(48.dp)) {
                Icon(
                    Icons.Default.MoreVert,
                    contentDescription = "More options",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
            IronLogOverflowMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                DropdownMenuItem(
                    text = { Text("Settings") },
                    leadingIcon = { Icon(Lucide.Settings, contentDescription = null) },
                    onClick = {
                        showMenu = false
                        onOpenSettings()
                    }
                )
            }
        }
    }
}

/** P-13: rename dialog; transient text/selection state lives here, the ViewModel owns only the target. */
@Composable
private fun RenameProgramDialog(
    currentName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val focusRequester = remember { FocusRequester() }
    // TextFieldValue so the whole name starts selected; a plain String cannot carry the selection.
    var fieldValue by remember(currentName) {
        mutableStateOf(
            TextFieldValue(
                text = currentName,
                selection = TextRange(0, currentName.length)
            )
        )
    }
    // The button is dead on a blank name instead of failing afterwards; the ViewModel keeps the same invariant.
    val canConfirm = fieldValue.text.isNotBlank()

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    AlertDialog(
        onDismissRequest = {
            haptic.perform(TouchRole.TICK)
            onDismiss()
        },
        shape = DialogShape,
        containerColor = SheetContainer,
        title = {
            Text(
                text = "Rename program",
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() }
            )
        },
        text = {
            IronLogTextField(
                value = fieldValue,
                onValueChange = { fieldValue = it },
                // One line: Done confirms instead of inserting a newline, so the dialog closes one-handed.
                singleLine = true,
                label = { Text("Program name") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (canConfirm) {
                            haptic.perform(TouchRole.COMMIT)
                            onConfirm(fieldValue.text)
                        }
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
            )
        },
        confirmButton = {
            IronLogPrimaryButton(
                text = "Rename",
                onClick = {
                    haptic.perform(TouchRole.COMMIT)
                    onConfirm(fieldValue.text)
                },
                enabled = canConfirm,
                height = SecondaryActionHeight,
                shape = PillShape
            )
        },
        dismissButton = {
            TextButton(
                onClick = {
                    haptic.perform(TouchRole.TICK)
                    onDismiss()
                },
                shape = PillShape,
                modifier = Modifier.heightIn(min = SecondaryActionHeight)
            ) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProgramCard(
    summary: ProgramSummary,
    isMenuOpen: Boolean,
    onMenuOpen: () -> Unit,
    onMenuDismiss: () -> Unit,
    onEdit: () -> Unit,
    onActivate: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onStartWorkout: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val active = summary.program.isActive
    val days = remember(summary.dayNames) {
        summary.dayNames
            ?.split(", ")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?: emptyList()
    }
    val meta = remember(summary) { programMeta(summary) }
    val recency = remember(summary.lastTrainedDate) { formatRecency(summary.lastTrainedDate) }

    IndustrialSectionCard(modifier = modifier.padding(horizontal = ScreenPadding)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = summary.program.name,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2
                    )
                    if (recency != null) {
                        Text(
                            text = recency,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                ProgramStatusPill(active = active)
            }

            if (days.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    days.forEach { day ->
                        DayChip(name = day)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (active) {
                    IronLogPrimaryButton(
                        text = "Continue",
                        onClick = {
                            haptic.perform(TouchRole.COMMIT)
                            onStartWorkout(summary.program.id)
                        },
                        icon = Icons.Default.PlayArrow,
                        height = SecondaryActionHeight,
                        shape = PillShape,
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    IronLogTertiaryButton(
                        text = "Edit program",
                        onClick = {
                            haptic.perform(TouchRole.TICK)
                            onEdit()
                        },
                        shape = PillShape,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    IronLogPrimaryButton(
                        text = "Activate",
                        onClick = {
                            haptic.perform(TouchRole.TICK)
                            onActivate()
                        },
                        height = SecondaryActionHeight,
                        shape = PillShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ),
                        contentPadding = PaddingValues(horizontal = 20.dp)
                    )
                    Spacer(Modifier.weight(1f))
                }
                Box(contentAlignment = Alignment.Center) {
                    IconButton(
                        onClick = {
                            haptic.perform(TouchRole.TICK)
                            onMenuOpen()
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            Icons.Default.MoreVert,
                            contentDescription = "More options for ${summary.program.name}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    IronLogOverflowMenu(
                        expanded = isMenuOpen,
                        onDismissRequest = onMenuDismiss,
                        header = summary.program.name,
                        offset = DpOffset(0.dp, 4.dp)
                    ) {
                        if (!active) {
                            DropdownMenuItem(
                                modifier = Modifier.heightIn(min = 48.dp),
                                text = { Text("Activate") },
                                leadingIcon = {
                                    Icon(
                                        Lucide.Check,
                                        null,
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    haptic.perform(TouchRole.TICK)
                                    onMenuDismiss()
                                    onActivate()
                                }
                            )
                        }
                        DropdownMenuItem(
                            modifier = Modifier.heightIn(min = 48.dp),
                            text = { Text("Edit program") },
                            leadingIcon = {
                                Icon(
                                    Lucide.SlidersHorizontal,
                                    null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                haptic.perform(TouchRole.TICK)
                                onMenuDismiss()
                                onEdit()
                            }
                        )
                        DropdownMenuItem(
                            modifier = Modifier.heightIn(min = 48.dp),
                            text = { Text("Rename") },
                            leadingIcon = {
                                Icon(
                                    Lucide.CaseSensitive,
                                    null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                haptic.perform(TouchRole.TICK)
                                onMenuDismiss()
                                onRename()
                            }
                        )
                        // 12dp above and below separates the constructive from the destructive group.
                        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                        DropdownMenuItem(
                            modifier = Modifier.heightIn(min = 48.dp),
                            text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = {
                                Icon(
                                    Lucide.Trash2,
                                    null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                haptic.perform(TouchRole.REJECT)
                                onDelete()
                                onMenuDismiss()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProgramStatusPill(active: Boolean) {
    if (active) {
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = RoundedCornerShape(14.dp)
        ) {
            Row(
                modifier = Modifier
                    .height(28.dp)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Lucide.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Active",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    } else {
        Surface(
            color = Color.Transparent,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Box(
                modifier = Modifier
                    .height(28.dp)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Inactive",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun DayChip(name: String) {
    Box(
        modifier = Modifier
            .height(28.dp)
            .background(
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                shape = RoundedCornerShape(8.dp)
            )
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
