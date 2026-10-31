package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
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
import com.example.mymenuapp.ui.theme.ironLogScaleIndependentFloor
import com.example.mymenuapp.ui.theme.perform
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DATE_STRIP_DAY_FORMATTER = DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH)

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
    /** Forløbne dage med loggede sæt men uden afsluttet pas; tegnes som "partial" i stedet for X. */
    partialDates: Set<LocalDate> = emptySet(),
) {
    var displayedWeekOffset by rememberSaveable(selectedDate) { mutableIntStateOf(0) }
    val displayedAnchorDate = remember(selectedDate, displayedWeekOffset) {
        selectedDate.plusWeeks(displayedWeekOffset.toLong())
    }
    val weekStart = displayedAnchorDate.with(DayOfWeek.MONDAY)
    val weekDates = (0..6).map { weekStart.plusDays(it.toLong()) }
    val haptic = LocalHapticFeedback.current
    val scheme = MaterialTheme.colorScheme
    var totalDragX by remember { mutableFloatStateOf(0f) }
    val swipeThreshold = with(LocalDensity.current) { 40.dp.toPx() }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = DateStripGutter, end = DateStripGutter, bottom = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { totalDragX = 0f },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            totalDragX += dragAmount
                        },
                        onDragEnd = {
                            if (totalDragX < -swipeThreshold) {
                                haptic.perform(TouchRole.TICK)
                                displayedWeekOffset += 1
                            } else if (totalDragX > swipeThreshold) {
                                haptic.perform(TouchRole.TICK)
                                displayedWeekOffset -= 1
                            }
                            totalDragX = 0f
                        },
                        onDragCancel = { totalDragX = 0f }
                    )
                }
        ) {
            weekDates.forEach { date ->
                val isSelected = date == selectedDate
                val isToday = date == today
                val dayLabel = dayLabels[date]
                val isPartial = date.isBefore(today) && dayLabel != null && !dayLabel.isCompleted &&
                    (dayLabel.hasLoggedSets || date in partialDates)
                val isMissed = date.isBefore(today) && dayLabel != null && !dayLabel.isCompleted &&
                    !isPartial
                val dayStates = buildList {
                    if (isSelected) add("selected")
                    if (dayLabel?.isCompleted == true) add("workout completed")
                    if (isPartial) add("partial")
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
                        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.Top)
                    ) {
                        // Valgt = flade + 1dp SelectedOutline; ✓ kun for gennemførte pas (#64, #76).
                        // labelMedium er 650 i temaet (DESIGN.md:233), så "Today" bæres af farven
                        // alene. Gulv 10 dp uanset skala, så "Today" krymper i stedet for at klippe.
                        val labelMax = MaterialTheme.typography.labelMedium.fontSize
                        Text(
                            text = if (isToday) "Today" else date.format(DATE_STRIP_DAY_FORMATTER),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isToday) scheme.primary else scheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            // Fast linjehøjde i alle kolonner: et krympet "Today" må ikke flytte datotallet.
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
                                dayLabel.isCompleted -> Icon(
                                    imageVector = Lucide.Check,
                                    contentDescription = null,
                                    tint = scheme.tertiary,
                                    modifier = Modifier.size(14.dp)
                                )
                                isPartial -> Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(10.dp)
                                        .border(2.dp, scheme.tertiary, CircleShape)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(4.dp)
                                            .background(scheme.tertiary, CircleShape)
                                    )
                                }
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
    }
}
