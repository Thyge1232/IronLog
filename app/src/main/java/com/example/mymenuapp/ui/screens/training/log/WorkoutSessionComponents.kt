package com.example.mymenuapp.ui.screens.training.log

import com.example.mymenuapp.ui.theme.footerTopEdge
import com.example.mymenuapp.ui.theme.PlaceholderAlpha
import com.example.mymenuapp.ui.theme.IronLogCompactShape
import com.example.mymenuapp.ui.theme.TextBlue
import com.example.mymenuapp.ui.theme.SignalRedOnTint
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import com.example.mymenuapp.ui.components.scrollAwareFadeEdgesVertical
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RemoveCircle
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Warning
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.heading
import com.example.mymenuapp.ui.theme.ControlBorder
import com.example.mymenuapp.ui.theme.SelectionBlueOnTint
import com.example.mymenuapp.ui.theme.SignalAmberOnTint
import com.example.mymenuapp.ui.theme.perform
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.domain.AnalyticsCalculator
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.ui.components.IronLogTertiaryButton
import com.example.mymenuapp.ui.components.LoadingArea
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IronLogTextField
import com.example.mymenuapp.ui.components.IndustrialSectionCard
import com.example.mymenuapp.ui.components.IronLogGroupHeader
import com.example.mymenuapp.ui.components.IronLogSecondaryButton
import com.example.mymenuapp.ui.components.RowInstruction
import com.example.mymenuapp.ui.components.RowMeta
import com.example.mymenuapp.ui.components.RowProgressBadge
import com.example.mymenuapp.ui.components.RowTitle
import com.example.mymenuapp.ui.components.RowTrailingIconButton
import com.example.mymenuapp.ui.components.formatRpe
import com.example.mymenuapp.ui.components.formatSignedKg
import com.example.mymenuapp.ui.components.formatSignedRpeDev
import com.example.mymenuapp.ui.components.formatWeight
import com.example.mymenuapp.ui.theme.CardHairline
import com.example.mymenuapp.ui.theme.DataFontFamily
import com.example.mymenuapp.ui.theme.EmptyStatePadding
import com.example.mymenuapp.ui.theme.HighlightAlpha
import com.example.mymenuapp.ui.theme.IronLogCellValue
import com.example.mymenuapp.ui.theme.PrimaryActionHeight
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SetRowHeight
import com.example.mymenuapp.ui.theme.SheetPadding
import com.example.mymenuapp.ui.theme.SignalGreenOnTint
import com.example.mymenuapp.ui.theme.SignalRole
import com.example.mymenuapp.ui.theme.signalPalette
import com.example.mymenuapp.ui.theme.signalRoleForDelta
import com.example.mymenuapp.ui.theme.TextBlue
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import kotlinx.coroutines.flow.StateFlow
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

enum class AdjustType { WEIGHT, REPS, RPE }


private val SESSION_RPE_WHOLE = listOf(6f, 7f, 8f, 9f, 10f)
private val SESSION_RPE_HALF = listOf(6.5f, 7.5f, 8.5f, 9.5f)

private const val PARTIAL_SESSION_VOLUME_RATIO = 0.5f

/** What the Duration and Volume deltas are measured against. */
private const val COMPARISON_CAPTION = "vs same workout"

/** Deadband for average RPE deviation før der vises retning (halve trin). */
private const val RPE_DEVIATION_DEADBAND = 0.25f

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ExerciseGridCard(
    item: ExerciseWithSets,
    activeFocusTarget: FocusTarget?,
    isExpanded: Boolean,
    onToggleExpand: (Boolean) -> Unit,
    activeInputFlow: StateFlow<ActiveInputTarget?>,
    onCellTap: (Long, Long, AdjustType, String) -> Unit,
    onLogSet: (Long, Boolean) -> Unit,
    onUpdateSet: (setId: Long, weight: Double, reps: Int, rpe: Float?) -> Unit,
    onSwap: () -> Unit,
    isDragging: Boolean = false,
    onAddSet: () -> Unit,
    onDeleteSet: (Long) -> Unit,
    onDeleteExercise: () -> Unit,
    onSaveNotes: (String?) -> Unit,
    dragHandleModifier: Modifier? = null,
    isReadOnly: Boolean = false,
    setsEditable: Boolean = false,
    onFetchHistoryNotes: suspend (Long) -> List<Pair<String, String>> = { emptyList() },
    modifier: Modifier = Modifier
) {
    var isDeleteMode by remember { mutableStateOf(false) }
    var showDeleteExerciseDialog by rememberSaveable { mutableStateOf(false) }
    var showRowMenu by remember { mutableStateOf(false) }
    var showNotesDialog by rememberSaveable { mutableStateOf(false) }
    var notesText by rememberSaveable { mutableStateOf("") }
    val currentOnLogSet by rememberUpdatedState(onLogSet)
    val currentOnUpdateSet by rememberUpdatedState(onUpdateSet)
    val currentOnCellTap by rememberUpdatedState(onCellTap)

    val onToggleCompletedMemo = remember(item.exercise.id) {
        { setId: Long, completed: Boolean -> currentOnLogSet(setId, completed) }
    }
    val onUpdateSetMemo = remember(item.exercise.id) {
        { setId: Long, w: Double, r: Int, rpe: Float? -> currentOnUpdateSet(setId, w, r, rpe) }
    }


    val onCellTapMemo = remember(item.exercise.id) {
        { setId: Long, type: AdjustType, valStr: String ->
            currentOnCellTap(
                item.exercise.id,
                setId,
                type,
                valStr
            )
        }
    }
    val headerColor =
        if (isDragging) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
    val setReadOnly = isReadOnly && !setsEditable
    val collapsedPreview = remember(item.sets) {
        val completed = item.sets.filter { it.isCompleted && !it.isAutoGenerated }
        when {
            completed.isEmpty() -> null
            completed.distinctBy { it.weight to it.reps }.size == 1 ->
                if (completed.size > 1) "${completed.size} × ${formatWeight(completed.first().weight)}\u00A0kg × ${completed.first().reps}"
                else null

            else -> completed.joinToString(" · ") { "${formatWeight(it.weight)}\u00A0kg × ${it.reps}" }
        }
    }
    val lastSessionDisplay = remember(item.history) {
        val completedHistory = item.history.filter { it.isCompleted }
        when {
            completedHistory.isEmpty() -> null
            completedHistory.distinctBy { it.weight to it.reps }.size == 1 ->
                if (completedHistory.size > 1) "${completedHistory.size} × ${formatWeight(completedHistory.first().weight)}\u00A0kg × ${completedHistory.first().reps}"
                else "${formatWeight(completedHistory.first().weight)}\u00A0kg × ${completedHistory.first().reps}"

            else -> completedHistory.joinToString(" · ") { "${formatWeight(it.weight)}\u00A0kg × ${it.reps}" }
        }
    }
    val topSetDone = remember(item.sets) {
        item.sets.firstOrNull { it.setNumber == 1 }?.isCompleted == true
    }
    val backoffPreview = remember(item.sets, topSetDone) {
        if (!topSetDone) null else item.sets
            .filter { it.isAutoGenerated && !it.isCompleted && it.weight > 0.0 }
            .takeIf { it.isNotEmpty() }
            ?.joinToString(" · ") { "${formatWeight(it.weight)}×${it.reps}" }
    }

                    // Kun afsluttet session renderer dette; formateres via lokal formatter.
    val nextSessionDisplay = remember(
        isReadOnly, item.exercise.nextSessionTargetWeight, item.exercise.nextSessionTargetReps,
        item.exercise.nextSessionTargetRpe, item.sets
    ) {
        if (!isReadOnly) null else buildNextSessionDisplay(
            nextWeight = item.exercise.nextSessionTargetWeight,
            nextReps = item.exercise.nextSessionTargetReps,
            nextRpe = item.exercise.nextSessionTargetRpe,
            sets = item.sets
        )
    }

    if (showDeleteExerciseDialog) {
        IronLogConfirmDialog(
            title = "Delete exercise?",
            body = "All sets will be deleted.",
            confirmLabel = "DELETE",
            onConfirm = { onDeleteExercise(); showDeleteExerciseDialog = false },
            onDismiss = { showDeleteExerciseDialog = false }
        )
    }
    if (showNotesDialog) {
        ExerciseNotesSheet(
            exerciseName = item.template?.name ?: "Exercise",
            initialNotes = item.exercise.notes.orEmpty(),
            exerciseId = item.exercise.exerciseId,
            onDismiss = { showNotesDialog = false },
            onSaveNotes = { newNotes ->
                onSaveNotes(newNotes)
                showNotesDialog = false
            },
            onFetchHistoryNotes = onFetchHistoryNotes
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
    ) {

        IronLogGroupHeader(
            expanded = isExpanded,
            onClick = { onToggleExpand(!isExpanded) },
            containerColor = headerColor,
            horizontalPadding = ScreenPadding,
            dragHandleModifier = dragHandleModifier,
            trailing = {
                if (item.sets.isNotEmpty()) {
                    RowProgressBadge(
                        done = item.sets.count { it.isCompleted },
                        total = item.sets.size
                    )
                    Spacer(Modifier.width(2.dp))
                }
                if (!item.exercise.notes.isNullOrBlank()) {
                    Icon(
                        imageVector = Icons.Default.EditNote,
                        contentDescription = "Has notes",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(2.dp))
                }
                Box {
                    RowTrailingIconButton(
                        onClick = { showRowMenu = true },
                        icon = Icons.Default.MoreVert,
                        contentDescription = "More options for ${item.template?.name ?: "Exercise"}"
                    )
                    DropdownMenu(
                        expanded = showRowMenu,
                        onDismissRequest = { showRowMenu = false }) {
                        DropdownMenuItem(
                            text = { Text(if (item.exercise.notes.isNullOrBlank()) "Add Notes" else "Edit Notes") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.EditNote,
                                    contentDescription = null,
                                    tint = if (item.exercise.notes.isNullOrBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                showRowMenu = false
                                notesText = item.exercise.notes.orEmpty()
                                showNotesDialog = true
                            }
                        )

                        if (!setReadOnly) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            DropdownMenuItem(
                                text = { Text("Swap Exercise") },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.SwapHoriz,
                                        null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = { showRowMenu = false; onSwap() }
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
                                onClick = { showRowMenu = false; showDeleteExerciseDialog = true }
                            )
                        }
                    }
                }
            },
            content = {
                Column(
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RowTitle(
                            text = item.template?.name ?: "Exercise",
                            modifier = Modifier.weight(1f, fill = false)
                        )

                        val metaTag = item.template?.brand?.takeIf { it.isNotBlank() }
                            ?: item.template?.equipment?.name?.lowercase()
                                ?.replaceFirstChar { it.uppercase(Locale.ENGLISH) }
                        metaTag?.let { RowMeta(" · $it") }
                    }
                    if (isReadOnly) {
                        // LX12: På afsluttet session prioriteres faktisk løft over prognose.
                        item.targetDisplay?.let { RowInstruction(it) }
                        nextSessionDisplay?.let { RowMeta(it) }
                    } else {
                        item.targetDisplay?.let { RowInstruction(it) }
                        if (lastSessionDisplay != null) {
                            RowMeta("Last: $lastSessionDisplay")
                        }
                        if (!isExpanded) {
                            collapsedPreview?.let { RowMeta(it) }
                            backoffPreview?.let { RowMeta("Next: $it") }
                        }
                    }
                }
            }
        )


        if (isExpanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                // UI2-#5: strukturen herunder er UnifiedSetRow's, linje for linje —
                // indre Row(weight(1f)) med de fire vægte og tre dividere, så
                // check-kolonnen udenfor. Se kommentaren ved COL_WEIGHT_SET.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { heading() }
                        .padding(bottom = 8.dp)
                ) {
                    Row(modifier = Modifier.weight(1f)) {
                        SetGridHeaderLabel("SET", Modifier.weight(COL_WEIGHT_SET))
                        Spacer(Modifier.width(ColumnDividerWidth))
                        SetGridHeaderLabel("KG", Modifier.weight(COL_WEIGHT_KG))
                        Spacer(Modifier.width(ColumnDividerWidth))
                        SetGridHeaderLabel("REPS", Modifier.weight(COL_WEIGHT_REPS))
                        Spacer(Modifier.width(ColumnDividerWidth))
                        SetGridHeaderLabel("RPE", Modifier.weight(COL_WEIGHT_RPE))
                    }
                    Spacer(Modifier.width(CheckColumnGutter))
                    // LX14: kolonnen bærer slet-handlingen i delete-mode, og headeren siger det.
                    SetGridHeaderLabel(if (isDeleteMode) "⊖" else "✓", Modifier.width(CheckColumnWidth))
                }

                item.sets.forEach { set ->
                    key(set.id) {
                        val isFocused =
                            activeFocusTarget?.exerciseId == item.exercise.id && activeFocusTarget?.setNumber == set.setNumber
                        UnifiedSetRow(
                            exerciseId = item.exercise.id,
                            set = set,
                            isFocused = isFocused,
                            activeInputFlow = activeInputFlow,
                            onToggleCompleted = { completed ->
                                onToggleCompletedMemo(
                                    set.id,
                                    completed
                                )
                            },
                            onUpdateSet = { w, r, rpe -> onUpdateSetMemo(set.id, w, r, rpe) },
                            onCellTap = { type, valStr -> onCellTapMemo(set.id, type, valStr) },
                            onDelete = { onDeleteSet(set.id) },
                            targetWeight = item.suggestedWeight,
                            targetReps = item.nextSessionTargetReps,
                            targetRpe = item.nextSessionTargetRpe,
                            weightIncrement = item.template?.preferredIncrementKg?.toDouble()
                                ?: 2.5,
                            isReadOnly = setReadOnly,
                            isDeleteMode = isDeleteMode
                        )
                    }
                }
                if (!isReadOnly) {
                    // LX29: Centreret par af ens-bredde piller for Add/Remove.
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(
                            12.dp,
                            Alignment.CenterHorizontally
                        ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SetActionPill(
                            label = "Add Set",
                            icon = Icons.Default.Add,
                            tint = TextBlue,
                            onClick = onAddSet
                        )
                        SetActionPill(
                            label = if (isDeleteMode) "Done" else "Remove Sets",
                            icon = if (isDeleteMode) Icons.Default.Check else Icons.Default.RemoveCircleOutline,
                            tint = if (isDeleteMode) SignalRedOnTint
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            // #5 AC3: nothing to remove -> disabled. DONE stays tappable to exit.
                            enabled = isDeleteMode || item.sets.isNotEmpty(),
                            onClick = { isDeleteMode = !isDeleteMode }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseNotesSheet(
    exerciseName: String,
    initialNotes: String,
    exerciseId: Long,
    onDismiss: () -> Unit,
    onSaveNotes: (String?) -> Unit,
    onFetchHistoryNotes: suspend (Long) -> List<Pair<String, String>>
) {
    var notesText by rememberSaveable { mutableStateOf(initialNotes) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var historicalNotes by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var isLoadingHistory by remember { mutableStateOf(true) }
    var showDiscardDialog by rememberSaveable { mutableStateOf(false) }

    // Single source of truth for "did the user change anything" — drives BOTH the
    // dismiss-guard and the Save-button enabled-state so they can never disagree
    // (a disabled Save with a firing guard, or vice versa, is a mapping trap).
    val trimmedCurrent = notesText.trim()
    val trimmedInitial = initialNotes.trim()
    val isDirty = trimmedCurrent != trimmedInitial
    val isEmpty = trimmedCurrent.isEmpty()
    val hadInitial = trimmedInitial.isNotEmpty()

    // Audit #2: Tom tekst lader skuffen lukke frit; ændret tekst fremhæver Save.
    val isClearMode = isEmpty && hadInitial
    val saveEnabled = !isEmpty && isDirty

    val requestDismiss: () -> Unit = {
        if (isDirty) showDiscardDialog = true else onDismiss()
    }

    // LX22: Scrim-tap fanges så uslettede ændringer ikke tabes uden bekræftelse.
    val isDirtyNow by rememberUpdatedState(isDirty)
    val notesSheetState = rememberModalBottomSheetState(
        confirmValueChange = { value ->
            if (value == SheetValue.Hidden && isDirtyNow) {
                showDiscardDialog = true
                false
            } else true
        }
    )

    LaunchedEffect(exerciseId) {
        isLoadingHistory = true
        historicalNotes = onFetchHistoryNotes(exerciseId)
        isLoadingHistory = false
    }

    if (showDiscardDialog) {
        IronLogConfirmDialog(
            title = "Discard note?",
            body = "Your changes will be lost.",
            confirmLabel = "DISCARD",
            onConfirm = { showDiscardDialog = false; onDismiss() },
            onDismiss = { showDiscardDialog = false },
            dismissLabel = "KEEP EDITING"
        )
    }

    ModalBottomSheet(
        onDismissRequest = requestDismiss,
        sheetState = notesSheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SheetPadding)
                .padding(bottom = 16.dp)
                .navigationBarsPadding()
                .imePadding() // #10: footer lifts above soft-keyboard (no-op under adjustResize)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = exerciseName,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    // #1 (K13): prose subtitle -> Inter bodyMedium, not mono labelMedium.
                    Text(
                        text = "Exercise Notes",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = requestDismiss) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Close exercise notes",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    selectedContentColor = MaterialTheme.colorScheme.primary,
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    text = { Text("Current Note", fontWeight = FontWeight.Bold) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    selectedContentColor = MaterialTheme.colorScheme.primary,
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    text = {
                        Text(
                            text = if (historicalNotes.isNotEmpty()) "History (${historicalNotes.size})" else "History",
                            fontWeight = FontWeight.Bold
                        )
                    }
                )
            }
            Spacer(Modifier.height(16.dp))
            // #5: fixed min-height mid-section dampens the height jump between tabs.
            Box(modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 160.dp)) {
                when (selectedTab) {
                    0 -> IronLogTextField(
                        value = notesText,
                        onValueChange = { notesText = it },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 4,
                        maxLines = 6,
                        singleLine = false,
                        placeholder = { Text("e.g. slow tempo, seat height 4, pause at bottom") }
                    )

                    1 -> when {
                        isLoadingHistory -> LoadingArea(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 160.dp),
                            label = "Loading previous notes"
                        )

                        historicalNotes.isEmpty() -> Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 160.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No previous notes",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                        }

                        else -> {
                            val listState = rememberLazyListState()
                            LazyColumn(
                                state = listState,
                                modifier = Modifier
                                    .heightIn(max = 280.dp)
                                    .scrollAwareFadeEdgesVertical(
                                        color = MaterialTheme.colorScheme.surface,
                                        canScrollUp = listState.canScrollBackward,
                                        canScrollDown = listState.canScrollForward
                                    ),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                            items(historicalNotes, key = { it.first }) { (dateStr, noteStr) ->
                                // Uge-tag følger appens standard for historik.
                                val weekTag = remember(dateStr) {
                                    runCatching {
                                        LocalDate.parse(
                                            dateStr,
                                            DateTimeFormatter.ofPattern(
                                                "EEE, MMM d, yyyy",
                                                Locale.ENGLISH
                                            )
                                        )
                                    }.getOrNull()?.let { d ->
                                        val today = LocalDate.now()
                                        val thisWeekStart = today.with(DayOfWeek.MONDAY)
                                        val lastWeekStart = thisWeekStart.minusWeeks(1)
                                        when {
                                            d >= thisWeekStart -> "This Week"
                                            d >= lastWeekStart -> "Last Week"
                                            else -> null
                                        }
                                    }
                                }
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = dateStr,
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontFamily = DataFontFamily,
                                                        fontFeatureSettings = "tnum"
                                                    ),
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                if (weekTag != null) {
                                                    Spacer(Modifier.width(8.dp))
                                                    Surface(
                                                        shape = MaterialTheme.shapes.small,
                                                        color = MaterialTheme.colorScheme.primaryContainer
                                                    ) {
                                                        Text(
                                                            text = weekTag,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                            modifier = Modifier.padding(
                                                                horizontal = 6.dp,
                                                                vertical = 2.dp
                                                            )
                                                        )
                                                    }
                                                }
                                            }
                                            TextButton(
                                                onClick = {
                                                    notesText = noteStr
                                                    selectedTab = 0
                                                }
                                            ) {
                                                Text(
                                                    "Copy to note",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                        Text(
                                            text = noteStr,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            }
            Spacer(Modifier.height(24.dp))
            // #5: footer ALWAYS present with fixed height — bottom edge + thumb-zone
            // dismiss affordance never vanish on tab switch.
            if (selectedTab == 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IronLogTertiaryButton(
                        onClick = requestDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel")
                    }
                    if (isClearMode) {
                        // Destructive clear gets its own signifier — never a blue "Save"
                        // that deletes. Error tone is contextual (modal the user opened),
                        // not persistent row noise, so K12/K28 hold.
                        IronLogTertiaryButton(
                            onClick = {
                                onSaveNotes(null)
                                onDismiss()
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                        ) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Clear Note", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        IronLogPrimaryButton(
                            text = "Save Note",
                            onClick = {
                                onSaveNotes(notesText.takeIf { it.isNotBlank() })
                                onDismiss()
                            },
                            enabled = saveEnabled,
                            modifier = Modifier.weight(1f),
                            height = SecondaryActionHeight
                        )
                    }
                }
            } else {
                IronLogTertiaryButton(
                    onClick = requestDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Close")
                }
            }
        }
    }
}

@Composable
fun EmptyStateLayout(
    title: String,
    subtitle: String?,
    primaryButtonText: String,
    onPrimaryClick: () -> Unit,
    secondaryButton1Text: String,
    onSecondary1Click: () -> Unit,
    secondaryButton2Text: String,
    onSecondary2Click: () -> Unit,
    secondaryButton3Text: String? = null,
    secondaryButton3Icon: ImageVector? = null,
    onSecondary3Click: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(EmptyStatePadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.FitnessCenter,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(32.dp))
        IronLogPrimaryButton(
            text = primaryButtonText,
            onClick = onPrimaryClick,
            icon = Icons.Default.Add,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        IronLogSecondaryButton(
            text = secondaryButton1Text,
            icon = Icons.Default.Refresh,
            onClick = onSecondary1Click,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        IronLogSecondaryButton(
            text = secondaryButton2Text,
            icon = Icons.AutoMirrored.Filled.List,
            onClick = onSecondary2Click,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        )
        if (secondaryButton3Text != null && onSecondary3Click != null) {
            Spacer(modifier = Modifier.height(12.dp))
            IronLogSecondaryButton(
                text = secondaryButton3Text,
                icon = secondaryButton3Icon ?: Icons.Default.Today,
                onClick = onSecondary3Click,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            )
        }
    }
}


// #15: PR = celebration, not a "selected/clickable" state. Neutral body + 2dp green
// border + trophy glyph (K12). Border + icon take SignalRole.SUCCESS (AA both themes);
// text stays onSurface so nothing drops below 4.5:1.


/** PR-06: Backup-stale status (Fresh <7d, Warning 7-29d, Critical >=30d). */
internal enum class BackupAge { RECENT, DUE, OVERDUE, CRITICAL, NEVER }

internal const val BACKUP_DUE_DAYS = 14L
internal const val BACKUP_OVERDUE_DAYS = 30L
internal const val BACKUP_CRITICAL_DAYS = 90L

/** Dage mellem backup og nu (mindst 0 mod uret-skævheder). */
internal fun backupAgeDays(lastBackupAt: Long, nowMillis: Long): Long =
    (nowMillis - lastBackupAt).coerceAtLeast(0L) / 86_400_000L

internal fun backupAge(lastBackupAt: Long?, nowMillis: Long): BackupAge {
    if (lastBackupAt == null) return BackupAge.NEVER
    return when (backupAgeDays(lastBackupAt, nowMillis)) {
        in 0L until BACKUP_DUE_DAYS -> BackupAge.RECENT
        in BACKUP_DUE_DAYS until BACKUP_OVERDUE_DAYS -> BackupAge.DUE
        in BACKUP_OVERDUE_DAYS until BACKUP_CRITICAL_DAYS -> BackupAge.OVERDUE
        else -> BackupAge.CRITICAL
    }
}

/** Post-session backup statuslinje under eksportknapperne. */
@Composable
internal fun BackupAgeLine(
    lastBackupAt: Long?,
    onBackup: () -> Unit,
    modifier: Modifier = Modifier,
    // A parameter so a golden can pin it. The first version read the clock inside — twice, once
    // for the step and once for the day count — which is both a drifting screenshot and two
    // readings that can straddle midnight and disagree.
    nowMillis: Long = System.currentTimeMillis()
) {
    val age = remember(lastBackupAt, nowMillis) { backupAge(lastBackupAt, nowMillis) }
    if (age == BackupAge.RECENT) return
    val text = if (lastBackupAt == null) "No backup taken" else {
        "Last backup ${backupAgeDays(lastBackupAt, nowMillis)} days ago"
    }
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = when (age) {
                BackupAge.DUE -> MaterialTheme.colorScheme.onSurfaceVariant
                BackupAge.OVERDUE -> signalPalette(SignalRole.WARNING).onTint
                else -> signalPalette(SignalRole.DANGER).onTint
            },
            modifier = Modifier.weight(1f)
        )
        // TextBlue, not `primary`: primary measures ~4.4:1 on these grounds and this is 11sp
        // text, which gets no large-text exemption. Same substitution as H2-#4 above.
        TextButton(onClick = onBackup) {
            Text(
                "BACK UP",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
                color = TextBlue
            )
        }
    }
}

            // PSM-18: Luft under hero-kortet med loft for at bevare synlighed.
private val PostSessionGapCap = 8.dp

            // PSM-18: Centreret arrangement med 24dp loft (AC-18b).
private fun centeredWithGapCap(maxGap: Dp): Arrangement.Vertical =
    object : Arrangement.Vertical {
        override fun Density.arrange(totalSize: Int, sizes: IntArray, outPositions: IntArray) {
            val consumedSize = sizes.fold(0) { a, b -> a + b }
            val leftover = (totalSize - consumedSize).coerceAtLeast(0)
            val bottomGap = leftover.coerceAtMost(maxGap.roundToPx())
            var current = leftover - bottomGap
            sizes.forEachIndexed { index, size ->
                outPositions[index] = current
                current += size
            }
        }
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostSessionFlashScreen(
    summary: AnalyticsCalculator.SessionSummary,
    isToday: Boolean,
    activePeriodization: ProgramPeriodization?,
    weekSessionsDone: Int = 0,
    weekSessionsTotal: Int = 0,
    lastBackupAt: Long? = null,
    onAdvanceWeek: () -> Unit,
    onExport: () -> Unit,
    onNavigateToBackup: () -> Unit,
    onDone: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var showAdvanceConfirm by rememberSaveable { mutableStateOf(false) }

    val effectiveDone = if (isToday) maxOf(weekSessionsDone, 1) else weekSessionsDone
    val isLastSessionInWeek = weekSessionsTotal == 0 || effectiveDone >= weekSessionsTotal
    if (showAdvanceConfirm) {
        val rollsOver = activePeriodization?.isLastWeekInBlock == true
        val nextWeek = activePeriodization?.nextWeekInBlock ?: 1
        val nextBlockName = activePeriodization?.nextBlockType?.displayName
        val currentBlockName = activePeriodization?.blockType?.displayName
        AlertDialog(
            onDismissRequest = {
                haptic.perform(TouchRole.TICK)
                showAdvanceConfirm = false
            },
            title = {
                Text(
                    text = if (rollsOver && nextBlockName != null) "Start $nextBlockName?"
                    else "Advance to Week $nextWeek?",
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() }
                )
            },
            text = {
                Text(
                    if (rollsOver && nextBlockName != null && currentBlockName != null) {
                        "Completes $currentBlockName and begins $nextBlockName (Week 1)."
                    } else {
                        "Advances active program to Week $nextWeek."
                    }
                )
            },
            confirmButton = {
                // P4-note: the only AlertDialog in the app whose confirm is a filled button
                // rather than a TextButton. Deliberate — this one is forward-going, not
                // destructive, and it is the action the lifter came to the screen for.
                IronLogPrimaryButton(
                    text = "ADVANCE",
                    onClick = {
                        haptic.perform(TouchRole.COMMIT)
                        showAdvanceConfirm = false
                        onAdvanceWeek()
                    }
                )
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        haptic.perform(TouchRole.TICK)
                        showAdvanceConfirm = false
                    },
                    modifier = Modifier.heightIn(min = SecondaryActionHeight)
                ) { Text("CANCEL") }
            }
        )
    }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
            // P26: Hairline + shadow adskiller foden fra scrollende indhold.
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth().footerTopEdge()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    BackupAgeLine(
                        lastBackupAt = lastBackupAt,
                        onBackup = onNavigateToBackup,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    // UX-01: FINISH bærer primær vægt; Export er sekundær utility-knap.
                    IronLogPrimaryButton(
                        text = "Done",
                        onClick = onDone,
                        modifier = Modifier.fillMaxWidth(),
                        height = PrimaryActionHeight
                    )
                    // UX-03: Neutral onSurface farve så Export ikke ligner afslutning.
                    TextButton(
                        onClick = onExport,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = SecondaryActionHeight),
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    ) {
                        Text(
                            "Export CSV",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    ) { paddingValues ->
        // #1 + #6: Fælles faseklassifikation for PR-note, statuschip og volumenændring.
        val isNonTestingPhase = activePeriodization?.blockType?.let {
            it == BlockType.ACCUMULATION || it == BlockType.INTENSIFICATION
        } == true
        val heroName = if (isNonTestingPhase && summary.topBlockLiftName != null)
            summary.topBlockLiftName else summary.topLiftName
        val heroDelta = if (isNonTestingPhase && summary.topBlockLiftDelta != null)
            summary.topBlockLiftDelta else summary.topLiftDelta
        // PSM-18: same condition the hero-card "if" below tests. False means the card renders
        // nothing and the periodization card is the last thing on screen.
        val heroCardPresent = summary.totalCompletedSets > 0 && heroName != null && heroDelta != null
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(paddingValues)
                .padding(
                    start = SheetPadding,
                    end = SheetPadding,
                    top = 24.dp,
        // PSM-18: 24dp luft ved hero-kort; 16dp i fallback uden hero.
                    bottom = if (heroCardPresent) 24.dp else 8.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            // PSM-18: unchanged (Arrangement.Top) whenever the hero card is present — AC-18b.
            verticalArrangement = if (heroCardPresent) Arrangement.Top
            else centeredWithGapCap(PostSessionGapCap)
        ) {
            // UX-06: the "SESSION REPORT" eyebrow is gone. Two stacked headers said one thing —
            // and the scaffold's top bar already names the session on this same screen, so it was
            // the third label above the fold before any data appeared.
            Text(
                "WORKOUT COMPLETE",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(24.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // isNonTestingPhase is hoisted above the Scaffold content Column (PSM-18).
                val prFootnote = if (summary.prsBroken == 0) {
                    if (isNonTestingPhase) "expected this phase" else "none this session"
                } else null

                val volumeDeltaText = summary.volumeDeltaKg?.let { d ->
                    val sign = if (d >= 0.0) "+" else "−"
                    "$sign${String.format(Locale.US, "%,d", kotlin.math.abs(d).roundToInt())}\u00A0KG"
                }
                val volumeDeltaCaption = remember(summary) {
                    if (summary.volumeDeltaKg == null) null else buildString {
                        append(COMPARISON_CAPTION)
                        val prev = summary.previousSessionTonnage
                        val ratio = if (prev != null && prev > 0.0) summary.totalTonnage / prev else 1.0
                        // Viser volumenretning uden overfortolkning; holder 2 linjer.
                        append(when {
                            ratio < PARTIAL_SESSION_VOLUME_RATIO -> " · shorter session"
                            ratio > 1.0f / PARTIAL_SESSION_VOLUME_RATIO -> " · last was shorter"
                            else -> {
                                val pct = ((ratio - 1.0) * 100).roundToInt()
                                if (pct == 0) "" else " · ${if (pct > 0) "+" else "−"}${
                                    kotlin.math.abs(pct)
                                }%"
                            }
                        })
                    }
                }
                val durationDeltaText = summary.durationDeltaMinutes?.takeIf { it != 0L }?.let { d ->
                    "${if (d > 0) "+" else "−"}${kotlin.math.abs(d)}\u00A0MIN"
                }
                // #8-rest: lifts the headline did not surface (rep-gated in calculator).
                val otherLifts = remember(summary) {
                    summary.liftDeltas.filterNot {
                        it.name == summary.topLiftName &&
                                kotlin.math.abs(it.deltaKg - (summary.topLiftDelta ?: 0.0)) < 0.001
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KpiBlock(
                        label = "Duration",
                        value = summary.durationMinutes.toString(),
                        unit = "MIN",
                        // Neutral chip for varighed: ændring i tid er fakta, ikke succes/fejl.
                        deltaText = durationDeltaText,
                        deltaPositive = false,
                        deltaCaption = durationDeltaText?.let { COMPARISON_CAPTION },
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    val volumeFootnote = summary.densityKgPerMin?.let { density ->
                        val dText = "${density.roundToInt()}\u00A0kg/min"
                        summary.densityDeltaPercent?.takeIf { it != 0 }?.let { pct ->
                            "$dText (${if (pct > 0) "+" else "−"}${kotlin.math.abs(pct)}%)"
                        } ?: dText
                    } ?: "all completed sets"

                    KpiBlock(
                        label = "Volume",
                        value = formatTonnage(summary.totalTonnage),
                        unit = "KG",
                        footnote = volumeFootnote,
                        deltaText = volumeDeltaText,
                        deltaPositive = (summary.volumeDeltaKg ?: 0.0) > 0.0,
                        deltaCaption = volumeDeltaCaption,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
                    // IntrinsicSize.Max sikrer at vertikal divider kan udfylde højden.
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RpeStatusKpiBlock(
                        hasRpeData = summary.hasRpeData,
                        deviation = summary.avgSignedRpeDeviation,
                        matchPercent = summary.rpeCompliancePercent,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    val showBlockPRs = isNonTestingPhase && summary.blockPRsBroken >= 0
                    KpiBlock(
                        label = if (showBlockPRs) "Block PRs" else "PRs",
                        value = (if (showBlockPRs) summary.blockPRsBroken else summary.prsBroken).toString(),
                        unit = "",
                        highlight = (if (showBlockPRs) summary.blockPRsBroken else summary.prsBroken) > 0,
                        footnote = when {
                        // UX-06: Viser eksplicit caption også ved 0 PRs for visuel balance.
                            showBlockPRs && summary.blockPRsBroken == 0 -> "none in ${activePeriodization?.blockType?.displayName}"
                            showBlockPRs -> "in ${activePeriodization?.blockType?.displayName}"
                            !showBlockPRs && summary.prsBroken == 0 -> prFootnote
                            else -> null
                        },
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
                // UX-04 / Post-session polish: info banner placed below the complete 2x2 grid.
                if (
                    activePeriodization?.blockType?.expectsLowerVolume == true &&
                    (summary.volumeDeltaKg ?: 0.0) < 0.0
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
                    ) {
                        // H2-#2: decorative icon (no onClick, no contentDescription) -> 24dp
                        // visual signifier, 8dp of air. Unchanged from the in-tile version.
                        Icon(
                            Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Lower volume expected in ${activePeriodization.blockType.displayName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
                Spacer(modifier = Modifier.height(24.dp))
// ── 3. PERFORMANCE ──
                // isNonTestingPhase, heroName, heroDelta and heroCardPresent are all hoisted
                // above the Scaffold content Column (PSM-18 needs heroCardPresent before then).

        // PSM-06: Hero-kortets overskrift matcher PR-typen (all-time vs block).
                if (heroCardPresent) {
                    val hero = heroName      // non-null copies — a smart cast does not survive
                    val delta = heroDelta    // the crossing into IndustrialSectionCard's lambda
                    IndustrialSectionCard {
                        // Primær header: Block PR i non-testing, All-Time i testing
                        // blockName rather than a smart cast on activePeriodization: hoisting
                        // isNonTestingPhase out of this lambda took the smart cast with it.
                        val blockName = activePeriodization?.blockType?.displayName
                        val primaryTitle = if (isNonTestingPhase && blockName != null && summary.topBlockLiftName != null) {
                            "e1RM vs $blockName Best"
                        } else {
                            // PSM-19: no period after "vs" — matches the block-name branch above,
                            // which is the one already photographed and approved across three
                            // rounds without comment.
                            "e1RM vs All-Time Best"
                        }

                        Text(primaryTitle, style = MaterialTheme.typography.labelSmall,
                            color = TextBlue,
                            fontWeight = FontWeight.Bold, letterSpacing = 1.sp)

                    // All-time linjen følger samme løft som hero-kortet for konsistens.
                        val allTimeForHero = remember(summary, hero) {
                            summary.liftDeltas.firstOrNull { it.name == hero }
                        }
                    // PSM-11: Korrekt delta mod hhv. blok- og all-time-baseline.
                        val blockBestIsAllTimeBest = allTimeForHero != null &&
                                formatSignedKg(delta) == formatSignedKg(allTimeForHero.deltaKg)
                        // PSM-11: "Block best, not all-time." names the basis NOT used, and it
                        // cannot stand over a line saying the two bases are the same one. When
                        // they differ it is unchanged.
                        if (isNonTestingPhase && !blockBestIsAllTimeBest) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                    // Forklarende note når hero er blok-PR men under all-time rekord.
                                text = "Block best, not all-time.",
                                style = MaterialTheme.typography.bodyMedium, // H2-#3: var labelSmall
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Colour and background come from KgDeltaChip, the string from
                        // formatSignedKg (P22) — the sign rule, including "no sign at zero",
                        // now lives beside its RPE sibling instead of in three copies here.
                        val selectionReason = when {
                            delta > 0.0 && isNonTestingPhase -> "NEW BLOCK PR"
                            delta > 0.0 -> "TOP GAIN"
                            else -> "TOP LIFT"
                        }

                        val deltaText = formatSignedKg(delta)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = selectionReason,
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = if (delta > 0.0 && isNonTestingPhase) signalPalette(SignalRole.SUCCESS).onTint
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(hero, style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    // Basis gentages ikke i chippen for at undgå tekstombrydning.
                            }
                    // Genbruger lokal primitiv uden unødig boxing.
                            KgDeltaChip(
                                text = deltaText,
                                role = if (delta > 0.0) SignalRole.SUCCESS else SignalRole.NEUTRAL
                            )
                        }

                        // Sekundær sammenligning (all-time i non-testing, block i testing)
// H1-#1 + H2-#5-fallback: divider + forklarende label gør øvelsesreferencerne
// entydige uden datamodel-ændring; delta får samme chip-form som øvrige kg-deltaer.
                        if (isNonTestingPhase && allTimeForHero != null) {
                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                            Spacer(modifier = Modifier.height(8.dp))
                            if (blockBestIsAllTimeBest) {
                    // PSM-11: Markerer når all-time og blok-rekord falder sammen.
                                Text(
                                    text = "Block best is also the all-time best.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Text(
                                    text = "All-time — same lift",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        // Not "All-time: <lift>": the section label directly above
                                        // already says "same lift", and the hero names it. Three
                                        // mentions of one exercise inside one card.
                                        text = "vs all-time best",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        modifier = Modifier.weight(1f)
                                    )
                                    KgDeltaChip(
                                        text = formatSignedKg(allTimeForHero.deltaKg),
                    // Positiv PR-delta vises altid med succes-signal.
                                        role = if (allTimeForHero.deltaKg > 0.0) SignalRole.SUCCESS
                                        else SignalRole.NEUTRAL
                                    )
                                }
                            }
                        }

                        // The KPI tile counts every block PR; showing only the hero left the rest
                        // unaccounted for — "Block PRs 3" against a single named lift.
                        val otherBlockPRs = remember(summary, hero) {
                            summary.blockLiftDeltas.filter { it.deltaKg > 0.0 && it.name != hero }
                        }
                        if (isNonTestingPhase && otherBlockPRs.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                    // UX-08: Tydelig PR-tæller og mærkat adskilt fra blok-PRs.
                                text = otherBlockPRs.size.let { n ->
                                    val block = activePeriodization?.blockType?.displayName ?: "block"
                                    if (n == 1) "Another $block PR" else "$n more $block PRs"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            otherBlockPRs.forEach { lift ->
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                // UX-02: bodyMedium sikrer tilstrækkelig tekststørrelse og kontrast.
                                        text = lift.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        modifier = Modifier.weight(1f)
                                    )
                                    KgDeltaChip(
                                        text = formatSignedKg(lift.deltaKg),
                                        role = SignalRole.SUCCESS
                                    )
                                }
                            }
                        }
                    }
                } else if (summary.totalCompletedSets > 0) {
                // UX-11: Eksplicit tekst ved manglende sammenligningsgrundlag.
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
                    ) {
                        Icon(
                            Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Nothing to compare against yet — this session sets the baseline",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
            // PSM-17: Empty state når session lukkes uden gennemførte sæt.
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
                    ) {
                        Icon(
                            Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "No sets completed — nothing was recorded.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                // ── 4. STATUS ZONE (#14): always renders, never a dead slab ──
                Spacer(modifier = Modifier.height(16.dp))
                when {
                    isToday && activePeriodization != null -> IndustrialSectionCard {
            // LX27: Undgår gentagelse af programnavn fra top-baren.
                        Text("Periodization", style = MaterialTheme.typography.labelSmall, color = TextBlue, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        Spacer(modifier = Modifier.height(12.dp))
                        if (isLastSessionInWeek) {
                            // #2 (P3): advance is SECONDARY (outlined), never a parallel filled/tonal
                            // primary competing with DONE. #1: 56dp (post-heavy-set motoric degradation),
                            // guarded by the confirm dialog above, haptic on trigger.
                            IronLogTertiaryButton(
                                onClick = {
                                    haptic.perform(TouchRole.TICK)
                                    showAdvanceConfirm = true
                                },
                                modifier = Modifier.fillMaxWidth(),
                                // 56dp, not the tier's 48dp default: #1 — post-heavy-set motoric
                                // degradation. Outlined rather than filled so it never competes
                                // with DONE, which is the #2 (P3) decision this button carries.
                                height = PrimaryActionHeight,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Text(
                                    text = if (activePeriodization.isLastWeekInBlock) "START ${activePeriodization.nextBlockType.displayName.uppercase(Locale.US)}"
                                    else "ADVANCE TO WEEK ${activePeriodization.nextWeekInBlock}",
            // PSM-N3: 18sp bold sikrer overholdelse af WCAG kontrastkrav.
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            // #2: helper sentence replaced by icon+text status chip (meaning via icon+text, not reading)
                            ReportStatusChip(icon = Icons.AutoMirrored.Filled.ArrowForward, text = "Advances program")
                        } else {
                            // #1 (A2): not the last session of the week -> NO tappable advance. Read-only
                            // recognition chip (Surface, no onClick -> no ripple/clickable affordance).
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
            // Inkluderer igangværende session i ugetæller før transaktions-commit.
                                        text = "session $effectiveDone of $weekSessionsTotal",

                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
            // PSM-16: Ingen trailing spacer mod uønsket dobbelt bundluft.
                        }
                    }

                    isToday -> IndustrialSectionCard {
                        Text(
                            "Status",
                            style = MaterialTheme.typography.labelSmall,
                            // P15: TextBlue is the kicker colour (H2-#4); primary was drift —
                            // this card and Periodization sat 70 lines apart with two colours.
                            color = TextBlue,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            "No active program",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "No program to advance.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    else -> IndustrialSectionCard {
                        Text(
                            "Status",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextBlue,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            "Past session",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Program marker only advances for today.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            // PSM-18: Spacer justeret for at forhindre unødig forskydning.
                if (heroCardPresent) {
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }



            // RPE indtastes via numpad med halve trin.

            // #10: SSOT for kg-delta-chips: positiv = success, neutral = surfaceVariant.
@Composable
private fun KgDeltaChip(
    text: String,
    role: SignalRole,
    modifier: Modifier = Modifier
) {
    val palette = signalPalette(role)
    Surface(
        color = palette.tint,
        border = palette.border?.let { BorderStroke(1.dp, it) },
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = DataFontFamily,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = palette.onTint,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

// VOL-01 (K2): round, do not truncate.
private fun formatTonnage(v: Double): String =
    String.format(Locale.US, "%,d", v.roundToInt())

            // #15: PR-status markeres med succesfarve frem for markeringsfarve.
@Composable
private fun KpiBlock(
    label: String,
    value: String,
    unit: String,
    highlight: Boolean = false,
    emphasis: Boolean = false,
    footnote: String? = null,
    deltaText: String? = null,
    deltaPositive: Boolean = false,
    deltaCaption: String? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (highlight) signalPalette(SignalRole.SUCCESS).tint else MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(width = if (emphasis) 2.dp else 1.dp, color = CardHairline),
        modifier = modifier
    )
    {
            // PSM-07: Lodret centrering af indhold i den lavere flise.
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        )
        {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium, // H2-#3: min 12sp
                    color = if (highlight) signalPalette(SignalRole.SUCCESS).onTint else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                    maxLines = 1
                )
            }
            // PSM-07: no weighted spacer here. This one is the whole finding — it put half the
            // tile's slack between the label and the number, so the number's position depended
            // on how much content happened to sit below it.
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = DataFontFamily,
                        fontWeight = FontWeight.Black,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                if (unit.isNotBlank()) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = unit,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (highlight) signalPalette(SignalRole.SUCCESS).onTint else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
            }
            // LX24: Fodnote præciserer om beregning gælder alle sæt eller topsæt.
            if (footnote != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = footnote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
            // H1-#4: kg-delta i standard containerform (shapes.medium, tnum).
if (deltaText != null) {
    Spacer(modifier = Modifier.height(6.dp))
    // Deliberately NOT signalRoleForDelta: a fall here is usually the block doing its job,
    // and the comment above has forbidden the error colour for it since this tile was built.
    // Negative reads neutral, and the caller explains why in deltaCaption / contextNote.
    KgDeltaChip(
        text = deltaText,
        role = if (deltaPositive) SignalRole.SUCCESS else SignalRole.NEUTRAL
    )
}
            // LX25: bodySmall (12sp Inter) til sekundære annoteringer.
            if (deltaCaption != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = deltaCaption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostWorkoutSurveyDialog(
    onDismiss: () -> Unit,
    onSubmit: (Int?, Int?, Float?, Double?) -> Unit,
    programName: String? = null,
    incompleteSets: Int = 0
) {
    val haptic = LocalHapticFeedback.current
    // #1: Ubesvaret skala persisteres som null for at beskytte data-integritet.
    var sleep by rememberSaveable { mutableStateOf<Int?>(null) }
    var stress by rememberSaveable { mutableStateOf<Int?>(null) }
    var rpe by rememberSaveable { mutableStateOf<Float?>(null) }
    // AC6: kept as the raw string so a half-typed "8" never becomes a bodyweight of 8 kg. It is
    // parsed once, on submit, and anything unparseable submits as null — the same "no reading"
    // the three scales above use for an untouched row.
    var bodyweight by rememberSaveable { mutableStateOf("") }
    var showCancelDialog by rememberSaveable { mutableStateOf(false) }
    if (showCancelDialog) {
        IronLogConfirmDialog(
            title = "Discard survey?",
            body = "Workout will remain active.",
            confirmLabel = "DISCARD",
            onConfirm = { showCancelDialog = false; onDismiss() },
            onDismiss = { showCancelDialog = false },
            dismissLabel = "KEEP EDITING"
        )
    }
    // P13: Veto placeres i confirmValueChange så scrim-tap fanges før lukning.
    val surveySheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { value ->
            if (value == SheetValue.Hidden) {
                showCancelDialog = true
                false
            } else true
        }
    )
    ModalBottomSheet(
        onDismissRequest = { showCancelDialog = true },
        sheetState = surveySheetState,
        dragHandle = null,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())   // #2-guard: anchors add height; keep SAVE/CANCEL reachable
                // PSM-N1: Bundfrigang over navigation bar for scrollende indhold.
                .navigationBarsPadding()
                .padding(horizontal = SheetPadding, vertical = SheetPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "Session Metrics",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!programName.isNullOrBlank()) {   // F5 + #5 (K13): a program NAME is prose -> Inter titleSmall, not mono labelMedium (matches the already-fixed Notes subtitle rule)
                Text(
                    text = programName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            Text(
                text = "Optional recovery and exertion metrics.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp)
            )
            // PSM-05: Advarsel ved uloggede sæt bruger SignalRole.WARNING med ikon.
            if (incompleteSets > 0) {
                Surface(
                    color = signalPalette(SignalRole.WARNING).tint,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = SignalAmberOnTint,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (incompleteSets == 1) "1 incomplete set"
                            else "$incompleteSets incomplete sets",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = DataFontFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.Bold,
                            // 6.46:1 light, 8.44:1 dark on this tint — the same pairing the
                            // critical scale cell uses, measured in the same round.
                            color = SignalAmberOnTint
                        )
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
            SegmentedGridRow(
                label = "Sleep Quality",
                options = listOf(1, 2, 3, 4, 5),
                selectedValue = sleep,
                onValueChange = {
                    sleep = it; haptic.perform(TouchRole.TICK)
                },
                display = { it.toString() },
                criticalCondition = { it <= 2 },
                startLabel = "Poor",
                endLabel = "Good"
            )
            SegmentedGridRow(
                label = "Life Stress",
                options = listOf(1, 2, 3, 4, 5),
                selectedValue = stress,
                onValueChange = {
                    stress = it; haptic.perform(TouchRole.TICK)
                },
                display = { it.toString() },
                criticalCondition = { it >= 4 },
                startLabel = "Low",
                endLabel = "High"
            )
            SegmentedGridRow(
                label = "Session RPE",
                options = SESSION_RPE_WHOLE,            // #1-bredde: primary row, 5 cells (~62dp @360dp)
                interleavedOptions = SESSION_RPE_HALF,  // half-steps inset under the primary gaps
                selectedValue = rpe,
                onValueChange = {
                    rpe = it; haptic.perform(TouchRole.TICK)
                },
                display = { formatRpe(it) },
                criticalCondition = { it >= 9f },
                startLabel = "Light",
                endLabel = "Maximal"
            )
            Spacer(Modifier.height(20.dp))
            IronLogTextField(
                value = bodyweight,
                onValueChange = { input: String ->
                    // Digits and one separator. Filtering on input rather than validating on
                    // submit means the field cannot hold something it will silently discard.
                    val cleaned = input.replace(',', '.').filter { it.isDigit() || it == '.' }
                    if (cleaned.count { it == '.' } <= 1 && cleaned.length <= 6) bodyweight = cleaned
                },
                label = { Text("Bodyweight (kg)") },
                placeholder = { Text("Optional") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(40.dp))
            IronLogPrimaryButton(
                text = "SAVE & FINISH",
                onClick = {
                    haptic.perform(TouchRole.COMMIT)
                    onSubmit(sleep, stress, rpe, bodyweight.toDoubleOrNull()?.takeIf { it > 0.0 })
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            IronLogTertiaryButton(
                onClick = { showCancelDialog = true },
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) { Text("CANCEL", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}


@Composable
fun <T> SegmentedGridRow(
    label: String,
    options: List<T>,
    selectedValue: T?,          // #1: nullable -> null renders as "no button selected"
    // PSM-02: Gentaget tryk fravælger skalaen (returnerer null).
    onValueChange: (T?) -> Unit,
    display: (T) -> String,
    criticalCondition: (T) -> Boolean = { false },
    startLabel: String? = null,
    endLabel: String? = null,
    // Valgfri indskudt sekundærrække centreret mellem primære felter.
    interleavedOptions: List<T>? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            // PSM-03: one group for the whole scale. It spans BOTH bands on purpose — the
            // half-steps are more values on the same scale, not a second control, and a
            // screen reader has no other way to learn that 8 and 8.5 exclude each other.
            .selectableGroup()
    ) {
        Text(
            text = label.uppercase(Locale.ENGLISH),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            // PSM-08: TextBlue, not primary. The report screen replaced exactly this colour
            // twice (H2-#4, then P15) because primary measures 4.73:1 in dark; the sheet kept
            // the one both rounds rejected. TextBlue measures 9.65:1 dark, 8.72:1 light.
            color = TextBlue,
            modifier = Modifier
                .padding(bottom = 8.dp, start = 4.dp)
                // PSM-03: a heading, so TalkBack can jump between the three scales instead of
                // swiping through fourteen cells to reach the next one.
                .semantics { heading() }
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(SecondaryActionHeight)
                // PSM-04: ControlBorder sikrer mindst 3:1 kontrast på feltgrænser.
                .border(1.dp, ControlBorder, IronLogCompactShape)
                .clip(IronLogCompactShape)
        ) {
            options.forEachIndexed { index, option ->
                SegmentedGridCell(
                    text = display(option),
                    isSelected = selectedValue == option,
                    isCritical = criticalCondition(option),
                    drawTrailingDivider = index < options.size - 1,
                    onClick = { onValueChange(if (selectedValue == option) null else option) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        // #1-bredde: inset secondary row. Outer Row carries the half-cell leading/
        // trailing offset via weight(0.5f) spacers; the inner bordered band takes
        // weight(size) so its cells match the primary row's cell width exactly.
        if (!interleavedOptions.isNullOrEmpty()) {
            Spacer(Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                Spacer(Modifier.weight(0.5f))
                Row(
                    modifier = Modifier
                        .weight(interleavedOptions.size.toFloat())
                        .height(SecondaryActionHeight)
                        .border(1.dp, ControlBorder, IronLogCompactShape)
                        .clip(IronLogCompactShape)
                ) {
                    interleavedOptions.forEachIndexed { index, option ->
                        SegmentedGridCell(
                            text = display(option),
                            isSelected = selectedValue == option,
                            isCritical = criticalCondition(option),
                            drawTrailingDivider = index < interleavedOptions.size - 1,
                            onClick = { onValueChange(if (selectedValue == option) null else option) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.weight(0.5f))
            }
        }
        if (startLabel != null || endLabel != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, start = 4.dp, end = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = startLabel.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = endLabel.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// PSM-N2: the two bands used to carry a copy of this each, under a comment asking whoever came
// next to keep them in sync. Four of this round's fixes land inside it — four chances to change
// one copy and forget the other.
@Composable
private fun SegmentedGridCell(
    text: String,
    isSelected: Boolean,
    isCritical: Boolean,
    drawTrailingDivider: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    // Read outside drawBehind: ControlBorder is a @Composable getter and the draw lambda is not
    // a composable scope.
    val dividerColor = ControlBorder
    val bgColor = when {
        isSelected && isCritical -> signalPalette(SignalRole.WARNING).tint
        isSelected -> MaterialTheme.colorScheme.primaryContainer
        else -> Color.Transparent
    }
    val textColor = when {
        isSelected && isCritical -> signalPalette(SignalRole.WARNING).onTint
        // PSM-01: SelectionBlueOnTint, not primary — 4.24:1 light and 3.13:1 dark on this fill,
        // against 6.46:1 and 8.44:1 for the amber cell beside it. The app rendered the flagged
        // answer clearly and the ordinary one poorly. See the token's note in Theme.kt.
        isSelected -> SelectionBlueOnTint
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Box(
        modifier = modifier
            .fillMaxHeight()
            .background(bgColor)
            // PSM-03: selectable, not clickable. clickable announces "double tap to activate"
            // and says nothing about what is chosen; this carries the radio role and the
            // selected state into the accessibility tree.
            .selectable(
                selected = isSelected,
                role = Role.RadioButton,
                onClick = {
                    haptic.perform(if (isSelected) TouchRole.TOGGLE_OFF else TouchRole.TOGGLE_ON)
                    onClick()
                }
            )
            .drawBehind {
                if (drawTrailingDivider) {
                    drawLine(
                        color = dividerColor,
                        start = Offset(size.width, 0f),
                        end = Offset(size.width, size.height),
                        strokeWidth = 1.dp.toPx()
                    )
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontFamily = DataFontFamily,
                fontFeatureSettings = "tnum",
                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium
            ),
            color = textColor
        )
    }
}

// #2: icon+text status chip. Plain Surface (NOT clickable) -> no ripple, no
// button affordance; meaning carried by icon + text, never color alone (S10).
@Composable
private fun ReportStatusChip(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}


@Composable
private fun RpeStatusKpiBlock(
    hasRpeData: Boolean,
    deviation: Float?,
    matchPercent: Int,
    modifier: Modifier = Modifier
) {
    val statusLabel: String
    val statusIcon: ImageVector
    when {
        !hasRpeData || deviation == null -> { statusLabel = "No RPE"; statusIcon = Icons.Default.Remove }
        kotlin.math.abs(deviation) < RPE_DEVIATION_DEADBAND -> { statusLabel = "On plan"; statusIcon = Icons.Default.GpsFixed }
        deviation > 0f -> { statusLabel = "Over"; statusIcon = Icons.Default.ArrowUpward }
        else -> { statusLabel = "Under"; statusIcon = Icons.Default.ArrowDownward }
    }
    val deviationText = when {
        !hasRpeData || deviation == null -> "—"
        kotlin.math.abs(deviation) < 0.001f -> "±0.0"
        else -> formatSignedRpeDev(deviation)
    }
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, CardHairline),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            // PSM-09: Ensartet casing ("RPE Match") på tværs af KPI-fliser.
            Text("RPE Match", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp, maxLines = 1)
            Spacer(modifier = Modifier.height(8.dp))
            // UX-05: Viser tankestreg og forklarende tekst når ingen RPE er logget.
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
                Text(deviationText, style = MaterialTheme.typography.headlineMedium.copy(fontFamily = DataFontFamily, fontWeight = FontWeight.Black, fontFeatureSettings = "tnum"), color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                if (hasRpeData && deviation != null) {
                    // UX-07: Enkel "RPE"-enhed ved siden af værdien for konsistent KPI-layout.
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "RPE",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
            }
            // UX-10: Statuslinje placeret under værdien svarende til delta-chippen.
            if (hasRpeData && deviation != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(statusIcon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(statusLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            // LX28: Præciserer andel af sæt på plan som supplement til gennemsnitlig afvigelse.
            Text(
                // UX-05: "—" here was the third dash. The tile has no number to qualify in this
                // state, so the slot says why rather than repeating that there is nothing.
                // "this session" dropped: the whole screen is one session.
                if (hasRpeData) "$matchPercent% of sets on plan" else "no RPE logged",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
        }
    }
}
