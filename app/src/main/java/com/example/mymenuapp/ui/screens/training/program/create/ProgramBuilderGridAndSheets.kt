package com.example.mymenuapp.ui.screens.training.program.create

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mymenuapp.domain.ProgressionEngine
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.ui.components.formatWeight
import com.example.mymenuapp.ui.theme.DataFontFamily
import com.example.mymenuapp.ui.theme.DialogShape
import com.example.mymenuapp.ui.theme.PillShape
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SheetContainer
import com.example.mymenuapp.ui.theme.SignalRole
import com.example.mymenuapp.ui.theme.TextBlue
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import com.example.mymenuapp.ui.theme.signalPalette
import kotlin.math.roundToInt

internal val CellTouchInset = 4.dp
internal val MinTouchTarget = 48.dp
internal val StatusChipShape = RoundedCornerShape(50)

@Composable
internal fun BackoffSetsInfoDialog(
    strategy: ProgressionStrategy.RpeAuto,
    topWeight: Double?,
    topRpe: Float,
    topReps: String,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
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
        shape = DialogShape,
        containerColor = SheetContainer,
        confirmButton = {
            TextButton(
                onClick = {
                    haptic.perform(TouchRole.TICK)
                    onDismiss()
                },
                shape = PillShape,
                modifier = Modifier.heightIn(min = SecondaryActionHeight)
            ) {
                Text("Close", fontWeight = FontWeight.Bold)
            }
        },
        title = {
            Text(
                text = "Back-off sets",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.semantics { heading() }
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (backoffs.isEmpty()) {
                    Text(
                        "$count × $percent% of the top set",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFeatureSettings = "tnum",
                            fontWeight = FontWeight.Bold
                        )
                    )
                } else {
                    // Top set listed first so the tapped number is explained alongside backoffs.
                    if (topWeight != null && topWeight > 0.0) {
                        Text(
                            "Top set   ${formatWeight(topWeight)} kg × $topReps @ $topRpe",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = DataFontFamily,
                                fontFeatureSettings = "tnum",
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    backoffs.forEach {
                        Text(
                            "Back-off  ${formatWeight(it.weight)} kg × ${it.reps} @ ${it.rpe}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = DataFontFamily,
                                fontFeatureSettings = "tnum",
                                fontWeight = FontWeight.Bold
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
    locked: Boolean = false,
    marker: String? = null,
    enabled: Boolean = !locked
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val dragStepThresholdPx = with(density) { 35.dp.toPx() }
    var totalDrag by remember { mutableFloatStateOf(0f) }
    var lastStep by remember { mutableIntStateOf(0) }
    var isDragging by remember { mutableStateOf(false) }
    val updatedOnSwipeStep by rememberUpdatedState(onSwipeStep)

    val shape = MaterialTheme.shapes.small
    val cellBackground = when {
        isFocused -> MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
        enabled -> MaterialTheme.colorScheme.surfaceContainerHigh
        else -> Color.Transparent
    }

    Box(
        modifier = modifier
            .height(MinTouchTarget)
            .background(cellBackground, shape)
            .then(
                if (isFocused) {
                    Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, shape)
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(horizontal = CellTouchInset)
                .clickable(enabled = enabled || locked) {
                    if (!isDragging) onClick()
                }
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
                            onDragStart = { onClick() },
                            onDrag = { change, _ -> change.consume() }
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
        val markerColor = TextBlue
        Text(
            text = buildAnnotatedString {
                append(value)
                if (marker != null) {
                    withStyle(
                        SpanStyle(
                            color = markerColor,
                            // design-rules:allow K13-fontsize — superscript marker sized to base glyph.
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
                    placeholderStyle -> MaterialTheme.colorScheme.onSurfaceVariant
                    locked -> MaterialTheme.colorScheme.onSurfaceVariant
                    dimmed && !isFocused -> MaterialTheme.colorScheme.onSurfaceVariant
                    else -> MaterialTheme.colorScheme.onSurface
                }
            )
        )
    }
}

private val STACK_BOUND_EQUIPMENT = setOf("MACHINE", "CABLE", "KETTLEBELL", "BAND")

internal fun stackRoundWarning(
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
internal fun StackRoundChip(label: String) {
    Surface(
        color = signalPalette(SignalRole.WARNING).tint,
        shape = StatusChipShape,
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
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = DataFontFamily,
                    fontFeatureSettings = "tnum",
                    fontWeight = FontWeight.Bold
                ),
                color = signalPalette(SignalRole.WARNING).onTint,
                maxLines = 1
            )
        }
    }
}
