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
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.computeEffectiveTarget
import com.example.mymenuapp.data.models.getDefaultTarget
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IronLogTertiaryButton
import com.example.mymenuapp.ui.components.RepeatablePressBox
import com.example.mymenuapp.ui.components.displayName
import com.example.mymenuapp.ui.components.scrollAwareFadeEdgesVertical
import com.example.mymenuapp.ui.theme.DataFontFamily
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
    val isDirty = remember(targetsState.toMap(), currentBaselines) {
        targetsState != currentBaselines
    }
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
                // #5: top-aligned — Undo er en handling ved titlen, ikke en medcentreret
                // kontrol mod en flerlinjers headerkolonne.
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "WEEKLY SET TARGETS",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    // #2: prose i Inter (bodySmall), ikke mono labelSmall (K13).
                    Text("Weekly baseline. The → is this block's target across your rotation.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (activeBlock != null) {
                        Text("Block: ${activeBlock.displayName}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                // #5: MS-03 — handlings-label i uppercase Bold labelLarge, 48dp minimum.
                TextButton(
                    onClick = { showResetDialog = true },
                    enabled = isDirty,
                    modifier = Modifier.heightIn(min = SecondaryActionHeight)
                ) {
                    Text(
                        "Undo changes".uppercase(Locale.ENGLISH),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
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
                items(MuscleGroup.entries, key = { it.name }) { muscle ->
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
                                tint = if (isHidden) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                                // #6: 20dp, appens row-ikon-konvention (P28/K16); IconButtonen bevarer sit 48dp-target.
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            // #1: title case via displayName() (SSOT, Formatters.kt) — samme tier som LedgerRowView.
                            Text(
                                muscle.displayName(),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (activeBlock != null && baseline != effective) {
                                // #2: caption = sekundær undertekst, ikke primær. Nedtonet vægt+farve
                                // så den læses som ét chunk og stepper‑tallet vinder squint‑testen.
                                Text(
                                    "Baseline $baseline → $effective in ${activeBlock.displayName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Normal,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Text(
                                    "Baseline $baseline sets/week",
                                    style = MaterialTheme.typography.bodySmall,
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
                                // #3: semantics på press-boxen som IndustrialStepperButton —
                                // description hører på det klikbare element, ikke på Icon-barnet.
                                RepeatablePressBox(
                                    onStep = onDecrease,
                                    enabled = decreaseEnabled,
                                    // The row this sits in is a RoundedCornerShape(50) pill.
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
                                // #7: titleLarge DataFont Bold — samme tier som IndustrialStepperCard.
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
                    // #4: DividerHairline-SSOT (outlineVariant, 1dp) — samme linje som LedgerRowView.
                    // #9: kun mellem rækker. Den trailing divider efter sidste row doublerede
                    // footer-skellet (to parallelle linjer i dark: row-divider + footerTopEdge).
                    if (muscle != MuscleGroup.entries.last()) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 4.dp),
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                    }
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