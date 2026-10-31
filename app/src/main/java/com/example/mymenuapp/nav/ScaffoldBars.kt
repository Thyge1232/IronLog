package com.example.mymenuapp.nav

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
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
import com.example.mymenuapp.ui.components.IronLogSecondaryButton
import com.example.mymenuapp.ui.components.RestTimePresets
import com.example.mymenuapp.ui.components.formatRestTime
import com.example.mymenuapp.ui.theme.ActionShape
import com.example.mymenuapp.ui.theme.ControlBorderStroke
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.IronLogCompactShape
import com.example.mymenuapp.ui.theme.PrimaryActionHeight
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.TimerBarShape
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform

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
    // Added time belongs to this rest; a new rest starts at the selected preset again.
    var addedSeconds by rememberSaveable { mutableIntStateOf(0) }
    // +30 pressed half a minute into a rest leaves exactly the preset on the clock, which looks
    // like a restart. Remember our own tap so the reset below cannot take the added time back.
    var justAdded by remember { mutableStateOf(false) }
    LaunchedEffect(secondsRemaining, selectedDuration) {
        if (secondsRemaining == selectedDuration && !justAdded) addedSeconds = 0
        justAdded = false
    }
    val totalDuration = selectedDuration + addedSeconds
    val timeText = formatRestTime(secondsRemaining)
    val selectedText = formatRestTime(totalDuration)
    val elapsed = if (totalDuration > 0) {
        ((totalDuration - secondsRemaining).toFloat() / totalDuration).coerceIn(0f, 1f)
    } else 0f
    val stackActions = LocalDensity.current.fontScale >= TimerBarActionStackScale
    val addThirty = {
        addedSeconds += 30
        justAdded = true
        onAdd30()
    }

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
            Box(modifier = Modifier.fillMaxWidth()) {
                if (stackActions) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .padding(start = 16.dp, top = 8.dp, bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TimerReadout(timeText = timeText)
                        RestTimerActions(
                            selectedText = selectedText,
                            selectedDuration = selectedDuration,
                            onPresetSelected = onPresetSelected,
                            onAdd30 = addThirty,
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
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TimerReadout(timeText = timeText)
                        RestTimerActions(
                            selectedText = selectedText,
                            selectedDuration = selectedDuration,
                            onPresetSelected = onPresetSelected,
                            onAdd30 = addThirty,
                            onSkip = onSkip
                        )
                    }
                }
                RestTimerProgress(
                    progress = elapsed,
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                )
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

private val TimerActionEndPadding = 6.dp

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
    var presetMenuOpen by remember { mutableStateOf(false) }

    Row(
        modifier = modifier.padding(end = TimerActionEndPadding, vertical = 4.dp),
        horizontalArrangement = arrangement,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box {
            RestTimerActionButton(
                text = "$selectedText ▾",
                shape = timerActionShape(roundStart = true, roundEnd = false),
                horizontalPadding = 12.dp,
                contentLabel = "Change rest interval, $selectedText",
                onClick = { presetMenuOpen = true }
            )
            IronLogOverflowMenu(
                expanded = presetMenuOpen,
                onDismissRequest = { presetMenuOpen = false }
            ) {
                RestTimePresets.forEach { preset ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = formatRestTime(preset),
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
            shape = timerActionShape(roundStart = false, roundEnd = false),
            horizontalPadding = 12.dp,
            contentLabel = "Add 30 seconds",
            onClick = { haptic.perform(TouchRole.TICK); onAdd30() }
        )
        RestTimerActionButton(
            text = "Skip",
            shape = timerActionShape(roundStart = false, roundEnd = true),
            horizontalPadding = 16.dp,
            contentLabel = "Skip rest",
            onClick = { haptic.perform(TouchRole.TICK); onSkip() }
        )
    }
}

@Composable
private fun RestTimerActionButton(
    text: String,
    shape: Shape,
    horizontalPadding: Dp,
    contentLabel: String? = null,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        shape = shape,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = MaterialTheme.colorScheme.primary
        ),
        border = ControlBorderStroke,
        contentPadding = PaddingValues(horizontal = horizontalPadding),
        modifier = Modifier
            .height(SecondaryActionHeight)
            .semantics { contentLabel?.let { this.contentDescription = it } }
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight(650)
        )
    }
}

internal fun timerActionShape(roundStart: Boolean, roundEnd: Boolean): Shape {
    val clusterStart = ActionShape.topStart
    // Harmonisk afrunding med 6dp padding mod TimerBarShape (32dp - 6dp = 26dp)
    val pillEnd = CornerSize(26.dp)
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
    val remaining = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
    Canvas(modifier = modifier.height(3.dp)) {
        val stroke = size.height
        val y = stroke / 2f
        val start = 0f
        val end = size.width
        val fraction = progress.coerceIn(0f, 1f)
        val split = start + (end - start) * fraction
        when {
            fraction <= 0f -> drawLine(remaining, Offset(start, y), Offset(end, y), stroke)
            fraction >= 1f -> drawLine(used, Offset(start, y), Offset(end, y), stroke)
            else -> {
                drawLine(used, Offset(start, y), Offset(split, y), stroke)
                drawLine(remaining, Offset(split, y), Offset(end, y), stroke)
            }
        }
    }
}
