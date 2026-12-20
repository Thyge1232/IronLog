package com.example.ironlog.ui.screens.training.volume

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Lucide
import com.example.ironlog.domain.BlockType
import com.example.ironlog.domain.volume.CycleWeek
import com.example.ironlog.domain.volume.stripCode
import com.example.ironlog.ui.theme.TouchRole
import com.example.ironlog.ui.theme.perform
import kotlin.math.roundToInt

internal const val CycleStripTrackTag = "cycle-strip-track"

@Composable
fun CycleStrip(
    cycle: List<CycleWeek>,
    selectedIndex: Int,
    currentIndex: Int?,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val currentSelectedIndex by rememberUpdatedState(selectedIndex)
    val currentOnSelect by rememberUpdatedState(onSelect)
    val selectedWeek = cycle[selectedIndex]
    val compactLabel = LocalDensity.current.fontScale >= LARGE_CYCLE_LABEL_SCALE
    val barColor = MaterialTheme.colorScheme.onSurfaceVariant
    val selColor = MaterialTheme.colorScheme.primary
    val caretPath = remember { Path() }
    val maxMultiplier = remember(cycle) { cycle.maxOf { it.multiplier } }
    val blockGroups = remember(cycle) { cycleBlockGroups(cycle) }
    val thumbIndex by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = tween(durationMillis = 200),
        label = "cycleThumb"
    )

    val outlineDividerColor = MaterialTheme.colorScheme.outlineVariant

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .testTag(CycleStripTrackTag)
                .semantics(mergeDescendants = false) {
                    contentDescription = "Training cycle week selector"
                    stateDescription = cycleWeekDescription(selectedWeek, selectedIndex + 1, cycle.size)
                    progressBarRangeInfo = ProgressBarRangeInfo(
                        current = selectedIndex.toFloat(),
                        range = 0f..cycle.lastIndex.coerceAtLeast(0).toFloat(),
                        steps = (cycle.size - 2).coerceAtLeast(0)
                    )
                    setProgress { value ->
                        val target = value.roundToInt().coerceIn(0, cycle.lastIndex)
                        if (target != selectedIndex) {
                            haptic.perform(TouchRole.TICK)
                            onSelect(target)
                            true
                        } else {
                            false
                        }
                    }
                }
        ) {
            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .pointerInput(cycle.size) {
                        detectTapGestures { off ->
                            val target = indexForX(off.x, size.width, cycle.size)
                            if (target != currentSelectedIndex) {
                                currentOnSelect(target)
                                haptic.perform(TouchRole.TICK)
                            }
                        }
                    }
                    .pointerInput(cycle.size) {
                        var last = -1
                        // Only horizontal slop starts a drag; vertical drag passes through to scroll.
                        detectHorizontalDragGestures(
                            onDragStart = { last = -1 },
                            onDragEnd = { last = -1 },
                            onDragCancel = { last = -1 },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                val i = indexForX(change.position.x, size.width, cycle.size)
                                if (i != last) {
                                    last = i
                                    currentOnSelect(i)
                                    haptic.perform(TouchRole.TICK)
                                }
                            }
                        )
                    }
            ) {
                val n = cycle.size
                val step = size.width / n
                cycle.forEachIndexed { i, wk ->
                    val hgt = barHeightFor(wk.multiplier, maxMultiplier, size.height)
                    val left = i * step + step * 0.18f
                    // Inactive bars at 0.75 alpha keep ≥3:1 contrast against the surface (non-text).
                    drawRoundRect(
                        color = if (i == selectedIndex) selColor else barColor.copy(alpha = 0.75f),
                        topLeft = Offset(left, size.height * 0.82f - hgt),
                        size = Size(step * 0.64f, hgt),
                        cornerRadius = CornerRadius(2.dp.toPx())
                    )
                }
                // The dot shows the program's week when it is not the selected one.
                if (currentIndex != null && currentIndex != selectedIndex) {
                    drawCircle(
                        color = barColor,
                        radius = 4.dp.toPx(),
                        center = Offset(currentIndex * step + step / 2f, size.height * 0.90f)
                    )
                }
                val tx = thumbIndex * step + step / 2f
                caretPath.rewind()
                caretPath.moveTo(tx - 6.dp.toPx(), size.height * 0.86f)
                caretPath.lineTo(tx + 6.dp.toPx(), size.height * 0.86f)
                caretPath.lineTo(tx, size.height * 0.98f)
                caretPath.close()
                drawPath(caretPath, selColor)
                var weekOffset = 0
                blockGroups.forEachIndexed { idx, (_, weeks) ->
                    weekOffset += weeks
                    if (idx < blockGroups.lastIndex) {
                        val boundaryX = weekOffset * step
                        drawLine(
                            color = outlineDividerColor.copy(alpha = 0.7f),
                            start = Offset(boundaryX, 6.dp.toPx()),
                            end = Offset(boundaryX, size.height - 6.dp.toPx()),
                            strokeWidth = 1.dp.toPx()
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp)
                .semantics { hideFromAccessibility() },
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            cycle.forEachIndexed { i, _ ->
                Text(
                    text = "${i + 1}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f).semantics { hideFromAccessibility() },
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp)
                .semantics { hideFromAccessibility() },
            verticalAlignment = Alignment.CenterVertically
        ) {
            blockGroups.forEachIndexed { idx, (block, weeks) ->
                if (idx > 0) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(10.dp)
                            .background(outlineDividerColor)
                    )
                }
                Text(
                    text = block.stripCode,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(weeks.toFloat()).semantics { hideFromAccessibility() },
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    haptic.perform(TouchRole.TICK)
                    onSelect((selectedIndex - 1).coerceAtLeast(0))
                },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Lucide.ChevronLeft,
                    contentDescription = "Previous week",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp)
                )
            }

            Text(
                text = cycleStatusLabel(selectedWeek, compact = compactLabel),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f, fill = false).padding(horizontal = 4.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )

            IconButton(
                onClick = {
                    haptic.perform(TouchRole.TICK)
                    onSelect((selectedIndex + 1).coerceAtMost(cycle.lastIndex))
                },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Lucide.ChevronRight,
                    contentDescription = "Next week",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

private fun indexForX(x: Float, width: Int, n: Int): Int =
    ((x / width) * n).toInt().coerceIn(0, n - 1)

internal const val LARGE_CYCLE_LABEL_SCALE = 1.3f

// Block boundaries under the bars; each block gets its week width.
internal fun cycleBlockGroups(cycle: List<CycleWeek>): List<Pair<BlockType, Int>> {
    val groups = mutableListOf<Pair<BlockType, Int>>()
    cycle.forEach { week ->
        val last = groups.lastOrNull()
        if (last != null && last.first == week.block) {
            groups[groups.lastIndex] = last.first to last.second + 1
        } else {
            groups += week.block to 1
        }
    }
    return groups
}

// One week format throughout the cockpit: block and week in block.
internal fun cycleStatusLabel(
    week: CycleWeek,
    compact: Boolean
): String {
    val block = if (compact) week.block.stripCode else week.block.displayName
    val weekTag = if (compact) {
        "W${week.weekInBlock}/${week.block.maxWeeks}"
    } else {
        "Week ${week.weekInBlock}/${week.block.maxWeeks}"
    }
    return "$block · $weekTag"
}

internal fun cycleWeekDescription(week: CycleWeek, cycleNumber: Int, cycleLength: Int): String =
    "${week.block.displayName}, Week ${week.weekInBlock} of ${week.block.maxWeeks}, " +
        "Cycle $cycleNumber of $cycleLength"

internal fun barHeightFor(multiplier: Float, maxMultiplier: Float, canvasHeight: Float): Float =
    if (maxMultiplier <= 0f) 0f else canvasHeight * 0.70f * (multiplier / maxMultiplier)
