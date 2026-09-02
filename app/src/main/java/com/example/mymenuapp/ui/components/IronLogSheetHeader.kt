package com.example.mymenuapp.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

/**
 * A sheet's title row with an explicit way out.
 *
 * The affordance itself was already consistent — eight sheets hand-rolled the same
 * `IconButton` with `contentDescription = "Close"` and an `onSurfaceVariant` tint, and they
 * agreed. What was not consistent was WHETHER a sheet had one: four had neither this nor a
 * footer button, leaving the scrim and the drag handle as the only exits.
 *
 * That is the gap this closes. `CopyHistoryBottomSheet` states the reasoning (N2): the scrim
 * and the grab handle still dismiss the sheet, and this is the third way out — for a hand
 * already on the screen, which after a heavy set is the only hand there is.
 *
 * A sheet whose footer already carries "Cancel" or "Close" does NOT need this. Two dismiss
 * affordances in one sheet is not twice as clear; it is a question about which one is the real
 * one. Fifteen of the twenty sheets have exactly one, and that is the target.
 *
 * The title is a slot rather than a String because the sheets legitimately differ: some are
 * `headlineSmall` prose, others an uppercase `titleMedium` in `primary` that reads as a label.
 * Forcing one would have been a visual change dressed up as a consistency fix.
 */
@Composable
internal fun IronLogSheetHeader(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    closeContentDescription: String = "Close",
    title: @Composable RowScope.() -> Unit
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        title()
        IconButton(onClick = onClose) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = closeContentDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
