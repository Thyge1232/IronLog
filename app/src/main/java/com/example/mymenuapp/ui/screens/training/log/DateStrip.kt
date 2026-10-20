package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mymenuapp.data.models.DayLabel
import com.example.mymenuapp.ui.theme.DataFontFamily
import com.example.mymenuapp.ui.theme.IronLogLabelMicro
import com.example.mymenuapp.ui.theme.RestDayMarkerAlpha
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SignalGreenOnTint
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DATE_STRIP_DAY_FORMATTER = DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH)

/** Owner's cap on the day-type label; an ellipsis marks a cut (LX18). */
private const val DayTypeMaxChars = 7

/** Caps the label and appends "…", so a cut is never silent. */
internal fun capDayTypeLabel(label: String, maxChars: Int = DayTypeMaxChars): String =
    if (label.length > maxChars) label.take(maxChars) + "…" else label

/** One cell's footprint, scaled with the type scale so three text lines still fit. */
private val DateStripItemWidth = 72.dp

@Composable
private fun dateStripCellSize(): Pair<Dp, Dp> {
    val scale = LocalDensity.current.fontScale
    return DateStripItemWidth * scale to
            (SecondaryActionHeight * scale).coerceAtLeast(SecondaryActionHeight)
}

@Composable
fun DateStrip(
    today: LocalDate,
    selectedDate: LocalDate,
    dayLabels: Map<LocalDate, DayLabel>,
    onDateSelected: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    /** Tapping the selected day opens the jump-to-date dialog (B11). */
    onSelectedDateTapped: (() -> Unit)? = null,
) {
    val visibleDatesCount = 90
    val dates = remember(today) {
        (-visibleDatesCount / 2..visibleDatesCount / 2)
            .map { today.plusDays(it.toLong()) }
    }
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val initialIndex = remember(dates, selectedDate) {
        dates.indexOfFirst { it == selectedDate }
            .takeIf { it != -1 } ?: (dates.size / 2)
    }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)
    var isFirst by remember { mutableStateOf(true) }
    val (cellWidth, cellHeight) = dateStripCellSize()

    // Vi beholder BoxWithConstraints for at få viewport-bredden synkront og undgå 1-frame "flash"
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {

        val viewportWidthPx = with(density) { maxWidth.toPx() }.toInt()
        val itemWidthPx = with(density) { cellWidth.toPx() }.toInt()
        val paddingPx = with(density) { 16.dp.toPx() }.toInt() // Din contentPadding fra LazyRow

        val centerOffset = (viewportWidthPx - itemWidthPx) / 2
        val targetOffset = (centerOffset - paddingPx).coerceAtLeast(0)

        LaunchedEffect(selectedDate, targetOffset) {
            val index = dates.indexOfFirst { it == selectedDate }
            if (index != -1) {
                if (isFirst) {
                    listState.scrollToItem(index, -targetOffset)
                    isFirst = false
                } else {
                    listState.animateScrollToItem(index, -targetOffset)
                }
            }
        }

        // A clipped cell stays visible but is not tappable; a sliver must not change the day.
        val minTapWidthPx = with(density) { SecondaryActionHeight.toPx() }
        val clippedDays by remember(listState, minTapWidthPx) {
            derivedStateOf {
                val info = listState.layoutInfo
                val viewportEnd = info.viewportSize.width
                info.visibleItemsInfo.asSequence()
                    .filter { item ->
                        val shown = minOf(item.offset + item.size, viewportEnd) -
                                maxOf(item.offset, 0)
                        shown < minTapWidthPx
                    }
                    .mapNotNull { it.key as? Long }
                    .toSet()
            }
        }

        LazyRow(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .height(cellHeight),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            contentPadding = PaddingValues(horizontal = ScreenPadding)
        ) {
            items(dates, key = { it.toEpochDay() }) { date ->
                DateStripItem(
                    date = date,
                    isSelected = date == selectedDate,
                    isToday = date == today,
                    dayLabel = dayLabels[date],
                    width = cellWidth,
                    height = cellHeight,
                    enabled = date.toEpochDay() !in clippedDays,
                    onClick = {
                        haptic.perform(TouchRole.TICK)
                        if (date == selectedDate && onSelectedDateTapped != null) {
                            onSelectedDateTapped()
                        } else {
                            onDateSelected(date)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun DateStripItem(
    date: LocalDate,
    isSelected: Boolean,
    isToday: Boolean,
    dayLabel: DayLabel?,
    width: Dp,
    height: Dp,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val dayName = date.format(DATE_STRIP_DAY_FORMATTER)
    val dayNum = date.dayOfMonth.toString()

    // M3 date-picker grammar: selected is a filled pill, today an outlined one.
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(2.dp),
        color = Color.Transparent,
        modifier = Modifier
            .width(width)
            .height(height)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = dayName.take(3).uppercase(Locale.ENGLISH),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.5.sp
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .padding(vertical = 1.dp)
                    .defaultMinSize(minWidth = 36.dp)
                    .then(
                        when {
                            isSelected -> Modifier.background(
                                MaterialTheme.colorScheme.primary,
                                RoundedCornerShape(50)
                            )
                            isToday -> Modifier.border(
                                1.5.dp,
                                MaterialTheme.colorScheme.primary,
                                RoundedCornerShape(50)
                            )
                            else -> Modifier
                        }
                    )
                    .padding(horizontal = 8.dp)
            ) {
                Text(
                    text = dayNum,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = DataFontFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    color = when {
                        isSelected -> MaterialTheme.colorScheme.onPrimary
                        isToday -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                    fontWeight = if (isSelected || isToday) FontWeight.Black else FontWeight.Bold,
                    lineHeight = 16.sp
                )
            }
            if (dayLabel != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (dayLabel.isCompleted) {
                        Box(
                            Modifier
                                .size(4.dp)
                                .background(SignalGreenOnTint, CircleShape)
                        )
                    }
                    Text(
                        text = capDayTypeLabel(dayLabel.dayType.uppercase(Locale.ENGLISH)),
                        style = IronLogLabelMicro,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                            alpha = if (dayLabel.isCompleted) 1f else RestDayMarkerAlpha
                        ),
                        maxLines = 1,
                        fontWeight = FontWeight.Bold,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else if (isToday) {
                Text(
                    text = "Today",
                    style = IronLogLabelMicro,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    fontWeight = FontWeight.Bold
                )
            } else {
                Text(
                    text = "—",
                    style = IronLogLabelMicro,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                        alpha = RestDayMarkerAlpha
                    ),
                    maxLines = 1
                )
            }
        }
    }
}