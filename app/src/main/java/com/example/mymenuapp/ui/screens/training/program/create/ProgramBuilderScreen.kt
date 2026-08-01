package com.example.mymenuapp.ui.screens.training.program.create

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.nav.Screen
import com.example.mymenuapp.ui.components.CompactIndustrialTopBar
import com.example.mymenuapp.ui.components.CustomNumpad
import com.example.mymenuapp.ui.components.IndustrialSectionCard
import com.example.mymenuapp.ui.components.IndustrialStepperCard
import com.example.mymenuapp.ui.components.IronLogFilterChip
import com.example.mymenuapp.ui.components.IronLogGroupHeader
import com.example.mymenuapp.ui.components.IronLogRow
import com.example.mymenuapp.ui.components.IronLogSecondaryButton
import com.example.mymenuapp.ui.components.IronLogTextField
import com.example.mymenuapp.ui.components.NumpadConfig
import com.example.mymenuapp.ui.components.RowEmphasis
import com.example.mymenuapp.ui.components.RowProgressionTag
import com.example.mymenuapp.ui.components.RowSubtitle
import com.example.mymenuapp.ui.components.RowTitle
import com.example.mymenuapp.ui.components.RowTrailingIconButton
import com.example.mymenuapp.ui.screens.training.log.ExerciseNotesSheet
import com.example.mymenuapp.ui.screens.training.log.ProgramPeriodization
import com.example.mymenuapp.ui.theme.CellHeight
import com.example.mymenuapp.ui.theme.DataFontFamily
import com.example.mymenuapp.ui.theme.HighlightAlpha
import com.example.mymenuapp.ui.theme.RowPaddingCompact
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SheetFooterPadding
import com.example.mymenuapp.ui.theme.SheetPadding
import com.example.mymenuapp.ui.theme.SignalOrange
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import java.util.Locale
import kotlin.math.roundToInt

enum class SlotField { WEIGHT, SETS, REPS, RPE }

internal fun Modifier.scrollAwareFadeEdges(
    color: Color,
    canScrollLeft: Boolean,
    canScrollRight: Boolean,
    fadeFraction: Float = 0.08f
): Modifier = drawWithContent {
    drawContent()
    val w = size.width.toFloat() // K3
    val fadePx = w * fadeFraction
    if (fadePx > 0f && canScrollLeft) {
        drawRect(
            brush = Brush.horizontalGradient(
                0f to color, 1f to Color.Transparent,
                startX = 0f, endX = fadePx
            )
        )
    }
    if (fadePx > 0f && canScrollRight) {
        drawRect(
            brush = Brush.horizontalGradient(
                0f to Color.Transparent, 1f to color,
                startX = w - fadePx, endX = w
            )
        )
    }
}

internal fun Modifier.horizontalFadeEdges(
    color: Color,
    fadeFraction: Float = 0.08f
): Modifier = scrollAwareFadeEdges(
    color = color,
    canScrollLeft = true,
    canScrollRight = true,
    fadeFraction = fadeFraction
)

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
    onNavigateToLog: () -> Unit = {},
    viewModel: ProgramBuilderViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val focusManager = LocalFocusManager.current
    val deleteConfirmDayId by viewModel.deleteConfirmDayId.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }


    val reorderableState = rememberReorderableLazyListState(listState) { from, to ->
        val fromKeyStr = from.key as? String
        val toKeyStr = to.key as? String
        if (fromKeyStr != null && toKeyStr != null && fromKeyStr.startsWith("header_") && toKeyStr.startsWith(
                "header_"
            )
        ) {
            val fromDayId = fromKeyStr.removePrefix("header_").toLongOrNull()
                ?: return@rememberReorderableLazyListState
            val toDayId = toKeyStr.removePrefix("header_").toLongOrNull()
                ?: return@rememberReorderableLazyListState
            viewModel.reorderDayByKey(fromDayId, toDayId)
        } else {
            val fromId = from.key as? Long ?: return@rememberReorderableLazyListState
            val toId = to.key as? Long ?: return@rememberReorderableLazyListState
            viewModel.reorderExerciseByKey(fromId, toId)
        }
    }

            val haptic = LocalHapticFeedback.current
            val canUndo by viewModel.canUndo.collectAsStateWithLifecycle()
            BackHandler(enabled = uiState.isDirty) { viewModel.requestDiscard() }
            LaunchedEffect(Unit) {
                viewModel.invalidInputEvent.collect {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.saveSuccess.collect { savedId ->
            val result = snackbarHostState.showSnackbar(
                message = "Program saved successfully",
                actionLabel = "GO TO LOG",
                duration = SnackbarDuration.Short
            )
            when (result) {
                SnackbarResult.ActionPerformed -> {
                    onNavigateToLog()
                }

                SnackbarResult.Dismissed -> {
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvent.collect { event ->
            val result = snackbarHostState.showSnackbar(
                message = event.message,
                actionLabel = if (event.withUndo) "UNDO" else null,
                duration = if (event.withUndo) SnackbarDuration.Long else SnackbarDuration.Short
            )
            if (event.withUndo && result == SnackbarResult.ActionPerformed) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                viewModel.undo()
            }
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
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    viewModel.confirmDiscard()
                    onBack()
                }) {
                    Text("DISCARD", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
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
            val modeLabel = when {
                uiState.isEditMode && uiState.originalIsActive -> "Editing Active Program"
                uiState.isEditMode -> "Editing"
                else -> "New program"
            }
            val topSubtitle = buildString {
                append(modeLabel)
                when {
                    uiState.isEditMode && uiState.isDirty -> append(" · Unsaved")
                    uiState.lastSavedText.isNotEmpty() -> append(" · ${uiState.lastSavedText}")
                }
            }
            CompactIndustrialTopBar(
                title = "PROGRAM BUILDER",
                subtitle = topSubtitle,
                onBack = { if (uiState.isDirty) viewModel.requestDiscard() else onBack() },
                actions = {
                    if (canUndo) {
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.undo()
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Undo,
                                contentDescription = "Undo",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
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
                    shape = MaterialTheme.shapes.large
                )
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                text = {
                    Text(
                        if (uiState.isSaving) "SAVING…" else "SAVE PROGRAM",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                },
                icon = {
                    if (uiState.isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                },
                onClick = {
                    // Deaktiveret hvis betingelsen ikke er opfyldt
                    if (!uiState.canSave || uiState.isSaving) return@ExtendedFloatingActionButton
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    viewModel.saveProgramFinal()
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.height(SecondaryActionHeight)
            )
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {

            val snackbarActive = snackbarHostState.currentSnackbarData != null
            val bottomPadding = when {
                uiState.activeInput != null -> 200.dp
                snackbarActive -> 140.dp
                else -> 80.dp
            }
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomPadding)
            ) {

                // 1. PROGRAM NAVN
                item(key = "program_name_input") {
                    val isNameError = uiState.programName.isBlank() && uiState.isDirty

                    if (uiState.isEditMode) {
                        IndustrialSectionCard(
                            title = null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = ScreenPadding, vertical = 4.dp)
                        ) {
                            BasicTextField(
                                value = uiState.programName,
                                onValueChange = viewModel::onProgramNameChange,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (isNameError) MaterialTheme.colorScheme.error
                                    else MaterialTheme.colorScheme.onBackground
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { if (!it.isFocused) viewModel.onNameEditEnd() }
                            )
                            if (isNameError) {
                                Text(text = "Program name required",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }
                    } else {
                        IndustrialSectionCard(
                            title = "Program Name *",
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = ScreenPadding, vertical = 4.dp)
                        ) {
                            IronLogTextField(
                                value = uiState.programName,
                                onValueChange = viewModel::onProgramNameChange,
                                placeholder = { Text("e.g. Push Pull Legs 4-Day") },
                                textStyle = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { if (!it.isFocused) viewModel.onNameEditEnd() },
                                isError = isNameError
                            )
                            if (isNameError) {
                                Text(
                                    text = "Program name required",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                                )
                            }
                        }
                    }
                }
                // 2. COMMAND CENTER (Konsolideret til én Surface)
                // Efter: ProgramBuilderScreen.kt — ét kort, to rækker (period + auto-sync)
                // 2. PROGRAM CONFIG — periodization + auto-sync flettet til ét kort.
                // Hierarki-kompression: én "program-adfærd"-sektion i stedet for to
                // kort der konkurrerer med indholdet. Ingen ny overflade, ingen ny
                // state. Row 1 = period (klikbar → edit-sheet); Row 2 = auto-sync
                // (Switch + kompakt label). Divider adskiller de to funktioner.
                item(key = "program_config") {
                    val weekConfig = uiState.blockType.weekConfig(uiState.weekInBlock)
                    val blockShortCode = when (uiState.blockType) {
                        BlockType.ACCUMULATION -> "ACC"
                        BlockType.INTENSIFICATION -> "INT"
                        BlockType.PEAK -> "PEAK"
                        BlockType.DELOAD -> "DELOAD"
                    }
                    IndustrialSectionCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = ScreenPadding, vertical = 4.dp)
                    ) {
                        // Row 1 — periodization. heightIn = 48dp tap-target (gratis
                        // P1-fix: den gamle Row var ~24dp høj = motorik-fejl).
                        // onHeaderClick på cardet fjernet (K5): den var no-op fordi
                        // title == null i IndustrialSectionCard; klikbarheden sad
                        // allerede på den indre Row.
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = SecondaryActionHeight)
                                .clickable { viewModel.onPeriodizationEditClick() },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Sync,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "$blockShortCode · Wk ${uiState.weekInBlock}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Default.TrackChanges,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "RPE ${weekConfig.baseRpe} · Vol ${(weekConfig.volumeMultiplier * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit block",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        // Efter: samme sted
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        // Row 2 — auto-sync as STATUS (Vej A). The card face now renders the
                        // current state as a pill and the whole row taps into a settings
                        // sheet — the SAME tap-model as Row 1 (read status → tap → sheet),
                        // which dissolves the "one card, two tap-models" Gestalt tension
                        // (#3). The Switch (the control) moves into the sheet; the prose
                        // explanation moves with it as Inter bodyMedium (#4: a sentence is
                        // prose, never mono labelSmall). Leading Sync icon mirrors Row 1 so
                        // the two rows' left edges align. No height change — heightIn(48dp)
                        // already dominated the old two-line row.
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = SecondaryActionHeight)
                                .clickable { viewModel.onAutoSyncEditClick() },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Sync,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Auto-update weights",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            AutoSyncStatusPill(on = uiState.autoSyncTargets)
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit auto-update",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                    }
                }


                uiState.days.forEachIndexed { index, day ->

                    if (index > 0) {
                        item(key = "day_spacer_${day.id}") {
                            Spacer(modifier = Modifier.height(2.dp))
                        }
                    }

                    stickyHeader(key = "header_${day.id}") {
                        ReorderableItem(reorderableState, key = "header_${day.id}") { isDragging ->
                            val haptic = LocalHapticFeedback.current
                            LaunchedEffect(isDragging) {
                                if (isDragging) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                            }
                            val elevation by animateDpAsState(
                                if (isDragging) 4.dp else 0.dp,
                                label = "day_drag_elev"
                            )
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shadowElevation = elevation,
                                color = if (isDragging) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent
                            ) {
                                DayHeader(
                                    day = day,
                                    isExpanded = uiState.expandedDayId == day.id,
                                    dragHandleModifier = Modifier.longPressDraggableHandle(),
                                    onToggle = { viewModel.toggleDayExpanded(day.id) },
                                    onNameChange = { viewModel.updateDayName(day.id, it) },
                                    onAddExercise = {
                                        navController.currentBackStackEntry?.savedStateHandle?.set(
                                            "adding_to_day_id",
                                            day.id
                                        )
                                        navController.navigate(
                                            Screen.ExerciseLibrary(
                                                isSelectionMode = true
                                            )
                                        )
                                    },
                                    onRemoveDay = { viewModel.requestDeleteDay(day.id) }
                                )
                            }
                        }
                    }
                    if (uiState.expandedDayId == day.id) {
                        stickyHeader(key = "table_header_${day.id}") {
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
// Efter:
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
                            val onSaveNotes = remember(day.id, slot.id) {
                                { notes: String? -> viewModel.applyNotes(day.id, slot.id, notes) }
                            }

                            val isFocused by remember(slot.id) {
                                derivedStateOf { uiState.activeInput?.slotId == slot.id }
                            }
                            val focusField by remember(slot.id) {
                                derivedStateOf { uiState.activeInput?.takeIf { it.slotId == slot.id }?.field }
                            }
                            ReorderableItem(reorderableState, key = slot.id) { isDragging ->
                                val haptic = LocalHapticFeedback.current
                                LaunchedEffect(isDragging) {
                                    if (isDragging) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                }
                                val elevation by animateDpAsState(
                                    if (isDragging) 4.dp else 0.dp,
                                    label = "drag_elev"
                                )

                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shadowElevation = elevation,
                                    color = if (isDragging) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface // K23: Tier-1 surface baggrund (harmoniseret med Log)
                                ) {
                                    ExerciseGridRow(
                                        slot = slot,
                                        dayId = day.id,
                                        jsonParser = viewModel.jsonParser,
                                        dragHandleModifier = Modifier.longPressDraggableHandle(),
                                        isFocused = isFocused,
                                        focusField = focusField,
                                        onCellTap = onCellTap,
                                        onSwipeStep = onSwipeStep,
                                        onUpdatePreset = onUpdatePreset,
                                        onRemove = onRemove,
                                        onSaveCustom = onSaveCustom,
                                        onSaveNotes = onSaveNotes,
                                        onFetchHistoryNotes = { exId: Long -> viewModel.getPreviousNotesForExercise(exId) }
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "add_day_btn") {
                    IronLogSecondaryButton(
                        text = "Add Training Day",
                        icon = Icons.Default.Add,
                        onClick = { viewModel.addDay() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = ScreenPadding, vertical = 24.dp)
                    )
                }
                item(key = "validation_feedback") {
                    if (uiState.days.isEmpty() && uiState.isDirty) {
                        Text(
                            text = "Add at least one training day",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(horizontal = ScreenPadding, vertical = 4.dp)
                        )
                    }
                }
            }

            // Efter: samme sted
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
            if (uiState.showAutoSyncSheet) {
                AutoSyncSettingsSheet(
                    enabled = uiState.autoSyncTargets,
                    onToggle = viewModel::onToggleAutoSync,
                    onDismiss = viewModel::onAutoSyncDismiss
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
    index++ // program_name_input
    index++ // program_config (periodization + auto-sync flettet til ét item)
    days.forEachIndexed { i, day ->
        if (i > 0) index++ // Medregner day_spacer_${day.id} item
        if (day.id == targetDayId) return index
        index++ // header_${day.id}
        if (expandedDayId == day.id) {
            index++ // table_header_${day.id}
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
    onRemoveDay: () -> Unit,
    dragHandleModifier: Modifier? = null
) {
    var showDayMenu by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameText by remember(day.name) { mutableStateOf(day.name) }

    IronLogGroupHeader(
        expanded = isExpanded,
        onClick = onToggle,
        horizontalPadding = ScreenPadding,
        dragHandleModifier = dragHandleModifier,   // tilføj på IronLogGroupHeader-kaldet
        content = {
            Column {
                RowTitle(text = day.name)
                val count = day.exercises.size
                RowSubtitle(text = "$count ${if (count == 1) "Exercise" else "Exercises"}")
            }
        },
        trailing = {
            IconButton(
                onClick = onAddExercise,
                modifier = Modifier.size(24.dp),
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add exercise",
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(4.dp))
            Box {
                RowTrailingIconButton(
                    onClick = { showDayMenu = true },
                    icon = Icons.Default.MoreVert,
                    contentDescription = "More options"
                )
                DropdownMenu(expanded = showDayMenu, onDismissRequest = { showDayMenu = false }) {
                    DropdownMenuItem(
                        text = { Text("Rename Day") },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Edit,
                                null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            showDayMenu = false
                            renameText = day.name
                            showRenameDialog = true
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete Day", color = MaterialTheme.colorScheme.error) },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Delete,
                                null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            showDayMenu = false
                            onRemoveDay()
                        }
                    )
                }
            }
        }
    )

    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Rename Day", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = { Text("Day Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (renameText.isNotBlank()) {
                            onNameChange(renameText.trim())
                        }
                        showRenameDialog = false
                    }
                ) {
                    Text("SAVE", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text("CANCEL")
                }
            }
        )
    }
}

private val SetsColWidth = 30.dp
private val RepsColWidth = 30.dp
private val KgColWidth = 50.dp
private val RpeColWidth = 34.dp
private val TrailingMenuWidth = 38.dp

@Composable
fun TableHeader() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(32.dp)
            .padding(start = ScreenPadding, end = RowPaddingCompact),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "Exercise",
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            "Sets",
            modifier = Modifier.width(SetsColWidth),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelSmall
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            "Reps",
            modifier = Modifier.width(RepsColWidth),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelSmall
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            "Kg",
            modifier = Modifier.width(KgColWidth),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelSmall
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            "RPE",
            modifier = Modifier.width(RpeColWidth),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelSmall
        )
        Spacer(modifier = Modifier.width(TrailingMenuWidth))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseGridRow(
    slot: ExerciseSlotDraft,
    dayId: Long,
    jsonParser: Json,
    dragHandleModifier: Modifier? = null,
    isFocused: Boolean,
    focusField: SlotField?,
    onCellTap: (SlotField) -> Unit,
    onSwipeStep: (SlotField, Int) -> Unit,
    onUpdatePreset: (ProgressionPreset) -> Unit,
    onRemove: () -> Unit,
    onSaveCustom: (dayId: Long, slotId: Long, json: String, rpe: String, reps: String, increment: Float) -> Unit,
    onSaveNotes: (String?) -> Unit,
    onFetchHistoryNotes: suspend (Long) -> List<Pair<String, String>> = { emptyList() }
) {

    var showRowMenu by remember { mutableStateOf(false) }
    var showStrategySheet by remember { mutableStateOf(false) }
    var showCustomConfig by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showNotesDialog by remember { mutableStateOf(false) }
    var notesText by remember { mutableStateOf("") }
    val haptic = LocalHapticFeedback.current

    val preset = slot.progressionPreset
    val progressionIcon = when (preset) {
        ProgressionPreset.BLOCK_DEFAULT -> Icons.Default.Link
        ProgressionPreset.HIT_STANDARD  -> Icons.Default.FlashOn
        ProgressionPreset.STRAIGHT_SETS -> Icons.Default.Remove
        ProgressionPreset.NONE          -> Icons.Default.Edit
        ProgressionPreset.CUSTOM        -> Icons.Default.Settings
    }
    val progressionLabel = when (preset) {
        ProgressionPreset.BLOCK_DEFAULT -> "Block Sync"
        ProgressionPreset.HIT_STANDARD  -> "HIT Standard"
        ProgressionPreset.STRAIGHT_SETS -> "Straight Sets"
        ProgressionPreset.NONE          -> "Manual"
        ProgressionPreset.CUSTOM        -> "Custom"
    }
    IronLogRow(
        emphasis = if (isFocused) RowEmphasis.Focused else RowEmphasis.Normal,
        startPadding = ScreenPadding,
        endPadding = RowPaddingCompact,
        onClick = null,
        onLongClick = null,
        dragHandleModifier = dragHandleModifier,
        trailing = {
            GridCell(
                value = slot.sets,
                isFocused = isFocused && focusField == SlotField.SETS,
                modifier = Modifier.width(SetsColWidth),
                onClick = { onCellTap(SlotField.SETS) },
                onSwipeStep = { delta -> onSwipeStep(SlotField.SETS, delta) })
            Spacer(Modifier.width(4.dp))
            GridCell(
                value = slot.reps,
                isFocused = isFocused && focusField == SlotField.REPS,
                modifier = Modifier.width(RepsColWidth),
                onClick = { onCellTap(SlotField.REPS) },
                onSwipeStep = { delta -> onSwipeStep(SlotField.REPS, delta) })
            Spacer(Modifier.width(4.dp))

            GridCell(
                value = slot.weight.ifEmpty { "Auto" },
                isFocused = isFocused && focusField == SlotField.WEIGHT,
                modifier = Modifier.width(KgColWidth),
                onClick = { onCellTap(SlotField.WEIGHT) },
                placeholderStyle = slot.weight.isEmpty(),
                onSwipeStep = { delta -> onSwipeStep(SlotField.WEIGHT, delta) })
            Spacer(Modifier.width(4.dp))
            GridCell(
                value = slot.rpe,
                isFocused = isFocused && focusField == SlotField.RPE,
                modifier = Modifier.width(RpeColWidth),
                onClick = { onCellTap(SlotField.RPE) },
                onSwipeStep = { delta -> onSwipeStep(SlotField.RPE, delta) })

            Box(Modifier.width(TrailingMenuWidth), contentAlignment = Alignment.Center) {
                if (!slot.notes.isNullOrBlank()) {
                    Icon(
                        imageVector = Icons.Default.EditNote,
                        contentDescription = "Has notes",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(2.dp))
                }
                RowTrailingIconButton(
                    onClick = { showRowMenu = true },
                    icon = Icons.Default.MoreVert,
                    contentDescription = "More options"
                )

                DropdownMenu(expanded = showRowMenu, onDismissRequest = { showRowMenu = false }) {
                    DropdownMenuItem(
                        text = { Text("Progression Strategy…") },
                        leadingIcon = {
                            Icon(Icons.Default.Tune, null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp))
                        },
                        onClick = { showRowMenu = false; showStrategySheet = true }
                    )
                    DropdownMenuItem(
                        text = { Text(if (slot.notes.isNullOrBlank()) "Add Notes" else "Edit Notes") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.EditNote,
                                contentDescription = null,
                                tint = if (slot.notes.isNullOrBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = { showRowMenu = false; notesText = slot.notes.orEmpty(); showNotesDialog = true }
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("Delete Exercise", color = MaterialTheme.colorScheme.error) },
                        leadingIcon = {
                            Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        },
                        onClick = { showRowMenu = false; showDeleteConfirm = true }
                    )
                }
            }
        }
    ) {
        val subText = slot.brand?.takeIf { it.isNotBlank() }
            ?: slot.equipment?.takeIf { it.isNotBlank() }?.lowercase()?.replaceFirstChar { it.uppercase() }

        Column(
            modifier = Modifier.padding(end = 8.dp)
        ) {
            RowTitle(
                text = slot.exerciseName,
                maxLines = 1
            )
            subText?.let { text ->
                RowSubtitle(text = text)
            }
            RowProgressionTag(icon = progressionIcon, label = progressionLabel)
        }

    }


    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Exercise", fontWeight = FontWeight.Bold) },
            text = { Text("${slot.exerciseName} will be deleted. Continue?") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onRemove()
                }) {
                    Text(
                        "DELETE",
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
    if (showNotesDialog) {
        ExerciseNotesSheet(
            exerciseName = slot.exerciseName,
            initialNotes = slot.notes.orEmpty(),
            exerciseId = slot.exerciseId,
            onDismiss = { showNotesDialog = false },
            onSaveNotes = { newNotes ->
                onSaveNotes(newNotes)
                showNotesDialog = false
            },
            onFetchHistoryNotes = onFetchHistoryNotes
        )
    }

    if (showStrategySheet) {
        ProgressionStrategySheet(
            currentPreset = slot.progressionPreset,
            exerciseName = slot.exerciseName,
            onSelectPreset = { selected -> onUpdatePreset(selected); showStrategySheet = false },
            onOpenCustom = { showStrategySheet = false; showCustomConfig = true },
            onDismiss = { showStrategySheet = false }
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

// Efter: app/.../program/create/ProgramBuilderScreen.kt
// Efter: ProgramBuilderScreen.kt
// TABLE-CLEANUP: reverted to the known-clean 18:04 cell. The always-on resting hairline
// (CELL-SIGNIFIER) collided with IronLogRow's 0.5dp row divider into a "ruled-paper" double
// line on most rows and read as a glitch where it didn't — noise, not signal, in a dense
// table. The focus underline ALONE is the affordance (plus table context + numpad-on-tap).
// The textAlign param (KG-ALIGN) is removed too: right-aligning only the data while the
// header "Kg" stayed centered made the column look broken on a 50dp width. All four columns
// go back to uniform center, matching their headers. Param removed (not defaulted) because
// no call-site passes it after change 2 → no dead param (K5).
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
            .height(CellHeight)
            .background(
                if (isFocused) MaterialTheme.colorScheme.primary.copy(alpha = HighlightAlpha)
                else Color.Transparent,
                MaterialTheme.shapes.small
            )
            .clickable { onClick() }
            .pointerInput(Unit) {
                if (updatedOnSwipeStep == null) return@pointerInput
                detectDragGesturesAfterLongPress(
                    onDragStart = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        totalDrag = 0f
                        lastStep = 0
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        totalDrag += dragAmount.y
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
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = DataFontFamily,
                fontWeight = if (isFocused) FontWeight.Bold else FontWeight.Normal,
                color = if (placeholderStyle) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                else MaterialTheme.colorScheme.onSurface
            )
        )
        if (isFocused) {
            Box(
                Modifier
                    // K-CENTER: anchor centered under the now center-aligned digits.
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
private fun ProgressionStrategySheet(
    currentPreset: ProgressionPreset,
    exerciseName: String,
    onSelectPreset: (ProgressionPreset) -> Unit,
    onOpenCustom: () -> Unit,
    onDismiss: () -> Unit
) {
    // #6 (SSOT v7.8): leaving CUSTOM silently discards the lifter's own RPE / reps /
    // backoffs. Guard that overwrite with a confirm so it is never tacit. Switching among
    // non-custom presets, or opening the Custom editor, never discards custom data and so
    // needs no guard.
    var pendingOverwrite by remember { mutableStateOf<ProgressionPreset?>(null) }
    val selectOrConfirm: (ProgressionPreset) -> Unit = { target ->
        if (currentPreset == ProgressionPreset.CUSTOM && target != ProgressionPreset.CUSTOM) {
            pendingOverwrite = target
        } else {
            onSelectPreset(target)
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ScreenPadding)
                .padding(bottom = 24.dp)
                .navigationBarsPadding()
        ) {
            Text(
                "Progression Strategy",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                exerciseName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp)
            )
            Text(
                text = "Controls how target RPE, backoffs, and automated weight adjustments are calculated for this exercise.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
            Spacer(Modifier.height(16.dp))
            // #8 (SSOT v7.8): Block Sync is a different CATEGORY (block-driven) than the
            // fixed schemes below, but the old flat radio-list made them look identical
            // (Gestalt similarity break). Two section labels split the list so the eye reads
            // two groups, not one. A full top-toggle was considered and rejected this round:
            // it needs "last fixed scheme" memory I cannot device-verify, and the wording
            // "manual" collides with the None (Manual) preset (K31). Labels are the
            // low-risk, rule-safe fix; a toggle can replace them later if product insists.
            Text(
                "FOLLOWS BLOCK",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 8.dp, bottom = 4.dp)
            )
            StrategyRow(
                icon = Icons.Default.Link,
                title = "Block Sync",
                description = "Follows block RPE & backoff. Rewrites when the block changes.",
                isSelected = currentPreset == ProgressionPreset.BLOCK_DEFAULT,
                onClick = { selectOrConfirm(ProgressionPreset.BLOCK_DEFAULT) }
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            Text(
                "FIXED SCHEME",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 8.dp, bottom = 4.dp)
            )
            StrategyRow(
                icon = Icons.Default.FlashOn,
                title = "HIT (RPE 9 + Backoffs)",
                description = "Hard top set at RPE 9, then 2 backoffs at −15%.",
                isSelected = currentPreset == ProgressionPreset.HIT_STANDARD,
                onClick = { selectOrConfirm(ProgressionPreset.HIT_STANDARD) }
            )
            StrategyRow(
                icon = Icons.Default.Remove,
                title = "Straight Sets",
                description = "Flat working sets at cell RPE, no backoffs.",
                isSelected = currentPreset == ProgressionPreset.STRAIGHT_SETS,
                onClick = { selectOrConfirm(ProgressionPreset.STRAIGHT_SETS) }
            )
            StrategyRow(
                icon = Icons.Default.Edit,
                title = "None (Manual)",
                description = "No auto-progression. You set every value; weights never auto-update.",
                isSelected = currentPreset == ProgressionPreset.NONE,
                onClick = { selectOrConfirm(ProgressionPreset.NONE) }
            )
            StrategyRow(
                icon = Icons.Default.Settings,
                title = "Custom…",
                description = "Your own RPE, reps & backoffs; independent of block changes.",
                isSelected = currentPreset == ProgressionPreset.CUSTOM,
                onClick = onOpenCustom
            )
            // #2′: the Delete row + its divider are REMOVED — Delete now lives in the row's
            // MoreVert DropdownMenu (K28 pattern), not in this selector surface.
            if (pendingOverwrite != null) {
                AlertDialog(
                    onDismissRequest = { pendingOverwrite = null },
                    title = { Text("Overwrite custom strategy?", fontWeight = FontWeight.Bold) },
                    text = { Text("Switching to this preset discards your custom RPE, reps and backoffs for this exercise.") },
                    confirmButton = {
                        TextButton(onClick = {
                            val t = pendingOverwrite
                            pendingOverwrite = null
                            if (t != null) onSelectPreset(t)
                        }) { Text("OVERWRITE", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold) }
                    },
                    dismissButton = {
                        TextButton(onClick = { pendingOverwrite = null }) { Text("CANCEL") }
                    }
                )
            }
        }
    }
}

@Composable
private fun StrategyRow(
    icon: ImageVector,
    title: String,
    description: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val bg = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
    val titleColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
    else MaterialTheme.colorScheme.onSurface
    val descColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
    else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .background(bg, MaterialTheme.shapes.medium)
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            null,
            // #1 (SSOT v7.8): on a selected row the leading icon moves to onPrimaryContainer
            // (darker) so it survives glare on the primaryContainer fill; unselected keeps
            // primary on transparent. Reinforces the selected state's icon channel (S10).
            // Title weight (Bold vs SemiBold) and description color (full onPrimaryContainer)
            // were already correct in this revision — only the icon was still raw primary.
            tint = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                color = titleColor
            )
            Text(
                description,
                style = MaterialTheme.typography.labelSmall,
                color = descColor,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
        Spacer(Modifier.width(8.dp))

        Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) {
            if (isSelected) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = "Current",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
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
        // Scrollable content — weight(1f, fill=false) + footer udenfor = sticky-footer pattern
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = SheetPadding, vertical = 16.dp)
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
            IndustrialSectionCard {
                Text(
                    "Block Type",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BlockType.entries.chunked(2).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { type ->
                                IronLogFilterChip(
                                    selected = selectedBlockType == type,
                                    onClick = {
                                        selectedBlockType = type
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    },
                                    modifier = Modifier.weight(1f),
                                    label = {
                                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                            Text(type.displayName, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            IndustrialStepperCard(
                label = "Week in Block",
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
                    color = SignalOrange,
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
            // PROGRESSION MODEL — info only (scheme chips removed, U6)
            IndustrialSectionCard {
                Text(
                    "PROGRESSION MODEL",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "RPE-based progression drives every preset. Per-exercise overrides live in each row's menu.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
            // LIVE PREVIEW
            val previewConfig = selectedBlockType.weekConfig(week)
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "WEEK $week PREVIEW",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    PreviewRow(
                        label = "Target RPE",
                        value = "%.1f".format(Locale.US, previewConfig.baseRpe),
                        isPrimary = true
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                    )
                    PreviewRow(
                        label = "Volume",
                        value = "${(previewConfig.volumeMultiplier * 100).roundToInt()}%",
                        isPrimary = false
                    )
                    Text(
                        text = "100% = standard block volume",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                    )
                    if (previewConfig.backoffSets > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 8.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                        )
                        PreviewRow(
                            label = "Backoffs",
                            value = "${previewConfig.backoffSets} × -${((1 - previewConfig.backoffPercent) * 100).roundToInt()}%",
                            isPrimary = false
                        )
                    }
                }
            }
        }
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(SheetFooterPadding),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(SecondaryActionHeight),
                    shape = MaterialTheme.shapes.large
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
                        .height(SecondaryActionHeight),
                    shape = MaterialTheme.shapes.large
                ) {
                    Text("APPLY BLOCK", fontWeight = FontWeight.Bold)
                }
            }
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
            color = MaterialTheme.colorScheme.surfaceVariant, // Tonal baggrund for read-only preview
            shape = RoundedCornerShape(6.dp)
        ) {
            Text(
                value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = DataFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}

// Efter: tilføj i bunden af ProgramBuilderScreen.kt
// Vej A status pill. ON mirrors the ProgramRow ACTIVE badge (primaryContainer /
// onPrimaryContainer) — primary is NOT a signal colour (K12), so this carries
// "active/enabled" without stealing green from progress/PR semantics. OFF is the
// receded surfaceVariant tier. Both states stay visible (no invisible state).
// "ON"/"OFF" is a status CODE (like "ACTIVE"/"INT"), so labelSmall mono here is
// the correct badge convention — NOT the #4 prose violation, which was a full
// explanatory sentence set in mono on the face.
@Composable
private fun AutoSyncStatusPill(on: Boolean) {
    val bg = if (on) MaterialTheme.colorScheme.primaryContainer
    else MaterialTheme.colorScheme.surfaceVariant
    val fg = if (on) MaterialTheme.colorScheme.onPrimaryContainer
    else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(color = bg, shape = RoundedCornerShape(50)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(fg, RoundedCornerShape(50))
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (on) "ON" else "OFF",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = fg
            )
        }
    }
}

// Vej A settings sheet. Header-X follows the app's N2 sheet idiom
// (MuscleTargetEditorSheet / ExerciseNotesSheet). The prose explanation is Inter
// bodyMedium — the correct home for the sentence that previously sat on the card
// face in mono (#4). bodySmall is deliberately NOT used: this theme leaves it on
// M3-default Roboto, not Inter (see K13 note already in this file).
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AutoSyncSettingsSheet(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SheetPadding, vertical = 16.dp)
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Auto-Update Weights",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "When on, finishing a workout writes each exercise's progressed weight back into this program's plan, so the next session starts where the last one left off. When off, the plan keeps the weights you set in the table.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(24.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = SecondaryActionHeight),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Update weights after each workout",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )
                Switch(checked = enabled, onCheckedChange = onToggle)
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}