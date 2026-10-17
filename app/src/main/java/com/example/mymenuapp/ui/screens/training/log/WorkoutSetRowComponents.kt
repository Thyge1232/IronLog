package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.RemoveCircle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.ui.components.formatRpe
import com.example.mymenuapp.ui.components.formatWeight
import com.example.mymenuapp.ui.theme.DataFontFamily
import com.example.mymenuapp.ui.theme.IronLogCellValue
import com.example.mymenuapp.ui.theme.PlaceholderAlpha
import com.example.mymenuapp.ui.theme.SetRowHeight
import com.example.mymenuapp.ui.theme.SignalRole
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import com.example.mymenuapp.ui.theme.signalPalette
import kotlinx.coroutines.flow.StateFlow

// UI2-#5: Kolonnespec for header og rækker i sæt-tabellen.
internal const val COL_WEIGHT_SET = 0.14f
internal const val COL_WEIGHT_KG = 0.35f
internal const val COL_WEIGHT_REPS = 0.26f
internal const val COL_WEIGHT_RPE = 0.25f
internal val ColumnDividerWidth = 1.dp
// LX23: 8dp spacing mellem RPE og Log set for touch-sikkerhed.
internal val CheckColumnGutter = 8.dp
internal val CheckColumnWidth = 56.dp
internal val SetActionPillMinWidth = 144.dp

@Composable
fun SetGridHeaderLabel(text: String, modifier: Modifier) {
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
    val rowAlpha by animateFloatAsState(
        targetValue = if (isCompleted) 0.7f else 1f,
        label = "rowAlpha"
    )
    val currentOnToggleCompleted by rememberUpdatedState(onToggleCompleted)
    val currentIsCompleted by rememberUpdatedState(isCompleted)
    val showFocus = isFocused && !isReadOnly && !isDeleteMode
    key(set.id) {
        val dismissState =
            rememberSwipeToDismissBoxState(positionalThreshold = { with(density) { 80.dp.toPx() } })
        LaunchedEffect(dismissState.currentValue) {
            when (dismissState.currentValue) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    haptic.perform(TouchRole.TOGGLE_ON)
                    onToggleCompleted(true)
                    dismissState.snapTo(SwipeToDismissBoxValue.Settled)
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    haptic.perform(TouchRole.TOGGLE_OFF)
                    onToggleCompleted(false)
                    dismissState.snapTo(SwipeToDismissBoxValue.Settled)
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
                        when {
                            showFocus && !isCompleted -> Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .border(BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary), RoundedCornerShape(4.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                            isCompleted && !isDeleteMode -> Modifier
                                .background(signalPalette(SignalRole.SUCCESS).tint.copy(alpha = 0.08f), RoundedCornerShape(6.dp))
                            else -> Modifier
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
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(COL_WEIGHT_SET)
                            .fillMaxHeight()
                    ) {
                        Text(
                            text = "${set.setNumber}",
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.Bold,
                            color = if (isCompleted) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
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

@Composable
fun SetActionPill(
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
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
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
    val cellShape = MaterialTheme.shapes.small
    val cellModifier = when {
        isActive -> Modifier
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f), cellShape)
            .border(1.5.dp, MaterialTheme.colorScheme.primary, cellShape)
        !isCompleted && !isReadOnly -> Modifier
            .background(MaterialTheme.colorScheme.surfaceContainerHigh, cellShape)
        else -> Modifier
            .background(Color.Transparent, cellShape)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxHeight()
            .clickable(
                enabled = !isReadOnly,
                interactionSource = remember { MutableInteractionSource() },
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
            .padding(horizontal = 2.dp, vertical = 2.dp)
            .then(cellModifier)
            .clip(cellShape)
    ) {
        Text(
            text = displayText,
            style = IronLogCellValue.copy(
                fontWeight = if (showPlaceholder) FontWeight.Normal else FontWeight.Bold
            ),
            color = when {
                showPlaceholder -> MaterialTheme.colorScheme.onSurface.copy(alpha = PlaceholderAlpha)
                else -> MaterialTheme.colorScheme.onSurface
            },
            maxLines = 1,
            softWrap = false
        )
    }
}
