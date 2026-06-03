package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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

// 🚀 PERFORMANCE FIX: Cacher formatter på top-niveau for at undgå allocation pr. item
private val DATE_STRIP_DAY_FORMATTER = DateTimeFormatter.ofPattern("EEE", Locale("da", "DK"))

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
        horizontalArrangement = Arrangement.spacedBy(2.dp), // Strammere "tape" look
        contentPadding = PaddingValues(horizontal = 8.dp)
    ) {
        // 🚀 PERFORMANCE FIX: Zero-allocation Long key i stedet for String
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
        shape = RoundedCornerShape(2.dp), // 🏭 INDUSTRIAL UX: Skarpe, let affasede kanter
        color = Color.Transparent,
        modifier = Modifier
            .width(72.dp)
            .height(48.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Selected Indicator: Tung bundlinje
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(MaterialTheme.colorScheme.primary)
                )
            }

            // Today Indicator: Subtil toplinje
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

                if (dayTypeLabel != null && !isSelected) {
                    Text(
                        text = dayTypeLabel.take(4).uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                        color = MaterialTheme.colorScheme.tertiary,
                        maxLines = 1,
                        lineHeight = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}