package com.example.mymenuapp.ui.screens.training.volume

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.domain.volume.ChainOperator
import com.example.mymenuapp.domain.volume.LedgerRow
import com.example.mymenuapp.domain.volume.Supplier
import com.example.mymenuapp.domain.volume.VolumeChain
import com.example.mymenuapp.domain.volume.VolumeRowStatus
import com.example.mymenuapp.domain.volume.VolumeTolerance
import com.example.mymenuapp.ui.components.displayName
import com.example.mymenuapp.ui.theme.DataFontFamily
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SignalRole
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import com.example.mymenuapp.ui.theme.signalPalette
import java.util.Locale
import kotlin.math.abs

fun VolumeChain.renderChain(): String {
    val lhs = if (factors.isEmpty()) "$baseline"
    else "$baseline × " + factors.joinToString(" × ") { "%.2f".format(Locale.US, it.value) }
    val op = when (operator) {
        ChainOperator.EXACT -> "="
        ChainOperator.ROUNDED,
        ChainOperator.CLAMP_HIGH,
        ChainOperator.CLAMP_LOW -> "→"
    }
    return "$lhs $op $target"
}

internal fun volumeStatusLabel(status: VolumeRowStatus, planned: Int, target: Int): String {
    val diff = planned - target
    return when (status) {
        VolumeRowStatus.IN_BAND ->
            if (diff == 0) "On target"
            else "OK ${if (diff > 0) "+" else "−"}${abs(diff)}"
        VolumeRowStatus.OVER -> "Over +$diff"
        VolumeRowStatus.UNDER -> "Behind −${abs(diff)}"
    }
}

internal fun volumeStatusRole(status: VolumeRowStatus): SignalRole = when (status) {
    VolumeRowStatus.IN_BAND -> SignalRole.SUCCESS
    VolumeRowStatus.OVER -> SignalRole.WARNING
    VolumeRowStatus.UNDER -> SignalRole.DANGER
}

private const val ZoneAlpha = 0.60f

// VolumeBar skaleres mod target (planned == target = 100%); OVER bruger rampens over-farve.
@Composable
fun VolumeBar(row: LedgerRow, modifier: Modifier = Modifier) {
    val band = VolumeTolerance.band(row.chain.target)
    val target = row.chain.target
    val targetMax = target.toFloat().coerceAtLeast(1f)
    val track = MaterialTheme.colorScheme.surfaceVariant
    val tick = MaterialTheme.colorScheme.onSurfaceVariant
    val rawProgress = if (target > 0) row.planned.toFloat() / targetMax else 0f
    val progress = when (row.status) {
        VolumeRowStatus.IN_BAND -> rawProgress.coerceAtMost(1.0f)
        VolumeRowStatus.OVER -> rawProgress.coerceAtLeast(1.31f)
        VolumeRowStatus.UNDER -> rawProgress
    }
    val fill = com.example.mymenuapp.ui.theme.volumeRampColor(progress)

    Canvas(
        modifier = modifier
            .width(48.dp)
            .height(10.dp)
            .clip(RoundedCornerShape(2.dp))
    ) {
        val h = size.height
        val w = size.width
        drawRect(track, size = size)
        if (target > 0) {
            val zx0 = (w * (band.first.toFloat() / targetMax)).coerceIn(0f, w)
            drawRect(
                color = tick.copy(alpha = ZoneAlpha),
                topLeft = Offset(zx0, 0f),
                size = Size(w - zx0, h)
            )
            val fillFrac = (row.planned / targetMax).coerceIn(0f, 1f)
            drawRect(fill, size = Size(w * fillFrac, h))
            val stroke = 2.dp.toPx()
            drawLine(
                color = tick,
                start = Offset(w - stroke / 2f, 0f),
                end = Offset(w - stroke / 2f, h),
                strokeWidth = stroke
            )
        }
    }
}

// Fast 72dp minimumsbredde låser kolonne-alignment.
@Composable
private fun StatusPill(
    status: VolumeRowStatus,
    planned: Int,
    target: Int,
    modifier: Modifier = Modifier
) {
    if (planned == 0) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(4.dp),
            modifier = modifier
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.widthIn(min = 72.dp).heightIn(min = 24.dp).padding(horizontal = 4.dp)
            ) {
                Text(
                    text = "0 sets",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = DataFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    val role = volumeStatusRole(status)
    val text = volumeStatusLabel(status, planned, target)
    val palette = signalPalette(role)
    Surface(
        color = palette.tint,
        shape = RoundedCornerShape(4.dp),
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.widthIn(min = 72.dp).heightIn(min = 24.dp).padding(horizontal = 4.dp)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = DataFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = palette.onTint,
                maxLines = 1,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun LedgerRowView(
    row: LedgerRow,
    actual: Int?,
    expanded: Boolean,
    onToggle: () -> Unit,
    onSupplier: ((Supplier) -> Unit)?,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize()
            .heightIn(min = SecondaryActionHeight)
            .clip(MaterialTheme.shapes.small)
            .clickable(onClickLabel = "Toggle ${row.muscle.displayName()} details") {
                haptic.perform(TouchRole.TICK)
                onToggle()
            }
            .padding(vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = SecondaryActionHeight),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = row.muscle.displayName(),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                if (actual != null) {
                    Text(
                        text = "last rotation $actual",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = DataFontFamily,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }

            Spacer(Modifier.width(6.dp))
            VolumeBar(row = row)
            Spacer(Modifier.width(8.dp))

            Text(
                text = "${row.planned}/${row.chain.target}",
                modifier = Modifier
                    .widthIn(min = 44.dp)
                    .semantics {
                        contentDescription = "${row.planned} of ${row.chain.target} sets"
                    },
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = DataFontFamily,
                    fontFeatureSettings = "tnum",
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1
            )

            Spacer(Modifier.width(8.dp))
            StatusPill(
                status = row.status,
                planned = row.planned,
                target = row.chain.target
            )
            Spacer(Modifier.width(6.dp))
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }

        if (expanded) {
            Spacer(Modifier.height(8.dp))
            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(4.dp))

            if (row.suppliers.isNotEmpty()) {
                row.suppliers.forEach { s ->
                    val supplierClick = onSupplier
                    val supplierModifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = SecondaryActionHeight)
                        .clip(MaterialTheme.shapes.small)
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
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "${s.dayName} · ${s.countedSets}\u00A0${if (s.countedSets == 1) "set" else "sets"}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = DataFontFamily,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (supplierClick != null) {
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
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