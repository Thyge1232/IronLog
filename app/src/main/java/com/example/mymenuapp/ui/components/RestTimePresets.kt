package com.example.mymenuapp.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Minus
import com.composables.icons.lucide.Plus
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import java.util.Locale

internal const val CustomRestMinSeconds = 15
internal const val CustomRestMaxSeconds = 600
internal const val CustomRestStepSeconds = 15

/** De syv hviletider, som øvelseskortets menu, timerbaren og Settings tilbyder. */
internal val RestTimePresets: List<Int> = listOf(60, 90, 120, 150, 180, 240, 300)

/** "2:00": ét tidsformat for hviletid i menu og timerbar. */
internal fun formatRestTime(seconds: Int): String =
    String.format(Locale.US, "%d:%02d", seconds / 60, seconds % 60)

/** Delt hvilemenu med presets, Custom (15s..10m) og valgfri hurtigjustering [-15s] [+15s] (AP-07). */
@Composable
internal fun IronLogRestDurationMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    selectedSeconds: Int?,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    presets: List<Int> = RestTimePresets,
    header: String? = null,
    offset: DpOffset = DpOffset(0.dp, 0.dp),
    showQuickAdjust: Boolean = false,
    onQuickAdjust: ((Int) -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    val initialCustom = (selectedSeconds ?: RestTimePresets[1])
        .coerceIn(CustomRestMinSeconds, CustomRestMaxSeconds)
    var customExpanded by remember { mutableStateOf(false) }
    var customSeconds by remember(selectedSeconds) { mutableIntStateOf(initialCustom) }

    LaunchedEffect(expanded) {
        if (!expanded) customExpanded = false
    }

    IronLogOverflowMenu(
        expanded = expanded,
        onDismissRequest = {
            customExpanded = false
            onDismissRequest()
        },
        modifier = modifier,
        header = header,
        offset = offset
    ) {
        if (showQuickAdjust && onQuickAdjust != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IronLogTertiaryButton(
                    text = "-15s",
                    onClick = {
                        haptic.perform(TouchRole.TICK)
                        onQuickAdjust(-CustomRestStepSeconds)
                    },
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier.weight(1f)
                )
                IronLogTertiaryButton(
                    text = "+15s",
                    onClick = {
                        haptic.perform(TouchRole.TICK)
                        onQuickAdjust(CustomRestStepSeconds)
                    },
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier.weight(1f)
                )
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
        }

        presets.forEach { preset ->
            val isSelected = selectedSeconds == preset
            DropdownMenuItem(
                text = {
                    Text(
                        text = formatRestTime(preset),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isSelected) FontWeight(650) else FontWeight.Normal
                    )
                },
                trailingIcon = if (isSelected) {
                    {
                        Icon(
                            imageVector = Lucide.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else null,
                onClick = {
                    haptic.perform(TouchRole.TICK)
                    customExpanded = false
                    onSelect(preset)
                    onDismissRequest()
                }
            )
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
        val isCustomSelected = selectedSeconds != null && selectedSeconds !in presets
        if (!customExpanded) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = if (isCustomSelected) "Custom (${formatRestTime(selectedSeconds)})"
                        else "Custom",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isCustomSelected) FontWeight(650) else FontWeight.Normal
                    )
                },
                trailingIcon = if (isCustomSelected) {
                    {
                        Icon(
                            imageVector = Lucide.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else null,
                onClick = {
                    haptic.perform(TouchRole.TICK)
                    customSeconds = initialCustom
                    customExpanded = true
                }
            )
        } else {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IndustrialStepperButton(
                    icon = Lucide.Minus,
                    onClick = {
                        customSeconds = (customSeconds - CustomRestStepSeconds)
                            .coerceAtLeast(CustomRestMinSeconds)
                    },
                    enabled = customSeconds > CustomRestMinSeconds,
                    repeatable = true,
                    label = "Decrease custom rest",
                    standalone = true
                )
                Text(
                    text = formatRestTime(customSeconds),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight(650)),
                    color = MaterialTheme.colorScheme.onSurface
                )
                IndustrialStepperButton(
                    icon = Lucide.Plus,
                    onClick = {
                        customSeconds = (customSeconds + CustomRestStepSeconds)
                            .coerceAtMost(CustomRestMaxSeconds)
                    },
                    enabled = customSeconds < CustomRestMaxSeconds,
                    repeatable = true,
                    label = "Increase custom rest",
                    standalone = true
                )
                IronLogPrimaryButton(
                    text = "Set",
                    onClick = {
                        haptic.perform(TouchRole.COMMIT)
                        customExpanded = false
                        onSelect(customSeconds)
                        onDismissRequest()
                    },
                    height = SecondaryActionHeight,
                    contentPadding = PaddingValues(horizontal = 12.dp)
                )
            }
        }
    }
}
