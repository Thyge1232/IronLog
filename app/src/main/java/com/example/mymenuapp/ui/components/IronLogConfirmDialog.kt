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

/**
 * "Are you sure?" — the shape thirteen of the app's twenty `AlertDialog(` call sites had already
 * converged on, minus the drift between them.
 *
 * They agreed on the structure and disagreed on every detail. Titles were bold in some places and
 * not others; the confirm label was bold in some and not others; labels were `DELETE`/`CANCEL` here
 * and `Delete`/`Cancel` there. One screen's dismiss button was a `FilledTonalButton` while twelve
 * used a `TextButton`. None of that was decided anywhere — it was decided per screen, by whoever
 * wrote it.
 *
 * [emphasiseDismiss] exists because that one outlier is arguably the correct one, not the mistake.
 * `EditExerciseScreen` gives "KEEP EDITING" a filled tonal button and leaves "DISCARD" as plain
 * text, which makes the SAFE option the stronger affordance — a real pattern, not an accident.
 * Preserved as a flag rather than flattened, so the decision stays visible and can be applied to
 * the rest deliberately instead of by default. See P4 in docs/ui-patterns-audit.md.
 *
 * Dialogs that are NOT this shape stay as raw `AlertDialog(`: the ones holding a text field
 * (Rename Day, Rename Program), a list (Back-off sets), or a page of prose (AI Data Export). A
 * confirm dialog that grows a content slot stops being a confirm dialog.
 */
@Composable
internal fun IronLogConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissLabel: String = "CANCEL",
    /**
     * Tints the confirm label with `error` and makes it bold. False for a dialog that asks before
     * doing something ordinary — activating a programme, leaving a session — where red would
     * overstate the stakes.
     */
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
            // P7: the confirm fires a haptic here rather than at fifteen call sites. Two of them
            // already did it — the volume reset and the active-programme save — and thirteen
            // committed or destroyed something in silence.
            //
            // NOT applied to IronLogPrimaryButton the same way, deliberately. That component also
            // backs "Close", "Done" and "Apply", which commit nothing; a buzz on every filled
            // button turns the signal into background noise. A confirm dialog is the one control
            // in this app that ALWAYS means "yes, do the irreversible thing".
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
