package com.example.mymenuapp.nav

import android.os.SystemClock
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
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
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Minus
import com.composables.icons.lucide.Plus
import com.example.mymenuapp.domain.TimerManager
import com.example.mymenuapp.ui.components.IndustrialStepperButton
import com.example.mymenuapp.ui.components.IronLogOverflowMenu
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IronLogTertiaryButton
import com.example.mymenuapp.ui.components.RestTimePresets
import com.example.mymenuapp.ui.components.formatRestTime
import com.example.mymenuapp.ui.theme.ActionShape
import com.example.mymenuapp.ui.theme.IronLogCompactShape
import com.example.mymenuapp.ui.theme.IronLogTimerValue
import com.example.mymenuapp.ui.theme.LocalIsDarkTheme
import com.example.mymenuapp.ui.theme.PillShape
import com.example.mymenuapp.ui.theme.PrimaryActionHeight
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.TimerBarShape
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.motionEnabled
import com.example.mymenuapp.ui.theme.perform
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** DS-014: baren findes kun ved mindst ét logget sæt; der er ingen "log a set first"-tilstand. */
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

/** UX-006: tonal indtil alle sæt er logget; først da bærer afslutningen den fulde primærflade. */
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

// Under denne skala kan tiden og handlingerne dele række; derover klipper "Skip" (#86c).
private const val TimerBarActionStackScale = 1.5f

/** UX-004: baren bliver stående efter 0:00 og tæller op i dette vindue. */
internal const val RestDoneWindowSeconds = 180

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

@Composable
internal fun TopBarTimerPill(
    timerManager: TimerManager,
    isNumpadOpen: Boolean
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
        TimerPillBadge(seconds)
    }
}

@Composable
internal fun TimerPillBadge(secondsRemaining: Int) {
    Surface(
        shape = PillShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.padding(end = 4.dp)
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
    doneSecondsAgo: Int? = null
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
    // +30 pressed half a minute into a rest leaves exactly the preset on the clock, which looks
    // like a restart. Remember our own tap so the reset below cannot take the added time back.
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
                RestTimerBackgroundFill(
                    progressState = smoothProgress,
                    pulse = motion && shouldPulse(secondsRemaining),
                    modifier = Modifier.matchParentSize()
                )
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
                            onClick = { presetMenuOpen = true }
                        )
                        RestTimerActions(
                            selectedText = selectedText,
                            selectedDuration = selectedDuration,
                            presetMenuOpen = presetMenuOpen,
                            onPresetMenuOpenChange = { presetMenuOpen = it },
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
                            onAdd30 = addThirty,
                            onSkip = onSkip
                        )
                    }
                }
            }
        }
    }
}

/** Kun tiden; ejeren afviste "Rest"-labelen (#89). DS-007: aflæsningen er `onSurface`; tap åbner presets (UX-04). */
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

/** DS-007: primærfarven betyder "tryk her"; aflæsningen er et tal og bærer tekstfarven. */
internal fun timerReadoutColor(scheme: ColorScheme): Color = scheme.onSurface

// Knapperne (56dp, DESIGN.md:271) sidder 8dp inde i en 72dp-pille; ellers klipper pillens hjørner "Skip".
private val TimerActionHeight = PrimaryActionHeight
private val TimerBarVerticalPadding = 8.dp
private val TimerBarMinHeight = TimerActionHeight + TimerBarVerticalPadding * 2
private val TimerActionEndPadding = 8.dp
private const val RestFillAlphaLight = 0.12f
private const val RestFillAlphaDark = 0.14f
private const val CustomRestMinSeconds = 15
private const val CustomRestMaxSeconds = 600
private const val CustomRestStepSeconds = 15

/** UX-003: én fast bundplads; hvilebaren, "færdig"-baren og afslut-baren skifter med crossfade i samme højde. */
internal val WorkoutBottomSlotHeight = TimerBarMinHeight + TimerBarVerticalPadding

/** UX-004/UX-04 (#144.5): tydeligt grønt "klar til løft"-skift ved overtid med blød tertiaryContainer og klar Done-CTA. */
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
private fun RestTimerActions(
    selectedText: String,
    selectedDuration: Int,
    presetMenuOpen: Boolean,
    onPresetMenuOpenChange: (Boolean) -> Unit,
    onPresetSelected: (Int) -> Unit,
    onAdd30: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
    arrangement: Arrangement.Horizontal = Arrangement.spacedBy(4.dp)
) {
    val haptic = LocalHapticFeedback.current
    var customExpanded by remember { mutableStateOf(false) }
    var customSeconds by remember(selectedDuration) {
        mutableIntStateOf(selectedDuration.coerceIn(CustomRestMinSeconds, CustomRestMaxSeconds))
    }

    Row(
        modifier = modifier,
        horizontalArrangement = arrangement,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box {
            RestTimerActionButton(
                text = "$selectedText ▾",
                shape = timerActionShape(roundStart = true, roundEnd = false),
                horizontalPadding = 12.dp,
                contentLabel = "Change rest interval, $selectedText",
                onClick = { onPresetMenuOpenChange(true) }
            )
            // Anchor-knappen sidder 8dp inde i baren, så -16dp løfter menuen ~8dp fri af barens overkant.
            IronLogOverflowMenu(
                expanded = presetMenuOpen,
                onDismissRequest = {
                    customExpanded = false
                    onPresetMenuOpenChange(false)
                },
                offset = DpOffset(0.dp, (-16).dp)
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
                            customExpanded = false
                            onPresetMenuOpenChange(false)
                        }
                    )
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                val isCustomSelected = selectedDuration !in RestTimePresets
                if (!customExpanded) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = if (isCustomSelected) "Custom (${formatRestTime(selectedDuration)})" else "Custom",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isCustomSelected) FontWeight(650) else FontWeight.Normal
                            )
                        },
                        trailingIcon = if (isCustomSelected) {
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
                            customSeconds = selectedDuration.coerceIn(CustomRestMinSeconds, CustomRestMaxSeconds)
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
                            label = "Decrease custom rest"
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
                            label = "Increase custom rest"
                        )
                        IronLogPrimaryButton(
                            text = "Set",
                            onClick = {
                                haptic.perform(TouchRole.COMMIT)
                                onPresetSelected(customSeconds)
                                customExpanded = false
                                onPresetMenuOpenChange(false)
                            },
                            height = SecondaryActionHeight,
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        )
                    }
                }
            }
        }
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

/** Svag puls de sidste tre sekunder; selve tallet pulserer aldrig. */
internal fun shouldPulse(secondsRemaining: Int): Boolean = secondsRemaining in 1..3

/** Fremdrift 0..1 ud fra resterende millisekunder og samlet varighed; klemmes, så udløbet giver 1. */
internal fun smoothElapsed(totalSeconds: Int, remainingMs: Long): Float {
    if (totalSeconds <= 0) return 0f
    val totalMs = totalSeconds * 1000f
    return ((totalMs - remainingMs) / totalMs).coerceIn(0f, 1f)
}

/** Pr. frame ud fra timerens deadline. Uden bevægelse eller [remainingMs] bruges tick-værdien. */
@Composable
private fun rememberFrameProgress(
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
            withFrameMillis { source?.let { progress.floatValue = smoothElapsed(total, it()) } }
        }
    }
    return progress
}

@Composable
private fun RestTimerBackgroundFill(
    progressState: State<Float>,
    pulse: Boolean,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current ?: isSystemInDarkTheme()
    val pulseAlphaState: State<Float>? = if (pulse) {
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
    val baseAlpha = if (isDark) RestFillAlphaDark else RestFillAlphaLight
    val fillColor = MaterialTheme.colorScheme.primary
    Box(
        modifier = modifier.drawBehind {
            val fraction = progressState.value.coerceIn(0f, 1f)
            if (fraction <= 0f) return@drawBehind
            val fillWidth = size.width * fraction
            val alpha = baseAlpha * (pulseAlphaState?.value ?: 1f)
            drawRoundRect(
                color = fillColor.copy(alpha = alpha),
                topLeft = Offset.Zero,
                size = Size(fillWidth, size.height),
                cornerRadius = CornerRadius(16.dp.toPx())
            )
        }
    )
}
