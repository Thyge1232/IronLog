package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.data.models.DayLabel
import com.example.mymenuapp.ui.components.setStatusCheckPath
import com.example.mymenuapp.ui.theme.ActionShape
import com.example.mymenuapp.ui.theme.CelebrationSpring
import com.example.mymenuapp.ui.theme.SelectedOutline
import com.example.mymenuapp.ui.theme.motionEnabled
import com.example.mymenuapp.ui.theme.navigationBlue
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.ironLogScaleIndependentFloor
import com.example.mymenuapp.ui.theme.perform
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

private val DATE_STRIP_DAY_FORMATTER = DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH)

// 8dp gutter: syv celler i (360−16)/7 = 49,1dp holder DESIGN.md's 48dp-krav (R4:A11Y-004).
private val DateStripGutter = 8.dp
private const val STRIP_TOTAL_DAYS = 7000
private const val STRIP_CENTER_INDEX = STRIP_TOTAL_DAYS / 2

/** UX-002: 16 (label) + 2 + 40 (number) + 2 + 14 (marker) = 74 dp; striben ejer ingen bundgutter. */
private val DateStripCellHeight = 74.dp
private val DateStripCellGap = 2.dp

internal const val DateStripTag = "date-strip"

@Composable
fun DateStrip(
    today: LocalDate,
    selectedDate: LocalDate,
    dayLabels: Map<LocalDate, DayLabel>,
    onDateSelected: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    onSelectedDateTapped: (() -> Unit)? = null,
    /** Forløbne dage med loggede sæt men uden afsluttet pas; tegnes som "partial" i stedet for X. */
    partialDates: Set<LocalDate> = emptySet(),
) {
    val anchorMonday = remember(today) { today.with(DayOfWeek.MONDAY) }
    val selectedMondayIndex = remember(anchorMonday, selectedDate) {
        val selectedMonday = selectedDate.with(DayOfWeek.MONDAY)
        (STRIP_CENTER_INDEX + ChronoUnit.DAYS.between(anchorMonday, selectedMonday).toInt())
            .coerceIn(0, STRIP_TOTAL_DAYS - 7)
    }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = selectedMondayIndex)
    LaunchedEffect(selectedMondayIndex) {
        if (listState.firstVisibleItemIndex != selectedMondayIndex ||
            listState.firstVisibleItemScrollOffset != 0
        ) {
            listState.animateScrollToItem(selectedMondayIndex)
        }
    }
    val haptic = LocalHapticFeedback.current
    val scheme = MaterialTheme.colorScheme
    val motion = motionEnabled()
    val loadedRange = remember(dayLabels) {
        val min = dayLabels.keys.minOrNull()
        val max = dayLabels.keys.maxOrNull()
        if (min != null && max != null) min..max else null
    }

    val density = LocalDensity.current
    val containerSize = LocalWindowInfo.current.containerSize
    val config = LocalConfiguration.current
    val availableWidth = with(density) { containerSize.width.toDp() }
        .takeIf { it > 0.dp } ?: config.screenWidthDp.dp
    val cellWidth = (availableWidth - DateStripGutter * 2).coerceAtLeast(0.dp) / 7

    LazyRow(
        state = listState,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = DateStripGutter, end = DateStripGutter)
            .testTag(DateStripTag)
    ) {
        items(
            count = STRIP_TOTAL_DAYS,
            key = { index -> index }
        ) { index ->
            val date = anchorMonday.plusDays((index - STRIP_CENTER_INDEX).toLong())
            val isSelected = date == selectedDate
            val isToday = date == today
            val dayLabel = dayLabels[date]
            val isLabelLoaded = dayLabel != null || (loadedRange != null && date in loadedRange)
            DayCell(
                date = date,
                isSelected = isSelected,
                isToday = isToday,
                dayLabel = dayLabel,
                isLabelLoaded = isLabelLoaded,
                isPartialDate = date in partialDates,
                today = today,
                cellWidth = cellWidth,
                motion = motion,
                scheme = scheme,
                haptic = haptic,
                onSelectedDateTapped = onSelectedDateTapped,
                onDateSelected = onDateSelected
            )
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    isSelected: Boolean,
    isToday: Boolean,
    dayLabel: DayLabel?,
    isLabelLoaded: Boolean,
    isPartialDate: Boolean,
    today: LocalDate,
    cellWidth: Dp,
    motion: Boolean,
    scheme: ColorScheme,
    haptic: HapticFeedback,
    onSelectedDateTapped: (() -> Unit)?,
    onDateSelected: (LocalDate) -> Unit
) {
    var firstSeenCompleted by remember(date) {
        mutableStateOf<Boolean?>(if (isLabelLoaded) dayLabel?.isCompleted == true else null)
    }
    SideEffect {
        if (isLabelLoaded && firstSeenCompleted == null) {
            firstSeenCompleted = dayLabel?.isCompleted == true
        }
    }
    val isCompleted = dayLabel?.isCompleted == true
    val isPartial = date.isBefore(today) && dayLabel != null && !isCompleted &&
        (dayLabel.hasLoggedSets || isPartialDate)
    val isMissed = date.isBefore(today) && dayLabel != null && !isCompleted && !isPartial
    val dayStates = buildList {
        if (isSelected) add("selected")
        if (isCompleted) add("workout completed")
        if (isPartial) add("partial")
        if (isMissed) add("missed")
    }
    val weekday = remember(date) { date.format(DATE_STRIP_DAY_FORMATTER) }
    val contentLabel = if (isToday) "$weekday ${date.dayOfMonth}, today"
    else "$weekday ${date.dayOfMonth}"

    Surface(
        onClick = {
            haptic.perform(TouchRole.TICK)
            if (isSelected && onSelectedDateTapped != null) {
                onSelectedDateTapped()
            } else {
                onDateSelected(date)
            }
        },
        shape = ActionShape,
        color = Color.Transparent,
        modifier = Modifier
            .width(cellWidth)
            .semantics {
                contentDescription = contentLabel
                if (dayStates.isNotEmpty()) stateDescription = dayStates.joinToString(", ")
                selected = isSelected
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = DateStripCellHeight),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DateStripCellGap, Alignment.Top)
        ) {
            val labelText = if (isToday) "Today" else weekday
            val labelMax = MaterialTheme.typography.labelMedium.fontSize
            Text(
                text = labelText,
                style = MaterialTheme.typography.labelMedium,
                color = if (isToday) navigationBlue else scheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.height(
                    with(LocalDensity.current) { MaterialTheme.typography.labelMedium.lineHeight.toDp() }
                ),
                autoSize = TextAutoSize.StepBased(
                    minFontSize = ironLogScaleIndependentFloor(10f, labelMax),
                    maxFontSize = labelMax
                )
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .defaultMinSize(minWidth = 40.dp, minHeight = 40.dp)
                    .background(
                        if (isSelected) scheme.secondaryContainer else Color.Transparent,
                        CircleShape
                    )
                    .then(
                        if (isSelected) Modifier.border(1.dp, SelectedOutline, CircleShape)
                        else Modifier
                    )
            ) {
                val dayMax = MaterialTheme.typography.titleMedium.fontSize
                Text(
                    text = date.dayOfMonth.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight(650),
                    color = if (isSelected) scheme.onSecondaryContainer else scheme.onSurface,
                    maxLines = 1,
                    softWrap = false,
                    autoSize = TextAutoSize.StepBased(
                        minFontSize = ironLogScaleIndependentFloor(11f, dayMax),
                        maxFontSize = dayMax
                    )
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.height(14.dp)
            ) {
                when {
                    dayLabel == null -> Unit
                    isCompleted -> CompletedDayMarker(
                        animate = shouldMorphCompletion(
                            firstSeenCompleted = firstSeenCompleted ?: true,
                            nowCompleted = true,
                            motionEnabled = motion
                        )
                    )
                    isPartial -> Canvas(Modifier.size(PartialMarkerSize)) {
                        val ringStroke = PartialMarkerRingStroke.toPx()
                        drawCircle(
                            color = scheme.outline,
                            radius = (size.minDimension - ringStroke) / 2f,
                            style = Stroke(width = ringStroke)
                        )
                        drawCircle(
                            color = scheme.outline,
                            radius = PartialMarkerDotSize.toPx() / 2f
                        )
                    }
                    isMissed -> Canvas(Modifier.size(width = MissedMarkerWidth, height = MissedMarkerHeight)) {
                        drawRoundRect(
                            color = scheme.outline,
                            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                        )
                    }
                    else -> Box(
                        modifier = Modifier
                            .size(UpcomingMarkerSize)
                            .border(UpcomingMarkerStroke, scheme.outline, CircleShape)
                    )
                }
            }
        }
    }
}

/** Morph kører kun når dagen blev færdig mens striben var synlig (ikke ved første visning). */
internal fun shouldMorphCompletion(
    firstSeenCompleted: Boolean,
    nowCompleted: Boolean,
    motionEnabled: Boolean
): Boolean = motionEnabled && nowCompleted && !firstSeenCompleted

private const val CompletedMarkerMinScale = 0.55f

private val CompletedMarkerSize = 14.dp
private val CompletedMarkerCheckStroke = 1.5.dp
private val PartialMarkerSize = 10.dp
private val PartialMarkerRingStroke = 1.5.dp
private val PartialMarkerDotSize = 6.dp
private val MissedMarkerWidth = 8.dp
private val MissedMarkerHeight = 2.dp
private val UpcomingMarkerSize = 8.dp
private val UpcomingMarkerStroke = 2.dp

/** Færdig dag = et gråt flueben uden cirkel (#135); PR-mærkets bølge er reserveret til PR (#130). */
@Composable
private fun CompletedDayMarker(animate: Boolean) {
    val progress = remember { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(animate) {
        if (animate) progress.animateTo(1f, CelebrationSpring) else progress.snapTo(1f)
    }
    val scheme = MaterialTheme.colorScheme
    Canvas(
        Modifier
            .size(CompletedMarkerSize)
            .graphicsLayer {
                // CelebrationSpring overskyder 1; skalering og alpha må kun se 0..1.
                val p = progress.value.coerceIn(0f, 1f)
                val scale = CompletedMarkerMinScale + (1f - CompletedMarkerMinScale) * p
                scaleX = scale
                scaleY = scale
                alpha = p
            }
    ) {
        drawPath(
            setStatusCheckPath(size.minDimension),
            scheme.onSurfaceVariant,
            style = Stroke(
                width = CompletedMarkerCheckStroke.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}
