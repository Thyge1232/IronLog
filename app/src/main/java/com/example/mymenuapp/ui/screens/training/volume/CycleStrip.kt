package com.example.mymenuapp.ui.screens.training.volume

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.domain.volume.CycleWeek
import com.example.mymenuapp.ui.theme.DataFontFamily
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import kotlin.math.roundToInt

@Composable
fun CycleStrip(
    cycle: List<CycleWeek>,
    segments: List<Pair<String, IntRange>>,
    selectedIndex: Int,
    currentIndex: Int?,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val selected = cycle[selectedIndex]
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
                .pointerInput(cycle.size) {
                    detectTapGestures { off ->
                        onSelect(indexForX(off.x, size.width, cycle.size))
                        haptic.perform(TouchRole.KEY)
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
                            haptic.perform(TouchRole.KEY)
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
            currentIndex?.let { i ->
                drawCircle(
                    color = barColor,
                    radius = 2.5.dp.toPx(),
                    center = Offset(i * step + step / 2f, size.height * 0.90f)
                )
            }
            val tx = thumbIndex * step + step / 2f
            val caret = Path().apply {
                moveTo(tx - 4.dp.toPx(), size.height * 0.88f)
                lineTo(tx + 4.dp.toPx(), size.height * 0.88f)
                lineTo(tx, size.height * 0.98f)
                close()
            }
            drawPath(caret, selColor)
        }

        // ── 2. SEGMENT LABELS (#13: Centrum-placering med Bounds-Clamping) ──
        Layout(
            content = {
                segments.forEach { (label, _) ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = DataFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp)
        ) { measurables, constraints ->
            val placeables = measurables.map { it.measure(constraints.copy(minWidth = 0)) }
            val n = cycle.size.coerceAtLeast(1)
            val totalWidth = constraints.maxWidth
            val maxHeight = placeables.maxOfOrNull { it.height } ?: 0
            val gap = LabelMinGap.roundToPx()

            // #VC-11: den gamle `coerceIn(0, totalWidth - width)` klemte kun mod SKÆRMKANTEN
            // og så aldrig på naboen. PEAK og DELOAD er begge 1-uges segmenter yderst til
            // højre, så deres centre konvergerer uanset bredde — ved fontScale 1,3 blev
            // ordene tegnet oven i hinanden ("PEAKDELOAD" med K og D i samme kolonne).
            //
            // To passes frem for at forkorte eller rotere labelen: en label der er skubbet
            // et par dp fra sit centrum peger stadig på sine egne søjler (det er hele
            // CycleStripLabelMappingTest's krav), mens en afkortet blokkode ikke gør.
            //   frem:   skub højre, så label i aldrig starter inde i label i-1
            //   tilbage: træk venstre, så den sidste holder sig inden for kanten
            val xs = IntArray(placeables.size)
            placeables.forEachIndexed { i, placeable ->
                val weeks = segments.getOrNull(i)?.second
                val centerFraction =
                    if (weeks == null) 0f
                    else (weeks.first + (weeks.last - weeks.first + 1) / 2f) / n
                xs[i] = (centerFraction * totalWidth - placeable.width / 2f).roundToInt()
            }
            for (i in placeables.indices) {
                val floor = if (i == 0) 0 else xs[i - 1] + placeables[i - 1].width + gap
                xs[i] = xs[i].coerceAtLeast(floor)
            }
            for (i in placeables.indices.reversed()) {
                val ceiling =
                    if (i == placeables.lastIndex) totalWidth - placeables[i].width
                    else xs[i + 1] - placeables[i].width - gap
                xs[i] = xs[i].coerceAtMost(ceiling).coerceAtLeast(0)
            }

            layout(totalWidth, maxHeight) {
                placeables.forEachIndexed { i, placeable ->
                    placeable.placeRelative(x = xs[i], y = 0)
                }
            }
        }

        // ── 3. NAVIGATION CONTROLS (#V-03: Redundant ugetekst saneret, 48dp knapper) ──
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { onSelect((selectedIndex - 1).coerceAtLeast(0)) },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Previous week",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(Modifier.weight(1f))

            IconButton(
                onClick = { onSelect((selectedIndex + 1).coerceAtMost(cycle.lastIndex)) },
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

/** #VC-11: mindste luft mellem to bloklabels. Under ~4dp læses de som ét ord. */
private val LabelMinGap = 6.dp

private fun indexForX(x: Float, width: Int, n: Int): Int =
    ((x / width) * n).toInt().coerceIn(0, n - 1)

internal fun barHeightFor(multiplier: Float, maxMultiplier: Float, canvasHeight: Float): Float =
    if (maxMultiplier <= 0f) 0f else canvasHeight * 0.70f * (multiplier / maxMultiplier)