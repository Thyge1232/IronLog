package com.example.mymenuapp.ui.screens.training.program.create

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Info
import com.composables.icons.lucide.Lock
import com.composables.icons.lucide.Lucide
import com.example.mymenuapp.domain.ProgressionEngine
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.ui.components.IronLogInfoDialog
import com.example.mymenuapp.ui.components.formatPercent
import com.example.mymenuapp.ui.components.formatRpeTarget
import com.example.mymenuapp.ui.components.formatWeight
import com.example.mymenuapp.ui.theme.SetRowHeight
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import kotlin.math.roundToInt

@Composable
internal fun BackoffSetsInfoDialog(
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

    IronLogInfoDialog(
        title = "Back-off sets",
        icon = Lucide.Info,
        onDismiss = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (backoffs.isEmpty()) {
                Text(
                    "$count × ${formatPercent(percent)} of the top set",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFeatureSettings = "tnum",
                        fontWeight = FontWeight(650)
                    )
                )
            } else {
                if (topWeight != null && topWeight > 0.0) {
                    Text(
                        "Top set   ${formatWeight(topWeight)} kg × $topReps ${formatRpeTarget(topRpe)}",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight(650)),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                backoffs.forEach {
                    Text(
                        "Back-off  ${formatWeight(it.weight)} kg × ${it.reps} ${formatRpeTarget(it.rpe)}",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight(650)),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "${backoffs.size + 1} sets: 1 top + ${backoffs.size} back-off${if (backoffs.size == 1) "" else "s"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
internal fun SheetFieldCell(
    label: String,
    value: String,
    shape: Shape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    locked: Boolean = false,
    isActive: Boolean = false,
    placeholder: Boolean = false,
    bringIntoViewRequester: BringIntoViewRequester? = null,
    onSwipeStep: ((Int) -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val dragStepThresholdPx = with(density) { 35.dp.toPx() }
    var isDragging by remember { mutableStateOf(false) }
    val updatedOnClick by rememberUpdatedState(onClick)
    val updatedOnSwipeStep by rememberUpdatedState(onSwipeStep)
    val colors = MaterialTheme.colorScheme
    val contentColor = if (locked || placeholder) colors.onSurfaceVariant else colors.onSurface
    val borderColor = if (isActive) colors.primary else colors.outline
    val borderWidth = if (isActive) 2.dp else 1.dp

    Column(
        modifier = modifier
            .then(if (bringIntoViewRequester != null) Modifier.bringIntoViewRequester(bringIntoViewRequester) else Modifier)
            .heightIn(min = SetRowHeight)
            .clip(shape)
            .background(if (locked) colors.surfaceContainerHighest else Color.Transparent)
            .then(if (locked) Modifier else Modifier.border(borderWidth, borderColor, shape))
            .clickable(enabled = !isDragging) { onClick() }
            .semantics {
                contentDescription = if (locked) {
                    "$label $value, set by the progression strategy. Opens an explanation."
                } else {
                    "$label $value, editable"
                }
            }
            .pointerInput(locked, onSwipeStep != null) {
                if (locked) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { updatedOnClick() },
                        onDrag = { change, _ -> change.consume() }
                    )
                    return@pointerInput
                }
                if (updatedOnSwipeStep == null) return@pointerInput
                var totalDrag = 0f
                var lastStep = 0
                try {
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
                } finally {
                    isDragging = false
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (locked) {
                Icon(
                    imageVector = Lucide.Lock,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight(650)),
            color = contentColor,
            maxLines = 1
        )
    }
}
