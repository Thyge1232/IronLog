package com.example.mymenuapp.ui.screens.training.volume

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.domain.volume.CycleWeek
import com.example.mymenuapp.domain.volume.stripCode
import com.example.mymenuapp.ui.theme.CardHairline
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform

@Composable
fun CycleStrip(
    cycle: List<CycleWeek>,
    selectedIndex: Int,
    currentIndex: Int?,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val selectedWeek = cycle[selectedIndex]
    val compactLabel = LocalDensity.current.fontScale >= LARGE_CYCLE_LABEL_SCALE
    val barColor = MaterialTheme.colorScheme.onSurfaceVariant
    val selColor = MaterialTheme.colorScheme.primary
    val thumbIndex by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = tween(durationMillis = 200),
        label = "cycleThumb"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .pointerInput(cycle.size, selectedIndex) {
                        detectTapGestures { off ->
                            val target = indexForX(off.x, size.width, cycle.size)
                            if (target != selectedIndex) {
                                onSelect(target)
                                haptic.perform(TouchRole.TICK)
                            }
                        }
                    }
                    .pointerInput(cycle.size) {
                        var last = -1
                        // Kun vandret slop starter drag; lodret drag skal videre til scroll.
                        detectHorizontalDragGestures { change, _ ->
                            change.consume()
                            val i = indexForX(change.position.x, size.width, cycle.size)
                            if (i != last) {
                                last = i
                                onSelect(i)
                                haptic.perform(TouchRole.TICK)
                            }
                        }
                    }
            ) {
                val n = cycle.size
                val step = size.width / n
                val maxM = cycle.maxOf { it.multiplier }
                cycle.forEachIndexed { i, wk ->
                    val hgt = barHeightFor(wk.multiplier, maxM, size.height)
                    val left = i * step + step * 0.18f
                    // Inaktive søjler på 0,75 alfa holder ≥3:1 mod fladen (ikke-tekst-kontrast).
                    drawRoundRect(
                        color = if (i == selectedIndex) selColor else barColor.copy(alpha = 0.75f),
                        topLeft = Offset(left, size.height * 0.82f - hgt),
                        size = Size(step * 0.64f, hgt),
                        cornerRadius = CornerRadius(2.dp.toPx())
                    )
                }
                // Prikken viser programmets uge, når den ikke er den valgte.
                if (currentIndex != null && currentIndex != selectedIndex) {
                    drawCircle(
                        color = barColor,
                        radius = 4.dp.toPx(),
                        center = Offset(currentIndex * step + step / 2f, size.height * 0.90f)
                    )
                }
                val tx = thumbIndex * step + step / 2f
                val caret = Path().apply {
                    moveTo(tx - 6.dp.toPx(), size.height * 0.86f)
                    lineTo(tx + 6.dp.toPx(), size.height * 0.86f)
                    lineTo(tx, size.height * 0.98f)
                    close()
                }
                drawPath(caret, selColor)
            }

            // Ugerne er tabs for TalkBack; Canvas alene kan ikke bære en tab-selector.
            Row(
                modifier = Modifier
                    .matchParentSize()
                    .selectableGroup()
            ) {
                cycle.forEachIndexed { i, week ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .semantics {
                                role = Role.Tab
                                selected = i == selectedIndex
                                contentDescription = cycleWeekDescription(week, i + 1, cycle.size)
                                onClick(label = "Select week ${i + 1}") {
                                    haptic.perform(TouchRole.TICK)
                                    onSelect(i)
                                    true
                                }
                            }
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            cycle.forEachIndexed { i, _ ->
                Text(
                    text = "${i + 1}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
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
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Previous week",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp)
                )
            }

            Surface(
                modifier = Modifier.weight(1f, fill = false).padding(horizontal = 4.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, CardHairline)
            ) {
                Text(
                    text = cycleStatusLabel(selectedWeek, selectedIndex + 1, cycle.size, compact = compactLabel),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight(650)),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }

            IconButton(
                onClick = {
                    haptic.perform(TouchRole.TICK)
                    onSelect((selectedIndex + 1).coerceAtMost(cycle.lastIndex))
                },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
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

/** Ét ugeformat i hele cockpittet: blok, uge i blok og cyklusnummer. */
internal fun cycleStatusLabel(
    week: CycleWeek,
    cycleNumber: Int,
    cycleLength: Int,
    compact: Boolean
): String {
    val block = if (compact) week.block.stripCode else week.block.displayName
    val weekTag = if (compact) {
        "W${week.weekInBlock}/${week.block.maxWeeks}"
    } else {
        "Week ${week.weekInBlock}/${week.block.maxWeeks}"
    }
    val cycleTag = if (compact) "C$cycleNumber/$cycleLength" else "Cycle $cycleNumber/$cycleLength"
    return "$block · $weekTag · $cycleTag"
}

internal fun cycleWeekDescription(week: CycleWeek, cycleNumber: Int, cycleLength: Int): String =
    "${week.block.displayName}, Week ${week.weekInBlock} of ${week.block.maxWeeks}, " +
        "Cycle $cycleNumber of $cycleLength"

internal fun barHeightFor(multiplier: Float, maxMultiplier: Float, canvasHeight: Float): Float =
    if (maxMultiplier <= 0f) 0f else canvasHeight * 0.70f * (multiplier / maxMultiplier)
