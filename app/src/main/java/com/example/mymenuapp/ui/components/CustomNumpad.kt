package com.example.mymenuapp.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.ui.theme.PrimaryActionHeight
import com.example.mymenuapp.ui.theme.SheetShape
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform

/** UI2-#13: tastens rolle, ikke dens farve. Kontrast sikres pr. rolle. */
enum class NumpadKeyRole { DIGIT, BACKSPACE, STEP, NEXT, DONE }

private val NumpadKeyGap = 8.dp

/** Seks tasterækker plus mellemrum og kant, så overlays reserverer den plads fladerne fylder. */
val NumpadHeight: Dp = PrimaryActionHeight * 6 + NumpadKeyGap * 6 + 32.dp

/** LX25: højde på echo strip, reserveres oven på [NumpadHeight]. */
val NumpadEchoHeight: Dp = 48.dp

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
    /** Neutral: builder NEXT goes to the next field, not the next set (UI-04). */
    val nextLabel: String = "Next",
    val doneLabel: String = "Done",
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
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = SheetShape
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 24.dp)
        ) {
            if (config.echoLabel != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(NumpadEchoHeight),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                        // Em dash when nothing is typed, so the strip keeps its height under the thumb.
                        text = config.echoValue?.ifEmpty { "—" } ?: "—",
                        style = MaterialTheme.typography.displayLarge,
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
                Spacer(Modifier.height(NumpadKeyGap))
            }

            if (config.contextStepSub != null || config.contextStepAdd != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(NumpadKeyGap)
                ) {
                    config.contextStepSub?.let { step ->
                        NumpadButton(
                            text = step,
                            modifier = Modifier.weight(1f),
                            role = NumpadKeyRole.STEP,
                            shape = MaterialTheme.shapes.large
                        ) { config.onContextSub?.invoke() }
                    }
                    config.contextStepAdd?.let { step ->
                        NumpadButton(
                            text = step,
                            modifier = Modifier.weight(1f),
                            role = NumpadKeyRole.STEP,
                            shape = MaterialTheme.shapes.large
                        ) { config.onContextAdd?.invoke() }
                    }
                }
                Spacer(Modifier.height(NumpadKeyGap))
            }

            NumpadKeyGrid(config)

            if (config.showNextButton || config.showDoneButton) {
                Spacer(Modifier.height(NumpadKeyGap))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(NumpadKeyGap)
                ) {
                    if (config.showNextButton) {
                        NumpadButton(
                            text = config.nextLabel,
                            modifier = Modifier.weight(1f),
                            role = NumpadKeyRole.NEXT,
                            shape = MaterialTheme.shapes.large
                        ) { config.onNext?.invoke() }
                    }
                    if (config.showDoneButton) {
                        NumpadButton(
                            text = config.doneLabel,
                            modifier = Modifier.weight(1f),
                            role = NumpadKeyRole.DONE,
                            shape = MaterialTheme.shapes.large
                        ) { config.onDone?.invoke() }
                    }
                }
            }
        }
    }
}

@Composable
private fun NumpadKeyGrid(config: NumpadConfig) {
    val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9") +
        (if (config.decimalSeparatorEnabled) listOf(".") else emptyList()) +
        listOf("0")
    Column(verticalArrangement = Arrangement.spacedBy(NumpadKeyGap)) {
        for (row in 0 until 4) {
            Row(horizontalArrangement = Arrangement.spacedBy(NumpadKeyGap)) {
                for (column in 0..2) {
                    val index = row * 3 + column
                    when {
                        index < keys.size -> {
                            val key = keys[index]
                            NumpadButton(text = key, modifier = Modifier.weight(1f)) {
                                config.onKeyPress(key)
                            }
                        }

                        index == keys.size -> NumpadButton(
                            text = "⌫",
                            modifier = Modifier.weight(1f),
                            role = NumpadKeyRole.BACKSPACE,
                            contentLabel = "Backspace"
                        ) { config.onBackspace() }

                        else -> Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

/** UI2-#13: container og indhold kommer altid parvis fra rollen. */
private data class NumpadKeyColors(val container: Color, val content: Color)

/** Tonale flader uden kasserammer for renere overflade. */
@Composable
private fun numpadKeyColors(role: NumpadKeyRole): NumpadKeyColors {
    val scheme = MaterialTheme.colorScheme
    return when (role) {
        NumpadKeyRole.DIGIT, NumpadKeyRole.BACKSPACE ->
            NumpadKeyColors(scheme.surfaceContainerHighest, scheme.onSurface)

        NumpadKeyRole.STEP, NumpadKeyRole.NEXT ->
            NumpadKeyColors(scheme.secondaryContainer, scheme.onSecondaryContainer)

        NumpadKeyRole.DONE -> NumpadKeyColors(scheme.primary, scheme.onPrimary)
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
    shape: Shape = MaterialTheme.shapes.medium,
    /** P25: ContentDescription for taster som ⌫ der ikke er selvforklarende tekst. */
    contentLabel: String? = null,
    onClick: () -> Unit
) {
    val colors = numpadKeyColors(role)
    val haptic = LocalHapticFeedback.current
    val textStyle = when (role) {
        NumpadKeyRole.DIGIT, NumpadKeyRole.BACKSPACE ->
            MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.SemiBold)

        else -> MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
    }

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
        shape = shape,
        color = colors.container
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = text,
                style = textStyle,
                color = colors.content,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Visible
            )
        }
    }
}
