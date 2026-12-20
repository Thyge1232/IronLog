package com.example.ironlog.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import com.composables.icons.lucide.ChevronDown
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Pencil
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ironlog.ui.theme.AccentBarWidth
import com.example.ironlog.ui.theme.HighlightAlpha
import com.example.ironlog.ui.theme.ScreenPadding
import com.example.ironlog.ui.theme.SecondaryActionHeight
import com.example.ironlog.ui.theme.TouchRole
import com.example.ironlog.ui.theme.perform

enum class RowEmphasis { Normal, MenuOpen }
internal fun Modifier.nestedTreeLine(
    indent: Dp = 16.dp,
    lineColor: Color
): Modifier = this
    .padding(start = indent)
    .drawWithContent {
        drawContent()
        drawLine(
            color = lineColor,
            start = Offset(indent.toPx() * 0.5f, 0f),
            end = Offset(indent.toPx() * 0.5f, size.height),
            strokeWidth = 1.dp.toPx()
        )
    }

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun IronLogRow(
    modifier: Modifier = Modifier,
    emphasis: RowEmphasis = RowEmphasis.Normal,
    accentBar: Boolean = false,
    showDivider: Boolean = true,
    horizontalPadding: Dp = ScreenPadding,
    startPadding: Dp = horizontalPadding,
    endPadding: Dp = horizontalPadding,
    minHeight: Dp = SecondaryActionHeight,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    leading: @Composable (RowScope.() -> Unit)? = null,
    trailing: @Composable (RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val accentColor = MaterialTheme.colorScheme.primary
    // Remembered: the drawWithContent lambda is reused when accentBar/colour is unchanged (no per-recomposition allocation).
    val accentModifier = remember(accentBar, accentColor) {
        if (accentBar) {
            Modifier.drawWithContent {
                drawContent()
                drawRect(
                    color = accentColor,
                    topLeft = Offset.Zero,
                    size = Size(AccentBarWidth.toPx(), size.height)   // full bleed, independent of padding
                )
            }
        } else {
            Modifier
        }
    }
    val bg = when (emphasis) {
        RowEmphasis.Normal -> Color.Transparent
        RowEmphasis.MenuOpen -> MaterialTheme.colorScheme.primary.copy(alpha = HighlightAlpha)
    }
    // Pressed state + TICK haptic on clickable rows; long press is reserved for drag start.
    val haptic = LocalHapticFeedback.current
    val rowInteractionSource = remember { MutableInteractionSource() }
    val wrappedOnClick = onClick?.let { cb ->
        {
            haptic.perform(TouchRole.TICK)
            cb()
        }
    }
    val isClickable = onClick != null || onLongClick != null
    Box {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .heightIn(min = minHeight)
                .background(bg)
                .then(accentModifier)
                .then(
                    if (isClickable) {
                        Modifier.combinedClickable(
                            interactionSource = rowInteractionSource,
                            indication = ripple(bounded = true),
                            onClick = { wrappedOnClick?.invoke() },
                            onLongClick = onLongClick?.let { { it() } }
                        )
                    } else Modifier
                )
                .padding(start = startPadding, end = endPadding, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            leading?.invoke(this)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                content()
            }
            trailing?.invoke(this)
        }
    }
    if (showDivider) {
        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
    }
}

// One body-S (13/500) carries both status and subtitle; the 12 sp copies are gone.
@Composable
internal fun RowStatus(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = rowTextMaxLines(),
        overflow = TextOverflow.Ellipsis
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun IronLogGroupHeader(
    modifier: Modifier = Modifier,
    title: String = "",
    count: Int? = null,
    expanded: Boolean? = null,              // null = static (no chevron); otherwise expandable
    containerColor: Color? = null,
    // Label-only hue override; null keeps the other call sites untouched.
    labelColor: Color? = null,
    horizontalPadding: Dp = ScreenPadding,
    verticalPadding: Dp = 12.dp,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    dragHandleModifier: Modifier? = null,
    // What the chevron expands, for a screen reader. Only meaningful together with [expanded]; null keeps the bare "Expand"/"Collapse" the other call sites already render.
    chevronTargetName: String? = null,
    leading: @Composable (RowScope.() -> Unit)? = null,
    trailing: @Composable (RowScope.() -> Unit)? = null,
    content: @Composable (ColumnScope.() -> Unit)? = null
) {
    val isClickable = onClick != null || onLongClick != null
    Surface(
        color = containerColor ?: MaterialTheme.colorScheme.background,
        modifier = modifier.fillMaxWidth()
    ) {
        Box {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = SecondaryActionHeight)
                    .then(
                        if (isClickable) {
                            Modifier.combinedClickable(
                                onClick = { onClick?.invoke() },
                                onLongClick = onLongClick?.let { { it() } }
                            )
                        } else Modifier
                    )
                    // Drag handle last so it sees the gesture first and can claim a drag; a short tap it never claims falls through to combinedClickable.
                    .then(dragHandleModifier ?: Modifier)
                    .padding(horizontal = horizontalPadding, vertical = verticalPadding),
                verticalAlignment = Alignment.CenterVertically
            ) {
                leading?.invoke(this)
                if (content != null) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        content()
                    }
                } else {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight(650),
                        color = labelColor ?: MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (count != null) {
                    Spacer(Modifier.width(8.dp))
                    RowCountBadge(count)
                }
                trailing?.invoke(this)
                if (expanded != null) {
                    // 8dp matches the builder's day row; 4dp crowded the "⋮" menu.
                    Spacer(Modifier.width(8.dp))
                    RowChevron(expanded, chevronTargetName)
                }
            }
        }
    }
}

// Heading that names the menu's source row; with onClick it also acts as a shortcut to editing.
@Composable
internal fun RowMenuHeader(title: String, onClick: (() -> Unit)? = null) {
    if (onClick == null) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight(650),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .widthIn(max = 240.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .semantics { heading() }
        )
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 240.dp)
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 12.dp)
                .semantics { heading() },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Lucide.Pencil,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight(650),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
        }
    }
}

// One line by default, two when the font is enlarged (fontScale >= 1.3).
@Composable
private fun rowTextMaxLines(): Int = if (LocalDensity.current.fontScale >= 1.3f) 2 else 1

@Composable
internal fun RowTitle(
    text: String,
    modifier: Modifier = Modifier,               // Long-press / padding come from the builder name; Compose convention (modifier after required)
    maxLines: Int = rowTextMaxLines(),
    fontWeight: FontWeight = FontWeight(650)
) {
    Text(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = fontWeight,                 // Variant rows pass Medium
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
internal fun RowSubtitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = rowTextMaxLines(),
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
internal fun RowTrailingIconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String?,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    enabled: Boolean = true
) {
    // Explicit 48×48dp M3 IconButton touch target with minimum 8dp padding to adjacent text
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .padding(start = 8.dp)
            .size(48.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
internal fun RowInstruction(text: String) {           // log card targetDisplay ("→ 140×5 @8")
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
internal fun RowMeta(text: String) {                  // collapsed preview, brand third line
    // Metadata is 13/500 (body-S); labelSmall is reserved for labels.
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
internal fun RowChevron(expanded: Boolean, targetName: String? = null) {
    val degreesState = animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "rowChevron"
    )
    // The row is the click target, so the description is the only distinction between sections; [targetName] is optional.
    val verb = if (expanded) "Collapse" else "Expand"
    Icon(
        imageVector = Lucide.ChevronDown,
        contentDescription = if (targetName != null) "$verb $targetName" else verb,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .size(20.dp)
            .graphicsLayer { rotationZ = degreesState.value }
    )
}

@Composable
internal fun RowCountBadge(count: Int) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = MaterialTheme.shapes.small
    ) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight(650),
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}
