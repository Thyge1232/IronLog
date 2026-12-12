package com.example.mymenuapp.ui.screens.training.volume

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Info
import com.composables.icons.lucide.Lucide
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.domain.WeekConfig
import com.example.mymenuapp.domain.volume.CyclePlan
import com.example.mymenuapp.domain.volume.stripCode
import com.example.mymenuapp.ui.components.IndustrialSectionCard
import com.example.mymenuapp.ui.components.formatPercent
import com.example.mymenuapp.ui.components.formatRpe
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import kotlin.math.abs
import kotlin.math.roundToInt

internal const val SetAsCurrentTag = "cockpit-set-as-current"

@Composable
internal fun CycleBlockCard(
    s: VolumeCockpitViewModel.CockpitState,
    selectedWeek: Int,
    editorHost: VolumeCockpitEditorHost?,
    isDeloadRecovery: Boolean,
    onSelectWeek: (Int) -> Unit
) {
    IndustrialSectionCard(
        title = "Cycle & block",
        titleStyle = MaterialTheme.typography.titleSmall,
        modifier = Modifier.padding(horizontal = ScreenPadding)
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            StatColumn(
                label = "Rotation",
                value = "${s.rotationDays} days",
                modifier = Modifier.weight(1f)
            )
            StatColumn(
                label = "Training days",
                value = "${s.trainingDaysPerRotation}",
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(12.dp))
        CycleStrip(
            cycle = CyclePlan.cycle,
            selectedIndex = selectedWeek,
            currentIndex = s.currentIndex,
            onSelect = onSelectWeek
        )
        CycleWeekLine(
            selectedIndex = selectedWeek,
            currentIndex = s.currentIndex,
            editorHost = editorHost,
            blockSyncSummary = remember(s) { editorHost?.blockSyncSummary() }
        )
        val note = weekCountNote(
            block = s.week.block,
            hasTargets = s.hasTargets,
            countedTargets = s.rows.countedTargets(),
            hasError = s.hasError
        )
        if (note != null && !isDeloadRecovery) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = note,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** #116: den valgte uges tal på én linje; programmet skrives kun via "Set as current". */
@Composable
internal fun CycleWeekLine(
    selectedIndex: Int,
    currentIndex: Int?,
    editorHost: VolumeCockpitEditorHost?,
    modifier: Modifier = Modifier,
    blockSyncSummary: BlockSyncSummary? = remember(editorHost, selectedIndex, currentIndex) {
        editorHost?.blockSyncSummary()
    }
) {
    val haptic = LocalHapticFeedback.current
    val week = CyclePlan.cycle.getOrNull(selectedIndex) ?: return
    val followsBlock = blockSyncSummary
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = SecondaryActionHeight),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = cycleWeekLineText(week.block.weekConfig(week.weekInBlock)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (editorHost != null && currentIndex != null && selectedIndex != currentIndex) {
                TextButton(
                    onClick = {
                        haptic.perform(TouchRole.COMMIT)
                        editorHost.setProgramWeekIndex(selectedIndex)
                    },
                    modifier = Modifier
                        .heightIn(min = SecondaryActionHeight)
                        .testTag(SetAsCurrentTag)
                ) {
                    Text(
                        text = "Set as current",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight(650)
                    )
                }
            }
        }
        if (followsBlock != null) {
            Text(
                text = followsBlockText(followsBlock),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** UX-021: én linje med volumenændringen som procent, RPE og back-offs. */
internal fun cycleWeekLineText(config: WeekConfig): String {
    val base = "Volume ${volumeShiftLabel(config.volumeMultiplier)} · RPE ${formatRpe(config.baseRpe)}"
    val backoff = if (config.backoffSets > 0) {
        "${config.backoffSets} back-offs at ${formatPercent(config.backoffPercent * 100)}"
    } else {
        null
    }
    return if (backoff == null) base else "$base · $backoff"
}

/** Volumenfaktoren er intern aritmetik; brugeren ser ændringen mod 1,0. */
internal fun volumeShiftLabel(multiplier: Float): String {
    val percent = ((multiplier - 1f) * 100f).roundToInt()
    return when {
        percent > 0 -> "+$percent%"
        percent < 0 -> "−${abs(percent)}%"
        else -> "0%"
    }
}

internal fun followsBlockText(summary: BlockSyncSummary): String {
    val names = summary.syncedExerciseNames.filter { it.isNotBlank() }
    val scope = when {
        summary.syncedCount <= 0 -> "0 of ${summary.totalCount} exercises on ${summary.dayName}"
        names.isEmpty() -> "${summary.syncedCount} of ${summary.totalCount} exercises on ${summary.dayName}"
        else -> "${summary.syncedCount} of ${summary.totalCount} exercises on ${summary.dayName} " +
            "(${names.joinToString(", ")})"
    }
    return "Only Block sync exercises change: $scope. Other exercises keep their own plan."
}

@Composable
private fun StatColumn(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight(650)),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

@Composable
internal fun VolumeLedgerHeader(
    s: VolumeCockpitViewModel.CockpitState,
    selectedWeek: Int,
    isDeloadRecovery: Boolean,
    onInfo: () -> Unit,
    inBandContent: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = ScreenPadding, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Volume ledger",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onInfo, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = Lucide.Info,
                    contentDescription = "How targets are calculated",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Column(modifier = Modifier.padding(horizontal = ScreenPadding)) {
            if (s.currentIndex != null && selectedWeek != s.currentIndex) {
                val currentProgWeek = CyclePlan.cycle[s.currentIndex]
                Text(
                    text = "Viewing ${s.week.block.stripCode} · Wk ${s.week.weekInBlock} · " +
                        "program at ${currentProgWeek.block.stripCode} · Wk ${currentProgWeek.weekInBlock}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            if (!s.hasError && s.rows.isNotEmpty() && !isDeloadRecovery) {
                inBandContent()
            }

            val totalMuscles = MuscleGroup.entries.size
            val hiddenCount = totalMuscles - s.rows.size
            if (s.rows.isNotEmpty() && hiddenCount > 0) {
                Text(
                    text = "$hiddenCount ${if (hiddenCount == 1) "muscle" else "muscles"} hidden",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
            }
        }

        Spacer(Modifier.height(8.dp))
    }
}
