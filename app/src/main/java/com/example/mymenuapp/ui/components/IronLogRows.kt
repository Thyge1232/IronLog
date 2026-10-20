package com.example.mymenuapp.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mymenuapp.ui.theme.AccentBarWidth
import com.example.mymenuapp.ui.theme.DataFontFamily
import com.example.mymenuapp.ui.theme.HighlightAlpha
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.TextBlue
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import java.util.Locale

// ─── EMPHASIS MODEL ─────────────────────────────────────────────────────────
enum class RowEmphasis { Normal, Selected, Focused, Dragging }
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
private val DragZoneFraction = 0.33f

@Composable
private fun BoxScope.RowDragZone(handle: Modifier) {
    Box(Modifier.matchParentSize()) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(DragZoneFraction)
                .align(Alignment.CenterStart)
                .then(handle)
        )
    }
}

// ─── MENU SCRIM ───
// Sort, eksplicit (ikke colorScheme.scrim: usat rolle). Se docs/arkiv/2026-08-09/ledgers/program-builder/implementation_log.md FIX-P02-A.
internal val MenuScrimColor = Color.Black

// Light kant/række: 0,40→3,12 (fejler AC1 <3:1), 0,45→2,90 (gulv), 0,50→2,64 · FAB/bg 2,54 · dark 2,00.
// Sænk ikke under 0,45; loft ≥0,55 giver modal vægt. Se FIX-P02-A.
internal const val MenuScrimAlpha = 0.50f

// BLD-10: dæmpningen løser fragmenterne, ikke menuens EGEN kant mod grunden — i mørkt tema
// har en sort scrim på næsten sorte rækker ikke luminans nok at tage af. Den halvdel er
// `MenuBorder` i Theme.kt.

/** Ren draw-modifier (ingen layout-node: FIX-P01-A intrinsic måling må ikke rykke); pr. element, `shape` for FAB-hjørner. */
internal fun Modifier.menuScrim(
    dimmed: Boolean,
    shape: Shape = RectangleShape
): Modifier = if (!dimmed) {
    this
} else {
    this.drawWithContent {
        drawContent()
        drawOutline(
            outline = shape.createOutline(size, layoutDirection, this),
            color = MenuScrimColor,
            alpha = MenuScrimAlpha
        )
    }
}


val LocalRowEmphasis = staticCompositionLocalOf { RowEmphasis.Normal }

@Composable
private fun titleColorFor(emphasis: RowEmphasis): Color = when (emphasis) {
    RowEmphasis.Selected -> MaterialTheme.colorScheme.onPrimaryContainer
    else -> MaterialTheme.colorScheme.onSurface          // log-kort navn rettes herfra i M5
}

@Composable
private fun subColorFor(emphasis: RowEmphasis): Color = when (emphasis) {
    // #1 (SSOT v7.8, K18): valgt rækkes undertitel bruger fuld onPrimaryContainer (ingen 0.7-dæmpning).
    RowEmphasis.Selected -> MaterialTheme.colorScheme.onPrimaryContainer
    else -> MaterialTheme.colorScheme.onSurfaceVariant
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
    dragHandleModifier: Modifier? = null,
    leading: @Composable (RowScope.() -> Unit)? = null,
    trailing: @Composable (RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val accentColor = MaterialTheme.colorScheme.primary
    // Remembered: drawWithContent-lambdaen genbruges når accentBar/farve er uændret (ingen per-recomposition alloc)
    val accentModifier = remember(accentBar, accentColor) {
        if (accentBar) {
            Modifier.drawWithContent {
                drawContent()
                drawRect(
                    color = accentColor,
                    topLeft = Offset.Zero,
                    size = Size(AccentBarWidth.toPx(), size.height)   // full-bleed, uafhængig af padding
                )
            }
        } else {
            Modifier
        }
    }
    val bg = when (emphasis) {
        RowEmphasis.Normal -> Color.Transparent
        RowEmphasis.Selected -> MaterialTheme.colorScheme.primaryContainer
        RowEmphasis.Focused -> MaterialTheme.colorScheme.primary.copy(alpha = HighlightAlpha)
        RowEmphasis.Dragging -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
    }
    // #4 (audit AC3): pressed-state + haptik (TICK) på klikbare rækker; LongPress er reserveret til drag-start (U27).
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
                .padding(start = startPadding, end = endPadding),
            verticalAlignment = Alignment.CenterVertically
        ) {
            leading?.invoke(this)
            CompositionLocalProvider(LocalRowEmphasis provides emphasis) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    content()
                }
            }
            trailing?.invoke(this)
        }
        if (dragHandleModifier != null) RowDragZone(dragHandleModifier)
    }
    if (showDivider) {
        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
    }
}

// #2: recency/status er prosa → Inter, ikke mono (K13). 12sp Normal, onSurfaceVariant (≈8,8:1 på background).
@Composable
internal fun RowStatus(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium.copy(
            // design-rules:allow K13-fontsize — 12sp Inter Normal med bodyMedium 20sp lineHeight (K5-beslutning udestår).
            fontSize = 12.sp,
            fontWeight = FontWeight.Normal
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

// ─── PRIMITIVE 2: IronLogGroupHeader ────────────────────────────────────────
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun IronLogGroupHeader(
    modifier: Modifier = Modifier,
    title: String = "",
    count: Int? = null,
    expanded: Boolean? = null,              // null = statisk (ingen chevron); ellers ekspanderbar
    containerColor: Color? = null,
    // P-05: label-only hue override; null keeps the other call sites untouched.
    labelColor: Color? = null,
    horizontalPadding: Dp = ScreenPadding,
    verticalPadding: Dp = 12.dp,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    dragHandleModifier: Modifier? = null,
    // BLD-04: what the chevron expands, for a screen reader. Only meaningful together with
    // [expanded]; null keeps the bare "Expand"/"Collapse" the other call sites already render.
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
                    // Drag handle last so it sees the gesture first and can claim a drag; a short
                    // tap it never claims falls through to combinedClickable. The old RowDragZone
                    // overlay swallowed every tap in the left third (BLD-01).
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
                        fontWeight = FontWeight.Bold,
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

// ─── MENU HEADER ───
// Ikke-klikbar overskrift der navngiver menuens ophavsrække; widthIn(max) holder DropdownMenu-bredde.
@Composable
internal fun RowMenuHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .widthIn(max = 240.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .semantics { heading() }
    )
}

@Composable
internal fun RowTitle(
    text: String,
    modifier: Modifier = Modifier,               // M4: bær long-press / padding fra builder-navn; Compose-konvention (modifier efter required)
    maxLines: Int = 1,
    fontWeight: FontWeight = FontWeight.Bold
) {
    Text(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = fontWeight,                 // U26/K13: variant-rækker sender Medium
        color = titleColorFor(LocalRowEmphasis.current),
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
internal fun RowSubtitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium.copy(
            // design-rules:allow K13-fontsize — 12sp MEDIUM has no token at all. bodySmall is
            // 12sp Normal, and the weight is what separates a subtitle from the status text in
            // RowStatus above. Same owner decision as that one; they should be settled together.
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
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
    // ID #1: Eksplicit 48×48dp M3 IconButton touch-target med minimum 8dp padding til tilstødende tekst
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .size(48.dp)
            .padding(start = 8.dp)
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
internal fun RowInstruction(text: String) {           // log-kort targetDisplay ("→ 140×5 @8.0")
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        // #4: TextBlue ≈8.7:1 (lys) / ≈9:1 (mørk) — 7:1-målet under genskin.
        color = TextBlue,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
internal fun RowMeta(text: String) {                  // collapsed preview, brand 3. linje
    // labelSmall er allerede DataFontFamily + "tnum" i Theme.kt — intet redundant copy (K5)
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
internal fun RowChevron(expanded: Boolean, targetName: String? = null) {
    val degrees by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "rowChevron"
    )
    // BLD-04: rækken er klik-målet, så beskrivelsen er eneste skelnen mellem sektioner; [targetName] er valgfri.
    val verb = if (expanded) "Collapse" else "Expand"
    Icon(
        imageVector = Icons.Default.KeyboardArrowDown,
        contentDescription = if (targetName != null) "$verb $targetName" else verb,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .size(20.dp)
            .rotate(degrees)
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
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}


@Composable
internal fun RowProgressionTag(icon: ImageVector, label: String) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        shape = RoundedCornerShape(4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(12.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label.uppercase(Locale.ENGLISH),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

