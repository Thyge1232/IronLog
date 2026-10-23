package com.example.mymenuapp.ui.screens.training.volume

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import com.example.mymenuapp.ui.components.IronLogSheetSection
import com.example.mymenuapp.ui.components.RepeatablePressBox
import com.example.mymenuapp.ui.components.displayName
import com.example.mymenuapp.ui.components.scrollAwareFadeEdgesVertical
import com.example.mymenuapp.ui.theme.DataFontFamily
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SheetSectionContainer
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Target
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
    val isDirty = targetsState.toMap() != openingTargets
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
            body = "You have modified muscle targets. Discarding will revert to previous baselines.",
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
            body = "This will restore your targets to the values they had when opening this sheet.",
            confirmLabel = "Reset",
            onConfirm = {
                targetsState.clear()
                MuscleGroup.entries.forEach { muscle ->
                    targetsState[muscle] = currentBaselines[muscle] ?: getDefaultTarget(muscle)
                }
                showResetDialog = false
            },
            onDismiss = { showResetDialog = false }
        )
    }
    IronLogBottomSheet(
        onDismissRequest = requestDismiss,
        sheetState = sheetState,
        header = {
            IronLogSheetHeader(
                onClose = requestDismiss,
                icon = Lucide.Target,
                subtitle = activeBlock?.let { "Block: ${it.displayName}" } ?: "Weekly baseline",
                closeContentDescription = "Close weekly set targets"
            ) {
                Text(
                    "Weekly set targets",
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
                    haptic.perform(TouchRole.COMMIT)
                    onDismiss()
                },
                secondaryText = "Cancel",
                onSecondaryClick = requestDismiss
            )
        }
    ) {
        Spacer(Modifier.height(16.dp))
        val listState = rememberLazyListState()
        IronLogSheetSection(title = null) {
            if (activeBlock != null || isDirty) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 8.dp, top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (activeBlock != null) {
                        Text(
                            "The → is this block's target across your rotation.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                    if (isDirty) {
                        TextButton(
                            onClick = { showResetDialog = true },
                            modifier = Modifier.heightIn(min = SecondaryActionHeight)
                        ) {
                            Text(
                                "Undo changes",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxWidth()
                    .weight(1f, fill = false)
                    .heightIn(max = 450.dp)
                    .scrollAwareFadeEdgesVertical(
                        color = SheetSectionContainer,
                        canScrollUp = listState.canScrollBackward,
                        canScrollDown = listState.canScrollForward
                    ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(MuscleGroup.entries, key = { it.name }) { muscle ->
                    val baseline = targetsState[muscle] ?: getDefaultTarget(muscle)
                    val effective = computeEffectiveTarget(
                        muscle, baseline, volumeMultiplier, rotationDays = rotationDays
                    )
                    val isHidden = hiddenMuscles.contains(muscle)
                    // HIDDEN-AA: 0.7f keeps ≈6.6:1 (0.4f gave ≈2.5:1).
                    val rowAlpha = if (isHidden) 0.7f else 1f
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .alpha(rowAlpha),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = {
                            haptic.perform(TouchRole.TICK)
                            onToggleVisibility(muscle)
                        }, modifier = Modifier.padding(end = 8.dp)) {
                            Icon(
                                imageVector = if (isHidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (isHidden) "Show ${
                                    muscle.name.lowercase().replaceFirstChar { it.uppercase(Locale.ENGLISH) }
                                } on volume bar"
                                else "Hide ${
                                    muscle.name.lowercase().replaceFirstChar { it.uppercase(Locale.ENGLISH) }
                                } on volume bar",
                                tint = if (isHidden) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                muscle.displayName(),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (activeBlock != null && baseline != effective) {
                                Text(
                                    "Baseline $baseline → $effective in ${activeBlock.displayName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Text(
                                    "Baseline $baseline\u00A0sets/week",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        val onDecrease: () -> Unit = {
                            targetsState[muscle] =
                                ((targetsState[muscle] ?: baseline) - 1).coerceAtLeast(2)
                        }
                        val onIncrease: () -> Unit = {
                            targetsState[muscle] =
                                ((targetsState[muscle] ?: baseline) + 1).coerceAtMost(36)
                        }
                        val decreaseEnabled = baseline > 2;
                        val increaseEnabled = baseline < 36
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "Weekly",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 2.dp)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically, modifier = Modifier
                                    .background(
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                        RoundedCornerShape(50)
                                    )
                                    .padding(horizontal = 4.dp)
                            ) {
                                RepeatablePressBox(
                                    onStep = onDecrease,
                                    enabled = decreaseEnabled,
                                    pressedShape = CircleShape,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .semantics {
                                            role = Role.Button
                                            contentDescription = "Decrease ${muscle.displayName()}"
                                        }
                                ) {
                                    Icon(Icons.Default.Remove, null,
                                        tint = if (decreaseEnabled) MaterialTheme.colorScheme.onSurface
                                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                                        modifier = Modifier.size(24.dp))
                                }
                                Text(
                                    baseline.toString(),
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = DataFontFamily,
                                        fontFeatureSettings = "tnum",
                                        fontWeight = FontWeight.Bold
                                    ),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.widthIn(min = 40.dp)
                                )
                                RepeatablePressBox(
                                    onStep = onIncrease,
                                    enabled = increaseEnabled,
                                    pressedShape = CircleShape,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .semantics {
                                            role = Role.Button
                                            contentDescription = "Increase ${muscle.displayName()}"
                                        }
                                ) {
                                    Icon(Icons.Default.Add, null,
                                        tint = if (increaseEnabled) MaterialTheme.colorScheme.onSurface
                                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                                        modifier = Modifier.size(24.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}