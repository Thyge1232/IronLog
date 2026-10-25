package com.example.mymenuapp.nav

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.Lucide
import com.example.mymenuapp.ui.components.IronLogOverflowMenu
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.TimerBarShape
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

@Composable
internal fun FinishWorkoutBar(
    onFinish: () -> Unit,
    applyNavigationPadding: Boolean = false
) {
    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (applyNavigationPadding) Modifier.navigationBarsPadding() else Modifier)
    ) {
        IronLogPrimaryButton(
            text = "Finish workout",
            onClick = onFinish,
            height = 52.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ScreenPadding, vertical = 8.dp)
        )
    }
}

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
    val scheme = MaterialTheme.colorScheme
    val timeText = String.format(Locale.US, "%d:%02d", secondsRemaining / 60, secondsRemaining % 60)
    val elapsed = if (selectedDuration > 0) {
        ((selectedDuration - secondsRemaining).toFloat() / selectedDuration).coerceIn(0f, 1f)
    } else 0f
    val presets = remember { listOf(60, 90, 120, 180, 240) }
    var presetMenuOpen by remember { mutableStateOf(false) }

    Surface(
        color = scheme.background,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (applyNavigationPadding) Modifier.navigationBarsPadding() else Modifier)
    ) {
        Surface(
            color = scheme.surfaceContainerHigh,
            shape = TimerBarShape,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
        ) {
            Column(
                modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Rest",
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant
                )
                RestTimerProgress(
                    progress = elapsed,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.CenterStart,
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .clickable(onClickLabel = "Change rest interval") { presetMenuOpen = true }
                    ) {
                        Text(
                            text = timeText,
                            style = MaterialTheme.typography.displayLarge,
                            color = scheme.primary
                        )
                        IronLogOverflowMenu(
                            expanded = presetMenuOpen,
                            onDismissRequest = { presetMenuOpen = false }
                        ) {
                            presets.forEach { preset ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = String.format(Locale.US, "%d:%02d", preset / 60, preset % 60),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (selectedDuration == preset) FontWeight.Bold
                                            else FontWeight.Normal
                                        )
                                    },
                                    trailingIcon = if (selectedDuration == preset) {
                                        {
                                            Icon(
                                                Lucide.Check,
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
                    RestTimerActionButton(
                        text = "−30 s",
                        container = Color.Transparent,
                        content = scheme.primary,
                        shape = MaterialTheme.shapes.small,
                        horizontalPadding = 12.dp,
                        onClick = { haptic.perform(TouchRole.TICK); onSub30() }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        RestTimerActionButton(
                            text = "+30 s",
                            container = scheme.secondaryContainer,
                            content = scheme.onSecondaryContainer,
                            shape = timerActionShape(roundStart = true),
                            horizontalPadding = 14.dp,
                            onClick = { haptic.perform(TouchRole.TICK); onAdd30() }
                        )
                        RestTimerActionButton(
                            text = "Skip",
                            container = scheme.primary,
                            content = scheme.onPrimary,
                            shape = timerActionShape(roundStart = false),
                            horizontalPadding = 16.dp,
                            onClick = { haptic.perform(TouchRole.TICK); onSkip() }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RestTimerActionButton(
    text: String,
    container: Color,
    content: Color,
    shape: Shape,
    horizontalPadding: Dp,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = shape,
        color = container,
        contentColor = content,
        modifier = Modifier.height(56.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = horizontalPadding)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight(650)
            )
        }
    }
}

@Composable
private fun timerActionShape(roundStart: Boolean): Shape {
    val outer = MaterialTheme.shapes.large.topStart
    val inner = MaterialTheme.shapes.small.topStart
    return RoundedCornerShape(
        topStart = if (roundStart) outer else inner,
        bottomStart = if (roundStart) outer else inner,
        topEnd = if (roundStart) inner else outer,
        bottomEnd = if (roundStart) inner else outer
    )
}

@Composable
private fun RestTimerProgress(progress: Float, modifier: Modifier = Modifier) {
    val active = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.outline
    Canvas(modifier = modifier.height(8.dp)) {
        val stroke = 4.dp.toPx()
        val centerY = size.height / 2f
        val waveStart = stroke / 2f
        val waveEnd = (size.width * progress).coerceIn(waveStart, size.width)
        val amplitude = 2.5.dp.toPx()
        val wavelength = 32.dp.toPx()
        val step = 1.dp.toPx()
        val path = Path()
        path.moveTo(waveStart, centerY)
        var x = waveStart
        while (x < waveEnd) {
            x = minOf(x + step, waveEnd)
            path.lineTo(x, centerY + amplitude * sin(2f * PI.toFloat() * (x - waveStart) / wavelength))
        }
        drawPath(path, active, style = Stroke(width = stroke, cap = StrokeCap.Round))
        val trackStart = waveEnd + 8.dp.toPx()
        if (trackStart < size.width) {
            drawLine(
                color = track,
                start = Offset(trackStart, centerY),
                end = Offset(size.width - stroke / 2f, centerY),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }
    }
}
