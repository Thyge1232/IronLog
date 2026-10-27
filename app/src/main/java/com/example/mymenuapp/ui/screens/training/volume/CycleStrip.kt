package com.example.mymenuapp.ui.screens.training.volume

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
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
    segments: List<Pair<String, IntRange>> = emptyList(),
    selectedIndex: Int,
    currentIndex: Int?,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val selected = cycle[selectedIndex]
    val compactLabel = LocalDensity.current.fontScale >= LARGE_CYCLE_LABEL_SCALE
    val barColor = MaterialTheme.colorScheme.onSurfaceVariant
    val selColor = MaterialTheme.colorScheme.primary
    val thumbIndex by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = tween(durationMillis = 200),
        label = "cycleThumb"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        // ── 1. BAR CANVAS (Full Width) ──
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .semantics {
                    progressBarRangeInfo = ProgressBarRangeInfo(
                        current = selectedIndex.toFloat(),
                        range = 0f..cycle.lastIndex.toFloat(),
                        steps = (cycle.size - 2).coerceAtLeast(0)
                    )
                    contentDescription = "${selected.block.displayName}, Week ${selected.weekInBlock}"
                }
                .pointerInput(cycle.size, selectedIndex) {
                    detectTapGestures { off ->
                        val target = indexForX(off.x, size.width, cycle.size)
                        // VC-5: Guard mod gentagne ticks ved tryk på allerede valgt uge
                        if (target != selectedIndex) {
                            onSelect(target)
                            haptic.perform(TouchRole.TICK)
                        }
                    }
                }
                .pointerInput(cycle.size) {
                    var last = -1
                    detectDragGestures { change, _ ->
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
                // #V-08: Hævet alpha på inaktive søjler til 0.75f for ≥3:1 ikke-tekst-kontrast
                drawRoundRect(
                    color = if (i == selectedIndex) selColor else barColor.copy(alpha = 0.75f),
                    topLeft = Offset(left, size.height * 0.82f - hgt),
                    size = Size(step * 0.64f, hgt),
                    cornerRadius = CornerRadius(2.dp.toPx())
                )
            }
            // #4: Spring dot når valgt uge = programmets uge (ellers skjult bag caret)
            if (currentIndex != null && currentIndex != selectedIndex) {
                drawCircle(
                    color = barColor,
                    radius = 4.dp.toPx(),
                    center = Offset(currentIndex * step + step / 2f, size.height * 0.90f)
                )
            }
            // VC-3: Forstørret caret bredde til 12dp (tidligere 8dp)
            val tx = thumbIndex * step + step / 2f
            val caret = Path().apply {
                moveTo(tx - 6.dp.toPx(), size.height * 0.86f)
                lineTo(tx + 6.dp.toPx(), size.height * 0.86f)
                lineTo(tx, size.height * 0.98f)
                close()
            }
            drawPath(caret, selColor)
        }

        // ── 2. WEEK NUMBER LABELS ──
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

        // ── 3. NAVIGATION CONTROLS (Centreret uge- og blokstatus i tommelfingerhøjde) ──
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

            // Centreret uge- og blokstatus i tommelfingerzonen (nul spildplads!)
            Surface(
                modifier = Modifier.weight(1f, fill = false).padding(horizontal = 4.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, CardHairline)
            ) {
                Text(
                    text = cycleStatusLabel(selected, compact = compactLabel),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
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

/** B7-13: ved stor tekst bruges blokkens strip-kode, så blok og uge står på én linje. */
internal fun cycleStatusLabel(week: CycleWeek, compact: Boolean): String {
    val block = if (compact) week.block.stripCode else week.block.displayName
    return "$block · Week\u00A0${week.weekInBlock}\u00A0of\u00A0${week.block.maxWeeks}"
}

internal fun barHeightFor(multiplier: Float, maxMultiplier: Float, canvasHeight: Float): Float =
    if (maxMultiplier <= 0f) 0f else canvasHeight * 0.70f * (multiplier / maxMultiplier)