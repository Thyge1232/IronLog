package com.example.ironlog.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Minus
import com.composables.icons.lucide.Plus
import com.example.ironlog.ui.theme.ControlOutline
import com.example.ironlog.ui.theme.LocalIsDarkTheme
import com.example.ironlog.ui.theme.PillShape
import com.example.ironlog.ui.theme.PressedStateAlpha
import com.example.ironlog.ui.theme.SpatialFastSpring
import com.example.ironlog.ui.theme.TouchRole
import com.example.ironlog.ui.theme.motionEnabled
import com.example.ironlog.ui.theme.perform
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

// Value box floor. At 1.0 the value holds a fixed 40dp; from 2.0 it grows with the text, so the value keeps room beside the two 48dp buttons.
private val StepperValueMinWidth = 40.dp
private const val StepperValueGrowFontScale = 2.0f
private const val StepperPressedScale = 0.92f
private val StepperLabelSpacing = 8.dp

// The one stepper: frameless tonal pill buttons with 48 dp touch area on a 16 dp card surface.
@Composable
internal fun IndustrialStepperCard(
    label: String,
    value: String,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    modifier: Modifier = Modifier,
    decreaseEnabled: Boolean = true,
    increaseEnabled: Boolean = true,
    repeatable: Boolean = true
) {
    val fontScale = LocalDensity.current.fontScale
    val valueMinWidth =
        if (fontScale >= StepperValueGrowFontScale) StepperValueMinWidth * fontScale else StepperValueMinWidth
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.large,
        modifier = modifier
    ) {
        // Label on its own line: three-across breaks the half-width Reps/Backoffs pair in CustomProgressionBottomSheet.
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                // Labels carry no blue; action blue is reserved for pressable surfaces.
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight(650),
                maxLines = 1,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(StepperLabelSpacing))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                IndustrialStepperButton(
                    Lucide.Minus, onDecrease,
                    Modifier, decreaseEnabled, repeatable,
                    label = "Decrease $label"
                )
                Text(
                    value,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight(650)),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    // The floor keeps the value fixed at 1.0 and grows at large text; fill=false lets it shrink in a row too narrow for 2×48dp + the value box.
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .widthIn(min = valueMinWidth)
                )
                IndustrialStepperButton(
                    Lucide.Plus, onIncrease,
                    Modifier, increaseEnabled, repeatable,
                    label = "Increase $label"
                )
            }
        }
    }
}

// Press tone on stepper buttons: primary tint with ≥4.5:1 icon contrast in both themes.
@Composable
internal fun pressedStateTone(): Color =
    MaterialTheme.colorScheme.primary.copy(alpha = PressedStateAlpha)

// Rest surface: tonal surfaceBright in a card, surfaceContainerHigh when standalone in the light theme.
@Composable
internal fun industrialStepperContainerColor(standalone: Boolean = false): Color {
    val isDark = LocalIsDarkTheme.current ?: isSystemInDarkTheme()
    return if (standalone && !isDark) MaterialTheme.colorScheme.surfaceContainerHigh
    else MaterialTheme.colorScheme.surfaceBright
}

// A disabled button has no fill; the icon must still measure ≥ 3:1 against the card.
@Composable
internal fun industrialStepperButtonContainer(
    enabled: Boolean,
    standalone: Boolean = false
): Color =
    if (enabled) industrialStepperContainerColor(standalone = standalone) else Color.Transparent

@Composable
internal fun industrialStepperButtonBorder(enabled: Boolean, standalone: Boolean): BorderStroke? =
    if (!standalone) null
    else BorderStroke(
        1.dp,
        if (enabled) ControlOutline else MaterialTheme.colorScheme.outlineVariant
    )

// 50 % onSurface: measured ≥ 3:1 against surfaceVariant in both themes.
@Composable
internal fun industrialStepperIconTint(enabled: Boolean): Color =
    if (enabled) MaterialTheme.colorScheme.onSurface
    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)

// [label] is required: the icon is the only content of a clickable surface, so without it TalkBack announces "button" alone; `contentDescription = null` on the Icon.
@Composable
internal fun IndustrialStepperButton(
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    repeatable: Boolean = false,
    label: String,
    shape: Shape = PillShape,
    standalone: Boolean = false
) {
    // size(48.dp), not height(48.dp): the icon shrinks here, not the target the thumb must hit.
    val containerColor = industrialStepperButtonContainer(enabled, standalone = standalone)
    val border = industrialStepperButtonBorder(enabled, standalone = standalone)
    val tint = industrialStepperIconTint(enabled)
    // Alias: `androidx.compose.ui.semantics.onClick` is also in scope inside the semantics block below, so the parameter cannot keep that name.
    val step = onClick
    if (repeatable) {
        RepeatablePressBox(
            onStep = step,
            enabled = enabled,
            pressedShape = shape,
            modifier = modifier
                .size(48.dp)
                .background(containerColor, shape)
                .then(if (border != null) Modifier.border(border, shape) else Modifier)
                .semantics {
                    role = Role.Button
                    contentDescription = label
                    // M3's disabled() only reaches the Surface branch below; this branch has its own pointer loop and must set the state itself.
                    if (!enabled) disabled()
                    // The pointer loop takes the tap, so M3 never adds a click action; without it TalkBack announces a button it cannot operate.
                    if (enabled) onClick(label = label) { step(); true }
                }
        ) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(24.dp))
        }
    } else {
        // The non-repeating branch goes through Surface(onClick), so it has always had M3's ripple. It has never had a haptic, which made the two branches of the identical control feel different with no discoverable reason.
        val haptic = LocalHapticFeedback.current
        val interactionSource = remember { MutableInteractionSource() }
        val pressed by interactionSource.collectIsPressedAsState()
        val motionOn = motionEnabled()
        val pressScale by animateFloatAsState(
            targetValue = if (pressed && motionOn) StepperPressedScale else 1f,
            animationSpec = SpatialFastSpring,
            label = "stepperPressScale"
        )
        Surface(
            onClick = {
                haptic.perform(TouchRole.TICK)
                step()
            },
            enabled = enabled,
            interactionSource = interactionSource,
            shape = shape,
            color = containerColor,
            border = border,
            modifier = modifier
                .size(48.dp)
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                }
                .semantics { contentDescription = label }
        ) {
            Box(
                modifier = Modifier.background(
                    if (pressed) pressedStateTone() else Color.Transparent,
                    shape
                ),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = tint, modifier = Modifier.size(24.dp))
            }
        }
    }
}

// Step on release; a hold repeats after 400ms and every 90ms. Feedback: press highlight, first step TICK, later holds TICK_REPEAT, REJECT on a disabled press.
@Composable
internal fun RepeatablePressBox(
    onStep: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    initialDelayMs: Long = 400L,
    repeatDelayMs: Long = 90L,
    contentAlignment: Alignment = Alignment.Center,
    // Press-highlight shape: the caller's button shape, `PillShape` when unset.
    pressedShape: Shape? = null,
    content: @Composable BoxScope.() -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    val currentOnStep by rememberUpdatedState(onStep)
    val haptic = LocalHapticFeedback.current
    val shape = pressedShape ?: PillShape
    val motionOn = motionEnabled()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && motionOn) StepperPressedScale else 1f,
        animationSpec = SpatialFastSpring,
        label = "repeatablePressScale"
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            // Applied unconditionally with a transparent colour rather than wrapped in an if, so the modifier chain keeps its identity across the press.
            .background(
                if (pressed) pressedStateTone()
                else Color.Transparent,
                shape
            )
            .pointerInput(enabled, initialDelayMs, repeatDelayMs) {
                coroutineScope {
                    val repeatScope = this
                    awaitEachGesture {
                        var repeated = false
                        // Started by the gesture itself: a loop that waits for a recomposition would not repeat a hold until the frame after the press.
                        val repeats = repeatScope.launch(start = CoroutineStart.LAZY) {
                            delay(initialDelayMs)
                            var first = true
                            while (isActive) {
                                repeated = true
                                currentOnStep()
                                haptic.perform(if (first) TouchRole.TICK else TouchRole.TICK_REPEAT)
                                first = false
                                delay(repeatDelayMs)
                            }
                        }
                        try {
                            awaitFirstDown(requireUnconsumed = false)
                            if (!enabled) {
                                haptic.perform(TouchRole.REJECT)
                                waitForUpOrCancellation()
                                return@awaitEachGesture
                            }
                            pressed = true
                            repeats.start()
                            val up = waitForUpOrCancellation()
                            repeats.cancel()
                            if (up != null && !repeated) {
                                currentOnStep()
                                haptic.perform(TouchRole.TICK)
                            }
                        } finally {
                            // finally, not a line after the await: a key change on pointerInput (e.g. the button turning disabled mid-press) cancels this coroutine, and a loop left running would keep stepping.
                            repeats.cancel()
                            pressed = false
                        }
                    }
                }
            },
        contentAlignment = contentAlignment
    ) {
        content()
    }
}