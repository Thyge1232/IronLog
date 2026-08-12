package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mymenuapp.ui.theme.IronLogLabelMicro
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DATE_STRIP_DAY_FORMATTER = DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH)

/**
 * LX17: one cell's footprint, sized once and read by both the item and the centring maths.
 *
 * The width used to be a bare `72.dp` written twice — in [DateStripItem]'s modifier and in
 * [DateStrip]'s `itemWidthPx`, which is what centres the selected day. Two spellings of one
 * number, and only one of them was ever going to get changed.
 *
 * Both now scale with the type scale, because the cell stacks THREE lines of text inside a
 * fixed 48dp and the third one is the day-type label. At font_scale 1.30 that label was cut
 * horizontally through its letters — measured: the band stayed 48.7dp with 958 dark pixels
 * inside 10px of its bottom edge. A truncated string reads as deliberate; half a row of
 * glyphs reads as a broken renderer.
 *
 * coerceAtLeast keeps the 48dp touch target when the user scales type DOWN.
 */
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
    completedDayTypes: Map<LocalDate, String>,
    onDateSelected: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    /**
     * Tapping the day you are already on.
     *
     * That tap did nothing at all before — it re-selected the selected date and animated the pager
     * to the page it was on. The strip spans ±45 days and the log has no other way to reach beyond
     * that, so the gesture with nothing behind it is given the jump-to-date dialog, which was
     * built, complete, and unreachable (B11).
     */
    onSelectedDateTapped: (() -> Unit)? = null,
) {
    val visibleDatesCount = 90
    val dates = remember(today) {
        (-visibleDatesCount / 2..visibleDatesCount / 2)
            .map { today.plusDays(it.toLong()) }
    }
    val density = LocalDensity.current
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
                    dayTypeLabel = completedDayTypes[date],
                    width = cellWidth,
                    height = cellHeight,
                    onClick = {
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
    dayTypeLabel: String?,
    width: Dp,
    height: Dp,
    onClick: () -> Unit
) {
    val dayName = date.format(DATE_STRIP_DAY_FORMATTER)
    val dayNum = date.dayOfMonth.toString()

    // LX11: "selected" and "today" used to differ only by which EDGE a 3dp bar sat on, and
    // blue meant three things in one 72dp column — the day name on selected, the number on
    // today, and the bottom label on EVERY day that had one. The selected day, the one whose
    // content fills the screen, carried the same black number as any other day.
    //
    // Now M3's own date-picker grammar: selected = a FILLED pill behind the number, today =
    // an OUTLINED one. Area against stroke survives a squint where edge-position never did.
    // The bars are gone, and the day-type labels drop primary so blue only ever means
    // selected-or-today; TODAY keeps it because it IS a today marker, in the text channel.
    Surface(
        onClick = onClick,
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
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    color = when {
                        isSelected -> MaterialTheme.colorScheme.onPrimary
                        isToday -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                    fontWeight = if (isSelected || isToday) FontWeight.Black else FontWeight.Bold,
                    lineHeight = 16.sp
                )
            }
            if (dayTypeLabel != null) {
                Text(
                    text = dayTypeLabel.take(5).uppercase(Locale.ENGLISH),
                    style = IronLogLabelMicro,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    fontWeight = FontWeight.Bold,
                    overflow = TextOverflow.Ellipsis
                )
            } else if (isToday) {
                Text(
                    text = "TODAY",
                    style = IronLogLabelMicro,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    fontWeight = FontWeight.Bold
                )
            } else {
                Text(
                    text = "—",
                    style = IronLogLabelMicro,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                    maxLines = 1
                )
            }
        }
    }
}