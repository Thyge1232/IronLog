package com.example.mymenuapp.ui.screens.analytics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Scale
import com.example.mymenuapp.ui.components.IronLogBottomSheet
import com.example.mymenuapp.ui.components.IronLogSheetFooter
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.ui.components.IronLogSheetSection
import com.example.mymenuapp.ui.components.IronLogTertiaryButton
import com.example.mymenuapp.ui.theme.DataFontFamily
import com.example.mymenuapp.ui.theme.PillShape
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogBodyweightSheet(
    latestBodyweight: Float?,
    onDismiss: () -> Unit,
    onSave: (Double, LocalDate) -> Unit,
    initialDate: LocalDate = LocalDate.now(),
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var selectedDate by rememberSaveable { mutableStateOf(initialDate) }
    var weightKg by rememberSaveable {
        mutableDoubleStateOf(
            if (latestBodyweight != null && latestBodyweight > 0f) {
                (latestBodyweight * 10.0).roundToLong() / 10.0
            } else {
                80.0
            }
        )
    }
    val latestSummary = remember(latestBodyweight) {
        if (latestBodyweight != null && latestBodyweight > 0f) {
            buildAnnotatedString {
                append("Latest: ")
                withStyle(SpanStyle(fontFamily = DataFontFamily, fontFeatureSettings = "tnum")) {
                    append(String.format(Locale.US, "%.1f", latestBodyweight))
                }
                append("\u00A0kg")
            }
        } else null
    }

    IronLogBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        header = {
            IronLogSheetHeader(
                onClose = onDismiss,
                icon = Lucide.Scale,
                closeContentDescription = "Close bodyweight"
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Log bodyweight",
                        modifier = Modifier.semantics { heading() }
                    )
                    if (latestSummary != null) {
                        Text(
                            text = latestSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        footer = {
            IronLogSheetFooter(
                primaryText = "Save",
                onPrimaryClick = {
                    haptic.perform(TouchRole.COMMIT)
                    onSave(weightKg, selectedDate)
                    onDismiss()
                },
                secondaryText = "Cancel",
                onSecondaryClick = onDismiss
            )
        }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val dateLabel = remember(selectedDate) {
                val today = LocalDate.now()
                if (selectedDate == today) {
                    "Today, " + selectedDate.format(
                        DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
                    )
                } else if (selectedDate == today.minusDays(1)) {
                    "Yesterday, " + selectedDate.format(
                        DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
                    )
                } else {
                    selectedDate.format(
                        DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        selectedDate = selectedDate.minusDays(1)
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

                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = DataFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )

                IconButton(
                    onClick = {
                        selectedDate = selectedDate.plusDays(1)
                        haptic.perform(TouchRole.TICK)
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Next Day",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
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
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = String.format(Locale.US, "%.1f", weightKg),
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontFamily = DataFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "\u00A0kg",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = SecondaryActionHeight),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val steppers = listOf(-1.0, -0.1, 0.1, 1.0)
                        steppers.forEach { step ->
                            val label = if (step > 0) "+${String.format(Locale.US, "%.1f", step)}" else String.format(Locale.US, "%.1f", step)
                            val stepMagnitude = String.format(Locale.US, "%.1f", kotlin.math.abs(step))
                            val description = if (step > 0) "Increase bodyweight by $stepMagnitude kg" else "Decrease bodyweight by $stepMagnitude kg"
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = SecondaryActionHeight),
                                contentAlignment = Alignment.Center
                            ) {
                                IronLogTertiaryButton(
                                    onClick = {
                                        weightKg = ((weightKg + step) * 10.0).roundToLong() / 10.0
                                        if (weightKg < 20.0) weightKg = 20.0
                                        if (weightKg > 300.0) weightKg = 300.0
                                        haptic.perform(TouchRole.TICK)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .semantics { contentDescription = description },
                                    height = 36.dp,
                                    shape = PillShape,
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = DataFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
