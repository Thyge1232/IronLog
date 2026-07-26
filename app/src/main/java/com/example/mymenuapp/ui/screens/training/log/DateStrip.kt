package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mymenuapp.ui.theme.IronLogLabelMicro
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DATE_STRIP_DAY_FORMATTER = DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH)

@Composable
fun DateStrip(
    today: LocalDate,
    selectedDate: LocalDate,
    completedDayTypes: Map<LocalDate, String>,
    onDateSelected: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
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

    // Vi beholder BoxWithConstraints for at få viewport-bredden synkront og undgå 1-frame "flash"
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {

        val viewportWidthPx = with(density) { maxWidth.toPx() }.toInt()
        val itemWidthPx = with(density) { 72.dp.toPx() }.toInt()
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
                .height(SecondaryActionHeight),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            contentPadding = PaddingValues(horizontal = ScreenPadding)
        ) {
            items(dates, key = { it.toEpochDay() }) { date ->
                DateStripItem(
                    date = date,
                    isSelected = date == selectedDate,
                    isToday = date == today,
                    dayTypeLabel = completedDayTypes[date],
                    onClick = { onDateSelected(date) }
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
    onClick: () -> Unit
) {
    val dayName = date.format(DATE_STRIP_DAY_FORMATTER)
    val dayNum = date.dayOfMonth.toString()

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(2.dp),
        color = Color.Transparent,
        modifier = Modifier
            .width(72.dp)
            .height(SecondaryActionHeight)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
            if (isToday && !isSelected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                )
            }

            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = dayName.take(3).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.5.sp
                )
                Text(
                    text = dayNum,
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    color = if (isSelected) MaterialTheme.colorScheme.onSurface
                    else if (isToday) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface,
                    fontWeight = if (isSelected || isToday) FontWeight.Black else FontWeight.Bold,
                    lineHeight = 16.sp
                )
// Efter: samme sted
                if (dayTypeLabel != null) {
                    Text(
                        text = dayTypeLabel.take(5).uppercase(),
                        style = IronLogLabelMicro,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        fontWeight = FontWeight.Bold,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    // REVIEW-03: explicit neutral empty-marker so a blank day reads as
                    // intentional "no session", not a render glitch. NOT a REST/OFF claim —
                    // the app has no calendar-anchored program model to derive that
                    // truthfully (would fabricate semantics, K10). Also locks a stable
                    // 3-line rhythm across the strip (matches filled days in screenshot).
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
}