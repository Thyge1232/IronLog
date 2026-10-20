package com.example.mymenuapp.ui.screens.training.program.create

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.example.mymenuapp.domain.ProgressionEngine
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import com.example.mymenuapp.ui.components.horizontalFadeEdges
import com.example.mymenuapp.ui.components.scrollAwareFadeEdgesVertical
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.example.mymenuapp.ui.components.formatWeight
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.ui.components.IronLogTertiaryButton
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IndustrialSectionCard
import com.example.mymenuapp.ui.components.IndustrialStepperCard
import com.example.mymenuapp.ui.components.IronLogFilterChip
import com.example.mymenuapp.ui.theme.footerTopEdge
import com.example.mymenuapp.ui.theme.DataFontFamily
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SheetFooterPadding
import com.example.mymenuapp.ui.theme.SheetPadding
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import java.util.Locale
import kotlin.math.roundToInt

private val RPE_PRESETS = persistentListOf(6.5f, 7.0f, 7.5f, 8.0f, 8.5f, 9.0f)

private val BACKOFF_PRESETS = persistentListOf(0.70f, 0.75f, 0.80f, 0.85f, 0.90f)

private fun sanitizeBackoffInvariant(s: ProgressionStrategy.RpeAuto): ProgressionStrategy.RpeAuto =
    if (s.backoffSetCount > 0 && s.backoffPercentage <= 0f) s.copy(backoffPercentage = 0.85f) else s
private val RpeAutoSaver = listSaver<ProgressionStrategy.RpeAuto, Any>(
    save = { listOf(it.targetRpe, it.targetReps, it.backoffPercentage, it.backoffSetCount, it.smallestIncrementKg) },
    restore = { list ->
        ProgressionStrategy.RpeAuto(
            targetRpe = list[0] as Float,
            targetReps = list[1] as Int,
            backoffPercentage = list[2] as Float,
            backoffSetCount = list[3] as Int,
            smallestIncrementKg = list[4] as Float
        )
    }
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomProgressionBottomSheet(
    jsonParser: Json,
    initialJson: String?,
    slot: ExerciseSlotDraft,
    onDismiss: () -> Unit,
    onSave: (newJson: String, newRpe: String, newReps: String, newIncrement: Float) -> Unit
) {
    val haptic = LocalHapticFeedback.current

    fun defaultStrategy() = ProgressionStrategy.RpeAuto(
        targetRpe = 9.0f,
        targetReps = 8,
        backoffPercentage = 0.85f,
        backoffSetCount = 1,
        smallestIncrementKg = slot.preferredIncrementKg
    )


    var strategy by rememberSaveable(slot.id, initialJson, stateSaver = RpeAutoSaver) {
        mutableStateOf(
            if (initialJson.isNullOrEmpty()) {
                ProgressionStrategy.RpeAuto(
                    targetRpe = slot.rpe.toFloatOrNull() ?: 9.0f,
                    targetReps = slot.reps.toIntOrNull() ?: 8,
                    backoffPercentage = 0.85f,
                    backoffSetCount = 1,
                    smallestIncrementKg = slot.preferredIncrementKg
                )
            } else {
                try {
                    val parsed = jsonParser.decodeFromString<ProgressionStrategy>(initialJson) as? ProgressionStrategy.RpeAuto
                        ?: defaultStrategy()
                    sanitizeBackoffInvariant(parsed.copy(backoffSetCount = parsed.backoffSetCount.coerceAtLeast(1)))
                } catch (e: Exception) {
                    defaultStrategy()
                }
            }
        )
    }

    val backoffScrollState = rememberScrollState()
    val backoffChipBounds = remember { mutableStateMapOf<Float, Pair<Float, Float>>() }
    var backoffRowWidthPx by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(strategy.backoffPercentage) {
        // Vent på at row width er kendt (onGloballyPositioned kan ikke være kaldt endnu)
        snapshotFlow { backoffRowWidthPx }
            .first { it > 0f }
        // Vent på at chip bounds er kendt for den valgte procent
        snapshotFlow { backoffChipBounds[strategy.backoffPercentage] }
            .first { it != null }
        val bounds = backoffChipBounds[strategy.backoffPercentage] ?: return@LaunchedEffect
        val (left, right) = bounds
        val target = ((left + right) / 2f - backoffRowWidthPx / 2f)
            .coerceAtLeast(0f)
            .roundToInt()
        backoffScrollState.scrollTo(target)
    }
    // P14: this editor used to be the only one of the three that discarded silently on a
    // scrim tap. Same veto as MuscleTargetEditorSheet, and for the same reason it lives in
    // confirmValueChange rather than onDismissRequest: M3 hides the sheet BEFORE calling
    // onDismissRequest, so a dialog raised only from there guards a sheet that is already gone.
    val initialStrategy = remember(slot.id, initialJson) { strategy }
    var showDiscardDialog by rememberSaveable { mutableStateOf(false) }
    val isDirtyNow by rememberUpdatedState(strategy != initialStrategy)
    val sheetState = rememberModalBottomSheetState(
        // MS-01: opening half height cut the sheet at Backoff Intensity and left APPLY
        // STRATEGY off-screen, so the guard below fired on edits the user could not keep.
        skipPartiallyExpanded = true,
        confirmValueChange = { value ->
            if (value == SheetValue.Hidden && isDirtyNow) {
                showDiscardDialog = true
                false
            } else true
        }
    )
    val requestDismiss: () -> Unit = {
        if (strategy != initialStrategy) showDiscardDialog = true else onDismiss()
    }
    if (showDiscardDialog) {
        IronLogConfirmDialog(
            title = "Discard changes?",
            body = "Discard uncommitted custom progression settings?",
            confirmLabel = "DISCARD",
            onConfirm = { showDiscardDialog = false; onDismiss() },
            onDismiss = { showDiscardDialog = false },
            dismissLabel = "KEEP EDITING"
        )
    }
        ModalBottomSheet(
            onDismissRequest = requestDismiss,
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // ── HEADER ── outside the scrolling Column, so the sheet keeps its name and the
            // exercise it is editing while you work down it. Both fit on this device at a normal
            // type scale, which is exactly why this was easy to miss: the sheet only scrolls once
            // the type grows or the screen shrinks, and that is when knowing which exercise you
            // are rewriting matters most.
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = SheetPadding, vertical = 16.dp)) {
                Text(
                    "PROGRESSION MODEL",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    slot.exerciseName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            val scrollState = rememberScrollState()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(scrollState)
                    .scrollAwareFadeEdgesVertical(
                        color = MaterialTheme.colorScheme.surface,
                        canScrollUp = scrollState.canScrollBackward,
                        canScrollDown = scrollState.canScrollForward
                    )
                    .padding(horizontal = SheetPadding)
                    .padding(bottom = 16.dp)
            ) {
                IndustrialSectionCard {
                    Text(
                        "Target RPE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        RPE_PRESETS.chunked(3).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowItems.forEach { rpe ->
                                    IronLogFilterChip(
                                        selected = strategy.targetRpe == rpe,
                                        onClick = { strategy = strategy.copy(targetRpe = rpe) },
                                        modifier = Modifier.weight(1f),
                                        label = {
                                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                                Text(
                                                    "%.1f".format(Locale.US, rpe),
                                                    fontWeight = if (strategy.targetRpe == rpe) FontWeight.Bold else FontWeight.Medium,
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontFamily = DataFontFamily,
                                                        fontFeatureSettings = "tnum"
                                                    ),
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                // ── TARGET REPS & BACKOFF SETS (STEPPERS) ──
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IndustrialStepperCard(
                        label = "Reps",
                        value = strategy.targetReps.toString(),
                        onDecrease = { strategy = strategy.copy(targetReps = (strategy.targetReps - 1).coerceAtLeast(1)) },
                        onIncrease = { strategy = strategy.copy(targetReps = strategy.targetReps + 1) },
                        modifier = Modifier.weight(1f),
                        decreaseEnabled = strategy.targetReps > 1
                    )
                    IndustrialStepperCard(
                        label = "Backoffs",
                        onIncrease = {
                            strategy = sanitizeBackoffInvariant(
                                strategy.copy(backoffSetCount = (strategy.backoffSetCount + 1).coerceAtMost(5))
                            )
                        },
                        value = strategy.backoffSetCount.toString(),
                        onDecrease = { strategy = strategy.copy(backoffSetCount = (strategy.backoffSetCount - 1).coerceAtLeast(1)) },
                        modifier = Modifier.weight(1f),
                        decreaseEnabled = strategy.backoffSetCount > 1,
                        increaseEnabled = strategy.backoffSetCount < 5
                    )
                }
                // ── BACKOFF INTENSITY ──
                if (strategy.backoffSetCount > 0) {
                    Spacer(modifier = Modifier.height(16.dp))
                    IndustrialSectionCard {
                        Text(
                            "Backoff Intensity",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onGloballyPositioned { backoffRowWidthPx = it.size.width.toFloat() }
                                .horizontalScroll(backoffScrollState)
                                // X1: 0.08 pinned — was this file's default via the now-deleted copy.
                                .horizontalFadeEdges(
                                    MaterialTheme.colorScheme.surfaceVariant, 0.08f
                                ),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BACKOFF_PRESETS.forEach { pct ->
                                IronLogFilterChip(
                                    selected = strategy.backoffPercentage == pct,
                                    onClick = { strategy = strategy.copy(backoffPercentage = pct) },
                                    // #5i: record each chip's content-x so the LaunchedEffect
                                    // above can center the selected one. positionInParent() is
                                    // layout-space (scroll-independent), which is what scrollTo
                                    // expects as an offset.
                                    modifier = Modifier.onGloballyPositioned { coords ->
                                        val left = coords.positionInParent().x
                                        backoffChipBounds[pct] = left to (left + coords.size.width)
                                    },
                                    label = {
                                        Text(
                                            "-${((1 - pct) * 100).roundToInt()}%",
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontFamily = DataFontFamily,
                                                fontFeatureSettings = "tnum"
                                            )
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
                // ── LIVE PREVIEW ──
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "Strategy Preview",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        PreviewRow(
                            label = "Top Set",
                            volume = "1 × ${strategy.targetReps}",
                            detail = "RPE ${"%.1f".format(Locale.US, strategy.targetRpe)}",
                            isPrimary = true
                        )
                        if (strategy.backoffSetCount > 0) {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 8.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                            )
                            // The percentage lives on the selected Backoff Intensity chip a few
                            // rows up, so repeating it here spent the one slot that could carry
                            // something the sheet does not already say. The kilos come from
                            // ProgressionEngine, the same call BackoffSetsInfoDialog uses, so the
                            // number previewed here cannot drift from the one the session builds.
                            // Falls back to the percentage when no top weight is set yet, because
                            // then the engine has nothing to scale from.
                            val backoffDetail = remember(slot.weight, strategy) {
                                val top = slot.weight.toDoubleOrNull()
                                val previewed = if (top != null && top > 0.0) {
                                    ProgressionEngine.calculatePreviewBackoffs(
                                        topWeight = top,
                                        topRpe = strategy.targetRpe,
                                        strategy = strategy
                                    ).firstOrNull()
                                } else null
                                previewed?.let { "≈ ${formatWeight(it.weight)} kg (−${((1 - strategy.backoffPercentage) * 100).roundToInt()}%)" }
                                    ?: "−${((1 - strategy.backoffPercentage) * 100).roundToInt()}% (${(strategy.backoffPercentage * 100).roundToInt()}% load)"
                            }
                            PreviewRow(
                                label = "Backoffs",
                                volume = "${strategy.backoffSetCount} × ${strategy.targetReps}",
                                detail = backoffDetail,
                                isPrimary = false
                            )
                        }
                    }
                }
            }
            // ── STICKY FOOTER ──
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth().footerTopEdge()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(SheetFooterPadding),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IronLogTertiaryButton(
                        // Through the same guard as the scrim, so the two ways out agree.
                        // MS-03: through the text overload, so this footer cannot spell its
                        // own label differently from Apply Strategy beside it.
                        text = "Cancel",
                        onClick = requestDismiss,
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.large
                    )
                    IronLogPrimaryButton(
                        text = "Apply Strategy",
                        onClick = {
                            haptic.perform(TouchRole.COMMIT)
                            val jsonString = jsonParser.encodeToString(ProgressionStrategy.serializer(), strategy)
                            val rpeStr = "%.1f".format(Locale.US, strategy.targetRpe)
                            val repsStr = strategy.targetReps.toString()
                            onSave(jsonString, rpeStr, repsStr, strategy.smallestIncrementKg)
                        },
                        modifier = Modifier.weight(1f),
                        height = SecondaryActionHeight,
                        // shapes.large (12dp), not the 8dp default — kept as it was. Both
                        // sheet APPLY buttons use it; whether that is intended is P4's question.
                        shape = MaterialTheme.shapes.large
                    )
                }
            }
        }
    }
}
@Composable
private fun PreviewRow(
    label: String,
    volume: String,
    detail: String,
    isPrimary: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isPrimary) FontWeight.Bold else FontWeight.Normal,
                color = if (isPrimary) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Text(
            volume,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = DataFontFamily,
                fontFeatureSettings = "tnum",
                fontWeight = FontWeight.Bold
            ),
            color = if (isPrimary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.width(16.dp))

        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant, // Tonal baggrund for read-only preview
            shape = MaterialTheme.shapes.small
        ) {
            Text(
                detail,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = DataFontFamily,
                    fontFeatureSettings = "tnum",
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}
