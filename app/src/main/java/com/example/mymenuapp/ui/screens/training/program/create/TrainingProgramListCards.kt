package com.example.mymenuapp.ui.screens.training.program.create

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.CaseSensitive
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Copy
import com.composables.icons.lucide.EllipsisVertical
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.SlidersHorizontal
import com.composables.icons.lucide.Trash2
import com.example.mymenuapp.data.local.ProgramDao.ProgramSummary
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.RotationCalculator
import com.example.mymenuapp.domain.StarterSplitSpec
import com.example.mymenuapp.ui.components.IndustrialSectionCard
import com.example.mymenuapp.ui.components.IronLogOverflowMenu
import com.example.mymenuapp.ui.components.IronLogTertiaryButton
import com.example.mymenuapp.ui.components.formatRecencyBucket
import com.example.mymenuapp.ui.components.industrialSectionCardColor
import com.example.mymenuapp.ui.theme.CardDefaultBorder
import com.example.mymenuapp.ui.theme.PillShape
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SelectedOutline
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import java.time.LocalDate
import java.time.temporal.ChronoUnit

internal const val ProgramCardTestTagPrefix = "program-card-"
internal const val StarterSplitCardTagPrefix = "starter-split-card-"

internal fun formatRecency(lastTrainedDate: LocalDate?, today: LocalDate): String? {
    if (lastTrainedDate == null) return null
    val days = ChronoUnit.DAYS.between(lastTrainedDate, today)
    return if (days <= 0L) "Trained today" else "Last trained ${formatRecencyBucket(days)}"
}

/** "8-day rotation, 3 training days" — ugen står i [programWeekLabel], så ingen separator hænger ved et linjebrud. */
internal fun programMeta(summary: ProgramSummary): String {
    val rotationDays = RotationCalculator.rotationLength(
        trainingDays = summary.daysCount,
        restDaysInList = summary.restDaysInList,
        restDaysPerRotation = summary.program.restDaysPerRotation
    )
    return buildString {
        append(rotationDays)
        append("-day rotation, ")
        append(summary.daysCount)
        append(if (summary.daysCount == 1) " training day" else " training days")
    }
}

/** "Accumulation · Week 1 of 4" — ens ugeformat på både aktive og inaktive programkort (AP-27). */
internal fun programWeekLabel(summary: ProgramSummary): String {
    val block = BlockType.fromString(summary.program.blockType)
    return "${block.displayName} · Week ${summary.program.weekInBlock} of ${block.maxWeeks}"
}

internal fun activeProgramWeekLabel(summary: ProgramSummary): String = programWeekLabel(summary)

internal fun programSplitPreview(dayNames: String?): String? {
    val names = dayNames
        ?.split(',')
        ?.map { it.trim() }
        ?.filter { it.isNotEmpty() }
        ?.takeIf { it.isNotEmpty() }
        ?: return null
    return names.joinToString(" · ")
}

@Composable
internal fun ProgramCard(
    summary: ProgramSummary,
    today: LocalDate,
    isMenuOpen: Boolean,
    onMenuOpen: () -> Unit,
    onMenuDismiss: () -> Unit,
    onEdit: () -> Unit,
    onActivate: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val active = summary.program.isActive
    val meta = remember(summary) { programMeta(summary) }
    val week = remember(summary) { programWeekLabel(summary) }
    val splitPreview = remember(summary.dayNames, active) {
        if (active) programSplitPreview(summary.dayNames) else null
    }
    val weekProgress = remember(summary.program.blockType, summary.program.weekInBlock) {
        val maxWeeks = BlockType.fromString(summary.program.blockType).maxWeeks.coerceAtLeast(1)
        (summary.program.weekInBlock.toFloat() / maxWeeks.toFloat()).coerceIn(0f, 1f)
    }
    val recency = remember(summary.lastTrainedDate, today) { formatRecency(summary.lastTrainedDate, today) }

    IndustrialSectionCard(
        containerColor = if (active) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            industrialSectionCardColor()
        },
        border = if (active) BorderStroke(1.5.dp, SelectedOutline) else CardDefaultBorder,
        modifier = modifier
            .padding(horizontal = ScreenPadding)
            .testTag("$ProgramCardTestTagPrefix${summary.program.id}")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClickLabel = "Edit ${summary.program.name}") {
                            haptic.perform(TouchRole.TICK)
                            onEdit()
                        }
                        .semantics {
                            customActions = buildList {
                                if (!active) {
                                    add(
                                        CustomAccessibilityAction("Activate ${summary.program.name}") {
                                            onActivate()
                                            true
                                        }
                                    )
                                }
                                add(
                                    CustomAccessibilityAction("Rename ${summary.program.name}") {
                                        onRename()
                                        true
                                    }
                                )
                                add(
                                    CustomAccessibilityAction("Duplicate ${summary.program.name}") {
                                        onDuplicate()
                                        true
                                    }
                                )
                                if (!active) {
                                    add(
                                        CustomAccessibilityAction("Delete ${summary.program.name}") {
                                            onDelete()
                                            true
                                        }
                                    )
                                }
                            }
                        },
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (active) {
                        ProgramStatusPill()
                    }
                    Text(
                        text = summary.program.name,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = if (active) 4.dp else 0.dp)
                    )
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2
                    )
                    Text(
                        text = listOfNotNull(week, recency).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (active) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                                .height(4.dp)
                                .clip(PillShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(weekProgress)
                                    .fillMaxHeight()
                                    .clip(PillShape)
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                        }
                        if (splitPreview != null) {
                            Text(
                                text = splitPreview,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.width(4.dp))
                ProgramOverflowMenuButton(
                    programName = summary.program.name,
                    active = active,
                    isMenuOpen = isMenuOpen,
                    onMenuOpen = onMenuOpen,
                    onMenuDismiss = onMenuDismiss,
                    onEdit = onEdit,
                    onRename = onRename,
                    onDuplicate = onDuplicate,
                    onDelete = onDelete
                )
            }

            if (!active) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IronLogTertiaryButton(
                        text = "Activate",
                        onClick = {
                            haptic.perform(TouchRole.TICK)
                            onActivate()
                        },
                        height = SecondaryActionHeight,
                        shape = PillShape,
                        contentPadding = PaddingValues(horizontal = 20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ProgramOverflowMenuButton(
    programName: String,
    active: Boolean,
    isMenuOpen: Boolean,
    onMenuOpen: () -> Unit,
    onMenuDismiss: () -> Unit,
    onEdit: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Box(contentAlignment = Alignment.Center) {
        IconButton(
            onClick = {
                haptic.perform(TouchRole.TICK)
                onMenuOpen()
            },
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                imageVector = Lucide.EllipsisVertical,
                contentDescription = "More options for $programName",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
        }
        IronLogOverflowMenu(
            expanded = isMenuOpen,
            onDismissRequest = onMenuDismiss,
            header = programName,
            offset = DpOffset(0.dp, 4.dp)
        ) {
            DropdownMenuItem(
                modifier = Modifier.heightIn(min = 48.dp),
                text = { Text("Edit program") },
                leadingIcon = {
                    Icon(
                        imageVector = Lucide.SlidersHorizontal,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                },
                onClick = {
                    haptic.perform(TouchRole.TICK)
                    onMenuDismiss()
                    onEdit()
                }
            )
            DropdownMenuItem(
                modifier = Modifier.heightIn(min = 48.dp),
                text = { Text("Rename") },
                leadingIcon = {
                    Icon(
                        imageVector = Lucide.CaseSensitive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                },
                onClick = {
                    haptic.perform(TouchRole.TICK)
                    onMenuDismiss()
                    onRename()
                }
            )
            DropdownMenuItem(
                modifier = Modifier.heightIn(min = 48.dp),
                text = { Text("Duplicate program") },
                leadingIcon = {
                    Icon(
                        imageVector = Lucide.Copy,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                },
                onClick = {
                    haptic.perform(TouchRole.TICK)
                    onMenuDismiss()
                    onDuplicate()
                }
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
            val deleteColor = if (active) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.error
            }
            DropdownMenuItem(
                modifier = Modifier.heightIn(min = 48.dp),
                text = { Text("Delete", color = deleteColor) },
                enabled = !active,
                leadingIcon = {
                    Icon(
                        imageVector = Lucide.Trash2,
                        contentDescription = null,
                        tint = deleteColor,
                        modifier = Modifier.size(18.dp)
                    )
                },
                onClick = {
                    haptic.perform(TouchRole.REJECT)
                    onDelete()
                    onMenuDismiss()
                }
            )
        }
    }
}

@Composable
internal fun StarterSplitCard(
    split: StarterSplitSpec,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    IndustrialSectionCard(
        modifier = modifier
            .padding(horizontal = ScreenPadding)
            .testTag("$StarterSplitCardTagPrefix${split.id.name}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = SecondaryActionHeight)
                .clickable(enabled = enabled, role = Role.Button) {
                    haptic.perform(TouchRole.COMMIT)
                    onClick()
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = split.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = split.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Lucide.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun ProgramStatusPill() {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = PillShape
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 24.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Lucide.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = "ACTIVE",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight(650)),
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}
