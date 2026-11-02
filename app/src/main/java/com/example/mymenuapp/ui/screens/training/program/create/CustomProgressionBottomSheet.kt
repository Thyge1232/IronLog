package com.example.mymenuapp.ui.screens.training.program.create

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Trash2
import com.example.mymenuapp.domain.HardSetConstants
import com.example.mymenuapp.domain.ProgressionEngine
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.domain.ProgressionStrategyParser
import com.example.mymenuapp.ui.components.FlowChipGroup
import com.example.mymenuapp.ui.components.IndustrialStepperCard
import com.example.mymenuapp.ui.components.IronLogBottomSheet
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.ui.components.IronLogFilterChip
import com.example.mymenuapp.ui.components.IronLogSheetFooter
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.ui.components.formatPercent
import com.example.mymenuapp.ui.components.formatRpe
import com.example.mymenuapp.ui.components.formatRpeTarget
import com.example.mymenuapp.ui.components.formatWeight
import com.example.mymenuapp.ui.components.scrollAwareFadeEdgesVertical
import com.example.mymenuapp.ui.theme.CardShadowElevation
import com.example.mymenuapp.ui.theme.IronLogSheetSubtitle
import com.example.mymenuapp.ui.theme.SheetContainer
import com.example.mymenuapp.ui.theme.SheetSectionShape
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList
import kotlinx.serialization.json.Json
import java.util.Locale

private val RPE_PRESETS = persistentListOf(6.5f, 7.0f, 7.5f, 8.0f, 8.5f, 9.0f)

private val BACKOFF_PRESETS = persistentListOf(0.70f, 0.75f, 0.80f, 0.85f, 0.90f)

/** Ved 2,0×skrift er der ikke plads til to kort à 2×48dp + værdiboks; de stables i fuld bredde. */
private const val StepperStackFontScale = 2.0f

/** Back-offs gulves ved RPE 7, så et top-sæt under 7 gør back-offen hårdere end top-sættet og tæller 0 i volumen
 *  (R9:LOGIC-017). Derfor løftes top-RPE, og kun de RPE'er der holder top-sættet over tærsklen udbydes. */
internal fun sanitizeCustomStrategy(s: ProgressionStrategy.RpeAuto): ProgressionStrategy.RpeAuto {
    val withBackoffs =
        if (s.backoffSetCount > 0 && s.backoffPercentage <= 0f) s.copy(backoffPercentage = 0.85f) else s
    return if (withBackoffs.backoffSetCount > 0) {
        withBackoffs.copy(targetRpe = withBackoffs.targetRpe.coerceAtLeast(HardSetConstants.RPE_THRESHOLD))
    } else {
        withBackoffs
    }
}

internal fun customRpePresets(backoffCount: Int) =
    if (backoffCount > 0) RPE_PRESETS.filter { it >= HardSetConstants.RPE_THRESHOLD }.toPersistentList()
    else RPE_PRESETS

/** Back-off-RPE'en er top-RPE − 2 gulvet ved 7, så afstanden afhænger af top-sættet; teksten siger den faktiske. */
internal fun backoffHelpText(topRpe: Float): String {
    val backoff = ProgressionEngine.backoffRpe(topRpe)
    val gap = topRpe - backoff
    val relation = when {
        gap <= 0f -> "the same RPE as the top set"
        gap == 0.5f -> "0.5 RPE under the top set"
        else -> "${formatRpe(gap)} RPE under the top set"
    }
    return "Back-offs are at ${formatRpeTarget(backoff)} — $relation — so they count as volume."
}

/** Top-sættet tæller, fordi arket gulver dets RPE ved 7; hver back-off gør det samme (R9:LOGIC-017). */
internal fun volumeSetsText(backoffCount: Int): String {
    val backoffs = if (backoffCount == 1) "1 back-off" else "$backoffCount back-offs"
    return "1 top set + $backoffs = ${backoffCount + 1} hard sets in volume."
}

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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CustomProgressionBottomSheet(
    jsonParser: Json,
    initialJson: String?,
    slot: ExerciseSlotDraft,
    onDismiss: () -> Unit,
    onSave: (newJson: String, newRpe: String, newReps: String, newIncrement: Float) -> Unit,
    dayName: String? = null,
    currentPreset: ProgressionPreset = ProgressionPreset.CUSTOM,
    onApplyShortcut: (ProgressionPreset) -> Unit = {}
) {
    val haptic = LocalHapticFeedback.current

    fun defaultStrategy() = ProgressionStrategy.RpeAuto(
        targetRpe = 9.0f,
        targetReps = 8,
        backoffPercentage = 0.85f,
        backoffSetCount = 1,
        smallestIncrementKg = slot.preferredIncrementKg
    )


    var strategy by rememberSaveable(slot.uiKey, initialJson, stateSaver = RpeAutoSaver) {
        mutableStateOf(
            if (initialJson.isNullOrEmpty()) {
                sanitizeCustomStrategy(
                    ProgressionStrategy.RpeAuto(
                        targetRpe = slot.rpe.toFloatOrNull() ?: 9.0f,
                        targetReps = slot.reps.toIntOrNull() ?: 8,
                        backoffPercentage = 0.85f,
                        backoffSetCount = 1,
                        smallestIncrementKg = slot.preferredIncrementKg
                    )
                )
            } else {
                val parsed = ProgressionStrategyParser.parseOrNull(initialJson, jsonParser)
                    as? ProgressionStrategy.RpeAuto
                    ?: defaultStrategy()
                sanitizeCustomStrategy(parsed.copy(backoffSetCount = parsed.backoffSetCount.coerceAtLeast(1)))
            }
        )
    }

    // P14: veto i confirmValueChange, ikke onDismissRequest — M3 skjuler arket før
    // onDismissRequest kaldes (samme som MuscleTargetEditorSheet).
    val initialStrategyJson = rememberSaveable(slot.uiKey, initialJson) {
        jsonParser.encodeToString(ProgressionStrategy.serializer(), strategy)
    }
    val currentStrategyJson = remember(strategy) {
        jsonParser.encodeToString(ProgressionStrategy.serializer(), strategy)
    }
    var showDiscardDialog by rememberSaveable { mutableStateOf(false) }
    val isDirtyNow by rememberUpdatedState(currentStrategyJson != initialStrategyJson)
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
        if (currentStrategyJson != initialStrategyJson) showDiscardDialog = true else onDismiss()
    }
    if (showDiscardDialog) {
        IronLogConfirmDialog(
            title = "Discard changes?",
            body = "Discard uncommitted custom progression settings?",
            confirmLabel = "Discard",
            onConfirm = { showDiscardDialog = false; onDismiss() },
            onDismiss = { showDiscardDialog = false },
            dismissLabel = "Keep editing",
            icon = Lucide.Trash2
        )
    }
    IronLogBottomSheet(
        onDismissRequest = requestDismiss,
        sheetState = sheetState,
        header = {
            IronLogSheetHeader(
                onClose = {
                    haptic.perform(TouchRole.TICK)
                    requestDismiss()
                },
                subtitle = listOfNotNull(
                    slot.exerciseName,
                    dayName?.takeIf { it.isNotBlank() }
                ).joinToString(" · "),
                closeContentDescription = "Close custom progression"
            ) {
                Column {
                    Text(
                        "Custom progression",
                        modifier = Modifier.semantics { heading() }
                    )
                    // Egen linje: delt med navnet blev "independent of the block" klippet ved 2× (R9:A11Y-006).
                    Text(
                        text = "independent of the block",
                        style = IronLogSheetSubtitle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        footer = {
            IronLogSheetFooter(
                primaryText = "Apply strategy",
                onPrimaryClick = {
                    haptic.perform(TouchRole.COMMIT)
                    val jsonString = jsonParser.encodeToString(ProgressionStrategy.serializer(), strategy)
                    val rpeStr = "%.1f".format(Locale.US, strategy.targetRpe)
                    val repsStr = strategy.targetReps.toString()
                    onSave(jsonString, rpeStr, repsStr, strategy.smallestIncrementKg)
                },
                secondaryText = "Cancel",
                onSecondaryClick = requestDismiss
            )
        }
    ) {
        val scrollState = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .scrollAwareFadeEdgesVertical(
                    color = SheetContainer,
                    canScrollUp = scrollState.canScrollBackward,
                    canScrollDown = scrollState.canScrollForward
                )
                .verticalScroll(scrollState)
                .padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SheetGroupLabel("SHORTCUTS")
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CUSTOM_SHORTCUT_PRESETS.forEach { preset ->
                        IronLogFilterChip(
                            selected = currentPreset == preset,
                            onClick = {
                                haptic.perform(TouchRole.TICK)
                                onApplyShortcut(preset)
                            },
                            label = { Text(preset.tagLabel()) }
                        )
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SheetGroupLabel("TARGET RPE (TOP SET)")
                FlowChipGroup(
                    items = customRpePresets(strategy.backoffSetCount),
                    selected = setOf(strategy.targetRpe),
                    onSelect = { rpe -> strategy = sanitizeCustomStrategy(strategy.copy(targetRpe = rpe)) },
                    label = { formatRpe(it) }
                )
            }
            val stackSteppers = LocalDensity.current.fontScale >= StepperStackFontScale
            if (stackSteppers) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RepsAndBackoffsSteppers(
                        strategy = strategy,
                        onStrategyChange = { strategy = it },
                        cardModifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RepsAndBackoffsSteppers(
                        strategy = strategy,
                        onStrategyChange = { strategy = it },
                        cardModifier = Modifier.weight(1f)
                    )
                }
            }
            if (strategy.backoffSetCount > 0) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SheetGroupLabel("BACK-OFF INTENSITY")
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BACKOFF_PRESETS.forEach { pct ->
                            IronLogFilterChip(
                                selected = strategy.backoffPercentage == pct,
                                onClick = { strategy = strategy.copy(backoffPercentage = pct) },
                                label = {
                                    Text(formatPercent(pct * 100))
                                }
                            )
                        }
                    }
                }
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = SheetSectionShape,
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                shadowElevation = CardShadowElevation
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SheetGroupLabel("STRATEGY PREVIEW")
                    val topWeight = slot.weight.toDoubleOrNull()?.takeIf { it > 0.0 }
                    val backoff = remember(slot.weight, strategy) {
                        topWeight?.let {
                            ProgressionEngine.calculatePreviewBackoffs(
                                topWeight = it,
                                topRpe = strategy.targetRpe,
                                strategy = strategy
                            ).firstOrNull()
                        }
                    }
                    PreviewRow(
                        label = "Top set",
                        value = buildString {
                            append("1 × ${strategy.targetReps}")
                            if (topWeight != null) append(" · ${formatWeight(topWeight)} kg")
                            append(" ${formatRpeTarget(strategy.targetRpe)}")
                        }
                    )
                    PreviewRow(
                        label = "Back-offs",
                        value = if (backoff != null) {
                            logBackoffLine(backoff, strategy.backoffSetCount)
                        } else {
                            "${strategy.backoffSetCount} × ${strategy.targetReps} · " +
                                formatPercent(strategy.backoffPercentage * 100) +
                                " ${formatRpeTarget(ProgressionEngine.backoffRpe(strategy.targetRpe))}"
                        },
                        detail = if (backoff != null && topWeight != null) {
                            backoffPercentLine(topWeight, strategy.backoffPercentage, strategy.smallestIncrementKg)
                        } else null
                    )
                    Text(
                        text = backoffHelpText(strategy.targetRpe),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = volumeSetsText(strategy.backoffSetCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun RepsAndBackoffsSteppers(
    strategy: ProgressionStrategy.RpeAuto,
    onStrategyChange: (ProgressionStrategy.RpeAuto) -> Unit,
    cardModifier: Modifier
) {
    IndustrialStepperCard(
        label = "Reps",
        value = strategy.targetReps.toString(),
        onDecrease = { onStrategyChange(strategy.copy(targetReps = (strategy.targetReps - 1).coerceAtLeast(1))) },
        onIncrease = { onStrategyChange(strategy.copy(targetReps = strategy.targetReps + 1)) },
        modifier = cardModifier,
        decreaseEnabled = strategy.targetReps > 1
    )
    IndustrialStepperCard(
        label = "Back-offs",
        onIncrease = {
            onStrategyChange(
                sanitizeCustomStrategy(
                    strategy.copy(backoffSetCount = (strategy.backoffSetCount + 1).coerceAtMost(5))
                )
            )
        },
        value = strategy.backoffSetCount.toString(),
        onDecrease = { onStrategyChange(strategy.copy(backoffSetCount = (strategy.backoffSetCount - 1).coerceAtLeast(1))) },
        modifier = cardModifier,
        decreaseEnabled = strategy.backoffSetCount > 1,
        increaseEnabled = strategy.backoffSetCount < 5
    )
}

@Composable
internal fun PreviewRow(
    label: String,
    value: String,
    detail: String? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (detail != null) {
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
