package com.example.mymenuapp.ui.screens.analytics

import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.text.input.KeyboardType
import com.example.mymenuapp.ui.components.IronLogTextField
import com.example.mymenuapp.ui.theme.DialogShape
import java.time.temporal.ChronoUnit
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Scale
import com.example.mymenuapp.ui.components.IronLogBottomSheet
import com.example.mymenuapp.ui.components.IronLogSheetFooter
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.ui.components.IronLogSheetSection
import com.example.mymenuapp.ui.components.IronLogTertiaryButton
import com.example.mymenuapp.ui.components.formatComputedKg
import com.example.mymenuapp.ui.components.formatSignedDecimal
import com.example.mymenuapp.ui.theme.PillShape
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

/** Startvægt, når hverken datoen eller historikken har en vejning; stepperne justerer derfra. */
private const val DEFAULT_BODYWEIGHT_KG = 80.0

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogBodyweightSheet(
    date: LocalDate,
    today: LocalDate,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit,
    modifier: Modifier = Modifier,
    existingKg: Double? = null,
    latestKg: Double? = null,
    isResolving: Boolean = false,
    onDateChange: (days: Int) -> Unit = {}
) {
    val haptic = LocalHapticFeedback.current
    // A logged value is shown, not replaced by the neutral start; stepping away resets it.
    var weightKg by rememberSaveable(date, existingKg, latestKg) {
        mutableDoubleStateOf(existingKg ?: latestKg ?: DEFAULT_BODYWEIGHT_KG)
    }
    var textInput by rememberSaveable(date, existingKg, latestKg) {
        mutableStateOf(if (isResolving) "" else formatComputedKg(existingKg ?: latestKg ?: DEFAULT_BODYWEIGHT_KG))
    }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    val replacesExisting = existingKg != null && abs(weightKg - existingKg) > 0.049
    val latestSummary = when {
        existingKg != null -> "Logged ${formatComputedKg(existingKg)} kg on this day"
        latestKg == null && date == today -> "Not logged today"
        latestKg == null -> null
        date == today -> "Not logged today · last ${formatComputedKg(latestKg)} kg"
        else -> "Last ${formatComputedKg(latestKg)} kg"
    }

    IronLogBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        header = {
            IronLogSheetHeader(
                onClose = onDismiss,
                icon = Lucide.Scale,
                subtitle = latestSummary,
                closeContentDescription = "Close bodyweight"
            ) {
                Text(
                    text = "Log bodyweight",
                    modifier = Modifier.semantics { heading() }
                )
            }
        },
        footer = {
            IronLogSheetFooter(
                primaryText = if (replacesExisting) "Overwrite" else "Save",
                onPrimaryClick = {
                    haptic.perform(TouchRole.COMMIT)
                    onSave(weightKg)
                },
                secondaryText = "Cancel",
                onSecondaryClick = onDismiss,
                primaryEnabled = !isResolving
            )
        }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val dateLabel = if (date == today) {
                "Today, " + date.format(DAY_MONTH)
            } else if (date == today.minusDays(1)) {
                "Yesterday, " + date.format(DAY_MONTH)
            } else {
                date.format(WEEKDAY_DAY_MONTH)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        onDateChange(-1)
                        haptic.perform(TouchRole.TICK)
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Previous Day",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Surface(
                    onClick = {
                        haptic.perform(TouchRole.TICK)
                        showDatePicker = true
                    },
                    shape = PillShape,
                    color = Color.Transparent,
                    modifier = Modifier.padding(horizontal = 4.dp)
                ) {
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                // Tomorrow has not happened: a weigh-in cannot belong to it.
                IconButton(
                    onClick = {
                        onDateChange(1)
                        haptic.perform(TouchRole.TICK)
                    },
                    enabled = date.isBefore(today),
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Next Day",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                            alpha = if (date.isBefore(today)) 1f else 0.38f
                        ),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            IronLogSheetSection(title = null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        IronLogTextField(
                            value = textInput,
                            onValueChange = { input ->
                                val sanitized = input.replace(',', '.')
                                if (sanitized.isEmpty() || sanitized.matches(Regex("""\d{0,3}(\.\d{0,2})?"""))) {
                                    textInput = input
                                    sanitized.toDoubleOrNull()?.let { parsed ->
                                        if (parsed in 20.0..300.0) {
                                            weightKg = parsed
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.width(180.dp),
                            textStyle = MaterialTheme.typography.headlineMedium.copy(textAlign = TextAlign.Center),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            trailingIcon = {
                                Text(
                                    text = "kg",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight(650),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(end = 8.dp)
                                )
                            },
                            enabled = !isResolving,
                            singleLine = true
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val steppers = listOf(-1.0, -0.1, 0.1, 1.0)
                        steppers.forEach { step ->
                            val label = formatSignedDecimal(step)
                            val stepMagnitude = formatComputedKg(abs(step))
                            val description = if (step > 0) "Increase bodyweight by $stepMagnitude kg" else "Decrease bodyweight by $stepMagnitude kg"
                            IronLogTertiaryButton(
                                onClick = {
                                    weightKg = ((weightKg + step) * 10.0).roundToLong() / 10.0
                                    if (weightKg < 20.0) weightKg = 20.0
                                    if (weightKg > 300.0) weightKg = 300.0
                                    textInput = formatComputedKg(weightKg)
                                    haptic.perform(TouchRole.TICK)
                                },
                                enabled = !isResolving,
                                modifier = Modifier
                                    .weight(1f)
                                    .semantics { contentDescription = description },
                                height = SecondaryActionHeight,
                                shape = PillShape,
                                border = BorderStroke(0.dp, Color.Transparent),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                ),
                                contentPadding = PaddingValues(horizontal = 4.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    if (replacesExisting && existingKg != null) {
                        Text(
                            text = "Saving replaces the ${formatComputedKg(existingKg)} kg weigh-in already logged.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
    if (showDatePicker) {
        val draft = rememberDatePickerState(initialSelectedDateMillis = dateToPickerMillis(date))
        DatePickerDialog(
            onDismissRequest = {
                haptic.perform(TouchRole.TICK)
                showDatePicker = false
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        haptic.perform(TouchRole.COMMIT)
                        draft.selectedDateMillis?.let { ms ->
                            val picked = pickerMillisToDate(ms)
                            if (!picked.isAfter(today)) {
                                val diff = ChronoUnit.DAYS.between(date, picked).toInt()
                                if (diff != 0) {
                                    onDateChange(diff)
                                }
                            }
                        }
                        showDatePicker = false
                    },
                    modifier = Modifier.heightIn(min = SecondaryActionHeight)
                ) {
                    Text("OK", fontWeight = FontWeight(650))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        haptic.perform(TouchRole.TICK)
                        showDatePicker = false
                    },
                    modifier = Modifier.heightIn(min = SecondaryActionHeight)
                ) {
                    Text("Cancel")
                }
            },
            shape = DialogShape
        ) {
            DatePicker(
                state = draft,
                dateValidator = { utcMillis ->
                    !pickerMillisToDate(utcMillis).isAfter(today)
                }
            )
        }
    }
}

private val DAY_MONTH: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
private val WEEKDAY_DAY_MONTH: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH)
