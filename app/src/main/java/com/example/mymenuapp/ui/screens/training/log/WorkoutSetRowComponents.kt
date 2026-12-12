package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.CircleMinus
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Trash2
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.ui.components.IronLogOverflowMenu
import com.example.mymenuapp.ui.components.SetStatus
import com.example.mymenuapp.ui.components.SetStatusShape
import com.example.mymenuapp.ui.components.clipShape
import com.example.mymenuapp.ui.components.formatRpe
import com.example.mymenuapp.ui.components.formatWeight
import com.example.mymenuapp.ui.components.formatWeightInput
import com.example.mymenuapp.ui.theme.ControlOutline
import com.example.mymenuapp.ui.theme.ironLogScaleIndependentFloor
import com.example.mymenuapp.ui.theme.IronLogActiveCellValue
import com.example.mymenuapp.ui.theme.IronLogCellValue
import com.example.mymenuapp.ui.theme.LocalIsDarkTheme
import com.example.mymenuapp.ui.theme.PillShape
import com.example.mymenuapp.ui.theme.PlaceholderAlpha
import com.example.mymenuapp.ui.theme.SetCellShape
import com.example.mymenuapp.ui.theme.SetRowHeight
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.util.Locale

internal val SetLabelColumnWidth = 72.dp
internal val SetGridGap = 8.dp
internal val CheckColumnWidth = 56.dp
internal val SetActionPillMinWidth = 144.dp
/** UX-03: ekstra bredde til 4+ tegns vægte (102.5) i KG-kolonnen. */
internal const val SetWeightColumnWeight = 1.15f
internal const val SetRepsColumnWeight = 0.925f
internal const val SetRpeColumnWeight = 0.925f
private val NextSetMarkerSize = 6.dp

/** Over 1,0× forkortes rollen i de 72dp; markøren har egen 8dp-kolonne til venstre for teksten. */
private const val SetLabelWrapFontScale = 1.0f

/** Markøren er en prik uden synlig tekst; denne label er dens eneste semantik (læses også af tests). */
internal const val NextSetMarkerDescription = "Next set"

/** Over 1,0× forkortes en bindestregsrolle ("B/O"), så ordet ikke knækker; "Top set" står uændret (A11Y-003). */
internal fun abbreviateSetRole(title: String): String {
    if (!title.contains('-')) return title
    return title.split('-').filter { it.isNotBlank() }
        .joinToString("/") { part -> part.take(1).uppercase(Locale.ENGLISH) }
}

/** Bevarer sætnummeret på back-off-rækker ("2 · 85%"), med kompakt variant over 1,0× (UX-24). */
internal fun setRoleSubtitle(subtitle: String, compact: Boolean = false): String {
    if (!subtitle.contains(" · ")) return subtitle
    val withoutSetPrefix = subtitle.removePrefix("set ")
    if (!compact) return withoutSetPrefix
    val number = withoutSetPrefix.substringBefore(" · ")
    val percent = withoutSetPrefix.substringAfter(" · ").substringBefore(" of ")
    return "$number · $percent"
}

/** Tom værdi vises som metadata, ikke som et nul eller en kort bindestreg (§3-B2b). */
internal const val EmptyCellValue = "—"

/** Gennemført vinder over aktivt input; ellers bærer det åbne felt [SetStatus.Active] (DESIGN.md:292). */
internal fun setRowStatus(isCompleted: Boolean, isActive: Boolean = false): SetStatus = when {
    isCompleted -> SetStatus.Done
    isActive -> SetStatus.Active
    else -> SetStatus.Planned
}

/** Log-knappen læses uden at se rækken: handling, sætnummer, vægt, reps og RPE (R5:A11Y-002). */
internal fun setLogButtonLabel(
    isCompleted: Boolean,
    setNumber: Int,
    weightText: String,
    repsText: String,
    rpeText: String?
): String {
    val verb = if (isCompleted) "Unlog set" else "Log set"
    val rpe = if (rpeText != null) ", RPE $rpeText" else ""
    return "$verb $setNumber, $weightText kg, $repsText reps$rpe"
}

/** Blå er forbeholdt ringen og prikken; sætnummeret er neutralt i både aktiv og planlagt række. */
@Composable
internal fun setRowLabelColor(isHighlighted: Boolean): Color =
    if (isHighlighted) MaterialTheme.colorScheme.onSurface
    else MaterialTheme.colorScheme.onSurfaceVariant

/** Prikken er ren flade; contentDescription er dens eneste semantik. */
@Composable
private fun NextSetMarkerDot(modifier: Modifier = Modifier) {
    Spacer(
        modifier
            .size(NextSetMarkerSize)
            .background(MaterialTheme.colorScheme.primary, CircleShape)
            .semantics { contentDescription = NextSetMarkerDescription }
    )
}


/** Numpad skal åbne på den viste vægt i en form, der kan parses tilbage: pladsholderen, når sættet endnu ikke er logget (LOGIC-001). */
internal fun weightTapText(weight: Double, targetWeight: Double?, isCompleted: Boolean): String =
    if (!isCompleted && weight == 0.0 && targetWeight != null) formatWeightInput(targetWeight)
    else formatWeightInput(weight)

@Composable
fun SetGridHeaderLabel(text: String, modifier: Modifier, textAlign: TextAlign = TextAlign.Center) {
    Text(
        text,
        modifier,
        textAlign = textAlign,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Visible,
        // Én linje, krymp i stedet for at knække: "REPS" skal også passe ved fontScale 2,0.
        autoSize = TextAutoSize.StepBased(
            minFontSize = MaterialTheme.typography.labelSmall.fontSize * 0.7f,
            maxFontSize = MaterialTheme.typography.labelSmall.fontSize
        )
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun UnifiedSetRow(
    isNextSet: Boolean = false,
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
    isDeleteMode: Boolean = false,
    setRole: SetRoleLabel? = null,
    isEditingRow: Boolean? = null,
    previousSet: PreviousSetUi? = null,
    onCopyPrevious: ((PreviousSetUi) -> Unit)? = null,
    onLockedRowTap: (() -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    val activeInput: ActiveInputTarget? = if (isEditingRow == false) {
        null
    } else {
        remember(activeInputFlow, set.id) {
            activeInputFlow.map { it?.takeIf { s -> s.setId == set.id } }.distinctUntilChanged()
        }.collectAsStateWithLifecycle(initialValue = activeInputFlow.value?.takeIf { it.setId == set.id }).value
    }
    val weightText = remember(set.weight) { formatWeight(set.weight) }
    val weightTapValue = remember(set.weight, targetWeight, set.isCompleted) {
        weightTapText(set.weight, targetWeight, set.isCompleted)
    }
    val repsText = remember(set.reps) { set.reps.toString() }
    val isCompleted = set.isCompleted
    val currentOnToggleCompleted by rememberUpdatedState(onToggleCompleted)
    val currentIsCompleted by rememberUpdatedState(isCompleted)
    val isEditable = !isReadOnly && !isDeleteMode
    val isEditing = isEditable && activeInput?.setId == set.id
    val showNextSetMarker = isNextSet && !isCompleted && isEditable
    val status = setRowStatus(isCompleted = isCompleted, isActive = isEditing)
    val liveWeightText = if (isEditing && activeInput?.type == AdjustType.WEIGHT) {
        activeInput?.currentValue?.ifEmpty { weightTapValue } ?: weightTapValue
    } else {
        weightTapValue
    }
    val liveRepsText = if (isEditing && activeInput?.type == AdjustType.REPS) {
        activeInput?.currentValue?.ifEmpty { repsText } ?: repsText
    } else {
        repsText
    }
    val logButtonLabel = remember(isCompleted, set.setNumber, liveWeightText, liveRepsText, set.rpe) {
        setLogButtonLabel(isCompleted, set.setNumber, liveWeightText, liveRepsText, set.rpe?.let { formatRpe(it) })
    }
    val interactionSource = remember { MutableInteractionSource() }
    val setNumberInteractionSource = remember { MutableInteractionSource() }
    var setMenuOpen by remember { mutableStateOf(false) }
    LaunchedEffect(isEditable) {
        if (!isEditable) setMenuOpen = false
    }
    val labelColor = setRowLabelColor(isHighlighted = isEditing || showNextSetMarker)
    val wrapSetLabel = LocalDensity.current.fontScale > SetLabelWrapFontScale

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isReadOnly) {
                    val rpePart = set.rpe?.let { " @ ${formatRpe(it)}" }.orEmpty()
                    Modifier
                        .clip(SetCellShape)
                        .clickable(
                            onClickLabel = "Unlock workout to edit",
                            onClick = { onLockedRowTap?.invoke() }
                        )
                        .clearAndSetSemantics {
                            role = Role.Button
                            contentDescription = "Set ${set.setNumber}: $weightText kg x $repsText$rpePart"
                            onClick(label = "Unlock workout to edit") {
                                onLockedRowTap?.invoke()
                                true
                            }
                        }
                } else {
                    Modifier
                }
            )
    ) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = SetRowHeight),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .width(SetLabelColumnWidth)
                .heightIn(min = SetRowHeight)
                .clip(SetCellShape)
                .then(
                    if (isEditable) {
                        Modifier
                            .combinedClickable(
                                interactionSource = setNumberInteractionSource,
                                indication = ripple(bounded = true),
                                onLongClickLabel = "Set ${set.setNumber} options",
                                onLongClick = {
                                    haptic.perform(TouchRole.GRAB)
                                    setMenuOpen = true
                                },
                                onClick = {}
                            )
                            .semantics {
                                customActions = listOf(
                                    CustomAccessibilityAction("Remove set ${set.setNumber}") {
                                        onDelete()
                                        true
                                    }
                                )
                            }
                    } else {
                        Modifier
                    }
                )
        ) {
            if (showNextSetMarker) {
                NextSetMarkerDot(Modifier.align(Alignment.CenterStart))
            }
            if (setRole != null) {
                Column(
                    modifier = Modifier.padding(start = SetGridGap),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val titleMax = MaterialTheme.typography.bodySmall.fontSize
                    Text(
                        text = if (wrapSetLabel) abbreviateSetRole(setRole.title) else setRole.title,
                        // Forkortelsen læses ikke som "B/O": semantikken bærer den fulde rolle (A11Y-003).
                        modifier = if (wrapSetLabel) {
                            Modifier.semantics { contentDescription = setRole.title }
                        } else {
                            Modifier
                        },
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.SemiBold,
                        color = labelColor,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        autoSize = TextAutoSize.StepBased(
                            minFontSize = ironLogScaleIndependentFloor(floorDp = 9f, max = titleMax),
                            maxFontSize = titleMax
                        )
                    )
                    val subtitleMax = MaterialTheme.typography.labelSmall.fontSize
                    Text(
                        text = setRoleSubtitle(setRole.subtitle, compact = wrapSetLabel),
                        modifier = if (wrapSetLabel) {
                            Modifier.semantics { contentDescription = setRole.subtitle }
                        } else {
                            Modifier
                        },
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        autoSize = TextAutoSize.StepBased(
                            minFontSize = ironLogScaleIndependentFloor(floorDp = 9f, max = subtitleMax),
                            maxFontSize = subtitleMax
                        )
                    )
                }
            } else {
                Text(
                    text = "${set.setNumber}",
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.SemiBold,
                    color = labelColor,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1
                )
            }
            IronLogOverflowMenu(
                expanded = setMenuOpen,
                onDismissRequest = { setMenuOpen = false }
            ) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "Remove set ${set.setNumber}",
                            color = MaterialTheme.colorScheme.error
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Lucide.Trash2,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    onClick = {
                        setMenuOpen = false
                        haptic.perform(TouchRole.COMMIT)
                        onDelete()
                    }
                )
            }
        }
        Spacer(Modifier.width(SetGridGap))
        SwipeAdjustCell(
            currentValue = set.weight,
            activeInputFlow = activeInputFlow,
            setId = set.id,
            adjustType = AdjustType.WEIGHT,
            setNumber = set.setNumber,
            fallbackText = weightText,
            isCompleted = isCompleted,
            modifier = Modifier.weight(SetWeightColumnWeight).heightIn(min = SetRowHeight).padding(vertical = 4.dp),
            step = weightIncrement,
            targetValue = targetWeight,
            isReadOnly = isReadOnly,
            interactionEnabled = isEditable,
            isEditingRow = isEditingRow,
            onCommit = { newValue -> onUpdateSet(newValue, set.reps, set.rpe) },
            onTap = { onCellTap(AdjustType.WEIGHT, weightTapValue) }
        )
        Spacer(Modifier.width(SetGridGap))
        SwipeAdjustCell(
            currentValue = set.reps.toDouble(),
            activeInputFlow = activeInputFlow,
            setId = set.id,
            adjustType = AdjustType.REPS,
            setNumber = set.setNumber,
            fallbackText = repsText,
            isCompleted = isCompleted,
            modifier = Modifier.weight(SetRepsColumnWeight).heightIn(min = SetRowHeight).padding(vertical = 4.dp),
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
            interactionEnabled = isEditable,
            isEditingRow = isEditingRow,
            onTap = { onCellTap(AdjustType.REPS, repsText) }
        )
        Spacer(Modifier.width(SetGridGap))
        SwipeAdjustCell(
            currentValue = set.rpe?.toDouble() ?: 0.0,
            activeInputFlow = activeInputFlow,
            setId = set.id,
            adjustType = AdjustType.RPE,
            setNumber = set.setNumber,
            fallbackText = set.rpe?.let { formatRpe(it) } ?: EmptyCellValue,
            isCompleted = isCompleted,
            modifier = Modifier.weight(SetRpeColumnWeight).heightIn(min = SetRowHeight).padding(vertical = 4.dp),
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
            interactionEnabled = isEditable,
            isEditingRow = isEditingRow,
            onTap = { onCellTap(AdjustType.RPE, set.rpe?.let { formatRpe(it) } ?: "") }
        )
        Spacer(Modifier.width(SetGridGap))
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .width(CheckColumnWidth)
                .heightIn(min = SetRowHeight)
                .then(
                    if (!isReadOnly) {
                        Modifier.clickable(
                            interactionSource = interactionSource,
                            indication = null,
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
                    } else {
                        Modifier
                    }
                )
                .clip(status.clipShape())
                .indication(
                    interactionSource = interactionSource,
                    indication = ripple(
                        bounded = true,
                        color = if (isDeleteMode) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.primary
                    )
                )
                .semantics {
                    role = Role.Button
                    contentDescription = when {
                        isDeleteMode -> "Delete set ${set.setNumber}"
                        else -> logButtonLabel
                    }
                    if (!isDeleteMode) {
                        stateDescription = if (isCompleted) "Logged" else "Not logged"
                    }
                }
        ) {
            if (isDeleteMode) {
                Icon(
                    imageVector = Lucide.CircleMinus,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(24.dp)
                )
            } else {
                SetStatusShape(
                    status = status,
                    modifier = Modifier.size(CheckColumnWidth)
                )
            }
        }
    }
    if (!isCompleted && isEditable && previousSet != null) {
        val prevText = remember(previousSet) { formatPreviousSetLine(previousSet) }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .clip(SetCellShape)
                .clickable(
                    enabled = onCopyPrevious != null,
                    onClickLabel = "Fill set ${set.setNumber} from previous",
                    role = Role.Button,
                    onClick = {
                        haptic.perform(TouchRole.TICK)
                        onCopyPrevious?.invoke(previousSet)
                    }
                )
                .padding(start = SetLabelColumnWidth + SetGridGap, end = CheckColumnWidth + SetGridGap),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = prevText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
    }
}

internal fun formatPreviousSetLine(prev: PreviousSetUi): String {
    val rpe = prev.rpe?.let { " @ ${formatRpe(it)}" }.orEmpty()
    return "Prev: ${formatWeight(prev.weight)} × ${prev.reps}$rpe ↵"
}

@Composable
fun SetActionPill(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    enabled: Boolean = true,
    container: Color = MaterialTheme.colorScheme.surfaceContainerHigh
) {
    val haptic = LocalHapticFeedback.current
    val content = if (enabled) tint else tint.copy(alpha = 0.38f)
    Surface(
        onClick = {
            haptic.perform(TouchRole.TICK)
            onClick()
        },
        enabled = enabled,
        shape = MaterialTheme.shapes.medium,
        color = container,
        border = null,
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
                fontWeight = FontWeight(650),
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
    setNumber: Int? = null,
    step: Double = 1.0,
    targetValue: Double? = null,
    minValue: Double = 0.0,
    maxValue: Double = if (adjustType == AdjustType.REPS) 100.0 else 500.0,
    onCommit: (Double) -> Unit,
    onTap: () -> Unit,
    isReadOnly: Boolean = false,
    interactionEnabled: Boolean = !isReadOnly,
    isEditingRow: Boolean? = null
) {
    val cellInputState: CellActiveState = if (isEditingRow == false) {
        CellActiveState(isActiveRow = false, isActive = false, currentValue = null)
    } else {
        remember(activeInputFlow, setId, adjustType) {
            activeInputFlow.map { target ->
                val isRow = target?.setId == setId
                val isCell = isRow && target?.type == adjustType
                CellActiveState(
                    isActiveRow = isRow,
                    isActive = isCell,
                    currentValue = if (isCell) target?.currentValue else null
                )
            }.distinctUntilChanged()
        }.collectAsStateWithLifecycle(
            initialValue = CellActiveState(
                isActiveRow = activeInputFlow.value?.setId == setId,
                isActive = activeInputFlow.value?.setId == setId && activeInputFlow.value?.type == adjustType,
                currentValue = activeInputFlow.value?.takeIf { it.setId == setId && it.type == adjustType }?.currentValue
            )
        ).value
    }
    val isActive = cellInputState.isActive
    // Tavlen giver alle tre felter i den redigerede række activeCell-fladen (C1-Set-Weight.dc.html:125).
    val isActiveRow = cellInputState.isActiveRow
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val dragStepThresholdPx = with(density) { 35.dp.toPx() }
    val effectiveMax = if (adjustType == AdjustType.RPE) 10.0 else maxValue
    val currentOnTap by rememberUpdatedState(onTap)
    val currentOnCommit by rememberUpdatedState(onCommit)
    val currentValueState by rememberUpdatedState(currentValue)
    val currentStep by rememberUpdatedState(step)
    val currentMinValue by rememberUpdatedState(minValue)
    val currentEffectiveMax by rememberUpdatedState(effectiveMax)
    val currentDragStepThresholdPx by rememberUpdatedState(dragStepThresholdPx)
    var rememberedValue by remember { mutableDoubleStateOf(currentValue) }
    var dragStartValue by remember { mutableDoubleStateOf(currentValue) }
    var totalDrag by remember { mutableFloatStateOf(0f) }
    var lastStep by remember { mutableIntStateOf(0) }
    var isDragging by remember { mutableStateOf(false) }
    val showPlaceholder = !isDragging && currentValue == 0.0 && targetValue != null && !isCompleted
    // Drag starts from the placeholder target, not the 0.0 behind it.
    val latestPlaceholderStart by rememberUpdatedState(
        if (showPlaceholder) targetValue else null
    )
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
        isActive -> cellInputState.currentValue?.ifEmpty { fallbackText } ?: fallbackText
        else -> fallbackText
    }
    val cellShape = SetCellShape
    val interactionSource = remember { MutableInteractionSource() }
    val isEmptyValue = displayText == EmptyCellValue
    val visual = setCellVisual(
        isEditing = isActive,
        isActiveRow = isActiveRow,
        isCompleted = isCompleted,
        isReadOnly = isReadOnly,
        showPlaceholder = showPlaceholder,
        isEmptyValue = isEmptyValue
    )
    val cellModifier = Modifier
        .background(visual.container, cellShape)
        .then(
            when {
                isActive -> Modifier.border(2.dp, MaterialTheme.colorScheme.primary, cellShape)
                // Open cells get a 1 dp edge, so weight and reps read as editable in glare (A11Y-010).
                !isCompleted && !isReadOnly && !isActiveRow ->
                    Modifier.border(1.dp, ControlOutline, cellShape)
                else -> Modifier
            }
        )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .then(
                if (interactionEnabled) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = { currentOnTap() }
                    )
                } else {
                    Modifier
                }
            )
            .semantics {
                role = Role.Button
                val prefix = if (setNumber != null) "Set $setNumber, " else ""
                contentDescription = when (adjustType) {
                    AdjustType.WEIGHT -> "${prefix}Edit weight, currently $displayText"
                    AdjustType.REPS -> "${prefix}Edit reps, currently $displayText"
                    AdjustType.RPE -> "${prefix}Edit RPE, currently $displayText"
                }
            }
            .pointerInput(isCompleted, interactionEnabled) {
                if (isCompleted || !interactionEnabled) return@pointerInput
                try {
                    detectDragGesturesAfterLongPress(
                        onDragStart = {
                            haptic.perform(TouchRole.GRAB)
                            val startValue = latestPlaceholderStart ?: rememberedValue
                            dragStartValue = startValue
                            rememberedValue = startValue
                            totalDrag = 0f
                            lastStep = 0
                            isDragging = true
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            totalDrag += dragAmount.y
                            val steps = (-totalDrag / currentDragStepThresholdPx).toInt()
                            val newValue =
                                (dragStartValue + steps * currentStep).coerceIn(
                                    currentMinValue,
                                    currentEffectiveMax
                                )
                            if (steps != lastStep) {
                                lastStep = steps
                                if (newValue != rememberedValue) {
                                    rememberedValue = newValue
                                    haptic.perform(TouchRole.TICK)
                                }
                            }
                        },
                        onDragEnd = {
                            isDragging = false
                            // Langt tryk uden træk skriver ellers pladsholderen som målt værdi (R1-BUG-01).
                            if (lastStep != 0 && rememberedValue != dragStartValue) {
                                currentOnCommit(rememberedValue)
                            }
                        },
                        onDragCancel = {
                            // Afbrudt træk ruller tilbage til startværdien og gemmer intet (#R4:LOGIC-021).
                            isDragging = false
                            totalDrag = 0f
                            lastStep = 0
                            rememberedValue = dragStartValue
                        }
                    )
                } finally {
                    isDragging = false
                    rememberedValue = currentValueState
                }
            }
            .then(cellModifier)
            .clip(cellShape)
            .indication(
                interactionSource = interactionSource,
                indication = ripple(bounded = true)
            )
    ) {
        Text(
            text = displayText,
            modifier = Modifier.padding(horizontal = 4.dp),
            style = visual.style,
            color = visual.color,
            maxLines = 1,
            softWrap = false,
            autoSize = TextAutoSize.StepBased(
                minFontSize = ironLogScaleIndependentFloor(11f, visual.style.fontSize),
                maxFontSize = visual.style.fontSize
            )
        )
        if (isDragging) {
            Popup(
                alignment = Alignment.TopCenter,
                offset = IntOffset(0, with(density) { -48.dp.roundToPx() })
            ) {
                Surface(
                    shape = PillShape,
                    color = MaterialTheme.colorScheme.inverseSurface,
                    shadowElevation = 4.dp,
                    modifier = Modifier.clearAndSetSemantics {}
                ) {
                    Text(
                        text = displayText,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight(650),
                        color = MaterialTheme.colorScheme.inverseOnSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

internal data class SetCellVisual(
    val style: TextStyle,
    val color: Color,
    val container: Color
)

/** `activeCell` (Fundament.dc.html:46): primary 16 % i mørkt tema og 10 % i lyst. */
private const val ActiveCellFillAlphaDark = 0.16f
private const val ActiveCellFillAlphaLight = 0.10f

@Composable
internal fun activeCellFill(): Color {
    val alpha = if (LocalIsDarkTheme.current ?: isSystemInDarkTheme()) {
        ActiveCellFillAlphaDark
    } else {
        ActiveCellFillAlphaLight
    }
    return MaterialTheme.colorScheme.primary.copy(alpha = alpha)
}

/** Den redigerede celle og resten af dens række bærer `activeCell`; færdige og læste rækker er fladeløse.
 *  Kun det fokuserede felt får `IronLogActiveCellValue`. */
@Composable
internal fun setCellVisual(
    isEditing: Boolean,
    isActiveRow: Boolean = false,
    isCompleted: Boolean,
    isReadOnly: Boolean,
    showPlaceholder: Boolean,
    isEmptyValue: Boolean = false
): SetCellVisual {
    val scheme = MaterialTheme.colorScheme
    val container = when {
        isCompleted || isReadOnly -> Color.Transparent
        isEditing || isActiveRow -> activeCellFill()
        else -> scheme.surfaceContainerHighest
    }
    if (isEmptyValue) {
        return SetCellVisual(
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant,
            container = container
        )
    }
    val style = when {
        isEditing -> IronLogActiveCellValue
        isCompleted -> IronLogCellValue
        else -> IronLogCellValue.copy(
            fontWeight = if (showPlaceholder) FontWeight.Normal else FontWeight.SemiBold
        )
    }
    val color = when {
        showPlaceholder -> scheme.onSurface.copy(alpha = PlaceholderAlpha)
        isEditing -> scheme.onSurface
        isCompleted -> scheme.onSurfaceVariant
        else -> scheme.onSurface
    }
    return SetCellVisual(style = style, color = color, container = container)
}

private data class CellActiveState(
    val isActiveRow: Boolean,
    val isActive: Boolean,
    val currentValue: String?
)
