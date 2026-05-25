package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun DateStrip(
    today: LocalDate,
    selectedDate: LocalDate,
    completedDayTypes: Map<LocalDate, String>, // 🆕
    onDateSelected: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val visibleDatesCount = 90

    val dates = remember(today) {
        (-visibleDatesCount/2..visibleDatesCount/2)
            .map { today.plusDays(it.toLong()) }
            .distinct()
    }



    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(selectedDate) {
        val index = dates.indexOfFirst { it == selectedDate }
        if (index != -1) {
            coroutineScope.launch {
                listState.animateScrollToItem(index)
            }
        }
    }

    LazyRow(
        state = listState,
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        contentPadding = PaddingValues(horizontal = 7.dp)
    ) {
        items(dates, key = { it.toString() }) { date ->
            DateStripItem(
                date = date,
                isSelected = date == selectedDate,
                isToday = date == today,
                dayTypeLabel = completedDayTypes[date], // 🆕
                onClick = { onDateSelected(date) }
            )
        }
    }
}

@Composable
private fun DateStripItem(
    date: LocalDate,
    isSelected: Boolean,
    isToday: Boolean,
    dayTypeLabel: String?, // 🆕
    onClick: () -> Unit
) {
    val dayName = date.format(DateTimeFormatter.ofPattern("EEE", Locale("da", "DK")))
    val dayNum = date.dayOfMonth.toString()

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        modifier = Modifier
            .width(72.dp)
            .height(48.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = dayName.take(3),
                style = MaterialTheme.typography.labelSmall,
                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
            )
            Text(
                text = dayNum,
                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                else if (isToday) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurface,
                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal
            )

            // 🆕 DayType Label (Push/Pull/Legs)
            if (dayTypeLabel != null && !isSelected) {
                Text(
                    text = dayTypeLabel.take(4).uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                    color = MaterialTheme.colorScheme.tertiary,
                    maxLines = 1,
                    lineHeight = 10.sp
                )
            } else if (isToday && !isSelected) {
                Box(
                    Modifier
                        .size(4.dp)
                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp))
                )
            }
        }
    }
}
