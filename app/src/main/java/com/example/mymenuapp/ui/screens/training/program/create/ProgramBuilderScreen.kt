package com.example.mymenuapp.ui.screens.training.program.create

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingFlat
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.times
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.ProgressionEngine
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.domain.RotationCalculator
import com.example.mymenuapp.domain.volume.CyclePlan
import com.example.mymenuapp.domain.volume.CycleWeek
import com.example.mymenuapp.domain.volume.DayInput
import com.example.mymenuapp.domain.volume.LedgerRow
import com.example.mymenuapp.domain.volume.PlannedVolumeCalculator
import com.example.mymenuapp.domain.volume.ProgramVolumeInputs
import com.example.mymenuapp.domain.volume.SlotInput
import com.example.mymenuapp.domain.volume.VolumeRowStatus
import com.example.mymenuapp.domain.volume.stripCode
import com.example.mymenuapp.nav.Screen
import com.example.mymenuapp.ui.components.IronLogTertiaryButton
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import androidx.compose.material.icons.filled.FitnessCenter
import com.example.mymenuapp.ui.components.CompactIndustrialTopBar
import com.example.mymenuapp.ui.components.CustomNumpad
import com.example.mymenuapp.ui.components.NumpadHeight
import com.example.mymenuapp.ui.components.NumpadEchoHeight
import com.example.mymenuapp.ui.components.IndustrialSectionCard
import com.example.mymenuapp.ui.components.IndustrialStepperCard
import com.example.mymenuapp.ui.components.IronLogFilterChip
import com.example.mymenuapp.ui.components.IronLogGroupHeader
import com.example.mymenuapp.ui.components.IronLogNeutralExtendedFab
import com.example.mymenuapp.ui.components.IronLogRow
import com.example.mymenuapp.ui.components.IronLogSecondaryButton
import com.example.mymenuapp.ui.components.IronLogSettingRow
import com.example.mymenuapp.ui.components.IronLogTextField
import com.example.mymenuapp.ui.components.NumpadConfig
import com.example.mymenuapp.ui.components.RowEmphasis
import com.example.mymenuapp.ui.components.menuScrim
import com.example.mymenuapp.ui.components.RowMenuHeader
import com.example.mymenuapp.ui.components.RowProgressionTag
import com.example.mymenuapp.ui.components.RowSubtitle
import com.example.mymenuapp.ui.components.RowTitle
import com.example.mymenuapp.ui.components.RowTrailingIconButton
import com.example.mymenuapp.ui.components.formatWeight
import com.example.mymenuapp.ui.components.scrollAwareFadeEdgesVertical
import com.example.mymenuapp.ui.components.displayName
import com.example.mymenuapp.ui.components.rememberCollapsingFabExpandedState
import com.example.mymenuapp.ui.screens.training.log.ExerciseNotesSheet
import com.example.mymenuapp.ui.screens.training.log.ProgramPeriodization
import com.example.mymenuapp.ui.screens.training.volume.VolumeCockpitScreen
import com.example.mymenuapp.ui.theme.footerTopEdge
import com.example.mymenuapp.ui.theme.PlaceholderAlpha
import com.example.mymenuapp.ui.theme.IronLogCompactShape
import com.example.mymenuapp.ui.theme.DataFontFamily
import com.example.mymenuapp.ui.theme.HighlightAlpha
import com.example.mymenuapp.ui.theme.MenuBorder
import com.example.mymenuapp.ui.theme.TextBlue
import com.example.mymenuapp.ui.theme.NeutralActionContent
import com.example.mymenuapp.ui.theme.RowPaddingCompact
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SheetFooterPadding
import com.example.mymenuapp.ui.theme.SheetPadding
import com.example.mymenuapp.ui.theme.SignalRole
import com.example.mymenuapp.ui.theme.signalPalette
import com.example.mymenuapp.ui.theme.volumeRampColor
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

enum class SlotField { WEIGHT, SETS, REPS, RPE }

// X1: Fade edges modifiers moved to ui/components/FadeEdges.kt.

@Immutable
data class ActiveInputTarget(
    val dayId: Long,
    val slotId: Long,
    val field: SlotField,
    val isFirstKeystroke: Boolean = true
)

/** Action callbacks for [ProgramBuilderContent]; defaults are no-ops for testing. */
class ProgramBuilderActions(
    val onBack: () -> Unit = {},
    val onUndo: () -> Unit = {},
    val onSaveProgramFinal: () -> Unit = {},
    val onProgramNameChange: (String) -> Unit = {},
    val onNameEditEnd: () -> Unit = {},
    val onPeriodizationEditClick: () -> Unit = {},
    val onToggleAutoSync: (Boolean) -> Unit = {},
    val onOpenVolumeCockpit: () -> Unit = {},
    val onToggleDayExpanded: (Long) -> Unit = {},
    val onUpdateDayName: (Long, String) -> Unit = { _, _ -> },
    val onAddExercise: (Long) -> Unit = {},
    val onRequestDeleteDay: (Long) -> Unit = {},
    val onConfirmDeleteDay: () -> Unit = {},
    val onCancelDeleteDay: () -> Unit = {},
    val onReorderDay: (Long, Long) -> Unit = { _, _ -> },
    val onReorderExercise: (Long, Long) -> Unit = { _, _ -> },
    val onCellTapped: (Long, Long, SlotField) -> Unit = { _, _, _ -> },
    val onSwipeStep: (Long, Long, SlotField, Int) -> Unit = { _, _, _, _ -> },
    val onApplyPreset: (Long, Long, ProgressionPreset) -> Unit = { _, _, _ -> },
    val onRemoveExercise: (Long, Long) -> Unit = { _, _ -> },
    val onApplyCustomStrategy: (Long, Long, String, String, String, Float) -> Unit = { _, _, _, _, _, _ -> },
    val onApplyNotes: (Long, Long, String?) -> Unit = { _, _, _ -> },
    val onFetchHistoryNotes: suspend (Long) -> List<Pair<String, String>> = { emptyList() },
    val onAddDay: () -> Unit = {},
    val onPeriodizationDismiss: () -> Unit = {},
    val onUpdatePeriodization: (BlockType, String, Int) -> Unit = { _, _, _ -> },
    val onNumpadInput: (String) -> Unit = {},
    val onNumpadBackspace: () -> Unit = {},
    val onNumpadContextAdd: (ActiveInputTarget) -> Unit = {},
    val onNumpadContextSub: (ActiveInputTarget) -> Unit = {},
    val onNumpadNext: () -> Unit = {},
    val onNumpadDone: () -> Unit = {}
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

    // FUS-6: cockpitEnabled-flagets eneste brug (række 5's ark/cockpit-valg) døde med WP6 —
    // cockpittet åbnes altid nu. Selve flaget i VM slettes i WP9a.
    if (uiState.showVolumeCockpit) {
        VolumeCockpitScreen(
            onBack = { viewModel.closeVolumeCockpit() },
            host = viewModel,
            editorHost = viewModel
        )
        return
    }

    val deleteConfirmDayId by viewModel.deleteConfirmDayId.collectAsState()
    val canUndo by viewModel.canUndo.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val haptic = LocalHapticFeedback.current

    // Back no longer needs intercepting to protect unsaved work — there is none. It only has to
    // land an edit made inside the debounce window before the screen goes away.
    BackHandler(enabled = uiState.isDirty) {
        viewModel.flushPendingSave()
        onBack()
    }

    LaunchedEffect(Unit) {
        viewModel.invalidInputEvent.collect {
            haptic.perform(TouchRole.REJECT)
        }
    }

    // Short confirmation duration; undoLastSave() preserved in VM for rollback.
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
            // withRetry was set on both save-failure paths and read by nobody, so the message
            // said "Check storage and retry" beside no way to retry — leaving the lifter to
            // find the save button again with unsaved edits still in the builder.
            val result = snackbarHostState.showSnackbar(
                message = event.message,
                actionLabel = when {
                    event.retry != null -> "RETRY"
                    event.withUndo -> "UNDO"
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
            onToggleAutoSync = viewModel::onToggleAutoSync,
            onOpenVolumeCockpit = viewModel::openVolumeCockpit,
            onToggleDayExpanded = viewModel::toggleDayExpanded,
            onUpdateDayName = viewModel::updateDayName,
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
            onRemoveExercise = viewModel::removeExerciseFromDay,
            onApplyCustomStrategy = viewModel::applyCustomStrategy,
            onApplyNotes = viewModel::applyNotes,
            onFetchHistoryNotes = viewModel::getPreviousNotesForExercise,
            onAddDay = viewModel::addDay,
            onPeriodizationDismiss = viewModel::onPeriodizationDismiss,
            onUpdatePeriodization = viewModel::updatePeriodization,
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
    // Arkets uge er den samme uge builderen står i — cyklus-ugen for (blok, uge-i-blok).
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

    // Arkene lukkes ved første scroll, da brugeren scroller for at navigere i listen.
    LaunchedEffect(listState.isScrollInProgress) {
        // FUS-9a: closePlannedVolumeSheet-kaldet døde med arket (WP9a); periodization-sheetet
        // er builderens aktive redigeringsflade (B1) og lukkes stadig ved scroll.
        if (listState.isScrollInProgress) {
            actions.onPeriodizationDismiss()
        }
    }
    val focusManager = LocalFocusManager.current
    var showActiveSaveConfirm by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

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
            actions.onReorderDay(fromDayId, toDayId)
        } else {
            val fromId = from.key as? Long ?: return@rememberReorderableLazyListState
            val toId = to.key as? Long ?: return@rememberReorderableLazyListState
            actions.onReorderExercise(fromId, toId)
        }
    }

    val haptic = LocalHapticFeedback.current
    // BLD-07: Day menu state hoisted for dimming contrast; transient UI state.
    var openDayMenuId by remember { mutableStateOf<Long?>(null) }
    val anyDayMenuOpen = openDayMenuId != null
    LaunchedEffect(uiState.activeInput) {
        uiState.activeInput?.let { target ->
            val headerIdx = dayHeaderIndex(
                days = uiState.days,
                expandedDayId = uiState.expandedDayId,
                targetDayId = target.dayId
            )
            if (headerIdx in 0 until listState.layoutInfo.totalItemsCount) {
                listState.animateScrollToItem(headerIdx)
            }
        }
    }

    if (showActiveSaveConfirm) {
        // destructive = false: this one already used a plain SAVE rather than an error-tinted
        // label, because saving a programme destroys nothing — the body says so outright.
        IronLogConfirmDialog(
            title = "Save changes to active program?",
            body = "Logged sets remain unchanged.",
            confirmLabel = "SAVE",
            onConfirm = {
                showActiveSaveConfirm = false
                actions.onSaveProgramFinal()
            },
            onDismiss = { showActiveSaveConfirm = false },
            destructive = false
        )
    }

    if (deleteConfirmDayId != null) {
        // BLD-02: Dialog names the specific day being deleted (P-01).
        val deleteDayName = uiState.days
            .find { it.id == deleteConfirmDayId }
            ?.name ?: "this day"
        IronLogConfirmDialog(
            title = "Delete $deleteDayName?",
            body = "All exercises in this day will be removed.",
            confirmLabel = "DELETE",
            onConfirm = { actions.onConfirmDeleteDay() },
            onDismiss = { actions.onCancelDeleteDay() }
        )
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            val modeLabel = when {
                uiState.isEditMode && uiState.originalIsActive -> "Editing Active Program"
                uiState.isEditMode -> "Editing"
                else -> "New program"
            }
            // BLD-06: "Saving…" state takes precedence over "Unsaved" during write-in-flight.
            val topSubtitle = buildString {
                append(modeLabel)
                when {
                    uiState.lastSavedText == SavingLabel -> append(" · $SavingLabel")
                    uiState.isDirty -> append(" · Unsaved")
                    uiState.lastSavedText.isNotEmpty() -> append(" · ${uiState.lastSavedText}")
                }
            }
            CompactIndustrialTopBar(
                title = "PROGRAM BUILDER",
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
            // FAB hidden when day is expanded or clean; shown when draft or dirty.
            val savePending =
                uiState.originalProgramId == null || uiState.isDirty || uiState.isSaving
            if (uiState.activeInput == null && uiState.expandedDayId == null && savePending) {
                IronLogNeutralExtendedFab(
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
                            // Explains why save was rejected if required fields are missing.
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
                            if (uiState.isSaving) "SAVING…" else "SAVE PROGRAM",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                    },
                    icon = {
                        if (uiState.isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = NeutralActionContent,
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
                    // BLD-03: follows the label rather than repeating it, so the saving state is
                    // announced too — the spinner that replaces the check mark is the only other
                    // signal, and it has no description of its own.
                    contentDescription = if (uiState.isSaving) "Saving program" else "Save program"
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            val snackbarActive = snackbarHostState.currentSnackbarData != null

            // 104dp reserves room for the FAB. With a day open there is no FAB, and reserving
            // for it left a blank band under "Add Training Day" the size of a button that
            // was not there.
            val numpadReserve = NumpadHeight + NumpadEchoHeight + 16.dp
            val bottomPadding = when {
                uiState.activeInput != null -> numpadReserve
                snackbarActive -> 160.dp
                uiState.expandedDayId != null -> 24.dp
                else -> 104.dp
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomPadding)
            ) {
                // 1. PROGRAM NAVN
                item(key = "program_name_input") {
                    val isNameError = uiState.programName.isBlank() && uiState.isDirty

                    // PB9: Unified presentation for both create and edit modes using titled card.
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

                // 2. COMMAND CENTER (Konsolideret til én Surface)
                item(key = "program_config") {
                    val weekConfig = uiState.blockType.weekConfig(uiState.weekInBlock)
                    IndustrialSectionCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = ScreenPadding, vertical = 4.dp)
                    ) {
                        // FUS-8: Periodization value matches cockpit's Block Status; locale-explicit format.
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

                        // 1dp, not 0.5dp: a half-dp line is sub-pixel on this device and
                        // antialiases into the background, so it renders fainter than the token
                        // says. See DividerHairline in Theme.kt.
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )

                        // MS-06: the row toggles directly. The sheet it used to open held one
                        // switch duplicating this pill, under a title and a sentence that both
                        // restated the label. Owner's call, 2026-08-13.
                        IronLogSettingRow(
                            icon = Icons.Default.Sync,
                            label = "Auto-update weights",
                            modifier = Modifier.semantics {
                                role = Role.Switch
                                toggleableState = ToggleableState(uiState.autoSyncTargets)
                            },
                            onClick = {
                                haptic.perform(TouchRole.TICK)
                                actions.onToggleAutoSync(!uiState.autoSyncTargets)
                            }
                        ) {
                            AutoSyncStatusPill(on = uiState.autoSyncTargets)
                        }

                        // 1dp, not 0.5dp: a half-dp line is sub-pixel on this device and
                        // antialiases into the background, so it renders fainter than the token
                        // says. See DividerHairline in Theme.kt.
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )

                        // FUS-6: Planned Volume navigates to cockpit; displays weekly summary.
                        IronLogSettingRow(
                            icon = Icons.Default.BarChart,
                            label = "Volume",
                            onClick = {
                                haptic.perform(TouchRole.TICK)
                                actions.onOpenVolumeCockpit()
                            }
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = volumeSummary.displayValue,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    Icons.Default.ChevronRight,
                                    null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // Active program banner removed; top bar mode label conveys this info.
                uiState.days.forEachIndexed { index, day ->
                    if (index > 0) {
                        item(key = "day_spacer_${day.id}") {
                            Spacer(modifier = Modifier.height(2.dp))
                        }
                    }

                    stickyHeader(key = "header_${day.id}") {
                        // Column labels part of this header so day title remains visible when pinned.
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .menuScrim(anyDayMenuOpen && openDayMenuId != day.id)
                        ) {
                            Column {
                                ReorderableItem(reorderableState, key = "header_${day.id}") { isDragging ->
                                    val haptic = LocalHapticFeedback.current
                                    LaunchedEffect(isDragging) {
                                        if (isDragging) {
                                            haptic.perform(TouchRole.GRAB)
                                        }
                                    }
                                    val dayIndex = uiState.days.indexOfFirst { it.id == day.id }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(if (isDragging) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent)
                                            .semantics {
                                                customActions = listOfNotNull(
                                                    if (dayIndex > 0) {
                                                        CustomAccessibilityAction("Move ${day.name} up") {
                                                            actions.onReorderDay(day.id, uiState.days[dayIndex - 1].id)
                                                            true
                                                        }
                                                    } else null,
                                                    if (dayIndex in 0 until uiState.days.lastIndex) {
                                                        CustomAccessibilityAction("Move ${day.name} down") {
                                                            actions.onReorderDay(day.id, uiState.days[dayIndex + 1].id)
                                                            true
                                                        }
                                                    } else null
                                                )
                                            }
                                    ) {
                                        DayHeader(
                                            day = day,
                                            isExpanded = uiState.expandedDayId == day.id,
                                            dragHandleModifier = Modifier.longPressDraggableHandle(),
                                            isMenuOpen = openDayMenuId == day.id,
                                            onMenuOpen = { openDayMenuId = day.id },
                                            onMenuDismiss = { openDayMenuId = null },
                                            onToggle = {
                                                haptic.perform(TouchRole.TICK)
                                                actions.onToggleDayExpanded(day.id)
                                            },
                                            onNameChange = { actions.onUpdateDayName(day.id, it) },
                                            onAddExercise = { actions.onAddExercise(day.id) },
                                            onRemoveDay = { actions.onRequestDeleteDay(day.id) }
                                        )
                                    }
                                }
                                if (uiState.expandedDayId == day.id) {
                                    TableHeader()
                                }
                            }
                        }
                    }

                    if (uiState.expandedDayId == day.id) {
                        items(day.exercises, key = { it.id }) { slot ->
                            val slotIndex = day.exercises.indexOfFirst { it.id == slot.id }
                            // Uniform RPE dimming requires >1 exercises with matching RPE.
                            val uniformRpe = remember(day.exercises) {
                                day.exercises.size > 1 &&
                                        day.exercises.map { it.rpe }.distinct().size == 1
                            }

                            val onCellTap = remember(day.id, slot.id) {
                                { field: SlotField ->
                                    focusManager.clearFocus()
                                    actions.onCellTapped(day.id, slot.id, field)
                                }
                            }
                            val onSwipeStep = remember(day.id, slot.id) {
                                { field: SlotField, delta: Int ->
                                    actions.onSwipeStep(day.id, slot.id, field, delta)
                                }
                            }
                            val onUpdatePreset = remember(day.id, slot.id) {
                                { preset: ProgressionPreset ->
                                    actions.onApplyPreset(day.id, slot.id, preset)
                                }
                            }
                            val onRemove = remember(day.id, slot.id) {
                                {
                                    actions.onRemoveExercise(day.id, slot.id)
                                }
                            }
                            val onSaveCustom = remember(day.id, slot.id) {
                                { dayId: Long, slotId: Long, newJson: String, newRpe: String, newReps: String, newIncrement: Float ->
                                    actions.onApplyCustomStrategy(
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
                                { notes: String? -> actions.onApplyNotes(day.id, slot.id, notes) }
                            }

                            val isFocused = uiState.activeInput?.slotId == slot.id
                            val focusField = uiState.activeInput?.takeIf { it.slotId == slot.id }?.field

                            ReorderableItem(reorderableState, key = slot.id) { isDragging ->
                                val haptic = LocalHapticFeedback.current
                                LaunchedEffect(isDragging) {
                                    if (isDragging) {
                                        haptic.perform(TouchRole.GRAB)
                                    }
                                }
                                Box(
                                    // BLD-07: an exercise row is never the menu's origin — the day
                                    // lands on when the expanded day is the one being menued.
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuScrim(anyDayMenuOpen)
                                        .background(if (isDragging) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface)
                                        .semantics {
                                            customActions = listOfNotNull(
                                                if (slotIndex > 0) {
                                                    CustomAccessibilityAction("Move ${slot.exerciseName} up") {
                                                        actions.onReorderExercise(slot.id, day.exercises[slotIndex - 1].id)
                                                        true
                                                    }
                                                } else null,
                                                if (slotIndex in 0 until day.exercises.lastIndex) {
                                                    CustomAccessibilityAction("Move ${slot.exerciseName} down") {
                                                        actions.onReorderExercise(slot.id, day.exercises[slotIndex + 1].id)
                                                        true
                                                    }
                                                } else null
                                            )
                                        }
                                ) {
                                    ExerciseGridRow(
                                        slot = slot,
                                        dayId = day.id,
                                        jsonParser = jsonParser,
                                        dragHandleModifier = Modifier.longPressDraggableHandle(),
                                        isFocused = isFocused,
                                        focusField = focusField,
                                        onCellTap = onCellTap,
                                        dimRpe = uniformRpe,
                                        onSwipeStep = onSwipeStep,
                                        onUpdatePreset = onUpdatePreset,
                                        onRemove = onRemove,
                                        onSaveCustom = onSaveCustom,
                                        onSaveNotes = onSaveNotes,
                                        onFetchHistoryNotes = actions.onFetchHistoryNotes,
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
                        onClick = {
                            haptic.perform(TouchRole.TICK)
                            actions.onAddDay()
                        },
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
                    onDismiss = { actions.onPeriodizationDismiss() },
                    onSave = { blockType, scheme, week ->
                        actions.onUpdatePeriodization(blockType, scheme, week)
                    }
                )
            }
            // FUS-7 (fusionsplan §4): target-editoren hostes ikke længere her — den bor i
            // cockpittet (WP3). FUS-9c: flag og openTargetEditor/closeTargetEditor slettet.

            // 6. NUMPAD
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

// ─── Underkomponenter ───────────────────────────────────────────────────────

/** Index of a day's sticky header in the LazyColumn for keypad auto-scroll. */
private fun dayHeaderIndex(
    days: List<WorkoutDayDraft>,
    expandedDayId: Long?,
    targetDayId: Long
): Int {
    var index = 0
    index++ // program_name_input
    index++ // program_config
    days.forEachIndexed { i, day ->
        if (i > 0) index++ // day_spacer_${day.id}
        if (day.id == targetDayId) return index
        index++ // header_${day.id} — carries the column labels too when expanded
        if (expandedDayId == day.id) {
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
    dragHandleModifier: Modifier? = null,
    // BLD-07: Menu openness hoisted to identify origin row and avoid dimming it.
    isMenuOpen: Boolean = false,
    onMenuOpen: () -> Unit = {},
    onMenuDismiss: () -> Unit = {}
) {
    var showRenameDialog by rememberSaveable { mutableStateOf(false) }
    var renameText by remember(day.name) { mutableStateOf(day.name) }
    val haptic = LocalHapticFeedback.current
    IronLogGroupHeader(
        expanded = isExpanded,
        onClick = onToggle,
        horizontalPadding = ScreenPadding,
        dragHandleModifier = dragHandleModifier,
        // BLD-04: chevronTargetName distinguishes collapsed days for screen readers.
        chevronTargetName = day.name,
        content = {
            Column {
                RowTitle(text = day.name)
                val count = day.exercises.size
                RowSubtitle(text = "$count ${if (count == 1) "Exercise" else "Exercises"}")
            }
        },
        trailing = {
            // PB5: 8dp spacing on both sides of menu icon for balanced clearance.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clickable {
                            haptic.perform(TouchRole.TICK)
                            onAddExercise()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    // PB5: Secondary button recipe (tonal primaryContainer at 0.35 with outline border).
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Add,
                                "Add exercise to ${day.name}",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                Box {
                    RowTrailingIconButton(
                        onClick = onMenuOpen,
                        icon = Icons.Default.MoreVert,
                        contentDescription = "More options for ${day.name}"
                    )
                    DropdownMenu(
                        expanded = isMenuOpen,
                        onDismissRequest = onMenuDismiss,
                        border = MenuBorder
                    ) {
                        // BLD-02: Header names the day for clear context before action.
                        RowMenuHeader(day.name)
                        HorizontalDivider()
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
                                haptic.perform(TouchRole.TICK)
                                onMenuDismiss()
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
                                haptic.perform(TouchRole.REJECT)
                                onMenuDismiss()
                                onRemoveDay()
                            }
                        )
                    }
                }
            }
        }
    )
    if (showRenameDialog) {
        // P30: Auto-focus and keyboard confirm for single-handed rename flow.
        val renameFocus = remember { FocusRequester() }
        val commitRename = {
            if (renameText.isNotBlank()) {
                haptic.perform(TouchRole.COMMIT)
                onNameChange(renameText.trim())
            }
            showRenameDialog = false
        }
        LaunchedEffect(Unit) { renameFocus.requestFocus() }
        AlertDialog(
            onDismissRequest = {
                haptic.perform(TouchRole.TICK)
                showRenameDialog = false
            },
            title = {
                Text(
                    text = "Rename Day",
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() }
                )
            },
            text = {
                IronLogTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = { Text("Day Name") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { commitRename() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(renameFocus)
                )
            },
            confirmButton = {
                TextButton(
                    onClick = commitRename,
                    modifier = Modifier.heightIn(min = SecondaryActionHeight)
                ) {
                    Text("SAVE", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        haptic.perform(TouchRole.TICK)
                        showRenameDialog = false
                    },
                    modifier = Modifier.heightIn(min = SecondaryActionHeight)
                ) {
                    Text("CANCEL")
                }
            }
        )
    }
}


internal data class VolumeSummary(
    val rows: List<LedgerRow>,
    val trainingDays: Int, val restDays: Int, val rotationDays: Int,
    val totalPlannedSets: Int, val onTarget: Boolean, val teaser: String,
    // FUS-6 (fusionsplan §3 fase 2): Volume-rækkens værdi — sammendraget af det cockpittet
    // viser for samme uge (samme computeLedger-kilde). "baseline only" når intet er planlagt.
    val displayValue: String
)

/** FUS-10: Maps draft types to ProgramVolumeInputs and computes ledger via domain. */
internal fun buildVolumeSummary(
    days: List<WorkoutDayDraft>,
    rawBaselines: Map<MuscleGroup, Int>,
    hidden: Set<MuscleGroup>,
    restDaysRaw: Int,
    week: CycleWeek
): VolumeSummary {
    val inputs = ProgramVolumeInputs(
        // Tomme dage (endnu ingen øvelser) er ikke træningsdage — legacy talte
        // exercises.isNotEmpty(); domænet tæller !isRestDay. Filteret holder de to ens,
        // uden at misbruge restDaysInList (som ville vinde over restDaysPerRotation).
        days = days.filter { it.exercises.isNotEmpty() }.mapIndexed { i, d ->
            DayInput(d.id, d.name, i, isRestDay = false)
        },
        slots = days.flatMap { d -> d.exercises.map { s ->
            SlotInput(
                slotId = s.id, exerciseId = s.exerciseId, exerciseName = s.exerciseName,
                primaryMuscles = s.primaryMuscles,
                strategyJson = s.progressionStrategyJson, rpe = s.rpe,
                declaredSets = s.sets.toIntOrNull() ?: 0, dayId = d.id
            )
        } },
        restDaysPerRotation = restDaysRaw,
        blockType = week.block,
        weekInBlock = week.weekInBlock,
        hiddenMuscles = hidden
    )
    val ledger = PlannedVolumeCalculator.computeLedger(inputs, rawBaselines, week)
    // Visningstallene er arkets egne: "5 training + 3 rest" og teaseren. rotationDays kommer
    // fra de SAMME inputs som rotationsfaktoren — etiket og regnestykke kan ikke skride fra
    // hinanden (det gjorde de engang, og begge skærme var stille forkerte i samme retning).
    val trainingDays = inputs.trainingDaysPerRotation
    val rotationDays = RotationCalculator.rotationLength(
        trainingDays = trainingDays,
        restDaysPerRotation = restDaysRaw
    )
    val restDays = (rotationDays - trainingDays).coerceAtLeast(0)
    val totalPlanned = ledger.sumOf { it.planned }
    val alerts = ledger.filter { it.status != VolumeRowStatus.IN_BAND && it.planned > 0 }
    val notTrained = ledger.filter { it.planned == 0 }
    val onTarget = alerts.isEmpty() && notTrained.isEmpty()
    val teaser = buildString {
        append("$totalPlanned sets")
        when {
            alerts.isNotEmpty() -> append(" · ${alerts.size} off")
            notTrained.isNotEmpty() -> append(" · ${notTrained.size} not trained")
            else -> append(" · on target")
        }
    }
    return VolumeSummary(ledger, trainingDays, restDays, rotationDays, totalPlanned, onTarget, teaser,
        if (totalPlanned == 0) "0 sets · baseline only" else teaser)
}
