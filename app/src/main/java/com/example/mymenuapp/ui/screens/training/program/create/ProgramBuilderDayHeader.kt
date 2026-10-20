package com.example.mymenuapp.ui.screens.training.program.create

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.ui.components.IronLogGroupHeader
import com.example.mymenuapp.ui.components.IronLogTextField
import com.example.mymenuapp.ui.components.RowMenuHeader
import com.example.mymenuapp.ui.components.RowSubtitle
import com.example.mymenuapp.ui.components.RowTitle
import com.example.mymenuapp.ui.components.RowTrailingIconButton
import com.example.mymenuapp.ui.theme.MenuBorder
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform

@Composable
fun DayHeader(
    day: WorkoutDayDraft,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    onNameChange: (String) -> Unit,
    onAddExercise: () -> Unit,
    onRemoveDay: () -> Unit,
    dragHandleModifier: Modifier? = null,
    // BLD-07: Menu openness hoisted to identify origin row and avoid dimming it.
    isMenuOpen: Boolean = false,
    onMenuOpen: () -> Unit = {},
    onMenuDismiss: () -> Unit = {}
) {
    var showRenameDialog by rememberSaveable { mutableStateOf(false) }
    var renameText by remember(day.name) { mutableStateOf(day.name) }
    val haptic = LocalHapticFeedback.current
    IronLogGroupHeader(
        expanded = isExpanded,
        onClick = onToggle,
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        horizontalPadding = ScreenPadding,
        dragHandleModifier = dragHandleModifier,
        // BLD-04: chevronTargetName distinguishes collapsed days for screen readers.
        chevronTargetName = day.name,
        content = {
            Column {
                RowTitle(text = day.name)
                val count = day.exercises.size
                RowSubtitle(text = "$count ${if (count == 1) "Exercise" else "Exercises"}")
            }
        },
        trailing = {
            // PB5: 8dp spacing on both sides of menu icon for balanced clearance.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clickable {
                            haptic.perform(TouchRole.TICK)
                            onAddExercise()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    // PB5: Secondary button recipe (tonal primaryContainer at 0.35 with outline border).
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Add,
                                "Add exercise to ${day.name}",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                Box {
                    RowTrailingIconButton(
                        onClick = onMenuOpen,
                        icon = Icons.Default.MoreVert,
                        contentDescription = "More options for ${day.name}"
                    )
                    DropdownMenu(
                        expanded = isMenuOpen,
                        onDismissRequest = onMenuDismiss,
                        border = MenuBorder
                    ) {
                        // BLD-02: Header names the day for clear context before action.
                        RowMenuHeader(day.name)
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("Rename Day") },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Edit,
                                    null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                haptic.perform(TouchRole.TICK)
                                onMenuDismiss()
                                renameText = day.name
                                showRenameDialog = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete Day", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Delete,
                                    null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                haptic.perform(TouchRole.REJECT)
                                onMenuDismiss()
                                onRemoveDay()
                            }
                        )
                    }
                }
            }
        }
    )
    if (showRenameDialog) {
        // P30: Auto-focus and keyboard confirm for single-handed rename flow.
        val renameFocus = remember { FocusRequester() }
        val commitRename = {
            if (renameText.isNotBlank()) {
                haptic.perform(TouchRole.COMMIT)
                onNameChange(renameText.trim())
            }
            showRenameDialog = false
        }
        LaunchedEffect(Unit) { renameFocus.requestFocus() }
        AlertDialog(
            onDismissRequest = {
                haptic.perform(TouchRole.TICK)
                showRenameDialog = false
            },
            title = {
                Text(
                    text = "Rename Day",
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() }
                )
            },
            text = {
                IronLogTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = { Text("Day Name") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { commitRename() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(renameFocus)
                )
            },
            confirmButton = {
                TextButton(
                    onClick = commitRename,
                    modifier = Modifier.heightIn(min = SecondaryActionHeight)
                ) {
                    Text("SAVE", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        haptic.perform(TouchRole.TICK)
                        showRenameDialog = false
                    },
                    modifier = Modifier.heightIn(min = SecondaryActionHeight)
                ) {
                    Text("CANCEL")
                }
            }
        )
    }
}
