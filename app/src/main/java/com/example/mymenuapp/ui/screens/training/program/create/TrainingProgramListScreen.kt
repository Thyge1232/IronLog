package com.example.mymenuapp.ui.screens.training.program.create

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mymenuapp.data.local.ProgramDao.ProgramSummary
import com.example.mymenuapp.ui.components.CompactIndustrialTopBar
import com.example.mymenuapp.ui.components.IronLogGroupHeader
import com.example.mymenuapp.ui.components.IronLogRow
import com.example.mymenuapp.ui.components.RowStatus
import com.example.mymenuapp.ui.components.RowSubtitle
import com.example.mymenuapp.ui.components.RowTitle
import com.example.mymenuapp.ui.components.RowTrailingIconButton
import com.example.mymenuapp.ui.theme.PrimaryActionHeight
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import kotlinx.coroutines.flow.collectLatest
import java.time.LocalDate
import java.time.temporal.ChronoUnit

private fun formatRecency(lastTrainedDate: LocalDate?): String {
    if (lastTrainedDate == null) return "Not started yet"
    val days = ChronoUnit.DAYS.between(lastTrainedDate, LocalDate.now())
    return when {
        days <= 0L -> "Trained today"
        days == 1L -> "Last trained 1d ago"
        days < 7L -> "Last trained ${days}d ago"
        days < 30L -> "Last trained ${days / 7}w ago"
        else -> "Last trained ${days / 30}mo ago"
    }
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
        AlertDialog(
            onDismissRequest = { viewModel.onEvent(TrainingProgramListEvent.OnDismissDeleteDialog) },
            title = { Text("Delete Program?", fontWeight = FontWeight.Bold) },
            text = { Text("This will permanently remove the program and all associated training days.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.onEvent(TrainingProgramListEvent.OnConfirmDeleteProgram(uiState.showDeleteConfirmForId!!))
                }) {
                    Text(
                        "DELETE",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.onEvent(TrainingProgramListEvent.OnDismissDeleteDialog) }) {
                    Text("CANCEL")
                }
            }
        )
    }

    if (uiState.showActivateConfirmForId != null) {
        val activateName = uiState.programs
            .find { it.program.id == uiState.showActivateConfirmForId }
            ?.program?.name ?: "this program"
        AlertDialog(
            onDismissRequest = { viewModel.onEvent(TrainingProgramListEvent.OnDismissActivateDialog) },
            title = { Text("Activate Program?", fontWeight = FontWeight.Bold) },
            text = {
                Text("Set \"$activateName\" as your active program? Your next logged sessions will follow this program's plan.")
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.onEvent(TrainingProgramListEvent.OnConfirmActivateProgram(uiState.showActivateConfirmForId!!))
                }) {
                    Text(
                        "ACTIVATE",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.onEvent(TrainingProgramListEvent.OnDismissActivateDialog) }) {
                    Text("CANCEL")
                }
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = 80.dp)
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
                title = "MY PROGRAMS",
                onBack = onBack
                // actions removed – CREATE now in FAB
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                expanded = true,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onCreateNewProgram()
                },
                icon = {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                },
                text = {
                    Text(
                        "Create Program",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.height(SecondaryActionHeight)
            )
        }
    ) { innerPadding ->
        if (uiState.isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            val (activePrograms, inactivePrograms) = uiState.programs.partition { it.program.isActive }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(bottom = 96.dp)   // #6: ≥88dp gulv; sidste række fri under FAB ved scroll-bund
            ) {
                if (activePrograms.isNotEmpty()) {
                    stickyHeader(key = "active_header") {
                        IronLogGroupHeader(uppercaseLabel = true, title = "ACTIVE")
                    }
                    items(
                        items = activePrograms,
                        key = { it.program.id }
                    ) { summary ->
                        ProgramRow(
                            summary = summary,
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
                            onDelete = {
                                viewModel.onEvent(
                                    TrainingProgramListEvent.OnRequestDeleteProgram(summary.program.id)
                                )
                            },
                            onStartWorkout = { programId -> onStartWorkout(programId) }
                        )
                    }
                }

                if (inactivePrograms.isNotEmpty()) {
                    item(key = "section_divider") {
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                    stickyHeader(key = "inactive_header") {
                        IronLogGroupHeader(uppercaseLabel = true, title = "ARCHIVE")
                    }
                    items(
                        items = inactivePrograms,
                        key = { it.program.id }
                    ) { summary ->
                        ProgramRow(
                            summary = summary,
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

@Composable
fun ProgramRow(
    summary: ProgramSummary,
    onEdit: () -> Unit,
    onActivate: () -> Unit,
    onDelete: () -> Unit,
    onStartWorkout: (Long) -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current

    IronLogRow(
        accentBar = summary.program.isActive,
        minHeight = 64.dp,
        onClick = onEdit,
        trailing = {
            Spacer(Modifier.width(8.dp))
            // #1: ACTIVE → skærmens eneste solide primary (north star). 56dp =
            // PrimaryActionHeight (K14). ARCHIVE → ingen persistent knap (#3);
            // Activate flyttet til overflow (≤2 tap + confirm-dialog = slip-beskyttelse).
            if (summary.program.isActive) {
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onStartWorkout(summary.program.id)
                    },
                    modifier = Modifier.height(PrimaryActionHeight),
                    shape = MaterialTheme.shapes.medium,
                    contentPadding = PaddingValues(horizontal = 16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Continue",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.width(4.dp))
            }
            // #5: RowTrailingIconButton = 48dp hit-rect (allerede SSOT); glyph 20dp
            // bevaret (K16 — afviger bevidst fra audit's 24dp, se bro).
            Box {
                RowTrailingIconButton(
                    onClick = { menuExpanded = true },
                    icon = Icons.Default.MoreVert,
                    contentDescription = "More options"
                )
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    if (!summary.program.isActive) {
                        DropdownMenuItem(
                            text = { Text("Activate") },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.PlayArrow,
                                    null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onActivate()
                            }
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    }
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
                        onClick = {
                            onDelete()
                            menuExpanded = false
                        }
                    )
                }
            }
        }
    ) {
        RowTitle(
            text = summary.program.name,
            maxLines = 2,
            fontWeight = if (summary.program.isActive) FontWeight.Bold else FontWeight.Medium
        )
        val structure = remember(summary.daysCount, summary.exerciseCount) {
            buildString {
                append(summary.daysCount)
                append(if (summary.daysCount == 1) " day" else " days")
                append(" · ")
                append(summary.exerciseCount)
                append(if (summary.exerciseCount == 1) " exercise" else " exercises")
            }
        }
        RowSubtitle(structure)
        val recency = remember(summary.lastTrainedDate) { formatRecency(summary.lastTrainedDate) }
        RowStatus(recency)   // #2: prose i Inter, ikke mono (K13). structure-linjen forbliver RowSubtitle (allerede Inter).

    }
}