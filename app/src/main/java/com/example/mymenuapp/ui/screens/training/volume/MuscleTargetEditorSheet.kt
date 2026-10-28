package com.example.mymenuapp.ui.screens.training.volume

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.computeEffectiveTarget
import com.example.mymenuapp.data.models.getDefaultTarget
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.RotationCalculator
import com.example.mymenuapp.ui.components.IronLogBottomSheet
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import com.example.mymenuapp.ui.components.IronLogSheetFooter
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.ui.components.RepeatablePressBox
import com.example.mymenuapp.ui.components.displayName
import com.example.mymenuapp.ui.components.formatMultiplier
import com.example.mymenuapp.ui.components.scrollAwareFadeEdgesVertical
import com.example.mymenuapp.ui.theme.SheetContainer
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MuscleTargetEditorSheet(
    currentBaselines: Map<MuscleGroup, Int>,
    hiddenMuscles: Set<MuscleGroup>,
    activeBlock: BlockType?,
    /** Null = no active block. Passed in, not derived here: deriving it needs the week too. */
    volumeMultiplier: Float?,
    rotationDays: Int = RotationCalculator.DEFAULT_LENGTH_DAYS,
    onDismiss: () -> Unit,
    onSaveTargets: (Map<MuscleGroup, Int>) -> Unit,
    onToggleVisibility: (MuscleGroup) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var showResetDialog by rememberSaveable { mutableStateOf(false) }
    var showDiscardDialog by rememberSaveable { mutableStateOf(false) }
    val targetsState = remember {
        mutableStateMapOf<MuscleGroup, Int>().apply {
            MuscleGroup.entries.forEach { muscle ->
                this[muscle] = currentBaselines[muscle] ?: getDefaultTarget(muscle)
            }
        }
    }
    val openingTargets = remember(currentBaselines) {
        MuscleGroup.entries.associateWith { currentBaselines[it] ?: getDefaultTarget(it) }
    }
    // Synlighed buffres som stepperne; først Save all skriver den (R4:UX-011b).
    val visibleState = remember {
        mutableStateMapOf<MuscleGroup, Boolean>().apply {
            MuscleGroup.entries.forEach { muscle -> this[muscle] = muscle !in hiddenMuscles }
        }
    }
    val openingVisible = remember(hiddenMuscles) {
        MuscleGroup.entries.associateWith { it !in hiddenMuscles }
    }
    val visibilityDirty = MuscleGroup.entries.any { muscle ->
        (visibleState[muscle] ?: true) != openingVisible.getValue(muscle)
    }
    val isDirty = targetsState.toMap() != openingTargets || visibilityDirty
    val requestDismiss = {
        if (isDirty) {
            showDiscardDialog = true
        } else {
            onDismiss()
        }
    }
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { target ->
            if (target == SheetValue.Hidden && isDirty) {
                showDiscardDialog = true
                false
            } else {
                true
            }
        }
    )
    if (showDiscardDialog) {
        IronLogConfirmDialog(
            title = "Discard volume changes?",
            body = "You have modified baselines or visibility. Discarding reverts to the saved values.",
            confirmLabel = "Discard",
            onConfirm = {
                showDiscardDialog = false
                onDismiss()
            },
            onDismiss = { showDiscardDialog = false }
        )
    }
    if (showResetDialog) {
        IronLogConfirmDialog(
            title = "Reset to previous baselines?",
            body = "This restores baselines and visibility to the values they had when you opened this sheet.",
            confirmLabel = "Reset",
            onConfirm = {
                targetsState.clear()
                MuscleGroup.entries.forEach { muscle ->
                    targetsState[muscle] = currentBaselines[muscle] ?: getDefaultTarget(muscle)
                    visibleState[muscle] = openingVisible.getValue(muscle)
                }
                showResetDialog = false
            },
            onDismiss = { showResetDialog = false }
        )
    }

    val subtitle = if (activeBlock != null) {
        buildString {
            append("Block: ")
            append(activeBlock.displayName)
            if (volumeMultiplier != null) {
                append(" · ×")
                append(formatMultiplier(volumeMultiplier))
            }
        }
    } else {
        "No active block"
    }

    IronLogBottomSheet(
        onDismissRequest = requestDismiss,
        sheetState = sheetState,
        header = {
            IronLogSheetHeader(
                onClose = requestDismiss,
                subtitle = subtitle,
                closeContentDescription = "Close weekly baselines"
            ) {
                Text(
                    "Weekly baselines",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        footer = {
            IronLogSheetFooter(
                primaryText = "Save all",
                onPrimaryClick = {
                    onSaveTargets(targetsState.toMap())
                    MuscleGroup.entries.forEach { muscle ->
                        if ((visibleState[muscle] ?: true) == (muscle in hiddenMuscles)) {
                            onToggleVisibility(muscle)
                        }
                    }
                    haptic.perform(TouchRole.COMMIT)
                    onDismiss()
                },
                secondaryText = "Undo changes",
                onSecondaryClick = { showResetDialog = true },
                secondaryEnabled = isDirty
            )
        }
    ) {
        Spacer(Modifier.height(16.dp))
        val listState = rememberLazyListState()
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 450.dp)
                .scrollAwareFadeEdgesVertical(
                    color = SheetContainer,
                    canScrollUp = listState.canScrollBackward,
                    canScrollDown = listState.canScrollForward
                ),
            contentPadding = PaddingValues(bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            itemsIndexed(MuscleGroup.entries, key = { _, muscle -> muscle.name }) { index, muscle ->
                val baseline = targetsState[muscle] ?: getDefaultTarget(muscle)
                val effective = computeEffectiveTarget(
                    muscle, baseline, volumeMultiplier, rotationDays = rotationDays
                )
                val isVisible = visibleState[muscle] ?: (muscle !in hiddenMuscles)
                val muscleName =
                    muscle.name.lowercase().replaceFirstChar { it.uppercase(Locale.ENGLISH) }
                TargetRowTile(
                    shape = ledgerTileShape(
                        isFirst = index == 0,
                        isLast = index == MuscleGroup.entries.lastIndex
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 64.dp)
                            .padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Switch(
                            checked = isVisible,
                            onCheckedChange = {
                                haptic.perform(if (isVisible) TouchRole.TOGGLE_OFF else TouchRole.TOGGLE_ON)
                                visibleState[muscle] = !isVisible
                            },
                            modifier = Modifier
                                .semantics {
                                    contentDescription = if (isVisible) {
                                        "Hide $muscleName on volume bar"
                                    } else {
                                        "Show $muscleName on volume bar"
                                    }
                                }
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                muscle.displayName(),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight(650)),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (activeBlock != null) {
                                    "Baseline $baseline · this\u00A0block\u00A0$effective"
                                } else {
                                    "Baseline $baseline\u00A0sets/week"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        val decreaseEnabled = baseline > 2
                        val increaseEnabled = baseline < 36
                        StepButton(
                            shape = RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp, topEnd = 6.dp, bottomEnd = 6.dp),
                            description = "Decrease ${muscle.displayName()}",
                            enabled = decreaseEnabled,
                            onStep = {
                                targetsState[muscle] =
                                    ((targetsState[muscle] ?: baseline) - 1).coerceAtLeast(2)
                            }
                        ) {
                            Icon(Icons.Default.Remove, null, modifier = Modifier.size(24.dp))
                        }
                        Text(
                            baseline.toString(),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight(650)),
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            softWrap = false,
                            // Tavlens 32dp er et minimum; bredden vokser med "20" ved stor skrift.
                            modifier = Modifier.widthIn(min = 32.dp)
                        )
                        StepButton(
                            shape = RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 24.dp, bottomEnd = 24.dp),
                            description = "Increase ${muscle.displayName()}",
                            enabled = increaseEnabled,
                            onStep = {
                                targetsState[muscle] =
                                    ((targetsState[muscle] ?: baseline) + 1).coerceAtMost(36)
                            }
                        ) {
                            Icon(Icons.Default.Add, null, modifier = Modifier.size(24.dp))
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = buildString {
                if (activeBlock != null && volumeMultiplier != null) {
                    append("Baseline × ")
                    append(formatMultiplier(volumeMultiplier))
                    append(" in ")
                    append(activeBlock.displayName)
                    append(", rounded to whole sets per rotation. ")
                }
                append("Volume cockpit compares against these. Only primary muscles count.")
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun TargetRowTile(
    shape: Shape,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest
    ) {
        content()
    }
}

@Composable
private fun StepButton(
    shape: Shape,
    description: String,
    enabled: Boolean,
    onStep: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .border(1.dp, MaterialTheme.colorScheme.outline, shape)
    ) {
        RepeatablePressBox(
            onStep = onStep,
            enabled = enabled,
            pressedShape = shape,
            modifier = Modifier
                .fillMaxSize()
                .semantics {
                    role = Role.Button
                    contentDescription = description
                }
        ) {
            Box(contentAlignment = Alignment.Center) {
                CompositionLocalProvider(
                    LocalContentColor provides
                        if (enabled) MaterialTheme.colorScheme.onSecondaryContainer
                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                ) {
                    content()
                }
            }
        }
    }
}
