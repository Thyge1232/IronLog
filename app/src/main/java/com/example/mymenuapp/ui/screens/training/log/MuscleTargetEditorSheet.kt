package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.computeEffectiveTarget
import com.example.mymenuapp.data.models.getDefaultTarget
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.ui.components.IronLogTertiaryButton
import com.example.mymenuapp.ui.components.scrollAwareFadeEdgesVertical
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.RepeatablePressBox
import com.example.mymenuapp.ui.theme.DialogPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.footerTopEdge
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
    val isDirty = MuscleGroup.entries.any { muscle ->
        targetsState[muscle] != (currentBaselines[muscle] ?: getDefaultTarget(muscle))
    }

    // LX22: a scrim tap or swipe-down with edited steppers used to discard everything
    // silently. This is also the sheet rule 21 exists about ("Save All appeared to work
    // and did not"); an editor with that history should not lose edits to a stray tap.
    //
    // The guard must live in confirmValueChange, NOT only in onDismissRequest. M3's sheet
    // hides ITSELF on a scrim tap and calls onDismissRequest afterwards — a dialog shown
    // from there appears over a sheet that is already gone, and "keep editing" has nothing
    // left to keep (verified on the phone; the first version of this fix did exactly that).
    // Returning false here vetoes the hide, so the sheet stays put while the dialog asks.
    val isDirtyNow by rememberUpdatedState(isDirty)
    val sheetState = rememberModalBottomSheetState(
        // MS-01: opening half height left SAVE ALL off-screen, so the guard below fired on a
        // swipe-down for edits the user had no visible way to keep.
        skipPartiallyExpanded = true,
        confirmValueChange = { value ->
            if (value == SheetValue.Hidden && isDirtyNow) {
                showDiscardDialog = true
                false
            } else true
        }
    )
    val requestDismiss: () -> Unit = {
        if (isDirty) showDiscardDialog = true else onDismiss()
    }

    if (showDiscardDialog) {
        IronLogConfirmDialog(
            title = "Discard changes?",
            body = "Your edited targets are not saved yet.",
            confirmLabel = "DISCARD",
            onConfirm = { showDiscardDialog = false; onDismiss() },
            onDismiss = { showDiscardDialog = false },
            dismissLabel = "KEEP EDITING"
        )
    }

    if (showResetDialog) {
        // LX21: this action writes currentBaselines back into the steppers — the user's
        // SAVED values, not the app defaults — and its enabled = isDirty always said so.
        // The old label "Reset to default" promised getDefaultTarget: with the user's own
        // data that would be Quads 14 where their deliberate saved value is 10, so a true
        // to-defaults reset would offer to destroy customisation they made on purpose
        // (rule 20). The behaviour is right; the words now match it.
        IronLogConfirmDialog(
            title = "Undo changes?",
            body = "All targets return to their last saved values.",
            confirmLabel = "UNDO",
            // The haptic that was here now fires inside IronLogConfirmDialog, for every confirm.
            onConfirm = {
                MuscleGroup.entries.forEach { muscle ->
                    targetsState[muscle] = currentBaselines[muscle] ?: getDefaultTarget(muscle)
                }
                showResetDialog = false
            },
            onDismiss = { showResetDialog = false }
        )
    }

    ModalBottomSheet(
        onDismissRequest = requestDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // HEADER (fast søskende)
            Row(
                modifier = Modifier.fillMaxWidth()
                    .padding(horizontal = DialogPadding).padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Configure Volume", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    // The "→ number is what the bar tracks" wording stopped being true when the
                    // muscle bar moved onto rotations: it now scales this weekly figure again,
                    // onto however many days the rotation runs. Say both steps rather than
                    // naming a number the bar no longer prints.
                    // Kept short but not silent: the → is the one thing here that cannot be
                    // worked out from the controls, because it folds in both the block
                    // multiplier and the rotation length. The rest — what a stepper does, what
                    // an eye icon does — the controls say themselves.
                    Text("Weekly baseline. The → is this block's target across your rotation.",
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (activeBlock != null) {
                        Text("Block: ${activeBlock.displayName}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)   // #15 bevaret
                    }
                }
                TextButton(onClick = { showResetDialog = true }, enabled = isDirty) { Text("Undo changes") }
            }
            Spacer(Modifier.height(16.dp))
            // MUSCLE LIST (scrollende; weight sikrer plads til footer, heightIn cap'er på store skærme)
            val listState = rememberLazyListState()
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxWidth()
                    .weight(1f, fill = false)
                    .heightIn(max = 450.dp)
                    // MS-02: the cap always cuts a row, so mark the cut instead of chasing a
                    // height that fits twelve rows and would not fit thirteen.
                    .scrollAwareFadeEdgesVertical(
                        color = MaterialTheme.colorScheme.surface,
                        canScrollUp = listState.canScrollBackward,
                        canScrollDown = listState.canScrollForward
                    ),
                contentPadding = PaddingValues(horizontal = DialogPadding, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(MuscleGroup.entries) { muscle ->
                    val baseline = targetsState[muscle] ?: getDefaultTarget(muscle)
                    val effective = computeEffectiveTarget(muscle, baseline, volumeMultiplier)
                    val isHidden = hiddenMuscles.contains(muscle)
// HIDDEN-AA (SSOT, R3/K24): 0.4f composited onSurface over the white sheet measured
// ≈2.5:1 → AA-fail on bodyLarge SemiBold (= normal text). Raise to the same 0.7f
// receded-floor UnifiedSetRow uses for completed sets (≈6.6:1 on white). Whole-row
// alpha kept on purpose so the hidden row reads as uniformly "receded" — the
// VisibilityOff eye-icon tint below carries the explicit hidden affordance, and the
// stepper staying dimmed-with-the-row reads as "backgrounded", not "disabled" (same
// contract as a completed-but-still-editable set, R4). Alpha-free alternative
// (onSurfaceVariant on name + baseline) is the escape hatch if the composite colour
// ever must go.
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
                                // #12: state + muskelnavn → screen‑reader entydig (ikon‑variant + farve allerede bærer state)
                                contentDescription = if (isHidden) "Show ${
                                    muscle.name.lowercase().replaceFirstChar { it.uppercase(Locale.ENGLISH) }
                                } on volume bar"
                                else "Hide ${
                                    muscle.name.lowercase().replaceFirstChar { it.uppercase(Locale.ENGLISH) }
                                } on volume bar",
                                tint = if (isHidden) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                muscle.name.replaceFirstChar { it.uppercase(Locale.ENGLISH) },
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (activeBlock != null && baseline != effective) {
                                // #2: caption = sekundær undertekst, ikke primær. Nedtonet vægt+farve
                                // så den læses som ét chunk og stepper‑tallet vinder squint‑testen.
                                Text(
                                    "Baseline $baseline → $effective in ${activeBlock.displayName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Normal,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Text(
                                    "Baseline $baseline sets/week",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        // #1: live mutation‑lambdas (læser SnapshotStateMap ved kald‑tid → repeat rammer ikke stale værdi)
                        val onDecrease: () -> Unit = {
                            haptic.perform(TouchRole.TICK)
                            targetsState[muscle] =
                                ((targetsState[muscle] ?: baseline) - 1).coerceAtLeast(2)
                        }
                        val onIncrease: () -> Unit = {
                            haptic.perform(TouchRole.TICK)
                            targetsState[muscle] =
                                ((targetsState[muscle] ?: baseline) + 1).coerceAtMost(36)
                        }
                        val decreaseEnabled = baseline > 2;
                        val increaseEnabled = baseline < 36
                        // #2: WEEKLY‑tag over det dominante tal disambiguerer "hvilket tal styrer jeg".
                        // Centreret, ikke End: End flugter etiketten med stepperens højre kant, altså
                        // med +-knappen — målt 117 px fra tallet den navngiver.
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "WEEKLY",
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
                                    // The row this sits in is a RoundedCornerShape(50) pill.
                                    pressedShape = CircleShape,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Default.Remove, "Decrease",
                                        tint = if (decreaseEnabled) MaterialTheme.colorScheme.onSurface
                                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                                        modifier = Modifier.size(24.dp))
                                }
                                Text(
                                    baseline.toString(),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFeatureSettings = "tnum"
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.width(40.dp)
                                )
                                RepeatablePressBox(
                                    onStep = onIncrease,
                                    enabled = increaseEnabled,
                                    pressedShape = CircleShape,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Default.Add, "Increase",
                                        tint = if (increaseEnabled) MaterialTheme.colorScheme.onSurface
                                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                                        modifier = Modifier.size(24.dp))
                                }
                            }
                        }

                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                    )
                }
            }

            // ACTIONS — the app's fifth footer bar: Surface + shadowElevation 8dp, plus
            // footerTopEdge() because in dark the shadow measures 1.10:1 and is not perceptible
            // (Theme.kt:498). The 24dp Spacer that stood here went with it — a gap above an
            // edged bar reads as a floating strip, and no sibling bar has one.
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth().footerTopEdge()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .padding(horizontal = DialogPadding)
                        .padding(top = 16.dp, bottom = 16.dp)
                        .navigationBarsPadding(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IronLogTertiaryButton(
                        // Through the same guard as the scrim, so the two ways out agree —
                        // the notes sheet routes its Cancel identically.
                        text = "Cancel",
                        onClick = requestDismiss,
                        modifier = Modifier.weight(1f)
                    )
                    IronLogPrimaryButton(
                        text = "Save All",
                        onClick = {
                            onSaveTargets(targetsState.toMap())
                            haptic.perform(TouchRole.COMMIT)
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f),
                        height = SecondaryActionHeight
                    )
                }
            }
        }
    }
}


