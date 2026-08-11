
package com.example.mymenuapp.ui.components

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.ui.theme.PrimaryActionHeight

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

@Immutable
data class NumpadConfig(
    val decimalSeparatorEnabled: Boolean = true,
    val contextStepAdd: String? = null,
    val contextStepSub: String? = null,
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
                        role = NumpadKeyRole.BACKSPACE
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


/** UI2-#13: container og indhold kommer altid parvis fra rollen. */
private data class NumpadKeyColors(val container: Color, val content: Color)

@Composable
private fun numpadKeyColors(role: NumpadKeyRole): NumpadKeyColors {
    val scheme = MaterialTheme.colorScheme
    return when (role) {
        NumpadKeyRole.DIGIT -> NumpadKeyColors(scheme.surface, scheme.onSurface)
        NumpadKeyRole.BACKSPACE -> NumpadKeyColors(scheme.surfaceVariant, scheme.onSurfaceVariant)
        // LX9: STEP and NEXT had these two the other way round, so the pad's two heaviest
        // keys were +2.5 and -2.5 — dark filled slabs louder than the nine digits and louder
        // than NEXT, which is the key that carries the logging flow forward. The pair is
        // swapped rather than re-picked, so both container/content combinations keep the
        // contrast already measured per role in docs/ui-audit-2.md; only which key wears
        // which has changed.
        NumpadKeyRole.STEP -> NumpadKeyColors(scheme.primaryContainer, scheme.onPrimaryContainer)
        NumpadKeyRole.NEXT -> NumpadKeyColors(scheme.secondaryContainer, scheme.onSecondaryContainer)
        NumpadKeyRole.DONE -> NumpadKeyColors(scheme.primary, scheme.onPrimary)
    }
}

@Composable
private fun NumpadButton(
    text: String,
    modifier: Modifier = Modifier,
    role: NumpadKeyRole = NumpadKeyRole.DIGIT,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val colors = numpadKeyColors(role)

    Surface(
        onClick = onClick,
        modifier = modifier.height(PrimaryActionHeight),
        shape = MaterialTheme.shapes.medium,
        color = colors.container,
        enabled = enabled,
        tonalElevation = 2.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = text,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = colors.content
            )
        }
    }
}
