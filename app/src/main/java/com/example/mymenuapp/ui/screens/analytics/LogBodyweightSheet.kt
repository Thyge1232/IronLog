package com.example.mymenuapp.ui.screens.analytics

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IronLogTertiaryButton
import com.example.mymenuapp.ui.theme.CardHairline
import com.example.mymenuapp.ui.theme.DataFontFamily
import com.example.mymenuapp.ui.theme.IronLogCompactShape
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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header with compact title, latest weight badge, and compact date switcher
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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Log Bodyweight",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.5.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() }
                    )
                    if (latestBodyweight != null && latestBodyweight > 0f) {
                        Text(
                            text = "Latest: ${String.format(Locale.US, "%.1f", latestBodyweight)}\u00A0kg",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = DataFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Compact date picker navigator
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End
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
            }

            // Single weight container with monospaced display weight and 4 quick steppers
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, CardHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp, horizontal = 16.dp),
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

                    // 4 quick steppers: [-1.0], [-0.1], [+0.1], [+1.0]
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
                                    shape = IronLogCompactShape,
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

            // Action buttons: CANCEL and SAVE
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                IronLogTertiaryButton(
                    text = "Cancel",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    height = SecondaryActionHeight
                )
                IronLogPrimaryButton(
                    text = "Save",
                    onClick = {
                        haptic.perform(TouchRole.COMMIT)
                        onSave(weightKg, selectedDate)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                    height = SecondaryActionHeight
                )
            }
        }
    }
}
