package com.example.ironlog.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import com.example.ironlog.ui.theme.IronLogAutoSizeFloorMeta
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.X
import com.example.ironlog.ui.theme.ChipMinHeight
import com.example.ironlog.ui.theme.InputShape
import com.example.ironlog.ui.theme.PillShape
import com.example.ironlog.ui.theme.SecondaryActionHeight
import com.example.ironlog.ui.theme.SegmentedActivePill
import com.example.ironlog.ui.theme.SegmentedTrackContainer
import com.example.ironlog.ui.theme.TouchRole
import com.example.ironlog.ui.theme.perform

@Composable
internal fun ironLogChipColors(): SelectableChipColors =
    FilterChipDefaults.filterChipColors(
        containerColor = Color.Transparent,
        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
        selectedLeadingIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
        selectedTrailingIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
        disabledSelectedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
        disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
    )

// The component itself supplies the checkmark: call sites may pass leadingIcon only for icons that are not a checkmark.
private val ChipCheckIconSize = 18.dp

// The shape carries the count: pill = single choice, 8 dp + checkmark = multi choice.
internal fun ironLogChipShape(multiSelect: Boolean): Shape =
    if (multiSelect) InputShape else PillShape

@Composable
internal fun IronLogFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    multiSelect: Boolean = false,
    // Single choice has no checkmark: the pill shape and fill carry the selection alone.
    showSelectedCheck: Boolean = multiSelect,
    minHeight: Dp = ChipMinHeight,
    enabled: Boolean = true,
    colors: SelectableChipColors = ironLogChipColors()
) {
    val haptic = LocalHapticFeedback.current
    val resolvedLeading: (@Composable () -> Unit)? = leadingIcon ?: if (selected && showSelectedCheck) {
        {
            Icon(
                Lucide.Check,
                contentDescription = null,
                modifier = Modifier.size(ChipCheckIconSize)
            )
        }
    } else null

    FilterChip(
        selected = selected,
        onClick = {
            haptic.perform(TouchRole.TICK)
            onClick()
        },
        label = {
            Box(contentAlignment = Alignment.Center) {
                CompositionLocalProvider(
                    LocalTextStyle provides LocalTextStyle.current.copy(
                        fontWeight = if (selected) FontWeight(650) else FontWeight.Normal
                    )
                ) {
                    label()
                }
            }
        },
        modifier = modifier.heightIn(min = minHeight),
        enabled = enabled,
        leadingIcon = resolvedLeading,
        trailingIcon = trailingIcon,
        shape = ironLogChipShape(multiSelect),
        colors = colors,
        // A selected chip keeps an outline so it does not look pressable, even when disabled (remove chips during import).
        border = BorderStroke(
            1.dp,
            if (selected && enabled) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outline
        )
    )
}

@Composable
internal fun IronLogRemovableChip(
    label: String,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    subLabel: String? = null,
    enabled: Boolean = true
) {
    // M3's SelectableChip sets role=Checkbox and selected, but a press clears them; semantics are therefore set on the outside as one button named for what it does.
    val removeAction = if (subLabel.isNullOrEmpty()) "Remove $label"
                       else "Remove $label, $subLabel"
    val semanticsModifier = if (enabled) {
        Modifier.clearAndSetSemantics {
            contentDescription = removeAction
            role = Role.Button
            // clearAndSetSemantics removes the selectable click; without onClick it announces a button with no action.
            onClick(label = "Remove") { onRemove(); true }
        }
    } else {
        // Disabled is pure information: no role, nothing to press.
        Modifier.clearAndSetSemantics {
            contentDescription = if (subLabel.isNullOrEmpty()) label else "$label, $subLabel"
        }
    }

    IronLogFilterChip(
        selected = true,
        onClick = onRemove,
        enabled = enabled,
        // The whole chip is a delete target.
        minHeight = SecondaryActionHeight,
        showSelectedCheck = false,
        modifier = modifier.then(semanticsModifier),
        label = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = label)
                if (!subLabel.isNullOrEmpty()) {
                    Spacer(Modifier.width(4.dp))
                    // labelSmall carries the subordination; the colour is inherited and dimmed with the label.
                    Text(
                        text = subLabel,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        },
        // The cross disappears when the chip cannot be pressed: no affordance without an action.
        trailingIcon = if (enabled) {
            {
                Icon(
                    imageVector = Lucide.X,
                    contentDescription = "Remove $label",
                    modifier = Modifier.size(20.dp)
                )
            }
        } else null
    )
}

// Equal-width period segments in one row even at large font / 2×.
@Composable
internal fun <T> PeriodChips(
    items: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: (T) -> String,
    modifier: Modifier = Modifier
) {
    IronLogSegmentedControl(
        items = items,
        selected = selected,
        onSelect = onSelect,
        label = label,
        modifier = modifier.fillMaxWidth(),
        equalWidth = true,
        minHeight = SecondaryActionHeight
    )
}

private val SegmentedTrackPadding = 4.dp
private val SegmentedGap = 4.dp
private val SegmentedItemHorizontalPadding = 8.dp
private val SegmentedPillMinHeight = 40.dp
private const val SegmentFontStepSp = 0.25f

@Composable
private fun rememberSharedSegmentFontSize(
    labels: List<String>,
    trackWidthPx: Int,
    equalWidth: Boolean,
    baseStyle: TextStyle,
    minFontSize: TextUnit
): TextUnit {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val measureStyle = remember(baseStyle) { baseStyle.copy(fontWeight = FontWeight(650)) }
    return remember(labels, trackWidthPx, equalWidth, measureStyle, minFontSize, density) {
        if (labels.isEmpty() || trackWidthPx <= 0) return@remember baseStyle.fontSize
        val maxSp = baseStyle.fontSize.value
        val minSp = minFontSize.value.coerceAtMost(maxSp)
        val overheadPx = with(density) {
            (SegmentedTrackPadding * 2 + SegmentedGap * (labels.size - 1)).roundToPx()
        }
        val itemPaddingPx = with(density) { (SegmentedItemHorizontalPadding * 2).roundToPx() }
        var candidate = maxSp
        while (candidate > minSp) {
            val candidateStyle = measureStyle.copy(fontSize = candidate.sp)
            val fits = if (equalWidth) {
                val perSegmentPx = (((trackWidthPx - overheadPx).coerceAtLeast(0)) / labels.size - itemPaddingPx)
                    .coerceAtLeast(0)
                labels.all { text ->
                    textMeasurer.measure(
                        text = text,
                        style = candidateStyle,
                        maxLines = 1,
                        softWrap = false
                    ).size.width <= perSegmentPx
                }
            } else {
                val totalAvailPx = (trackWidthPx - overheadPx - itemPaddingPx * labels.size).coerceAtLeast(0)
                labels.sumOf { text ->
                    textMeasurer.measure(
                        text = text,
                        style = candidateStyle,
                        maxLines = 1,
                        softWrap = false
                    ).size.width
                } <= totalAvailPx
            }
            if (fits) return@remember candidate.sp
            candidate = (candidate - SegmentFontStepSp).coerceAtLeast(minSp)
        }
        minSp.sp
    }
}

// 48dp segmented control with one shared font size across segments.
@Composable
internal fun <T> IronLogSegmentedControl(
    items: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: (T) -> String,
    modifier: Modifier = Modifier,
    equalWidth: Boolean = true,
    enabled: Boolean = true,
    minHeight: Dp = SecondaryActionHeight
) {
    val haptic = LocalHapticFeedback.current
    val trackColor = SegmentedTrackContainer
    val activePillColor = SegmentedActivePill
    val activeBorderColor = MaterialTheme.colorScheme.outlineVariant
    val effectiveMinHeight = minHeight.coerceAtLeast(SecondaryActionHeight)
    val pillMinHeight = (effectiveMinHeight - SegmentedTrackPadding * 2).coerceAtLeast(SegmentedPillMinHeight)
    var trackWidthPx by remember { mutableIntStateOf(0) }
    val labels = items.map(label)
    val baseStyle = MaterialTheme.typography.labelLarge
    val sharedSegmentFontSize = rememberSharedSegmentFontSize(
        labels = labels,
        trackWidthPx = trackWidthPx,
        equalWidth = equalWidth,
        baseStyle = baseStyle,
        minFontSize = IronLogAutoSizeFloorMeta
    )

    Row(
        modifier = modifier
            .heightIn(min = effectiveMinHeight)
            .clip(PillShape)
            .background(trackColor, PillShape)
            .border(1.dp, activeBorderColor, PillShape)
            .onSizeChanged { trackWidthPx = it.width }
            .padding(SegmentedTrackPadding)
            .selectableGroup(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SegmentedGap)
    ) {
        items.forEachIndexed { index, item ->
            val isSelected = item == selected
            val segmentModifier = if (equalWidth) Modifier.weight(1f) else Modifier
            Box(
                modifier = segmentModifier
                    .heightIn(min = pillMinHeight)
                    .clip(PillShape)
                    .background(if (isSelected) activePillColor else Color.Transparent, PillShape)
                    .then(
                        if (isSelected) Modifier.border(1.dp, activeBorderColor, PillShape)
                        else Modifier
                    )
                    .selectable(
                        selected = isSelected,
                        enabled = enabled,
                        role = Role.Tab,
                        onClick = {
                            if (!isSelected) {
                                haptic.perform(TouchRole.TICK)
                                onSelect(item)
                            }
                        }
                    )
                    .padding(horizontal = SegmentedItemHorizontalPadding, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = labels[index],
                    style = baseStyle.copy(
                        fontSize = sharedSegmentFontSize,
                        fontWeight = if (isSelected) FontWeight(650) else FontWeight(500)
                    ),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}
