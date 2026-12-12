package com.example.mymenuapp.ui.screens.training.program.create

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ArrowLeftRight
import com.composables.icons.lucide.ChevronDown
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.ChevronUp
import com.composables.icons.lucide.GripVertical
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.NotebookPen
import com.composables.icons.lucide.SlidersHorizontal
import com.composables.icons.lucide.Timer
import com.composables.icons.lucide.Trash2
import com.example.mymenuapp.domain.ProgressionEngine
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.domain.ProgressionStrategyParser
import com.example.mymenuapp.domain.volume.stripCode
import com.example.mymenuapp.ui.components.IronLogRestDurationMenu
import com.example.mymenuapp.ui.components.IronLogSettingRow
import com.example.mymenuapp.ui.components.ProgressionPresetTag
import com.example.mymenuapp.ui.components.equipmentBrandText
import com.example.mymenuapp.ui.components.formatComputedKg
import com.example.mymenuapp.ui.components.formatPercent
import com.example.mymenuapp.ui.components.formatRestTime
import com.example.mymenuapp.ui.components.formatRpeTarget
import com.example.mymenuapp.ui.components.formatRpeText
import com.example.mymenuapp.ui.components.formatWeight
import com.example.mymenuapp.ui.screens.training.exercises.library.brandDisplayName
import com.example.mymenuapp.ui.screens.training.log.ExerciseNotesSheet
import com.example.mymenuapp.ui.theme.CardContainer
import com.example.mymenuapp.ui.theme.CardHairline
import com.example.mymenuapp.ui.theme.CardShadowElevation
import com.example.mymenuapp.ui.theme.CardShape
import com.example.mymenuapp.ui.theme.InputShape
import com.example.mymenuapp.ui.theme.LocalIsDarkTheme
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.groupedHorizontalItemShape
import com.example.mymenuapp.ui.theme.groupedVerticalCardShape
import com.example.mymenuapp.ui.theme.motionEnabled
import com.example.mymenuapp.ui.theme.perform
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ExerciseSlotCard(
    slot: ExerciseSlotDraft,
    dayName: String?,
    blockPreview: BlockDefaultPreview?,
    jsonParser: Json,
    dragHandleModifier: Modifier?,
    onCellTap: (SlotField) -> Unit,
    onSwipeStep: (SlotField, Int) -> Unit,
    onUpdatePreset: (ProgressionPreset) -> Unit,
    onSetDoubleProgressionRange: (Int, Int) -> Unit,
    onSaveCustom: (String, String, String, Float) -> Unit,
    onRemove: () -> Unit,
    onSaveNotes: (String?) -> Unit,
    onFetchHistoryNotes: suspend (Long) -> List<Pair<String, String>>,
    onFetchNextSessionReps: suspend (Long) -> Int? = { null },
    onFetchNextSessionRpe: suspend (Long) -> Float? = { null },
    today: LocalDate,
    isActive: Boolean = false,
    isNumpadOpen: Boolean = false,
    index: Int = 0,
    count: Int = 1,
    restSeconds: Int? = null,
    defaultRestSeconds: Int = 180,
    onSetWeightIncrement: (Float) -> Unit = {},
    onReplace: () -> Unit = {},
    onSetRestSeconds: (Int) -> Unit = {},
    isExpanded: Boolean = false,
    activeField: SlotField? = null,
    onToggleExpand: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showStrategySheet by rememberSaveable { mutableStateOf(false) }
    var openCustomOnSheetOpen by rememberSaveable { mutableStateOf(false) }
    var showSetsInfo by rememberSaveable { mutableStateOf(false) }
    var showNotesSheet by rememberSaveable { mutableStateOf(false) }
    var showRestMenu by rememberSaveable { mutableStateOf(false) }
    var nextSessionReps by remember(slot.id) { mutableStateOf<Int?>(null) }
    var nextSessionRpe by remember(slot.id) { mutableStateOf<Float?>(null) }
    LaunchedEffect(slot.id, isExpanded) {
        if (isExpanded) {
            nextSessionReps = onFetchNextSessionReps(slot.id)
            nextSessionRpe = onFetchNextSessionRpe(slot.id)
        }
    }

    val haptic = LocalHapticFeedback.current
    val setsRequester = remember { BringIntoViewRequester() }
    val repsRequester = remember { BringIntoViewRequester() }
    val weightRequester = remember { BringIntoViewRequester() }
    val rpeRequester = remember { BringIntoViewRequester() }
    LaunchedEffect(isExpanded, isActive, activeField) {
        if (!isExpanded || !isActive) return@LaunchedEffect
        when (activeField) {
            SlotField.SETS -> setsRequester.bringIntoView()
            SlotField.REPS -> repsRequester.bringIntoView()
            SlotField.WEIGHT -> weightRequester.bringIntoView()
            SlotField.RPE -> rpeRequester.bringIntoView()
            null -> Unit
        }
    }

    val parsedStrategy = remember(slot.progressionStrategyJson, jsonParser) {
        ProgressionStrategyParser.parseOrNull(slot.progressionStrategyJson, jsonParser)
    }
    val backoffStrategy = remember(parsedStrategy) {
        parsedStrategy?.takeIf { ProgressionEngine.producesBackoffs(it) } as? ProgressionStrategy.RpeAuto
    }
    val topWeight = remember(slot.weight) { slot.weight.toDoubleOrNull()?.takeIf { it > 0.0 } }
    val previewBackoffs = remember(backoffStrategy, topWeight, slot.rpe) {
        if (backoffStrategy == null || topWeight == null) {
            emptyList()
        } else {
            ProgressionEngine.calculatePreviewBackoffs(
                topWeight = topWeight,
                topRpe = slot.rpe.toFloatOrNull() ?: backoffStrategy.targetRpe,
                strategy = backoffStrategy
            )
        }
    }
    val backoffCount = remember(previewBackoffs, backoffStrategy) {
        (previewBackoffs.size.takeIf { it > 0 } ?: backoffStrategy?.backoffSetCount)?.takeIf { it > 0 }
    }
    val setsLocked = backoffStrategy != null
    val displayReps = nextSessionReps?.toString() ?: slot.reps
    val lockedSetsValue = lockedSetsText(slot, backoffCount)

    val doubleProgression = parsedStrategy as? ProgressionStrategy.DoubleProgression
    val doubleMinReps = doubleProgression?.minReps ?: slot.reps.toIntOrNull() ?: 8
    val doubleMaxReps = doubleProgression?.maxReps ?: doubleMinReps + 4

    val blockLabel = remember(blockPreview) {
        blockPreview?.let {
            "${it.blockType.stripCode}, Week ${it.weekInBlock} of ${it.blockType.maxWeeks}"
        }
    }
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
    val cardShape: Shape = if (isExpanded) CardShape else groupedVerticalCardShape(index, count)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = if (isExpanded) 8.dp else 0.dp),
        shape = cardShape,
        color = CardContainer,
        border = when {
            isActive -> BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
            isExpanded -> BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
            LocalIsDarkTheme.current ?: isSystemInDarkTheme() -> null
            else -> BorderStroke(1.dp, CardHairline)
        },
        shadowElevation = CardShadowElevation
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (motionEnabled()) Modifier.animateContentSize() else Modifier)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = {
                        haptic.perform(TouchRole.TICK)
                        onToggleExpand()
                    })
                    .padding(start = 8.dp, top = 8.dp, end = 16.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .then(dragHandleModifier ?: Modifier),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Lucide.GripVertical,
                        contentDescription = "Reorder ${slot.exerciseName}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = buildAnnotatedString {
                            append(slot.exerciseName)
                            equipmentText(slot)?.let { equipment ->
                                withStyle(SpanStyle(color = mutedColor)) {
                                    append(" \u00B7\u00A0")
                                    append(equipment)
                                }
                            }
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = prescriptionText(slot, backoffCount),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                ProgressionPresetTag(
                    label = slot.progressionPreset.tagLabel(),
                    onClick = {
                        openCustomOnSheetOpen = false
                        showStrategySheet = true
                    },
                    modifier = Modifier.padding(start = 8.dp)
                )
            }

            if (isExpanded) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ProgressionButton(
                        preset = slot.progressionPreset,
                        onClick = {
                            openCustomOnSheetOpen = false
                            showStrategySheet = true
                        }
                    )
                    if (setsLocked) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            SheetFieldCell(
                                label = "Sets",
                                value = lockedSetsValue,
                                shape = InputShape,
                                locked = true,
                                onClick = { showSetsInfo = true },
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (backoffCount != null && backoffCount > 0) {
                                Text(
                                    text = setsFollowText(slot.progressionPreset, blockLabel, backoffCount),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                TextButton(
                                    onClick = {
                                        haptic.perform(TouchRole.TICK)
                                        openCustomOnSheetOpen = true
                                        showStrategySheet = true
                                    },
                                    modifier = Modifier.heightIn(min = SecondaryActionHeight),
                                    contentPadding = PaddingValues(horizontal = 0.dp)
                                ) {
                                    Text(
                                        text = "Switch to Custom",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val cellCount = if (setsLocked) 3 else 4
                        var cellIndex = 0
                        if (!setsLocked) {
                            SheetFieldCell(
                                label = "Sets",
                                value = slot.sets,
                                shape = groupedHorizontalItemShape(cellIndex++, cellCount),
                                isActive = isActive && activeField == SlotField.SETS,
                                bringIntoViewRequester = setsRequester,
                                onClick = { onCellTap(SlotField.SETS) },
                                onSwipeStep = { delta -> onSwipeStep(SlotField.SETS, delta) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        SheetFieldCell(
                            label = "Reps",
                            value = repsCellText(slot, nextSessionReps),
                            shape = groupedHorizontalItemShape(cellIndex++, cellCount),
                            isActive = isActive && activeField == SlotField.REPS,
                            bringIntoViewRequester = repsRequester,
                            onClick = { onCellTap(SlotField.REPS) },
                            onSwipeStep = { delta -> onSwipeStep(SlotField.REPS, delta) },
                            modifier = Modifier.weight(1f)
                        )
                        SheetFieldCell(
                            label = "kg",
                            value = slot.weight.ifEmpty { "-" },
                            shape = groupedHorizontalItemShape(cellIndex++, cellCount),
                            isActive = isActive && activeField == SlotField.WEIGHT,
                            placeholder = slot.weight.isEmpty(),
                            bringIntoViewRequester = weightRequester,
                            onClick = { onCellTap(SlotField.WEIGHT) },
                            onSwipeStep = { delta -> onSwipeStep(SlotField.WEIGHT, delta) },
                            modifier = Modifier.weight(1f)
                        )
                        SheetFieldCell(
                            label = "RPE",
                            value = slot.rpe,
                            shape = groupedHorizontalItemShape(cellIndex, cellCount),
                            isActive = isActive && activeField == SlotField.RPE,
                            bringIntoViewRequester = rpeRequester,
                            onClick = { onCellTap(SlotField.RPE) },
                            onSwipeStep = { delta -> onSwipeStep(SlotField.RPE, delta) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    updatedByWorkoutLine(slot.previousTargetWeight, slot.weight.toDoubleOrNull())?.let { line ->
                        Text(
                            text = line,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (backoffStrategy != null && topWeight != null && previewBackoffs.isNotEmpty()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = InputShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            shadowElevation = CardShadowElevation
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SheetGroupLabel("What the log will show")
                                PreviewRow(
                                    label = "Top set",
                                    value = logTopSetLine(
                                        slot = slot,
                                        topWeight = topWeight,
                                        reps = displayReps,
                                        nextRpe = nextSessionRpe
                                    ),
                                    detail = if (nextSessionReps != null || nextSessionRpe != null) {
                                        "From last session"
                                    } else null
                                )
                                PreviewRow(
                                    label = "Back-offs",
                                    value = logBackoffLine(previewBackoffs.first(), previewBackoffs.size),
                                    detail = backoffPercentLine(
                                        topWeight,
                                        backoffStrategy.backoffPercentage,
                                        backoffStrategy.smallestIncrementKg
                                    )
                                )
                            }
                        }
                    }
                    IronLogSettingRow(
                        icon = Lucide.NotebookPen,
                        label = "Notes",
                        subtitle = slot.notes?.takeIf { it.isNotBlank() },
                        onClick = {
                            haptic.perform(TouchRole.TICK)
                            showNotesSheet = true
                        }
                    ) {
                        Icon(
                            Lucide.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Box {
                        IronLogSettingRow(
                            icon = Lucide.Timer,
                            label = "Default rest timer",
                            subtitle = restSeconds?.let { formatRestTime(it) }
                                ?: "Default (${formatRestTime(defaultRestSeconds)})",
                            onClick = {
                                haptic.perform(TouchRole.TICK)
                                showRestMenu = true
                            }
                        ) {
                            Icon(
                                Lucide.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IronLogRestDurationMenu(
                            expanded = showRestMenu,
                            onDismissRequest = { showRestMenu = false },
                            selectedSeconds = restSeconds ?: defaultRestSeconds,
                            header = restSeconds
                                ?.let { "Rest time \u00B7 ${formatRestTime(it)}" }
                                ?: "Rest time",
                            onSelect = { seconds ->
                                showRestMenu = false
                                onSetRestSeconds(seconds)
                            }
                        )
                    }
                    IronLogSettingRow(
                        icon = Lucide.ArrowLeftRight,
                        label = "Replace exercise",
                        onClick = {
                            haptic.perform(TouchRole.TICK)
                            onReplace()
                        }
                    ) {
                        Icon(
                            Lucide.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = {
                                haptic.perform(TouchRole.TICK)
                                onToggleExpand()
                            },
                            modifier = Modifier.heightIn(min = SecondaryActionHeight)
                        ) {
                            Icon(
                                imageVector = Lucide.ChevronUp,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Collapse")
                        }
                        TextButton(
                            onClick = {
                                haptic.perform(TouchRole.REJECT)
                                onRemove()
                            },
                            modifier = Modifier.heightIn(min = SecondaryActionHeight)
                        ) {
                            Icon(
                                imageVector = Lucide.Trash2,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Remove from day",
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSetsInfo && backoffStrategy != null) {
        BackoffSetsInfoDialog(
            strategy = backoffStrategy,
            topWeight = slot.weight.toDoubleOrNull(),
            topRpe = slot.rpe.toFloatOrNull() ?: backoffStrategy.targetRpe,
            topReps = slot.reps,
            onDismiss = { showSetsInfo = false }
        )
    }
    if (showStrategySheet) {
        ProgressionSheet(
            currentPreset = slot.progressionPreset,
            exerciseName = slot.exerciseName,
            onSelectPreset = { preset ->
                onUpdatePreset(preset)
                if (preset.pickerChoice() != ProgressionPreset.CUSTOM &&
                    preset != ProgressionPreset.DOUBLE_PROGRESSION
                ) {
                    showStrategySheet = false
                    openCustomOnSheetOpen = false
                }
            },
            onDismiss = {
                showStrategySheet = false
                openCustomOnSheetOpen = false
            },
            equipment = equipmentText(slot),
            dayName = dayName,
            blockPreview = blockPreview,
            incrementKg = slot.preferredIncrementKg,
            minReps = doubleMinReps,
            maxReps = doubleMaxReps,
            onDoubleProgressionRange = onSetDoubleProgressionRange,
            onSelectIncrement = onSetWeightIncrement,
            slot = slot,
            jsonParser = jsonParser,
            initialCustomExpanded = openCustomOnSheetOpen,
            onSaveCustom = { newJson, newRpe, newReps, newIncrement ->
                showStrategySheet = false
                openCustomOnSheetOpen = false
                onSaveCustom(newJson, newRpe, newReps, newIncrement)
            }
        )
    }
    if (showNotesSheet) {
        ExerciseNotesSheet(
            exerciseName = slot.exerciseName,
            initialNotes = slot.notes.orEmpty(),
            exerciseId = slot.exerciseId,
            onDismiss = { showNotesSheet = false },
            onSaveNotes = { notes ->
                onSaveNotes(notes)
                showNotesSheet = false
            },
            onFetchHistoryNotes = onFetchHistoryNotes,
            today = today
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProgressionButton(preset: ProgressionPreset, onClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    Surface(
        onClick = {
            haptic.perform(TouchRole.TICK)
            onClick()
        },
        shape = InputShape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = SecondaryActionHeight)
                .padding(start = 16.dp, top = 8.dp, end = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Progression",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = preset.tagLabel(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Icon(
                Lucide.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

// #35: back-off-sættet er ét top-sæt plus strategiens back-offs (ProgressionEngine.topSetCount).
internal fun backoffSetsText(reps: String, backoffCount: Int): String =
    "1 × $reps + $backoffCount back-off"

/** The Sets cell describes the slot's own reps, not the reps the next session may start with (R7:LOGIC-009). */
internal fun lockedSetsText(slot: ExerciseSlotDraft, backoffCount: Int?): String =
    backoffCount?.let { backoffSetsText(slot.reps, it) } ?: slot.sets

/** Loggen starter med næste pas' RPE, når den findes, ellers slottets (som LoggingRepository, #76). */
internal fun logTopSetLine(slot: ExerciseSlotDraft, topWeight: Double, reps: String, nextRpe: Float? = null): String =
    buildString {
        append("1 × $reps · ${formatWeight(topWeight)} kg")
        val rpe = nextRpe?.takeIf { it > 0f }?.let { formatRpeTarget(it) } ?: formatRpeText(slot.rpe)
        if (rpe.isNotBlank()) append(" $rpe")
    }

/** Shared by both previews: computed kg on the 0,1 kg step with no bare ".0", as the board shows "85 kg". */
internal fun logBackoffLine(backoff: ProgressionEngine.BackoffMetrics, count: Int): String =
    "$count × ${backoff.reps} · ${trimmedKg(backoff.weight)} kg ${formatRpeTarget(backoff.rpe)}"

/** Hele regnestykket ét sted (R9:UX-039): "85% of 102.5 kg = 87.1 → 85 kg"; pilen vises kun, når trinnet ændrer kg. */
internal fun backoffPercentLine(
    topWeight: Double,
    percentage: Float,
    smallestIncrementKg: Float = 0.1f
): String {
    val raw = topWeight * percentage
    val floored = ProgressionEngine.floorToIncrement(raw, smallestIncrementKg)
    val percent = formatPercent(percentage * 100)
    val top = trimmedKg(topWeight)
    val rawShown = trimmedKg(raw)
    val flooredShown = trimmedKg(floored)
    return if (rawShown != flooredShown) {
        "$percent of $top kg = $rawShown → $flooredShown kg"
    } else {
        "$percent of $top kg = $flooredShown kg"
    }
}

private fun trimmedKg(kg: Double): String = formatComputedKg(kg).trimEnd('0').trimEnd('.')

/** SlotEdit note when a finished session moved the weight; null when nothing was replaced or it is back where it was. */
internal fun updatedByWorkoutLine(previousKg: Double?, currentKg: Double?): String? =
    previousKg?.takeIf { currentKg != null && kotlin.math.abs(it - currentKg) > 1e-9 }
        ?.let { "Updated by workout · was ${trimmedKg(it)} kg" }

/** Sets-forklaringen under felterne; "the block" nævnes kun ved BLOCK_DEFAULT (#93.3).
 *  Back-off-antal redigeres i Custom, ikke i Manual, som også fjerner vægtprogressionen (R9:UX-019). */
internal fun setsFollowText(preset: ProgressionPreset, blockLabel: String?, backoffCount: Int): String {
    val follow = if (preset == ProgressionPreset.BLOCK_DEFAULT) {
        "Sets follow the block" + blockLabel?.let { " ($it)" }.orEmpty()
    } else {
        "Sets follow the progression"
    }
    val backoffs = if (backoffCount == 1) "1 back-off" else "$backoffCount back-offs"
    return "$follow: $backoffs. Change Progression to Custom to set them yourself."
}

/** Reps-feltet bærer overleveringen fra sidste pas, så felt, top-sæt og back-off ikke giver tre tal (R9:UX-039). */
internal fun repsCellText(slot: ExerciseSlotDraft, nextSessionReps: Int?): String =
    nextSessionReps
        ?.takeIf { it.toString() != slot.reps.trim() }
        ?.let { "${slot.reps}→$it" }
        ?: slot.reps

internal fun prescriptionText(slot: ExerciseSlotDraft, backoffCount: Int?): String {
    val sets = if (backoffCount != null) backoffSetsText(slot.reps, backoffCount)
    else "${slot.sets} × ${slot.reps}"
    val load = slot.weight.takeIf { it.isNotBlank() }?.let { "$it kg" }
    val rpe = slot.rpe.takeIf { it.isNotBlank() }?.let { " ${formatRpeText(it)}" }.orEmpty()
    return listOfNotNull(sets, load).joinToString(" · ") + rpe
}

internal fun equipmentText(slot: ExerciseSlotDraft): String? {
    val equipment = slot.equipment?.uppercase(Locale.ENGLISH)
    val brand = brandDisplayName(slot.brand).takeIf { equipment in BrandedEquipment }
    return equipmentBrandText(equipment, brand)
}

private val BrandedEquipment = setOf("MACHINE", "CABLE")
