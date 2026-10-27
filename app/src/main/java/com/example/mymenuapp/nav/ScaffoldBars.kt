package com.example.mymenuapp.nav

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.Lucide
import com.example.mymenuapp.ui.components.IronLogOverflowMenu
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.theme.ActionShape
import com.example.mymenuapp.ui.theme.ControlBorderStroke
import com.example.mymenuapp.ui.theme.IronLogCompactShape
import com.example.mymenuapp.ui.theme.PrimaryActionHeight
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.TimerBarShape
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import java.util.Locale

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
                .padding(horizontal = 12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .padding(start = 16.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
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
                RestTimerProgress(
                    progress = elapsed,
                    modifier = Modifier.weight(1f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    RestTimerActionButton(
                        text = "−30",
                        container = scheme.secondaryContainer,
                        content = scheme.onSecondaryContainer,
                        shape = timerActionShape(roundStart = true, roundEnd = false),
                        border = ControlBorderStroke,
                        horizontalPadding = 12.dp,
                        onClick = { haptic.perform(TouchRole.TICK); onSub30() }
                    )
                    RestTimerActionButton(
                        text = "+30",
                        container = scheme.secondaryContainer,
                        content = scheme.onSecondaryContainer,
                        shape = timerActionShape(roundStart = false, roundEnd = false),
                        border = ControlBorderStroke,
                        horizontalPadding = 12.dp,
                        onClick = { haptic.perform(TouchRole.TICK); onAdd30() }
                    )
                    RestTimerActionButton(
                        text = "Skip",
                        container = Color.Transparent,
                        content = scheme.onSurface,
                        shape = timerActionShape(roundStart = false, roundEnd = true),
                        border = ControlBorderStroke,
                        horizontalPadding = 16.dp,
                        onClick = { haptic.perform(TouchRole.TICK); onSkip() }
                    )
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
    border: BorderStroke? = null,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = shape,
        color = container,
        contentColor = content,
        border = border,
        modifier = Modifier.heightIn(min = PrimaryActionHeight)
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
private fun timerActionShape(roundStart: Boolean, roundEnd: Boolean): Shape {
    val outer = ActionShape.topStart
    val inner = IronLogCompactShape.topStart
    return RoundedCornerShape(
        topStart = if (roundStart) outer else inner,
        bottomStart = if (roundStart) outer else inner,
        topEnd = if (roundEnd) outer else inner,
        bottomEnd = if (roundEnd) outer else inner
    )
}

@Composable
private fun RestTimerProgress(progress: Float, modifier: Modifier = Modifier) {
    val used = MaterialTheme.colorScheme.primary
    val remaining = MaterialTheme.colorScheme.outline
    Canvas(modifier = modifier.height(8.dp)) {
        val stroke = 4.dp.toPx()
        val y = size.height / 2f
        val start = stroke / 2f
        val end = size.width - stroke / 2f
        val fraction = progress.coerceIn(0f, 1f)
        val split = start + (end - start) * fraction
        // Et 4dp gennembrud skiller brugt tid fra resten; farven alene er ikke grænsen.
        // Rund kapsel rækker stroke/2 ud over endepunktet, så indsnittet skal være større end
        // halvdelen af hullet — ellers lukker de to kapsler springet og efterlader kun en farvekant.
        val inset = stroke / 2f + 2.dp.toPx()
        when {
            fraction <= 0f -> drawLine(remaining, Offset(start, y), Offset(end, y), stroke, StrokeCap.Round)
            fraction >= 1f -> drawLine(used, Offset(start, y), Offset(end, y), stroke, StrokeCap.Round)
            else -> {
                val usedEnd = (split - inset).coerceAtLeast(start)
                val restStart = (split + inset).coerceAtMost(end)
                if (usedEnd > start) {
                    drawLine(used, Offset(start, y), Offset(usedEnd, y), stroke, StrokeCap.Round)
                }
                if (restStart < end) {
                    drawLine(remaining, Offset(restStart, y), Offset(end, y), stroke, StrokeCap.Round)
                }
            }
        }
    }
}
