package com.example.mymenuapp.ui.screens.training.program.create

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Plus
import com.example.mymenuapp.domain.StarterProgressionStyle
import com.example.mymenuapp.domain.StarterSplitSpec
import com.example.mymenuapp.domain.StarterSplits
import com.example.mymenuapp.ui.components.IronLogBottomSheet
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IronLogSelectableRow
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.ui.components.IronLogSheetSection
import com.example.mymenuapp.ui.components.IronLogTertiaryButton
import com.example.mymenuapp.ui.components.scrollAwareFadeEdgesVertical
import com.example.mymenuapp.ui.theme.CardShape
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SheetContainer
import com.example.mymenuapp.ui.theme.SheetSectionContainer
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform

internal const val NewProgramBlankRowTag = "new-program-blank-row"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NewProgramOptionsSheet(
    isCreatingStarter: Boolean,
    onCreateBlank: () -> Unit,
    onSelectStarter: (StarterSplitSpec) -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    IronLogBottomSheet(
        onDismissRequest = onDismiss,
        header = {
            IronLogSheetHeader(
                onClose = {
                    haptic.perform(TouchRole.TICK)
                    onDismiss()
                },
                subtitle = "Start from scratch or pick a ready-made split",
                closeContentDescription = "Close new program options"
            ) {
                Text(
                    text = "New program",
                    modifier = Modifier.semantics { heading() }
                )
            }
        }
    ) {
        val scrollState = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .scrollAwareFadeEdgesVertical(
                    color = SheetContainer,
                    canScrollUp = { scrollState.canScrollBackward },
                    canScrollDown = { scrollState.canScrollForward }
                )
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(NewProgramBlankRowTag),
                shape = CardShape,
                color = SheetSectionContainer
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = SecondaryActionHeight)
                        .clickable(role = Role.Button) {
                            haptic.perform(TouchRole.COMMIT)
                            onDismiss()
                            onCreateBlank()
                        }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Lucide.Plus,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Blank custom program",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Starts with Day 1 ready for your exercises",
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

            Text(
                text = "Starter templates",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(top = 4.dp)
                    .semantics { heading() }
            )

            IronLogSheetSection(title = null) {
                StarterSplits.all.forEachIndexed { index, split ->
                    if (index > 0) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = SecondaryActionHeight)
                            .clickable(enabled = !isCreatingStarter, role = Role.Button) {
                                haptic.perform(TouchRole.TICK)
                                onDismiss()
                                onSelectStarter(split)
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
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
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StarterSplitPreviewSheet(
    split: StarterSplitSpec,
    isCreating: Boolean,
    onActivateAndGoToToday: (StarterProgressionStyle) -> Unit,
    onCustomizeInBuilder: (StarterProgressionStyle) -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var selectedStyleName by rememberSaveable(split.id.name) {
        mutableStateOf(StarterProgressionStyle.DOUBLE_PROGRESSION.name)
    }
    val selectedStyle = StarterProgressionStyle.valueOf(selectedStyleName)

    IronLogBottomSheet(
        onDismissRequest = onDismiss,
        header = {
            IronLogSheetHeader(
                onClose = {
                    haptic.perform(TouchRole.TICK)
                    onDismiss()
                },
                subtitle = split.subtitle,
                closeContentDescription = "Close ${split.title} preview"
            ) {
                Text(
                    text = split.title,
                    modifier = Modifier.semantics { heading() }
                )
            }
        },
        footer = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IronLogPrimaryButton(
                    text = "Activate & go to Today",
                    onClick = {
                        haptic.perform(TouchRole.COMMIT)
                        onActivateAndGoToToday(selectedStyle)
                    },
                    enabled = !isCreating,
                    modifier = Modifier.fillMaxWidth()
                )
                IronLogTertiaryButton(
                    text = "Customize in builder",
                    onClick = {
                        haptic.perform(TouchRole.TICK)
                        onCustomizeInBuilder(selectedStyle)
                    },
                    enabled = !isCreating,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    ) {
        val scrollState = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .scrollAwareFadeEdgesVertical(
                    color = SheetContainer,
                    canScrollUp = { scrollState.canScrollBackward },
                    canScrollDown = { scrollState.canScrollForward }
                )
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Progression style",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.semantics { heading() }
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                IronLogSelectableRow(
                    selected = selectedStyle == StarterProgressionStyle.DOUBLE_PROGRESSION,
                    onClick = { selectedStyleName = StarterProgressionStyle.DOUBLE_PROGRESSION.name },
                    supportingText = "Simple rep-range progression · 3 × 8–12",
                    role = Role.RadioButton
                ) {
                    Text("Double progression")
                }
                IronLogSelectableRow(
                    selected = selectedStyle == StarterProgressionStyle.BLOCK_SYNC,
                    onClick = { selectedStyleName = StarterProgressionStyle.BLOCK_SYNC.name },
                    supportingText = "4-week periodized blocks · Top set + back-offs",
                    role = Role.RadioButton
                ) {
                    Text("Block sync")
                }
            }

            Spacer(Modifier.height(4.dp))
            Text(
                text = "Split schedule (${split.daysPerWeek} days)",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.semantics { heading() }
            )
            IronLogSheetSection(title = null) {
                split.days.forEachIndexed { index, day ->
                    if (index > 0) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${day.name} · ${day.slots.size} exercises",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = day.slots.joinToString(", ") { it.exerciseName },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
