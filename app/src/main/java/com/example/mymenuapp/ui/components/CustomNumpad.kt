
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
import androidx.compose.material3.surfaceColorAtElevation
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
import com.example.mymenuapp.ui.theme.SlateGray
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform

/**
 * UI2-#13: tastens rolle, ikke dens farve.
 *
 * Før bar `NumpadButton` en rå `bgColor: Color` og slog tekstfarven op med
 * `when (bgColor) { colorScheme.primary -> ...; ... else -> onSurface }`. Enhver
 * farve der ikke var præcis én af de fire faldt tavst igennem til `else`.
 *
 * Det var ikke en teoretisk risiko. `NumpadConfig.primaryColor` havde defaulten
 * `Color.Unspecified`, og program-builderens numpad satte den aldrig — så dens
 * DONE-tast blev tegnet som `Surface(color = Color.Unspecified)` og fik
 * `onSurface` som tekst. Log-skærmen sendte `colorScheme.primary` og så rigtig
 * ud; de to skærme viste ikke den samme tast.
 *
 * En rolle kan ikke "næsten" matche. Kontrast pr. rolle er målt i begge temaer
 * i `docs/ui-audit-2.md`; dårligste er NEXT på 5,49:1.
 */
enum class NumpadKeyRole { DIGIT, BACKSPACE, STEP, NEXT, DONE }

/**
 * LX6: what [CustomNumpad] actually renders — four [PrimaryActionHeight] rows, 8dp between
 * them, 8dp of padding top and bottom.
 *
 * It is exported because a caller that overlays the pad has to reserve exactly this much
 * room, and the log screen used to do that with a hand-written `280.dp`. That happened to
 * be 16dp too generous rather than too little, so nothing broke — but the two numbers had
 * no link, and a fifth key row would have cut into the list with no warning. Derive it here
 * or the next person guesses again.
 */
private val NumpadKeyGap = 8.dp
val NumpadHeight: Dp = PrimaryActionHeight * 4 + NumpadKeyGap * 3 + NumpadKeyGap * 2

/**
 * LX25: the height of the echo strip, exported for the same reason [NumpadHeight] is.
 *
 * A caller that shows [NumpadConfig.echoLabel] has to reserve this much room ON TOP of
 * [NumpadHeight], or the strip eats into the list it was supposed to sit below.
 */
val NumpadEchoHeight: Dp = 36.dp

@Immutable
data class NumpadConfig(
    val decimalSeparatorEnabled: Boolean = true,
    val contextStepAdd: String? = null,
    val contextStepSub: String? = null,
    /**
     * What is being edited, echoed beside the keys — "KG", "REPS", "RPE".
     *
     * The pad covers 371dp of an 873dp screen, and on the log screen the cell it writes into sits
     * 232dp above its top edge. The value was readable, but only by looking to the other end of
     * the phone and back between keystrokes. null hides the strip; a caller that passes it must
     * add [NumpadEchoHeight] to whatever room it reserves.
     */
    val echoLabel: String? = null,
    /** The value as typed so far. Shown at the pad's own scale, not the cell's. */
    val echoValue: String? = null,
    /**
     * WHICH cell the keys are writing into — "Bench Press (Speed) · Set 2".
     *
     * Without it the strip answers "what number" but not "whose". On a screen where six
     * exercises can be expanded at once and the row being edited is off past the pad's top edge,
     * that is the half that stops a set going into the wrong exercise.
     */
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
        color = MaterialTheme.colorScheme.surfaceColorAtElevation(6.dp),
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

/**
 * LX18: the keys had no edges — in BOTH themes.
 *
 * Measured on screen, not derived: dark container `#1D2531` against a DIGIT key `#1C212A`
 * is 1.05:1, and NEXT `#1F2937` is 1.05:1; light container `#E8EEFD` against DIGIT
 * `#F0F4FE` is 1.06:1. Nine of the sixteen keys existed only as their label — the fill
 * under the number and the fill between the numbers were the same colour.
 *
 * It survived an earlier audit because `docs/ui-audit-2.md` measured NEXT at 5.49:1, which
 * is the LABEL ON the key. Nobody had measured the key against what it sits on.
 *
 * A fill cannot fix it: a light key on a light pad cannot reach 3:1 without turning the pad
 * into a chessboard. WCAG 1.4.11 asks for a perceivable BOUNDARY, so the boundary is what
 * is drawn. SlateGray measures 4.16:1 on the light container and 3.19:1 on the dark one —
 * one value for both themes, the third time this repo has reached for it after the chip
 * border and the progress badge.
 *
 * DONE keeps no border: at 4.19:1 its fill already is the boundary, and an outline on a
 * filled primary button reads as a disabled state.
 */
@Composable
private fun numpadKeyColors(role: NumpadKeyRole): NumpadKeyColors {
    val scheme = MaterialTheme.colorScheme
    return when (role) {
        NumpadKeyRole.DIGIT -> NumpadKeyColors(scheme.surface, scheme.onSurface, SlateGray)
        NumpadKeyRole.BACKSPACE ->
            NumpadKeyColors(scheme.surfaceVariant, scheme.onSurfaceVariant, SlateGray)
        // LX9 read the problem right and fixed it wrong. +2.5/-2.5 really were the pad's
        // heaviest keys, but the remedy was to SWAP STEP and NEXT's containers, and that
        // could never have worked: primaryContainer and secondaryContainer trade places
        // between the two schemes. Measured against the digit key they sit beside —
        //
        //              light   dark
        //   primaryContainer    1.11    1.40
        //   secondaryContainer  6.87    1.10
        //
        // — so whichever role wears which token, the ranking comes out right in one theme
        // and backwards in the other. The swap also pushed NEXT (6.87:1) above DONE (4.70:1)
        // in light, putting the second action above the terminal one.
        //
        // So demote STEP instead of promoting NEXT. STEP joins BACKSPACE on surfaceVariant:
        // both edit the value being typed, neither is a destination. NEXT returns to
        // primaryContainer, DONE keeps primary, and the order holds in both themes —
        // 4.70 > 1.11 > 1.00 light, 4.39 > 1.40 > 1.07 dark.
        //
        // What makes it hold is that the ranking now rests on HUE, not lightness:
        // primaryContainer is blue-tinted in both schemes and surfaceVariant is neutral in
        // both, while their lightness relationship inverts. Rank by the channel that does
        // not flip. Visibility is no longer this token's job either — LX18's border carries
        // the key's boundary, so the container only has to carry weight.
        NumpadKeyRole.STEP ->
            NumpadKeyColors(scheme.surfaceVariant, scheme.onSurfaceVariant, SlateGray)
        NumpadKeyRole.NEXT ->
            NumpadKeyColors(scheme.primaryContainer, scheme.onPrimaryContainer, SlateGray)
        NumpadKeyRole.DONE -> NumpadKeyColors(scheme.primary, scheme.onPrimary, null)
    }
}

/**
 * What pressing this key MEANS, in the vocabulary of [TouchRole].
 *
 * The pad is the surface a lifter touches most during a session — every weight, every rep count,
 * every RPE goes through it — and it had no haptic at all. `Surface(onClick)` gave it M3's
 * ripple, so the pad was never as silent as [RepeatablePressBox] was, but a ripple under a thumb
 * is exactly the feedback a thumb covers up.
 *
 * The split follows the same logic as [numpadKeyColors] one function up: DIGIT and BACKSPACE are
 * characters, STEP moves a value, NEXT and DONE commit one.
 */
private val NumpadKeyRole.touchRole: TouchRole
    get() = when (this) {
        // `KeyboardTap` is the constant the platform ships for exactly this and the app had
        // never used it — the pad's keys were being written as if the pad were not a keyboard.
        NumpadKeyRole.DIGIT, NumpadKeyRole.BACKSPACE -> TouchRole.KEY
        // +2.5 / -2.5 do what the stepper does, so they feel like the stepper does.
        NumpadKeyRole.STEP -> TouchRole.TICK
        // NEXT and DONE both commit the typed value; DONE additionally closes the pad. They
        // share a role deliberately — the difference between them is visible (the pad either
        // stays or goes) and does not need a second waveform to carry it.
        NumpadKeyRole.NEXT, NumpadKeyRole.DONE -> TouchRole.COMMIT
    }

@Composable
private fun NumpadButton(
    text: String,
    modifier: Modifier = Modifier,
    role: NumpadKeyRole = NumpadKeyRole.DIGIT,
    enabled: Boolean = true,
    /**
     * P25: only for keys whose glyph is not its own name. Eleven of the twelve keys are
     * self-describing text — digits, `+2.5`, `NEXT`, `DONE` — and pass nothing. The
     * backspace key's label is the raw character `⌫`, which screen readers speak
     * inconsistently or skip entirely.
     */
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
            // ui-audit-2 #7, the half that was verified and never implemented: the right-hand
            // column is weight(0.25f) — roughly 74dp of usable width at 360dp — and it holds
            // "DONE", "NEXT" and a step label built as "+$contextStep", which is "+1.25" at a
            // fine increment. At titleLarge (22sp) Bold that is already tight at 1.0x, and the
            // key's height is FIXED at PrimaryActionHeight, so a wrap does not make the key
            // taller: it loses the second line. Exactly what P35 did to "APPLY STRATEGY".
            //
            // Same remedy, third time: one line, never wrap, shrink to a floor instead. 14sp
            // keeps a digit legible at arm's length, which is the whole point of this pad.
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
