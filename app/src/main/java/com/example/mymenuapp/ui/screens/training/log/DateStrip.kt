package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.data.models.DayLabel
import com.example.mymenuapp.ui.theme.DataFontFamily
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SignalGreenOnTint
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DATE_STRIP_DAY_FORMATTER = DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH)

private const val DayTypeMaxChars = 7

internal fun capDayTypeLabel(label: String, maxChars: Int = DayTypeMaxChars): String =
    if (label.length > maxChars) label.take(maxChars) + "…" else label

@Composable
fun DateStrip(
    today: LocalDate,
    selectedDate: LocalDate,
    dayLabels: Map<LocalDate, DayLabel>,
    onDateSelected: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    onSelectedDateTapped: (() -> Unit)? = null,
) {
    val weekStart = selectedDate.with(DayOfWeek.MONDAY)
    val weekDates = (0..6).map { weekStart.plusDays(it.toLong()) }
    val haptic = LocalHapticFeedback.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = ScreenPadding, end = ScreenPadding, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        weekDates.forEach { date ->
            val isSelected = date == selectedDate
            val isToday = date == today
            val (bgColor, textColor, dotColor) = resolveColors(isSelected, dayLabels[date])

            Surface(
                onClick = {
                    haptic.perform(TouchRole.TICK)
                    if (date == selectedDate && onSelectedDateTapped != null) {
                        onSelectedDateTapped()
                    } else {
                        onDateSelected(date)
                    }
                },
                shape = RoundedCornerShape(12.dp),
                color = bgColor,
                border = if (isToday && !isSelected) {
                    BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                } else null,
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
                ) {
                    Text(
                        text = date.format(DATE_STRIP_DAY_FORMATTER),
                        style = MaterialTheme.typography.labelSmall,
                        color = textColor
                    )
                    Text(
                        text = date.dayOfMonth.toString(),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = DataFontFamily,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .background(dotColor, CircleShape)
                    )
                }
            }
        }
    }
}

@Composable
private fun resolveColors(
    isSelected: Boolean,
    dayLabel: DayLabel?
): Triple<Color, Color, Color> {
    val scheme = MaterialTheme.colorScheme
    val dot = when {
        dayLabel == null -> Color.Transparent
        isSelected -> scheme.onPrimary
        dayLabel.isCompleted -> SignalGreenOnTint
        else -> scheme.onSurfaceVariant
    }
    return when {
        isSelected -> Triple(scheme.primary, scheme.onPrimary, dot)
        dayLabel == null -> Triple(Color.Transparent, scheme.onSurfaceVariant, dot)
        else -> Triple(Color.Transparent, scheme.onSurface, dot)
    }
}
