package com.example.mymenuapp.ui.screens.training.program.create

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Dumbbell
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Moon
import com.composables.icons.lucide.Pencil
import com.composables.icons.lucide.Trash2
import com.example.mymenuapp.ui.components.IronLogOverflowMenu
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IronLogTextField
import com.example.mymenuapp.ui.theme.DialogShape
import com.example.mymenuapp.ui.theme.PillShape
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SheetContainer
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform

@Composable
internal fun DayTabsRow(
    days: List<WorkoutDayDraft>,
    selectedDayId: Long?,
    onSelect: (Long) -> Unit,
    onAddDay: () -> Unit,
    onReorderDay: (Long, Long) -> Unit,
    onRenameDay: (Long, String) -> Unit,
    onToggleRestDay: (Long) -> Unit,
    onRequestDeleteDay: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    LazyRow(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = ScreenPadding, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        itemsIndexed(days, key = { _, day -> "tab_${day.id}" }) { index, day ->
            DayTab(
                day = day,
                isSelected = day.id == selectedDayId,
                canMoveBack = index > 0,
                canMoveForward = index < days.lastIndex,
                onSelect = { onSelect(day.id) },
                onMoveBack = { days.getOrNull(index - 1)?.let { onReorderDay(day.id, it.id) } },
                onMoveForward = { days.getOrNull(index + 1)?.let { onReorderDay(day.id, it.id) } },
                onRename = { name -> onRenameDay(day.id, name) },
                onToggleRestDay = { onToggleRestDay(day.id) },
                onDelete = { onRequestDeleteDay(day.id) }
            )
        }
        item(key = "add_day") {
            AddDayTab(onClick = onAddDay)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DayTab(
    day: WorkoutDayDraft,
    isSelected: Boolean,
    canMoveBack: Boolean,
    canMoveForward: Boolean,
    onSelect: () -> Unit,
    onMoveBack: () -> Unit,
    onMoveForward: () -> Unit,
    onRename: (String) -> Unit,
    onToggleRestDay: () -> Unit,
    onDelete: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    var showRename by rememberSaveable { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current

    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .combinedClickable(
                role = Role.Tab,
                onClick = onSelect,
                onLongClick = { showMenu = true }
            )
            .semantics {
                selected = isSelected
                customActions = listOfNotNull(
                    if (canMoveBack) CustomAccessibilityAction("Move ${day.name} up") {
                        onMoveBack()
                        true
                    } else null,
                    if (canMoveForward) CustomAccessibilityAction("Move ${day.name} down") {
                        onMoveForward()
                        true
                    } else null
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = PillShape,
            color = when {
                isSelected && day.isRestDay -> MaterialTheme.colorScheme.surfaceContainerHigh
                isSelected -> MaterialTheme.colorScheme.primary
                else -> Color.Transparent
            },
            contentColor = when {
                day.isRestDay -> MaterialTheme.colorScheme.onSurfaceVariant
                isSelected -> MaterialTheme.colorScheme.onPrimary
                else -> MaterialTheme.colorScheme.onSurface
            },
            border = if (isSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.height(40.dp)
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = day.name,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        IronLogOverflowMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false },
            header = day.name
        ) {
            DropdownMenuItem(
                text = { Text("Rename day") },
                leadingIcon = {
                    Icon(
                        Lucide.Pencil,
                        null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                },
                onClick = {
                    haptic.perform(TouchRole.TICK)
                    showMenu = false
                    showRename = true
                }
            )
            DropdownMenuItem(
                text = { Text("Move left") },
                enabled = canMoveBack,
                leadingIcon = {
                    Icon(
                        Lucide.ChevronLeft,
                        null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                },
                onClick = {
                    haptic.perform(TouchRole.TICK)
                    showMenu = false
                    onMoveBack()
                }
            )
            DropdownMenuItem(
                text = { Text("Move right") },
                enabled = canMoveForward,
                leadingIcon = {
                    Icon(
                        Lucide.ChevronRight,
                        null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                },
                onClick = {
                    haptic.perform(TouchRole.TICK)
                    showMenu = false
                    onMoveForward()
                }
            )
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text(if (day.isRestDay) "Mark as training day" else "Mark as rest day") },
                enabled = day.exercises.isEmpty(),
                leadingIcon = {
                    Icon(
                        if (day.isRestDay) Lucide.Dumbbell else Lucide.Moon,
                        null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                },
                onClick = {
                    haptic.perform(TouchRole.TICK)
                    showMenu = false
                    onToggleRestDay()
                }
            )
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text("Delete day", color = MaterialTheme.colorScheme.error) },
                leadingIcon = {
                    Icon(
                        Lucide.Trash2,
                        null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                },
                onClick = {
                    haptic.perform(TouchRole.REJECT)
                    showMenu = false
                    onDelete()
                }
            )
        }
    }
    if (showRename) {
        RenameDayDialog(
            name = day.name,
            onDismiss = { showRename = false },
            onConfirm = { name ->
                showRename = false
                onRename(name)
            }
        )
    }
}

@Composable
private fun AddDayTab(onClick: () -> Unit) {
    Box(
        modifier = Modifier.heightIn(min = 48.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            onClick = onClick,
            shape = PillShape,
            color = Color.Transparent,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.height(40.dp)
        ) {
            Box(
                modifier = Modifier.size(40.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Add,
                    contentDescription = "Add training day",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun RenameDayDialog(
    name: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember(name) { mutableStateOf(name) }
    val focusRequester = remember { FocusRequester() }
    val haptic = LocalHapticFeedback.current
    val commit = {
        if (text.isNotBlank()) {
            haptic.perform(TouchRole.COMMIT)
            onConfirm(text.trim())
        }
    }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    AlertDialog(
        onDismissRequest = {
            haptic.perform(TouchRole.TICK)
            onDismiss()
        },
        shape = DialogShape,
        containerColor = SheetContainer,
        title = {
            Text(
                text = "Rename day",
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() }
            )
        },
        text = {
            IronLogTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("Day name") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { commit() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
            )
        },
        confirmButton = {
            IronLogPrimaryButton(
                text = "Save",
                onClick = commit,
                height = SecondaryActionHeight,
                shape = PillShape
            )
        },
        dismissButton = {
            TextButton(
                onClick = {
                    haptic.perform(TouchRole.TICK)
                    onDismiss()
                },
                shape = PillShape,
                modifier = Modifier.heightIn(min = SecondaryActionHeight)
            ) {
                Text("Cancel")
            }
        }
    )
}
