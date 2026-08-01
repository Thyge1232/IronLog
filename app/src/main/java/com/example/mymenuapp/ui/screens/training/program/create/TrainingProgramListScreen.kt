package com.example.mymenuapp.ui.screens.training.program.create

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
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
import com.example.mymenuapp.ui.components.RowMeta
import com.example.mymenuapp.ui.components.RowSubtitle
import com.example.mymenuapp.ui.components.RowTitle
import com.example.mymenuapp.ui.components.RowTrailingIconButton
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
                    Text("DELETE", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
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
                    Text("ACTIVATE", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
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
                text = { Text("Create Program", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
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
                contentPadding = PaddingValues(bottom = 16.dp)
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
            OutlinedButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (summary.program.isActive) {
                        onStartWorkout(summary.program.id)
                    } else {
                        onActivate()
                    }
                },
                modifier = Modifier.height(SecondaryActionHeight),
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color.Transparent,
                    contentColor = if (summary.program.isActive)
                        MaterialTheme.colorScheme.primary
                    else
                        MaterialTheme.colorScheme.onSurfaceVariant
                ),
                contentPadding = PaddingValues(horizontal = 12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (summary.program.isActive) "Continue" else "Activate",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.width(8.dp))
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
                    DropdownMenuItem(
                        text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                        leadingIcon = {
                            Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error)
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
        RowMeta(recency)
    }
}