package com.example.mymenuapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.ui.theme.DestructiveFill
import com.example.mymenuapp.ui.theme.DialogContainer
import com.example.mymenuapp.ui.theme.DialogShape
import com.example.mymenuapp.ui.theme.OnDestructiveFill
import com.example.mymenuapp.ui.theme.PillShape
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
    onDismissRequest: () -> Unit = onDismiss,
    dismissLabel: String = "Cancel",
    destructive: Boolean = true,
    emphasiseDismiss: Boolean = false,
    icon: ImageVector? = null
) {
    val haptic = LocalHapticFeedback.current

    AlertDialog(
        onDismissRequest = onDismissRequest,
        shape = DialogShape,
        containerColor = DialogContainer,
        icon = if (icon != null) {
            { DialogIcon(imageVector = icon, destructive = destructive) }
        } else null,
        title = {
            Text(
                text = title,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() }
            )
        },
        text = { Text(body, color = MaterialTheme.colorScheme.onSurfaceVariant) },
        confirmButton = {
            IronLogPrimaryButton(
                text = confirmLabel,
                onClick = {
                    haptic.perform(TouchRole.COMMIT)
                    onConfirm()
                },
                height = SecondaryActionHeight,
                shape = PillShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (destructive) DestructiveFill else MaterialTheme.colorScheme.primary,
                    contentColor = if (destructive) OnDestructiveFill else MaterialTheme.colorScheme.onPrimary
                )
            )
        },
        dismissButton = {
            if (emphasiseDismiss) {
                FilledTonalButton(
                    onClick = {
                        haptic.perform(TouchRole.TICK)
                        onDismiss()
                    },
                    shape = PillShape,
                    modifier = Modifier.heightIn(min = SecondaryActionHeight)
                ) { Text(dismissLabel) }
            } else {
                FilledTonalButton(
                    onClick = {
                        haptic.perform(TouchRole.TICK)
                        onDismiss()
                    },
                    shape = PillShape,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.heightIn(min = SecondaryActionHeight)
                ) { Text(dismissLabel) }
            }
        }
    )
}

@Composable
private fun DialogIcon(imageVector: ImageVector, destructive: Boolean) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(
                if (destructive) MaterialTheme.colorScheme.errorContainer
                else MaterialTheme.colorScheme.primaryContainer
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = imageVector,
            contentDescription = null,
            tint = if (destructive) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(24.dp)
        )
    }
}
