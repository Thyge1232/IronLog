package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mymenuapp.data.models.DayLabel
import com.example.mymenuapp.ui.theme.DataFontFamily
import com.example.mymenuapp.ui.theme.IronLogLabelMicro
import com.example.mymenuapp.ui.theme.RestDayMarkerAlpha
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

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ScreenPadding),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            weekDates.forEach { date ->
                val isSelected = date == selectedDate
                val isToday = date == today
                val dayLabel = dayLabels[date]
                val (bgColor, textColor, dotColor) = resolveColors(isSelected, isToday, dayLabel)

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
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .weight(1f)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = date.format(DATE_STRIP_DAY_FORMATTER).uppercase(Locale.ENGLISH),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.sp,
                                lineHeight = 14.sp
                            ),
                            color = textColor.copy(alpha = 0.8f)
                        )
                        Text(
                            text = date.dayOfMonth.toString(),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = DataFontFamily,
                                fontFeatureSettings = "tnum",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                lineHeight = 20.sp
                            ),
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
}

@Composable
private fun resolveColors(
    isSelected: Boolean,
    isToday: Boolean,
    dayLabel: DayLabel?
): Triple<Color, Color, Color> {
    val scheme = MaterialTheme.colorScheme
    return when {
        isSelected -> Triple(
            scheme.primary,
            scheme.onPrimary,
            if (dayLabel?.isCompleted == true) scheme.primary.copy(alpha = 0f) else scheme.onPrimary
        )
        isToday -> Triple(
            Color.Transparent,
            scheme.onSurface,
            when {
                dayLabel?.isCompleted == true -> SignalGreenOnTint
                dayLabel?.dayType?.lowercase(Locale.ENGLISH)?.contains("rest") == true -> Color.Transparent
                dayLabel != null -> scheme.onSurfaceVariant.copy(alpha = RestDayMarkerAlpha)
                else -> Color.Transparent
            }
        )
        dayLabel?.isCompleted == true -> Triple(
            Color.Transparent,
            scheme.onSurface,
            SignalGreenOnTint
        )
        dayLabel?.dayType?.lowercase(Locale.ENGLISH)?.contains("rest") == true -> Triple(
            Color.Transparent,
            scheme.onSurfaceVariant.copy(alpha = RestDayMarkerAlpha),
            Color.Transparent
        )
        dayLabel != null -> Triple(
            Color.Transparent,
            scheme.onSurface,
            scheme.onSurfaceVariant.copy(alpha = RestDayMarkerAlpha)
        )
        else -> Triple(
            Color.Transparent,
            scheme.onSurfaceVariant.copy(alpha = RestDayMarkerAlpha),
            Color.Transparent
        )
    }
}