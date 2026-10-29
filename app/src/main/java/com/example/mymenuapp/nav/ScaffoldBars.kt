package com.example.mymenuapp.nav

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import com.example.mymenuapp.ui.theme.TextBlue
import com.example.mymenuapp.ui.theme.TimerBarShape
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import java.util.Locale

@Composable
internal fun FinishWorkoutBar(
    loggedSetCount: Int,
    onFinish: () -> Unit,
    applyNavigationPadding: Boolean = false,
    allSetsLogged: Boolean = false
) {
    val canFinish = loggedSetCount > 0
    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (applyNavigationPadding) Modifier.navigationBarsPadding() else Modifier)
    ) {
        IronLogPrimaryButton(
            text = finishBarText(canFinish, allSetsLogged),
            onClick = onFinish,
            enabled = canFinish,
            height = 52.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ScreenPadding, vertical = 8.dp)
        )
    }
}

internal fun finishBarText(canFinish: Boolean, allSetsLogged: Boolean): String = when {
    !canFinish -> "Log a set first"
    allSetsLogged -> "All sets logged · Finish workout"
    else -> "Finish workout"
}

// Under denne skala kan tiden og handlingerne dele række; derover klipper "Skip" (#86c).
private const val TimerBarActionStackScale = 1.5f

@Composable
internal fun RestTimerBar(
    secondsRemaining: Int,
    selectedDuration: Int,
    onPresetSelected: (Int) -> Unit,
    onAdd30: () -> Unit,
    onSkip: () -> Unit,
    applyNavigationPadding: Boolean = false
) {
    val scheme = MaterialTheme.colorScheme
    val timeText = timerText(secondsRemaining)
    val selectedText = timerText(selectedDuration)
    val elapsed = if (selectedDuration > 0) {
        ((selectedDuration - secondsRemaining).toFloat() / selectedDuration).coerceIn(0f, 1f)
    } else 0f
    val stackActions = LocalDensity.current.fontScale >= TimerBarActionStackScale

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
            if (stackActions) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .padding(start = 16.dp, top = 8.dp, bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TimerReadout(timeText = timeText)
                        RestTimerProgress(
                            progress = elapsed,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    RestTimerActions(
                        selectedText = selectedText,
                        selectedDuration = selectedDuration,
                        onPresetSelected = onPresetSelected,
                        onAdd30 = onAdd30,
                        onSkip = onSkip,
                        modifier = Modifier.fillMaxWidth(),
                        arrangement = Arrangement.spacedBy(4.dp, Alignment.End)
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .padding(start = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TimerReadout(timeText = timeText)
                    RestTimerProgress(
                        progress = elapsed,
                        modifier = Modifier.weight(1f)
                    )
                    RestTimerActions(
                        selectedText = selectedText,
                        selectedDuration = selectedDuration,
                        onPresetSelected = onPresetSelected,
                        onAdd30 = onAdd30,
                        onSkip = onSkip
                    )
                }
            }
        }
    }
}

/** Kun tiden; ejeren afviste "Rest"-labelen (#89). */
@Composable
private fun TimerReadout(timeText: String) {
    Text(
        text = timeText,
        style = MaterialTheme.typography.displayLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.semantics { contentDescription = "Rest time remaining $timeText" }
    )
}

@Composable
private fun RestTimerActions(
    selectedText: String,
    selectedDuration: Int,
    onPresetSelected: (Int) -> Unit,
    onAdd30: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
    arrangement: Arrangement.Horizontal = Arrangement.spacedBy(4.dp)
) {
    val haptic = LocalHapticFeedback.current
    val scheme = MaterialTheme.colorScheme
    val presets = remember { listOf(60, 90, 120, 180, 240) }
    var presetMenuOpen by remember { mutableStateOf(false) }

    Row(modifier = modifier, horizontalArrangement = arrangement) {
        Box {
            RestTimerActionButton(
                text = "$selectedText ▾",
                container = scheme.primaryContainer,
                content = TextBlue,
                shape = timerActionShape(roundStart = true, roundEnd = false),
                border = ControlBorderStroke,
                horizontalPadding = 12.dp,
                contentLabel = "Change rest interval, $selectedText",
                onClick = { presetMenuOpen = true }
            )
            IronLogOverflowMenu(
                expanded = presetMenuOpen,
                onDismissRequest = { presetMenuOpen = false }
            ) {
                presets.forEach { preset ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = timerText(preset),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (selectedDuration == preset) FontWeight(650)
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
            text = "+30",
            container = scheme.primaryContainer,
            content = TextBlue,
            shape = timerActionShape(roundStart = false, roundEnd = false),
            border = ControlBorderStroke,
            horizontalPadding = 12.dp,
            contentLabel = "Add 30 seconds",
            onClick = { haptic.perform(TouchRole.TICK); onAdd30() }
        )
        RestTimerActionButton(
            text = "Skip",
            container = scheme.primaryContainer,
            content = TextBlue,
            shape = timerActionShape(roundStart = false, roundEnd = true),
            border = ControlBorderStroke,
            horizontalPadding = 16.dp,
            contentLabel = "Skip rest",
            onClick = { haptic.perform(TouchRole.TICK); onSkip() }
        )
    }
}

private fun timerText(seconds: Int): String =
    String.format(Locale.US, "%d:%02d", seconds / 60, seconds % 60)

@Composable
private fun RestTimerActionButton(
    text: String,
    container: Color,
    content: Color,
    shape: Shape,
    horizontalPadding: Dp,
    border: BorderStroke? = null,
    contentLabel: String? = null,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = shape,
        color = container,
        contentColor = content,
        border = border,
        modifier = Modifier
            .heightIn(min = PrimaryActionHeight)
            .semantics { contentLabel?.let { this.contentDescription = it } }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = horizontalPadding)
        ) {
            // Én linje: knapteksten må ikke ombrydes eller klippes ved fontScale 2,0 (#86c).
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight(650),
                maxLines = 1,
                softWrap = false,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = MaterialTheme.typography.labelMedium.fontSize,
                    maxFontSize = MaterialTheme.typography.labelLarge.fontSize
                )
            )
        }
    }
}

internal fun timerActionShape(roundStart: Boolean, roundEnd: Boolean): Shape {
    val clusterStart = ActionShape.topStart
    // Pill radius at the cluster's outer end, so Skip sits flush with the pill instead of leaving a strip.
    val pillEnd = TimerBarShape.topStart
    val inner = IronLogCompactShape.topStart
    return RoundedCornerShape(
        topStart = if (roundStart) clusterStart else inner,
        bottomStart = if (roundStart) clusterStart else inner,
        topEnd = if (roundEnd) pillEnd else inner,
        bottomEnd = if (roundEnd) pillEnd else inner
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
        // 4dp gennembrud skiller brugt tid fra resten; inset > stroke/2, ellers lukker kapslerne hullet.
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
