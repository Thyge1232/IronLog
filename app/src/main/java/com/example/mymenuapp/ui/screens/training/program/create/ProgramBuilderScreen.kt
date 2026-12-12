package com.example.mymenuapp.ui.screens.training.program.create

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Pencil
import com.composables.icons.lucide.Trash2
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.StarterSplitId
import com.example.mymenuapp.domain.volume.CyclePlan
import com.example.mymenuapp.nav.MultiPaneMinWidthBreakpoint
import com.example.mymenuapp.nav.Screen
import com.example.mymenuapp.nav.rememberWindowWidthDp
import com.example.mymenuapp.ui.components.CustomNumpad
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import com.example.mymenuapp.ui.components.IronLogSnackbarHost
import com.example.mymenuapp.ui.components.LocalBottomBarPadding
import com.example.mymenuapp.ui.components.NumpadConfig
import com.example.mymenuapp.ui.components.NumpadEchoHeight
import com.example.mymenuapp.ui.components.NumpadHeight
import com.example.mymenuapp.ui.components.fmtInc
import com.example.mymenuapp.ui.screens.training.volume.VolumeCockpitScreen
import com.example.mymenuapp.ui.screens.training.volume.VolumeCockpitViewModel
import com.example.mymenuapp.ui.theme.CardHairline
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.motionEnabled
import com.example.mymenuapp.ui.theme.perform
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState


internal const val AddFirstDayButtonTag = "program-builder-add-first-day"
internal const val BuilderStarterPresetTagPrefix = "program-builder-starter-"

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ProgramBuilderScreen(
    onBack: () -> Unit,
    onActivateProgram: (Long) -> Unit,
    navController: NavController,
    onNavigateToLog: () -> Unit = {},
    viewModel: ProgramBuilderViewModel = hiltViewModel(),
    volumeCockpitViewModel: VolumeCockpitViewModel? = null
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val haptic = LocalHapticFeedback.current

    // Cockpittet er en overlay: feedback fra builderen skal blive ved med at virke, mens det er åbent.
    LaunchedEffect(Unit) {
        viewModel.invalidInputEvent.collect {
            haptic.perform(TouchRole.REJECT)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.saveSuccess.collect {
            haptic.perform(TouchRole.COMMIT)
        }
    }

    // Any way out of the builder — including a bottom-bar tab — lands the pending write (K3:DATA-03).
    DisposableEffect(viewModel) {
        onDispose { viewModel.flushPendingSave() }
    }

    val savedStateHandle = navController.currentBackStackEntry?.savedStateHandle
    val selectedIdsFlow = remember(savedStateHandle) {
        savedStateHandle?.getStateFlow<List<Long>?>("selected_exercises", null)
            ?: MutableStateFlow<List<Long>?>(null)
    }
    val selectedIds by selectedIdsFlow.collectAsStateWithLifecycle()
    val pendingAddExerciseDayId by viewModel.pendingAddExerciseDayId.collectAsStateWithLifecycle()
    val pendingReplaceDayId by viewModel.pendingReplaceDayId.collectAsStateWithLifecycle()
    val pendingReplaceSlotId by viewModel.pendingReplaceSlotId.collectAsStateWithLifecycle()
    val exerciseRestSeconds by viewModel.exerciseRestSeconds.collectAsStateWithLifecycle()
    val defaultRestTimerSeconds by viewModel.defaultRestTimerSeconds.collectAsStateWithLifecycle()

    LaunchedEffect(selectedIds, pendingAddExerciseDayId, pendingReplaceDayId, pendingReplaceSlotId) {
        val ids = selectedIds ?: return@LaunchedEffect
        val replaceDayId = pendingReplaceDayId
        val replaceSlotId = pendingReplaceSlotId
        if (replaceDayId != null && replaceSlotId != null) {
            ids.firstOrNull()?.let { viewModel.onExerciseReplaced(replaceDayId, replaceSlotId, it) }
            savedStateHandle?.remove<List<Long>>("selected_exercises")
            return@LaunchedEffect
        }
        val dayId = pendingAddExerciseDayId
        if (dayId == null) {
            savedStateHandle?.remove<List<Long>>("selected_exercises")
            return@LaunchedEffect
        }
        viewModel.onExercisesBatchSelected(dayId, ids)
        savedStateHandle?.remove<List<Long>>("selected_exercises")
    }

    val builderListState = rememberLazyListState()
    val deleteConfirmDayId by viewModel.deleteConfirmDayId.collectAsState()
    val pendingRpeCustom by viewModel.pendingRpeCustom.collectAsStateWithLifecycle()
    val canUndo by viewModel.canUndo.collectAsStateWithLifecycle()
    val volumeSummary by viewModel.volumeSummary.collectAsStateWithLifecycle()

    // Tomt navn og ingen øvelser kan ikke gemmes: spørg, før kladden forsvinder.
    var showDiscardDialog by rememberSaveable { mutableStateOf(false) }
    val isLeaving = remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val currentOnBack = rememberUpdatedState(onBack)
    val currentOnActivateProgram = rememberUpdatedState(onActivateProgram)
    val currentOnNavigateToLog = rememberUpdatedState(onNavigateToLog)
    val leaveScreen: () -> Unit = remember(viewModel, coroutineScope) {
        {
            val state = viewModel.uiState.value
            if (state.isDirty && !state.canSave) {
                showDiscardDialog = true
            } else if (!isLeaving.value) {
                isLeaving.value = true
                coroutineScope.launch {
                    try {
                        viewModel.flushPendingSaveSuspend()
                    } finally {
                        currentOnBack.value()
                    }
                }
            }
        }
    }
    val windowWidthDp = rememberWindowWidthDp()
    val isMultiPane = windowWidthDp >= MultiPaneMinWidthBreakpoint
    val currentIsMultiPane by rememberUpdatedState(isMultiPane)

    // Land an edit made inside the debounce window before the screen goes away.
    BackHandler(enabled = (isMultiPane || !uiState.showVolumeCockpit) && uiState.isDirty, onBack = leaveScreen)
    BackHandler(enabled = (isMultiPane || !uiState.showVolumeCockpit) && uiState.activeInput != null) {
        viewModel.onNumpadDone()
    }
    if (showDiscardDialog) {
        IronLogConfirmDialog(
            title = "Discard program?",
            body = "This program has no name and no exercises, so it can't be saved.",
            confirmLabel = "Discard",
            onConfirm = { showDiscardDialog = false; onBack() },
            onDismiss = { showDiscardDialog = false },
            dismissLabel = "Keep"
        )
    }

    val actions = remember(viewModel, navController, leaveScreen) {
        ProgramBuilderActions(
            onBack = leaveScreen,
            onNavigateToLog = { currentOnNavigateToLog.value() },
            onUndo = viewModel::undo,
            onConfirmRpeCustom = viewModel::confirmRpeCustom,
            onCancelRpeCustom = viewModel::cancelRpeCustom,
            onProgramNameChange = viewModel::onProgramNameChange,
            onNameEditEnd = viewModel::onNameEditEnd,
            onOpenVolumeCockpit = { if (!currentIsMultiPane) viewModel.openVolumeCockpit() },
            onToggleDayExpanded = viewModel::toggleDayExpanded,
            onUpdateDayName = viewModel::updateDayName,
            onToggleRestDay = viewModel::toggleRestDay,
            onAddExercise = { dayId ->
                viewModel.beginAddExercise(dayId)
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
            onFetchNextSessionReps = viewModel::getNextSessionRepsForSlot,
            onFetchNextSessionRpe = viewModel::getNextSessionRpeForSlot,
            onActivateProgram = { viewModel.activateProgram(currentOnActivateProgram.value) },
            onAddDay = viewModel::addDay,
            onToggleSlotExpanded = viewModel::toggleSlotExpanded,
            onSlotDragStarted = viewModel::onSlotDragStarted,
            onNumpadInput = viewModel::onNumpadInput,
            onNumpadBackspace = viewModel::onNumpadBackspace,
            onNumpadContextAdd = viewModel::onNumpadContextAdd,
            onNumpadContextSub = viewModel::onNumpadContextSub,
            onNumpadNext = viewModel::onNumpadNext,
            onNumpadDone = viewModel::onNumpadDone,
            onNumpadCancel = viewModel::cancelActiveInput
        )
    }

    val isMotionEnabled = motionEnabled()
    if (isMultiPane || !uiState.showVolumeCockpit) {
        LaunchedEffect(viewModel) {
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
                        event.withUndo -> viewModel.undo()
                    }
                }
            }
        }
    }

    val builderContent: @Composable (Modifier) -> Unit = { contentModifier ->
        ProgramBuilderContent(
            uiState = uiState,
            canUndo = canUndo,
            deleteConfirmDayId = deleteConfirmDayId,
            pendingRpeCustom = pendingRpeCustom,
            jsonParser = viewModel.jsonParser,
            snackbarHostState = snackbarHostState,
            today = viewModel.today,
            actions = actions,
            listState = builderListState,
            volumeSummary = volumeSummary,
            onDuplicateDay = viewModel::duplicateDay,
            onReplaceExercise = { dayId, slotId ->
                viewModel.beginReplaceExercise(dayId, slotId)
                navController.navigate(Screen.ExerciseLibrary(isSelectionMode = true))
            },
            onSetWeightIncrement = viewModel::setWeightIncrement,
            onSetExerciseRestSeconds = viewModel::setExerciseRestSeconds,
            exerciseRestSeconds = exerciseRestSeconds,
            defaultRestTimerSeconds = defaultRestTimerSeconds,
            onApplyStarterSplit = viewModel::applyStarterSplit,
            showVolumeCard = !isMultiPane,
            modifier = contentModifier
        )
    }

    if (isMultiPane) {
        Row(modifier = Modifier.fillMaxSize()) {
            builderContent(Modifier.weight(1f))
            VerticalDivider(color = CardHairline)
            VolumeCockpitScreen(
                onBack = {},
                host = viewModel,
                editorHost = viewModel,
                snackbarHostState = snackbarHostState,
                vm = volumeCockpitViewModel ?: hiltViewModel(),
                embedded = true,
                modifier = Modifier.weight(0.85f)
            )
        }
    } else {
        AnimatedContent(
            targetState = uiState.showVolumeCockpit,
            transitionSpec = {
                if (isMotionEnabled) {
                    fadeIn() togetherWith fadeOut()
                } else {
                    EnterTransition.None togetherWith ExitTransition.None
                }
            },
            label = "BuilderCockpitTransition"
        ) { showCockpit ->
            if (showCockpit) {
                val closeCockpit = {
                    viewModel.flushPendingSave()
                    viewModel.closeVolumeCockpit()
                }
                BackHandler(onBack = closeCockpit)
                VolumeCockpitScreen(
                    onBack = closeCockpit,
                    host = viewModel,
                    editorHost = viewModel,
                    snackbarHostState = snackbarHostState,
                    vm = volumeCockpitViewModel ?: hiltViewModel()
                )
            } else {
                builderContent(Modifier)
            }
        }
    }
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
    pendingRpeCustom: PendingRpeCustom? = null,
    today: LocalDate,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    volumeSummary: VolumeSummary? = null,
    onDuplicateDay: (Long) -> Unit = {},
    onReplaceExercise: (Long, Long) -> Unit = { _, _ -> },
    onSetWeightIncrement: (Long, Long, Float) -> Unit = { _, _, _ -> },
    onSetExerciseRestSeconds: (Long, Int) -> Unit = { _, _ -> },
    exerciseRestSeconds: Map<Long, Int> = emptyMap(),
    defaultRestTimerSeconds: Int = 180,
    onApplyStarterSplit: (StarterSplitId) -> Unit = {},
    showVolumeCard: Boolean = true
) {
    val resolvedVolumeSummary = volumeSummary ?: run {
        val volumeWeek = remember(uiState.blockType, uiState.weekInBlock) {
            CyclePlan.cycle[CyclePlan.currentWeekIndex(uiState.blockType, uiState.weekInBlock, clamp = true) ?: 0]
        }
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
    }

    val focusManager = LocalFocusManager.current

    val reorderableState = rememberReorderableLazyListState(listState) { from, to ->
        val fromId = from.key as? Long ?: return@rememberReorderableLazyListState
        val toId = to.key as? Long ?: return@rememberReorderableLazyListState
        actions.onReorderExercise(fromId, toId)
    }

    val haptic = LocalHapticFeedback.current
    val selectedDay = uiState.days.firstOrNull { it.id == uiState.expandedDayId }
        ?: uiState.days.firstOrNull()
    val isCompactEditMode = uiState.expandedSlotUiKey != null && uiState.activeInput != null
    val hasExercises = remember(uiState.days) { uiState.days.any { it.exercises.isNotEmpty() } }
    // "empty_days" cannot coexist with exercise cards, so it is not counted in the offset.
    val exerciseCardOffset = if (isCompactEditMode) 0 else 1 + if (showVolumeCard && hasExercises) 1 else 0
    LaunchedEffect(uiState.activeInput?.dayId, uiState.activeInput?.slotId) {
        val targetSlotId = uiState.activeInput?.slotId ?: return@LaunchedEffect
        val cardIdx = exerciseCardIndex(
            days = uiState.days,
            selectedDayId = selectedDay?.id,
            targetSlotId = targetSlotId,
            offset = exerciseCardOffset
        )
        if (cardIdx in 0 until listState.layoutInfo.totalItemsCount) {
            listState.animateScrollToItem(cardIdx)
        }
    }

    if (pendingRpeCustom != null) {
        IronLogConfirmDialog(
            title = "Use a custom RPE?",
            body = "The exercise stops following the block's RPE.",
            confirmLabel = "Custom RPE",
            onConfirm = { actions.onConfirmRpeCustom() },
            onDismiss = { actions.onCancelRpeCustom() },
            destructive = false,
            icon = Lucide.Pencil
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
            if (isCompactEditMode) {
                val editingSlot = selectedDay?.exercises?.firstOrNull {
                    it.uiKey == uiState.expandedSlotUiKey || it.id == uiState.activeInput?.slotId
                }
                CompactEditContextBar(
                    dayName = selectedDay?.name.orEmpty(),
                    exerciseName = editingSlot?.exerciseName.orEmpty(),
                    onDone = actions.onNumpadDone
                )
            } else {
                ProgramBuilderHeader(
                    uiState = uiState,
                    canUndo = canUndo,
                    onBack = actions.onBack,
                    onActivate = actions.onActivateProgram,
                    onUndo = {
                        haptic.perform(TouchRole.COMMIT)
                        actions.onUndo()
                    },
                    onNameChange = actions.onProgramNameChange,
                    onNameEditEnd = actions.onNameEditEnd,
                    onNavigateToLog = actions.onNavigateToLog
                )
            }
        },
        snackbarHost = {
            IronLogSnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = LocalBottomBarPadding.current + 16.dp)
            )
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            val snackbarActive = snackbarHostState.currentSnackbarData != null

            val numpadReserve = NumpadHeight + NumpadEchoHeight + 16.dp
            val bottomPadding = when {
                uiState.activeInput != null -> numpadReserve
                snackbarActive -> 160.dp
                else -> 24.dp
            }

            val motion = motionEnabled()
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomPadding + LocalBottomBarPadding.current)
            ) {
                if (!isCompactEditMode) {
                    item(key = "day_tabs", contentType = "day_tabs") {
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
                            onDuplicateDay = onDuplicateDay,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                }

                if (!uiState.isLoading && uiState.days.isEmpty()) {
                    item(key = "empty_days", contentType = "empty_state") {
                        ProgramBuilderEmptyState(
                            onAddFirstDay = actions.onAddDay,
                            onApplyStarterSplit = onApplyStarterSplit,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                        )
                    }
                }

                if (showVolumeCard && hasExercises && !isCompactEditMode) {
                    item(key = "volume_card", contentType = "volume_card") {
                        VolumeRotationCard(
                            summary = resolvedVolumeSummary,
                            onOpen = {
                                haptic.perform(TouchRole.TICK)
                                actions.onOpenVolumeCockpit()
                            },
                            modifier = Modifier.padding(horizontal = ScreenPadding, vertical = 4.dp)
                        )
                    }
                }

                if (selectedDay != null) {
                    if (selectedDay.exercises.isEmpty()) {
                        item(key = "empty_day", contentType = "empty_day") {
                            EmptyDayCard(
                                dayName = selectedDay.name,
                                onAddExercise = {
                                    haptic.perform(TouchRole.TICK)
                                    actions.onAddExercise(selectedDay.id)
                                },
                                modifier = Modifier.padding(horizontal = ScreenPadding, vertical = 4.dp)
                            )
                        }
                    }
                    // Kortene er ReorderableItems: biblioteket (3.0.0) anbringer selv animateItem() på ikke-trukne
                    // kort og slår det fra for det trukne kort, så træk-animationen ikke forstyrres. Vi sender
                    // modifieren eksplicit for at kunne slå den fra via motionEnabled().
                    itemsIndexed(
                        selectedDay.exercises,
                        key = { _, slot -> slot.uiKey },
                        contentType = { _, slot ->
                            if (slot.uiKey == uiState.expandedSlotUiKey) "exercise_slot_expanded"
                            else "exercise_slot_collapsed"
                        }
                    ) { slotIndex, slot ->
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

                        ReorderableItem(
                            reorderableState,
                            key = slot.uiKey,
                            animateItemModifier = if (motion) Modifier.animateItem() else Modifier
                        ) { isDragging ->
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
                                    dragHandleModifier = Modifier.longPressDraggableHandle(
                                        onDragStarted = { actions.onSlotDragStarted() }
                                    ),
                                    onCellTap = onCellTap,
                                    onSwipeStep = onSwipeStep,
                                    onUpdatePreset = onUpdatePreset,
                                    onSetDoubleProgressionRange = onSetDoubleProgressionRange,
                                    onSaveCustom = onSaveCustom,
                                    onRemove = onRemove,
                                    onSaveNotes = onSaveNotes,
                                    onFetchHistoryNotes = actions.onFetchHistoryNotes,
                                    onFetchNextSessionReps = actions.onFetchNextSessionReps,
                                    onFetchNextSessionRpe = actions.onFetchNextSessionRpe,
                                    today = today,
                                    isActive = uiState.activeInput?.slotId == slot.id,
                                    isNumpadOpen = uiState.activeInput != null,
                                    isExpanded = slot.uiKey == uiState.expandedSlotUiKey,
                                    activeField = uiState.activeInput?.takeIf { it.slotId == slot.id }?.field,
                                    onToggleExpand = { actions.onToggleSlotExpanded(slot.uiKey) },
                                    index = slotIndex,
                                    count = selectedDay.exercises.size,
                                    restSeconds = exerciseRestSeconds[slot.exerciseId],
                                    defaultRestSeconds = defaultRestTimerSeconds,
                                    onSetWeightIncrement = { inc ->
                                        onSetWeightIncrement(selectedDay.id, slot.id, inc)
                                    },
                                    onReplace = { onReplaceExercise(selectedDay.id, slot.id) },
                                    onSetRestSeconds = { seconds ->
                                        onSetExerciseRestSeconds(slot.exerciseId, seconds)
                                    }
                                )
                            }
                        }
                    }
                    if (selectedDay.exercises.isNotEmpty() && !isCompactEditMode) {
                        item(key = "add_exercise_footer", contentType = "add_exercise_footer") {
                            AddExerciseFooterButton(
                                dayName = selectedDay.name,
                                onClick = { actions.onAddExercise(selectedDay.id) },
                                modifier = Modifier.padding(horizontal = ScreenPadding, vertical = 8.dp)
                            )
                        }
                    }
                }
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
                        SlotField.WEIGHT -> fmtInc(weightInc)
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
                            decimalSeparatorEnabled = active.field == SlotField.WEIGHT || active.field == SlotField.RPE,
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
                            isValueSelected = active.isFirstKeystroke,
                            showNextButton = true,
                            showDoneButton = true,
                            onKeyPress = actions.onNumpadInput,
                            onBackspace = actions.onNumpadBackspace,
                            onContextAdd = { actions.onNumpadContextAdd(active) },
                            onContextSub = { actions.onNumpadContextSub(active) },
                            onNext = actions.onNumpadNext,
                            onDone = actions.onNumpadDone,
                            onCancel = actions.onNumpadCancel
                        ),
                        modifier = Modifier
                    )
                }
            }
        }
    }
}

// Must mirror the item() order in ProgramBuilderContent: day_tabs, the empty-days panel,
// the volume card (when the program has exercises) and then the selected day's cards.
private fun exerciseCardIndex(
    days: List<WorkoutDayDraft>,
    selectedDayId: Long?,
    targetSlotId: Long,
    offset: Int
): Int {
    val day = days.firstOrNull { it.id == selectedDayId } ?: return -1
    val slotIndex = day.exercises.indexOfFirst { it.id == targetSlotId }
    return if (slotIndex >= 0) offset + slotIndex else -1
}

