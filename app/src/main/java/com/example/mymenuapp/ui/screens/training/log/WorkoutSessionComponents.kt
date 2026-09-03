package com.example.mymenuapp.ui.screens.training.log

import com.example.mymenuapp.ui.theme.footerTopEdge
import com.example.mymenuapp.ui.theme.PlaceholderAlpha
import com.example.mymenuapp.ui.theme.IronLogCompactShape
import com.example.mymenuapp.ui.theme.TextBlue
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

/**
 * UI2-#5: én kolonne-spec for BÅDE header-rækken i [ExerciseGridCard] og
 * værdi-rækkerne i [UnifiedSetRow]. De to var uenige om vægtene
 * (0.12/0.30/0.22/0.22/0.14 mod 0.14/0.35/0.26/0.25), men det var kun den
 * halvdel man kunne se i tallene.
 *
 * Den anden halvdel er strukturel: rækkens fire vægte ligger i en indre
 * `Row(weight(1f))`, så de normaliseres over bredden UDEN check-kolonnen og
 * UDEN de tre lodrette dividere. Headeren fordelte sine fem vægte over hele
 * bredden. Havde man bare kopieret tallene over, ville kolonnerne stadig ikke
 * flugte — headeren skal spejle strukturen. Derfor ligger divider-bredden og
 * check-bredden også her: de er en del af specen, ikke pynt.
 *
 * Ændrer du én vægt, ændrer du begge steder. Det er hele pointen.
 */
private const val COL_WEIGHT_SET = 0.14f
private const val COL_WEIGHT_KG = 0.35f
private const val COL_WEIGHT_REPS = 0.26f
private const val COL_WEIGHT_RPE = 0.25f
/**
 * LX5: this used to carry a painted 1dp rule in the value rows and nothing in the header.
 * The rule measured 1.12:1 on white and 1.04:1 on the dark surface — drawn, and not
 * visible in either theme. It is now a bare gutter in both places.
 *
 * The width stays 1dp and stays in both rows: it is part of the column spec above, and the
 * measured header/row alignment (0.18–0.36dp of spread across all five columns) depends on
 * the header mirroring the row's structure exactly. Deleting the Spacer, rather than just
 * its background, would move the header off its values.
 */
private val ColumnDividerWidth = 1.dp

/**
 * LX23: the gutter between the RPE cell and `Log set` — the only one of the four that is not 1dp.
 *
 * Measured on the device, all four targets in a set row abutted at 3px = **1.1dp**: weight
 * `[162,546][451,678]`, reps `[454,…]`, RPE `[672,…]`, log `[882,…]`. Three of those gaps separate
 * one editable number from another, and a mis-tap costs a glance. The fourth separates editing a
 * number from **writing the set to the database**, and 1.1dp of margin for that is the wrong
 * trade under sweat, chalk and fatigue — the exact conditions this screen is used in.
 *
 * 8dp is the standard minimum spacing between adjacent touch targets. It is paid proportionally
 * by all four weighted columns rather than by one of them, because the header mirrors the row's
 * structure weight for weight (see [COL_WEIGHT_SET]) and taking it from a single column would put
 * the two out of alignment. After the change the narrowest touch target is RPE at 73.5dp wide and
 * 48dp tall; `SET` drops to 41.2dp and is a label, not a target.
 */
private val CheckColumnGutter = 8.dp
private val CheckColumnWidth = 56.dp

/**
 * LX29f: the shared width of the two set-card action pills, so the pair is symmetric about
 * the card's axis instead of two different-sized shapes hung in the left margin.
 *
 * 144dp comes from a screenshot: "Remove Sets" wrapped to 142dp at fontScale 1.0 (measured
 * 391px at 2.75px/dp), "Add Set" to 105dp. It is a MINIMUM — see SetActionPill for why the
 * longer label is allowed to push past it rather than be clipped.
 */
private val SetActionPillMinWidth = 144.dp

private val SESSION_RPE_WHOLE = listOf(6f, 7f, 8f, 9f, 10f)
private val SESSION_RPE_HALF = listOf(6.5f, 7.5f, 8.5f, 9.5f)

private const val PARTIAL_SESSION_VOLUME_RATIO = 0.5f

/**
 * What the Duration and Volume deltas are measured against.
 *
 * Was "vs last same workout" — the same words, written out at both call sites. "last same workout"
 * is not a phrase: it stacks two determiners and leaves the reader to work out that "same" means
 * the same PROGRAM DAY, not the previous session of any kind. That distinction is the whole point
 * of the comparison, so it is the part that has to survive.
 *
 * The day is not interpolated because the screen already names it: the top bar reads
 * "TODAY · UPPER 1 - STRENGTH" above this. Repeating it in two captions inside one 2x2 grid would
 * push both onto a third line for information already on screen.
 *
 * Three words, and that is a constraint rather than a preference. "vs same workout last time" was
 * tried and measured on the render: it wrapped to two lines in BOTH tiles and in Volume it took
 * "· −1%" onto a third, adding back the height the context note had just been moved out to
 * reclaim. "last time" is what got cut — "vs" already means "against the previous one", so the
 * phrase was paying two words for an implication it had anyway.
 */
private const val COMPARISON_CAPTION = "vs same workout"

/**
 * How far the average RPE has to sit from plan before the card claims a direction.
 *
 * RPE is logged in halves, so a mean deviation of 0.1 is below the resolution of the input.
 * Labelling it "Under" with a downward arrow read as a finding about the session when it was
 * rounding. Half a step is the smallest deviation that can mean anything.
 */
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

    // Only the completed branch renders this, so an open session no longer builds a string per row
    // per set logged and throws it away. `isReadOnly` is a remember KEY, not just a read: "Edit
    // Sets" flips it on a completed session without touching the targets or the set list, and a
    // lambda that reads a value it is not keyed on keeps answering with the old one.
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
                        // LX12: on a completed session the result IS the content. This used to
                        // give the emphasized line to "Next: …" and the small grey one to what
                        // was actually lifted — the forecast louder than the fact, on the one
                        // screen that exists to show the fact. Roles swapped; both lines stay.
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
                    // LX29: grouped, not flung apart. `SpaceBetween` put ADD SET against the
                    // card's left edge and REMOVE SETS against its right — roughly 250dp of
                    // empty card between two controls that act on the SAME list of sets. The
                    // layout was saying they are unrelated, and the eye had to cross the whole
                    // card to find the second one.
                    //
                    // 24dp instead: enough separation that a thumb aiming at the frequent,
                    // constructive control does not catch the rare, mode-switching one — the
                    // slip-safety the wide split was presumably for — while still reading as one
                    // group of actions belonging to the table above them. Same conclusion as
                    // PB5b reached about the builder's day row, where the protection had been
                    // put on one side only.
                    // LX29e: two matching pills, after three wrong answers — worth recording
                    // which three, because each was wrong for a different reason.
                    //
                    //   1. Bare TextButtons flung to opposite card edges. No form at all, and
                    //      SpaceBetween denied that the two act on the same list.
                    //   2. Two half-width tier buttons (the sheet-footer recipe). Right family,
                    //      wrong scale: in a footer two buttons ARE the event; here they took as
                    //      much area as the set rows they serve.
                    //   3. One contained, one bare, to encode that Add is frequent and Remove is
                    //      rare. Defensible on paper; on screen it read as a button that failed
                    //      to draw its background.
                    //
                    // The mistake behind all three was reaching for the BUTTON vocabulary. This
                    // app's quiet container is the PILL — the 0/3 count badge, the date strip's
                    // number, the timer's interval chip. A pill says "small thing you can press"
                    // without claiming a footer's weight. Two of them, matched, is what the row
                    // needed from the start.
                    //
                    // Matched, not mismatched: the frequency difference is carried by COLOUR
                    // (Add in primary, Remove in onSurfaceVariant), which is a channel that does
                    // not change the silhouette. Shape says "these are the same kind of thing";
                    // colour says which one you usually want.
                    //
                    // LX29f: geometrien, efter formen. Målt på skærmen sad parret i venstre
                    // kant med ~115dp tomt kort til højre, og de to piller var 105dp og 142dp
                    // brede. Begge dele rettes her, og de er to forskellige fejl:
                    //
                    //   * Centreret i stedet for venstrestillet. Parret betjener HELE tabellen
                    //     over sig, ikke dens venstre kolonner; at hænge det i den ene kant
                    //     pegede på SET-kolonnen. Kortets akse løber nu gennem mellemrummet.
                    //   * Ens bredde via widthIn(min), ikke wrap. To piller der er ens i alt
                    //     andet og forskellige i bredde ligner en fejl, ikke et hierarki — og
                    //     minimum-bredden holder samtidig pillen i ro når "Remove Sets" bliver
                    //     til det kortere "Done", hvor wrap ville lade den hoppe i bredden midt
                    //     i en tilstandsskifte.
                    //
                    // widthIn(min = ...) og ikke width(...): ved store fontScale-værdier vokser
                    // den længste label forbi minimum og pillen følger med i stedet for at
                    // klippe teksten. Symmetrien er så det der ryger, ikke læsbarheden — samme
                    // prioritering som PB6 traf for builderens kolonner.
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
                            tint = MaterialTheme.colorScheme.primary,
                            onClick = onAddSet
                        )
                        SetActionPill(
                            label = if (isDeleteMode) "Done" else "Remove Sets",
                            icon = if (isDeleteMode) Icons.Default.Check else Icons.Default.RemoveCircleOutline,
                            tint = if (isDeleteMode) MaterialTheme.colorScheme.error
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

/** UI2-#5: én label-stil for hele header-rækken, så kun bredden varierer. */
@Composable
private fun SetGridHeaderLabel(text: String, modifier: Modifier) {
    Text(
        text,
        modifier,
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.labelSmall.copy(
            fontFamily = DataFontFamily,
            fontWeight = FontWeight.Bold,
            fontFeatureSettings = "tnum"
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnifiedSetRow(
    exerciseId: Long,
    isFocused: Boolean = false,
    set: SetInput,
    activeInputFlow: StateFlow<ActiveInputTarget?>,
    onToggleCompleted: (Boolean) -> Unit,
    onUpdateSet: (weight: Double, reps: Int, rpe: Float?) -> Unit,
    onCellTap: (AdjustType, String) -> Unit,
    onDelete: () -> Unit,
    targetWeight: Double? = null,
    targetReps: Int? = null,
    targetRpe: Float? = null,
    weightIncrement: Double = 2.5,
    isReadOnly: Boolean = false,
    isDeleteMode: Boolean = false
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val weightText = remember(set.weight) { formatWeight(set.weight) }
    val repsText = remember(set.reps) { set.reps.toString() }
    val isCompleted = set.isCompleted
    // K24 SSOT: completed = 0.7f (AA-gulv) — fungerer også som deuteranopi-cue (#6).
    val rowAlpha by animateFloatAsState(
        targetValue = if (isCompleted) 0.7f else 1f,
        label = "rowAlpha"
    )
    val currentOnToggleCompleted by rememberUpdatedState(onToggleCompleted)
    val currentIsCompleted by rememberUpdatedState(isCompleted)
    /**
     * LX15: the marker promises a tap, so it may not outlive the tap.
     *
     * The check column is `clickable(enabled = !isReadOnly)`. Until LX1 the two could not
     * disagree — the target only existed as a consequence of toggling a set, and a read-only
     * page cannot be toggled — so nothing guarded it. Seeding on page load removed that
     * accident: a COMPLETED session that still holds an unlogged set (the survey lets you
     * finish with one) would now paint the solid primary check on a row that does nothing.
     *
     * `isReadOnly` here is the call site's `setReadOnly`, which already accounts for the
     * Edit Sets mode, so editing a finished session keeps its marker.
     */
    // LX14 tilføjede && !isDeleteMode: mens delete-mode er aktiv bærer ✓-kolonnen det røde
    // ⊖, og en række der samtidig viser den solide blå "log mig"-zone ville tilbyde to
    // modsatrettede handlinger på samme punkt. Markøren kommer igen når tilstanden lukkes.
    val showFocus = isFocused && !isReadOnly && !isDeleteMode
    key(set.id) {
        val dismissState =
            rememberSwipeToDismissBoxState(positionalThreshold = { with(density) { 80.dp.toPx() } })
        LaunchedEffect(dismissState.currentValue) {
            when (dismissState.currentValue) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    haptic.perform(TouchRole.TOGGLE_ON); onToggleCompleted(
                        true
                    ); dismissState.snapTo(SwipeToDismissBoxValue.Settled)
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    haptic.perform(TouchRole.TOGGLE_OFF); onToggleCompleted(
                        false
                    ); dismissState.snapTo(SwipeToDismissBoxValue.Settled)
                }
                else -> {}
            }
        }
        SwipeToDismissBox(
            state = dismissState,
            backgroundContent = {
                val direction = dismissState.targetValue
                if (direction != SwipeToDismissBoxValue.Settled) {
                    val bgColor = if (direction == SwipeToDismissBoxValue.EndToStart)
                        MaterialTheme.colorScheme.surfaceVariant
                    else
                        MaterialTheme.colorScheme.primaryContainer
                    val icon = if (direction == SwipeToDismissBoxValue.EndToStart)
                        Icons.Default.Close else Icons.Default.Check
                    val iconTint = if (direction == SwipeToDismissBoxValue.EndToStart)
                        MaterialTheme.colorScheme.onSurfaceVariant
                    else
                        MaterialTheme.colorScheme.onPrimaryContainer
                    val alignment = if (direction == SwipeToDismissBoxValue.EndToStart)
                        Alignment.CenterEnd else Alignment.CenterStart
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(bgColor)
                            .padding(horizontal = 20.dp),
                        contentAlignment = alignment
                    ) {
                        Icon(icon, contentDescription = null, tint = iconTint)
                    }
                }
            },
            enableDismissFromStartToEnd = !isReadOnly,
            enableDismissFromEndToStart = !isReadOnly
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(SetRowHeight)
                    .then(
                        if (showFocus && !isCompleted) {
                            Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .border(BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary), RoundedCornerShape(4.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                        } else {
                            Modifier
                        }
                    )
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .alpha(rowAlpha),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // LX14: this cell used to TURN INTO the delete button — the red ⊖ replaced
                    // the set's number, so while deciding WHICH set to remove the only
                    // identifier was gone and rows were chosen by position. The number now
                    // never leaves; the delete action lives in the ✓ column, which is the
                    // row's action column in every other mode too.
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(COL_WEIGHT_SET)
                            .fillMaxHeight()
                    ) {
                        // LX31: bodyLarge (16sp), was bodyMedium (14sp). The set index was the
                        // smallest thing in its own row — 14sp AND dimmed to onSurfaceVariant,
                        // quiet on two channels at once — while it answers the question a
                        // lifter mid-session actually asks: which set am I on.
                        //
                        // 16sp, not 18: the values are 18sp after LX30, and the index should
                        // stay a rung below the numbers it labels. It keeps onSurfaceVariant
                        // for the same reason — an index is not data. If it still reads too
                        // quiet, the next lever is that colour, not another 2sp.
                        Text(
                            text = "${set.setNumber}",
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontFamily = DataFontFamily,
                                fontFeatureSettings = "tnum"
                            )
                        )
                    }
                    Spacer(Modifier.width(ColumnDividerWidth))
                    SwipeAdjustCell(
                        currentValue = set.weight,
                        activeInputFlow = activeInputFlow,
                        setId = set.id,
                        adjustType = AdjustType.WEIGHT,
                        fallbackText = weightText,
                        isCompleted = isCompleted,
                        modifier = Modifier.weight(COL_WEIGHT_KG),
                        step = weightIncrement,
                        targetValue = targetWeight,
                        isReadOnly = isReadOnly,
                        onCommit = { newValue -> onUpdateSet(newValue, set.reps, set.rpe) },
                        onTap = { onCellTap(AdjustType.WEIGHT, weightText) }
                    )
                    Spacer(Modifier.width(ColumnDividerWidth))
                    SwipeAdjustCell(
                        currentValue = set.reps.toDouble(),
                        activeInputFlow = activeInputFlow,
                        setId = set.id,
                        adjustType = AdjustType.REPS,
                        fallbackText = repsText,
                        isCompleted = isCompleted,
                        modifier = Modifier.weight(COL_WEIGHT_REPS),
                        step = 1.0,
                        targetValue = targetReps?.toDouble(),
                        onCommit = { newValue ->
                            onUpdateSet(
                                set.weight,
                                newValue.toInt(),
                                set.rpe
                            )
                        },
                        isReadOnly = isReadOnly,
                        onTap = { onCellTap(AdjustType.REPS, repsText) }
                    )
                    Spacer(Modifier.width(ColumnDividerWidth))
                    SwipeAdjustCell(
                        currentValue = set.rpe?.toDouble() ?: 0.0,
                        activeInputFlow = activeInputFlow,
                        setId = set.id,
                        adjustType = AdjustType.RPE,
                        fallbackText = set.rpe?.let { formatRpe(it) } ?: "-",
                        isCompleted = isCompleted,
                        modifier = Modifier.weight(COL_WEIGHT_RPE),
                        step = 0.5,
                        targetValue = targetRpe?.toDouble(),
                        onCommit = { newValue ->
                            onUpdateSet(
                                set.weight,
                                set.reps,
                                newValue.toFloat()
                            )
                        },
                        isReadOnly = isReadOnly,
                        // All three cells route to the numpad. RPE used to open an inline chip
                        // row instead — removed: it was a second way to enter one of the three
                        // numbers, and the numpad already steps RPE in halves.
                        onTap = { onCellTap(AdjustType.RPE, set.rpe?.let { formatRpe(it) } ?: "") }
                    )
                }
                Spacer(Modifier.width(CheckColumnGutter))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .width(CheckColumnWidth)
                        .fillMaxHeight()
                        .clickable(
                            enabled = !isReadOnly,
                            interactionSource = remember { MutableInteractionSource() },
                            // UI2-#4: skærmens primære handling havde ingen visuel
                            // pressed-state. Farven skal skifte med tilstanden: den
                            // fokuserede toggle er en SOLID primary-flade, og en
                            // ripple i primary forsvinder i den. Der bruges onPrimary,
                            // så alle tre tilstande (completed / focused / idle) har
                            // synlig feedback. Bounded, så den tegner hele 56dp-målet.
                            // LX14: i delete-mode bekræfter ripplen en sletning — error.
                            indication = ripple(
                                bounded = true,
                                color = when {
                                    isDeleteMode -> MaterialTheme.colorScheme.error
                                    showFocus && !isCompleted -> MaterialTheme.colorScheme.onPrimary
                                    else -> MaterialTheme.colorScheme.primary
                                }
                            ),
                            onClick = {
                                if (isDeleteMode) {
                                    haptic.perform(TouchRole.COMMIT)
                                    onDelete()
                                } else {
                                    haptic.perform(TouchRole.TICK)
                                    currentOnToggleCompleted(!currentIsCompleted)
                                }
                            }
                        )
                        .semantics {
                            role = Role.Button
                            contentDescription = when {
                                isDeleteMode -> "Delete set ${set.setNumber}"
                                isCompleted -> "Unlog set"
                                else -> "Log set"
                            }
                            if (!isDeleteMode) {
                                stateDescription = if (isCompleted) "Logged" else "Not logged"
                            }
                        }
                ) {
                    when {
                        // LX14: mens delete-mode er aktiv er kolonnens handling "slet", og dens
                        // indhold siger det — også på fuldførte sæt, hvis grønne check vender
                        // tilbage når tilstanden lukkes.
                        isDeleteMode -> Icon(
                            imageVector = Icons.Default.RemoveCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(24.dp)
                        )
                        isCompleted -> Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Logged",
                            tint = signalPalette(SignalRole.SUCCESS).base,
                            modifier = Modifier.size(24.dp)
                        )
                        // #6 (owner-spec): den NÆSTE handling er skærmens eneste
                        // solide primary — filled 56dp-zone med hvidt check-ikon.
                        showFocus -> Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.shapes.medium
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Log set",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        else -> Box(
                            modifier = Modifier
                                .size(24.dp)
                                .border(
                                    2.dp,
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    CircleShape
                                )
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

    // Contextual primary action (audit #2 synthesis, extended for guard parity):
    //  empty + had a note   -> destructive CLEAR (error tone + own signifier)
    //  empty + no note      -> no-op, disabled
    //  non-empty + unchanged-> no-op, disabled (no misleading active "Save")
    //  non-empty + changed  -> normal primary SAVE
    val isClearMode = isEmpty && hadInitial
    val saveEnabled = !isEmpty && isDirty

    val requestDismiss: () -> Unit = {
        if (isDirty) showDiscardDialog = true else onDismiss()
    }

    // LX22-følge: the guard above only covers the explicit exits (Cancel, X). A scrim tap
    // or swipe-down goes through the sheet's own hide-then-notify sequence, so the dialog
    // used to appear over a sheet that was already gone and "KEEP EDITING" had nothing to
    // keep. The veto in confirmValueChange is what actually holds the sheet open —
    // found when the muscle editor copied this sheet's guard and inherited the hole.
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
                                // Week-bucket tag reuses the app's own convention
                                // (CopyHistoryBottomSheet). Parsed back from the formatted
                                // string; repo uses "EEE, MMM d, yyyy" so this is not a
                                // no-op. If the format ever changes, the tag hides (safe).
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

/**
 * LX29e: the set card's two actions. A pill, not a button — see the call site for why.
 *
 * 48dp minimum height — the standard touch target. A utility under a table, inside a card
 * that is itself inside a scrolling list, still gets the full 48dp so it stays reliably
 * tappable.
 *
 * LX29f: 144dp minimum, measured and not guessed — the wider of the two labels ("Remove
 * Sets") renders at 142dp, so this is that plus a hair. Both pills therefore land on the
 * same width, and the content centres inside rather than hugging the leading edge.
 */
@Composable
private fun SetActionPill(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    enabled: Boolean = true
) {
    val haptic = LocalHapticFeedback.current
    val content = if (enabled) tint else tint.copy(alpha = 0.38f)
    Surface(
        onClick = {
            haptic.perform(TouchRole.TICK)
            onClick()
        },
        enabled = enabled,
        shape = RoundedCornerShape(50),
        color = Color.Transparent,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .widthIn(min = SetActionPillMinWidth)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
                color = content,
                maxLines = 1
            )
        }
    }
}

@Composable
fun SwipeAdjustCell(
    currentValue: Double,
    activeInputFlow: StateFlow<ActiveInputTarget?>,
    setId: Long,
    adjustType: AdjustType,
    fallbackText: String,
    isCompleted: Boolean,
    modifier: Modifier = Modifier,
    step: Double = 1.0,
    targetValue: Double? = null,
    minValue: Double = 0.0,
    maxValue: Double = if (adjustType == AdjustType.REPS) 100.0 else 500.0,
    onCommit: (Double) -> Unit,
    onTap: () -> Unit,
    isReadOnly: Boolean = false
) {
    val activeInput by activeInputFlow.collectAsStateWithLifecycle()
    val isActive = activeInput?.setId == setId && activeInput?.type == adjustType
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val dragStepThresholdPx = with(density) { 35.dp.toPx() }
    val currentOnTap by rememberUpdatedState(onTap)
    val currentOnCommit by rememberUpdatedState(onCommit)
    var rememberedValue by remember { mutableDoubleStateOf(currentValue) }
    var dragStartValue by remember { mutableDoubleStateOf(currentValue) }
    var totalDrag by remember { mutableFloatStateOf(0f) }
    var lastStep by remember { mutableIntStateOf(0) }
    var isDragging by remember { mutableStateOf(false) }
    val showPlaceholder = !isDragging && currentValue == 0.0 && targetValue != null && !isCompleted
    LaunchedEffect(currentValue) { if (!isDragging) rememberedValue = currentValue }
    val displayText = when {
        showPlaceholder -> when (adjustType) {
            AdjustType.WEIGHT -> formatWeight(targetValue!!)
            AdjustType.REPS -> targetValue!!.toInt().toString()
            AdjustType.RPE -> formatRpe(targetValue!!.toFloat())
        }
        isDragging -> when (adjustType) {
            AdjustType.WEIGHT -> formatWeight(rememberedValue)
            AdjustType.REPS -> rememberedValue.toInt().toString()
            AdjustType.RPE -> formatRpe(rememberedValue.toFloat())
        }
        isActive -> activeInput?.currentValue?.ifEmpty { fallbackText } ?: fallbackText
        else -> fallbackText
    }
    val effectiveMax = if (adjustType == AdjustType.RPE) 10.0 else maxValue
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxHeight()
            .background(
                if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = HighlightAlpha)
                else Color.Transparent,
                MaterialTheme.shapes.small
            )
            // LX19: was combinedClickable with onLongClick = { currentOnLongPress?.invoke() }.
            // `onLongPress` was declared, remembered and never passed by a single call site in the
            // app, so the lambda was non-null, Compose registered the gesture, and a long press on
            // a weight, reps or RPE cell fired haptic feedback and did nothing. Nine such nodes
            // reported long-clickable=true in the UI dump.
            //
            // Plain clickable rather than combinedClickable with a null onLongClick: the long
            // press has to reach the pointerInput below it, which owns the drag-to-step gesture.
            .clickable(
                enabled = !isReadOnly,
                interactionSource = remember { MutableInteractionSource() },
                // UI2-#4: tegnes efter .background ovenfor, så ripplen lægger sig
                // OVEN PÅ isActive-tinten i stedet for at konkurrere med den.
                indication = ripple(bounded = true),
                onClick = { currentOnTap() }
            )
            .semantics {
                role = Role.Button
                contentDescription = when (adjustType) {
                    AdjustType.WEIGHT -> "Edit weight, currently $displayText"
                    AdjustType.REPS -> "Edit reps, currently $displayText"
                    AdjustType.RPE -> "Edit RPE, currently $displayText"
                }
            }
            .pointerInput(isCompleted, isReadOnly) {
                if (isCompleted || isReadOnly) return@pointerInput
                detectDragGesturesAfterLongPress(
                    onDragStart = {
                        haptic.perform(TouchRole.GRAB)
                        dragStartValue = rememberedValue
                        totalDrag = 0f
                        lastStep = 0
                        isDragging = true
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        totalDrag += dragAmount.y
                        val steps = (-totalDrag / dragStepThresholdPx).toInt()
                        val newValue =
                            (dragStartValue + steps * step).coerceIn(minValue, effectiveMax)
                        if (steps != lastStep) {
                            lastStep = steps
                            rememberedValue = newValue
                            haptic.perform(TouchRole.TICK)
                        }
                    },
                    onDragEnd = {
                        isDragging = false
                        currentOnCommit(rememberedValue)
                    },
                    onDragCancel = {
                        isDragging = false
                        currentOnCommit(rememberedValue)
                    }
                )
            }
    ) {
        // #2 (audit AC1): Column spans the cell so the underline signifier can
        // run the full cell width.
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // UI2-#1: IronLogCellValue (nu 18sp; se tokenet for hvorfor det var 20) i stedet for
            // DataFont klistret på. Token'et blev lavet til netop denne celle af
            // en tidligere runde og fik aldrig en forbruger.
            // Placeholderen beholder Normal-vægt — token'et er Bold, og forskellen
            // i vægt bærer skelnen sammen med 0.3-alfaen, ikke i stedet for den.
            Text(
                text = displayText,
                style = IronLogCellValue.copy(
                    fontWeight = if (showPlaceholder) FontWeight.Normal else FontWeight.Bold
                ),
                color = when {
                    showPlaceholder -> MaterialTheme.colorScheme.onSurface.copy(alpha = PlaceholderAlpha)
                    else -> MaterialTheme.colorScheme.onSurface
                }
            )
            val isEditableLogged = isCompleted && !isReadOnly
            val isLockedReadOnly = isCompleted && isReadOnly
            val underlineStrong = isActive || isEditableLogged
            val underlineColor = when {
                underlineStrong -> MaterialTheme.colorScheme.primary
                isLockedReadOnly -> MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                else -> MaterialTheme.colorScheme.primary
            }
            Spacer(Modifier.height(2.dp))
            Box(
                Modifier
                    .width(if (underlineStrong) 20.dp else 14.dp)
                    .height(if (underlineStrong) 2.dp else 1.dp)
                    .background(color = underlineColor, shape = RoundedCornerShape(1.dp))
            )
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


/**
 * PR-06: how stale the last full backup is, in the steps the footer line renders.
 *
 * [RECENT] draws nothing. A line saying "Last backup 2 days ago" after every session is one that
 * would survive being deleted, which is the test CLAUDE.md rule 26 applies.
 */
internal enum class BackupAge { RECENT, DUE, OVERDUE, CRITICAL, NEVER }

internal const val BACKUP_DUE_DAYS = 14L
internal const val BACKUP_OVERDUE_DAYS = 30L
internal const val BACKUP_CRITICAL_DAYS = 90L

/**
 * Whole days between a backup and now, floored, never negative.
 *
 * A stored timestamp in the future means the user or NTP moved the clock — the same hazard the
 * rest timer documents (rule 11), except this value MUST be wall-clock to survive a reboot. It
 * reads as "just now" rather than as a negative age; guessing at the true age from a clock that
 * has already lied is worse than under-reporting.
 */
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

/**
 * How old the last backup is, and the one action that fixes it.
 *
 * Shipped first as text alone — the owner's call, "it's just the information". Seeing it on the
 * phone reversed that, and the reason is the review's own PR-05: a verdict without an action is
 * half support. It also sits 12dp above `EXPORT CSV`, which looks like a backup and is not one;
 * a button named `BACK UP` makes that distinction rather than leaving it to the wording.
 *
 * The action is a `TextButton`, subordinate to both buttons below it — the footer must not read
 * as three equal choices, and `DONE` is still what the lifter came for. It exists only while the
 * line does, so a lifter who backed up last week sees neither.
 *
 * Above the button row rather than in it: `EXPORT CSV` and `DONE` each take `weight(1f)`.
 */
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

// PSM-18: the extra breathing room this Column's own arrangement is allowed to add below the
// last card when the hero comparison card is absent (totalCompletedSets == 0, or no previous
// session to compare against). Measured before the fix: 292.0dp / 285.5dp trailing gap — ~9x
// the 32.4dp normal-state gap. This is not the AC-18 ≤60dp figure itself: the footer bar's own
// content (BackupAgeLine) sits a fixed, unavoidable 32.4dp below its own top edge regardless of
// anything this Column does, and the bottom padding right below is trimmed alongside this cap
// (see the Column's own bottom padding, and the now-conditional trailing Spacer) — measured end
// to end with `ui-measure rhythm`, not derived: 8dp here plus that 32.4dp and the 8dp pad below
// lands at 48.4dp, comfortably under the 60dp ceiling.
private val PostSessionGapCap = 8.dp

// PSM-18, owner's form (A), 2026-08-24 interview: Arrangement.Center with a ceiling. Plain
// Arrangement.Center has no ceiling — on this exact viewport it would still leave roughly
// half of 292dp/285.5dp (~146dp) below the last card, which clears no bar the handoff set.
// This pushes everything beyond the cap to the TOP of the content instead: the trailing gap
// is capped at maxGap, and whatever leftover space that displaces shows up as extra space
// above "WORKOUT COMPLETE". Form B (a weight()-based Spacer with a cap) was offered and
// rejected by the owner in favour of this; weight() would also not work here regardless,
// since verticalScroll measures this Column's children with an unbounded max height, and
// Modifier.weight() requires a bounded one.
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
                // P26: shadowElevation, matching the app's three other footer bars. This was
                // tonalElevation, which is a different MECHANISM, not a different number: it
                // tints the surface with surfaceTint (primary), so this footer rendered
                // #EBF1FD in light and #1D232E in dark — visibly blue beside three plain-white
                // ones — and cast no shadow at all.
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
                    // UX-01: the two were weighted 1:1, giving half the footer to a data-hygiene
                    // action performed a handful of times a year. Export is demoted, not hidden —
                    // moving it to the scaffold's overflow would mean plumbing `onExport` through
                    // ScaffoldUiState for one call site.
                    //
                    // Back to PrimaryActionHeight: the 48dp was justified by "this sits beside the
                    // EXPORT CSV outlined button, which is 48dp", and it no longer does.
                    IronLogPrimaryButton(
                        text = "Done",
                        onClick = onDone,
                        modifier = Modifier.fillMaxWidth(),
                        height = PrimaryActionHeight
                    )
                    // UX-03: neutral, not the default TextButton blue. Demoting Export put two
                    // link-blues in one footer three rows apart — BACK UP at TextBlue (#1E40AF /
                    // #93C5FD) and this at `primary` (#2563EB / #3B82F6), neither ranked against
                    // the other. onSurfaceVariant leaves one blue per emphasis tier: filled
                    // primary for DONE, TextBlue for the backup link, neutral here.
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
        // #1 + #6 SSOT: one phase classification, shared by PR footnote, verdict chip and the
        // hero comparison card below. Hoisted here (was computed twice further down — once for
        // the KPI grid, again just above the card) so PSM-18's gap-cap arrangement can know
        // whether the card will render before the Column that lays it out is created.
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
                    // PSM-18: 24dp unchanged when the hero card is present (AC-18b). In the two
                    // gated branches this pad stacks with the capped arrangement's own gap below
                    // — measured, not guessed: the footer's own internal offset before its first
                    // line of text (BackupAgeLine) is a fixed 32.4dp neither this Column nor its
                    // arrangement can reach, so keeping the full 24dp here on top of that plus
                    // the cap put the total at 80dp+ before the cap even contributed anything.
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
                        // Outside the extremes the app cannot know WHY volume moved, so it states
                        // the size of the move and nothing else. A +48% session used to get no
                        // annotation at all, because the only thresholds were half and double —
                        // and the causal wording ("shorter session") is a claim, not an
                        // observation, so it stays reserved for the extremes where it is safe.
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
                        // deltaPositive is false on purpose, so the chip renders NEUTRAL: a longer
                        // session is neither good nor bad, unlike volume. This tile carried no
                        // comparison at all while IntrinsicSize.Max stretched it to the height of
                        // the five-row Volume tile beside it — half a card of nothing.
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
                // height(IntrinsicSize.Max) matches the row above: without it the fillMaxHeight()
                // on both children resolves against an unbounded height inside the scrolling
                // Column and does nothing at all. The two tiles looked level only because their
                // content happened to be the same length.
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
                            // UX-06: parallel to the non-zero caption below it. The tile used to
                            // read "2 / in Intensification" when it had PRs and "0 / no new
                            // intensification records" when it did not — same slot, same fact,
                            // two sentence shapes and two casings of the block name.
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

                // PSM-06: the card is decided before it is opened. It used to print its header
                // and THEN run an empty then-branch for totalCompletedSets == 0, so a session
                // with nothing to compare rendered "e1RM vs Intensification Best" and "Block
                // best is the fair comparison here." over an empty box. The else-if needed
                // heroName and heroDelta as well, which is a second route to the same headless
                // card: a first-ever session has no previous best to be measured against.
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

                        // The all-time line tracks the SAME lift as the hero. It used to show
                        // summary.topLiftName, which the calculator picks as "best gain, else
                        // largest drop" — so next to a block PR it reliably printed the session's
                        // worst lift, and read as a contradiction. If the hero has no all-time
                        // comparison, the line is omitted rather than filled with another lift.
                        //
                        // PSM-11: hoisted above the caption below, which now depends on it.
                        val allTimeForHero = remember(summary, hero) {
                            summary.liftDeltas.firstOrNull { it.name == hero }
                        }
                        // PSM-11: block delta is sessionMax − blockBest, all-time delta is
                        // sessionMax − historicalBest. They are identical whenever the all-time
                        // best was set INSIDE the running block, which is the normal case for a
                        // lifter making progress — so the card printed one number twice, under
                        // two labels claiming two comparisons. Compared as the strings that reach
                        // the screen: 0.1 kg is the precision the reader is given.
                        val blockBestIsAllTimeBest = allTimeForHero != null &&
                                formatSignedKg(delta) == formatSignedKg(allTimeForHero.deltaKg)
                        // PSM-11: "Block best, not all-time." names the basis NOT used, and it
                        // cannot stand over a line saying the two bases are the same one. When
                        // they differ it is unchanged.
                        if (isNonTestingPhase && !blockBestIsAllTimeBest) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                // Was: "<Block> prioritises intensity over top weight — drops vs
                                // all-time are expected." That renders in Accumulation too, where
                                // it is simply false: Accumulation is the volume block, RPE
                                // 7.0-8.0 with the multiplier climbing to 1.50. Interpolating a
                                // block name into a claim that only holds for one block made the
                                // app assert something untrue about the lifter's own programme.
                                // The short version states the operative fact and claims nothing
                                // about why.
                                // UX-09: "Block best, not all-time." replaces "Block best is the
                                // fair comparison here."
                                //
                                // PSM-06's constraint is untouched: it still asserts nothing about
                                // WHY, which is what made the pre-PSM-06 wording false in
                                // Accumulation. What goes is the app vouching for its own choice.
                                // "Fair" is an argument, and "here" is the deictic that makes the
                                // line read as the app explaining itself rather than labelling the
                                // number above it.
                                //
                                // Naming the rejected basis is also the part the header cannot
                                // give: it already says "e1RM vs Intensification Best", so the
                                // information this line adds is which comparison is NOT being used
                                // for the headline — and the all-time figure follows below.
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
                                // The comparison basis is NOT repeated here. The card's own header
                                // eight lines up already reads "e1RM vs <Block> Best" (or "vs
                                // All-Time Best", PSM-19: same punctuation now); this line
                                // restated it verbatim, so a card that
                                // names one lift said "Intensification best" twice and, with the
                                // all-time row below, "Lat Pulldown" twice.
                            }
                            // `delta` is the non-null local from the guard above; reaching for
                            // summary.topLiftDelta here is what made this a nullable-receiver
                            // error, and it would also have re-derived a string that already
                            // exists.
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
                                // PSM-11, owner's form (A): state that the two bases coincide,
                                // without a number. A second chip here repeats the one four lines
                                // up. Deliberately about the BASIS and not about a record — the
                                // deltas are equal at negative values too, where "also an
                                // all-time best" would be false.
                                //
                                // [AUTO-BESLUTTET — kræver ejer-review]: the wording is the
                                // owner's to set; see owner_decisions.md.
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
                                        // Not signalRoleForDelta: this block only renders in a
                                        // non-testing phase, under a caption that has just said
                                        // drops vs all-time are expected here. Red would contradict
                                        // the sentence above it. Beating an all-time best is still
                                        // worth celebrating; falling short of one is not a failure.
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
                                // UX-08: this label now says "PR" and counts, because the KPI tile
                                // above promises a number and this is where the rest of it lives.
                                //
                                // "Also above Intensification best" never used the word the tile
                                // uses, so a reader seeing "Block PRs 2" had to work out that the
                                // hedged grey line below was the second one. The hero keeps its
                                // rank — it is the largest gain and the green NEW BLOCK PR badge
                                // stays its alone — but the others stop being unnamed.
                                // "Another", not "Also a": the article would have to agree with a
                                // block name the caller supplies, and "a Intensification PR" is
                                // what that produced. Accumulation and Intensification both take
                                // "an", Deload takes "a" — so the fix is to need no article.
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
                                        // UX-02: bodyMedium, not labelMedium. The theme binds
                                        // labelMedium/labelSmall to JetBrains Mono "til tal og
                                        // tags", so an exercise NAME rendered here in a different
                                        // typeface from the hero name ("Lat Pulldown", Inter) one
                                        // card above. The row's labels stay mono; only the name
                                        // moves. Same trap the theme records at `bodySmall`.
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
                    // UX-11: say that there is no basis yet, rather than leaving the gap the
                    // missing comparison card opens.
                    //
                    // Recorded on the no-comparison state, the screen ended with roughly 200dp of
                    // nothing between the periodization card and the footer, because the card
                    // above is gated off and takes its whole height with it. The lifter is left to
                    // work out whether the app failed or simply had nothing to say.
                    //
                    // Gated on `totalCompletedSets > 0`, which is the half of the condition above
                    // that this branch must NOT inherit: with no completed sets there is nothing
                    // to compare AND nothing being recorded, so promising a baseline for next time
                    // would be false. Here sets were logged; they just have no predecessor.
                    //
                    // "sets the baseline" and not "first time you have done this": the hero can
                    // also be absent because the previous session predates the column (see
                    // MIGRATION_32_33 on SessionSummary, no backfill). Both cases are true to
                    // "nothing to compare against yet", only one is a first time.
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
                    // PSM-17: totalCompletedSets == 0. Both branches above are gated on `> 0`, so
                    // this state showed 0 KG, 0 PRs and a dash for RPE with nothing saying why —
                    // and it is reachable: finishWorkout has no set-count guard.
                    //
                    // States, does not promise. UX-11's line above is withheld here on purpose
                    // ("nothing being recorded, so promising a baseline for next time would be
                    // false"), and that reason still holds.
                    //
                    // [AUTO-BESLUTTET — kræver ejer-review]: wording is the owner's; see
                    // owner_decisions.md.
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
                        // LX27: no program name or block tag here. The scaffold's top bar
                        // shows "UPPER/LOWER BENCH / Intensification · Wk 2" permanently on
                        // this same screen; the card repeated both lines verbatim, and the
                        // session chip below made it "Wk 2" a third time. What is unique to
                        // this card is the action (advance) or the position (session N of M).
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
                                    // PSM-N3: this used to claim the WCAG large-text tier and a
                                    // 3:1 floor. It does not qualify — the theme's titleMedium is
                                    // 16sp, not M3's 22, and the exception starts at 18.66sp bold.
                                    // The label needs 4.5:1 and measures 5.17:1 light / 4.73:1
                                    // dark, so it passes on the strict floor. No change, only a
                                    // correct reason: the old one would have licensed 3:1 here.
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
                                        // effectiveDone, not weekSessionsDone. The counter is a
                                        // snapshot of COMPLETED sessions, and on the day this
                                        // screen appears the session that just ended may not be
                                        // in it yet — which printed "session 0 of 5" directly
                                        // after finishing one. The decision above this chip has
                                        // always used the corrected value; only the label did not.
                                        //
                                        // PSM-15: no "Wk N" prefix. The scaffold's top bar already
                                        // carries the week on this same screen — LX27 dropped the
                                        // programme name and block tag from this card for exactly
                                        // that reason and left the week, which made it the third
                                        // mention. What is this chip's own is the position in the
                                        // week.
                                        text = "session $effectiveDone of $weekSessionsTotal",

                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                            // PSM-16: no trailing Spacer. With nothing under it, it stacked on the
                            // card's own 12dp bottom padding and made the card bottom-heavy —
                            // measured 12.0dp above the label against 19.3dp below the chip. The
                            // advance branch's Spacer sits BETWEEN a button and its status chip
                            // and stays.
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
                // PSM-18: this trailing spacer predates the gap-cap fix above and, in the two
                // gated branches, only added to the fixed floor the cap has to clear — dropped
                // there in favour of letting the capped arrangement own that space explicitly.
                // Unchanged (still present) whenever the hero card renders — AC-18b.
                if (heroCardPresent) {
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }



// The inline RPE chip row lived here. Removed 2026-08-11 at the owner's call: a second way
// to enter one of the three numbers in a row, when the numpad already steps RPE in halves.
// It also opened scrolled to 0 with the pre-selected value clipped off the right edge, so
// the one value it existed to show was the one you could not see.

// #10 (REVIEW): SSOT for kg-delta-chips. Positive = success-tint; neutral =
// surfaceVariant filled. 1dp ControlBorder-hairline tilføjes på neutral for at
// holde chippen separabel på KPI-kortets surfaceVariant-baggrund (fill alene
// ville flyde i ét med kortet). Samme recipe begge steder = samme container.
// PSM-13 skiftede kanten fra outlineVariant; kanten kommer fra signalPalette.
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

// #15: PR = celebration (green border + trophy), not M3 "selected" fill.
// #15: a PR is a CELEBRATION, not a "selected/clickable" state. Neutral body + 2dp green
// border + trophy glyph (K12: green = PR/positive). Border and icon take SignalRole.SUCCESS,
// whose onTint is AA on surfaceVariant in both themes; text stays onSurface. Footnote maxLines = 3 so the
// #19 caution suffix (" · shorter session") wraps without clipping.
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
        // PSM-07 (owner's call, 2026-08-13), amending LX26: the slack the IntrinsicSize.Max
        // row forces on the shorter tile now falls ENTIRELY below the value block, where LX26
        // split it evenly around it. LX26 aligned the labels and measured 0dp between them —
        // but the labels are not what gets read in two seconds. Measured on the owner's
        // capture, the two headline numbers sat 13.8dp apart. With the value block anchored a
        // fixed distance under the label, both tiles put label + 8dp + value, so the numbers
        // share a baseline and the labels keep theirs too (they were already pinned).
        //
        // The bottom row used NOT to come into line, and that was arithmetic, not an oversight:
        // RpeStatusKpiBlock carried an "On plan" status row ABOVE its value that this tile has
        // no counterpart for. Measured there: "4" at y 1127-1166, "-0.1" at y 1160-1201, i.e.
        // 12.7dp apart with the old even split. Anchoring lifts "4" by the half-slack it used
        // to carry, so that gap widened to roughly the status row plus its 4dp spacer.
        //
        // UX-10 closed it: the owner asked for the four tiles to read the same way, and the
        // status row moved under the value into the slot this tile gives its delta chip. All four
        // now run label -> value+unit -> marker -> caption, so the bottom row shares a baseline
        // for the same reason the top row already did.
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
            // LX24: the footnote qualifies the HEADLINE VALUE ("all completed sets"
            // scopes the 14,985), so it renders directly under the value — before the
            // delta chip — instead of trailing the delta caption, where the two
            // identical-styled lines fused into "vs last same workout · +37% all
            // completed sets" on a real session report.
            if (footnote != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = footnote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
            // H1-#4: kg-delta i samme container-form som hero-chippen (shapes.medium,
            // mono tnum). Positive = success-tint. Aldrig error-farve for forventede fald.
            // PSM-13/AC-13b: den gamle linje her påstod "Neutral = surface-fill på
            // surfaceVariant-kortet (kontrast)". Fyldet ER surfaceVariant, altså 1,00:1 mod
            // flisen — kanten bærer afgrænsningen alene. Se KgDeltaChip.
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
            // LX25: bodySmall (12sp Inter), not bodyMedium — the annotations measured
            // 14sp against the tile's own 12sp label, so the fine print outweighed the
            // title. bodySmall did not exist when H2-#3 lifted these to bodyMedium; it
            // is exactly the missing rung that decision was reaching past.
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
    // #1 (data integrity): NO silent defaults. An untouched scale must persist as
    // "not reported" (null), never as a synthetic mid-value (the old 3/3/8 polluted
    // wellness trends with fake observations). The whole persist chain
    // (onSubmit -> finishWorkout -> completeWorkoutAndProgressTargets ->
    // markWorkoutCompleteWithSurvey) is already Int?/Int?/Float?, so null flows
    // straight to the DB columns. An empty SegmentedGridRow (no fill) reads as
    // "unanswered"; the first tap turns a scale into a real observation.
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
    // P13: the veto must live in confirmValueChange, exactly as in MuscleTargetEditorSheet —
    // M3's sheet hides ITSELF on a scrim tap and calls onDismissRequest afterwards, so a
    // guard placed only there shows "Discard survey?" over a sheet that is already gone and
    // KEEP EDITING strands an invisible sheet (seen on the phone with the target editor).
    // Unconditional rather than dirty-gated: dismissing this sheet abandons finishing the
    // workout, which is worth a question even before any answer has been entered.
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
                // PSM-N1: measured 23.6dp of clearance under CANCEL on the owner's capture, so
                // nothing clips today — but the scroll above means the resting position of the
                // last item is whatever the content height decides, and PlannedVolumeSheet
                // reached under the nav bar from exactly this construction last round.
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
            // PSM-05: this is the sheet's only warning, and it covers the one irreversible thing
            // the sheet does — SAVE & FINISH closes those sets unlogged. It used to render as
            // labelMedium in onSurfaceVariant: the same colour as "Poor" and "Great", weaker
            // than the section labels above it, and indistinguishable from help text. It now
            // takes the WARNING role, with the icon carrying the meaning alongside the words so
            // it never rests on colour alone (S10).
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
    // PSM-02: the ARGUMENT is nullable too. Re-tapping the selected cell hands back null, so a
    // mis-tap can be taken back. #1 above exists to keep an untouched scale out of the wellness
    // trend; before this, the first stray tap made that protection unreachable — "not reported"
    // was a state you could leave and never return to.
    onValueChange: (T?) -> Unit,
    display: (T) -> String,
    criticalCondition: (T) -> Boolean = { false },
    startLabel: String? = null,
    endLabel: String? = null,
    // #1-bredde: optional inset secondary row (e.g. 0.5 steps under whole steps).
    // Rendered as a narrower bordered band offset by half a primary cell so each
    // secondary cell centers under the gap between two primary cells — preserving
    // linear position=value mapping while keeping every cell >=48dp wide.
    // Contract: secondary[i] sits under the gap between primary[i] and primary[i+1],
    // so pass interleavedOptions.size == options.size - 1 for centered alignment.
    // Null (default) = single-row control, identical to SLEEP/STRESS (K27 extension).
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
                // PSM-04: ControlBorder, not outlineVariant. The hairline measured 2.53:1
                // light and 2.26:1 dark against the sheet — under the 3:1 floor for non-text,
                // and it is the only thing that says there are five separate targets here.
                // The selected fill contributes 1.22:1 and cannot carry it.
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
            // PSM-09 (owner's call): "RPE Match", not "RPE MATCH". Four tiles carried two
            // casing conventions — KpiBlock prints its label verbatim ("Duration", "Volume",
            // "Block PRs") and this one was the only shouted one, at the same style, weight
            // and letterSpacing as the other three. The one follows the three.
            Text("RPE Match", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp, maxLines = 1)
            Spacer(modifier = Modifier.height(8.dp))
            // UX-05: with no RPE logged this tile rendered "— No RPE", a headline-sized "—", and
            // a third "—" as its caption. The status row goes in that state, being the redundant
            // one — the tile is already labelled "RPE Match". The headline dash stays so the tile
            // keeps a value slot like its neighbour, and the caption below explains in words.
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
                Text(deviationText, style = MaterialTheme.typography.headlineMedium.copy(fontFamily = DataFontFamily, fontWeight = FontWeight.Black, fontFeatureSettings = "tnum"), color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                if (hasRpeData && deviation != null) {
                    // UX-07: "RPE" alone, where a two-line "RPE / vs plan" column used to stack
                    // beside the number.
                    //
                    // The card said "plan" three times in four lines — "On plan", "vs plan",
                    // "of sets on plan" — and this was the copy that could go. The other two are
                    // load-bearing: the status row is the verdict the number is evidence for
                    // (PSM-07), and the caption counts sets that hit target to the decimal, which
                    // LX28 records as a DIFFERENT measure from this average deviation. The
                    // comparison is already named twice; the slot beside the number only has to
                    // name the unit.
                    //
                    // It also puts this tile's value row on the same shape as the other three:
                    // `KpiBlock` renders value + 4dp + a single labelMedium unit sitting 4dp off
                    // the baseline. A two-line column next to a headline number had no
                    // counterpart anywhere else on the screen.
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
            // UX-10 (owner's call, closing what PSM-07 left open): the status row moved from
            // ABOVE the value to below it, into the slot `KpiBlock` gives its delta chip.
            //
            // PSM-07 measured the consequence of it sitting above and declined to act on it:
            // "RpeStatusKpiBlock carries an 'On plan' status row ABOVE its value that this tile
            // has no counterpart for", which pushed this tile's number roughly a status row plus
            // its spacer below "2" in the tile beside it, and it recorded that closing the gap
            // would reverse a deliberate verdict-then-evidence order. The owner has now asked for
            // the four tiles to read the same way, which is that reversal.
            //
            // All four now run label -> value+unit -> marker -> caption. The verdict is not lost,
            // only moved under the evidence — and it lands where the other tiles put their delta,
            // which is the same kind of thing: a small qualifier on the number above it.
            if (hasRpeData && deviation != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(statusIcon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(statusLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            // LX28: this counts sets that hit the target RPE to the decimal — a different
            // measure from the average deviation above it. "92% exact" next to "−0.1" read
            // as a contradiction because the screen never said what the percentage was OF;
            // "of sets on plan" names the population and echoes the status label above.
            // bodySmall: same annotation tier as the KpiBlock captions (LX25).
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
