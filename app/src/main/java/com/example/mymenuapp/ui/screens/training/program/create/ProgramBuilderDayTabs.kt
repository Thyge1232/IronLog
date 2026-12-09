package com.example.mymenuapp.ui.screens.training.program.create

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.mymenuapp.ui.components.IronLogTertiaryButton
import com.example.mymenuapp.ui.components.IronLogTextField
import com.example.mymenuapp.ui.components.scrollAwareFadeEdgesHorizontal
import com.example.mymenuapp.ui.theme.DialogShape
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SpatialFastSpring
import com.example.mymenuapp.ui.theme.motionEnabled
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
    onDuplicateDay: (Long) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val selectedIndex = days.indexOfFirst { it.id == selectedDayId }
    val selectedDay = days.getOrNull(selectedIndex)
    val haptic = LocalHapticFeedback.current
    val isLargeFont = LocalDensity.current.fontScale >= 1.3f
    val motion = motionEnabled()
    var showMenu by remember { mutableStateOf(false) }
    var showRename by rememberSaveable { mutableStateOf(false) }
    // Dage fra første ikke-tomme liste animeres ikke ind (asynkron indlæsning); kun nyoprettede gør.
    var seenDayKeys by remember { mutableStateOf<Set<Long>?>(null) }
    LaunchedEffect(days) {
        if (seenDayKeys == null && days.isNotEmpty()) {
            seenDayKeys = days.mapTo(HashSet()) { it.uiKey }
        }
    }
    val initialDayKeys = seenDayKeys
    Column(
        modifier = modifier
            .testTag(DayTabsRowTag)
            .fillMaxWidth()
            .padding(horizontal = ScreenPadding, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (days.isEmpty()) {
            AddDayTab(onClick = onAddDay, showLabel = true)
        } else {
            if (isLargeFont) {
                val listState = rememberLazyListState()
                LaunchedEffect(selectedDayId, days.size) {
                    if (selectedIndex in days.indices) {
                        if (motion) listState.animateScrollToItem(selectedIndex)
                        else listState.scrollToItem(selectedIndex)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    LazyRow(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .scrollAwareFadeEdgesHorizontal(
                                color = MaterialTheme.colorScheme.background,
                                canScrollStart = { listState.canScrollBackward },
                                canScrollEnd = { listState.canScrollForward }
                            ),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        itemsIndexed(days, key = { _, day -> day.uiKey }) { index, day ->
                            DayTab(
                                day = day,
                                isSelected = day.id == selectedDayId,
                                animateIn = initialDayKeys != null && day.uiKey !in initialDayKeys,
                                canMoveBack = index > 0,
                                canMoveForward = index < days.lastIndex,
                                onSelect = { onSelect(day.id) },
                                onMoveBack = { days.getOrNull(index - 1)?.let { onReorderDay(day.id, it.id) } },
                                onMoveForward = { days.getOrNull(index + 1)?.let { onReorderDay(day.id, it.id) } }
                            )
                        }
                    }
                    AddDayTab(onClick = onAddDay, showLabel = false)
                }
            } else {
                // Dagene ombrydes ved normal skrift, så alle dage og "+" altid er synlige (#111).
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    days.forEachIndexed { index, day ->
                        key(day.uiKey) {
                            DayTab(
                                day = day,
                                isSelected = day.id == selectedDayId,
                                animateIn = initialDayKeys != null && day.uiKey !in initialDayKeys,
                                canMoveBack = index > 0,
                                canMoveForward = index < days.lastIndex,
                                onSelect = { onSelect(day.id) },
                                onMoveBack = { days.getOrNull(index - 1)?.let { onReorderDay(day.id, it.id) } },
                                onMoveForward = { days.getOrNull(index + 1)?.let { onReorderDay(day.id, it.id) } }
                            )
                        }
                    }
                    AddDayTab(onClick = onAddDay, showLabel = false)
                }
            }
            if (selectedDay != null) {
                val daySummary = when {
                    selectedDay.isRestDay -> "Rest day"
                    selectedDay.exercises.isEmpty() -> "No exercises"
                    selectedDay.exercises.size == 1 -> "1 exercise"
                    else -> "${selectedDay.exercises.size} exercises"
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${selectedDay.name} · $daySummary",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(4.dp))
                    Box {
                        IconButton(
                            onClick = {
                                haptic.perform(TouchRole.TICK)
                                showMenu = true
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag(DayTabsMenuTag)
                        ) {
                            Icon(
                                Icons.Default.MoreVert,
                                contentDescription = "More options for ${selectedDay.name}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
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
                                onDuplicate = { onDuplicateDay(selectedDay.id) },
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
    onDuplicate: () -> Unit,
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
        text = { Text("Duplicate day") },
        leadingIcon = {
            Icon(
                Icons.Default.ContentCopy,
                null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp)
            )
        },
        onClick = {
            haptic.perform(TouchRole.TICK)
            onDismiss()
            onDuplicate()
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

// Dagfanerne er pill-chips (24dp ved 48dp højde); segment-kanter giver ikke mening, når rækken ombrydes (#111).
private val DayChipShape = RoundedCornerShape(24.dp)

private val SpatialFastColorSpring = spring<Color>(dampingRatio = 0.9f, stiffness = 1400f)

@Composable
private fun DayTab(
    day: WorkoutDayDraft,
    isSelected: Boolean,
    animateIn: Boolean,
    canMoveBack: Boolean,
    canMoveForward: Boolean,
    onSelect: () -> Unit,
    onMoveBack: () -> Unit,
    onMoveForward: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val motion = motionEnabled()
    // Ny dag fader/skalerer ind; uden motion står den i sluttilstanden fra første frame.
    val enter = remember { Animatable(if (animateIn && motion) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (enter.value < 1f) enter.animateTo(1f, SpatialFastSpring)
    }
    val background = animateColorAsState(
        targetValue = if (isSelected) colors.secondaryContainer else Color.Transparent,
        animationSpec = if (motion) SpatialFastColorSpring else snap(),
        label = "dayTabBackground"
    )
    val contentColor = when {
        day.isRestDay -> colors.onSurfaceVariant
        isSelected -> colors.onSecondaryContainer
        else -> colors.onSurface
    }

    Box(
        modifier = Modifier
            .graphicsLayer {
                val t = enter.value
                alpha = t.coerceIn(0f, 1f)
                scaleX = 0.8f + 0.2f * t
                scaleY = 0.8f + 0.2f * t
            }
            .widthIn(min = 48.dp)
            .heightIn(min = 48.dp)
            .clip(DayChipShape)
            .drawBehind { drawRect(background.value) }
            .then(if (isSelected) Modifier else Modifier.border(1.dp, colors.outline, DayChipShape))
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
            // Fulde dagnavne; rækken ombrydes ved fontScale 1,3 i stedet for at afkorte (R3:UI-002c).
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
    showLabel: Boolean
) {
    val outline = MaterialTheme.colorScheme.outline
    val dash = remember { PathEffect.dashPathEffect(floatArrayOf(12f, 8f)) }
    Box(
        modifier = Modifier
            .widthIn(min = 48.dp)
            .heightIn(min = 48.dp)
            .clip(DayChipShape)
            .clickable(onClick = onClick)
            .then(if (showLabel) Modifier else Modifier.semantics { contentDescription = "Add day" })
            .drawWithCache {
                val stroke = 1.dp.toPx()
                val radius = CornerRadius(24.dp.toPx())
                val path = Path().apply {
                    addRoundRect(
                        RoundRect(
                            left = stroke / 2f,
                            top = stroke / 2f,
                            right = size.width - stroke / 2f,
                            bottom = size.height - stroke / 2f,
                            topLeftCornerRadius = radius,
                            topRightCornerRadius = radius,
                            bottomRightCornerRadius = radius,
                            bottomLeftCornerRadius = radius
                        )
                    )
                }
                val strokeStyle = Stroke(width = stroke, pathEffect = dash)
                onDrawBehind {
                    drawPath(path, outline, style = strokeStyle)
                }
            }
            .padding(horizontal = if (showLabel) 12.dp else 0.dp),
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
            if (showLabel) {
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
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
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
                onClick = commit
            )
        },
        dismissButton = {
            IronLogTertiaryButton(
                text = "Cancel",
                onClick = {
                    haptic.perform(TouchRole.TICK)
                    onDismiss()
                }
            )
        }
    )
}
