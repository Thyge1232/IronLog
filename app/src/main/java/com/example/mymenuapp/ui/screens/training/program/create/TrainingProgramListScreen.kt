package com.example.mymenuapp.ui.screens.training.program.create

import com.example.mymenuapp.ui.components.LocalBottomBarPadding
import com.example.mymenuapp.ui.components.IronLogOverflowMenu
import com.composables.icons.lucide.ArrowLeftRight
import com.composables.icons.lucide.CaseSensitive
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.SlidersHorizontal
import com.composables.icons.lucide.Trash2
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.example.mymenuapp.ui.components.EmptyStateCompact
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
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
import com.example.mymenuapp.domain.StarterSplitSpec
import com.example.mymenuapp.domain.StarterSplits
import com.example.mymenuapp.ui.components.IndustrialSectionCard
import com.example.mymenuapp.ui.components.industrialSectionCardColor
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IronLogScreenHeader
import com.example.mymenuapp.ui.components.IronLogSnackbarHost
import com.example.mymenuapp.ui.components.IronLogTertiaryButton
import com.example.mymenuapp.ui.components.IronLogTextField
import com.example.mymenuapp.ui.components.ProgramListSkeleton
import com.example.mymenuapp.ui.components.SettingsTopBarAction
import com.example.mymenuapp.ui.components.formatRecencyBucket
import com.example.mymenuapp.ui.theme.CardDefaultBorder
import com.example.mymenuapp.ui.theme.DialogContainer
import com.example.mymenuapp.ui.theme.DialogShape
import com.example.mymenuapp.ui.theme.PillShape
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SelectedOutline
import com.example.mymenuapp.ui.theme.SignalRole
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import kotlinx.coroutines.flow.collectLatest
import java.time.LocalDate
import java.time.temporal.ChronoUnit

internal fun formatRecency(lastTrainedDate: LocalDate?, today: LocalDate): String? {
    if (lastTrainedDate == null) return null
    val days = ChronoUnit.DAYS.between(lastTrainedDate, today)
    return if (days <= 0L) "Trained today" else "Last trained ${formatRecencyBucket(days)}"
}

/** "8-day rotation, 3 training days" — ugen står i [programWeekLabel], så ingen separator hænger ved et linjebrud. */
internal fun programMeta(summary: ProgramSummary): String {
    val rotationDays = RotationCalculator.rotationLength(
        trainingDays = summary.daysCount,
        restDaysInList = summary.restDaysInList,
        restDaysPerRotation = summary.program.restDaysPerRotation
    )
    return buildString {
        append(rotationDays)
        append("-day rotation, ")
        append(summary.daysCount)
        append(if (summary.daysCount == 1) " training day" else " training days")
    }
}

/** "Intensification week 1/3" — bloknavn + uge til inaktive kort. */
internal fun programWeekLabel(summary: ProgramSummary): String {
    val block = BlockType.fromString(summary.program.blockType)
    return "${block.displayName} week ${summary.program.weekInBlock}/${block.maxWeeks}"
}

/** "Accumulation · Week 1 of 4" — uge-fremdrift på det aktive programkort (UX-13b). */
internal fun activeProgramWeekLabel(summary: ProgramSummary): String {
    val block = BlockType.fromString(summary.program.blockType)
    return "${block.displayName} · Week ${summary.program.weekInBlock} of ${block.maxWeeks}"
}

/** Split-preview af dagnavnene fra ProgramSummary (UX-13b). */
internal fun programSplitPreview(dayNames: String?): String? {
    val names = dayNames
        ?.split(',')
        ?.map { it.trim() }
        ?.filter { it.isNotEmpty() }
        ?.takeIf { it.isNotEmpty() }
        ?: return null
    return names.joinToString(" · ")
}

// Testhåndtag: FAB-testen måler kortets flade mod FAB'ens ramme.
internal const val ProgramCardTestTagPrefix = "program-card-"
internal const val StarterSplitCardTagPrefix = "starter-split-card-"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrainingProgramListScreen(
    onNavigateToProgramBuilder: (Long) -> Unit,
    onCreateNewProgram: () -> Unit,
    onOpenSettings: () -> Unit = {},
    viewModel: TrainingProgramListViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val today = viewModel.today
    val snackbarHostState = remember { SnackbarHostState() }
    val haptic = LocalHapticFeedback.current

    val listState = rememberLazyListState()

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

                is TrainingProgramListEffect.ShowMessage -> {
                    snackbarHostState.showSnackbar(effect.message)
                }

                is TrainingProgramListEffect.NavigateToEdit -> {
                    onNavigateToProgramBuilder(effect.programId)
                }
            }
        }
    }

    val deleteId = uiState.showDeleteConfirmForId
    if (deleteId != null) {
        // The menu names its program but closes on Delete; the dialog carries the name onward.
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
        // Activating loses nothing, so the dialog keeps the primary tint on its confirm.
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
            IronLogSnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = LocalBottomBarPadding.current)
            )
        },
        topBar = {
            IronLogScreenHeader(
                title = "Programs",
                actions = {
                    if (uiState.programs.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                haptic.perform(TouchRole.COMMIT)
                                onCreateNewProgram()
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
                    SettingsTopBarAction(onClick = onOpenSettings)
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
            // Fejlen må ikke ligne en tom liste: en ny bruger ville oprette et program oveni (R9:LOGIC-018).
            EmptyStateCompact(
                title = "Failed to load programs",
                subtitle = "Check storage and retry",
                icon = Icons.Default.Warning,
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
                        icon = Icons.Default.FitnessCenter,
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
                        onClick = {
                            viewModel.onEvent(
                                TrainingProgramListEvent.OnCreateFromStarterSplit(split.id)
                            )
                        }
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
        containerColor = DialogContainer,
        title = {
            Text(
                text = "Rename program",
                fontWeight = FontWeight(650),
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
                enabled = canConfirm
            )
        },
        dismissButton = {
            IronLogTertiaryButton(
                text = "Cancel",
                onClick = {
                    haptic.perform(TouchRole.TICK)
                    onDismiss()
                }
            )
        }
    )
}

@Composable
private fun ProgramCard(
    summary: ProgramSummary,
    today: LocalDate,
    isMenuOpen: Boolean,
    onMenuOpen: () -> Unit,
    onMenuDismiss: () -> Unit,
    onEdit: () -> Unit,
    onActivate: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val active = summary.program.isActive
    val meta = remember(summary) { programMeta(summary) }
    val week = remember(summary, active) {
        if (active) activeProgramWeekLabel(summary) else programWeekLabel(summary)
    }
    val splitPreview = remember(summary.dayNames, active) {
        if (active) programSplitPreview(summary.dayNames) else null
    }
    val weekProgress = remember(summary.program.blockType, summary.program.weekInBlock) {
        val maxWeeks = BlockType.fromString(summary.program.blockType).maxWeeks.coerceAtLeast(1)
        (summary.program.weekInBlock.toFloat() / maxWeeks.toFloat()).coerceIn(0f, 1f)
    }
    val recency = remember(summary.lastTrainedDate, today) { formatRecency(summary.lastTrainedDate, today) }

    IndustrialSectionCard(
        containerColor = if (active) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            industrialSectionCardColor()
        },
        border = if (active) BorderStroke(1.5.dp, SelectedOutline) else CardDefaultBorder,
        modifier = modifier
            .padding(horizontal = ScreenPadding)
            .testTag("$ProgramCardTestTagPrefix${summary.program.id}")
    ) {
        Column(
            modifier = Modifier.clickable {
                haptic.perform(TouchRole.TICK)
                onEdit()
            },
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Pillen må ikke tage bredden fra navnet: ved 1,3x eller mere står den under navnet (R9:A11Y-005).
            val stackStatusPill = LocalDensity.current.fontScale >= 1.3f
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = summary.program.name,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(top = 4.dp)
                    )
                    if (active && !stackStatusPill) {
                        Spacer(Modifier.width(8.dp))
                        Box(Modifier.padding(top = 8.dp)) {
                            ProgramStatusPill()
                        }
                    }
                    Spacer(Modifier.width(4.dp))
                    ProgramOverflowMenuButton(
                        programName = summary.program.name,
                        active = active,
                        isMenuOpen = isMenuOpen,
                        onMenuOpen = onMenuOpen,
                        onMenuDismiss = onMenuDismiss,
                        onEdit = onEdit,
                        onRename = onRename,
                        onDuplicate = onDuplicate,
                        onDelete = onDelete
                    )
                }
                if (active && stackStatusPill) {
                    ProgramStatusPill()
                }
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
                Text(
                    text = listOfNotNull(week, recency).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (active) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                            .height(4.dp)
                            .clip(PillShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(weekProgress)
                                .fillMaxHeight()
                                .clip(PillShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }
                    if (splitPreview != null) {
                        Text(
                            text = splitPreview,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }

            if (!active) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IronLogTertiaryButton(
                        text = "Activate",
                        onClick = {
                            haptic.perform(TouchRole.TICK)
                            onActivate()
                        },
                        height = SecondaryActionHeight,
                        shape = PillShape,
                        contentPadding = PaddingValues(horizontal = 20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ProgramOverflowMenuButton(
    programName: String,
    active: Boolean,
    isMenuOpen: Boolean,
    onMenuOpen: () -> Unit,
    onMenuDismiss: () -> Unit,
    onEdit: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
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
                contentDescription = "More options for $programName",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
        }
        IronLogOverflowMenu(
            expanded = isMenuOpen,
            onDismissRequest = onMenuDismiss,
            header = programName,
            offset = DpOffset(0.dp, 4.dp)
        ) {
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
            DropdownMenuItem(
                modifier = Modifier.heightIn(min = 48.dp),
                text = { Text("Duplicate program") },
                leadingIcon = {
                    Icon(
                        Icons.Default.ContentCopy,
                        null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                },
                onClick = {
                    haptic.perform(TouchRole.TICK)
                    onMenuDismiss()
                    onDuplicate()
                }
            )
            // 12dp above and below separates the constructive from the destructive group.
            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
            // Det aktive program kan ikke slettes; menupunktet er derfor dødt og dæmpet (R4:UX-007).
            val deleteColor = if (active) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.error
            }
            DropdownMenuItem(
                modifier = Modifier.heightIn(min = 48.dp),
                text = { Text("Delete", color = deleteColor) },
                enabled = !active,
                leadingIcon = {
                    Icon(
                        Lucide.Trash2,
                        null,
                        tint = deleteColor,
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

@Composable
private fun StarterSplitCard(
    split: StarterSplitSpec,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    IndustrialSectionCard(
        modifier = Modifier
            .padding(horizontal = ScreenPadding)
            .testTag("$StarterSplitCardTagPrefix${split.id.name}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = SecondaryActionHeight)
                .clickable(enabled = enabled, role = Role.Button) {
                    haptic.perform(TouchRole.COMMIT)
                    onClick()
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = split.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = split.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Lucide.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun ProgramStatusPill() {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(percent = 50)
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 28.dp)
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
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight(650)),
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}
