package com.example.mymenuapp.ui.screens.training.program.create

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.nav.Screen
import com.example.mymenuapp.ui.components.CustomNumpad
import com.example.mymenuapp.ui.components.NumpadConfig
import com.example.mymenuapp.ui.screens.training.log.ProgramPeriodization
import kotlinx.serialization.json.Json
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

enum class SlotField { WEIGHT, SETS, REPS, RPE }

data class ActiveInputTarget(
    val dayId: Long,
    val slotId: Long,
    val field: SlotField
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ProgramBuilderScreen(
    onBack: () -> Unit,
    onActivateProgram: (Long) -> Unit,
    navController: NavController,
    viewModel: ProgramBuilderViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val listState = rememberLazyListState()
    val focusManager = LocalFocusManager.current
    val deleteConfirmDayId by viewModel.deleteConfirmDayId.collectAsState()

    // Sætter Reorderable op på ROD-niveauet (Sikker drag-and-drop)
    val reorderableState = rememberReorderableLazyListState(listState) { from, to ->
        val fromId = from.key as? Long ?: return@rememberReorderableLazyListState
        val toId = to.key as? Long ?: return@rememberReorderableLazyListState
        viewModel.reorderExerciseByKey(fromId, toId)
    }
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(Unit) {
        viewModel.invalidInputEvent.collect {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }


    LaunchedEffect(uiState.activeInput) {
        uiState.activeInput?.let { target ->
            val headerIdx = dayHeaderIndex(uiState.days, uiState.expandedDayId, target.dayId)
            if (headerIdx in 0 until listState.layoutInfo.totalItemsCount) {
                listState.animateScrollToItem(headerIdx)
            }
        }
    }


    val selectedIds: List<Long>? = navController.currentBackStackEntry
        ?.savedStateHandle?.get<List<Long>>("selected_exercises")
    val addingToDayId = navController.currentBackStackEntry
        ?.savedStateHandle?.get<Long>("adding_to_day_id")

    LaunchedEffect(selectedIds) {
        if (selectedIds != null && addingToDayId != null) {
            viewModel.onExercisesBatchSelected(addingToDayId, selectedIds)
            navController.currentBackStackEntry?.savedStateHandle?.remove<List<Long>>("selected_exercises")
            navController.currentBackStackEntry?.savedStateHandle?.remove<Long>("adding_to_day_id")
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Program Builder",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (uiState.lastSavedText.isNotEmpty()) {
                        Text(
                            uiState.lastSavedText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                }
                Button(
                    onClick = { viewModel.saveProgramFinal() },
                    enabled = uiState.canSave && !uiState.isSaving,
                    shape = MaterialTheme.shapes.small
                ) {
                    if (uiState.isSaving) CircularProgressIndicator(
                        Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    else Text("SAVE", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {

            // 🚀 DEN FLADE LAZYCOLUMN (No jank!)
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = if (uiState.activeInput != null) 200.dp else 80.dp)
            ) {
                // 1. PROGRAM NAVN
                item(key = "program_name_input") {
                    OutlinedTextField(
                        value = uiState.programName,
                        onValueChange = viewModel::onProgramNameChange,
                        placeholder = { Text("Program Name") },
                        textStyle = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent
                        ),
                        singleLine = true
                    )
                }

                // 2. COMMAND CENTER (Periodization Chips)
                item(key = "periodization_chips") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = { viewModel.onPeriodizationEditClick() },
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "🔄 ${uiState.blockType.displayName} (Wk ${uiState.weekInBlock})",  // ← weekInBlock
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))

                        Surface(
                            onClick = { viewModel.onPeriodizationEditClick() },
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            val weekConfig = uiState.blockType.weekConfig(uiState.weekInBlock)
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "🎯 RPE ${weekConfig.baseRpe} · Vol ${(weekConfig.volumeMultiplier * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                        }
                    }
                }

                // 3. FLAD ITERATION AF DAGE OG ØVELSER
                uiState.days.forEach { day ->

                    stickyHeader(key = "header_${day.id}") {
                        DayHeader(
                            day = day,
                            isExpanded = uiState.expandedDayId == day.id,
                            onToggle = { viewModel.toggleDayExpanded(day.id) },
                            onNameChange = { viewModel.updateDayName(day.id, it) },
                            onAddExercise = {
                                navController.currentBackStackEntry?.savedStateHandle?.set(
                                    "adding_to_day_id",
                                    day.id
                                )
                                navController.navigate(Screen.ExerciseLibrary(isSelectionMode = true))
                            },
                            onRemoveDay = { viewModel.requestDeleteDay(day.id) }                        )
                    }

                    if (uiState.expandedDayId == day.id) {
                        item(key = "table_header_${day.id}") {
                            TableHeader()
                        }

                        // LØFTET UD AF NESTED LISTE!
                        items(day.exercises, key = { it.id }) { slot ->
                            ReorderableItem(reorderableState, key = slot.id) { isDragging ->
                                val elevation by animateDpAsState(
                                    if (isDragging) 4.dp else 0.dp,
                                    label = "drag_elev"
                                )

                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shadowElevation = elevation,
                                    color = if (isDragging) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent
                                ) {
                                    ExerciseGridRow(
                                        slot = slot,
                                        dayId = day.id,
                                        jsonParser = viewModel.jsonParser, // <-- TILFØJET
                                        activeInput = uiState.activeInput,
                                        dragHandleModifier = Modifier.draggableHandle(),
                                        onCellTap = { field ->
                                            focusManager.clearFocus()
                                            viewModel.onCellTapped(day.id, slot.id, field)
                                        },
                                        onSwipeStep = { field, delta ->
                                            viewModel.onSwipeStep(
                                                day.id,
                                                slot.id,
                                                field,
                                                delta
                                            )
                                        },
                                        onUpdatePreset = { preset ->
                                            viewModel.applyPreset(
                                                day.id,
                                                slot.id,
                                                preset
                                            )
                                        },
                                        onRemove = {
                                            viewModel.removeExerciseFromDay(
                                                day.id,
                                                slot.id
                                            )
                                        },
                                        onSaveCustom = { dayId, slotId, newJson, newRpe ->
                                            viewModel.applyCustomStrategy(
                                                dayId,
                                                slotId,
                                                newJson,
                                                newRpe
                                            )
                                        })


                                }
                            }
                        }
                    }
                }

                // 4. ADD DAY BUTTON
                item(key = "add_day_btn") {
                    OutlinedButton(
                        onClick = { viewModel.addDay() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 24.dp)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Default.Add, null)
                        Spacer(Modifier.width(8.dp))
                        Text("ADD TRAINING DAY")
                    }
                }
            }

            // 5. PERIODIZATION SHEET
            if (uiState.showPeriodizationSheet) {
                ProgramPeriodizationSheet(
                    current = ProgramPeriodization(
                        programId = uiState.originalProgramId ?: 0L,
                        programName = uiState.programName,
                        blockType = uiState.blockType,
                        weekInBlock = uiState.weekInBlock,
                        currentWeek = uiState.currentWeek,
                        mesoName = uiState.mesoName,
                        progressionScheme = uiState.progressionScheme
                    ),
                    onDismiss = { viewModel.onPeriodizationDismiss() },
                    onSave = { blockType, mesoName, scheme, week ->
                        viewModel.updatePeriodization(blockType, mesoName, scheme, week)
                    }

                )
            }
            if (deleteConfirmDayId != null) {
            AlertDialog(
                onDismissRequest = { viewModel.cancelDeleteDay() },
                title = { Text("Delete Day?") },
                text = { Text("All exercises in this day will be removed.") },
                confirmButton = {
                    TextButton(onClick = { viewModel.confirmDeleteDay() }) {
                        Text("DELETE", color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.cancelDeleteDay() }) { Text("CANCEL") }
                }
            )
        }

            // 6. NUMPAD
            AnimatedVisibility(
                visible = uiState.activeInput != null,
                enter = slideInVertically { it },
                exit = slideOutVertically { it },
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                uiState.activeInput?.let { active ->
                    val step = when (active.field) {
                        SlotField.WEIGHT -> "2.5"
                        SlotField.SETS, SlotField.REPS -> "1"
                        SlotField.RPE -> "0.5"
                    }
                    CustomNumpad(
                        config = NumpadConfig(
                            decimalSeparatorEnabled = active.field != SlotField.REPS,
                            contextStepAdd = "+$step",
                            contextStepSub = "-$step",
                            showNextButton = true,
                            showDoneButton = true,
                            onKeyPress = viewModel::onNumpadInput,
                            onBackspace = viewModel::onNumpadBackspace,
                            onContextAdd = { viewModel.onNumpadContextAdd(active) },
                            onContextSub = { viewModel.onNumpadContextSub(active) },
                            onNext = viewModel::onNumpadNext,
                            onDone = viewModel::onNumpadDone
                        ),
                        modifier = Modifier
                    )
                }
            }
        }
    }
}

// ─── Underkomponenter ───────────────────────────────────────────────────────

// Øverst i filen, udenfor alle composables
private fun dayHeaderIndex(
    days: List<WorkoutDayDraft>,
    expandedDayId: Long?,
    targetDayId: Long
): Int {
    var index = 0
    index++ // program_name_input
    index++ // periodization_chips

    for (day in days) {
        if (day.id == targetDayId) return index
        index++ // stickyHeader

        if (expandedDayId == day.id) {
            index++ // TableHeader
            index += day.exercises.size
        }
    }
    return -1
}

@Composable
fun DayHeader(
    day: WorkoutDayDraft,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    onNameChange: (String) -> Unit,
    onAddExercise: () -> Unit,
    onRemoveDay: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onToggle) {
                Icon(
                    if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    null
                )
            }
            BasicTextField(
                value = day.name,
                onValueChange = onNameChange,
                textStyle = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onAddExercise) {
                Icon(Icons.Default.Add, null, tint = MaterialTheme.colorScheme.primary)
            }
            IconButton(onClick = onRemoveDay) {
                Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

private val DragZoneWidth = 40.dp
private val SetsColWidth = 40.dp
private val RepsColWidth = 40.dp
private val KgColWidth = 48.dp
private val RpeColWidth = 40.dp
private val ActionZoneWidth = 40.dp

@Composable
fun TableHeader() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(32.dp)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Spacer(modifier = Modifier.width(DragZoneWidth))

        Text(
            "EXERCISE",
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Text(
            "SETS",
            modifier = Modifier.width(SetsColWidth),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelSmall
        )
        Text(
            "REPS",
            modifier = Modifier.width(RepsColWidth),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelSmall
        )
        Text(
            "KG",
            modifier = Modifier.width(KgColWidth),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelSmall
        )
        Text(
            "RPE",
            modifier = Modifier.width(RpeColWidth),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelSmall
        )

        Spacer(modifier = Modifier.width(ActionZoneWidth))
    }
}

@Composable
fun ExerciseGridRow(
    slot: ExerciseSlotDraft,
    dayId: Long,
    jsonParser: Json, // <-- TILFØJET
    dragHandleModifier: Modifier = Modifier,
    activeInput: ActiveInputTarget?,
    onCellTap: (SlotField) -> Unit,
    onSwipeStep: (SlotField, Int) -> Unit,
    onUpdatePreset: (ProgressionPreset) -> Unit,
    onRemove: () -> Unit,
    onSaveCustom: (dayId: Long, slotId: Long, json: String, rpe: String) -> Unit
) {
    val isFocused = activeInput?.slotId == slot.id
    val focusField = activeInput?.field
    var showMenu by remember { mutableStateOf(false) }
    var showCustomConfig by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }


    // Tjek om den er låst til Smart Defaults


    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .background(
                    if (isFocused) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)
                    else Color.Transparent
                )
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // DRAG ZONE
            Box(
                Modifier
                    .width(DragZoneWidth)
                    .then(dragHandleModifier),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.DragHandle,
                    null,
                    modifier = Modifier.size(24.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                )
            }
            val haptic = LocalHapticFeedback.current

            Text(
                slot.exerciseName,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onLongPress = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                showDeleteConfirm = true
                            }
                        )
                    },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )



            // INPUT CELLS
            GridCell(
                value = slot.sets,
                isFocused = isFocused && focusField == SlotField.SETS,
                modifier = Modifier.width(SetsColWidth),
                onClick = { onCellTap(SlotField.SETS) },
                onSwipeStep = { delta -> onSwipeStep(SlotField.SETS, delta) }
            )
            GridCell(
                value = slot.reps,
                isFocused = isFocused && focusField == SlotField.REPS,
                modifier = Modifier.width(RepsColWidth),
                onClick = { onCellTap(SlotField.REPS) },
                onSwipeStep = { delta -> onSwipeStep(SlotField.REPS, delta) }
            )
            GridCell(
                value = slot.weight.ifEmpty { "Auto" },
                isFocused = isFocused && focusField == SlotField.WEIGHT,
                modifier = Modifier.width(KgColWidth),
                onClick = { onCellTap(SlotField.WEIGHT) },
                placeholderStyle = slot.weight.isEmpty(),
                onSwipeStep = { delta -> onSwipeStep(SlotField.WEIGHT, delta) }
            )
            GridCell(
                value = slot.rpe,
                isFocused = isFocused && focusField == SlotField.RPE,
                modifier = Modifier.width(RpeColWidth),
                onClick = { onCellTap(SlotField.RPE) },
                onSwipeStep = { delta -> onSwipeStep(SlotField.RPE, delta) }
            )

            // ACTION ZONE
            Box(Modifier.width(ActionZoneWidth), contentAlignment = Alignment.Center) {
                IconButton(onClick = { showMenu = true }, modifier = Modifier.size(32.dp)) {
                    val preset = slot.progressionPreset
                    val hasJson = slot.progressionStrategyJson != null

                    // Bestem ikon ud fra preset (alle har blå farve)
                    val (icon, tintColor) = when {
                        preset == ProgressionPreset.BLOCK_DEFAULT -> Icons.Default.Link to MaterialTheme.colorScheme.primary
                        preset == ProgressionPreset.HIT_STANDARD  -> Icons.Default.FlashOn to MaterialTheme.colorScheme.primary
                        preset == ProgressionPreset.STRAIGHT_SETS -> Icons.Default.Remove to MaterialTheme.colorScheme.primary
                        preset == ProgressionPreset.NONE          -> Icons.Default.Circle to MaterialTheme.colorScheme.primary
                        preset == ProgressionPreset.CUSTOM        -> Icons.Default.Settings to MaterialTheme.colorScheme.primary
                        // Fallback når intet preset er sat endnu: det blå lyn vises
                        hasJson -> Icons.Default.FlashOn to MaterialTheme.colorScheme.primary
                        else    -> Icons.Default.FlashOn to MaterialTheme.colorScheme.primary
                    }

                    Icon(
                        imageVector = icon,
                        contentDescription = "Progression",
                        tint = tintColor,
                        modifier = Modifier.size(20.dp)
                    )
                }

                DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                    Text(
                        "Progression Strategy",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    // 🔗 Sync to Block
                    DropdownMenuItem(
                        text = { Text("Sync to Block") },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Link,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        onClick = {
                            onUpdatePreset(ProgressionPreset.BLOCK_DEFAULT); showMenu = false
                        }
                    )
                    // ⚡ HIT
                    DropdownMenuItem(
                        text = { Text("HIT (RPE 9 + Backoffs)") },
                        leadingIcon = {
                            Icon(
                                Icons.Default.FlashOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        onClick = {
                            onUpdatePreset(ProgressionPreset.HIT_STANDARD); showMenu = false
                        }
                    )
                    // ➖ Straight Sets
                    DropdownMenuItem(
                        text = { Text("Straight Sets (RPE 8)") },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Remove,      // minus‑ikon
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        onClick = {
                            onUpdatePreset(ProgressionPreset.STRAIGHT_SETS); showMenu = false
                        }
                    )
                    // ⭕ None
                    DropdownMenuItem(
                        text = { Text("None (Manual)") },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Circle,       // cirkel
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        onClick = { onUpdatePreset(ProgressionPreset.NONE); showMenu = false }
                    )
                    // ⚙️ Custom
                    DropdownMenuItem(
                        text = { Text("Custom…") },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Settings,     // tandhjul
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        onClick = { showCustomConfig = true; showMenu = false }
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    // 🗑️ Delete
                    DropdownMenuItem(
                        text = { Text("Delete Exercise", color = MaterialTheme.colorScheme.error) },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Delete,
                                null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = { showDeleteConfirm = true; showMenu = false }                    )
                }
            }
        }
        HorizontalDivider(
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        )
    }
    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Exercise", fontWeight = FontWeight.Bold) },
            text = { Text("${slot.exerciseName}  Is going to be deleted. Are you sure?") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onRemove()
                }) {
                    Text("SLET", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("CANCEL") }
            }
        )
    }

    if (showCustomConfig) {
        CustomProgressionBottomSheet(
            jsonParser = jsonParser,
            initialJson = slot.progressionStrategyJson,
            slot = slot,
            onDismiss = { showCustomConfig = false },
            onSave = { newJson, newRpe ->
                onSaveCustom(dayId, slot.id, newJson, newRpe)
                showCustomConfig = false
            }
        )
    }
}

@Composable
fun GridCell(
    value: String,
    isFocused: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onSwipeStep: ((Int) -> Unit)? = null,
    placeholderStyle: Boolean = false
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val dragStepThresholdPx = with(density) { 35.dp.toPx() }
    var totalDrag by remember { mutableFloatStateOf(0f) }
    var lastStep by remember { mutableIntStateOf(0) }
    val updatedOnSwipeStep by rememberUpdatedState(onSwipeStep)

    Box(
        modifier = modifier
            .height(44.dp)
            .background(
                if (isFocused) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                else Color.Transparent,
                RoundedCornerShape(4.dp)
            )
            .clickable { onClick() }
            .pointerInput(Unit) {
                if (updatedOnSwipeStep == null) return@pointerInput
                detectVerticalDragGestures(
                    onDragStart = { totalDrag = 0f; lastStep = 0 },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        totalDrag += dragAmount
                        val steps = (-totalDrag / dragStepThresholdPx).toInt()
                        if (steps != lastStep) {
                            val delta = steps - lastStep
                            lastStep = steps
                            updatedOnSwipeStep?.invoke(delta)
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    },
                    onDragEnd = {},
                    onDragCancel = {}
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = FontFamily.Monospace,
                fontWeight = if (isFocused) FontWeight.Bold else FontWeight.Normal,
                color = if (placeholderStyle) MaterialTheme.colorScheme.onSurfaceVariant.copy(
                    alpha = 0.5f
                )
                else MaterialTheme.colorScheme.onSurface
            )
        )
        if (isFocused) {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(0.5f)
                    .height(2.dp)
                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(1.dp))
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgramPeriodizationSheet(
    current: ProgramPeriodization,
    onDismiss: () -> Unit,
    onSave: (BlockType, String, String, Int) -> Unit
) {
    var selectedBlockType by remember { mutableStateOf(current.blockType) }
    var mesoName by remember { mutableStateOf(current.mesoName) }
    var progressionScheme by remember { mutableStateOf(current.progressionScheme) }
    var week by remember { mutableIntStateOf(current.weekInBlock) }
    val haptic = LocalHapticFeedback.current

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
                "Edit Training Block",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(16.dp))

            // ── Week Number ──
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Week In Block", style = MaterialTheme.typography.bodyMedium)

                Text(
                    "Current macro week: ${current.currentWeek}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.weight(1f))
                IconButton(
                    onClick = {
                        week = (week - 1).coerceAtLeast(1)
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                ) { Icon(Icons.Default.Remove, null) }

                Text(
                    text = week.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )

                IconButton(
                    onClick = {
                        week = (week + 1).coerceAtLeast(1)
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                ) { Icon(Icons.Default.Add, null) }
            }

            Spacer(modifier = Modifier.height(16.dp))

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
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor()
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

            OutlinedTextField(
                value = mesoName,
                onValueChange = { mesoName = it },
                label = { Text("Block Name") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(16.dp))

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
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor()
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

            val previewConfig = selectedBlockType.weekConfig(week)
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(8.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "Week $week preview:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "RPE ${previewConfig.baseRpe} · " +
                                "Vol ${(previewConfig.volumeMultiplier * 100).toInt()}% · " +
                                "Backoffs: ${previewConfig.backoffSets}×${(previewConfig.backoffPercent * 100).toInt()}%",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSave(selectedBlockType, mesoName, progressionScheme, week)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Save") }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}