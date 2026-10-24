package com.example.mymenuapp.ui.screens.training.program.create

import com.example.mymenuapp.ui.components.LocalBottomBarPadding
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Save
import com.composables.icons.lucide.Trash2
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.volume.CyclePlan
import com.example.mymenuapp.domain.volume.stripCode
import com.example.mymenuapp.nav.Screen
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import com.example.mymenuapp.ui.components.CompactIndustrialTopBar
import com.example.mymenuapp.ui.components.CustomNumpad
import com.example.mymenuapp.ui.components.NumpadHeight
import com.example.mymenuapp.ui.components.NumpadEchoHeight
import com.example.mymenuapp.ui.components.IndustrialSectionCard
import com.example.mymenuapp.ui.components.IronLogExtendedFab
import com.example.mymenuapp.ui.components.IronLogSettingRow
import com.example.mymenuapp.ui.components.NumpadConfig
import com.example.mymenuapp.ui.components.formatWeight
import com.example.mymenuapp.ui.components.rememberCollapsingFabExpandedState
import com.example.mymenuapp.ui.screens.training.log.ProgramPeriodization
import com.example.mymenuapp.ui.screens.training.volume.VolumeCockpitScreen
import com.example.mymenuapp.ui.theme.PlaceholderAlpha
import com.example.mymenuapp.ui.theme.DataFontFamily
import com.example.mymenuapp.ui.theme.SelectionBlueOnTint
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SignalRole
import com.example.mymenuapp.ui.theme.signalPalette
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import java.util.Locale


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

    if (uiState.showVolumeCockpit) {
        val closeCockpit = {
            viewModel.flushPendingSave()
            viewModel.closeVolumeCockpit()
        }
        BackHandler(onBack = closeCockpit)
        VolumeCockpitScreen(
            onBack = closeCockpit,
            host = viewModel,
            editorHost = viewModel
        )
        return
    }

    val deleteConfirmDayId by viewModel.deleteConfirmDayId.collectAsState()
    val canUndo by viewModel.canUndo.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val haptic = LocalHapticFeedback.current

    // Land an edit made inside the debounce window before the screen goes away.
    BackHandler(enabled = uiState.isDirty) {
        viewModel.flushPendingSave()
        onBack()
    }

    LaunchedEffect(Unit) {
        viewModel.invalidInputEvent.collect {
            haptic.perform(TouchRole.REJECT)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.saveSuccess.collect {
            haptic.perform(TouchRole.COMMIT)
            snackbarHostState.showSnackbar(
                message = "Program saved",
                duration = SnackbarDuration.Short
            )
        }
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvent.collect { event ->
            val result = snackbarHostState.showSnackbar(
                message = event.message,
                actionLabel = when {
                    event.retry != null -> "Retry"
                    event.withUndo -> "Undo"
                    else -> null
                },
                duration = if (event.withUndo || event.retry != null) SnackbarDuration.Long
                else SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                haptic.perform(TouchRole.COMMIT)
                when {
                    event.retry == RetryAction.SAVE -> viewModel.saveProgramFinal()
                    event.retry == RetryAction.REVERT -> viewModel.undoLastSave()
                    event.withUndo -> viewModel.undo()
                }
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

    ProgramBuilderContent(
        uiState = uiState,
        canUndo = canUndo,
        deleteConfirmDayId = deleteConfirmDayId,
        jsonParser = viewModel.jsonParser,
        snackbarHostState = snackbarHostState,
        actions = ProgramBuilderActions(
            onBack = { viewModel.flushPendingSave(); onBack() },
            onUndo = viewModel::undo,
            onSaveProgramFinal = viewModel::saveProgramFinal,
            onProgramNameChange = viewModel::onProgramNameChange,
            onNameEditEnd = viewModel::onNameEditEnd,
            onPeriodizationEditClick = viewModel::onPeriodizationEditClick,
            onOpenVolumeCockpit = viewModel::openVolumeCockpit,
            onToggleDayExpanded = viewModel::toggleDayExpanded,
            onUpdateDayName = viewModel::updateDayName,
            onToggleRestDay = viewModel::toggleRestDay,
            onAddExercise = { dayId ->
                navController.currentBackStackEntry?.savedStateHandle?.set("adding_to_day_id", dayId)
                navController.navigate(Screen.ExerciseLibrary(isSelectionMode = true))
            },
            onRequestDeleteDay = viewModel::requestDeleteDay,
            onConfirmDeleteDay = viewModel::confirmDeleteDay,
            onCancelDeleteDay = viewModel::cancelDeleteDay,
            onReorderDay = viewModel::reorderDayByKey,
            onReorderExercise = viewModel::reorderExerciseByKey,
            onCellTapped = viewModel::onCellTapped,
            onSwipeStep = viewModel::onSwipeStep,
            onApplyPreset = viewModel::applyPreset,
            onSetDoubleProgressionRange = viewModel::setDoubleProgressionRange,
            onRemoveExercise = viewModel::removeExerciseFromDay,
            onApplyCustomStrategy = viewModel::applyCustomStrategy,
            onApplyNotes = viewModel::applyNotes,
            onFetchHistoryNotes = viewModel::getPreviousNotesForExercise,
            onAddDay = viewModel::addDay,
            onPeriodizationDismiss = viewModel::onPeriodizationDismiss,
            onUpdatePeriodization = viewModel::updatePeriodization,
            onAdvancePeriodization = viewModel::advancePeriodization,
            onNumpadInput = viewModel::onNumpadInput,
            onNumpadBackspace = viewModel::onNumpadBackspace,
            onNumpadContextAdd = viewModel::onNumpadContextAdd,
            onNumpadContextSub = viewModel::onNumpadContextSub,
            onNumpadNext = viewModel::onNumpadNext,
            onNumpadDone = viewModel::onNumpadDone
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ProgramBuilderContent(
    uiState: ProgramBuilderUiState,
    canUndo: Boolean,
    deleteConfirmDayId: Long?,
    jsonParser: Json,
    snackbarHostState: SnackbarHostState,
    actions: ProgramBuilderActions,
    modifier: Modifier = Modifier
) {
    val volumeWeek = remember(uiState.blockType, uiState.weekInBlock) {
        CyclePlan.cycle[CyclePlan.currentWeekIndex(uiState.blockType, uiState.weekInBlock) ?: 0]
    }

    val volumeSummary =
        remember(
            uiState.days,
            uiState.muscleGroupTargetBaselines,
            uiState.hiddenMuscleGroups,
            uiState.restDaysPerRotation,
            volumeWeek
        ) {
            buildVolumeSummary(
                uiState.days,
                uiState.muscleGroupTargetBaselines,
                uiState.hiddenMuscleGroups,
                uiState.restDaysPerRotation,
                volumeWeek
            )
        }

    val listState = rememberLazyListState()
    val fabExpanded by rememberCollapsingFabExpandedState(listState)

    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) {
            actions.onPeriodizationDismiss()
        }
    }
    val focusManager = LocalFocusManager.current
    var showActiveSaveConfirm by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val reorderableState = rememberReorderableLazyListState(listState) { from, to ->
        val fromId = from.key as? Long ?: return@rememberReorderableLazyListState
        val toId = to.key as? Long ?: return@rememberReorderableLazyListState
        actions.onReorderExercise(fromId, toId)
    }

    val haptic = LocalHapticFeedback.current
    val selectedDay = uiState.days.firstOrNull { it.id == uiState.expandedDayId }
        ?: uiState.days.firstOrNull()
    val followsBlock = remember(selectedDay) {
        selectedDay?.let { day ->
            val synced = day.exercises.filter {
                it.progressionPreset == ProgressionPreset.BLOCK_DEFAULT
            }
            BlockSyncSummary(
                syncedCount = synced.size,
                totalCount = day.exercises.size,
                dayName = day.name,
                syncedExerciseNames = synced.map { it.exerciseName }
            )
        }
    }
    val showSaveFab = uiState.activeInput == null &&
        (uiState.originalProgramId == null || uiState.isDirty || uiState.isSaving)
    LaunchedEffect(uiState.activeInput) {
        uiState.activeInput?.let { target ->
            val cardIdx = exerciseCardIndex(
                days = uiState.days,
                selectedDayId = selectedDay?.id,
                targetSlotId = target.slotId
            )
            if (cardIdx in 0 until listState.layoutInfo.totalItemsCount) {
                listState.animateScrollToItem(cardIdx)
            }
        }
    }

    if (showActiveSaveConfirm) {
        IronLogConfirmDialog(
            title = "Save changes to active program?",
            body = "Logged sets remain unchanged.",
            confirmLabel = "Save",
            onConfirm = {
                showActiveSaveConfirm = false
                actions.onSaveProgramFinal()
            },
            onDismiss = { showActiveSaveConfirm = false },
            destructive = false,
            icon = Lucide.Save
        )
    }

    if (deleteConfirmDayId != null) {
        val deleteDayName = uiState.days
            .find { it.id == deleteConfirmDayId }
            ?.name ?: "this day"
        IronLogConfirmDialog(
            title = "Delete $deleteDayName?",
            body = "All exercises in this day will be removed.",
            confirmLabel = "Delete",
            onConfirm = { actions.onConfirmDeleteDay() },
            onDismiss = { actions.onCancelDeleteDay() },
            icon = Lucide.Trash2
        )
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            val modeLabel = when {
                uiState.isEditMode && uiState.originalIsActive -> "Editing active program"
                uiState.isEditMode -> "Editing"
                else -> "New program"
            }
            val topSubtitle = buildString {
                append(modeLabel)
                when {
                    uiState.lastSavedText == SavingLabel -> append(" · $SavingLabel")
                    uiState.isDirty -> append(" · Unsaved")
                    uiState.lastSavedText.isNotEmpty() -> append(" · ${uiState.lastSavedText}")
                }
            }
            CompactIndustrialTopBar(
                title = "Program Builder",
                subtitle = topSubtitle,
                subtitleColor = if (uiState.isDirty) {
                    signalPalette(SignalRole.WARNING).onTint
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                onBack = actions.onBack,
                actions = {
                    if (canUndo) {
                        IconButton(
                            onClick = {
                                haptic.perform(TouchRole.COMMIT)
                                actions.onUndo()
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
        floatingActionButton = {
            if (showSaveFab) {
                IronLogExtendedFab(
                    expanded = fabExpanded,
                    onClick = {
                        when {
                            uiState.isSaving -> Unit
                            uiState.canSave -> {
                                if (uiState.originalIsActive && uiState.isDirty) {
                                    showActiveSaveConfirm = true
                                } else {
                                    haptic.perform(TouchRole.COMMIT)
                                    actions.onSaveProgramFinal()
                                }
                            }
                            else -> {
                                haptic.perform(TouchRole.REJECT)
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        message = if (uiState.programName.isBlank())
                                            "Name your program before saving"
                                        else "Add at least one training day",
                                        duration = SnackbarDuration.Short
                                    )
                                }
                            }
                        }
                    },
                    text = {
                        Text(
                            if (uiState.isSaving) "Saving…" else "Save program",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                    },
                    icon = {
                        if (uiState.isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = SelectionBlueOnTint,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    },
                    contentDescription = if (uiState.isSaving) "Saving program" else "Save program",
                    modifier = Modifier.padding(bottom = LocalBottomBarPadding.current)
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            val snackbarActive = snackbarHostState.currentSnackbarData != null

            val numpadReserve = NumpadHeight + NumpadEchoHeight + 16.dp
            val bottomPadding = when {
                uiState.activeInput != null -> numpadReserve
                snackbarActive -> 160.dp
                showSaveFab -> 104.dp
                else -> 24.dp
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomPadding + LocalBottomBarPadding.current)
            ) {
                item(key = "program_name_input") {
                    val isNameError = uiState.programName.isBlank() && uiState.isDirty

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = ScreenPadding, vertical = 8.dp)
                    ) {
                        BasicTextField(
                            value = uiState.programName,
                            onValueChange = actions.onProgramNameChange,
                            textStyle = MaterialTheme.typography.headlineLarge.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { if (!it.isFocused) actions.onNameEditEnd() }
                                .semantics {
                                    contentDescription = if (uiState.programName.isBlank()) "Program name"
                                                        else "Program name: ${uiState.programName}"
                                },
                            decorationBox = { innerTextField ->
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    if (uiState.programName.isEmpty()) {
                                        Text(
                                            text = "Program Name",
                                            style = MaterialTheme.typography.headlineLarge.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = PlaceholderAlpha)
                                            )
                                        )
                                    }
                                    innerTextField()
                                }
                            }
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

                item(key = "program_config") {
                    val weekConfig = uiState.blockType.weekConfig(uiState.weekInBlock)
                    IndustrialSectionCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = ScreenPadding, vertical = 4.dp)
                    ) {
                        val periodizationValue =
                            "${uiState.blockType.stripCode} · Wk ${uiState.weekInBlock} · " +
                                "×${"%.2f".format(Locale.US, volumeWeek.multiplier)}"
                        IronLogSettingRow(
                            icon = Icons.Default.Timeline,
                            label = "Periodization",
                            subtitle = periodizationValue,
                            onClick = {
                                haptic.perform(TouchRole.TICK)
                                actions.onPeriodizationEditClick()
                            }
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "RPE ${weekConfig.baseRpe}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = DataFontFamily,
                                        fontFeatureSettings = "tnum",
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit block",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                item(key = "day_tabs") {
                    DayTabsRow(
                        days = uiState.days,
                        selectedDayId = selectedDay?.id,
                        onSelect = { dayId ->
                            if (dayId != selectedDay?.id) {
                                haptic.perform(TouchRole.TICK)
                                actions.onToggleDayExpanded(dayId)
                            }
                        },
                        onAddDay = {
                            haptic.perform(TouchRole.TICK)
                            actions.onAddDay()
                        },
                        onReorderDay = actions.onReorderDay,
                        onRenameDay = actions.onUpdateDayName,
                        onToggleRestDay = actions.onToggleRestDay,
                        onRequestDeleteDay = actions.onRequestDeleteDay,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                item(key = "volume_card") {
                    VolumeRotationCard(
                        summary = volumeSummary,
                        onOpen = {
                            haptic.perform(TouchRole.TICK)
                            actions.onOpenVolumeCockpit()
                        },
                        modifier = Modifier.padding(horizontal = ScreenPadding, vertical = 4.dp)
                    )
                }

                if (selectedDay != null) {
                    items(selectedDay.exercises, key = { it.id }) { slot ->
                        val slotIndex = selectedDay.exercises.indexOfFirst { it.id == slot.id }
                        val onCellTap = remember(selectedDay.id, slot.id) {
                            { field: SlotField ->
                                focusManager.clearFocus()
                                actions.onCellTapped(selectedDay.id, slot.id, field)
                            }
                        }
                        val onSwipeStep = remember(selectedDay.id, slot.id) {
                            { field: SlotField, delta: Int ->
                                actions.onSwipeStep(selectedDay.id, slot.id, field, delta)
                            }
                        }
                        val onUpdatePreset = remember(selectedDay.id, slot.id) {
                            { preset: ProgressionPreset ->
                                actions.onApplyPreset(selectedDay.id, slot.id, preset)
                            }
                        }
                        val onSetDoubleProgressionRange = remember(selectedDay.id, slot.id) {
                            { min: Int, max: Int ->
                                actions.onSetDoubleProgressionRange(
                                    selectedDay.id, slot.id, min, max
                                )
                            }
                        }
                        val onSaveCustom = remember(selectedDay.id, slot.id) {
                            { newJson: String, newRpe: String, newReps: String, newIncrement: Float ->
                                actions.onApplyCustomStrategy(
                                    selectedDay.id, slot.id, newJson, newRpe, newReps, newIncrement
                                )
                            }
                        }
                        val onRemove = remember(selectedDay.id, slot.id) {
                            { actions.onRemoveExercise(selectedDay.id, slot.id) }
                        }
                        val onSaveNotes = remember(selectedDay.id, slot.id) {
                            { notes: String? -> actions.onApplyNotes(selectedDay.id, slot.id, notes) }
                        }

                        ReorderableItem(reorderableState, key = slot.id) { isDragging ->
                            val dragHaptic = LocalHapticFeedback.current
                            LaunchedEffect(isDragging) {
                                if (isDragging) {
                                    dragHaptic.perform(TouchRole.GRAB)
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = ScreenPadding, vertical = 4.dp)
                                    .semantics {
                                        customActions = listOfNotNull(
                                            if (slotIndex > 0) {
                                                CustomAccessibilityAction("Move ${slot.exerciseName} up") {
                                                    actions.onReorderExercise(
                                                        slot.id,
                                                        selectedDay.exercises[slotIndex - 1].id
                                                    )
                                                    true
                                                }
                                            } else null,
                                            if (slotIndex in 0 until selectedDay.exercises.lastIndex) {
                                                CustomAccessibilityAction("Move ${slot.exerciseName} down") {
                                                    actions.onReorderExercise(
                                                        slot.id,
                                                        selectedDay.exercises[slotIndex + 1].id
                                                    )
                                                    true
                                                }
                                            } else null
                                        )
                                    }
                            ) {
                                ExerciseSlotCard(
                                    slot = slot,
                                    dayName = selectedDay.name,
                                    blockPreview = BlockDefaultPreview(
                                        blockType = uiState.blockType,
                                        weekInBlock = uiState.weekInBlock,
                                        topSetReps = slot.reps,
                                        topSetRpe = uiState.blockType
                                            .weekConfig(uiState.weekInBlock).baseRpe
                                    ),
                                    jsonParser = jsonParser,
                                    dragHandleModifier = Modifier.longPressDraggableHandle(),
                                    onCellTap = onCellTap,
                                    onSwipeStep = onSwipeStep,
                                    onUpdatePreset = onUpdatePreset,
                                    onSetDoubleProgressionRange = onSetDoubleProgressionRange,
                                    onSaveCustom = onSaveCustom,
                                    onRemove = onRemove,
                                    onSaveNotes = onSaveNotes,
                                    onFetchHistoryNotes = actions.onFetchHistoryNotes,
                                    isActive = uiState.activeInput?.slotId == slot.id
                                )
                            }
                        }
                    }
                    item(key = "add_exercise") {
                        AddExerciseButton(
                            dayName = selectedDay.name,
                            onClick = {
                                haptic.perform(TouchRole.TICK)
                                actions.onAddExercise(selectedDay.id)
                            },
                            modifier = Modifier.padding(horizontal = ScreenPadding, vertical = 4.dp)
                        )
                    }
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
                    onDismiss = { actions.onPeriodizationDismiss() },
                    onSave = { blockType, scheme, week ->
                        actions.onUpdatePeriodization(blockType, scheme, week)
                    },
                    onAdvance = { actions.onAdvancePeriodization() },
                    followsBlock = followsBlock
                )
            }
            AnimatedVisibility(
                visible = uiState.activeInput != null,
                enter = slideInVertically { it },
                exit = slideOutVertically { it },
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                uiState.activeInput?.let { active ->
                    val day = uiState.days.find { it.id == active.dayId }
                    val exerciseSlot = day?.exercises?.find { it.id == active.slotId }
                    val weightInc = exerciseSlot?.preferredIncrementKg ?: 2.5f
                    val step = when (active.field) {
                        SlotField.WEIGHT -> formatWeight(weightInc.toDouble())
                        SlotField.SETS, SlotField.REPS -> "1"
                        SlotField.RPE -> "0.5"
                    }
                    val currentVal = when (active.field) {
                        SlotField.WEIGHT -> exerciseSlot?.weight.orEmpty()
                        SlotField.REPS -> exerciseSlot?.reps.orEmpty()
                        SlotField.RPE -> exerciseSlot?.rpe.orEmpty()
                        SlotField.SETS -> exerciseSlot?.sets.orEmpty()
                    }
                    val exerciseName = exerciseSlot?.exerciseName.orEmpty()
                    val dayName = day?.name.orEmpty()
                    val echoContext = if (exerciseName.isNotEmpty() && dayName.isNotEmpty()) {
                        "$exerciseName · $dayName"
                    } else exerciseName.ifEmpty { dayName }

                    CustomNumpad(
                        config = NumpadConfig(
                            decimalSeparatorEnabled = active.field != SlotField.REPS,
                            contextStepAdd = "+$step",
                            contextStepSub = "-$step",
                            echoLabel = when (active.field) {
                                SlotField.WEIGHT -> "KG"
                                SlotField.REPS -> "REPS"
                                SlotField.RPE -> "RPE"
                                SlotField.SETS -> "SETS"
                            },
                            echoValue = currentVal,
                            echoContext = echoContext,
                            showNextButton = true,
                            showDoneButton = true,
                            onKeyPress = actions.onNumpadInput,
                            onBackspace = actions.onNumpadBackspace,
                            onContextAdd = { actions.onNumpadContextAdd(active) },
                            onContextSub = { actions.onNumpadContextSub(active) },
                            onNext = actions.onNumpadNext,
                            onDone = actions.onNumpadDone
                        ),
                        modifier = Modifier
                    )
                }
            }
        }
    }
}

// Must mirror the item() order in ProgramBuilderContent: program_name_input, program_config,
// day_tabs, volume_card, then the selected day's exercise cards.
private const val ItemsBeforeExerciseCards = 4

private fun exerciseCardIndex(
    days: List<WorkoutDayDraft>,
    selectedDayId: Long?,
    targetSlotId: Long
): Int {
    val day = days.firstOrNull { it.id == selectedDayId } ?: return -1
    val slotIndex = day.exercises.indexOfFirst { it.id == targetSlotId }
    return if (slotIndex >= 0) ItemsBeforeExerciseCards + slotIndex else -1
}

