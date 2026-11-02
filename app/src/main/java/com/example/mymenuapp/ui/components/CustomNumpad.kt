package com.example.mymenuapp.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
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
import com.composables.icons.lucide.Delete
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.TriangleAlert
import com.example.mymenuapp.ui.theme.ActionShape
import com.example.mymenuapp.ui.theme.ironLogScaleIndependentFloor
import com.example.mymenuapp.ui.theme.ControlOutline
import com.example.mymenuapp.ui.theme.PrimaryActionHeight
import com.example.mymenuapp.ui.theme.SheetShape
import com.example.mymenuapp.ui.theme.SignalRole
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import com.example.mymenuapp.ui.theme.signalPalette

/** UI2-#13: tastens rolle, ikke dens farve. Kontrast sikres pr. rolle. */
enum class NumpadKeyRole { DIGIT, BACKSPACE, STEP, NEXT, DONE }

private val NumpadKeyGap = 8.dp

/** Fire tasterækker plus kant. Overlays reserverer denne + [NumpadEchoHeight]; 640dp viser stadig én sæt-række (#R3:UX-001a). */
val NumpadHeight: Dp = PrimaryActionHeight * 4 + NumpadKeyGap * 4 + 32.dp

/** LX25: echo-striben reserveres oven på [NumpadHeight]; højden følger displayLarge + luft, så stor tekst ikke klippes. */
val NumpadEchoHeight: Dp
    @Composable get() = with(LocalDensity.current) {
        MaterialTheme.typography.displayLarge.lineHeight.toDp()
    } + NumpadKeyGap * 2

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
    /** En tastet værdi langt over tidligere løft: vises uden at blokere værdien. */
    val echoWarning: String? = null,
    val showNextButton: Boolean = true,
    val showDoneButton: Boolean = true,
    /** Neutral: builder NEXT goes to the next field, not the next set (UI-04). */
    val nextLabel: String = "Next",
    val doneLabel: String = "Done",
    /** Lukker pad'en uden at skrive den tastede værdi. null skjuler handlingen. */
    val cancelLabel: String = "Cancel",
    val onKeyPress: (String) -> Unit,
    val onBackspace: () -> Unit,
    val onContextAdd: (() -> Unit)? = null,
    val onContextSub: (() -> Unit)? = null,
    val onNext: (() -> Unit)? = null,
    val onDone: (() -> Unit)? = null,
    val onCancel: (() -> Unit)? = null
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
            // Cancel står fast i stribens forkant, væk fra taltastaturet og backspace-kolonnen (B3-06).
            if (config.echoLabel != null || config.onCancel != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = NumpadEchoHeight),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    config.onCancel?.let { cancel ->
                        NumpadCancelAction(label = config.cancelLabel, onClick = cancel)
                    }
                    if (config.echoLabel != null) {
                        Text(
                            text = config.echoLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight(650),
                            maxLines = 1
                        )
                        Text(
                            // Em dash when nothing is typed, so the strip keeps its height under the thumb.
                            text = config.echoValue?.ifEmpty { "—" } ?: "—",
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                            style = MaterialTheme.typography.displayLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            // A typed number is never wrapped or clipped: it steps down a size
                            // instead, so large text keeps the value whole inside the strip.
                            softWrap = false,
                            overflow = TextOverflow.Visible,
                            autoSize = TextAutoSize.StepBased(
                                // Eet trin ned ad typografiskalaen, ikke en raa sp-vaerdi.
                                minFontSize = MaterialTheme.typography.headlineSmall.fontSize,
                                maxFontSize = MaterialTheme.typography.displayLarge.fontSize
                            )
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
                Spacer(Modifier.height(NumpadKeyGap))
                config.echoWarning?.let { warning ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = NumpadKeyGap),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Lucide.TriangleAlert,
                            contentDescription = null,
                            tint = numpadWarningColor(),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = warning,
                            style = MaterialTheme.typography.bodySmall,
                            color = numpadWarningColor(),
                            maxLines = 2
                        )
                    }
                }
            }

            NumpadKeyGrid(config)
        }
    }
}

@Composable
private fun NumpadKeyGrid(config: NumpadConfig) {
    // UI-006: the two step keys share the fourth column, so they cannot be hit by mistake for
    // each other, and the cell above Done is backspace — never a key that silently adds weight.
    Column(verticalArrangement = Arrangement.spacedBy(NumpadKeyGap)) {
        NumpadKeyRow {
            DigitKey("7", config)
            DigitKey("8", config)
            DigitKey("9", config)
            StepKey(config.contextStepSub) { config.onContextSub?.invoke() }
        }
        NumpadKeyRow {
            DigitKey("4", config)
            DigitKey("5", config)
            DigitKey("6", config)
            StepKey(config.contextStepAdd) { config.onContextAdd?.invoke() }
        }
        NumpadKeyRow {
            DigitKey("1", config)
            DigitKey("2", config)
            DigitKey("3", config)
            NumpadButton(
                modifier = Modifier.weight(1f),
                role = NumpadKeyRole.BACKSPACE,
                contentLabel = "Backspace",
                icon = Lucide.Delete
            ) { config.onBackspace() }
        }
        NumpadKeyRow {
            if (config.showNextButton) {
                NumpadButton(
                    text = config.nextLabel,
                    modifier = Modifier.weight(1f),
                    role = NumpadKeyRole.NEXT
                ) { config.onNext?.invoke() }
            } else NumpadKeySpacer()
            DigitKey("0", config)
            if (config.decimalSeparatorEnabled) DigitKey(".", config) else NumpadKeySpacer()
            if (config.showDoneButton) {
                NumpadButton(
                    text = config.doneLabel,
                    modifier = Modifier.weight(1f),
                    role = NumpadKeyRole.DONE
                ) { config.onDone?.invoke() }
            } else NumpadKeySpacer()
        }
    }
}

/** Trin-tasten beholder sin celle, også når feltet ikke har et trin (REPS/RPE uden spring). */
@Composable
private fun RowScope.StepKey(step: String?, onClick: () -> Unit) {
    if (step == null) {
        NumpadKeySpacer()
    } else {
        NumpadButton(
            text = step,
            modifier = Modifier.weight(1f),
            role = NumpadKeyRole.STEP,
            onClick = onClick
        )
    }
}

@Composable
private fun NumpadKeyRow(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(NumpadKeyGap),
        content = content
    )
}

@Composable
private fun RowScope.DigitKey(key: String, config: NumpadConfig) {
    NumpadButton(text = key, modifier = Modifier.weight(1f)) { config.onKeyPress(key) }
}

@Composable
private fun RowScope.NumpadKeySpacer() {
    Spacer(Modifier.weight(1f))
}

/** Tredje tier: lukker uden at skrive den tastede værdi (UX-008). */
@Composable
private fun NumpadCancelAction(label: String, onClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    Surface(
        onClick = {
            haptic.perform(TouchRole.TICK)
            onClick()
        },
        modifier = Modifier
            .widthIn(min = 48.dp)
            .heightIn(min = 48.dp),
        shape = ActionShape,
        color = Color.Transparent
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight(650),
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/** Advarselsfarve mod pad'ens flade; målt ≥ 4,5:1 i begge temaer. */
@Composable
internal fun numpadWarningColor(): Color = signalPalette(SignalRole.WARNING).base

/** UI2-#13: container og indhold kommer altid parvis fra rollen. */
internal data class NumpadKeyColors(
    val container: Color,
    val content: Color,
    val border: BorderStroke? = null
)

@Composable
internal fun numpadKeyColors(role: NumpadKeyRole): NumpadKeyColors {
    val scheme = MaterialTheme.colorScheme
    return when (role) {
        // A11Y-010: tonen alene skiller ikke tasten fra cellen (1,2:1); samme 3:1-kant som trin/naest.
        NumpadKeyRole.DIGIT, NumpadKeyRole.BACKSPACE ->
            NumpadKeyColors(
                container = scheme.surfaceContainerHighest,
                content = scheme.onSurface,
                border = BorderStroke(1.dp, ControlOutline)
            )

        // Samme flade som pad'en; konturen bærer rollen (3,5:1 lys, 4,1:1 mørk) — B3-01.
        NumpadKeyRole.STEP, NumpadKeyRole.NEXT ->
            NumpadKeyColors(
                container = scheme.surfaceContainerHigh,
                content = scheme.onSurface,
                border = BorderStroke(1.dp, ControlOutline)
            )

        NumpadKeyRole.DONE -> NumpadKeyColors(scheme.primary, scheme.onPrimary)
    }
}

private val NumpadKeyRole.touchRole: TouchRole
    get() = when (this) {
        NumpadKeyRole.DIGIT, NumpadKeyRole.BACKSPACE -> TouchRole.KEY
        NumpadKeyRole.STEP -> TouchRole.TICK
        NumpadKeyRole.NEXT, NumpadKeyRole.DONE -> TouchRole.COMMIT
    }

@Composable
private fun NumpadButton(
    text: String = "",
    modifier: Modifier = Modifier,
    role: NumpadKeyRole = NumpadKeyRole.DIGIT,
    /** Taster uden selvforklarende tekst (⌫) får en label. */
    contentLabel: String? = null,
    icon: ImageVector? = null,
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
            .heightIn(min = PrimaryActionHeight)
            .then(
                if (contentLabel != null) Modifier.semantics { contentDescription = contentLabel }
                else Modifier
            ),
        shape = ActionShape,
        color = colors.container,
        border = colors.border
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.content,
                    modifier = Modifier.size(24.dp)
                )
            } else {
                Text(
                    text = text,
                    style = textStyle,
                    color = colors.content,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Visible,
                    autoSize = TextAutoSize.StepBased(
                        minFontSize = ironLogScaleIndependentFloor(14f, textStyle.fontSize),
                        maxFontSize = textStyle.fontSize
                    )
                )
            }
        }
    }
}
