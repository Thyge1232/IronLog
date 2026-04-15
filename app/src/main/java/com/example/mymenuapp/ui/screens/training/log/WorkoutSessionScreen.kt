package com.example.mymenuapp.ui.screens.training.log


import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.TimerState
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import java.time.LocalDate
import java.time.format.DateTimeFormatter


sealed interface EmptyWorkoutAction {
    data class ImportTemplate(val date: LocalDate) : EmptyWorkoutAction
    data class CopyHistory(val date: LocalDate) : EmptyWorkoutAction
    data class BuildScratch(val date: LocalDate) : EmptyWorkoutAction
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WorkoutSessionScreen(
    pageState: WorkoutPageState,
    isToday: Boolean,
    timerState: TimerState,
    barbellWeight: Double,
    restTimerDuration: Int,
    // Periodisering
    activePeriodization: ProgramPeriodization?,
    showPeriodizationSheet: Boolean,
    onTogglePeriodizationSheet: (Boolean) -> Unit,
    onUpdatePeriodization: (BlockType, String, String) -> Unit,
    onEmptyAction: (EmptyWorkoutAction) -> Unit,
    onShowUndoSnackbar: (message: String, undoAction: () -> Unit) -> Unit,
    // Opdaterede callbacks
    onLogSet: (Long, Boolean) -> Unit,
    onUpdateSet: (setId: Long, weight: Double, reps: Int, rpe: Float?) -> Unit,   // 🆕 samlet
    onSwap: (Long) -> Unit,
    onChangeBarbell: (Double) -> Unit,
    onAddSet: (Long) -> Unit,
    onFinishWorkout: () -> Unit,
    onChangeDuration: (Int) -> Unit,
    onSkipTimer: () -> Unit,
    onDeleteSet: (Long) -> Unit,
    onDeleteExercise: (Long) -> Unit,
    onReorder: (List<ExerciseWithSets>) -> Unit
) {
    val exercises = remember(pageState.exercises) {
        pageState.exercises.toMutableStateList()
    }
    val expandedStates = remember { mutableStateMapOf<Long, Boolean>() }

    val lazyListState = rememberLazyListState()
    val reorderState = rememberReorderableLazyListState(
        lazyListState = lazyListState,
        onMove = { from, to ->
            exercises.add(to.index, exercises.removeAt(from.index))
            onReorder(exercises.toList())
        }
    )

    Column(modifier = Modifier.fillMaxSize()) {
        activePeriodization?.let { periodization ->
            PeriodizationBar(
                periodization = periodization,
                onEdit = { onTogglePeriodizationSheet(true) }
            )
        }

        // Timer banner (kun hvis der er øvelser)
        if (timerState.isRunning && isToday && exercises.isNotEmpty()) {
            RestTimerBanner(
                secondsRemaining = timerState.secondsRemaining,
                totalSeconds = restTimerDuration,
                currentDuration = restTimerDuration,
                onDismiss = onSkipTimer,
                onChangeDuration = onChangeDuration
            )
        }

        // 🆕 AnimatedContent for at undgå layout springs ved tom/fyldt skift
        AnimatedContent(
            targetState = exercises.isEmpty(),
            transitionSpec = {
                fadeIn() togetherWith fadeOut()
            },
            label = "emptyContentTransition"
        ) { isEmpty ->
            if (isEmpty) {
                // Brug dato fra pageState
                val date = pageState.date
                EmptyWorkoutContent(
                    date = date,
                    onAction = onEmptyAction
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    state = lazyListState
                ) {
                    items(exercises, key = { it.exercise.id }) { item ->
                        val exerciseId = item.exercise.id
                        val isExpanded = expandedStates[exerciseId] ?: false
                        ReorderableItem(reorderState, key = item.exercise.id) { isDragging ->
                            ExerciseGridCard(
                                item = item,
                                isExpanded = isExpanded,
                                onToggleExpand = { expanded -> expandedStates[exerciseId] = expanded },

                                barbellWeight = barbellWeight,
                                onLogSet = { setId, isCompleted ->
                                    onLogSet(setId, isCompleted)
                                },
                                onUpdateSet = { setId, weight, reps, rpe ->
                                    onUpdateSet(setId, weight, reps, rpe)
                                },
                                onSwap = { onSwap(item.exercise.id) },
                                onChangeBarbell = onChangeBarbell,
                                onAddSet = { onAddSet(item.exercise.id) },
                                onDeleteSet = { setId -> onDeleteSet(setId) },
                                onDeleteExercise = {                                      // ✅ ingen parameter – fanger exerciseId fra scope
                                    expandedStates.remove(exerciseId)
                                    onDeleteExercise(exerciseId)
                                },
                                dragHandle = {
                                    Icon(
                                        Icons.Default.DragHandle,
                                        contentDescription = null,
                                        modifier = Modifier.draggableHandle(),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                isDragging = isDragging
                            )
                        }
                    }
                }
            }
        }

        // Finish knap (kun hvis der er completed sets)
        if (isToday && pageState.exercises.any { it.sets.any { s -> s.isCompleted } }) {
            Button(
                onClick = onFinishWorkout,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .height(56.dp)
            ) {
                Text("FINISH WORKOUT", fontWeight = FontWeight.Bold)
            }
        }
    }

    // Periodization sheet
    if (showPeriodizationSheet && activePeriodization != null) {
        ProgramPeriodizationSheet(
            current = activePeriodization,
            onDismiss = { onTogglePeriodizationSheet(false) },
            onSave = { blockType, mesoName, progressionScheme ->
                onUpdatePeriodization(blockType, mesoName, progressionScheme)
            }
        )
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RestTimerBanner(
    secondsRemaining: Int,
    totalSeconds: Int,
    currentDuration: Int,
    onDismiss: () -> Unit,
    onChangeDuration: (Int) -> Unit
) {
    var timerExpanded by remember { mutableStateOf(true) }
    var showDurationPicker by remember { mutableStateOf(false) }

    if (showDurationPicker) {
        AlertDialog(
            onDismissRequest = { showDurationPicker = false },
            title = { Text("Pausetid") },
            text = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(60, 90, 120, 180).forEach { secs ->
                        FilterChip(
                            selected = currentDuration == secs,
                            onClick = { onChangeDuration(secs); showDurationPicker = false },
                            label = { Text("${secs}s") }
                        )
                    }
                }
            },
            confirmButton = {}
        )
    }



    Surface(color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Timer, null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                Spacer(Modifier.width(8.dp))
                Text(
                    String.format(java.util.Locale.US, "%d:%02d", secondsRemaining / 60, secondsRemaining % 60),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                IconButton(onClick = { showDurationPicker = true }) {
                    Icon(Icons.Default.Settings, null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                }
                TextButton(onClick = onDismiss) {
                    Text("Skip", color = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = { timerExpanded = !timerExpanded }) {
                    Icon(
                        if (timerExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            AnimatedVisibility(visible = timerExpanded) {
                LinearProgressIndicator(
                    progress = {
                        if (totalSeconds > 0) secondsRemaining.toFloat() / totalSeconds.toFloat()
                        else 0f
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 8.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.2f)
                )
            }
        }
    }
}

@Composable
fun PeriodizationBar(
    periodization: ProgramPeriodization,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val blockType = periodization.blockType
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
            .fillMaxWidth()
            .clickable { onEdit() }
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(
                        when (blockType) {
                            BlockType.INTENSIFICATION -> Color(0xFFE53935)
                            BlockType.PEAK -> Color(0xFFFFB300)
                            BlockType.DELOAD -> Color(0xFF43A047)
                            else -> MaterialTheme.colorScheme.primary
                        },
                        CircleShape
                    )
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "${periodization.programName} · ${blockType.displayName} (Wk ${periodization.weekNumber}) · 🎯 RPE ${blockType.targetRpe}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                Icons.Default.Edit,
                contentDescription = "Edit periodization",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgramPeriodizationSheet(
    current: ProgramPeriodization,
    onDismiss: () -> Unit,
    onSave: (BlockType, String, String) -> Unit
) {
    var selectedBlockType by remember { mutableStateOf(current.blockType) }
    var mesoName by remember { mutableStateOf(current.mesoName) }
    var progressionScheme by remember { mutableStateOf(current.progressionScheme) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            Text(
                text = "Edit Training Block",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(16.dp))

            // Block Type Dropdown
            var blockExpanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(
                expanded = blockExpanded,
                onExpandedChange = { blockExpanded = it }
            ) {
                OutlinedTextField(
                    value = selectedBlockType.displayName,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Block Type") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = blockExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor()
                )
                ExposedDropdownMenu(
                    expanded = blockExpanded,
                    onDismissRequest = { blockExpanded = false }
                ) {
                    BlockType.entries.forEach { type ->
                        DropdownMenuItem(
                            text = { Text(type.displayName) },
                            onClick = {
                                selectedBlockType = type
                                blockExpanded = false
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Meso Name
            OutlinedTextField(
                value = mesoName,
                onValueChange = { mesoName = it },
                label = { Text("Block Name") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Progression Scheme Dropdown
            val schemes = listOf("Linear", "Double Progression", "RPE-based", "Wave Loading")
            var schemeExpanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(
                expanded = schemeExpanded,
                onExpandedChange = { schemeExpanded = it }
            ) {
                OutlinedTextField(
                    value = progressionScheme,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Progression Model") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = schemeExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor()
                )
                ExposedDropdownMenu(
                    expanded = schemeExpanded,
                    onDismissRequest = { schemeExpanded = false }
                ) {
                    schemes.forEach { scheme ->
                        DropdownMenuItem(
                            text = { Text(scheme) },
                            onClick = {
                                progressionScheme = scheme
                                schemeExpanded = false
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Info om target RPE
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = "Target RPE for this block: ${selectedBlockType.targetRpe}",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(12.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        onSave(selectedBlockType, mesoName, progressionScheme)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Save")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
@Composable
private fun EmptyWorkoutContent(
    date: LocalDate,
    onAction: (EmptyWorkoutAction) -> Unit
) {
    EmptyStateLayout(
        title = "Workout is empty",
        subtitle = date.format(DateTimeFormatter.ofPattern("EEE, MMM d")),
        primaryButtonText = "Add Exercise",
        onPrimaryClick = { onAction(EmptyWorkoutAction.BuildScratch(date)) },
        secondaryButton1Text = "Copy from History",
        onSecondary1Click = { onAction(EmptyWorkoutAction.CopyHistory(date)) },
        secondaryButton2Text = "Import Template",
        onSecondary2Click = { onAction(EmptyWorkoutAction.ImportTemplate(date)) }
    )
}