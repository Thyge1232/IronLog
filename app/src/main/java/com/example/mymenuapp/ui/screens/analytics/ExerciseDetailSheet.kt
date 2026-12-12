package com.example.mymenuapp.ui.screens.analytics

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.TrendingUp
import com.example.mymenuapp.domain.ai.E1rmTrendCalculator
import com.example.mymenuapp.ui.components.IronLogBottomSheet
import com.example.mymenuapp.ui.components.IronLogSegmentedControl
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.ui.components.IronLogSheetSection
import com.example.mymenuapp.ui.components.IronLogTertiaryButton
import com.example.mymenuapp.ui.components.formatCount
import com.example.mymenuapp.ui.components.formatRpe
import com.example.mymenuapp.ui.components.formatWeight
import com.example.mymenuapp.ui.theme.IronLogAutoSizeFloorCaption
import com.example.mymenuapp.ui.theme.PillShape
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SignalRole
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private const val INITIAL_VISIBLE_SESSIONS = 10

internal data class ChartDisplayPoint(
    val value: Float,
    val date: LocalDate?,
    val headlineText: String,
    val tooltipText: String
)

/** Bundark pr. øvelse (#92f): interaktiv graf, metric-skift, Rep-PR-oversigt og historik. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ExerciseDetailSheet(
    detail: ExerciseDetailState,
    span: String,
    isRelativeStrength: Boolean = false,
    bodyweightKg: Double? = null,
    /** Rækkens ×BW pr. dato; uden den ville arket dele med én vejning og love et andet delta (LOGIC-020). */
    relativeSeries: List<Float>? = null,
    onEditExercise: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onNavigateToWorkoutDate: (LocalDate) -> Unit = {}
) {
    var selectedMetric by rememberSaveable(detail.exerciseId) { mutableStateOf(ExerciseMetric.E1RM) }
    var showAllSessions by rememberSaveable(detail.exerciseId) { mutableStateOf(false) }

    IronLogBottomSheet(
        onDismissRequest = onDismiss,
        header = {
            IronLogSheetHeader(
                onClose = onDismiss,
                icon = Lucide.TrendingUp,
                closeContentDescription = "Close exercise details"
            ) {
                Text(
                    text = detail.exerciseName,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() }
                )
            }
        },
        footer = if (onEditExercise != null) {
            {
                IronLogTertiaryButton(
                    text = "Edit exercise",
                    onClick = onEditExercise,
                    modifier = Modifier.fillMaxWidth(),
                    height = SecondaryActionHeight,
                    shape = PillShape
                )
            }
        } else null
    ) {
        Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
            val relativePlot = if (isRelativeStrength) {
                relativeSeriesForSheet(detail.e1rmSeries, relativeSeries, bodyweightKg)
            } else {
                null
            }
            val isRel = relativePlot != null && selectedMetric == ExerciseMetric.E1RM
            val periodSuffix = if (span == "all time") "all time" else "last $span"
            val sectionTitle = when (selectedMetric) {
                ExerciseMetric.E1RM -> if (isRel) {
                    "Relative strength (no RPE = 8) · $periodSuffix"
                } else {
                    "e1RM (no RPE = 8) · $periodSuffix"
                }
                ExerciseMetric.BEST_SET -> "Best set · $periodSuffix"
                ExerciseMetric.MAX_WEIGHT -> "Max weight · $periodSuffix"
                ExerciseMetric.VOLUME -> "Session volume · $periodSuffix"
            }

            if (!detail.isLoading) {
                IronLogSegmentedControl(
                    items = ExerciseMetric.entries,
                    selected = selectedMetric,
                    onSelect = { selectedMetric = it },
                    label = { it.label },
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    equalWidth = true,
                    minHeight = SecondaryActionHeight
                )
            }

            IronLogSheetSection(title = sectionTitle) {
                val points = remember(detail, selectedMetric, isRel, relativePlot) {
                    buildChartDisplayPoints(detail, selectedMetric, isRel, relativePlot)
                }
                when {
                    detail.isLoading -> SheetLine("Loading")
                    points.isEmpty() -> SheetLine(
                        if (selectedMetric == ExerciseMetric.E1RM) "No e1RM in this period"
                        else "No sets in this period"
                    )
                    else -> InteractiveExerciseChart(
                        points = points,
                        metric = selectedMetric,
                        isRelativeStrength = isRel,
                        resetKey = "${detail.exerciseId}-${selectedMetric.name}-$span"
                    )
                }
            }

            if (!detail.isLoading && detail.repPrs.isNotEmpty()) {
                RepPrOverviewSection(repPrs = detail.repPrs)
            }

            IronLogSheetSection(title = "Last session") {
                if (detail.isLoading) {
                    SheetLine("Loading")
                } else if (detail.lastDate == null) {
                    SheetLine("No sets logged yet")
                } else {
                    SheetLine(detail.lastDate.format(DETAIL_DATE_FORMAT), emphasised = true)
                    detail.lastSets.forEach { set ->
                        SheetLine(
                            buildString {
                                append("${formatWeight(set.weightKg)}\u00A0kg × ${set.reps}")
                                set.rpe?.let { append(" · RPE ${formatRpe(it)}") }
                            }
                        )
                    }
                }
            }

            IronLogSheetSection(title = "Next planned") {
                val target = detail.nextTarget
                when {
                    detail.isLoading -> SheetLine("Loading")
                    target == null -> SheetLine("Not in your active program")
                    target.weightKg == null -> SheetLine("${target.reps} reps · no weight set yet")
                    else -> SheetLine(
                        buildString {
                            append("${formatWeight(target.weightKg)}\u00A0kg × ${target.reps}")
                            target.rpe?.let { append(" · RPE ${formatRpe(it)}") }
                        },
                        emphasised = true
                    )
                }
            }

            if (!detail.isLoading && detail.sessions.isNotEmpty()) {
                SessionHistorySection(
                    sessions = detail.sessions,
                    showAll = showAllSessions,
                    onShowAll = { showAllSessions = true },
                    onSessionClick = { date ->
                        onDismiss()
                        onNavigateToWorkoutDate(date)
                    }
                )
            }
        }
    }
}

internal fun buildChartDisplayPoints(
    detail: ExerciseDetailState,
    metric: ExerciseMetric,
    isRelative: Boolean,
    relativePlot: List<Float>?
): List<ChartDisplayPoint> = when (metric) {
    ExerciseMetric.E1RM -> {
        val values = if (isRelative) relativePlot ?: detail.e1rmSeries else detail.e1rmSeries
        val dates = if (isRelative) {
            detail.chartPoints.filter { it.relativeE1rm != null }.map { it.date }
        } else {
            detail.chartPoints.filter { it.e1rmKg != null }.map { it.date }
        }
        values.mapIndexed { index, value ->
            val date = if (dates.size == values.size) dates[index] else null
            val formatted = if (isRelative) {
                String.format(Locale.US, "%.2f×BW", value)
            } else {
                "${formatE1rm(value)}\u00A0kg"
            }
            ChartDisplayPoint(
                value = value,
                date = date,
                headlineText = formatted,
                tooltipText = formatted
            )
        }
    }
    ExerciseMetric.BEST_SET -> detail.chartPoints.map { pt ->
        val setSummary = "${formatWeight(pt.bestSetWeightKg)}\u00A0kg × ${pt.bestSetReps}"
        val tip = buildString {
            append(setSummary)
            pt.bestSetRpe?.let { append(" · RPE ${formatRpe(it)}") }
        }
        ChartDisplayPoint(
            value = pt.bestSetVolumeKg,
            date = pt.date,
            headlineText = setSummary,
            tooltipText = tip
        )
    }
    ExerciseMetric.MAX_WEIGHT -> detail.chartPoints.map { pt ->
        val formatted = "${formatWeight(pt.maxWeightKg.toDouble())}\u00A0kg"
        ChartDisplayPoint(
            value = pt.maxWeightKg,
            date = pt.date,
            headlineText = formatted,
            tooltipText = formatted
        )
    }
    ExerciseMetric.VOLUME -> detail.chartPoints.map { pt ->
        val formatted = "${formatCount(pt.volumeKg.roundToInt())}\u00A0kg"
        ChartDisplayPoint(
            value = pt.volumeKg,
            date = pt.date,
            headlineText = formatted,
            tooltipText = formatted
        )
    }
}

@Composable
private fun InteractiveExerciseChart(
    points: List<ChartDisplayPoint>,
    metric: ExerciseMetric,
    isRelativeStrength: Boolean,
    resetKey: String
) {
    val haptic = LocalHapticFeedback.current
    var selectedIndex by remember(resetKey) { mutableStateOf<Int?>(null) }
    val values = remember(points) { points.map { it.value } }
    val trend = remember(values) { E1rmTrendCalculator.of(values.map { it.toDouble() }) }
    val isFlat = trend?.direction == E1rmTrendCalculator.Direction.FLAT
    val isGain = remember(values, isRelativeStrength) { sparklineIsGain(values, isRelativeStrength) }
    val gainColor = MaterialTheme.colorScheme.tertiary
    val neutralColor = MaterialTheme.colorScheme.onSurfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary
    val trendColor = if (isGain) gainColor else neutralColor
    val hasRoundedPeakAboveBaseline = values.size >= 2 && values.any { point ->
        val diff = point - values.first()
        if (isRelativeStrength) Math.round(diff * 100f) > 0 else Math.round(diff) > 0
    }
    val upperColor = if (!isGain && !hasRoundedPeakAboveBaseline) neutralColor else gainColor
    val outlineColor = MaterialTheme.colorScheme.outline
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.14f)
    val density = LocalDensity.current
    val dashEffect = remember(density) {
        with(density) { PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())) }
    }

    val activePoint = selectedIndex?.let { points.getOrNull(it) } ?: points.last()
    val minVal = remember(values) { values.minOrNull() ?: 0f }
    val maxVal = remember(values) { values.maxOrNull() ?: 0f }
    val mid = (minVal + maxVal) / 2f
    val minSpan = kotlin.math.abs(mid) * SPARKLINE_MIN_SPAN_RATIO
    val effectiveSpan = maxOf(maxVal - minVal, minSpan)
    val scaleLow = if (effectiveSpan > 0f) mid - effectiveSpan / 2f else minVal
    val scaleHigh = if (effectiveSpan > 0f) mid + effectiveSpan / 2f else maxVal
    val fractions = remember(values) { sparklineFractions(values) }

    Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = activePoint.headlineText,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight(650),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                val activeDate = activePoint.date
                if (selectedIndex != null && activeDate != null) {
                    Text(
                        text = activeDate.format(SCRUB_DATE_FORMAT),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1
                    )
                }
            }
            if (selectedIndex == null && values.size >= 2 && trend != null) {
                val plotDelta = trend.delta.toFloat()
                val deltaText = if (isRelativeStrength) {
                    formatTrendDeltaXbw(plotDelta, isFlat)
                } else {
                    formatTrendDeltaKg(plotDelta, isFlat)
                }
                Text(
                    text = deltaText,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight(650),
                    color = if (deltaSignalRole(plotDelta, isFlat, isRelativeStrength = isRelativeStrength) == SignalRole.SUCCESS) {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().height(128.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.widthIn(min = 36.dp).fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = formatAxisScale(scaleHigh, metric, isRelativeStrength),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Text(
                    text = formatAxisScale((scaleLow + scaleHigh) / 2f, metric, isRelativeStrength),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Text(
                    text = formatAxisScale(scaleLow, metric, isRelativeStrength),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            Spacer(Modifier.width(8.dp))
            var chartWidthPx by remember { mutableIntStateOf(0) }
            val a11yIndex = (selectedIndex ?: points.lastIndex).coerceIn(0, points.lastIndex)
            val a11yPoint = points[a11yIndex]
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .onSizeChanged { chartWidthPx = it.width }
                    .semantics {
                        contentDescription = "${metric.label} chart with ${points.size} sessions"
                        stateDescription = buildString {
                            a11yPoint.date?.let { append("${it.format(SCRUB_DATE_FORMAT)}: ") }
                            append(a11yPoint.tooltipText)
                        }
                        if (points.size > 1) {
                            progressBarRangeInfo = ProgressBarRangeInfo(
                                current = a11yIndex.toFloat(),
                                range = 0f..points.lastIndex.toFloat(),
                                steps = (points.size - 2).coerceAtLeast(0)
                            )
                            setProgress { target ->
                                val nextIdx = target.roundToInt().coerceIn(0, points.lastIndex)
                                if (selectedIndex != nextIdx) {
                                    selectedIndex = nextIdx
                                }
                                true
                            }
                        }
                    }
                    .pointerInput(points) {
                        val pad = with(density) { 8.dp.toPx() }
                        detectTapGestures { offset ->
                            val idx = nearestChartPointIndex(offset.x, size.width.toFloat(), pad, points.size)
                            haptic.perform(TouchRole.TICK)
                            selectedIndex = if (selectedIndex == idx) null else idx
                        }
                    }
                    .pointerInput(points) {
                        val pad = with(density) { 8.dp.toPx() }
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                val idx = nearestChartPointIndex(offset.x, size.width.toFloat(), pad, points.size)
                                if (selectedIndex != idx) {
                                    haptic.perform(TouchRole.TICK)
                                    selectedIndex = idx
                                }
                            },
                            onHorizontalDrag = { change, _ ->
                                val idx = nearestChartPointIndex(change.position.x, size.width.toFloat(), pad, points.size)
                                if (selectedIndex != idx) {
                                    haptic.perform(TouchRole.TICK)
                                    selectedIndex = idx
                                }
                            }
                        )
                    }
            ) {
                Spacer(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithCache {
                            val pad = 8.dp.toPx()
                            val usableWidth = (size.width - pad * 2).coerceAtLeast(0f)
                            val usableHeight = (size.height - pad * 2).coerceAtLeast(0f)
                            val gridStrokeWidth = 1.dp.toPx()
                            val gridHeights = listOf(pad, pad + usableHeight / 2f, pad + usableHeight)
                            val stepX = if (fractions.size > 1) usableWidth / (fractions.size - 1) else 0f
                            val chartOffsets = fractions.mapIndexed { index, fraction ->
                                val x = if (fractions.size > 1) pad + index * stepX else size.width / 2f
                                Offset(x, pad + (1f - fraction) * usableHeight)
                            }
                            val dotRadius = 3.dp.toPx()
                            val baselineY = chartOffsets.firstOrNull()?.y ?: pad
                            val fillPath = if (chartOffsets.size >= 2) {
                                Path().apply {
                                    moveTo(chartOffsets.first().x, chartOffsets.first().y)
                                    chartOffsets.drop(1).forEach { lineTo(it.x, it.y) }
                                    lineTo(chartOffsets.last().x, baselineY)
                                    lineTo(chartOffsets.first().x, baselineY)
                                    close()
                                }
                            } else null
                            val linePath = if (chartOffsets.size >= 2) {
                                Path().apply {
                                    moveTo(chartOffsets.first().x, chartOffsets.first().y)
                                    chartOffsets.drop(1).forEach { lineTo(it.x, it.y) }
                                }
                            } else null
                            val stroke = Stroke(
                                width = 2.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                            val bottomY = pad + usableHeight
                            val lossBrush = if (chartOffsets.size >= 2 && bottomY > baselineY) {
                                Brush.verticalGradient(
                                    colors = listOf(neutralColor.copy(alpha = 0f), neutralColor.copy(alpha = 0.28f)),
                                    startY = baselineY,
                                    endY = bottomY
                                )
                            } else null
                            val upperBrush = if (chartOffsets.size >= 2 && baselineY > pad) {
                                Brush.verticalGradient(
                                    colors = listOf(upperColor.copy(alpha = 0.28f), upperColor.copy(alpha = 0f)),
                                    startY = pad,
                                    endY = baselineY
                                )
                            } else null
                            val scrubLineColor = primaryColor.copy(alpha = 0.55f)
                            val scrubHaloColor = primaryColor.copy(alpha = 0.25f)
                            val scrubHaloRadius = 7.dp.toPx()
                            val scrubDotRadius = 4.dp.toPx()
                            val pointDotInactiveColor = neutralColor.copy(alpha = 0.7f)

                            onDrawBehind {
                                gridHeights.forEach { y ->
                                    drawLine(
                                        color = gridColor,
                                        start = Offset(pad, y),
                                        end = Offset(size.width - pad, y),
                                        strokeWidth = gridStrokeWidth
                                    )
                                }
                                if (fillPath != null && linePath != null) {
                                    drawLine(
                                        color = outlineColor,
                                        start = Offset(pad, baselineY),
                                        end = Offset(size.width - pad, baselineY),
                                        strokeWidth = gridStrokeWidth,
                                        pathEffect = dashEffect
                                    )
                                    clipRect(top = baselineY, bottom = size.height) {
                                        if (lossBrush != null) drawPath(path = fillPath, brush = lossBrush)
                                        drawPath(path = linePath, color = neutralColor, style = stroke)
                                    }
                                    clipRect(top = 0f, bottom = baselineY) {
                                        if (upperBrush != null) drawPath(path = fillPath, brush = upperBrush)
                                        drawPath(path = linePath, color = upperColor, style = stroke)
                                    }
                                }
                                chartOffsets.forEachIndexed { idx, point ->
                                    val color = if (idx == chartOffsets.lastIndex) trendColor else pointDotInactiveColor
                                    drawCircle(color = color, radius = dotRadius, center = point)
                                }
                                val scrubIdx = selectedIndex
                                if (scrubIdx != null && scrubIdx in chartOffsets.indices) {
                                    val pt = chartOffsets[scrubIdx]
                                    drawLine(
                                        color = scrubLineColor,
                                        start = Offset(pt.x, pad),
                                        end = Offset(pt.x, size.height - pad),
                                        strokeWidth = gridStrokeWidth
                                    )
                                    drawCircle(color = scrubHaloColor, radius = scrubHaloRadius, center = pt)
                                    drawCircle(color = primaryColor, radius = scrubDotRadius, center = pt)
                                }
                            }
                        }
                )

                val scrubIdx = selectedIndex
                if (scrubIdx != null && scrubIdx in points.indices && chartWidthPx > 0) {
                    val widthPx = chartWidthPx.toFloat()
                    val pt = points[scrubIdx]
                    val fractionX = if (points.size > 1) scrubIdx.toFloat() / (points.size - 1) else 0.5f
                    val tooltipWidthPx = with(density) { 128.dp.toPx() }
                    val offsetX = ((widthPx * fractionX) - tooltipWidthPx / 2f)
                        .coerceIn(0f, (widthPx - tooltipWidthPx).coerceAtLeast(0f))
                        .roundToInt()
                    Surface(
                        shape = PillShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier
                            .offset { IntOffset(offsetX, 0) }
                            .widthIn(max = 160.dp)
                    ) {
                        Text(
                            text = buildString {
                                pt.date?.let { append("${it.format(PROGRESS_DATE_FORMAT)} · ") }
                                append(pt.tooltipText)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        val datedPoints = remember(points) { points.mapNotNull { it.date } }
        if (datedPoints.isNotEmpty()) {
            val useYear = datedPoints.first().year != datedPoints.last().year
            val fmt = if (useYear) AXIS_DATE_YEAR_FORMAT else PROGRESS_DATE_FORMAT
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 48.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = datedPoints.first().format(fmt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                if (datedPoints.size >= 3) {
                    Text(
                        text = datedPoints[datedPoints.size / 2].format(fmt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                if (datedPoints.size >= 2) {
                    Text(
                        text = datedPoints.last().format(fmt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun RepPrOverviewSection(repPrs: List<RepPrEntry>) {
    IronLogSheetSection(title = "Rep PRs") {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            repPrs.forEach { entry ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "${entry.targetReps}RM",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    val maxWeightSize = MaterialTheme.typography.labelLarge.fontSize
                    val minWeightSize = IronLogAutoSizeFloorCaption
                    Text(
                        text = entry.weightKg?.let { "${formatWeight(it)}\u00A0kg" } ?: "—",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight(650),
                        color = if (entry.weightKg != null) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        softWrap = false,
                        autoSize = TextAutoSize.StepBased(minFontSize = minWeightSize, maxFontSize = maxWeightSize)
                    )
                    entry.date?.let { date ->
                        Text(
                            text = date.format(PROGRESS_DATE_FORMAT),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            autoSize = TextAutoSize.StepBased(
                                minFontSize = IronLogAutoSizeFloorCaption,
                                maxFontSize = MaterialTheme.typography.bodySmall.fontSize
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionHistorySection(
    sessions: List<ExerciseSessionHistory>,
    showAll: Boolean,
    onShowAll: () -> Unit,
    onSessionClick: (LocalDate) -> Unit
) {
    val visible = if (showAll) sessions else sessions.take(INITIAL_VISIBLE_SESSIONS)
    IronLogSheetSection(title = "Session history") {
        visible.forEachIndexed { index, session ->
            if (index > 0) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(
                        role = Role.Button,
                        onClickLabel = "Open workout on ${session.date.format(DETAIL_DATE_FORMAT)}",
                        onClick = { onSessionClick(session.date) }
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = session.date.format(DETAIL_DATE_FORMAT),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight(650),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                        val setLabel = if (session.sets.size == 1) "1 set" else "${session.sets.size} sets"
                        Text(
                            text = "$setLabel · ${formatCount(session.totalVolumeKg.roundToInt())}\u00A0kg",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                    val summary = session.sets.joinToString(" · ") { set ->
                        buildString {
                            append("${formatWeight(set.weightKg)}×${set.reps}")
                            set.rpe?.let { append(" @${formatRpe(it)}") }
                        }
                    }
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = Lucide.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        if (!showAll && sessions.size > INITIAL_VISIBLE_SESSIONS) {
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            IronLogTertiaryButton(
                text = "Show all ${sessions.size} sessions",
                onClick = onShowAll,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                height = SecondaryActionHeight,
                shape = PillShape
            )
        }
    }
}

internal fun formatAxisScale(value: Float, metric: ExerciseMetric, isRelative: Boolean): String = when {
    isRelative -> String.format(Locale.US, "%.2f", value)
    metric == ExerciseMetric.VOLUME -> formatCount(value.roundToInt())
    else -> formatE1rm(value)
}

@Composable
private fun SheetLine(text: String, emphasised: Boolean = false) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = if (emphasised) FontWeight(650) else null,
        color = if (emphasised) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
    )
}

/** Rækkens ×BW pr. dato, også når vejninger mangler på nogle dage: en anden divisor ville give et andet delta end rækken (LOGIC-020). */
internal fun relativeSeriesForSheet(
    e1rmSeries: List<Float>,
    rowRelativeSeries: List<Float>?,
    bodyweightKg: Double?
): List<Float>? = when {
    rowRelativeSeries?.isNotEmpty() == true -> rowRelativeSeries
    // Rækken findes, men ingen vejning dækker dens dage: arket må ikke opfinde en relativ serie.
    rowRelativeSeries != null -> null
    bodyweightKg != null && bodyweightKg > 0.0 -> e1rmSeries.map { (it / bodyweightKg).toFloat() }
    else -> null
}

private val DETAIL_DATE_FORMAT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.ENGLISH)

private val SCRUB_DATE_FORMAT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)

private val AXIS_DATE_YEAR_FORMAT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMM ''yy", Locale.ENGLISH)
