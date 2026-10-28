package com.example.mymenuapp.ui.screens.training.program.create

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Check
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
import com.example.mymenuapp.ui.components.scrollAwareFadeEdges
import com.example.mymenuapp.ui.theme.DialogShape
import com.example.mymenuapp.ui.theme.PillShape
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SheetContainer
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform

internal const val DayTabsRowTag = "program-builder-day-tabs"

// ⋮ er den synlige vej til dagens handlinger; long-press var den eneste før (R3:UX-006b).
internal const val DayTabsMenuTag = "program-builder-day-tabs-menu"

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
    val segmentCount = days.size + 1
    val scrollState = rememberScrollState()
    val selectedIndex = days.indexOfFirst { it.id == selectedDayId }
    val selectedDay = days.getOrNull(selectedIndex)
    val haptic = LocalHapticFeedback.current
    var showMenu by remember { mutableStateOf(false) }
    var showRename by rememberSaveable { mutableStateOf(false) }
    Row(
        modifier = modifier
            .testTag(DayTabsRowTag)
            .fillMaxWidth()
            .padding(horizontal = ScreenPadding, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (days.isEmpty()) {
            AddDayTab(
                onClick = onAddDay,
                shape = segmentShape(0, segmentCount),
                isFirst = true
            )
        } else {
            Row(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .scrollAwareFadeEdges(
                        color = MaterialTheme.colorScheme.background,
                        canScrollLeft = scrollState.canScrollBackward,
                        canScrollRight = scrollState.canScrollForward
                    )
                    .horizontalScroll(scrollState),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                days.forEachIndexed { index, day ->
                    DayTab(
                        day = day,
                        isSelected = day.id == selectedDayId,
                        canMoveBack = index > 0,
                        canMoveForward = index < days.lastIndex,
                        shape = segmentShape(index, segmentCount),
                        onSelect = { onSelect(day.id) },
                        onMoveBack = { days.getOrNull(index - 1)?.let { onReorderDay(day.id, it.id) } },
                        onMoveForward = { days.getOrNull(index + 1)?.let { onReorderDay(day.id, it.id) } }
                    )
                }
            }
            Spacer(Modifier.width(4.dp))
            AddDayTab(
                onClick = onAddDay,
                shape = segmentShape(days.size, segmentCount),
                isFirst = false
            )
            Spacer(Modifier.width(4.dp))
            Box {
                IconButton(
                    onClick = {
                        haptic.perform(TouchRole.TICK)
                        showMenu = true
                    },
                    enabled = selectedDay != null,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag(DayTabsMenuTag)
                ) {
                    Icon(
                        Icons.Default.MoreVert,
                        contentDescription = selectedDay?.let { "More options for ${it.name}" } ?: "Day options",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
                if (selectedDay != null) {
                    IronLogOverflowMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        header = selectedDay.name,
                        offset = DpOffset(0.dp, 4.dp)
                    ) {
                        DayMenuItems(
                            day = selectedDay,
                            canMoveBack = selectedIndex > 0,
                            canMoveForward = selectedIndex < days.lastIndex,
                            onDismiss = { showMenu = false },
                            onRename = { showRename = true },
                            onMoveBack = {
                                days.getOrNull(selectedIndex - 1)?.let { onReorderDay(selectedDay.id, it.id) }
                            },
                            onMoveForward = {
                                days.getOrNull(selectedIndex + 1)?.let { onReorderDay(selectedDay.id, it.id) }
                            },
                            onToggleRestDay = { onToggleRestDay(selectedDay.id) },
                            onDelete = { onRequestDeleteDay(selectedDay.id) }
                        )
                    }
                }
            }
        }
    }
    if (showRename && selectedDay != null) {
        RenameDayDialog(
            name = selectedDay.name,
            onDismiss = { showRename = false },
            onConfirm = { name ->
                showRename = false
                onRenameDay(selectedDay.id, name)
            }
        )
    }
}

@Composable
private fun DayMenuItems(
    day: WorkoutDayDraft,
    canMoveBack: Boolean,
    canMoveForward: Boolean,
    onDismiss: () -> Unit,
    onRename: () -> Unit,
    onMoveBack: () -> Unit,
    onMoveForward: () -> Unit,
    onToggleRestDay: () -> Unit,
    onDelete: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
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
            onDismiss()
            onRename()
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
            onDismiss()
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
            onDismiss()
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
            onDismiss()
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
            onDismiss()
            onDelete()
        }
    )
}

// Dagvælger-ender er pill (24dp ved 48dp højde) og indre led deler 6dp-kanten (DESIGN.md §Spacing & radius).
private fun segmentShape(index: Int, count: Int): Shape = RoundedCornerShape(
    topStart = if (index == 0) 24.dp else 6.dp,
    bottomStart = if (index == 0) 24.dp else 6.dp,
    topEnd = if (index == count - 1) 24.dp else 6.dp,
    bottomEnd = if (index == count - 1) 24.dp else 6.dp
)

@Composable
private fun DayTab(
    day: WorkoutDayDraft,
    isSelected: Boolean,
    canMoveBack: Boolean,
    canMoveForward: Boolean,
    shape: Shape,
    onSelect: () -> Unit,
    onMoveBack: () -> Unit,
    onMoveForward: () -> Unit
) {
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val colors = MaterialTheme.colorScheme
    val contentColor = when {
        day.isRestDay -> colors.onSurfaceVariant
        isSelected -> colors.onSecondaryContainer
        else -> colors.onSurface
    }

    LaunchedEffect(isSelected) {
        if (isSelected) bringIntoViewRequester.bringIntoView()
    }

    Box(
        modifier = Modifier
            .bringIntoViewRequester(bringIntoViewRequester)
            .widthIn(min = 48.dp)
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(if (isSelected) colors.secondaryContainer else Color.Transparent)
            .then(if (isSelected) Modifier else Modifier.border(1.dp, colors.outline, shape))
            .clickable(role = Role.Tab, onClick = onSelect)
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
            }
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (isSelected) {
                Icon(
                    imageVector = Lucide.Check,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            // Rækken scroller, så fulde dagnavne vises også ved fontScale 1,3 (R3:UI-002c).
            Text(
                text = day.name,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AddDayTab(
    onClick: () -> Unit,
    shape: Shape,
    isFirst: Boolean
) {
    val outline = MaterialTheme.colorScheme.outline
    val dash = remember { PathEffect.dashPathEffect(floatArrayOf(12f, 8f)) }
    Box(
        modifier = Modifier
            .widthIn(min = 48.dp)
            .heightIn(min = 48.dp)
            .clip(shape)
            .clickable(onClick = onClick)
            .drawBehind {
                val stroke = 1.dp.toPx()
                val lead = if (isFirst) 24.dp.toPx() else 6.dp.toPx()
                val tail = 24.dp.toPx()
                val path = Path().apply {
                    addRoundRect(
                        RoundRect(
                            left = stroke / 2f,
                            top = stroke / 2f,
                            right = size.width - stroke / 2f,
                            bottom = size.height - stroke / 2f,
                            topLeftCornerRadius = CornerRadius(lead),
                            topRightCornerRadius = CornerRadius(tail),
                            bottomRightCornerRadius = CornerRadius(tail),
                            bottomLeftCornerRadius = CornerRadius(lead)
                        )
                    )
                }
                drawPath(path, outline, style = Stroke(width = stroke, pathEffect = dash))
            }
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "Add day",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1
            )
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
                fontWeight = FontWeight(650),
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
