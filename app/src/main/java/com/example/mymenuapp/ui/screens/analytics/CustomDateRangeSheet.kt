package com.example.mymenuapp.ui.screens.analytics

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Calendar
import com.composables.icons.lucide.CalendarRange
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Pencil
import com.example.mymenuapp.ui.components.IronLogBottomSheet
import com.example.mymenuapp.ui.components.IronLogDatePickerDialog
import com.example.mymenuapp.ui.components.IronLogSheetFooter
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.ui.components.IronLogSheetSection
import com.example.mymenuapp.ui.theme.TextBlue
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CustomDateRangeSheet(
    initialRange: Pair<LocalDate, LocalDate>?,
    isPresetRange: Boolean,
    today: LocalDate,
    onConfirm: (LocalDate, LocalDate) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dateFmt = remember { DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.ENGLISH) }
    val (initFrom, initTo) = remember(initialRange, isPresetRange, today) {
        if (!isPresetRange && initialRange != null) initialRange else (today.minusWeeks(4) to today)
    }
    var fromMillis by rememberSaveable(initFrom) { mutableStateOf(dateToPickerMillis(initFrom)) }
    var toMillis by rememberSaveable(initTo) { mutableStateOf(dateToPickerMillis(initTo)) }
    var showFromPicker by rememberSaveable { mutableStateOf(false) }
    var showToPicker by rememberSaveable { mutableStateOf(false) }

    val fromLocal = pickerMillisToDate(fromMillis)
    val toLocal = pickerMillisToDate(toMillis)
    val fromFuture = fromLocal.isAfter(today)
    val toFuture = toLocal.isAfter(today)
    val orderInvalid = fromLocal.isAfter(toLocal)
    val rangeValid = !orderInvalid && !fromFuture && !toFuture
    val resolvedFrom = minOf(fromLocal, toLocal)
    val resolvedTo = maxOf(fromLocal, toLocal)
    val dayCount = if (rangeValid)
        ChronoUnit.DAYS.between(resolvedFrom, resolvedTo).toInt() + 1 else 0

    IronLogBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        header = {
            IronLogSheetHeader(
                onClose = onDismiss,
                icon = Lucide.CalendarRange,
                closeContentDescription = "Close date range"
            ) {
                Text(
                    text = "Custom date range",
                    modifier = Modifier.weight(1f).semantics { heading() }
                )
            }
        },
        footer = {
            IronLogSheetFooter(
                primaryText = if (rangeValid) "Apply · $dayCount days" else "Apply",
                onPrimaryClick = {
                    if (rangeValid) onConfirm(resolvedFrom, resolvedTo)
                },
                primaryEnabled = rangeValid,
                secondaryText = "Cancel",
                onSecondaryClick = onDismiss
            )
        }
    ) {
        IronLogSheetSection(title = null) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                DateFieldRow("From", fromLocal, dateFmt, onClickLabel = "Select start date") { showFromPicker = true }
                if (fromFuture) Text(
                    "Start date cannot be in the future",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                DateFieldRow("To", toLocal, dateFmt, onClickLabel = "Select end date") { showToPicker = true }
                when {
                    toFuture -> Text(
                        "End date cannot be in the future",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    orderInvalid -> Text(
                        "End date must be on or after start date",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }
    }

    if (showFromPicker) {
        IronLogDatePickerDialog(
            initialDate = fromLocal,
            onConfirm = { picked ->
                fromMillis = commitPickerMillis(dateToPickerMillis(picked), fromMillis)
                showFromPicker = false
            },
            onDismiss = { showFromPicker = false }
        )
    }
    if (showToPicker) {
        IronLogDatePickerDialog(
            initialDate = toLocal,
            onConfirm = { picked ->
                toMillis = commitPickerMillis(dateToPickerMillis(picked), toMillis)
                showToPicker = false
            },
            onDismiss = { showToPicker = false }
        )
    }
}

/** DatePicker melder UTC-midnat; systemzonen ville flytte datoen ±1 dag. */
internal fun dateToPickerMillis(date: LocalDate): Long = date.toEpochDay() * 86_400_000L

internal fun pickerMillisToDate(millis: Long): LocalDate =
    Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()

/** Kun OK flytter det viste valg; Cancel og afvisning beholder den committede dag. */
internal fun commitPickerMillis(draftMillis: Long?, committedMillis: Long): Long =
    draftMillis ?: committedMillis

@Composable
private fun DateFieldRow(
    label: String,
    date: LocalDate,
    formatter: DateTimeFormatter,
    onClickLabel: String? = null,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Surface(
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                role = Role.Button,
                onClickLabel = onClickLabel ?: "Select $label date",
                onClick = {
                    haptic.perform(TouchRole.TICK)
                    onClick()
                }
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Lucide.Calendar,
                null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextBlue,
                    fontWeight = FontWeight(650)
                )
                Text(
                    date.format(formatter),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Icon(
                Lucide.Pencil,
                null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
