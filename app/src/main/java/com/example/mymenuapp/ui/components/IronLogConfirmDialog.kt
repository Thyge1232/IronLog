package com.example.mymenuapp.ui.components

import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform

/** Delt bekræftelsesdialog; [emphasiseDismiss] bevarer den bevidste afvigelse fra EditExerciseScreen. */
@Composable
internal fun IronLogConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissLabel: String = "Cancel",
    /** Rødfarver confirm ved irreversible handlinger; false ved almindelige bekræftelser. */
    destructive: Boolean = true,
    emphasiseDismiss: Boolean = false
) {
    val haptic = LocalHapticFeedback.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() }
            )
        },
        text = { Text(body) },
        confirmButton = {
            // Haptik her i stedet for 15 kaldsteder; kun denne komponent betyder altid "irreversibelt".
            TextButton(
                onClick = {
                    haptic.perform(TouchRole.COMMIT)
                    onConfirm()
                },
                modifier = Modifier.heightIn(min = SecondaryActionHeight)
            ) {
                Text(
                    text = confirmLabel,
                    color = if (destructive) MaterialTheme.colorScheme.error else Color.Unspecified,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            if (emphasiseDismiss) {
                FilledTonalButton(
                    onClick = {
                        haptic.perform(TouchRole.TICK)
                        onDismiss()
                    },
                    modifier = Modifier.heightIn(min = SecondaryActionHeight)
                ) { Text(dismissLabel) }
            } else {
                TextButton(
                    onClick = {
                        haptic.perform(TouchRole.TICK)
                        onDismiss()
                    },
                    modifier = Modifier.heightIn(min = SecondaryActionHeight)
                ) { Text(dismissLabel) }
            }
        }
    )
}
