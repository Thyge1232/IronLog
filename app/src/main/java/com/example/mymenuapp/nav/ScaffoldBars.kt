package com.example.mymenuapp.nav

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.mymenuapp.ui.theme.DataFontFamily
import com.example.mymenuapp.ui.theme.IronLogHeroValue
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.TextBlue
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import java.util.Locale

/** FinishWorkoutBar: Taktil bundknap til afslutning af aktiv træningssession. */
@Composable
internal fun FinishWorkoutBar(
    onFinish: () -> Unit,
    applyNavigationPadding: Boolean = false
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (applyNavigationPadding) Modifier.navigationBarsPadding() else Modifier)
    ) {
        // TextBlue sikrer tilstrækkelig kontrast mod surfaceVariant i begge temaer.
        OutlinedButton(
            onClick = onFinish,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = TextBlue
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ScreenPadding, vertical = 8.dp)
                .height(SecondaryActionHeight)
        ) {
            Icon(Icons.Default.Done, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Finish Workout", fontWeight = FontWeight.Bold)
        }
    }
}

/** RestTimerBar: Viser aktiv nedtælling og presets til hviletimeren. */
@Composable
internal fun RestTimerBar(
    secondsRemaining: Int,
    selectedDuration: Int,
    onPresetSelected: (Int) -> Unit,
    onSub30: () -> Unit,
    onAdd30: () -> Unit,
    onSkip: () -> Unit,
    applyNavigationPadding: Boolean = false
) {
    val haptic = LocalHapticFeedback.current
    val mm = secondsRemaining / 60
    val ss = secondsRemaining % 60
    val timeText = String.format(Locale.US, "%d:%02d", mm, ss)

    // Forudindstillede hvileintervaller (sekunder), synkroniseres med brugerpræferencer.
    val presets = remember { listOf(60, 90, 120, 180, 240) }

    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (applyNavigationPadding) Modifier.navigationBarsPadding() else Modifier)
    ) {
        // Kompakt enkeltrække med dropdown til skift af hvileinterval.
        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(SecondaryActionHeight)
                    .padding(horizontal = ScreenPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Timer,
                    contentDescription = "Rest timer",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = timeText,
                    style = IronLogHeroValue,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.widthIn(min = 52.dp)
                )
                Spacer(Modifier.width(8.dp))
                var presetMenuOpen by remember { mutableStateOf(false) }
                Box {
                    TimerPresetChip(
                        label = String.format(Locale.US, "%d:%02d", selectedDuration / 60, selectedDuration % 60),
                        selected = false,
                        trailingCaret = true,
                        onClick = { presetMenuOpen = true }
                    )
                    DropdownMenu(
                        expanded = presetMenuOpen,
                        onDismissRequest = { presetMenuOpen = false }
                    ) {
                        presets.forEach { preset ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = String.format(Locale.US, "%d:%02d", preset / 60, preset % 60),
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = DataFontFamily,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        fontWeight = if (selectedDuration == preset) FontWeight.Bold
                                        else FontWeight.Normal
                                    )
                                },
                                trailingIcon = if (selectedDuration == preset) {
                                    {
                                        Icon(
                                            Icons.Default.Done,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                } else null,
                                onClick = {
                                    haptic.perform(TouchRole.TICK)
                                    onPresetSelected(preset)
                                    presetMenuOpen = false
                                }
                            )
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                CompactTimerButton(
                    label = "−30",
                    onClick = {
                        haptic.perform(TouchRole.TICK); onSub30()
                    }
                )
                CompactTimerButton(
                    label = "+30",
                    onClick = {
                        haptic.perform(TouchRole.TICK); onAdd30()
                    }
                )
                CompactTimerButton(
                    label = "Skip",
                    secondary = true,
                    onClick = {
                        haptic.perform(TouchRole.TICK); onSkip()
                    }
                )
            }
        }
    }
}

@Composable
private fun TimerPresetChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingCaret: Boolean = false
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.height(SecondaryActionHeight)
    ) {
        // fillMaxHeight + padding i stedet for fillMaxSize mod layout-forskydning.
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxHeight().padding(horizontal = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = DataFontFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (trailingCaret) {
                    Spacer(Modifier.width(2.dp))
                    Icon(
                        Icons.Default.ArrowDropDown,
                        contentDescription = "Change rest interval",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactTimerButton(
    label: String,
    onClick: () -> Unit,
    secondary: Boolean = false
) {
    // Skip bruger tertiaryContainer for balanceret tonal hierarki mod primaryContainer.
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = if (secondary) MaterialTheme.colorScheme.tertiaryContainer
        else MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.height(48.dp).widthIn(min = 48.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = DataFontFamily,
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.Bold,
                color = if (secondary) MaterialTheme.colorScheme.onTertiaryContainer
                else MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}
