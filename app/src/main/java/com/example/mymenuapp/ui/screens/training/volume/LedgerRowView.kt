package com.example.mymenuapp.ui.screens.training.volume

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ArrowDown
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ChevronDown
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.ChevronUp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.TriangleAlert
import com.example.mymenuapp.domain.volume.LedgerRow
import com.example.mymenuapp.domain.volume.Supplier
import com.example.mymenuapp.domain.volume.VolumeRowStatus
import com.example.mymenuapp.domain.volume.VolumeTolerance
import com.example.mymenuapp.ui.components.displayName
import com.example.mymenuapp.ui.theme.CardContainer
import com.example.mymenuapp.ui.theme.InputShape
import com.example.mymenuapp.ui.theme.LocalIsDarkTheme
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SignalRole
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.groupedVerticalCardShape
import com.example.mymenuapp.ui.theme.perform
import com.example.mymenuapp.ui.theme.signalPalette
import kotlin.math.abs
import kotlin.math.min

/** Delegated to groupedVerticalCardShape tokens from Theme.kt. */
internal fun ledgerTileShape(isFirst: Boolean, isLast: Boolean): Shape = when {
    isFirst && isLast -> groupedVerticalCardShape(0, 1)
    isFirst -> groupedVerticalCardShape(0, 2)
    isLast -> groupedVerticalCardShape(1, 2)
    else -> groupedVerticalCardShape(1, 3)
}

@Composable
internal fun LedgerTile(
    shape: Shape,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val dark = LocalIsDarkTheme.current ?: isSystemInDarkTheme()
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = CardContainer,
        border = if (dark) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(content = content)
    }
}

/** Afvigelsen er neutral tekst; kun "On target" bærer den grønne dom. */
internal fun volumeDeltaLabel(planned: Int, target: Int): String {
    val diff = planned - target
    val unit = if (abs(diff) == 1) "set" else "sets"
    return when {
        diff == 0 -> "On target"
        diff > 0 -> "+$diff $unit"
        else -> "−${abs(diff)} $unit"
    }
}

/** B7-02: båndstatus som ord, så "In band" og "−4 sets" læses som ét svar. */
internal fun volumeStatusWord(status: VolumeRowStatus): String = when (status) {
    VolumeRowStatus.IN_BAND -> "In band"
    VolumeRowStatus.OVER -> "Above band"
    VolumeRowStatus.UNDER -> "Under band"
}

internal fun volumeRowLabel(status: VolumeRowStatus, planned: Int, target: Int): String {
    if (target == 0) {
        return if (planned > 0) "$planned ${if (planned == 1) "set" else "sets"} · no direct target" else "No direct target"
    }
    val delta = if (planned == 0) "0 sets" else volumeDeltaLabel(planned, target)
    return "${volumeStatusWord(status)} · $delta"
}

/** #76: "faktisk" er den valgte uge; en uge uden data (fx en fremtidig uge) vises som "—". */
internal fun actualWeekLabel(actual: Int?): String = "Actual ${actual ?: "—"}"

internal const val SEVERE_OVERLOAD_PERCENT = 50

/** #144.8: overvolumen over målbåndet er varm amber (eller danger ved ≥ +50 %). */
internal fun volumeOvershootRole(
    status: VolumeRowStatus,
    planned: Int,
    target: Int
): SignalRole = when {
    status != VolumeRowStatus.OVER -> SignalRole.NEUTRAL
    target > 0 && (planned - target) * 100 >= target * SEVERE_OVERLOAD_PERCENT -> SignalRole.DANGER
    else -> SignalRole.WARNING
}

@Composable
private fun DeltaLabel(
    status: VolumeRowStatus,
    planned: Int,
    target: Int,
    modifier: Modifier = Modifier
) {
    val label = volumeRowLabel(status, planned, target)
    when {
        planned > 0 && planned == target -> StatusIconLabel(
            icon = Lucide.Check,
            iconTint = MaterialTheme.colorScheme.tertiary,
            text = label,
            textColor = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = modifier
        )
        target > 0 && status == VolumeRowStatus.OVER -> {
            val overshootColor = signalPalette(volumeOvershootRole(status, planned, target)).base
            StatusIconLabel(
                icon = Lucide.TriangleAlert,
                iconTint = overshootColor,
                text = label,
                textColor = overshootColor,
                modifier = modifier
            )
        }
        target > 0 && status == VolumeRowStatus.UNDER -> {
            val underColor = signalPalette(SignalRole.WARNING).base
            StatusIconLabel(
                icon = Lucide.ArrowDown,
                iconTint = underColor,
                text = label,
                textColor = underColor,
                modifier = modifier
            )
        }
        else -> Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            modifier = modifier
        )
    }
}

@Composable
private fun StatusIconLabel(
    icon: ImageVector,
    iconTint: Color,
    text: String,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(14.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            maxLines = 2
        )
    }
}

/** Målstregen ligger fast på target; skalaen er target × 1,25, så et mål aldrig rammer kanten. */
@Composable
fun VolumeBar(row: LedgerRow, modifier: Modifier = Modifier) {
    val target = row.chain.target
    val track = MaterialTheme.colorScheme.outlineVariant
    val bandColor = MaterialTheme.colorScheme.primary.copy(alpha = VOLUME_BAND_ALPHA)
    val fill = MaterialTheme.colorScheme.primary
    val underColor = signalPalette(SignalRole.WARNING).base
    val overFill = signalPalette(volumeOvershootRole(row.status, row.planned, target)).base
    // A11Y-012: båndgrænsen er en 2 dp tick i outline, ikke den 30 % zone alene.
    val bandEdge = MaterialTheme.colorScheme.outline
    val tick = MaterialTheme.colorScheme.onSurface
    val tickOnFill = CardContainer
    val fillPath = remember { Path() }
    val underDash = remember { PathEffect.dashPathEffect(floatArrayOf(8f, 6f)) }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(16.dp)
    ) {
        val barHeight = 8.dp.toPx()
        val top = (size.height - barHeight) / 2f
        val radius = CornerRadius(barHeight / 2f)
        drawRoundRect(
            color = track,
            topLeft = Offset(0f, top),
            size = Size(size.width, barHeight),
            cornerRadius = radius
        )
        if (target > 0) {
            val edges = volumeBandEdges(target)
            val bandLeft = edges.left * size.width
            val bandRight = edges.right * size.width
            drawRoundRect(
                color = bandColor,
                topLeft = Offset(bandLeft, top),
                size = Size(bandRight - bandLeft, barHeight),
                cornerRadius = radius
            )
            val targetX = size.width / VOLUME_BAR_SCALE
            val fillFraction = volumeBarFillFraction(row.planned, target)
            val fillWidth = fillFraction * size.width
            if (fillWidth > 0f) {
                fillPath.rewind()
                fillPath.addRoundRect(
                    RoundRect(
                        left = 0f,
                        top = top,
                        right = fillWidth,
                        bottom = top + barHeight,
                        cornerRadius = radius
                    )
                )
                clipPath(fillPath) {
                    drawRect(
                        color = fill,
                        topLeft = Offset(0f, top),
                        size = Size(min(fillWidth, targetX), barHeight)
                    )
                    if (fillWidth > targetX) {
                        drawRect(
                            color = overFill,
                            topLeft = Offset(targetX, top),
                            size = Size(fillWidth - targetX, barHeight)
                        )
                    }
                }
            }
            if (row.status == VolumeRowStatus.UNDER) {
                val shortfallEnd = if (bandLeft > fillWidth) bandLeft else targetX
                if (shortfallEnd > fillWidth) {
                    drawRoundRect(
                        color = underColor,
                        topLeft = Offset(fillWidth, top),
                        size = Size(shortfallEnd - fillWidth, barHeight),
                        cornerRadius = radius,
                        style = Stroke(
                            width = 1.5.dp.toPx(),
                            pathEffect = underDash
                        )
                    )
                }
            }
            // B7-01: kanten males kun der, hvor fyldet ikke allerede dækker den.
            val edgeStroke = 2.dp.toPx()
            if (volumeBandEdgeVisible(edges.left, fillFraction)) {
                drawLine(
                    color = bandEdge,
                    start = Offset(bandLeft, top),
                    end = Offset(bandLeft, top + barHeight),
                    strokeWidth = edgeStroke
                )
            }
            if (volumeBandEdgeVisible(edges.right, fillFraction)) {
                drawLine(
                    color = bandEdge,
                    start = Offset(bandRight, top),
                    end = Offset(bandRight, top + barHeight),
                    strokeWidth = edgeStroke
                )
            }
            drawLine(
                color = tick,
                start = Offset(targetX, top - 3.dp.toPx()),
                end = Offset(targetX, top + barHeight + 3.dp.toPx()),
                strokeWidth = 2.dp.toPx()
            )
            if (fillWidth > targetX) {
                // Målstregen over fyldet skal være synlig mod både primary, amber og error.
                drawLine(
                    color = tickOnFill,
                    start = Offset(targetX, top),
                    end = Offset(targetX, top + barHeight),
                    strokeWidth = 2.dp.toPx()
                )
            }
        }
    }
}

internal const val VOLUME_BAR_SCALE = 1.25f

/** Båndet er en lys zone i fyldets farve, så det ikke smelter sammen med fyldet (1,14:1 før). */
internal const val VOLUME_BAND_ALPHA = 0.3f

/** B7-01: en båndkant inde under fyldet er usynlig og må ikke males oven på det. */
internal fun volumeBandEdgeVisible(edge: Float, fill: Float): Boolean = edge > fill

/** Båndets venstre og højre kant som andel af sporets bredde. */
internal data class VolumeBandEdges(val left: Float, val right: Float)

internal fun volumeBandEdges(target: Int): VolumeBandEdges {
    require(target > 0) { "Båndet tegnes kun for target > 0" }
    val scale = target * VOLUME_BAR_SCALE
    val band = VolumeTolerance.band(target)
    return VolumeBandEdges(
        left = (band.first / scale).coerceIn(0f, 1f),
        right = (band.last / scale).coerceIn(0f, 1f)
    )
}

/** Fyldets andel af sporet; over target rager det forbi målstregen på 0,8 (DS-02). */
internal fun volumeBarFillFraction(planned: Int, target: Int): Float =
    if (target <= 0) 0f else (planned / (target * VOLUME_BAR_SCALE)).coerceIn(0f, 1f)

@Composable
fun LedgerRowView(
    row: LedgerRow,
    actual: Int?,
    expanded: Boolean,
    onToggle: () -> Unit,
    onSupplier: ((Supplier) -> Unit)?,
    modifier: Modifier = Modifier,
    shape: Shape = InputShape
) {
    val haptic = LocalHapticFeedback.current
    LedgerTile(shape = shape, modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize()
                .clickable(onClickLabel = "Toggle ${row.muscle.displayName()} details") {
                    haptic.perform(TouchRole.TICK)
                    onToggle()
                }
                // A11Y-009: uden tilstanden hører TalkBack kun et tal, ikke om rækken er åben.
                .semantics { stateDescription = if (expanded) "Expanded" else "Collapsed" }
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = row.muscle.displayName(),
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight(650)),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (row.chain.target == 0) {
                    Text(
                        text = if (row.planned > 0) {
                            "${row.planned} ${if (row.planned == 1) "set" else "sets"} · no direct target"
                        } else {
                            "No direct target"
                        },
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight(650)),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false
                    )
                } else {
                    Text(
                        text = "${row.planned} / ${row.chain.target}",
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight(650)),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "sets",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        // design-rules:allow GRID-4dp — 2dp optical baseline alignment for 'sets' unit
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = if (expanded) Lucide.ChevronUp else Lucide.ChevronDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(Modifier.height(4.dp))
            VolumeBar(row = row)
            Spacer(Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DeltaLabel(
                    status = row.status,
                    planned = row.planned,
                    target = row.chain.target,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = actualWeekLabel(actual),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false
                )
            }

            if (expanded) {
                Spacer(Modifier.height(8.dp))
                HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(4.dp))

                if (row.suppliers.isNotEmpty()) {
                    row.suppliers.forEach { s ->
                        val supplierClick = onSupplier
                        val supplierModifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = SecondaryActionHeight)
                            .then(
                                if (supplierClick != null) {
                                    Modifier.clickable(
                                        onClickLabel = "Adjust sets for ${s.exerciseName}"
                                    ) { supplierClick(s) }
                                } else Modifier
                            )
                            .padding(vertical = 4.dp, horizontal = 4.dp)

                        Row(
                            modifier = supplierModifier,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = s.exerciseName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                // design-rules:allow GRID-4dp — 2dp tight supplier title-to-meta spacing
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "${s.dayName} · ${s.countedSets}\u00A0${if (s.countedSets == 1) "set" else "sets"}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (supplierClick != null) {
                                Spacer(Modifier.width(8.dp))
                                Icon(
                                    imageVector = Lucide.ChevronRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = "No exercises planned",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
            }
        }
    }
}
