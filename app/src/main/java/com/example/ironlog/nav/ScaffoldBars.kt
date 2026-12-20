package com.example.ironlog.nav

import android.os.SystemClock
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ironlog.domain.TimerManager
import com.example.ironlog.ui.components.IronLogPrimaryButton
import com.example.ironlog.ui.components.IronLogRestDurationMenu
import com.example.ironlog.ui.components.IronLogTertiaryButton
import com.example.ironlog.ui.components.formatRestTime
import com.example.ironlog.ui.theme.ActionShape
import com.example.ironlog.ui.theme.IronLogCompactShape
import com.example.ironlog.ui.theme.IronLogTimerValue
import com.example.ironlog.ui.theme.LocalIsDarkTheme
import com.example.ironlog.ui.theme.PillShape
import com.example.ironlog.ui.theme.PrimaryActionHeight
import com.example.ironlog.ui.theme.ScreenPadding
import com.example.ironlog.ui.theme.TimerBarShape
import com.example.ironlog.ui.theme.TouchRole
import com.example.ironlog.ui.theme.motionEnabled
import com.example.ironlog.ui.theme.perform
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlin.math.abs

// The bar exists only with at least one logged set; there is no "log a set first" state.
@Composable
internal fun FinishWorkoutBar(
    loggedSetCount: Int,
    onFinish: () -> Unit,
    applyNavigationPadding: Boolean = false,
    allSetsLogged: Boolean = false
) {
    if (loggedSetCount <= 0) return
    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (applyNavigationPadding) Modifier.navigationBarsPadding() else Modifier)
    ) {
        IronLogPrimaryButton(
            text = finishBarText(allSetsLogged),
            onClick = onFinish,
            height = PrimaryActionHeight,
            colors = finishBarButtonColors(allSetsLogged),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ScreenPadding, vertical = 8.dp)
        )
    }
}

// Tonal until all sets are logged; only then does the finish action carry the full primary surface.
internal fun finishBarColors(allSetsLogged: Boolean, scheme: ColorScheme): Pair<Color, Color> =
    if (allSetsLogged) {
        scheme.primary to scheme.onPrimary
    } else {
        scheme.secondaryContainer to scheme.onSecondaryContainer
    }

@Composable
private fun finishBarButtonColors(allSetsLogged: Boolean): ButtonColors {
    val (container, content) = finishBarColors(allSetsLogged, MaterialTheme.colorScheme)
    return ButtonDefaults.buttonColors(containerColor = container, contentColor = content)
}

internal fun finishBarText(allSetsLogged: Boolean): String =
    if (allSetsLogged) "All sets logged · Finish workout" else "Finish workout"

// Below this scale time and actions share a row; above it "Skip" clips.
private const val TimerBarActionStackScale = 1.5f

// The bar stays after 0:00 and counts up in this window.
internal const val RestDoneWindowSeconds = 180

internal const val RestTimerPollIntervalMs = 100L
internal const val RestTimerProgressMinDelta = 0.001f

internal fun restDoneElapsedSeconds(
    startElapsedMs: Long?,
    nowElapsedMs: Long = SystemClock.elapsedRealtime()
): Int? {
    if (startElapsedMs == null) return null
    val deltaMs = nowElapsedMs - startElapsedMs
    if (deltaMs < 0L) return null
    val seconds = (deltaMs / 1000L).toInt()
    return seconds.takeIf { it < RestDoneWindowSeconds }
}

internal fun formatRestSpoken(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    val minPart = if (mins > 0) "$mins ${if (mins == 1) "minute" else "minutes"}" else null
    val secPart = if (secs > 0 || mins == 0) "$secs ${if (secs == 1) "second" else "seconds"}" else null
    return listOfNotNull(minPart, secPart).joinToString(" ") + " remaining"
}

@Composable
internal fun TopBarTimerPill(
    timerManager: TimerManager,
    isNumpadOpen: Boolean,
    onClick: () -> Unit = {}
) {
    if (!isNumpadOpen) return
    val timerSecondsRemaining by remember(timerManager) {
        timerManager.timerState
            .map { if (it.isRunning) it.secondsRemaining else null }
            .distinctUntilChanged()
    }.collectAsStateWithLifecycle(
        initialValue = timerManager.timerState.value.let { if (it.isRunning) it.secondsRemaining else null }
    )
    timerSecondsRemaining?.let { seconds ->
        TimerPillBadge(secondsRemaining = seconds, onClick = onClick)
    }
}

@Composable
internal fun TimerPillBadge(
    secondsRemaining: Int,
    onClick: () -> Unit = {}
) {
    val haptic = LocalHapticFeedback.current
    val description = "Rest timer, ${formatRestSpoken(secondsRemaining)}. Tap to show timer controls"
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(PillShape)
            .clickable(
                role = Role.Button,
                onClickLabel = "Show timer controls",
                onClick = {
                    haptic.perform(TouchRole.TICK)
                    onClick()
                }
            )
            .semantics(mergeDescendants = true) {
                contentDescription = description
            },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = PillShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.padding(horizontal = 4.dp)
        ) {
            Text(
                text = formatRestTime(secondsRemaining),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

internal fun formatRestDone(secondsAgo: Int): String = "+" + formatRestTime(secondsAgo)

@Composable
internal fun RestTimerBar(
    secondsRemaining: Int,
    selectedDuration: Int,
    onPresetSelected: (Int) -> Unit,
    onAdd30: () -> Unit,
    onSkip: () -> Unit,
    applyNavigationPadding: Boolean = false,
    remainingMs: (() -> Long)? = null,
    totalSeconds: Int = 0,
    doneSecondsAgo: Int? = null,
    onQuickAdjust: ((Int) -> Unit)? = null
) {
    if (doneSecondsAgo != null) {
        RestTimerDoneBar(
            secondsAgo = doneSecondsAgo,
            onDone = onSkip,
            applyNavigationPadding = applyNavigationPadding
        )
        return
    }
    val scheme = MaterialTheme.colorScheme
    val effectiveDuration = totalSeconds.takeIf { it > 0 } ?: selectedDuration
    // Added time belongs to this rest; a new rest starts at the selected preset again.
    var addedSeconds by rememberSaveable { mutableIntStateOf(0) }
    // +30 pressed half a minute into a rest leaves exactly the preset on the clock, which looks like a restart; remember our own tap so the reset below cannot take the added time back.
    var justAdded by remember { mutableStateOf(false) }
    LaunchedEffect(secondsRemaining, effectiveDuration) {
        if (secondsRemaining == effectiveDuration && !justAdded) addedSeconds = 0
        justAdded = false
    }
    // Live TimerManager already includes +30 in totalSeconds; addedSeconds is for stateless callers.
    val totalDuration = if (totalSeconds > 0) totalSeconds else selectedDuration + addedSeconds
    val timeText = formatRestTime(secondsRemaining)
    val selectedText = formatRestTime(totalDuration)
    val elapsed = if (totalDuration > 0) {
        ((totalDuration - secondsRemaining).toFloat() / totalDuration).coerceIn(0f, 1f)
    } else 0f
    val stackActions = LocalDensity.current.fontScale >= TimerBarActionStackScale
    var presetMenuOpen by remember { mutableStateOf(false) }
    val addThirty = {
        addedSeconds += 30
        justAdded = true
        onAdd30()
    }
    val motion = motionEnabled()
    val smoothProgress = rememberFrameProgress(elapsed, totalDuration, remainingMs, motion)
    val shouldPulseBar = motion && shouldPulse(secondsRemaining)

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
                .padding(start = 12.dp, end = 12.dp, bottom = 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(TimerBarShape)
            ) {
                if (!stackActions) {
                    RestTimerBackgroundFill(
                        progressState = smoothProgress,
                        pulse = shouldPulseBar,
                        modifier = Modifier.matchParentSize()
                    )
                }
                if (stackActions) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = TimerBarMinHeight)
                            .padding(
                                start = 16.dp,
                                end = TimerActionEndPadding,
                                top = TimerBarVerticalPadding,
                                bottom = TimerBarVerticalPadding
                            ),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TimerReadout(
                                timeText = timeText,
                                onClick = { presetMenuOpen = true }
                            )
                            RestPresetButton(
                                selectedText = selectedText,
                                selectedDuration = selectedDuration,
                                buttonShape = ActionShape,
                                presetMenuOpen = presetMenuOpen,
                                onPresetMenuOpenChange = { presetMenuOpen = it },
                                onPresetSelected = onPresetSelected,
                                onQuickAdjust = onQuickAdjust
                            )
                        }
                        RestTimerHorizontalTrack(
                            progressState = smoothProgress,
                            pulse = shouldPulseBar,
                            modifier = Modifier.fillMaxWidth()
                        )
                        RestTimerSecondaryActions(
                            addThirtyShape = ActionShape,
                            onAdd30 = addThirty,
                            onSkip = onSkip,
                            modifier = Modifier.fillMaxWidth(),
                            arrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = TimerBarMinHeight)
                            .padding(
                                start = 16.dp,
                                end = TimerActionEndPadding,
                                top = TimerBarVerticalPadding,
                                bottom = TimerBarVerticalPadding
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TimerReadout(
                            timeText = timeText,
                            onClick = { presetMenuOpen = true }
                        )
                        RestTimerActions(
                            selectedText = selectedText,
                            selectedDuration = selectedDuration,
                            presetMenuOpen = presetMenuOpen,
                            onPresetMenuOpenChange = { presetMenuOpen = it },
                            onPresetSelected = onPresetSelected,
                            onQuickAdjust = onQuickAdjust,
                            onAdd30 = addThirty,
                            onSkip = onSkip
                        )
                    }
                }
            }
        }
    }
}

// Time only; the reading is onSurface and a tap opens presets.
@Composable
private fun TimerReadout(
    timeText: String,
    description: String = "Rest time remaining $timeText",
    color: Color = timerReadoutColor(MaterialTheme.colorScheme),
    onClick: (() -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    val baseModifier = if (onClick != null) {
        Modifier
            .clip(ActionShape)
            .clickable(
                onClickLabel = "Change rest interval",
                role = Role.Button,
                onClick = {
                    haptic.perform(TouchRole.TICK)
                    onClick()
                }
            )
            .heightIn(min = 48.dp)
            .padding(horizontal = 4.dp)
    } else {
        Modifier
    }
    Box(modifier = baseModifier, contentAlignment = Alignment.CenterStart) {
        Text(
            text = timeText,
            style = IronLogTimerValue,
            color = color,
            modifier = Modifier.semantics { contentDescription = description }
        )
    }
}

// Primary colour means "press here"; the reading is a number and carries the text colour.
internal fun timerReadoutColor(scheme: ColorScheme): Color = scheme.onSurface

// Buttons (56dp) sit 8dp inside a 72dp pill; otherwise the pill corners clip "Skip".
private val TimerActionHeight = PrimaryActionHeight
private val TimerBarVerticalPadding = 8.dp
private val TimerBarMinHeight = TimerActionHeight + TimerBarVerticalPadding * 2
private val TimerActionEndPadding = 8.dp
private const val RestFillAlphaLight = 0.12f
private const val RestFillAlphaDark = 0.14f

// One fixed bottom slot; rest, done and finish bars crossfade within one height.
internal val WorkoutBottomSlotHeight = TimerBarMinHeight + TimerBarVerticalPadding

// Clear green "ready to lift" shift on overtime with a soft tertiaryContainer and a clear Done CTA.
@Composable
private fun RestTimerDoneBar(
    secondsAgo: Int,
    onDone: () -> Unit,
    applyNavigationPadding: Boolean
) {
    val scheme = MaterialTheme.colorScheme
    val stackActions = LocalDensity.current.fontScale >= TimerBarActionStackScale
    val timeText = formatRestDone(secondsAgo)
    val description = "Rest finished $secondsAgo seconds ago"
    Surface(
        color = scheme.background,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (applyNavigationPadding) Modifier.navigationBarsPadding() else Modifier)
    ) {
        Surface(
            color = scheme.tertiaryContainer,
            shape = TimerBarShape,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, bottom = 8.dp)
        ) {
            if (stackActions) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = TimerBarMinHeight)
                        .padding(
                            start = 16.dp,
                            end = TimerActionEndPadding,
                            top = TimerBarVerticalPadding,
                            bottom = TimerBarVerticalPadding
                        ),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TimerReadout(
                        timeText = timeText,
                        description = description,
                        color = scheme.onTertiaryContainer
                    )
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        DoneButton(onDone)
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = TimerBarMinHeight)
                        .padding(
                            start = 16.dp,
                            end = TimerActionEndPadding,
                            top = TimerBarVerticalPadding,
                            bottom = TimerBarVerticalPadding
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TimerReadout(
                        timeText = timeText,
                        description = description,
                        color = scheme.onTertiaryContainer
                    )
                    DoneButton(onDone)
                }
            }
        }
    }
}

@Composable
private fun DoneButton(onDone: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    IronLogPrimaryButton(
        text = "Done",
        onClick = {
            haptic.perform(TouchRole.TICK)
            onDone()
        },
        height = TimerActionHeight,
        shape = PillShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = scheme.tertiary,
            contentColor = scheme.onTertiary
        ),
        contentPadding = PaddingValues(horizontal = 20.dp),
        modifier = Modifier.semantics { contentDescription = "Dismiss rest timer" }
    )
}

@Composable
private fun RestPresetButton(
    selectedText: String,
    selectedDuration: Int,
    buttonShape: Shape,
    presetMenuOpen: Boolean,
    onPresetMenuOpenChange: (Boolean) -> Unit,
    onPresetSelected: (Int) -> Unit,
    onQuickAdjust: ((Int) -> Unit)? = null
) {
    Box {
        RestTimerActionButton(
            text = "$selectedText ▾",
            shape = buttonShape,
            horizontalPadding = 12.dp,
            contentLabel = "Change rest interval, $selectedText",
            onClick = { onPresetMenuOpenChange(true) }
        )
        // Anchor button sits 8dp inside the bar, so -16dp lifts the menu about 8dp clear of the bar's top edge.
        IronLogRestDurationMenu(
            expanded = presetMenuOpen,
            onDismissRequest = { onPresetMenuOpenChange(false) },
            selectedSeconds = selectedDuration,
            onSelect = onPresetSelected,
            offset = DpOffset(0.dp, (-16).dp),
            showQuickAdjust = onQuickAdjust != null,
            onQuickAdjust = onQuickAdjust
        )
    }
}

@Composable
private fun RestTimerSecondaryActions(
    addThirtyShape: Shape,
    onAdd30: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
    arrangement: Arrangement.Horizontal = Arrangement.spacedBy(8.dp)
) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = modifier,
        horizontalArrangement = arrangement,
        verticalAlignment = Alignment.CenterVertically
    ) {
        RestTimerActionButton(
            text = "+30",
            shape = addThirtyShape,
            horizontalPadding = 12.dp,
            contentLabel = "Add 30 seconds",
            onClick = { haptic.perform(TouchRole.TICK); onAdd30() }
        )
        IronLogTertiaryButton(
            text = "Skip",
            onClick = { haptic.perform(TouchRole.TICK); onSkip() },
            height = TimerActionHeight,
            shape = PillShape,
            border = null,
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            ),
            contentPadding = PaddingValues(horizontal = 12.dp),
            modifier = Modifier
                .widthIn(min = 48.dp)
                .semantics { contentDescription = "Skip rest" }
        )
    }
}

@Composable
private fun RestTimerActions(
    selectedText: String,
    selectedDuration: Int,
    presetMenuOpen: Boolean,
    onPresetMenuOpenChange: (Boolean) -> Unit,
    onPresetSelected: (Int) -> Unit,
    onQuickAdjust: ((Int) -> Unit)?,
    onAdd30: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
    arrangement: Arrangement.Horizontal = Arrangement.spacedBy(4.dp)
) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = modifier,
        horizontalArrangement = arrangement,
        verticalAlignment = Alignment.CenterVertically
    ) {
        RestPresetButton(
            selectedText = selectedText,
            selectedDuration = selectedDuration,
            buttonShape = timerActionShape(roundStart = true, roundEnd = false),
            presetMenuOpen = presetMenuOpen,
            onPresetMenuOpenChange = onPresetMenuOpenChange,
            onPresetSelected = onPresetSelected,
            onQuickAdjust = onQuickAdjust
        )
        RestTimerActionButton(
            text = "+30",
            shape = timerActionShape(roundStart = false, roundEnd = true),
            horizontalPadding = 12.dp,
            contentLabel = "Add 30 seconds",
            onClick = { haptic.perform(TouchRole.TICK); onAdd30() }
        )
        Spacer(Modifier.width(8.dp))
        IronLogTertiaryButton(
            text = "Skip",
            onClick = { haptic.perform(TouchRole.TICK); onSkip() },
            height = TimerActionHeight,
            shape = PillShape,
            border = null,
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            ),
            contentPadding = PaddingValues(horizontal = 12.dp),
            modifier = Modifier
                .widthIn(min = 48.dp)
                .semantics { contentDescription = "Skip rest" }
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
    IronLogTertiaryButton(
        text = text,
        onClick = onClick,
        height = TimerActionHeight,
        shape = shape,
        border = null,
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ),
        contentPadding = PaddingValues(horizontal = horizontalPadding),
        modifier = Modifier.semantics { contentLabel?.let { this.contentDescription = it } }
    )
}

internal fun timerActionShape(roundStart: Boolean, roundEnd: Boolean): Shape {
    val clusterStart = ActionShape.topStart
    val pillEnd = clusterStart
    val inner = IronLogCompactShape.topStart
    return RoundedCornerShape(
        topStart = if (roundStart) clusterStart else inner,
        bottomStart = if (roundStart) clusterStart else inner,
        topEnd = if (roundEnd) pillEnd else inner,
        bottomEnd = if (roundEnd) pillEnd else inner
    )
}

private const val PulseHalfPeriodMs = 500

// Faint pulse for the last three seconds; the number itself never pulses.
internal fun shouldPulse(secondsRemaining: Int): Boolean = secondsRemaining in 1..3

// Progress 0..1 from remaining milliseconds and total duration, clamped so expiry gives 1.
internal fun smoothElapsed(totalSeconds: Int, remainingMs: Long): Float {
    if (totalSeconds <= 0) return 0f
    val totalMs = totalSeconds * 1000f
    return ((totalMs - remainingMs) / totalMs).coerceIn(0f, 1f)
}

internal fun shouldUpdateProgress(current: Float, next: Float): Boolean =
    abs(next - current) >= RestTimerProgressMinDelta

// 10 Hz polling from the timer deadline; avoids 120 Hz frame work and animation-scale drift.
@Composable
internal fun rememberFrameProgress(
    tickProgress: Float,
    totalSeconds: Int,
    remainingMs: (() -> Long)?,
    motion: Boolean
): State<Float> {
    val active = motion && remainingMs != null
    val progress = remember { mutableFloatStateOf(tickProgress) }
    val total by rememberUpdatedState(totalSeconds)
    val source by rememberUpdatedState(remainingMs)
    SideEffect {
        if (!active && progress.floatValue != tickProgress) {
            progress.floatValue = tickProgress
        }
    }
    LaunchedEffect(active) {
        while (active) {
            source?.let {
                val next = smoothElapsed(total, it())
                if (shouldUpdateProgress(progress.floatValue, next)) {
                    progress.floatValue = next
                }
            }
            delay(RestTimerPollIntervalMs)
        }
    }
    return progress
}

@Composable
private fun rememberPulseAlpha(pulse: Boolean): State<Float>? =
    if (pulse) {
        rememberInfiniteTransition(label = "restPulse").animateFloat(
            initialValue = 1f,
            targetValue = 0.65f,
            animationSpec = infiniteRepeatable(
                tween(durationMillis = PulseHalfPeriodMs, easing = LinearEasing),
                RepeatMode.Reverse
            ),
            label = "restPulseAlpha"
        )
    } else null

@Composable
private fun RestTimerBackgroundFill(
    progressState: State<Float>,
    pulse: Boolean,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current ?: isSystemInDarkTheme()
    val pulseAlphaState = rememberPulseAlpha(pulse)
    val baseAlpha = if (isDark) RestFillAlphaDark else RestFillAlphaLight
    val fillColor = MaterialTheme.colorScheme.primary
    Box(
        modifier = modifier.drawBehind {
            val fraction = progressState.value.coerceIn(0f, 1f)
            if (fraction <= 0f) return@drawBehind
            val fillWidth = size.width * fraction
            val alpha = baseAlpha * (pulseAlphaState?.value ?: 1f)
            drawRect(
                color = fillColor.copy(alpha = alpha),
                topLeft = Offset.Zero,
                size = Size(fillWidth, size.height)
            )
        }
    )
}

@Composable
private fun RestTimerHorizontalTrack(
    progressState: State<Float>,
    pulse: Boolean,
    modifier: Modifier = Modifier
) {
    val pulseAlphaState = rememberPulseAlpha(pulse)
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .height(4.dp)
            .clip(PillShape)
            .background(scheme.surfaceContainerHighest)
            .drawBehind {
                val fraction = progressState.value.coerceIn(0f, 1f)
                if (fraction <= 0f) return@drawBehind
                val alpha = pulseAlphaState?.value ?: 1f
                drawRect(
                    color = scheme.primary.copy(alpha = alpha),
                    topLeft = Offset.Zero,
                    size = Size(size.width * fraction, size.height)
                )
            }
    )
}
