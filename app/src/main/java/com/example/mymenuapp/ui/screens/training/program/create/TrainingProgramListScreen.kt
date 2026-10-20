package com.example.mymenuapp.ui.screens.training.program.create

import com.example.mymenuapp.ui.components.LocalBottomBarPadding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mymenuapp.data.local.ProgramDao.ProgramSummary
import com.example.mymenuapp.ui.components.LoadingArea
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IronLogTextField
import com.example.mymenuapp.ui.components.CompactIndustrialTopBar
import com.example.mymenuapp.ui.components.GroupedCardItem
import com.example.mymenuapp.ui.components.IronLogGroupHeader
import com.example.mymenuapp.ui.components.IronLogExtendedFab
import com.example.mymenuapp.ui.components.IronLogRow
import com.example.mymenuapp.ui.components.RowEmphasis
import com.example.mymenuapp.ui.components.menuScrim
import com.example.mymenuapp.ui.components.RowMenuHeader
import com.example.mymenuapp.ui.components.RowStatus
import com.example.mymenuapp.ui.components.RowSubtitle
import com.example.mymenuapp.ui.components.RowTitle
import com.example.mymenuapp.ui.components.RowTrailingIconButton
import com.example.mymenuapp.ui.components.formatRecencyBucket
import com.example.mymenuapp.ui.components.rememberCollapsingFabExpandedState
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import kotlinx.coroutines.flow.collectLatest
import java.time.LocalDate
import java.time.temporal.ChronoUnit

// P-07: null date returns null so the row omits the line instead of rendering a placeholder.
// PR-12: bucketing lives in formatRecencyBucket; "Trained today" stays a full sentence here.
private fun formatRecency(lastTrainedDate: LocalDate?): String? {
    if (lastTrainedDate == null) return null
    val days = ChronoUnit.DAYS.between(lastTrainedDate, LocalDate.now())
    return if (days <= 0L) "Trained today" else "Last trained ${formatRecencyBucket(days)}"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrainingProgramListScreen(
    onBack: () -> Unit,
    onNavigateToProgramBuilder: (Long) -> Unit,
    onCreateNewProgram: () -> Unit,
    onStartWorkout: (Long) -> Unit,
    viewModel: TrainingProgramListViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val haptic = LocalHapticFeedback.current

    val listState = rememberLazyListState()
    val fabExpanded by rememberCollapsingFabExpandedState(listState)

    // Menu openness is hoisted to the screen so siblings can dim, and stays out of the ViewModel:
    // transient view state must die with this composition, not with the programs it controls.
    var openMenuForId by remember { mutableStateOf<Long?>(null) }
    val anyMenuOpen = openMenuForId != null

    // An open row menu is anchored to the screen, not the row, so it closes on the first scroll.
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
        // The menu names its program but closes on Delete; the dialog must carry the name onward.
        val deleteName = uiState.programs
            .find { it.program.id == uiState.showDeleteConfirmForId }
            ?.program?.name ?: "this program"
        IronLogConfirmDialog(
            title = "Delete Program?",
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
        // destructive = false: activating loses nothing. This dialog already tinted its confirm
        // with `primary` rather than `error`, so it was the one already saying so.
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

    // P-13: rename in a dialog keeps the list and scroll position instead of opening ProgramBuilderScreen.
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
            CompactIndustrialTopBar(
                title = "My Programs",
                onBack = onBack
                // actions removed – CREATE now in FAB
            )
        },
        floatingActionButton = {
            IronLogExtendedFab(
                expanded = fabExpanded,
                onClick = {
                    haptic.perform(TouchRole.COMMIT)
                    onCreateNewProgram()
                },
                text = {
                    Text(
                        "Create Program",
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
                contentDescription = "Create Program",
                modifier = Modifier
                    .padding(bottom = LocalBottomBarPadding.current)
                    .menuScrim(anyMenuOpen, FloatingActionButtonDefaults.extendedFabShape)
            )
        }
    ) { innerPadding ->
        if (uiState.isLoading) {
            LoadingArea(modifier = Modifier.fillMaxSize(), label = "Loading programs")
        } else if (uiState.programs.isEmpty()) {
            EmptyStateCompact(
                title = "No programs created",
                icon = Icons.Default.FitnessCenter,
                actionLabel = "Create Program",
                onAction = onCreateNewProgram,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            )
        } else {
            val (activePrograms, unsortedInactive) = uiState.programs.partition { it.program.isActive }

            // LST-05: inactive programs sort most recently trained first, never-trained last by name.
            // remember(unsortedInactive): the sort must not rerun when openMenuForId recomposes.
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
                contentPadding = PaddingValues(bottom = 96.dp + LocalBottomBarPadding.current)
            ) {
                if (activePrograms.isNotEmpty()) {
                    stickyHeader(key = "active_header") {
                        // P-05: section headers are static text, so they use onSurface, not the action hue.
                        // Sticky, so they dim with the ground while labelColor stays untouched (FIX-P02-A).
                        IronLogGroupHeader(
                            modifier = Modifier.menuScrim(anyMenuOpen),
                            title = "Active",
                            labelColor = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    itemsIndexed(
                        items = activePrograms,
                        key = { _, summary -> summary.program.id }
                    ) { index, summary ->
                        GroupedCardItem(index = index, count = activePrograms.size, modifier = Modifier.animateItem()) {
                            ProgramRow(
                                summary = summary,
                                // FIX-P02-A: openness comes from the screen; the origin row is never dimmed.
                                isMenuOpen = openMenuForId == summary.program.id,
                                isDimmed = anyMenuOpen && openMenuForId != summary.program.id,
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

                if (inactivePrograms.isNotEmpty()) {
                    item(key = "section_divider") {
                        // Was a divider duplicating IronLogRow's own hairline; only the 16dp air remains.
                        // No menuScrim: an empty Spacer has nothing to dim (AC4).
                        Spacer(Modifier.height(16.dp))
                    }
                    stickyHeader(key = "inactive_header") {
                        // P-05/P-04: neutral "Inactive" label, deliberately without count — the badge
                        // would be blue static text. Paired with "Active" above; dimmed via FIX-P02-A.
                        IronLogGroupHeader(
                            modifier = Modifier.menuScrim(anyMenuOpen),
                            title = "Inactive",
                            labelColor = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    itemsIndexed(
                        items = inactivePrograms,
                        key = { _, summary -> summary.program.id }
                    ) { index, summary ->
                        GroupedCardItem(index = index, count = inactivePrograms.size, modifier = Modifier.animateItem()) {
                            ProgramRow(
                                summary = summary,
                                // FIX-P02-A: openness comes from the screen; the origin row is never dimmed.
                                isMenuOpen = openMenuForId == summary.program.id,
                                isDimmed = anyMenuOpen && openMenuForId != summary.program.id,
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
    // Constraint frem for fejlbesked (Norman): knappen er død ved tomt eller
    // kun-whitespace navn i stedet for at fejle bagefter. ViewModel'en holder
    // den samme invariant uafhængigt af denne knap.
    val canConfirm = fieldValue.text.isNotBlank()

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    AlertDialog(
        onDismissRequest = {
            haptic.perform(TouchRole.TICK)
            onDismiss()
        },
        title = {
            Text(
                text = "Rename Program",
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() }
            )
        },
        text = {
            IronLogTextField(
                value = fieldValue,
                onValueChange = { fieldValue = it },
                // Et programnavn er én linje; Done frem for et newline, så
                // tastaturets bekræft-tast gør det samme som knappen og
                // dialogen kan lukkes enhåndigt uden at flytte tommelen.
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
            TextButton(
                onClick = {
                    haptic.perform(TouchRole.COMMIT)
                    onConfirm(fieldValue.text)
                },
                enabled = canConfirm,
                modifier = Modifier.heightIn(min = SecondaryActionHeight)
            ) {
                Text(
                    "RENAME",
                    // Farven følger enabled-tilstanden manuelt, fordi den er sat
                    // eksplicit på Text'en (samme mønster som DELETE/ACTIVATE
                    // ovenfor) og derfor ikke arver TextButton's disabled-farve.
                    color = if (canConfirm) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    haptic.perform(TouchRole.TICK)
                    onDismiss()
                },
                modifier = Modifier.heightIn(min = SecondaryActionHeight)
            ) {
                Text("CANCEL")
            }
        }
    )
}

// P-01: shared row minimum; IronLogRow uses heightIn, so the ⋮ anchor must fill the actual height.
private val ProgramRowMinHeight = 64.dp

@Composable
fun ProgramRow(
    summary: ProgramSummary,
    // FIX-P02-A: menu state is hoisted; isMenuOpen (this row) and isDimmed (another) are never both true.
    isMenuOpen: Boolean,
    isDimmed: Boolean,
    onMenuOpen: () -> Unit,
    onMenuDismiss: () -> Unit,
    onEdit: () -> Unit,
    onActivate: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onStartWorkout: (Long) -> Unit
) {
    val haptic = LocalHapticFeedback.current

    IronLogRow(
        // FIX-P01-A: heightIn(min) plus IntrinsicSize.Min binds the row height and gives children a
        // bounded maxHeight, so fillMaxHeight() on the ⋮ anchor measures the real row; menuScrim adds no layout.
        modifier = Modifier
            .height(IntrinsicSize.Min)
            .menuScrim(isDimmed),
        accentBar = summary.program.isActive,
        showDivider = false,
        minHeight = ProgramRowMinHeight,
        // P-01: the origin row carries RowEmphasis.Focused while its menu is open (FIX-P02-A: param).
        emphasis = if (isMenuOpen) RowEmphasis.Focused else RowEmphasis.Normal,
        onClick = onEdit,
        trailing = {
            Spacer(Modifier.width(8.dp))
            // #1: active row's Continue is the screen's only solid primary (56dp, K14).
            if (summary.program.isActive) {
                IronLogPrimaryButton(
                    text = "Continue",
                    onClick = {
                        haptic.perform(TouchRole.COMMIT)
                        onStartWorkout(summary.program.id)
                    },
                    icon = Icons.Default.PlayArrow,
                    contentPadding = PaddingValues(horizontal = 16.dp)
                )
                Spacer(Modifier.width(4.dp))
            }
            // #5: RowTrailingIconButton is the 48dp hit-rect; the glyph stays 20dp (K16).
            // P-01/FIX-P01-A: fillMaxHeight anchors the menu below the real row, Center keeps ⋮ in place.
            Box(
                modifier = Modifier.fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                RowTrailingIconButton(
                    onClick = {
                        haptic.perform(TouchRole.TICK)
                        onMenuOpen()
                    },
                    icon = Icons.Default.MoreVert,
                    contentDescription = "More options for ${summary.program.name}"
                )
                DropdownMenu(
                    expanded = isMenuOpen,
                    onDismissRequest = onMenuDismiss,
                    offset = DpOffset(0.dp, 4.dp)
                ) {
                    // P-01: menuen navngiver sit program. Ikke-klikbar overskrift.
                    RowMenuHeader(summary.program.name)
                    HorizontalDivider()
                    if (!summary.program.isActive) {
                        DropdownMenuItem(
                            modifier = Modifier.heightIn(min = 48.dp),
                            text = { Text("Activate") },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Check,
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
                    // LST-03: the row click opens the builder; name it in the menu so it is a shortcut.
                    // Tune, not Edit: the pencil is Rename below; this adjusts the program itself.
                    DropdownMenuItem(
                        modifier = Modifier.heightIn(min = 48.dp),
                        text = { Text("Edit Program") },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Tune,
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
                    // P-13: Rename takes the slot on both row types, giving the menu a non-destructive purpose.
                    DropdownMenuItem(
                        modifier = Modifier.heightIn(min = 48.dp),
                        text = { Text("Rename") },
                        leadingIcon = {
                            Icon(
                                Icons.Default.TextFields,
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
                    // P-02: 12dp above and below separates the constructive from the destructive group.
                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                    DropdownMenuItem(
                        // P-02: eksplicit gulv, så begge punkter er lige høje og
                        // ≥48dp-kravet overlever en M3-opgradering.
                        modifier = Modifier.heightIn(min = 48.dp),
                        text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Delete,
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
    ) {
        // 6dp + spacedBy(2dp) = 8dp luft over/under teksten; kun her, så Library/builder-rækker ikke vokser.
        Spacer(Modifier.height(6.dp))
        RowTitle(
            text = summary.program.name,
            maxLines = 2,
            fontWeight = if (summary.program.isActive) FontWeight.Bold else FontWeight.Medium
        )
        val structure = remember(summary.daysCount, summary.exerciseCount) {
            buildString {
                append(summary.daysCount)
                append(if (summary.daysCount == 1) "\u00A0day" else "\u00A0days")
                append(" · ")
                append(summary.exerciseCount)
                append(if (summary.exerciseCount == 1) "\u00A0exercise" else "\u00A0exercises")
            }
        }
        RowSubtitle(structure)
        // P-07: rows without history get no status line; the freed space shortens the row.
        // FIX-P01-A holds: heightIn floor plus IntrinsicSize.Min keep the anchor's fillMaxHeight valid.
        val recency = remember(summary.lastTrainedDate) { formatRecency(summary.lastTrainedDate) }
        if (recency != null) {
            RowStatus(recency)   // #2: prose i Inter, ikke mono (K13). structure-linjen forbliver RowSubtitle (allerede Inter).
        }
        Spacer(Modifier.height(6.dp))
    }
}
