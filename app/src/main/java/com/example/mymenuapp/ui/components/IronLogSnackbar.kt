package com.example.mymenuapp.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.X
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SetCellShape
import com.example.mymenuapp.ui.theme.SnackbarAction
import com.example.mymenuapp.ui.theme.SnackbarBorder
import com.example.mymenuapp.ui.theme.SnackbarContainer
import com.example.mymenuapp.ui.theme.SnackbarContent

@Composable
fun IronLogSnackbarHost(hostState: SnackbarHostState, modifier: Modifier = Modifier) {
    SnackbarHost(hostState = hostState, modifier = modifier) { data ->
        IronLogSnackbar(data)
    }
}

@Composable
fun IronLogSnackbar(data: SnackbarData, modifier: Modifier = Modifier) {
    val border = SnackbarBorder
    Snackbar(
        modifier = modifier
            .padding(start = ScreenPadding, end = ScreenPadding, bottom = 12.dp)
            .then(if (border != null) Modifier.border(border, SetCellShape) else Modifier),
        action = data.visuals.actionLabel?.let { actionLabel ->
            {
                TextButton(
                    onClick = { data.performAction() },
                    colors = ButtonDefaults.textButtonColors(contentColor = SnackbarAction)
                ) {
                    Text(actionLabel)
                }
            }
        },
        dismissAction = if (data.visuals.withDismissAction) {
            {
                IconButton(onClick = { data.dismiss() }) {
                    Icon(
                        imageVector = Lucide.X,
                        contentDescription = "Dismiss"
                    )
                }
            }
        } else null,
        shape = SetCellShape,
        containerColor = SnackbarContainer,
        contentColor = SnackbarContent,
        actionContentColor = SnackbarAction,
        dismissActionContentColor = SnackbarContent
    ) {
        Text(data.visuals.message)
    }
}
