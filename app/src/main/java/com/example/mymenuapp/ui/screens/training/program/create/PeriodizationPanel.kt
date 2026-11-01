package com.example.mymenuapp.ui.screens.training.program.create

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Lucide
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.volume.CyclePlan
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IronLogTertiaryButton
import com.example.mymenuapp.ui.components.formatMultiplier
import com.example.mymenuapp.ui.components.formatRpe
import com.example.mymenuapp.ui.screens.training.log.ProgramPeriodization
import com.example.mymenuapp.ui.theme.IronLogCompactShape
import com.example.mymenuapp.ui.theme.SignalRole
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import com.example.mymenuapp.ui.theme.signalPalette
import kotlinx.coroutines.delay

/** Blokvælger, ugevælger og Apply/Advance for programmets nuværende uge; kalderen leverer kortet omkring. */
@Composable
fun PeriodizationPanel(
    blockType: BlockType,
    weekInBlock: Int,
    onApply: (BlockType, Int) -> Unit,
    onAdvance: () -> Unit,
    modifier: Modifier = Modifier,
    followsBlock: BlockSyncSummary? = null
) {
    var selectedBlockType by remember(blockType, weekInBlock) { mutableStateOf(blockType) }
    var week by remember(blockType, weekInBlock) { mutableIntStateOf(weekInBlock) }
    var showClampMessage by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val changed = selectedBlockType != blockType || week != weekInBlock
    // advanceLabel og Advance-reglen læser ProgramPeriodization; kun blok og uge har betydning her.
    val current = remember(blockType, weekInBlock) {
        ProgramPeriodization(
            programId = 0L,
            programName = "",
            blockType = blockType,
            weekInBlock = weekInBlock,
            currentWeek = weekInBlock,
            progressionScheme = ""
        )
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PeriodizationBand(
            selectedBlock = selectedBlockType,
            onSelectBlock = { block ->
                haptic.perform(TouchRole.TICK)
                selectedBlockType = block
                // Clamp i samme event, så knap og tekst aldrig viser en uge over blokkens max.
                if (week > block.maxWeeks) {
                    week = block.maxWeeks
                    showClampMessage = true
                }
            }
        )
        PeriodizationWeekRow(
            blockType = selectedBlockType,
            week = week,
            changed = changed,
            onDecreaseWeek = {
                haptic.perform(TouchRole.TICK)
                week = (week - 1).coerceAtLeast(1)
            },
            onIncreaseWeek = {
                haptic.perform(TouchRole.TICK)
                week = (week + 1).coerceIn(1, selectedBlockType.maxWeeks)
            }
        )
        AnimatedVisibility(visible = showClampMessage, enter = fadeIn(), exit = fadeOut()) {
            Text(
                "Week adjusted to ${selectedBlockType.maxWeeks} (max for ${selectedBlockType.displayName})",
                style = MaterialTheme.typography.labelSmall,
                color = signalPalette(SignalRole.WARNING).onTint,
                modifier = Modifier.padding(start = 4.dp)
            )
        }
        LaunchedEffect(showClampMessage) {
            if (showClampMessage) {
                delay(3000)
                showClampMessage = false
            }
        }
        if (followsBlock != null) {
            Text(
                text = followsBlockText(followsBlock),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IronLogPrimaryButton(
                text = if (changed) "Apply ${selectedBlockType.displayName}, week $week" else advanceLabel(current),
                onClick = {
                    haptic.perform(TouchRole.COMMIT)
                    if (changed) onApply(selectedBlockType, week) else onAdvance()
                },
                modifier = Modifier.weight(1f)
            )
            if (changed) {
                IronLogTertiaryButton(
                    text = "Cancel",
                    onClick = {
                        haptic.perform(TouchRole.TICK)
                        selectedBlockType = blockType
                        week = weekInBlock
                    }
                )
            }
        }
    }
}

/** Antal øvelser på dagens program, der følger blokken; udelades når kalderen ikke har dagene. */
@Immutable
data class BlockSyncSummary(
    val syncedCount: Int,
    val totalCount: Int,
    val dayName: String,
    val syncedExerciseNames: List<String> = emptyList()
)

private fun followsBlockText(summary: BlockSyncSummary): String {
    val names = summary.syncedExerciseNames.filter { it.isNotBlank() }
    val scope = when {
        summary.syncedCount <= 0 -> "0 of ${summary.totalCount} exercises on ${summary.dayName}"
        names.isEmpty() -> "${summary.syncedCount} of ${summary.totalCount} exercises on ${summary.dayName}"
        else -> "${summary.syncedCount} of ${summary.totalCount} exercises on ${summary.dayName} " +
            "(${names.joinToString(", ")})"
    }
    return "Only Block sync exercises change: $scope. HIT, Straight sets, Manual, Custom and " +
        "Double progression keep their own scheme."
}

@Composable
private fun PeriodizationWeekRow(
    blockType: BlockType,
    week: Int,
    changed: Boolean,
    onDecreaseWeek: () -> Unit,
    onIncreaseWeek: () -> Unit
) {
    val config = blockType.weekConfig(week)
    val prefix = if (changed) "Set to" else "Now"
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "$prefix: ${blockType.displayName}, Week $week of ${blockType.maxWeeks}",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "×${formatMultiplier(config.volumeMultiplier)} · RPE ${formatRpe(config.baseRpe)} · " +
                    backoffLabel(config),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onDecreaseWeek, enabled = week > 1, modifier = Modifier.size(48.dp)) {
            Icon(
                imageVector = Lucide.ChevronLeft,
                contentDescription = "Previous program week",
                modifier = Modifier.size(24.dp)
            )
        }
        IconButton(onClick = onIncreaseWeek, enabled = week < blockType.maxWeeks, modifier = Modifier.size(48.dp)) {
            Icon(
                imageVector = Lucide.ChevronRight,
                contentDescription = "Next program week",
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun PeriodizationBand(
    selectedBlock: BlockType,
    onSelectBlock: (BlockType) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        CyclePlan.BLOCK_ORDER.forEachIndexed { index, block ->
            val active = block == selectedBlock
            val shape = bandSegmentShape(index, CyclePlan.BLOCK_ORDER.size)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(shape)
                    .selectable(
                        selected = active,
                        role = Role.RadioButton,
                        onClick = { onSelectBlock(block) }
                    )
                    .semantics { contentDescription = block.displayName }
                    .background(if (active) colors.secondaryContainer else Color.Transparent)
                    .then(if (active) Modifier else Modifier.border(1.dp, colors.outline, shape)),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (active) {
                        Icon(
                            imageVector = Lucide.Check,
                            contentDescription = null,
                            tint = colors.onSecondaryContainer,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = block.bandLabel(),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (active) colors.onSecondaryContainer else colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

// C1-Sheet-Periodization: pille-ender 24dp (halv højde) på striben, indersider 6dp.
private val BandEdgeCorner = CornerSize(24.dp)

private fun bandSegmentShape(index: Int, count: Int): RoundedCornerShape = when (index) {
    0 -> RoundedCornerShape(
        topStart = BandEdgeCorner,
        topEnd = IronLogCompactShape.topEnd,
        bottomEnd = IronLogCompactShape.bottomEnd,
        bottomStart = BandEdgeCorner
    )
    count - 1 -> RoundedCornerShape(
        topStart = IronLogCompactShape.topStart,
        topEnd = BandEdgeCorner,
        bottomEnd = BandEdgeCorner,
        bottomStart = IronLogCompactShape.bottomStart
    )
    else -> IronLogCompactShape
}

private fun BlockType.bandLabel(): String = when (this) {
    BlockType.ACCUMULATION -> "Accum."
    BlockType.INTENSIFICATION -> "Intens."
    BlockType.PEAK -> "Peak"
    BlockType.DELOAD -> "Deload"
}
