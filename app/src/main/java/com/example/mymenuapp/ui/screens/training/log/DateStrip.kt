package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.X
import com.example.mymenuapp.data.models.DayLabel
import com.example.mymenuapp.ui.theme.SelectedOutline
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DATE_STRIP_DAY_FORMATTER = DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH)
private val DATE_STRIP_MONTH_FORMATTER = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)

// 8dp gutter: syv celler i (360−16)/7 = 49,1dp holder DESIGN.md's 48dp-krav (R4:A11Y-004).
private val DateStripGutter = 8.dp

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
    val scheme = MaterialTheme.colorScheme

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = DateStripGutter, end = DateStripGutter, bottom = 8.dp)
    ) {
        // Måned over ugen: en fjern dato kunne ellers ikke aflæses af skærmen (R4:UX-006).
        Text(
            text = remember(selectedDate) { selectedDate.format(DATE_STRIP_MONTH_FORMATTER) },
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight(650),
            color = scheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
        )
        Row(modifier = Modifier.fillMaxWidth()) {
            weekDates.forEach { date ->
                val isSelected = date == selectedDate
                val isToday = date == today
                val dayLabel = dayLabels[date]
                val isMissed = date.isBefore(today) && dayLabel != null && !dayLabel.isCompleted
                val dayStates = buildList {
                    if (isSelected) add("selected")
                    if (dayLabel?.isCompleted == true) add("workout completed")
                    if (isMissed) add("missed")
                }
                val weekday = date.format(DATE_STRIP_DAY_FORMATTER)
                val contentLabel = if (isToday) "$weekday ${date.dayOfMonth}, today"
                                   else "$weekday ${date.dayOfMonth}"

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
                    color = Color.Transparent,
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(min = 48.dp)
                        .semantics {
                            contentDescription = contentLabel
                            if (dayStates.isNotEmpty()) stateDescription = dayStates.joinToString(", ")
                            selected = isSelected
                        }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 74.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
                    ) {
                        // Valgt = flade + 1dp SelectedOutline; ✓ kun for gennemførte pas (#64, #76).
                        Text(
                            text = if (isToday) "Today" else date.format(DATE_STRIP_DAY_FORMATTER),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isToday) FontWeight.Bold else null,
                            color = if (isToday) scheme.primary else scheme.onSurfaceVariant
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .background(
                                    if (isSelected) scheme.secondaryContainer else Color.Transparent,
                                    CircleShape
                                )
                                .then(
                                    if (isSelected) Modifier.border(1.dp, SelectedOutline, CircleShape)
                                    else Modifier
                                )
                        ) {
                            Text(
                                text = date.dayOfMonth.toString(),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight(650),
                                color = if (isSelected) scheme.onSecondaryContainer else scheme.onSurface
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.height(14.dp)
                        ) {
                            when {
                                dayLabel == null -> Unit
                                dayLabel.isCompleted -> Icon(
                                    imageVector = Lucide.Check,
                                    contentDescription = null,
                                    tint = scheme.tertiary,
                                    modifier = Modifier.size(14.dp)
                                )
                                isMissed -> Icon(
                                    imageVector = Lucide.X,
                                    contentDescription = null,
                                    tint = scheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                                else -> Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .border(2.dp, scheme.outline, CircleShape)
                                )
                            }
                        }
                    }
                }
            }
        }

        // B9-14/B1-P2-2: én legende under ugen; dagens tilstand annonceres fortsat via stateDescription.
        Row(
            modifier = Modifier.padding(top = 4.dp, start = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DateStripLegendItem(label = "Done") {
                Icon(
                    imageVector = Lucide.Check,
                    contentDescription = null,
                    tint = scheme.tertiary,
                    modifier = Modifier.size(12.dp)
                )
            }
            DateStripLegendItem(label = "Missed") {
                Icon(
                    imageVector = Lucide.X,
                    contentDescription = null,
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier.size(12.dp)
                )
            }
            DateStripLegendItem(label = "Planned") {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .border(1.5.dp, scheme.outline, CircleShape)
                )
            }
        }
    }
}

@Composable
private fun DateStripLegendItem(label: String, symbol: @Composable () -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(12.dp), contentAlignment = Alignment.Center) { symbol() }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
