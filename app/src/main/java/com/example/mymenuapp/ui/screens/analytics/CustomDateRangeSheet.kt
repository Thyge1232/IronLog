package com.example.mymenuapp.ui.screens.analytics

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.CalendarRange
import com.composables.icons.lucide.Lucide
import com.example.mymenuapp.ui.components.IronLogBottomSheet
import com.example.mymenuapp.ui.components.IronLogSheetFooter
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.ui.components.IronLogSheetSection
import com.example.mymenuapp.ui.theme.DataFontFamily
import com.example.mymenuapp.ui.theme.DialogShape
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.TextBlue
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CustomDateRangeSheet(
    initialRange: Pair<LocalDate, LocalDate>?,
    isPresetRange: Boolean,
    onConfirm: (LocalDate, LocalDate) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val today = remember { LocalDate.now() }
    val zone = remember { ZoneId.systemDefault() }
    val dateFmt = remember { DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.ENGLISH) }
    val (initFrom, initTo) = remember(initialRange, isPresetRange, today) {
        if (!isPresetRange && initialRange != null) initialRange else (today.minusWeeks(4) to today)
    }
    val initFromMs =
        remember(initFrom, zone) { initFrom.atStartOfDay(zone).toInstant().toEpochMilli() }
    val initToMs = remember(initTo, zone) { initTo.atStartOfDay(zone).toInstant().toEpochMilli() }
    val fromState = rememberDatePickerState(initialSelectedDateMillis = initFromMs)
    val toState = rememberDatePickerState(initialSelectedDateMillis = initToMs)
    var showFromPicker by rememberSaveable { mutableStateOf(false) }
    var showToPicker by rememberSaveable { mutableStateOf(false) }

    val fromLocal = remember(fromState.selectedDateMillis, zone) {
        fromState.selectedDateMillis?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }
    }
    val toLocal = remember(toState.selectedDateMillis, zone) {
        toState.selectedDateMillis?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }
    }
    val fromFuture = fromLocal != null && fromLocal.isAfter(today)
    val toFuture = toLocal != null && toLocal.isAfter(today)
    val orderInvalid = fromLocal != null && toLocal != null && !fromLocal.isBefore(toLocal)
    val rangeValid =
        fromLocal != null && toLocal != null && fromLocal.isBefore(toLocal) && !fromFuture && !toFuture
    val dayCount = if (fromLocal != null && toLocal != null && fromLocal.isBefore(toLocal))
        ChronoUnit.DAYS.between(fromLocal, toLocal).toInt() + 1 else 0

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
                    if (rangeValid && fromLocal != null && toLocal != null) {
                        onConfirm(fromLocal, toLocal)
                    }
                },
                primaryEnabled = rangeValid,
                secondaryText = "Cancel",
                onSecondaryClick = onDismiss
            )
        }
    ) {
        Spacer(Modifier.height(12.dp))
        IronLogSheetSection(title = null) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                DateFieldRow("From", fromLocal, dateFmt) { showFromPicker = true }
                if (fromFuture) Text(
                    "Start date cannot be in the future",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                DateFieldRow("To", toLocal, dateFmt) { showToPicker = true }
                when {
                    toFuture -> Text(
                        "End date cannot be in the future",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    orderInvalid -> Text(
                        "End date must be after start date",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }
    }

    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val haptic = LocalHapticFeedback.current
    val englishConfiguration = remember(configuration) {
        Configuration(configuration).apply { setLocale(Locale.ENGLISH) }
    }
    val englishContext = remember(context, englishConfiguration) {
        context.createConfigurationContext(englishConfiguration)
    }

    if (showFromPicker) {
        CompositionLocalProvider(
            LocalConfiguration provides englishConfiguration,
            LocalContext provides englishContext
        ) {
            DatePickerDialog(
                onDismissRequest = {
                    haptic.perform(TouchRole.TICK)
                    showFromPicker = false
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            haptic.perform(TouchRole.COMMIT)
                            showFromPicker = false
                        },
                        modifier = Modifier.heightIn(min = SecondaryActionHeight)
                    ) {
                        Text("OK", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            haptic.perform(TouchRole.TICK)
                            showFromPicker = false
                        },
                        modifier = Modifier.heightIn(min = SecondaryActionHeight)
                    ) {
                        Text("Cancel")
                    }
                },
                shape = DialogShape
            ) {
                CompositionLocalProvider(
                    LocalConfiguration provides englishConfiguration,
                    LocalContext provides englishContext
                ) {
                    DatePicker(state = fromState)
                }
            }
        }
    }
    if (showToPicker) {
        CompositionLocalProvider(
            LocalConfiguration provides englishConfiguration,
            LocalContext provides englishContext
        ) {
            DatePickerDialog(
                onDismissRequest = {
                    haptic.perform(TouchRole.TICK)
                    showToPicker = false
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            haptic.perform(TouchRole.COMMIT)
                            showToPicker = false
                        },
                        modifier = Modifier.heightIn(min = SecondaryActionHeight)
                    ) {
                        Text("OK", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            haptic.perform(TouchRole.TICK)
                            showToPicker = false
                        },
                        modifier = Modifier.heightIn(min = SecondaryActionHeight)
                    ) {
                        Text("Cancel")
                    }
                },
                shape = DialogShape
            ) {
                CompositionLocalProvider(
                    LocalConfiguration provides englishConfiguration,
                    LocalContext provides englishContext
                ) {
                    DatePicker(state = toState)
                }
            }
        }
    }
}

@Composable
private fun DateFieldRow(
    label: String,
    date: LocalDate?,
    formatter: DateTimeFormatter,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Surface(
        onClick = {
            haptic.perform(TouchRole.TICK)
            onClick()
        },
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.CalendarMonth,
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
                    fontWeight = FontWeight.Bold
                )
                Text(
                    date?.format(formatter) ?: "Select date",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = DataFontFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    color = if (date != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                Icons.Default.Edit,
                null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
