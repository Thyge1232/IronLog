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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.ui.theme.CardHairline
import com.example.mymenuapp.ui.theme.DataFontFamily
import com.example.mymenuapp.ui.theme.TextBlue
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
                        fontWeight = FontWeight.Bold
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
        Surface(
            onClick = onClick,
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
@Composable
internal fun RepeatablePressBox(
    onStep: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    initialDelayMs: Long = 400L,
    repeatDelayMs: Long = 90L,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    val currentOnStep by rememberUpdatedState(onStep)
    LaunchedEffect(pressed) {
        if (!pressed) return@LaunchedEffect
        currentOnStep()
        delay(initialDelayMs)
        while (isActive && pressed) {
            currentOnStep()
            delay(repeatDelayMs)
        }
    }
    Box(
        modifier = modifier.pointerInput(enabled) {
            if (!enabled) return@pointerInput
            forEachGesture {
                awaitPointerEventScope {
                    awaitFirstDown(requireUnconsumed = false)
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