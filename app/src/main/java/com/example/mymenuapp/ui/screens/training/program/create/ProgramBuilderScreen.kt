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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import com.example.mymenuapp.ui.screens.training.log.MuscleTargetEditorSheet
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
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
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
import com.example.mymenuapp.domain.HardSetConstants
import com.example.mymenuapp.domain.ProgressionEngine
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.domain.RotationCalculator
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.nav.Screen
import com.example.mymenuapp.ui.components.IronLogTertiaryButton
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import androidx.compose.material.icons.filled.FitnessCenter
import com.example.mymenuapp.ui.components.EmptyStateCompact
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
import com.example.mymenuapp.ui.components.muscleShortCode
import com.example.mymenuapp.ui.components.rememberCollapsingFabExpandedState
import com.example.mymenuapp.ui.screens.training.log.ExerciseNotesSheet
import com.example.mymenuapp.ui.screens.training.log.ProgramPeriodization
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

// X1: `scrollAwareFadeEdges` and `horizontalFadeEdges` lived here as well as in
// `ui/components/FadeEdges.kt`, whose own comment says it was "promoteret hertil fra
// ProgramBuilderScreen ... så builder + library deler én implementation". That promotion copied
// the code and never deleted the original, so the app carried two implementations of one modifier
// with DIFFERENT defaults — 0.08 here, 0.14 there — and five call sites split between them by
// which import someone happened to write.
//
// It was not theoretical: a fix to the log screen's fade was written into the shared copy, which
// that screen did not use, and only the compiler caught it.
//
// This file never called either function. The three call sites that did — QuickExercisePickerSheet
// (two) and CustomProgressionBottomSheet (one) — now import the shared one and pass
// `fadeFraction = 0.08f` explicitly, so their rendering is unchanged to the pixel.

@Immutable
data class ActiveInputTarget(
    val dayId: Long,
    val slotId: Long,
    val field: SlotField,
    val isFirstKeystroke: Boolean = true
)

internal const val VOLUME_TOLERANCE_FACTOR = 0.20f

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
    val volumeMultiplier = uiState.blockType.weekConfig(uiState.weekInBlock).volumeMultiplier

    val volumeSummary =
        remember(
            uiState.days,
            uiState.muscleGroupTargets,
            uiState.hiddenMuscleGroups,
            uiState.restDaysPerRotation,
            uiState.blockType,
            uiState.weekInBlock
        ) {
            buildPlannedVolumeSummary(
                uiState.days,
                uiState.muscleGroupTargets,
                uiState.hiddenMuscleGroups,
                uiState.restDaysPerRotation,
                viewModel.jsonParser,
                volumeMultiplier
            )
        }

    val listState = rememberLazyListState()
    val fabExpanded by rememberCollapsingFabExpandedState(listState)

    // Arkene lukkes ved første scroll. De er ikke-kritiske paneler over en liste der stadig kan
    // scrolles bag dem, så et rul er i praksis "jeg vil videre" — og et halvt ark over en rullende
    // liste er hverken lukket eller åbent.
    //
    // Auto-sync-arket stod også på denne liste da ændringen blev skrevet på
    // `agents/projekt-visibility-check`. Det findes ikke mere: `modelsheet-program-builder` slettede
    // det. Havde grenen været merget frem for skrevet af på den nuværende top, var det blevet et
    // kald til en metode der ikke er der.
    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) {
            viewModel.onPeriodizationDismiss()
            viewModel.closePlannedVolumeSheet()
        }
    }
    val focusManager = LocalFocusManager.current
    val deleteConfirmDayId by viewModel.deleteConfirmDayId.collectAsState()
    var showActiveSaveConfirm by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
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
            viewModel.reorderDayByKey(fromDayId, toDayId)
        } else {
            val fromId = from.key as? Long ?: return@rememberReorderableLazyListState
            val toId = to.key as? Long ?: return@rememberReorderableLazyListState
            viewModel.reorderExerciseByKey(fromId, toId)
        }
    }

    val haptic = LocalHapticFeedback.current
    // BLD-07: hoisted out of DayHeader for the same reason FIX-P02-A hoisted the programme list's
    // — the day menu is 149dp wide, opens over the row BELOW its anchor, and its fill is
    // surfaceVariant, which measured 1.00:1 against the day band it lands on. Only the shadow told
    // the two apart, and the next day's "+" and "⋮" were left as half-controls the eye tries to
    // close and fails. Dimming needs the siblings to know the menu is open, and a day cannot see
    // its siblings.
    //
    // Screen-level `remember`, never the ViewModel: a menu's openness is transient view state and
    // must die with this composition rather than survive in a holder that also owns the programme.
    var openDayMenuId by remember { mutableStateOf<Long?>(null) }
    val anyDayMenuOpen = openDayMenuId != null
    val canUndo by viewModel.canUndo.collectAsStateWithLifecycle()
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

    // The save confirmation used to carry an UNDO action held open for ten seconds. The haptic
    // already says the write landed, and a ten-second bar over the builder is a long interruption
    // to confirm something the user just asked for. Plain confirmation, short duration.
    //
    // undoLastSave() and its snapshot are deliberately left in the ViewModel: the coming autosave
    // needs a rollback path, and this is it. Nothing else reaches it right now.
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

    if (showActiveSaveConfirm) {
        // destructive = false: this one already used a plain SAVE rather than an error-tinted
        // label, because saving a programme destroys nothing — the body says so outright.
        IronLogConfirmDialog(
            title = "Save changes to active program?",
            body = "Logged sets remain unchanged.",
            confirmLabel = "SAVE",
            onConfirm = {
                showActiveSaveConfirm = false
                viewModel.saveProgramFinal()
            },
            onDismiss = { showActiveSaveConfirm = false },
            destructive = false
        )
    }

    if (deleteConfirmDayId != null) {
        // BLD-02: the dialog is the last checkpoint before the day and its exercises are gone, and
        // it named nothing. The menu that led here closes on the tap, so by this point there was no
        // trace of WHICH day — in a programme with "Upper 1", "Upper 2" and "Upper 3", three of
        // which hold six exercises each. Same lookup as the programme list's delete dialog (P-01).
        val deleteDayName = uiState.days
            .find { it.id == deleteConfirmDayId }
            ?.name ?: "this day"
        IronLogConfirmDialog(
            title = "Delete Day?",
            body = "Delete \"$deleteDayName\" and all exercises?",
            confirmLabel = "DELETE",
            onConfirm = { viewModel.confirmDeleteDay() },
            onDismiss = { viewModel.cancelDeleteDay() }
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
            // BLD-06: the order was `isDirty` first, then `lastSavedText`. Autosave sets
            // "Saving…" while `isDirty` is still true and only clears the flag once the write has
            // landed, so the first branch always won and the "Saving…" state could never reach the
            // screen. The subtitle went straight from "Unsaved" to "Saved 07:24", and the one
            // moment the lifter has a reason to ask — the second or two where the write is in
            // flight — was the one moment nothing said anything.
            //
            // "Saving…" now takes precedence over "Unsaved", because it is strictly more
            // informative: it says unsaved AND says something is being done about it. Everything
            // else keeps its old order.
            //
            // Note for the audit trail: BLD-06 was written as "autosave is invisible", and that
            // was too strong — this subtitle already existed and already showed "Saved HH:mm".
            // What was actually broken is narrower and is what is fixed here.
            val topSubtitle = buildString {
                append(modeLabel)
                when {
                    uiState.lastSavedText == SavingLabel -> append(" · $SavingLabel")
                    uiState.isEditMode && uiState.isDirty -> append(" · Unsaved")
                    uiState.lastSavedText.isNotEmpty() -> append(" · ${uiState.lastSavedText}")
                }
            }
            CompactIndustrialTopBar(
                title = "PROGRAM BUILDER",
                subtitle = topSubtitle,
                // #4 (audit): status subtitle is metadata, not an action — neutral, not primary.
                subtitleColor = MaterialTheme.colorScheme.onSurfaceVariant,
                onBack = { viewModel.flushPendingSave(); onBack() },
                actions = {
                    if (canUndo) {
                        IconButton(
                            onClick = {
                                haptic.perform(TouchRole.COMMIT)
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
            // Hidden while a day is open. Expanded, the screen is a dense table and the FAB
            // floats over a whole row of it — sets, weight and RPE for one exercise, gone. What
            // it would save is already being saved: every edit runs through triggerAutoSave, and
            // BACK flushes anything still inside the debounce window. Collapsing the day brings
            // it back. The numpad already hid it on the same reasoning.
            //
            // PB1: and hidden when there is nothing to write. This screen autosaves, so for a
            // programme that already exists and is clean the button achieves nothing — its own
            // comment calls it "just write it now" — while the subtitle beside it says the work
            // is saved. A screen that says "saved" and offers a "save" button asks the user to
            // decide which one is lying.
            //
            // It still shows for a programme that has never been committed: autosave writes
            // those as a DRAFT, and only saveProgramFinal clears isDraft, so there the button is
            // the whole point. It also shows for an untouched new programme with no name yet —
            // that is the path where tapping it explains which half is missing.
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
                                    viewModel.saveProgramFinal()
                                }
                            }
                            // canSave is name-present AND at-least-one-day. Failing it used to
                            // return here in silence, on a FAB that still looked live — and the
                            // inline validation text sits at the very top and the very bottom of
                            // a list that is by then scrolled well past both. Say which half is
                            // missing instead; a new program that has not been touched yet is
                            // not even dirty, so neither inline message is on screen at all.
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

                    // PB9: one presentation, not two. The same field was drawn two ways —
                    // creating a programme got a titled card and an IronLogTextField with a
                    // placeholder; editing one got a TITLELESS card wrapping a raw
                    // BasicTextField at headlineMedium. The edit path is the one seen on almost
                    // every visit, and it was the one with no label, no placeholder, no border
                    // and no cursor until touched: a heading that happened to be typeable.
                    // Reported as looking "lidt tilfældigt", which is exactly what an unlabelled
                    // 28sp field in an untitled box is.
                    //
                    // It was also the app's only hand-rolled text input. Round 4 checked for raw
                    // OutlinedTextField and found none — this is a BasicTextField, so it sat
                    // just outside that sweep. Fourth time a grep's edge hid something.
                    //
                    // The create-mode treatment was already right, so both modes use it now.
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = ScreenPadding, vertical = 8.dp)
                    ) {
                        BasicTextField(
                            value = uiState.programName,
                            onValueChange = viewModel::onProgramNameChange,
                            textStyle = MaterialTheme.typography.headlineLarge.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { if (!it.isFocused) viewModel.onNameEditEnd() },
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
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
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
                        // PB8: this row now says what it IS. It was the only one of the five
                        // without a label — "INT · Wk 2" with no word for what that configures —
                        // and it carried two icon+value pairs where every sibling carries one
                        // label. The block name is spelled out rather than abbreviated now that
                        // there is room: "INT" was a compression forced by the old layout.
                        IronLogSettingRow(
                            icon = Icons.Default.Timeline,
                            label = "Periodization",
                            subtitle = "${uiState.blockType.displayName} · Wk ${uiState.weekInBlock}",
                            onClick = { viewModel.onPeriodizationEditClick() }
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val volStr = String.format(Locale.US, "×%.2f", weekConfig.volumeMultiplier)
                                Text(
                                    text = "RPE ${weekConfig.baseRpe} · Volume $volStr",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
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
                            onClick = { viewModel.onToggleAutoSync(!uiState.autoSyncTargets) }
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

                        IronLogSettingRow(
                            icon = Icons.Default.CalendarMonth,
                            label = "Rotation length",
                            // PB8: bodySmall like every other subtitle. It was labelSmall, which
                            // is JetBrains Mono — a sentence about a setting, set in the number
                            // font, directly above a sentence set in Inter.
                            subtitle = "${volumeSummary.trainingDays} training + ${volumeSummary.restDays} rest"
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { viewModel.setRestDaysPerRotation(volumeSummary.restDays - 1) },
                                    enabled = volumeSummary.restDays > 0,
                                    modifier = Modifier.size(48.dp)
                                ) { Icon(Icons.Default.Remove, "Shorter rotation", modifier = Modifier.size(20.dp)) }
                                Text(
                                    "${volumeSummary.rotationDays}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.width(32.dp),
                                    textAlign = TextAlign.Center
                                )
                                IconButton(
                                    onClick = { viewModel.setRestDaysPerRotation(volumeSummary.restDays + 1) },
                                    enabled = volumeSummary.restDays < 7,
                                    modifier = Modifier.size(48.dp)
                                ) { Icon(Icons.Default.Add, "Longer rotation", modifier = Modifier.size(20.dp)) }
                            }
                        }

                        // 1dp, not 0.5dp: a half-dp line is sub-pixel on this device and
                        // antialiases into the background, so it renders fainter than the token
                        // says. See DividerHairline in Theme.kt.
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )

                        // Row 4 — weekly targets. Reachable here because this is where "am I
                        // hitting my targets" is the live question, and the builder used to
                        // answer it by printing directions to another screen. The subtitle says
                        // they are global on purpose: MuscleGroupTarget is keyed on the muscle
                        // alone, so editing one changes what EVERY program is measured against,
                        // and it saves immediately rather than waiting for Save Program.
                        IronLogSettingRow(
                            icon = Icons.Default.Tune,
                            label = "Weekly targets",
                            subtitle = "All programs · saved immediately",
                            onClick = { viewModel.openTargetEditor() }
                        ) {
                            Icon(
                                Icons.Default.ChevronRight,
                                null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // 1dp, not 0.5dp: a half-dp line is sub-pixel on this device and
                        // antialiases into the background, so it renders fainter than the token
                        // says. See DividerHairline in Theme.kt.
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )

                        // Row 5 — planned volume per muscle
                        IronLogSettingRow(
                            icon = Icons.Default.BarChart,
                            label = "Planned Volume",
                            onClick = { viewModel.openPlannedVolumeSheet() }
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (volumeSummary.onTarget) Icons.Default.Check else Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = if (volumeSummary.onTarget) MaterialTheme.colorScheme.onSurfaceVariant else signalPalette(SignalRole.WARNING).onTint,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = volumeSummary.teaser,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (volumeSummary.onTarget) MaterialTheme.colorScheme.onSurfaceVariant else signalPalette(SignalRole.WARNING).onTint,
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

                // The "You're editing the active program" banner lived here. Removed: it cost
                // four lines above the fold on every visit to say something the top bar already
                // says with two words ("Editing Active Program"), and the save dialog repeats
                // the consequence at the moment it actually matters.

                uiState.days.forEachIndexed { index, day ->
                    if (index > 0) {
                        item(key = "day_spacer_${day.id}") {
                            Spacer(modifier = Modifier.height(2.dp))
                        }
                    }

                    stickyHeader(key = "header_${day.id}") {
                        // The column labels are part of THIS item rather than a sticky header of
                        // their own. Two consecutive stickyHeaders do not both pin — the second
                        // evicts the first — so scrolling down into a day's exercises left
                        // "Exercise Sets Reps Kg RPE" alone at the top of the screen with nothing
                        // saying which day it belonged to. Across five days of six exercises that
                        // is the one thing on the screen that cannot be inferred from what is
                        // still visible.
                        //
                        // They SHARE the item but not the colour. This Surface is the day head's
                        // band; `TableHeader` paints its own `background` over it, because the
                        // labels describe the rows below rather than the day above, and giving
                        // them the day's colour attached them to the wrong thing. Owner's call,
                        // 2026-08-13. Both fills stay opaque — that is what stops the rows
                        // scrolling underneath from showing through a pinned header.
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            // Only the expanded day gets the lift, because only it has rows of
                            // its own passing underneath. Without it the clipped first row read
                            // as truncated text rather than as content sliding under a header.
                            // A shadow on every collapsed day head would just be noise.
                            shadowElevation = if (uiState.expandedDayId == day.id) 3.dp else 0.dp,
                            // BLD-07: every day head except the one carrying the menu steps back to
                            // ground. The origin keeps its full rendering — that is its marking,
                            // the same rule as AC3 on the programme list.
                            modifier = Modifier.menuScrim(
                                anyDayMenuOpen && openDayMenuId != day.id
                            )
                        ) {
                            Column {
                                ReorderableItem(reorderableState, key = "header_${day.id}") { isDragging ->
                                    val haptic = LocalHapticFeedback.current
                                    LaunchedEffect(isDragging) {
                                        if (isDragging) {
                                            haptic.perform(TouchRole.GRAB)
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
                                            isMenuOpen = openDayMenuId == day.id,
                                            onMenuOpen = { openDayMenuId = day.id },
                                            onMenuDismiss = { openDayMenuId = null },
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
                                if (uiState.expandedDayId == day.id) {
                                    TableHeader()
                                }
                            }
                        }
                    }

                    if (uiState.expandedDayId == day.id) {
                        items(day.exercises, key = { it.id }) { slot ->
                            // Dimming an RPE says "this one is the same as all the others", which
                            // needs others to be the same as. `distinct().size <= 1` was also true
                            // of a day holding a single exercise, so its only RPE — the one number
                            // there was no agreement to fade into — rendered in onSurfaceVariant
                            // and read as disabled.
                            val uniformRpe by remember(day.exercises) {
                                derivedStateOf {
                                    day.exercises.size > 1 &&
                                            day.exercises.map { it.rpe }.distinct().size == 1
                                }
                            }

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
                                        haptic.perform(TouchRole.GRAB)
                                    }
                                }
                                val elevation by animateDpAsState(
                                    if (isDragging) 4.dp else 0.dp,
                                    label = "drag_elev"
                                )

                                Surface(
                                    // BLD-07: an exercise row is never the menu's origin — the day
                                    // menu belongs to a header — so every one of them dims whenever
                                    // any day menu is open. These are the rows the menu actually
                                    // lands on when the expanded day is the one being menued.
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuScrim(anyDayMenuOpen),
                                    shadowElevation = elevation,
                                    color = if (isDragging) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
                                ) {
                                    ExerciseGridRow(
                                        slot = slot,
                                        dayId = day.id,
                                        jsonParser = viewModel.jsonParser,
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
                                        onFetchHistoryNotes = { exId: Long ->
                                            viewModel.getPreviousNotesForExercise(exId)
                                        }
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
            if (uiState.showTargetEditor) {
                // The logging screen's editor, reused as-is. Targets are global, so there is
                // nothing program-specific to configure here.
                MuscleTargetEditorSheet(
                    currentBaselines = uiState.muscleGroupTargetBaselines,
                    hiddenMuscles = uiState.hiddenMuscleGroups,
                    activeBlock = uiState.blockType,
                    volumeMultiplier = volumeMultiplier,
                    onDismiss = { viewModel.closeTargetEditor() },
                    onSaveTargets = { targets -> viewModel.saveMuscleGroupTargets(targets) },
                    onToggleVisibility = { muscle -> viewModel.toggleMuscleVisibility(muscle) }
                )
            }

            if (uiState.showPlannedVolumeSheet) {
                PlannedVolumeSheet(
                    summary = volumeSummary,
                    isAuto = uiState.restDaysPerRotation < 0,
                    onRestDaysChange = { viewModel.setRestDaysPerRotation(it) },
                    onAutoReset = { viewModel.setRestDaysPerRotation(-1) },
                    onDismiss = { viewModel.closePlannedVolumeSheet() }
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

/**
 * Index of a day's sticky header in the LazyColumn above, so a numpad tap can scroll the row it
 * is editing into view.
 *
 * Every item this counts must exist in that LazyColumn and in the same order. Two here did not:
 * an active-program banner that had since been deleted, and a per-day `cell_hint` that was never
 * emitted at all. Each added one to the index, so editing the active program — or any day below
 * an expanded one — scrolled past the day being edited rather than to it.
 */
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
    // BLD-07: the menu's openness is hoisted to the screen, because dimming the OTHER elements
    // requires them to know about it and a day cannot see its siblings. Same shape as the
    // programme list's FIX-P02-A: a `Long?` rather than a per-row `Boolean`, so the id also
    // identifies the origin row — the one element that must NOT be dimmed.
    isMenuOpen: Boolean = false,
    onMenuOpen: () -> Unit = {},
    onMenuDismiss: () -> Unit = {}
) {
    var showRenameDialog by rememberSaveable { mutableStateOf(false) }
    var renameText by remember(day.name) { mutableStateOf(day.name) }
    IronLogGroupHeader(
        expanded = isExpanded,
        onClick = onToggle,
        horizontalPadding = ScreenPadding,
        dragHandleModifier = dragHandleModifier,
        // BLD-04: the chevron is not the click target — the row is — so its description is the
        // only thing distinguishing five collapsed days from one another for a screen reader.
        chevronTargetName = day.name,
        content = {
            Column {
                RowTitle(text = day.name)
                val count = day.exercises.size
                RowSubtitle(text = "$count ${if (count == 1) "Exercise" else "Exercises"}")
            }
        },
        trailing = {
            // PB5: the gap was 16dp here and 4dp on the other side of "⋮" (IronLogRow adds that
            // one before the chevron). The original 16dp was slip-protection for the menu — but
            // it sat on only ONE of the menu's two neighbours, and the unprotected side was the
            // chevron, which is the control tapped most often on this row. 8dp both sides gives
            // the destructive control equal clearance and lets the three read as one cluster.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clickable { onAddExercise() },
                    contentAlignment = Alignment.Center
                ) {
                    // PB5: was a solid `primary` CIRCLE — reported from the phone as looking
                    // "off" against the rest of the app, and it measured that way too.
                    //
                    // Every other CircleShape in this app is a STATE indicator: the radio dot in
                    // both exercise pickers, the analytics legend dot, the set toggle's unchecked
                    // ring. Circles meant "state". This one was the only circle that was an
                    // action, so it borrowed the one shape the app had already spent, and it
                    // borrowed a mini-FAB's silhouette while sitting inside a list row.
                    //
                    // It was also the loudest thing on the screen: solid primary, repeated once
                    // per day, while the screen's actual commit action is a NEUTRAL grey FAB.
                    // Adding one exercise out-shouted saving the programme, five times over.
                    //
                    // Now the app's own secondary tier, in icon form — the same measured recipe
                    // as IronLogSecondaryButton (tonal primaryContainer at 0.35 with a primary
                    // border at 0.7). A plain tonal fill was tried first and rejected: it
                    // measures 1.11:1 against the row in light and 1.32:1 in dark, so the
                    // boundary would have been invisible. LX18 hit exactly this on the numpad
                    // keys and answered it the same way — the border is what carries the edge.
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Add,
                                // BLD-04: five identical "Add exercise" in the list, one per day.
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
                        // BLD-04: five of these on one screen, previously all "More options".
                        contentDescription = "More options for ${day.name}"
                    )
                    DropdownMenu(
                        expanded = isMenuOpen,
                        onDismissRequest = onMenuDismiss,
                        // BLD-10: in dark the menu's own edge against the scrimmed ground was
                        // 1.18:1 — the scrim has no luminance left to take on near-black rows.
                        // Null in light, where BLD-07 already got it to 3.60:1.
                        border = MenuBorder
                    ) {
                        // BLD-02: the menu names the day it belongs to. It holds Delete Day, and
                        // the menu opens BELOW its row and over the next one — so at the moment of
                        // choosing, the row that owns it is not necessarily what the eye is on.
                        // Same primitive and same reasoning as P-01 on the programme list; this
                        // menu was built from the same parts and never got the fix.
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
        // P30: the app's OTHER rename dialog (Rename Program) opens with the field focused
        // and submits on the keyboard's confirm key, with a comment explaining that it is so
        // the dialog can be finished one-handed without moving the thumb. This one is the same
        // gesture on the same kind of object and had neither, so the same action behaved
        // differently depending on which screen you renamed from.
        val renameFocus = remember { FocusRequester() }
        val commitRename = {
            if (renameText.isNotBlank()) onNameChange(renameText.trim())
            showRenameDialog = false
        }
        LaunchedEffect(Unit) { renameFocus.requestFocus() }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Rename Day", fontWeight = FontWeight.Bold) },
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
                TextButton(onClick = commitRename) {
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

/**
 * PB6: the grid's five columns, scaled with the type scale.
 *
 * These were flat dp, and the grid is the densest thing in the app — four numeric columns and
 * a menu inside one row. At font_scale 1.30 the 50dp Kg column could not hold "137.5", so it
 * wrapped, and because the row is a fixed height the number came out as "137." above a lone
 * "5". A weight broken across two lines is not a truncated weight; it is a DIFFERENT weight,
 * and 137 is a plausible one. The headers went with it: "Sets" and "Reps" broke to "Set/s"
 * and "Rep/s" — the same mid-word break `IndustrialStepper` documents from its own history
 * ("Rep / s", "Bac / kof / fs").
 *
 * Same remedy as LX17 gave the date strip: multiply by `fontScale`, and floor at the original
 * value so scaling type DOWN never narrows the columns below what they were designed for.
 * The widths stay a single source for the header row and the data rows, which is why the two
 * cannot drift apart while this is fixed.
 */
// BLD-05: half the gap between two neighbouring cell hit rects. 4dp each side gives the 8dp of
// separation Fitts asks for between adjacent targets, and it is taken from the touch area only —
// the drawn column keeps its full width. See the reasoning in GridCell.
private val CellTouchInset = 4.dp

/**
 * Column ORDER is **Sets · Kg · Reps · RPE**, and it is not free to change.
 *
 * It matches the log screen's set grid, whose header reads `SET · KG · REPS · RPE`
 * (`WorkoutSessionComponents.kt`, see `COL_WEIGHT_SET`). Until 2026-08-13 this screen ran
 * Sets · Reps · Kg · RPE — the middle two the other way round — so a lifter planned "8 reps at
 * 100 kg" in one column order and logged it in the opposite one. Magnitude usually tells the two
 * apart; at 10 kg for 10 reps it does not.
 *
 * Both files carry a careful note saying their column spec is "one source, so header and rows
 * cannot drift". Both were right inside their own screen, and neither looked at the other. If you
 * change the order here, change it there in the same commit.
 *
 * The WIDTHS are deliberately NOT shared with that screen: the log grid is proportional weights
 * over the available width, this one is fixed dp scaled by fontScale. Two sizing models, one
 * order. Unifying the sizing is a bigger change and is not what the order fix bought.
 */
private val SetsColWidthBase = 30.dp
private val RepsColWidthBase = 30.dp
private val KgColWidthBase = 50.dp
private val RpeColWidthBase = 34.dp
private val TrailingMenuWidthBase = 38.dp

private data class GridColumnWidths(
    val sets: Dp, val reps: Dp, val kg: Dp, val rpe: Dp, val menu: Dp
)

@Composable
private fun gridColumnWidths(): GridColumnWidths {
    val scale = LocalDensity.current.fontScale
    fun scaled(base: Dp) = (base * scale).coerceAtLeast(base)
    return GridColumnWidths(
        sets = scaled(SetsColWidthBase),
        reps = scaled(RepsColWidthBase),
        kg = scaled(KgColWidthBase),
        rpe = scaled(RpeColWidthBase),
        menu = scaled(TrailingMenuWidthBase)
    )
}

/**
 * The grid's column labels.
 *
 * Painted on `background` — the colour the exercise rows below already stand on, since
 * `IronLogRow` at `RowEmphasis.Normal` is transparent. The labels belong to the table, not to the
 * day head above them, and until 2026-08-13 they shared the day head's `surfaceVariant` band and
 * read as part of it.
 *
 * The fill is not decoration and must not become `Color.Transparent` to "match the rows"
 * literally: this row is pinned, and the exercise rows scroll underneath it. See the note at the
 * `stickyHeader` call site. Background before padding, so the fill spans the full width rather
 * than stopping at the text.
 */
@Composable
fun TableHeader() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(32.dp)
            .background(MaterialTheme.colorScheme.background)
            .padding(start = ScreenPadding, end = RowPaddingCompact),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val cols = gridColumnWidths()
        Text(
            "Exercise",
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            "Sets",
            modifier = Modifier.width(cols.sets),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelSmall
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            "Kg",
            modifier = Modifier.width(cols.kg),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelSmall
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            "Reps",
            modifier = Modifier.width(cols.reps),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelSmall
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            "RPE",
            modifier = Modifier.width(cols.rpe),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelSmall
        )
        Spacer(modifier = Modifier.width(cols.menu))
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
    dimRpe: Boolean = false,
    onCellTap: (SlotField) -> Unit,
    onSwipeStep: (SlotField, Int) -> Unit,
    onUpdatePreset: (ProgressionPreset) -> Unit,
    onRemove: () -> Unit,
    onSaveCustom: (dayId: Long, slotId: Long, json: String, rpe: String, reps: String, increment: Float) -> Unit,
    onSaveNotes: (String?) -> Unit,
    onFetchHistoryNotes: suspend (Long) -> List<Pair<String, String>> = { emptyList() }
) {
    var showRowMenu by remember { mutableStateOf(false) }
    var showStrategySheet by rememberSaveable { mutableStateOf(false) }
    var showCustomConfig by rememberSaveable { mutableStateOf(false) }
    var showDeleteConfirm by rememberSaveable { mutableStateOf(false) }
    var showNotesDialog by rememberSaveable { mutableStateOf(false) }
    var notesText by rememberSaveable { mutableStateOf("") }
    val haptic = LocalHapticFeedback.current

    val preset = slot.progressionPreset
    val progressionIcon = when (preset) {
        ProgressionPreset.BLOCK_DEFAULT -> Icons.Default.Link
        ProgressionPreset.HIT_STANDARD -> Icons.Default.FlashOn
        // PB3: TrendingFlat, not Remove. The minus glyph already means "decrease" on every
        // stepper in the app and "delete set" on the log screen since LX14 — two actions. Using
        // it for a CATEGORY made three meanings for one shape. A flat arrow says "unchanged",
        // which is what straight sets are, and the icon is already in use here.
        ProgressionPreset.STRAIGHT_SETS -> Icons.AutoMirrored.Filled.TrendingFlat
        ProgressionPreset.NONE -> Icons.Default.Edit
        ProgressionPreset.CUSTOM -> Icons.Default.Settings
    }
    // A slot with back-offs gets exactly one top set plus the strategy's back-offs, so its Sets
    // value is derived, not chosen. Locking the cell is the visible half of that; the ViewModel
    // keeps the stored number in step whenever the strategy is rewritten.
    val backoffStrategy = remember(slot.progressionStrategyJson) {
        slot.progressionStrategyJson
            ?.let { runCatching { jsonParser.decodeFromString<ProgressionStrategy>(it) }.getOrNull() }
            ?.takeIf { ProgressionEngine.producesBackoffs(it) } as? ProgressionStrategy.RpeAuto
    }
    val setsOwnedByStrategy = backoffStrategy != null
    var showSetsInfo by rememberSaveable { mutableStateOf(false) }

    if (showSetsInfo && backoffStrategy != null) {
        BackoffSetsInfoDialog(
            strategy = backoffStrategy,
            topWeight = slot.weight.toDoubleOrNull(),
            topRpe = slot.rpe.toFloatOrNull() ?: backoffStrategy.targetRpe,
            topReps = slot.reps,
            onDismiss = { showSetsInfo = false }
        )
    }

    val progressionLabel = when (preset) {
        ProgressionPreset.BLOCK_DEFAULT -> "Block Sync"
        ProgressionPreset.HIT_STANDARD -> "HIT Standard"
        ProgressionPreset.STRAIGHT_SETS -> "Straight Sets"
        ProgressionPreset.NONE -> "Manual"
        ProgressionPreset.CUSTOM -> "Custom"
    }

    // PB6: same widths the header row reads, so the two cannot drift apart.
    val cols = gridColumnWidths()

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
                modifier = Modifier.width(cols.sets),
                onClick = {
                    if (setsOwnedByStrategy) showSetsInfo = true else onCellTap(SlotField.SETS)
                },
                onSwipeStep = { delta -> onSwipeStep(SlotField.SETS, delta) },
                locked = setsOwnedByStrategy,
                marker = if (setsOwnedByStrategy) "*" else null)
            Spacer(Modifier.width(4.dp))
            GridCell(
                value = slot.weight.ifEmpty { "-" },
                isFocused = isFocused && focusField == SlotField.WEIGHT,
                modifier = Modifier.width(cols.kg),
                onClick = { onCellTap(SlotField.WEIGHT) },
                placeholderStyle = slot.weight.isEmpty(),
                onSwipeStep = { delta -> onSwipeStep(SlotField.WEIGHT, delta) })
            Spacer(Modifier.width(4.dp))

            GridCell(
                value = slot.reps,
                isFocused = isFocused && focusField == SlotField.REPS,
                modifier = Modifier.width(cols.reps),
                onClick = { onCellTap(SlotField.REPS) },
                onSwipeStep = { delta -> onSwipeStep(SlotField.REPS, delta) })
            Spacer(Modifier.width(4.dp))
            GridCell(
                value = slot.rpe,
                isFocused = isFocused && focusField == SlotField.RPE,
                modifier = Modifier.width(cols.rpe),
                onClick = { onCellTap(SlotField.RPE) },
                dimmed = dimRpe,
                onSwipeStep = { delta -> onSwipeStep(SlotField.RPE, delta) })

            Box(Modifier.width(cols.menu), contentAlignment = Alignment.Center) {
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
                    // BLD-04: 29 of these in one programme, all announcing the same two words.
                    contentDescription = "More options for ${slot.exerciseName}"
                )

                DropdownMenu(expanded = showRowMenu, onDismissRequest = { showRowMenu = false }) {
                    DropdownMenuItem(
                        text = { Text("Progression Strategy…") },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Tune,
                                null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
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
                        onClick = {
                            showRowMenu = false
                            notesText = slot.notes.orEmpty()
                            showNotesDialog = true
                        }
                    )
                    HorizontalDivider()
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
                        onClick = { showRowMenu = false; showDeleteConfirm = true }
                    )
                }
            }
        }
    ) {
        val subText = slot.brand?.takeIf { it.isNotBlank() }
            ?: slot.equipment?.takeIf { it.isNotBlank() }?.lowercase()
                ?.replaceFirstChar { it.uppercase(Locale.ENGLISH) }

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
            stackRoundWarning(
                slot.weight,
                slot.equipment,
                slot.preferredIncrementKg
            )?.let { label ->
                StackRoundChip(label = label)
            }
        }
    }

    if (showDeleteConfirm) {
        IronLogConfirmDialog(
            title = "Delete Exercise?",
            body = "Remove ${slot.exerciseName} from this day?",
            confirmLabel = "DELETE",
            onConfirm = {
                showDeleteConfirm = false
                onRemove()
            },
            onDismiss = { showDeleteConfirm = false }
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

/**
 * Explains a Sets cell the row does not own.
 *
 * The back-off figures come from [ProgressionEngine.calculatePreviewBackoffs] rather than being
 * re-derived here, so this cannot drift from what the session will actually generate — which is
 * the whole failure mode the locked cell exists to prevent.
 */
@Composable
private fun BackoffSetsInfoDialog(
    strategy: ProgressionStrategy.RpeAuto,
    topWeight: Double?,
    topRpe: Float,
    topReps: String,
    onDismiss: () -> Unit
) {
    val backoffs = remember(strategy, topWeight, topRpe) {
        if (topWeight != null && topWeight > 0.0) {
            ProgressionEngine.calculatePreviewBackoffs(
                topWeight = topWeight,
                topRpe = topRpe,
                strategy = strategy
            )
        } else emptyList()
    }
    val count = backoffs.size.takeIf { it > 0 } ?: strategy.backoffSetCount
    val percent = (strategy.backoffPercentage * 100).roundToInt()

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
        title = { Text("Back-off sets", style = MaterialTheme.typography.titleSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (backoffs.isEmpty()) {
                    // No top weight set yet, so the engine has nothing to scale from.
                    Text(
                        "$count × $percent% of the top set",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = DataFontFamily,
                            fontFeatureSettings = "tnum"
                        )
                    )
                } else {
                    // The top set is listed first. This dialog is reached by tapping a Sets cell
                    // reading "1", and it used to answer with the back-offs alone — so the number
                    // the lifter tapped to ask about was the one line missing. Sets is the count
                    // of top sets; the total is what actually gets trained, and what Planned
                    // Volume counts.
                    if (topWeight != null && topWeight > 0.0) {
                        Text(
                            "Top set   ${formatWeight(topWeight)} kg × $topReps @ $topRpe",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = DataFontFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    backoffs.forEach {
                        Text(
                            "Back-off  ${formatWeight(it.weight)} kg × ${it.reps} @ ${it.rpe}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = DataFontFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Total volume: 1 top set + ${backoffs.size} back-offs (${backoffs.size + 1} sets total).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    )
}

@Composable
fun GridCell(
    value: String,
    isFocused: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onSwipeStep: ((Int) -> Unit)? = null,
    placeholderStyle: Boolean = false,
    dimmed: Boolean = false,
    /**
     * The cell shows a number this screen does not own. Swipe-step is dropped so the cell cannot
     * accept an edit it would silently discard; the tap stays live and is expected to explain the
     * number instead of editing it.
     */
    locked: Boolean = false,
    /** Small superscript hint that the value is derived — carries the tap affordance. */
    marker: String? = null
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val dragStepThresholdPx = with(density) { 35.dp.toPx() }
    var totalDrag by remember { mutableFloatStateOf(0f) }
    var lastStep by remember { mutableIntStateOf(0) }
    var isDragging by remember { mutableStateOf(false) }
    val updatedOnSwipeStep by rememberUpdatedState(onSwipeStep)
    Box(
        modifier = modifier
            .height(48.dp)
            .background(
                if (isFocused) MaterialTheme.colorScheme.primary.copy(alpha = HighlightAlpha)
                else Color.Transparent,
                MaterialTheme.shapes.small
            ),
        contentAlignment = Alignment.Center
    ) {
        // BLD-05: the four editable columns measured 34, 43, 47 and 41dp wide with ZERO gap
        // between their hit rects — [498|592|710|840|952|1080] in the dump — so a thumb that lands
        // 2dp off edits the neighbouring field of the user's programme instead.
        //
        // The obvious fix is wider columns, and it is not available: the row is 393dp, the exercise
        // name takes 174dp, and the five targets take the remaining 212dp. Five 48dp targets need
        // 240dp. The owner has also ruled column widths and type sizes out of bounds entirely
        // (handoff 1b) — they are the one thing on this screen with no slack.
        //
        // So the separation is bought from the TOUCH area instead: this layer sits ON TOP of the
        // number, matches the cell, and insets its interactive modifiers by 4dp on each side. That
        // puts 8dp between two neighbouring hit rects while the drawn column, its focus fill and
        // its number stay exactly where they were — nothing measured in the handoff's section 2.2
        // moves.
        //
        // A layer rather than padding on the Box itself, which was tried first and reverted: the
        // Box's padding also squeezes its CONTENT, and a 50dp Kg column holding "137.5" has no 8dp
        // to give. PB6 documents what that costs — the number breaks to "137." over "5", and 137
        // is a plausible weight. The one thing this fix must not do is change a number.
        //
        // The trade is worth naming: each target loses 8dp of width, so a tap in the 4dp gutter now
        // hits nothing. That is the cheaper failure — a tap that does nothing costs one more tap; a
        // tap in the neighbour writes a wrong number into the programme and only says so later, on
        // the platform.
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(horizontal = CellTouchInset)
                .clickable {
                    // Guard: ignore click if a drag gesture was just active.
                    // Prevents accidental cell-open after swipe-step.
                    if (!isDragging) onClick()
                }
                // PB4: a locked cell looks like the others and does not behave like them — the
                // asterisk is 10sp superscript and its meaning lives only inside the dialog the tap
                // opens, so the user has to guess there is something to tap in order to be told
                // why. A screen reader got neither: no description at all. Same half-fix as P24
                // gave the steppers — the cheap half, which is saying what the control is.
                .semantics {
                    contentDescription = if (locked) {
                        "$value sets, set by the progression strategy. Opens an explanation."
                    } else {
                        "$value, editable"
                    }
                }
                .pointerInput(locked) {
                    if (locked) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = {
                                onClick()
                            },
                            onDrag = { change, _ ->
                                change.consume()
                            }
                        )
                        return@pointerInput
                    }
                    if (updatedOnSwipeStep == null) return@pointerInput
                    detectDragGesturesAfterLongPress(
                        onDragStart = {
                            haptic.perform(TouchRole.GRAB)
                            totalDrag = 0f
                            lastStep = 0
                            isDragging = true
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            totalDrag += dragAmount.y
                            val steps = (-totalDrag / dragStepThresholdPx).toInt()
                            if (steps != lastStep) {
                                val delta = steps - lastStep
                                lastStep = steps
                                updatedOnSwipeStep?.invoke(delta)
                                haptic.perform(TouchRole.TICK)
                            }
                        },
                        onDragEnd = { isDragging = false },
                        onDragCancel = { isDragging = false }
                    )
                }
        )
        val markerColor = MaterialTheme.colorScheme.primary
        Text(
            text = buildAnnotatedString {
                append(value)
                if (marker != null) {
                    withStyle(
                        SpanStyle(
                            color = markerColor,
                            // design-rules:allow K13-fontsize — a superscript marker inside a
                            // SpanStyle, not a text tier. It sizes against the glyph it hangs
                            // off, so it has no meaning outside this buildAnnotatedString and
                            // a token in Theme.kt would be a tier nothing else can ever use.
                            fontSize = 10.sp,
                            baselineShift = BaselineShift.Superscript
                        )
                    ) { append(marker) }
                }
            },
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = DataFontFamily,
                fontFeatureSettings = "tnum",
                fontWeight = if (isFocused) FontWeight.Bold else FontWeight.Normal,
                color = when {
                    // P29: same recipe as the log screen's set cell — onSurface, not
                    // onSurfaceVariant, at the shared PlaceholderAlpha. The old
                    // onSurfaceVariant@0.5 measured 2.55:1.
                    placeholderStyle -> MaterialTheme.colorScheme.onSurface.copy(alpha = PlaceholderAlpha)
                    locked -> MaterialTheme.colorScheme.onSurfaceVariant
                    dimmed && !isFocused -> MaterialTheme.colorScheme.onSurfaceVariant
                    else -> MaterialTheme.colorScheme.onSurface
                }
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
private fun ProgressionStrategySheet(
    currentPreset: ProgressionPreset,
    exerciseName: String,
    onSelectPreset: (ProgressionPreset) -> Unit,
    onOpenCustom: () -> Unit,
    onDismiss: () -> Unit
) {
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "PROGRESSION STRATEGY",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        exerciseName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        Icons.Default.Close, contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                "Target RPE, back-off sets, and automated weight progression.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
            Spacer(Modifier.height(16.dp))

            Text(
                "FOLLOWS BLOCK",
                style = MaterialTheme.typography.labelSmall,
                // P15: TextBlue is the kicker/section-label colour (H2-#4); primary was drift.
                color = TextBlue,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 8.dp, bottom = 4.dp)
            )
            StrategyRow(
                icon = Icons.Default.Link,
                title = "Block Sync",
                description = "Match block RPE ➔ Adjust back-offs by week ➔ Auto-update weights",
                isSelected = currentPreset == ProgressionPreset.BLOCK_DEFAULT,
                onClick = { selectOrConfirm(ProgressionPreset.BLOCK_DEFAULT) }
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            Text(
                "FIXED SCHEME",
                style = MaterialTheme.typography.labelSmall,
                color = TextBlue,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 8.dp, bottom = 4.dp)
            )
            StrategyRow(
                icon = Icons.Default.FlashOn,
                title = "HIT (RPE 9 + Backoffs)",
                description = "Top set @ RPE 9 ➔ 2 back-offs @ −15% ➔ Add weight on target",
                isSelected = currentPreset == ProgressionPreset.HIT_STANDARD,
                onClick = { selectOrConfirm(ProgressionPreset.HIT_STANDARD) }
            )
            StrategyRow(
                icon = Icons.AutoMirrored.Filled.TrendingFlat,
                title = "Straight Sets",
                description = "Sets @ target RPE ➔ No back-offs ➔ Add weight on target",
                isSelected = currentPreset == ProgressionPreset.STRAIGHT_SETS,
                onClick = { selectOrConfirm(ProgressionPreset.STRAIGHT_SETS) }
            )
            StrategyRow(
                icon = Icons.Default.Edit,
                title = "None (Manual)",
                description = "Fixed weight & reps ➔ Manual entry ➔ No auto-updates",
                isSelected = currentPreset == ProgressionPreset.NONE,
                onClick = { selectOrConfirm(ProgressionPreset.NONE) }
            )
            StrategyRow(
                icon = Icons.Default.Settings,
                title = "Custom…",
                description = "Custom RPE, reps & back-offs ➔ Independent of block",
                isSelected = currentPreset == ProgressionPreset.CUSTOM,
                onClick = onOpenCustom
            )
            if (pendingOverwrite != null) {
                IronLogConfirmDialog(
                    title = "Overwrite custom strategy?",
                    body = "Replaces custom RPE, reps, and back-offs with preset values.",
                    confirmLabel = "OVERWRITE",
                    onConfirm = {
                        val t = pendingOverwrite
                        pendingOverwrite = null
                        if (t != null) onSelectPreset(t)
                    },
                    onDismiss = { pendingOverwrite = null }
                )
            }
        }
    }
}

@Composable
private fun StrategyRow(
    icon: ImageVector, title: String, description: String,
    isSelected: Boolean, onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val bg = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
    val titleColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
    else MaterialTheme.colorScheme.onSurface
    val descColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
    else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable {
                haptic.perform(TouchRole.TICK)
                onClick()
            }
            .background(bg, MaterialTheme.shapes.medium)
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            null,
            tint = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary,
            // P28: 20dp, the size every other icon-beside-text in a row uses here.
            modifier = Modifier.size(20.dp)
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
                style = MaterialTheme.typography.bodySmall,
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
        // MS-01: half height put APPLY BLOCK below the screen edge. A sheet that only closes
        // (Planned Volume) keeps the partial state; one with a footer cannot. The Auto-Update
        // sheet was the other example and has since been deleted.
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                // Bottom padding so the last row is not flush against the viewport edge once
                // scrolled to the end. It is NOT clearance for the footer: that Surface is a
                // sibling below this Column, which carries weight(1f, fill = false), so it takes
                // its own space and covers nothing. The half-cut row seen on an unscrolled sheet
                // is the scroll boundary doing its job, not content hidden underneath.
                .padding(horizontal = SheetPadding)
                .padding(top = 16.dp, bottom = 24.dp)
        ) {
            Text(
                "EDIT TRAINING BLOCK",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onSurface
            )
            // Reads the edited selection, not `current`. It used to print
            // current.weekInBlock/current.blockType while the stepper and the preview below ran
            // on the local `week` and `selectedBlockType` — so one tap on + put "Block Week 2/3"
            // at the top of a sheet whose preview said WEEK 3, and switching to a block with a
            // different maxWeeks changed the denominator nowhere. The macro-cycle week stays on
            // `current`: it counts elapsed weeks and this sheet does not move it.
            Text(
                "Macro Cycle Week ${current.currentWeek} · Block Week $week/${selectedBlockType.maxWeeks}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(24.dp))
            IndustrialSectionCard {
                Text(
                    "Block Type",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextBlue,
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
                                        haptic.perform(TouchRole.TICK)
                                    },
                                    modifier = Modifier.weight(1f),
                                    label = {
                                        Box(
                                            Modifier.fillMaxWidth(),
                                            contentAlignment = Alignment.Center
                                        ) {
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
                    haptic.perform(TouchRole.TICK)
                },
                onIncrease = {
                    week = (week + 1).coerceIn(1, selectedBlockType.maxWeeks)
                    haptic.perform(TouchRole.TICK)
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
                    color = signalPalette(SignalRole.WARNING).onTint,
                    modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                )
            }
            LaunchedEffect(showClampMessage) {
                if (showClampMessage) {
                    delay(3000)
                    showClampMessage = false
                }
            }
            // Was an IndustrialSectionCard headed "PROGRESSION MODEL" — the same component, and
            // so the same promise of a control, as the Block Type card above it. There was no
            // control in it: `progressionScheme` is remembered, handed straight back to onSave
            // and never assigned in between. What it says is true and worth keeping, so it stays
            // as a plain hint rather than as a card that invites a tap that does nothing.
            //
            // The field itself is NOT dead, which is why this is a demotion and not a deletion:
            // AiExportViewModel passes it to the report as `scheme`. Nothing can change it, so
            // every program tells the model "RPE-based" whatever its exercises actually use.
            // Recorded in docs/builder-sheets-audit.md; fixing that is a separate decision.
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                "Progression is set per exercise, in its row menu.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(24.dp))
            val previewConfig = selectedBlockType.weekConfig(week)
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "WEEK $week PREVIEW",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextBlue,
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
                        value = "${(previewConfig.volumeMultiplier * 100).roundToInt()}% (${previewConfig.volumeMultiplier}×)",
                        isPrimary = false
                    )
                    Text(
                        text = if (selectedBlockType == BlockType.DELOAD) "50% volume multiplier · 0 back-offs · recovery week"
                        else "${(previewConfig.volumeMultiplier * 100).roundToInt()}% volume multiplier (${previewConfig.volumeMultiplier}× baseline)",
                        style = MaterialTheme.typography.bodySmall,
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
                            // INT week 2 generates exactly one, which is the state most lifters
                            // open this sheet in — so "1 backoffs" was not an edge case.
                            value = "${previewConfig.backoffSets} " +
                                    "${if (previewConfig.backoffSets == 1) "backoff" else "backoffs"} " +
                                    "@ −${((1 - previewConfig.backoffPercent) * 100).roundToInt()}% (${(previewConfig.backoffPercent * 100).roundToInt()}% load)",
                            isPrimary = false
                        )
                    }
                }
            }
        }
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth().footerTopEdge()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(SheetFooterPadding),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                IronLogTertiaryButton(
                    text = "Cancel",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    shape = MaterialTheme.shapes.large
                )
                IronLogPrimaryButton(
                    text = "Apply Block",
                    onClick = {
                        haptic.perform(TouchRole.COMMIT)
                        onSave(selectedBlockType, progressionScheme, week)
                    },
                    modifier = Modifier.weight(1f),
                    height = SecondaryActionHeight,
                    shape = MaterialTheme.shapes.large
                )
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
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = IronLogCompactShape
        ) {
            Text(
                value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = DataFontFamily,
                    fontFeatureSettings = "tnum",
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}

/**
 * PB8: one grammar for the command-centre card's rows.
 *
 * The five rows were written out five times and drifted on every axis that was not forced:
 *
 * - **Structure.** Four had `icon + label (+ subtitle) + control`. The periodization row had
 *   `icon + value + icon + value + icon` — two rows' worth of content on one line, and the
 *   only row with no label at all. It showed "INT · Wk 2" and left the reader to know that
 *   this was the periodization setting, on the row carrying the card's most consequential
 *   control.
 * - **Subtitle font.** "5 training + 3 rest" was `labelSmall` (JetBrains Mono) and
 *   "All programs · saved immediately" was `bodySmall` (Inter) — one slot, two typefaces, on
 *   adjacent rows. K13's rule settles it: these are sentences about a setting, so Inter. The
 *   VALUES stay mono, which is the same rule read the other way.
 * - **Right edge.** Measured on the phone, the five trailing controls ended 34.9, 44.0, 50.2,
 *   39.3 and 60.7dp from the card's edge — a 25.8dp spread, with nothing to align to. That is
 *   most of what "rodet" was.
 *
 * [trailing] sits in a `CenterEnd` box so every row's control ends on the same x whatever its
 * own width is. The stepper is the one exception it cannot fix: its "+" is a 48dp touch target
 * that centres a 20dp glyph, so that glyph lands ~14dp inside the shared edge. Splitting the
 * stepper's targets to chase the last 14dp would trade a real 48dp thumb target for an optical
 * one.
 */

@Composable
private fun AutoSyncStatusPill(on: Boolean) {
    val bg = if (on) MaterialTheme.colorScheme.primaryContainer
    else MaterialTheme.colorScheme.surfaceVariant
    val fg = if (on) MaterialTheme.colorScheme.onPrimaryContainer
    else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(color = bg, shape = RoundedCornerShape(50)) {
        Text(
            text = if (on) "ON" else "OFF",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

private val STACK_BOUND_EQUIPMENT = setOf("MACHINE", "CABLE", "KETTLEBELL", "BAND")

private fun stackRoundWarning(
    weightStr: String,
    equipment: String?,
    increment: Float
): String? {
    if (equipment !in STACK_BOUND_EQUIPMENT) return null
    if (increment <= 0f) return null
    val w = weightStr.toFloatOrNull() ?: return null
    if (w <= 0f) return null
    val rem = w % increment
    val misaligned = rem > 1e-4f && (increment - rem) > 1e-4f
    if (!misaligned) return null
    val rounded = (w / increment).roundToInt() * increment
    return "≈ ${formatWeight(rounded.toDouble())} kg"
}

@Composable
private fun StackRoundChip(label: String) {
    Surface(
        color = signalPalette(SignalRole.WARNING).tint,
        shape = RoundedCornerShape(50),
        modifier = Modifier.padding(top = 2.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Icon(
                Icons.Default.Warning,
                null,
                tint = signalPalette(SignalRole.WARNING).onTint,
                modifier = Modifier.size(12.dp)
            )
            Spacer(Modifier.width(3.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = signalPalette(SignalRole.WARNING).onTint,
                maxLines = 1
            )
        }
    }
}

internal enum class VolumeRowStatus { ON_TARGET, OVER, UNDER, NOT_TRAINED }

internal data class PlannedVolumeRow(
    val muscle: MuscleGroup,
    /** Sets the program delivers in one whole rotation. */
    val planned: Int,
    /**
     * The weekly target expressed over the same rotation. Both numbers are therefore in
     * rotation units, and the denominator matches the one the analytics heatmap and the
     * logging bar show — so "planned 12" and "done 4 of 12" can be read against each other.
     *
     * This used to work the other way round: planned sets were scaled DOWN to a weekly rate
     * and compared against the raw weekly target, while every other screen scaled the target
     * UP to the rotation. Same ratio, different denominators, nothing comparable.
     */
    val target: Int,
    val status: VolumeRowStatus,
    val deltaPercent: Int
)

internal data class PlannedVolumeSummary(
    val rows: List<PlannedVolumeRow>,
    val trainingDays: Int, val restDays: Int, val rotationDays: Int,
    val totalPlannedSets: Int, val onTarget: Boolean, val teaser: String
)

/**
 * Planned HARD sets per muscle — sets whose target RPE reaches [HardSetConstants.RPE_THRESHOLD].
 *
 * The filter used to be absent: every planned set counted regardless of the RPE it was planned
 * at, while the analytics heatmap and the muscle bar only ever counted logged work at RPE 7 or
 * above. With both figures now shown against the same target, planning something as light work
 * would have looked like a shortfall in execution rather than what it is.
 *
 * An unparseable target RPE counts, matching HardSetConstants' treatment of a missing RPE on a
 * logged set: absence of a number is not evidence of easy work.
 */
internal fun computePlannedVolume(
    days: List<WorkoutDayDraft>,
    json: Json,
    volumeMultiplier: Float
): Map<MuscleGroup, Int> {
    val acc = mutableMapOf<MuscleGroup, Int>()
    for (day in days) for (slot in day.exercises) {
        val muscles = slot.primaryMuscles.ifEmpty { listOf(MuscleGroup.CORE) }
        val counted = countableSets(slot, json, volumeMultiplier)
        if (counted <= 0) continue
        for (m in muscles) acc[m] = (acc[m] ?: 0) + counted
    }
    return acc
}

/**
 * How many hard sets this slot will actually produce in a session.
 *
 * A back-off slot does not produce [ExerciseSlotDraft.sets] sets. LoggingRepository materialises
 * exactly one top set for it (`setsToGenerate = if (hasBackoffs) 1 else slot.targetSets`) and the
 * back-offs are generated on top of that from the strategy — so the number in the sets column is
 * not merely incomplete for these slots, it is unused. Counting it here was reading a figure the
 * logging side ignores: a slot showing "1" against a strategy with two back-offs plans three hard
 * sets and was reported as one.
 *
 * Back-offs are floored at [HardSetConstants.RPE_THRESHOLD] by ProgressionEngine, so they always
 * clear the bar even when the top set is planned lighter than it — hence the two are gated apart.
 */
private fun countableSets(slot: ExerciseSlotDraft, json: Json, volumeMultiplier: Float): Int {
    val strategy = slot.progressionStrategyJson
        ?.let { runCatching { json.decodeFromString<ProgressionStrategy>(it) }.getOrNull() }
            as? ProgressionStrategy.RpeAuto

    // The strategy is the authority on target RPE where one exists, matching AiReportEngine;
    // slot.rpe is the plain-slot case. An unparseable RPE counts, as a missing RPE does on a
    // logged set: absence of a number is not evidence of easy work.
    val topRpe = strategy?.targetRpe
        ?: slot.rpe.toFloatOrNull()
        ?: HardSetConstants.RPE_THRESHOLD
    val topCounts = topRpe >= HardSetConstants.RPE_THRESHOLD

    val declared = (slot.sets.toIntOrNull() ?: 0).coerceAtLeast(0)
    if (!ProgressionEngine.producesBackoffs(strategy)) {
        // Periodiseringen regulerer kun strategiens back-offs. Basis-sæt (STRAIGHT_SETS, NONE)
        // tæller altid for det brugeren eksplicit har skrevet i cellen.
        return if (topCounts) declared else 0
    }
    // Back-offs are floored at the threshold by ProgressionEngine, so they always count; only the
    // top set can drop out, and it is exactly one of the generated sets.
    val total = ProgressionEngine.generatedSetCount(strategy, declared)
    return if (topCounts) total else total - 1
}

internal fun buildPlannedVolumeSummary(
    days: List<WorkoutDayDraft>,
    effectiveTargets: Map<MuscleGroup, Int>,
    hidden: Set<MuscleGroup>,
    restDaysRaw: Int,
    json: Json,
    volumeMultiplier: Float,
    tolerance: Float = VOLUME_TOLERANCE_FACTOR // SSOT
): PlannedVolumeSummary {
    val planned = computePlannedVolume(days, json, volumeMultiplier)
    val trainingDays = days.count { it.exercises.isNotEmpty() }
    // Same derivation the analytics heatmap uses. It was duplicated here, and when the active
    // program's rest-day count said "auto" both screens quietly computed a seven-day rotation
    // for a lifter training on eight — wrong in the same direction, in two places.
    val rotationDays = RotationCalculator.rotationLength(
        trainingDays = trainingDays,
        restDaysPerRotation = restDaysRaw
    )
    val restDays = (rotationDays - trainingDays).coerceAtLeast(0)
    val tolPct = (tolerance * 100).roundToInt()
    val trained = mutableListOf<PlannedVolumeRow>()
    val notTrained = mutableListOf<PlannedVolumeRow>()
    for (muscle in MuscleGroup.entries) {
        if (muscle in hidden) continue
        val p = planned[muscle] ?: 0
        val weeklyT = effectiveTargets[muscle] ?: 0
        if (p == 0 && weeklyT == 0) continue
        // Scale the TARGET onto the rotation, rather than the plan down to a week. Same ratio
        // either way, but this leaves both numbers in the units the rest of the app counts in,
        // so the planned figure here and the running count on the analytics heatmap share a
        // denominator and can actually be compared.
        val rotationTarget = RotationCalculator.scaleWeeklyTarget(weeklyT, rotationDays)
        val deltaPct =
            if (rotationTarget > 0) (((p - rotationTarget) * 100f) / rotationTarget).roundToInt()
            else 0
        val status = when {
            p == 0 -> VolumeRowStatus.NOT_TRAINED
            rotationTarget <= 0 -> VolumeRowStatus.ON_TARGET
            abs(deltaPct) <= tolPct -> VolumeRowStatus.ON_TARGET
            p > rotationTarget -> VolumeRowStatus.OVER
            else -> VolumeRowStatus.UNDER
        }
        val row = PlannedVolumeRow(
            muscle = muscle,
            planned = p,
            target = rotationTarget,
            status = status,
            deltaPercent = deltaPct
        )
        if (p == 0) notTrained += row else trained += row
    }
    trained.sortByDescending { abs(it.deltaPercent) }
    notTrained.sortBy { it.muscle.ordinal }
    val alerts = trained.filter { it.status != VolumeRowStatus.ON_TARGET }
        .sortedByDescending { abs(it.deltaPercent) }
    val onTarget = alerts.isEmpty() && notTrained.isEmpty()

    val totalPlanned = planned.values.sum()
    val teaser = buildString {
        append("$totalPlanned sets")
        when {
            alerts.isNotEmpty() -> append(" · ${alerts.size} off")
            notTrained.isNotEmpty() -> append(" · ${notTrained.size} not trained")
            else -> append(" · on target")
        }
    }
    return PlannedVolumeSummary(trained + notTrained, trainingDays, restDays, rotationDays, totalPlanned, onTarget, teaser)
}

private fun fmtVolumeAlert(r: PlannedVolumeRow): String {
    val code = muscleShortCode(r.muscle)
    return when (r.status) {
        VolumeRowStatus.OVER -> "$code +${r.deltaPercent}%"
        VolumeRowStatus.UNDER -> "$code −${abs(r.deltaPercent)}%"
        else -> code
    }
}

/**
 * The bar answers "is this muscle inside its tolerance", not "how far along is it".
 *
 * It used to borrow [volumeRampColor], a yellow-to-green continuum. Measured against the rows
 * actually on screen, that ramp spanned 1.27:1 from the worst row to a perfect one, and the two
 * rows straddling the ±20% tolerance — one carrying a warning, one a tick — differed by 1.06:1.
 * A continuum cannot show a threshold, and at these saturations it barely showed anything at all.
 *
 * The ramp itself is left alone. RotationVolumeBar on the log screen uses it for progress toward
 * a target, which is exactly what a continuum is for; only this bar, which renders a verdict,
 * stops using it. Same split Theme.kt already argues for between heatColor and volumeRampColor:
 * two views whose numbers look alike but whose questions do not.
 */
@Composable
private fun volumeBarColor(status: VolumeRowStatus): Color = when (status) {
    VolumeRowStatus.ON_TARGET -> MaterialTheme.colorScheme.primary
    VolumeRowStatus.OVER, VolumeRowStatus.UNDER -> signalPalette(SignalRole.WARNING).onTint
    VolumeRowStatus.NOT_TRAINED -> MaterialTheme.colorScheme.onSurfaceVariant
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlannedVolumeSheet(
    summary: PlannedVolumeSummary,
    isAuto: Boolean,
    onRestDaysChange: (Int) -> Unit,
    onAutoReset: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        // MS-01: the only sheet that keeps the partial opening, and it keeps it on purpose —
        // read-only, no footer to strand below the fold. Stated rather than left to default,
        // because the default standing unread is what put SAVE ALL off-screen in three others.
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SheetPadding)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "PLANNED VOLUME",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.Close, "Close", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            // Below the title row, not beside it: sharing a row with the 48dp ✕ left this line
            // about 60dp short. That alone was not enough — the first attempt also appended the
            // teaser in the same edit, and "· 2 off" cost more width than moving the line had
            // won, so it still wrapped and orphaned "off" instead of "sets". Two changes in one
            // step, the second undoing the first.
            //
            // The training-day count is what came out. It is stated verbatim two rows down —
            // "8 days (5 training + 3 rest)" — so this line was spending its scarcest resource
            // on a repeat of its own neighbour.
            //
            // The verdict half is `summary.teaser`, the exact string the front page's row shows,
            // rather than a second count computed here. The sheet is where you come to act on
            // "2 off"; arriving to a header that does not mention it means counting the warning
            // triangles yourself, and two independent counts of one thing is how they end up
            // disagreeing.
            Text(
                "Per program round · ${summary.teaser}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            Text(
                // First sentence dropped: the header already says "Per program round · 5
                // training days · 63 sets". The second stays in short form, because a target
                // that has been scaled onto the rotation is the one number here that will not
                // match what the lifter typed into the weekly editor.
                text = "Targets scaled onto your rotation, so they match the muscle bar.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))

            Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Rotation length", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                    Text("${summary.trainingDays + summary.restDays} days (${summary.trainingDays} training + ${summary.restDays} rest)",
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                // Read-only here. The rotation is a property of the PROGRAM, so it is edited on
                // the builder's front page; this sheet shows it because the numbers below are
                // divided by it. Two editable copies of one setting is how it ends up disagreeing
                // with itself.
            }
            // PV5. The list below scrolls under this static block, and with nothing between them
            // the top row was sliced horizontally through the middle of its letters — content
            // that is obviously cut, under an edge that reads as no edge at all. The original
            // diagnosis ("two nested scroll surfaces") was wrong: the outer Column does not
            // scroll. One line is the whole fix; the scroll structure is fine.
            Spacer(Modifier.height(8.dp))
            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )
            Spacer(Modifier.height(4.dp))

            if (summary.rows.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                    // Was a bare centred Text. EmptyStateCompact adds the glyph and the title
                    // tier the rest of the app's empty surfaces use; no subtitle, because the
                    // remedy is the exercise list on the same screen and the component's own
                    // rule is to say it only when it is not already visible.
                    EmptyStateCompact(
                        title = "No exercises yet",
                        icon = Icons.Default.FitnessCenter
                    )
                }
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    items(summary.rows, key = { it.muscle }) { row -> PlannedVolumeRowView(row) }
                }
            }
        }
    }
}

@Composable
private fun PlannedVolumeRowView(row: PlannedVolumeRow) {
    val onTarget = row.status == VolumeRowStatus.ON_TARGET
    val notTrained = row.status == VolumeRowStatus.NOT_TRAINED
    val tierColor = if (onTarget) MaterialTheme.colorScheme.onSurfaceVariant else signalPalette(SignalRole.WARNING).onTint
    val tierIcon = if (onTarget) Icons.Default.Check else Icons.Default.Warning
    val tierText = when (row.status) {
        VolumeRowStatus.ON_TARGET -> "On target"
        VolumeRowStatus.OVER -> "Over +${row.deltaPercent}%"
        VolumeRowStatus.UNDER -> "Under −${abs(row.deltaPercent)}%"
        VolumeRowStatus.NOT_TRAINED -> "Not trained"
    }
    val caption = buildAnnotatedString {
        withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant)) {
            append("${row.planned} / ${row.target} · ")
        }
        withStyle(SpanStyle(color = tierColor, fontWeight = FontWeight.Bold)) {
            append(tierText)
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            // bodyMedium, not bodyLarge. The muscle name was the largest text in the row and the
            // least informative part of it — you already know you asked for a muscle breakdown,
            // and every row carries one. The verdict underneath is what the row is for. It keeps
            // SemiBold, so the names still scan as the column you read down.
            Text(
                row.muscle.name.lowercase().replaceFirstChar { it.uppercase(Locale.ENGLISH) },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(tierIcon, null, tint = tierColor, modifier = Modifier.size(12.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    caption,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 2, // Tillader ombrydning for at beskytte data mod afklipning
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
        }
        // The bold planned figure that sat here was the numerator of the caption's "5 / 7", one
        // line below it and set larger. Three statements of one ratio per row — caption, number,
        // bar — and this was the one carrying nothing of its own. Its width goes to the bar,
        // which had none to spare.
        VolumeBar(status = row.status, planned = row.planned, target = row.target)
    }
}

@Composable
private fun VolumeBar(status: VolumeRowStatus, planned: Int, target: Int) {
    val barMax = maxOf(planned, target, 1)
    val fillFrac = (planned.toFloat() / barMax).coerceIn(0f, 1f)
    val tickFrac = (target.toFloat() / barMax).coerceIn(0f, 1f)
    val fillColor = volumeBarColor(status)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val tickColor = MaterialTheme.colorScheme.onSurfaceVariant
    Canvas(
        modifier = Modifier
            .width(84.dp)
            .height(8.dp)
            .clip(MaterialTheme.shapes.small)
    ) {
        val h = size.height
// Demotér hele sporet for at fremhæve zonen (kontrast-sikker)
        drawRect(color = trackColor.copy(alpha = 0.4f), size = size)

        val zoneWidthPx = size.width * tickFrac * VOLUME_TOLERANCE_FACTOR
        val tx = (size.width * tickFrac)

// Fremhæv det gyldige "On target"-område med fuld trackColor
        drawRect(
            color = trackColor,
            topLeft = Offset(maxOf(0f, tx - zoneWidthPx), 0f),
            size = Size(minOf(size.width - maxOf(0f, tx - zoneWidthPx), zoneWidthPx * 2), h)
        )

        drawRect(color = fillColor, size = Size(size.width * fillFrac, h))

        drawLine(
            color = tickColor,
            start = Offset(tx, 0f),
            end = Offset(tx, h),
            strokeWidth = 1.5.dp.toPx()
        )
    }
}
