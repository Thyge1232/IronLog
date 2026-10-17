
package com.example.mymenuapp.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.ui.theme.DataFontFamily
import com.example.mymenuapp.ui.theme.IronLogCellValue
import com.example.mymenuapp.ui.theme.PrimaryActionHeight
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform

/** UI2-#13: tastens rolle, ikke dens farve. Kontrast sikres pr. rolle. */
enum class NumpadKeyRole { DIGIT, BACKSPACE, STEP, NEXT, DONE }

/** LX6: 4 [PrimaryActionHeight] rækker + gaps, så overlays reserverer plads. */
private val NumpadKeyGap = 8.dp
val NumpadHeight: Dp = PrimaryActionHeight * 4 + NumpadKeyGap * 3 + NumpadKeyGap * 2

/** LX25: højde på echo strip, reserveres oven på [NumpadHeight]. */
val NumpadEchoHeight: Dp = 36.dp

@Immutable
data class NumpadConfig(
    val decimalSeparatorEnabled: Boolean = true,
    val contextStepAdd: String? = null,
    val contextStepSub: String? = null,
    /** Hvad der redigeres ("KG", "REPS", "RPE"). null skjuler strippen. */
    val echoLabel: String? = null,
    /** The value as typed so far. Shown at the pad's own scale, not the cell's. */
    val echoValue: String? = null,
    /** Hvilken celle der tastes i ("Bench Press · Set 2"). */
    val echoContext: String? = null,
    val showNextButton: Boolean = true,
    val showDoneButton: Boolean = true,
    val onKeyPress: (String) -> Unit,
    val onBackspace: () -> Unit,
    val onContextAdd: (() -> Unit)? = null,
    val onContextSub: (() -> Unit)? = null,
    val onNext: (() -> Unit)? = null,
    val onDone: (() -> Unit)? = null
)



@Composable
fun CustomNumpad(
    config: NumpadConfig,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shadowElevation = 12.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
        if (config.echoLabel != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(NumpadEchoHeight)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = config.echoLabel,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    // An empty string means the first keystroke has not landed yet. An em dash
                    // says "nothing typed" without the strip changing height under the thumb.
                    text = config.echoValue?.ifEmpty { "—" } ?: "—",
                    style = IronLogCellValue,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                if (config.echoContext != null) {
                    Text(
                        text = config.echoContext,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            Column(
                modifier = Modifier.weight(0.75f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                for (row in listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"))) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { digit ->
                            NumpadButton(text = digit, modifier = Modifier.weight(1f)) {
                                config.onKeyPress(digit)
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumpadButton(
                        text = if (config.decimalSeparatorEnabled) "." else "",
                        modifier = Modifier.weight(1f),
                        enabled = config.decimalSeparatorEnabled
                    ) { config.onKeyPress(".") }
                    NumpadButton(text = "0", modifier = Modifier.weight(1f)) { config.onKeyPress("0") }
                    NumpadButton(
                        text = "⌫",
                        modifier = Modifier.weight(1f),
                        role = NumpadKeyRole.BACKSPACE,
                        contentLabel = "Backspace"
                    ) { config.onBackspace() }
                }
            }


            Column(
                modifier = Modifier.weight(0.25f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (config.contextStepAdd != null) {
                    NumpadButton(
                        text = config.contextStepAdd,
                        modifier = Modifier.fillMaxWidth().height(PrimaryActionHeight),
                        role = NumpadKeyRole.STEP
                    ) { config.onContextAdd?.invoke() }
                }
                if (config.contextStepSub != null) {
                    NumpadButton(
                        text = config.contextStepSub,
                        modifier = Modifier.fillMaxWidth().height(PrimaryActionHeight),
                        role = NumpadKeyRole.STEP
                    ) { config.onContextSub?.invoke() }
                }
                if (config.showNextButton) {
                    NumpadButton(
                        text = "NEXT",
                        modifier = Modifier.fillMaxWidth().height(PrimaryActionHeight),
                        role = NumpadKeyRole.NEXT
                    ) { config.onNext?.invoke() }
                }
                if (config.showDoneButton) {
                    NumpadButton(
                        text = "DONE",
                        modifier = Modifier.fillMaxWidth().height(PrimaryActionHeight),
                        role = NumpadKeyRole.DONE
                    ) { config.onDone?.invoke() }
                }
            }
        }
        }
    }
}


/** UI2-#13: container og indhold kommer altid parvis fra rollen. */
private data class NumpadKeyColors(val container: Color, val content: Color, val border: Color?)

/** Tonale flader uden kasserammer for renere overflade. */
@Composable
private fun numpadKeyColors(role: NumpadKeyRole): NumpadKeyColors {
    val scheme = MaterialTheme.colorScheme
    return when (role) {
        NumpadKeyRole.DIGIT -> NumpadKeyColors(scheme.surfaceContainerHigh, scheme.onSurface, null)
        NumpadKeyRole.BACKSPACE ->
            NumpadKeyColors(scheme.surfaceContainerHighest, scheme.onSurfaceVariant, null)
        NumpadKeyRole.STEP ->
            NumpadKeyColors(scheme.surfaceContainerHighest, scheme.onSurfaceVariant, null)
        NumpadKeyRole.NEXT ->
            NumpadKeyColors(scheme.primaryContainer, scheme.onPrimaryContainer, null)
        NumpadKeyRole.DONE -> NumpadKeyColors(scheme.primary, scheme.onPrimary, null)
    }
}

/** Haptisk feedback pr. tast-rolle jf. [TouchRole]. */
private val NumpadKeyRole.touchRole: TouchRole
    get() = when (this) {
        NumpadKeyRole.DIGIT, NumpadKeyRole.BACKSPACE -> TouchRole.KEY
        NumpadKeyRole.STEP -> TouchRole.TICK
        NumpadKeyRole.NEXT, NumpadKeyRole.DONE -> TouchRole.COMMIT
    }

@Composable
private fun NumpadButton(
    text: String,
    modifier: Modifier = Modifier,
    role: NumpadKeyRole = NumpadKeyRole.DIGIT,
    enabled: Boolean = true,
    /** P25: ContentDescription for taster som ⌫ der ikke er selvforklarende tekst. */
    contentLabel: String? = null,
    onClick: () -> Unit
) {
    val colors = numpadKeyColors(role)
    val haptic = LocalHapticFeedback.current

    Surface(
        onClick = {
            haptic.perform(role.touchRole)
            onClick()
        },
        modifier = modifier
            .height(PrimaryActionHeight)
            .then(
                if (contentLabel != null) Modifier.semantics { contentDescription = contentLabel }
                else Modifier
            ),
        shape = MaterialTheme.shapes.medium,
        color = colors.container,
        border = colors.border?.let { BorderStroke(1.dp, it) },
        enabled = enabled,
        tonalElevation = 2.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            // Én linje, softWrap = false med autoSize mod overflow ved lange labels.
            Text(
                text = text,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = DataFontFamily,
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.Bold,
                color = colors.content,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Visible,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = 14.sp,
                    maxFontSize = MaterialTheme.typography.titleLarge.fontSize
                )
            )
        }
    }
}
