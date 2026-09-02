package com.example.mymenuapp.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.ui.theme.DataFontFamily
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform

private val INCREMENT_PRESETS = listOf(0.25f, 0.5f, 1.0f, 1.25f, 2.0f, 2.5f, 5.0f)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun IncrementSelector(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val hasPresetMatch = INCREMENT_PRESETS.any { kotlin.math.abs(value - it) < 0.001f }
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        INCREMENT_PRESETS.forEach { inc ->
            IronLogFilterChip(
                selected = kotlin.math.abs(value - inc) < 0.001f,
                onClick = {
                    haptic.perform(TouchRole.TICK)
                    onValueChange(inc)
                },
                label = {
                    Text(
                        text = "${fmtInc(inc)}\u00A0kg",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = DataFontFamily,
                            fontFeatureSettings = "tnum"
                        )
                    )
                }
            )
        }
        if (!hasPresetMatch) {
            IronLogFilterChip(
                selected = true,
                onClick = {},
                label = {
                    Text(
                        text = "${fmtInc(value)}\u00A0kg",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = DataFontFamily,
                            fontFeatureSettings = "tnum"
                        )
                    )
                }
            )
        }
    }
}