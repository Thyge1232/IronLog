package com.example.mymenuapp.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.forEachGesture
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.ui.theme.CardHairline
import com.example.mymenuapp.ui.theme.DataFontFamily
import com.example.mymenuapp.ui.theme.PressedStateAlpha
import com.example.mymenuapp.ui.theme.TextBlue
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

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
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, CardHairline),
        modifier = modifier
    ) {
        // Label on its own line, then the controls centred beneath it. The first attempt put
        // all three on ONE line, which reads better at full width and breaks at half: two of the
        // three call sites are the Reps/Backoffs pair sitting side by side in
        // CustomProgressionBottomSheet, where the label got whatever survived 48 + 36 + 48dp and
        // wrapped to "Rep / s" and "Bac / kof / fs". Stacking was never the problem with the old
        // card — the two filled half-width slabs were, and those are what is actually gone.
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                // P15 residue: this card kicker was missed when the seven screen-level ones
                // moved to TextBlue, because that sweep searched ui/screens/ and this lives in
                // ui/components/. Same role, same colour.
                color = TextBlue,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                IndustrialStepperButton(
                    Icons.Default.Remove, onDecrease,
                    Modifier, decreaseEnabled, repeatable,
                    label = "Decrease $label"
                )
                Text(
                    value,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = DataFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    textAlign = TextAlign.Center,
                    // Fixed so the value cannot shift the buttons as it gains a digit.
                    modifier = Modifier.width(40.dp)
                )
                IndustrialStepperButton(
                    Icons.Default.Add, onIncrease,
                    Modifier, increaseEnabled, repeatable,
                    label = "Increase $label"
                )
            }
        }
    }
}

/**
 * [label] is required, not optional: the icon is the ONLY content of a clickable surface, so
 * without it TalkBack announces "button" and nothing else. Passing `contentDescription = null`
 * on the Icon is correct — the description belongs on the clickable, which is what a screen
 * reader focuses; putting it on the child would nest two announcements. See P24.
 */
@Composable
private fun IndustrialStepperButton(
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    repeatable: Boolean = false,
    label: String
) {
    // Unfilled. The filled slab was what made this control shout, but the slab was also what
    // gave it width: it used to arrive carrying weight(1f) from a full-width Row. Dropping the
    // fill without restoring a width left a 24dp icon as the whole target. size(48.dp), not
    // height(48.dp) — the visual is what shrinks here, not the thing the thumb has to hit.
    val containerColor = Color.Transparent
    val tint = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant
    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
    if (repeatable) {
        RepeatablePressBox(
            onStep = onClick,
            enabled = enabled,
            modifier = modifier
                .size(48.dp)
                .background(containerColor, MaterialTheme.shapes.medium)
                .semantics {
                    role = Role.Button
                    contentDescription = label
                }
        ) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(24.dp))
        }
    } else {
        // The non-repeating branch goes through `Surface(onClick)`, so it has always had M3's
        // ripple. It has never had a haptic — which made the two branches of the SAME control
        // feel different for no reason a lifter could discover.
        val haptic = LocalHapticFeedback.current
        Surface(
            onClick = {
                haptic.perform(TouchRole.TICK)
                onClick()
            },
            enabled = enabled,
            shape = MaterialTheme.shapes.medium,
            color = containerColor,
            modifier = modifier
                .size(48.dp)
                .semantics { contentDescription = label }
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = tint, modifier = Modifier.size(24.dp))
            }
        }
    }
}

// PB-1 SSOT: hold-to-repeat (400ms initial / 90ms repeat). Structured concurrency:
// finger-up → pressed=false (LaunchedEffect key skifter → while-loop cancelles);
// sheet-dismiss → coroutine cancelles → finally sætter pressed=false.
//
// This box drives the +/- controls the lifter touches more than anything except the numpad, and
// until now it acknowledged a press in NO channel at all. It is built on a raw `pointerInput`
// rather than `clickable`, and `pointerInput` brings no `indication` with it — so unlike the
// non-repeating branch of [IndustrialStepperButton], which gets M3's ripple from `Surface`,
// this one drew nothing on press and vibrated nothing. Its container is `Color.Transparent`
// (see the note above [IndustrialStepperButton]), so there was no fill to darken either. A tap
// that changes the number LOOKS identical to a tap that missed the 48dp target.
//
// Three channels now answer, and they answer different questions:
//   - the highlight says "this control received your finger" (down, before anything happens)
//   - TICK / TICK_REPEAT say "and it moved the value" (per step, once per actual onStep)
//   - REJECT says "received, and declined" — the case that had no expression at all
//
// REJECT on a disabled press is a judgement call and worth stating: the icon is already dimmed
// to 0.38 alpha, so the control does declare itself unavailable. But a lifter mid-set is not
// reading alpha values at arm's length, and "did my tap land?" is exactly the question the
// dimming does not answer. Flip it to silence here if it proves noisy — one place, one line.
@Composable
internal fun RepeatablePressBox(
    onStep: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    initialDelayMs: Long = 400L,
    repeatDelayMs: Long = 90L,
    contentAlignment: Alignment = Alignment.Center,
    /**
     * Shape of the press highlight. Defaults to `shapes.medium`, which matches the background
     * [IndustrialStepperButton] already draws under its icon. The muscle-target sheet's pair sit
     * inside a `RoundedCornerShape(50)` pill and pass `CircleShape` so the highlight follows the
     * container it is drawn in rather than cutting a rounded square out of a pill.
     */
    pressedShape: Shape? = null,
    content: @Composable BoxScope.() -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    val currentOnStep by rememberUpdatedState(onStep)
    val haptic = LocalHapticFeedback.current
    val shape = pressedShape ?: MaterialTheme.shapes.medium

    LaunchedEffect(pressed) {
        if (!pressed) return@LaunchedEffect
        currentOnStep()
        // The first step of a hold is a full TICK; the ones inside the 90ms loop are not. At
        // that interval a full tick eleven times a second stops being a series of ticks and
        // becomes a buzz, which is why the platform has a separate lighter constant for it.
        haptic.perform(TouchRole.TICK)
        delay(initialDelayMs)
        while (isActive && pressed) {
            currentOnStep()
            haptic.perform(TouchRole.TICK_REPEAT)
            delay(repeatDelayMs)
        }
    }
    Box(
        modifier = modifier
            // Applied unconditionally with a transparent colour rather than wrapped in an `if`,
            // so the modifier chain keeps its identity across the press and Compose animates
            // nothing it does not have to.
            .background(
                if (pressed) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = PressedStateAlpha)
                else Color.Transparent,
                shape
            )
            .pointerInput(enabled) {
                forEachGesture {
                    awaitPointerEventScope {
                        awaitFirstDown(requireUnconsumed = false)
                        if (!enabled) {
                            haptic.perform(TouchRole.REJECT)
                            waitForUpOrCancellation()
                            return@awaitPointerEventScope
                        }
                        pressed = true
                        try {
                            waitForUpOrCancellation()
                        } finally {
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