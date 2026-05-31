package com.example.mymenuapp.ui.screens.training.exercises.library

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.mymenuapp.data.local.ExerciseDao
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.ui.components.CompactIndustrialTopBar

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ExerciseLibraryScreen(
    onBack: () -> Unit,
    onExerciseClick: (Long) -> Unit,
    onBatchAdd: (List<Long>) -> Unit,
    onAddExerciseClick: () -> Unit,
    isSwapMode: Boolean = false,
    isBatchAddMode: Boolean = false,
    viewModel: ExerciseLibraryViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val selectedIds by viewModel.selectedIds.collectAsState()
    val selectionMode by viewModel.selectionMode.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val listState = rememberLazyListState()
    val deleteConfirmId by viewModel.deleteConfirmId.collectAsState()

    // 🆕 BUG FIX: Lifecycle observer sikrer at biblioteket genindlæses ved tilbage-navigation
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.loadExercises()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(isSwapMode, isBatchAddMode) {
        if (isSwapMode || isBatchAddMode) viewModel.toggleSelectionMode(true)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column(modifier = Modifier.background(MaterialTheme.colorScheme.surface)) {
                if (selectionMode) {
                    CompactIndustrialTopBar(
                        title = if (isSwapMode) "SELECT TO SWAP" else "${selectedIds.size} SELECTED",
                        onBack = {
                            if (isSwapMode || isBatchAddMode) onBack()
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
                                if (isSwapMode) {
                                    Icon(Icons.Default.SwapHoriz, null, Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("SWAP", fontWeight = FontWeight.ExtraBold)
                                } else {
                                    Text("ADD (${selectedIds.size})", fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    )
                } else {
                    CompactIndustrialTopBar(
                        title = "EXERCISE LIBRARY",
                        onBack = onBack,
                        actions = {
                            IconButton(onClick = onAddExerciseClick, modifier = Modifier.size(40.dp)) {
                                Icon(Icons.Default.Add, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            }
                        }
                    )
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = viewModel::onSearchQueryChanged,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    placeholder = { Text("Search exercises, brands, equipment...") },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    )
                )

                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp)
                ) {
                    item {
                        FilterChip(
                            selected = uiState.filterMuscle == null,
                            onClick = { viewModel.setMuscleFilter(null) },
                            label = { Text("All") }
                        )
                    }
                    items(MuscleGroup.entries.filter { it != MuscleGroup.CORE }) { muscle ->
                        FilterChip(
                            selected = uiState.filterMuscle == muscle,
                            onClick = { viewModel.setMuscleFilter(muscle) },
                            label = { Text(muscle.name.replace("_", " ")) }
                        )
                    }
                }

                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp)
                ) {
                    items(EquipmentType.entries.toTypedArray()) { equip ->
                        FilterChip(
                            selected = uiState.filterEquipmentType == equip,
                            onClick = { viewModel.setEquipmentTypeFilter(equip) },
                            label = { Text(equip.name.replace("_", " ")) }
                        )
                    }
                }

                HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            if (deleteConfirmId != null) {
                AlertDialog(
                    onDismissRequest = { viewModel.cancelDelete() },
                    title = { Text("Delete Exercise?") },
                    text = { Text("This exercise and all associated history will be removed.") },
                    confirmButton = {
                        TextButton(onClick = { viewModel.confirmDelete() }) {
                            Text("DELETE", color = MaterialTheme.colorScheme.error)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { viewModel.cancelDelete() }) { Text("CANCEL") }
                    }
                )
            }
            if (uiState.isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else if (uiState.groupedExercises.isEmpty()) {
                Text(
                    "No exercises found",
                    modifier = Modifier.align(Alignment.Center),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    uiState.groupedExercises.forEach { (muscleGroup, exercises) ->
                        stickyHeader(key = muscleGroup) {
                            MuscleGroupHeader(
                                title = muscleGroup.name,
                                count = exercises.size
                            )
                        }
                        items(
                            items = exercises,
                            key = { "${muscleGroup.name}_${it.exercise.id}" }
                        ) { meta ->
                            ExerciseLibraryRow(
                                meta = meta,
                                selectionMode = selectionMode,
                                isSelected = selectedIds.contains(meta.exercise.id),
                                onToggleSelection = {
                                    viewModel.toggleExerciseSelection(
                                        id = meta.exercise.id,
                                        isSwapMode = isSwapMode
                                    )
                                },
                                onDelete = { viewModel.requestDelete(meta.exercise.id) },
                                onLongClick = {
                                    if (!selectionMode && !isSwapMode && !isBatchAddMode) {
                                        viewModel.startSelectionWithItem(meta.exercise.id)
                                    }
                                },
                                onClick = {
                                    when {
                                        isSwapMode -> {
                                            viewModel.toggleExerciseSelection(
                                                id = meta.exercise.id,
                                                isSwapMode = true
                                            )
                                        }
                                        isBatchAddMode || selectionMode -> {
                                            viewModel.toggleExerciseSelection(
                                                id = meta.exercise.id,
                                                isSwapMode = false
                                            )
                                        }
                                        else -> onExerciseClick(meta.exercise.id)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MuscleGroupHeader(title: String, count: Int) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(8.dp))
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(4.dp)
            ) {
                Text(
                    text = count.toString(),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ExerciseLibraryRow(
    meta: ExerciseDao.ExerciseWithMeta,
    selectionMode: Boolean,
    isSelected: Boolean,
    onToggleSelection: () -> Unit,
    onDelete: () -> Unit,
    onLongClick: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                }
            )
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (selectionMode) {
            Checkbox(
                checked = isSelected,
                onCheckedChange = { onToggleSelection() },
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(8.dp))
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = meta.exercise.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                meta.exercise.equipment?.let {
                    val label = buildString {
                        append(it.name)
                        meta.exercise.brand?.let { brand -> append(" · $brand") }
                    }
                    Text(
                        text = label,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (meta.hasLastPerformance) {
                    Text(
                        text = "Last: ${meta.lastWeight?.toInt()}×${meta.lastReps}",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = RoundedCornerShape(4.dp)
        ) {
            Text(
                text = "${meta.exercise.preferredIncrementKg} kg",
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }

        Spacer(Modifier.width(8.dp))

        if (!selectionMode) {
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error)
            }
        }
    }

    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
}