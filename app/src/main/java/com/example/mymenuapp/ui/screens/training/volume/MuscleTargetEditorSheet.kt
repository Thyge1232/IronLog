package com.example.mymenuapp.ui.screens.training.volume

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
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
import com.example.mymenuapp.ui.components.IndustrialStepperButton
import com.example.mymenuapp.ui.components.displayName
import com.example.mymenuapp.ui.components.formatMultiplier
import com.example.mymenuapp.ui.components.scrollAwareFadeEdgesVertical
import com.example.mymenuapp.ui.theme.SheetContainer
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import java.util.Locale

private val TargetsMapSaver = listSaver<SnapshotStateMap<MuscleGroup, Int>, String>(
    save = { map -> map.map { "${it.key.name}:${it.value}" } },
    restore = { list ->
        mutableStateMapOf<MuscleGroup, Int>().apply {
            list.forEach { item ->
                val parts = item.split(':')
                if (parts.size == 2) {
                    try {
                        runCatching { MuscleGroup.valueOf(parts[0]) }.getOrNull()?.let { put(it, parts[1].toInt()) }
                    } catch (_: Exception) {}
                }
            }
        }
    }
)

private val VisibleMapSaver = listSaver<SnapshotStateMap<MuscleGroup, Boolean>, String>(
    save = { map -> map.map { "${it.key.name}:${it.value}" } },
    restore = { list ->
        mutableStateMapOf<MuscleGroup, Boolean>().apply {
            list.forEach { item ->
                val parts = item.split(':')
                if (parts.size == 2) {
                    try {
                        runCatching { MuscleGroup.valueOf(parts[0]) }.getOrNull()?.let { put(it, parts[1].toBoolean()) }
                    } catch (_: Exception) {}
                }
            }
        }
    }
)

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
    onToggleVisibility: (MuscleGroup) -> Unit = {},
    onSaveHiddenMuscles: ((Set<MuscleGroup>) -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    var showResetDialog by rememberSaveable { mutableStateOf(false) }
    var showDiscardDialog by rememberSaveable { mutableStateOf(false) }
    val targetsState = rememberSaveable(currentBaselines, saver = TargetsMapSaver) {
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
    val visibleState = rememberSaveable(hiddenMuscles, saver = VisibleMapSaver) {
        mutableStateMapOf<MuscleGroup, Boolean>().apply {
            MuscleGroup.entries.forEach { muscle -> this[muscle] = muscle !in hiddenMuscles }
        }
    }
    val openingVisible = remember(hiddenMuscles) {
        MuscleGroup.entries.associateWith { it !in hiddenMuscles }
    }
    val isDirty by remember(openingTargets, openingVisible) {
        derivedStateOf {
            MuscleGroup.entries.any { muscle ->
                (targetsState[muscle] ?: getDefaultTarget(muscle)) != openingTargets.getValue(muscle) ||
                    (visibleState[muscle] ?: true) != openingVisible.getValue(muscle)
            }
        }
    }
    val currentIsDirty by rememberUpdatedState(isDirty)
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
            if (target == SheetValue.Hidden && currentIsDirty) {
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
            body = "Changes to baselines and visibility are lost.",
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
            body = "Baselines and visibility return to when you opened this sheet.",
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
                    val newHidden = MuscleGroup.entries.filterTo(mutableSetOf()) {
                        !(visibleState[it] ?: true)
                    }
                    if (onSaveHiddenMuscles != null) {
                        if (newHidden != hiddenMuscles) {
                            onSaveHiddenMuscles(newHidden)
                        }
                    } else {
                        MuscleGroup.entries.forEach { muscle ->
                            if ((visibleState[muscle] ?: true) == (muscle in hiddenMuscles)) {
                                onToggleVisibility(muscle)
                            }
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
                    canScrollUp = { listState.canScrollBackward },
                    canScrollDown = { listState.canScrollForward }
                ),
            contentPadding = PaddingValues(bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            itemsIndexed(
                MuscleGroup.entries,
                key = { _, muscle -> muscle.name },
                contentType = { _, _ -> "muscle_target_row" }
            ) { index, muscle ->
                val baseline = targetsState[muscle] ?: getDefaultTarget(muscle)
                val effective = computeEffectiveTarget(
                    muscle, baseline, volumeMultiplier, rotationDays = rotationDays
                )
                val isVisible = visibleState[muscle] ?: (muscle !in hiddenMuscles)
                val muscleName =
                    muscle.name.lowercase().replaceFirstChar { it.uppercase(Locale.ENGLISH) }
                val fontScale = LocalDensity.current.fontScale
                val decreaseEnabled = baseline > 2
                val increaseEnabled = baseline < 36

                TargetRowTile(
                    shape = ledgerTileShape(
                        isFirst = index == 0,
                        isLast = index == MuscleGroup.entries.lastIndex
                    )
                ) {
                    if (fontScale >= 1.3f) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 64.dp)
                                .padding(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Switch(
                                    checked = isVisible,
                                    onCheckedChange = {
                                        haptic.perform(if (isVisible) TouchRole.TOGGLE_OFF else TouchRole.TOGGLE_ON)
                                        visibleState[muscle] = !isVisible
                                    },
                                    modifier = Modifier.semantics {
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
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (activeBlock != null) {
                                            "$baseline\u00A0sets/week · target $effective per rotation"
                                        } else {
                                            "$baseline\u00A0sets/week"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IndustrialStepperButton(
                                    icon = Icons.Default.Remove,
                                    onClick = {
                                        targetsState[muscle] =
                                            ((targetsState[muscle] ?: baseline) - 1).coerceAtLeast(2)
                                    },
                                    enabled = decreaseEnabled,
                                    repeatable = true,
                                    label = "Decrease ${muscle.displayName()}",
                                    shape = RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp, topEnd = 6.dp, bottomEnd = 6.dp)
                                )
                                Text(
                                    baseline.toString(),
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight(650)),
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.widthIn(min = 32.dp)
                                )
                                IndustrialStepperButton(
                                    icon = Icons.Default.Add,
                                    onClick = {
                                        targetsState[muscle] =
                                            ((targetsState[muscle] ?: baseline) + 1).coerceAtMost(36)
                                    },
                                    enabled = increaseEnabled,
                                    repeatable = true,
                                    label = "Increase ${muscle.displayName()}",
                                    shape = RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 24.dp, bottomEnd = 24.dp)
                                )
                            }
                        }
                    } else {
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
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (activeBlock != null) {
                                        "$baseline sets/week · target $effective per rotation"
                                    } else {
                                        "$baseline sets/week"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            IndustrialStepperButton(
                                icon = Icons.Default.Remove,
                                onClick = {
                                    targetsState[muscle] =
                                        ((targetsState[muscle] ?: baseline) - 1).coerceAtLeast(2)
                                },
                                enabled = decreaseEnabled,
                                repeatable = true,
                                label = "Decrease ${muscle.displayName()}",
                                shape = RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp, topEnd = 6.dp, bottomEnd = 6.dp)
                            )
                            Text(
                                baseline.toString(),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight(650)),
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.widthIn(min = 32.dp)
                            )
                            IndustrialStepperButton(
                                icon = Icons.Default.Add,
                                onClick = {
                                    targetsState[muscle] =
                                        ((targetsState[muscle] ?: baseline) + 1).coerceAtMost(36)
                                },
                                enabled = increaseEnabled,
                                repeatable = true,
                                label = "Increase ${muscle.displayName()}",
                                shape = RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 24.dp, bottomEnd = 24.dp)
                            )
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
                append("Only primary muscles count.")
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
