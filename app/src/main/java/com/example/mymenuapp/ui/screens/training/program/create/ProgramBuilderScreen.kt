package com.example.mymenuapp.ui.screens.training.program.create

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.nav.Screen
import com.example.mymenuapp.ui.components.CompactIndustrialTopBar
import com.example.mymenuapp.ui.components.CustomNumpad
import com.example.mymenuapp.ui.components.NumpadConfig
import com.example.mymenuapp.ui.screens.training.log.ProgramPeriodization
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import java.util.Locale
import kotlin.math.roundToInt

enum class SlotField { WEIGHT, SETS, REPS, RPE }

internal fun Modifier.horizontalFadeEdges(
    color: Color,
    fadeFraction: Float = 0.08f
): Modifier = drawWithContent {
    drawContent()
    val w = size.width.toFloat()
    val fadePx = w * fadeFraction
    if (fadePx > 0f) {
        drawRect(
            brush = Brush.horizontalGradient(
                0f to color, 1f to Color.Transparent,
                startX = 0f, endX = fadePx
            )
        )
        drawRect(
            brush = Brush.horizontalGradient(
                0f to Color.Transparent, 1f to color,
                startX = w - fadePx, endX = w
            )
        )
    }
}

    @Immutable
    data class ActiveInputTarget(
        val dayId: Long,
        val slotId: Long,
        val field: SlotField,
        val isFirstKeystroke: Boolean = true
    )

    @OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
    @Composable
    fun ProgramBuilderScreen(
        onBack: () -> Unit,
        onActivateProgram: (Long) -> Unit,
        navController: NavController,
        viewModel: ProgramBuilderViewModel = hiltViewModel()
    ) {
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()
        val listState = rememberLazyListState()
        val focusManager = LocalFocusManager.current
        val deleteConfirmDayId by viewModel.deleteConfirmDayId.collectAsState()

        val snackbarHostState = remember { SnackbarHostState() }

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

        LaunchedEffect(Unit) {
            viewModel.saveSuccess.collect { savedId ->
                val result = snackbarHostState.showSnackbar(
                    message = "Program saved successfully",
                    actionLabel = "BACK TO PROGRAMS",
                    duration = SnackbarDuration.Short
                )
                when (result) {
                    SnackbarResult.ActionPerformed -> {
                        onBack()
                    }

                    SnackbarResult.Dismissed -> {
                    }
                }
            }
        }

        LaunchedEffect(Unit) {
            viewModel.snackbarEvent.collect { message ->
                snackbarHostState.showSnackbar(message)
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

        if (uiState.showDiscardDialog) {
            AlertDialog(
                onDismissRequest = { viewModel.cancelDiscard() },
                title = { Text("Discard Changes?", fontWeight = FontWeight.Bold) },
                text = { Text("You have unsaved changes. Are you sure you want to leave?") },
                confirmButton = {
                    TextButton(onClick = {
                        viewModel.confirmDiscard()
                        onBack()
                    }) {
                        Text(
                            "DISCARD",
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.cancelDiscard() }) { Text("KEEP EDITING") }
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

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                CompactIndustrialTopBar(
                    title = "PROGRAM BUILDER",
                    subtitle = uiState.lastSavedText.ifEmpty { null },
                    onBack = { if (uiState.isDirty) viewModel.requestDiscard() else onBack() },
                    actions = {
                        Button(
                            onClick = { viewModel.saveProgramFinal() },
                            enabled = uiState.canSave && !uiState.isSaving,
                            shape = MaterialTheme.shapes.small,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            if (uiState.isSaving) CircularProgressIndicator(
                                Modifier.size(16.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            else Text("SAVE", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                )
            },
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
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }
        ) { innerPadding ->
            Box(modifier = Modifier.padding(innerPadding)) {

                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = if (uiState.activeInput != null) 200.dp else 80.dp)
                ) {
                    // 1. PROGRAM NAVN
                    item(key = "program_name_input") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            OutlinedTextField(
                                value = uiState.programName,
                                onValueChange = viewModel::onProgramNameChange,
                                placeholder = { Text("Program Name") },
                                textStyle = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color.Transparent,
                                    unfocusedBorderColor = Color.Transparent
                                ),
                                singleLine = true
                            )
                            if (uiState.programName.isBlank() && uiState.isDirty) {
                                Text(
                                    text = "Program name required",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                                )
                            }
                        }
                    }

                    // 2. COMMAND CENTER (Konsolideret til én Surface)
                    item(key = "periodization_chips") {
                        val weekConfig = uiState.blockType.weekConfig(uiState.weekInBlock)
                        Surface(
                            onClick = { viewModel.onPeriodizationEditClick() },
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                                .height(48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "🔄 ${uiState.blockType.displayName} (Wk ${uiState.weekInBlock})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(Modifier.weight(1f))
                                Text(
                                    text = "🎯 RPE ${weekConfig.baseRpe} · Vol ${(weekConfig.volumeMultiplier * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    item(key = "auto_sync_toggle") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Auto-sync targets",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Update program weights after each workout",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = uiState.autoSyncTargets,
                                onCheckedChange = { enabled ->
                                    viewModel.onToggleAutoSync(enabled)
                                }
                            )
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
                                onRemoveDay = { viewModel.requestDeleteDay(day.id) }
                            )
                        }

                        if (uiState.expandedDayId == day.id) {
                            item(key = "table_header_${day.id}") {
                                TableHeader()
                            }

                            items(day.exercises, key = { it.id }) { slot ->
                                val onCellTap = remember(day.id, slot.id) {
                                    { field: SlotField ->
                                        focusManager.clearFocus()
                                        viewModel.onCellTapped(day.id, slot.id, field)
                                    }
                                }
                                val onSwipeStep = remember(day.id, slot.id) {
                                    { field: SlotField, delta: Int ->
                                        viewModel.onSwipeStep(day.id, slot.id, field, delta)
                                    }
                                }
                                val onUpdatePreset = remember(day.id, slot.id) {
                                    { preset: ProgressionPreset ->
                                        viewModel.applyPreset(day.id, slot.id, preset)
                                    }
                                }
                                val onRemove = remember(day.id, slot.id) {
                                    {
                                        viewModel.removeExerciseFromDay(day.id, slot.id)
                                    }
                                }
                                val onSaveCustom = remember(day.id, slot.id) {
                                    { dayId: Long, slotId: Long, newJson: String, newRpe: String, newReps: String, newIncrement: Float ->
                                        viewModel.applyCustomStrategy(
                                            dayId,
                                            slotId,
                                            newJson,
                                            newRpe,
                                            newReps,
                                            newIncrement
                                        )
                                    }
                                }

                                val isFocused by remember(slot.id) {
                                    derivedStateOf { uiState.activeInput?.slotId == slot.id }
                                }
                                val focusField by remember(slot.id) {
                                    derivedStateOf { uiState.activeInput?.takeIf { it.slotId == slot.id }?.field }
                                }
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
                                            jsonParser = viewModel.jsonParser,
                                            dragHandleModifier = Modifier.draggableHandle(),
                                            isFocused = isFocused,
                                            focusField = focusField,
                                            onCellTap = onCellTap,
                                            onSwipeStep = onSwipeStep,
                                            onUpdatePreset = onUpdatePreset,
                                            onRemove = onRemove,
                                            onSaveCustom = onSaveCustom
                                        )
                                    }
                                }
                            }
                        }
                    }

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
                    item(key = "validation_feedback") {
                        if (uiState.days.isEmpty() && uiState.isDirty) {
                            Text(
                                text = "Add at least one training day",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                            )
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
                            progressionScheme = uiState.progressionScheme
                        ),
                        onDismiss = { viewModel.onPeriodizationDismiss() },
                        onSave = { blockType, scheme, week ->
                            viewModel.updatePeriodization(blockType, scheme, week)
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

    private fun dayHeaderIndex(
        days: List<WorkoutDayDraft>,
        expandedDayId: Long?,
        targetDayId: Long
    ): Int {
        var index = 0
        index++
        index++
        index++
        for (day in days) {
            if (day.id == targetDayId) return index
            index++
            if (expandedDayId == day.id) {
                index++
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
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Delete Day",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                }
            }
        }
    }

    private val DragZoneWidth = 20.dp
    private val SetsColWidth = 36.dp
    private val RepsColWidth = 36.dp
    private val KgColWidth = 44.dp
    private val RpeColWidth = 38.dp
    private val ActionZoneWidth = 30.dp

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
        jsonParser: Json,
        dragHandleModifier: Modifier = Modifier,
        isFocused: Boolean,
        focusField: SlotField?,
        onCellTap: (SlotField) -> Unit,
        onSwipeStep: (SlotField, Int) -> Unit,
        onUpdatePreset: (ProgressionPreset) -> Unit,
        onRemove: () -> Unit,
        onSaveCustom: (dayId: Long, slotId: Long, json: String, rpe: String, reps: String, increment: Float) -> Unit
    ) {
        var showMenu by remember { mutableStateOf(false) }
        var showCustomConfig by remember { mutableStateOf(false) }
        var showDeleteConfirm by remember { mutableStateOf(false) }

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

                        val icon = when {
                            preset == ProgressionPreset.BLOCK_DEFAULT -> Icons.Default.Link
                            preset == ProgressionPreset.HIT_STANDARD -> Icons.Default.FlashOn
                            preset == ProgressionPreset.STRAIGHT_SETS -> Icons.Default.Remove
                            preset == ProgressionPreset.NONE -> Icons.Default.Circle
                            preset == ProgressionPreset.CUSTOM -> Icons.Default.Settings
                            hasJson -> Icons.Default.FlashOn
                            else -> Icons.Default.FlashOn
                        }
                        Icon(
                            imageVector = icon,
                            contentDescription = "Progression",
                            tint = MaterialTheme.colorScheme.primary,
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
                        DropdownMenuItem(
                            text = { Text("Sync to Block") },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Link,
                                    null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            onClick = {
                                onUpdatePreset(ProgressionPreset.BLOCK_DEFAULT); showMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("HIT (RPE 9 + Backoffs)") },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.FlashOn,
                                    null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            onClick = {
                                onUpdatePreset(ProgressionPreset.HIT_STANDARD); showMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Straight Sets (RPE 8)") },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Remove,
                                    null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            onClick = {
                                onUpdatePreset(ProgressionPreset.STRAIGHT_SETS); showMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("None (Manual)") },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Circle,
                                    null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            onClick = { onUpdatePreset(ProgressionPreset.NONE); showMenu = false }
                        )
                        DropdownMenuItem(
                            text = { Text("Custom…") },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Settings,
                                    null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            onClick = { showCustomConfig = true; showMenu = false }
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        DropdownMenuItem(
                            text = {
                                Text(
                                    "Delete Exercise",
                                    color = MaterialTheme.colorScheme.error
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Delete,
                                    null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = { showDeleteConfirm = true; showMenu = false }
                        )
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
                text = { Text("${slot.exerciseName} Is going to be deleted. Are you sure?") },
                confirmButton = {
                    TextButton(onClick = {
                        showDeleteConfirm = false
                        onRemove()
                    }) {
                        Text(
                            "SLET",
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold
                        )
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
                onSave = { newJson, newRpe, newReps, newIncrement ->
                    onSaveCustom(dayId, slot.id, newJson, newRpe, newReps, newIncrement)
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
        onSave: (BlockType, String, Int) -> Unit
    ) {
        var selectedBlockType by remember { mutableStateOf(current.blockType) }
        var progressionScheme by remember { mutableStateOf(current.progressionScheme) }
        var week by remember { mutableIntStateOf(current.weekInBlock) }
        val haptic = LocalHapticFeedback.current

        var showClampMessage by remember { mutableStateOf(false) }
        LaunchedEffect(selectedBlockType) {
            val clamped = week.coerceIn(1, selectedBlockType.maxWeeks)
            if (clamped != week) {
                week = clamped
                showClampMessage = true
            }
        }

        ModalBottomSheet(
            onDismissRequest = onDismiss,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Text(
                    "Edit Training Block",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Macro Cycle Week ${current.currentWeek} · Block Week ${current.weekInBlock}/${current.blockType.maxWeeks}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )

                Spacer(modifier = Modifier.height(24.dp))

                SectionCard {
                    Text(
                        "BLOCK TYPE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    LazyRow(
                        modifier = Modifier.horizontalFadeEdges(MaterialTheme.colorScheme.surfaceVariant),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(BlockType.entries) { type ->
                            FilterChip(
                                selected = selectedBlockType == type,
                                onClick = {
                                    selectedBlockType = type
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                },
                                label = {
                                    Text(
                                        type.displayName,
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // ── WEEK IN BLOCK (STEPPER) ──
                StepperCard(
                    label = "WEEK IN BLOCK",
                    value = week.toString(),
                    onDecrease = {
                        week = (week - 1).coerceAtLeast(1)
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                    onIncrease = {
                        week = (week + 1).coerceIn(1, selectedBlockType.maxWeeks)
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    decreaseEnabled = week > 1,
                    increaseEnabled = week < selectedBlockType.maxWeeks
                )

                AnimatedVisibility(
                    visible = showClampMessage,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Text(
                        "Week adjusted to ${selectedBlockType.maxWeeks} (max for ${selectedBlockType.displayName})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                    )
                }
                LaunchedEffect(showClampMessage) {
                    if (showClampMessage) {
                        delay(3000)
                        showClampMessage = false
                    }
                }


                Spacer(modifier = Modifier.height(16.dp))

                // ── PROGRESSION SCHEME (CHIPS) ──
                SectionCard {
                    Text(
                        "PROGRESSION MODEL",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "RPE-based progression is active. Scheme selection coming soon.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    val schemes = listOf("RPE-based")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(schemes) { scheme ->
                            FilterChip(
                                selected = progressionScheme == scheme,
                                onClick = {
                                    progressionScheme = scheme
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                },
                                label = { Text(scheme, fontWeight = FontWeight.Medium) },
                                enabled = scheme == "RPE-based",  // ✅ Kun RPE-based er aktiv
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary,
                                    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(
                                        alpha = 0.5f
                                    ),
                                    disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                        alpha = 0.5f
                                    )
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // ── LIVE PREVIEW ──
                val previewConfig = selectedBlockType.weekConfig(week)
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "WEEK $week PREVIEW",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        // Target RPE
                        PreviewRow(
                            label = "Target RPE",
                            value = "%.1f".format(Locale.US, previewConfig.baseRpe),
                            isPrimary = true
                        )

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 8.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                        )

                        // Volume Multiplier
                        PreviewRow(
                            label = "Volume",
                            value = "${(previewConfig.volumeMultiplier * 100).toInt()}%",
                            isPrimary = false
                        )

                        if (previewConfig.backoffSets > 0) {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 8.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                            )

                            // Backoff Strategy
                            PreviewRow(
                                label = "Backoffs",
                                value = "${previewConfig.backoffSets} × -${((1 - previewConfig.backoffPercent) * 100).roundToInt()}%",
                                isPrimary = false
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // ── ACTION BUTTONS ──
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("CANCEL", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSave(selectedBlockType, progressionScheme, week)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("APPLY BLOCK", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }


    @Composable
    private fun SectionCard(content: @Composable () -> Unit) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                content()
            }
        }
    }

@Composable
private fun StepperCard(
    label: String,
    value: String,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    modifier: Modifier = Modifier,
    decreaseEnabled: Boolean = true,
    increaseEnabled: Boolean = true
) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(12.dp),
            modifier = modifier
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    value,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StepperButton(Icons.Default.Remove, onDecrease, enabled = decreaseEnabled)
                    StepperButton(Icons.Default.Add, onIncrease, enabled = increaseEnabled)
                }
            }
        }
    }

// Efter:
@Composable
private fun StepperButton(icon: ImageVector, onClick: () -> Unit, enabled: Boolean = true) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.size(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                icon,
                null,
                tint = if (enabled) MaterialTheme.colorScheme.onSecondaryContainer
                else MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.38f),
                modifier = Modifier.size(24.dp)
            )
        }
    }
}


    @Composable
    private fun PreviewRow(
        label: String,
        value: String,
        isPrimary: Boolean
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isPrimary) FontWeight.Bold else FontWeight.Normal,
                color = if (isPrimary) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )

            Surface(
                color = if (isPrimary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(6.dp)
            ) {
                Text(
                    value,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (isPrimary) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }

