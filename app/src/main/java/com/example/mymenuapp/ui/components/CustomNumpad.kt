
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
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.ui.theme.PrimaryActionHeight

@Immutable
data class NumpadConfig(
    val decimalSeparatorEnabled: Boolean = true,       // Tillad "." knap
    val contextStepAdd: String? = null,                // f.eks. "+2.5" – vises kun hvis != null
    val contextStepSub: String? = null,                // f.eks. "-2.5"
    val showNextButton: Boolean = true,
    val showDoneButton: Boolean = true,
    val primaryColor: Color = Color.Unspecified,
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
            // Venstre side: Tal-tastatur (0-9, ., ⌫)
            Column(
                modifier = Modifier.weight(0.75f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Række 1-3: 1..9
                for (row in listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"))) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { digit ->
                            NumpadButton(text = digit, modifier = Modifier.weight(1f)) {
                                config.onKeyPress(digit)
                            }
                        }
                    }
                }
                // Række 4: [ . ] [ 0 ] [ ⌫ ]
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
                        bgColor = MaterialTheme.colorScheme.surfaceVariant
                    ) { config.onBackspace() }
                }
            }

            // Højre side: Genveje og navigation
            Column(
                modifier = Modifier.weight(0.25f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
// Efter
                if (config.contextStepAdd != null) {
                    NumpadButton(
                        text = config.contextStepAdd,
                        modifier = Modifier.fillMaxWidth().height(PrimaryActionHeight),
                        bgColor = MaterialTheme.colorScheme.secondaryContainer
                    ) { config.onContextAdd?.invoke() }
                }
                if (config.contextStepSub != null) {
                    NumpadButton(
                        text = config.contextStepSub,
                        modifier = Modifier.fillMaxWidth().height(PrimaryActionHeight),
                        bgColor = MaterialTheme.colorScheme.secondaryContainer
                    ) { config.onContextSub?.invoke() }
                }
                if (config.showNextButton) {
                    NumpadButton(
                        text = "NEXT",
                        modifier = Modifier.fillMaxWidth().height(PrimaryActionHeight),
                        bgColor = MaterialTheme.colorScheme.primaryContainer
                    ) { config.onNext?.invoke() }
                }
                if (config.showDoneButton) {
                    NumpadButton(
                        text = "DONE",
                        modifier = Modifier.fillMaxWidth().height(PrimaryActionHeight),
                        bgColor = config.primaryColor
                    ) { config.onDone?.invoke() }
                }
            }
        }
    }
}


@Composable
fun NumpadButton(
    text: String,
    modifier: Modifier = Modifier,
    bgColor: Color = MaterialTheme.colorScheme.surface,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val textColor = when (bgColor) {
        MaterialTheme.colorScheme.primary -> MaterialTheme.colorScheme.onPrimary
        MaterialTheme.colorScheme.primaryContainer -> MaterialTheme.colorScheme.onPrimaryContainer
        MaterialTheme.colorScheme.secondaryContainer -> MaterialTheme.colorScheme.onSecondaryContainer
        MaterialTheme.colorScheme.surfaceVariant -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.onSurface
    }

    Surface(
        onClick = onClick,
        modifier = modifier.height(PrimaryActionHeight),
        shape = MaterialTheme.shapes.medium,
        color = bgColor,
        enabled = enabled,
        tonalElevation = 2.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = text,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = textColor
            )
        }
    }
}
