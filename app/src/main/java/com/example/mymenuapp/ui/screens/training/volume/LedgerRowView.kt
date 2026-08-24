package com.example.mymenuapp.ui.screens.training.volume

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mymenuapp.domain.volume.ChainOperator
import com.example.mymenuapp.domain.volume.LedgerRow
import com.example.mymenuapp.domain.volume.Supplier
import com.example.mymenuapp.domain.volume.VolumeChain
import com.example.mymenuapp.domain.volume.VolumeRowStatus
import com.example.mymenuapp.domain.volume.VolumeTolerance
import com.example.mymenuapp.ui.components.displayName
import com.example.mymenuapp.ui.components.muscleShortCode
import com.example.mymenuapp.ui.theme.CardHairline
import com.example.mymenuapp.ui.theme.DataFontFamily
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SignalRole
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

/**
 * A2-1 (audit runde 2, fund 1): "OK" bar nul information — negationstest-fejl.
 * Labels er nu sluttelige: ON TARGET (planned == target), OK ±N (inden for
 * tolerancen, N sæts difference), OVER +N / BEHIND −N (uden for). Deltaer er i
 * SÆT, ikke procent (fund 6): de kan efterregnes mod "planned/target"-teksten
 * ved siden af. Status beregnes fortsat af VolumeTolerance (SSOT) — dette er
 * ren label-mapping.
 */
internal fun volumeStatusLabel(status: VolumeRowStatus, planned: Int, target: Int): String {
    val diff = planned - target
    return when (status) {
        VolumeRowStatus.IN_BAND ->
            if (diff == 0) "ON TARGET"
            else "OK ${if (diff > 0) "+" else "−"}${abs(diff)}"
        VolumeRowStatus.OVER -> "OVER +$diff"
        VolumeRowStatus.UNDER -> "BEHIND −${abs(diff)}"
    }
}

internal fun volumeStatusRole(status: VolumeRowStatus): SignalRole = when (status) {
    VolumeRowStatus.IN_BAND -> SignalRole.SUCCESS
    VolumeRowStatus.OVER -> SignalRole.WARNING
    VolumeRowStatus.UNDER -> SignalRole.DANGER
}

/**
 * #VC-15: tolerancezonens skygge stod på 0.40f og målte 2,07:1 lys / 2,12:1 mørk mod den
 * utonede bane — under WCAG 1.4.11's 3:1 for en grænse der bærer betydning ("hvor ligger
 * målbåndet"). 0.60f måler 3,21:1 / 3,09:1 (uimeasure.py contrast, onSurfaceVariant over
 * surfaceVariant). 0.55f blev forkastet: 2,85:1 / 2,82:1, altså stadig under kravet.
 */
private const val ZoneAlpha = 0.60f

@Composable
fun VolumeBar(row: LedgerRow, modifier: Modifier = Modifier) {
    val band = VolumeTolerance.band(row.chain.target)
    val scaleMax = band.last.toFloat().coerceAtLeast(1f)
    val track = MaterialTheme.colorScheme.surfaceVariant
    val tick = MaterialTheme.colorScheme.onSurfaceVariant
    // Anvender Theme.kt's semantiske volumefarve baseret på progress mod målet
    val progress = if (row.chain.target > 0) row.planned.toFloat() / row.chain.target.toFloat() else 0f
    val fill = com.example.mymenuapp.ui.theme.volumeRampColor(progress)

    Canvas(
        modifier = modifier
            .width(68.dp)
            .height(10.dp)
            .clip(RoundedCornerShape(2.dp))
    ) {
        val h = size.height
        val w = size.width
        drawRect(track, size = size)
        val zx0 = w * (band.first / scaleMax).coerceIn(0f, 1f)
        drawRect(
            color = tick.copy(alpha = ZoneAlpha),
            topLeft = Offset(zx0, 0f),
            size = Size(w - zx0, h)
        )
        val fillFrac = (row.planned / scaleMax).coerceIn(0f, 1f)
        drawRect(fill, size = Size(w * fillFrac, h))
        val tx = (w * (row.chain.target / scaleMax)).coerceIn(0f, w)
        drawLine(
            color = tick,
            start = Offset(tx, 0f),
            end = Offset(tx, h),
            strokeWidth = 2.dp.toPx()
        )
    }
}

@Composable
private fun StatusPill(status: VolumeRowStatus, planned: Int, target: Int) {
    if (planned == 0) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.dp, CardHairline),
            modifier = Modifier.defaultMinSize(minWidth = 54.dp, minHeight = 24.dp)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)) {
                Text(
                    text = "0 SETS",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
        shape = RoundedCornerShape(50),
        border = palette.border?.let { BorderStroke(1.dp, it) },
        modifier = Modifier.defaultMinSize(minWidth = 54.dp, minHeight = 24.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.onTint
            )
        }
    }
}

/**
 * Harmoniseret LedgerRow: Indlejret som ren række i sektionskortet (Anti-Nesting konform).
 * Følger hierarkiet fra MuscleHeatmapRow & KeyLiftsSection i AnalyticsScreen.
 */
@Composable
fun LedgerRowView(
    row: LedgerRow,
    expanded: Boolean,
    onToggle: () -> Unit,
    onSupplier: (Supplier) -> Unit,
    modifier: Modifier = Modifier
) {
    val band = VolumeTolerance.band(row.chain.target)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(onClickLabel = "Toggle ${row.muscle.displayName()} details") { onToggle() }
            .padding(vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = SecondaryActionHeight),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Enkelt, ren muskel-label uden 3-bogstavskode (1:1 med Analytics)
            Text(
                text = row.muscle.displayName(),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            Spacer(Modifier.width(8.dp))
            VolumeBar(row = row)
            Spacer(Modifier.width(12.dp))

            Text(
                text = "${row.planned}/${row.chain.target}",
                modifier = Modifier.semantics {
                    contentDescription = "${row.planned} of ${row.chain.target} sets"
                },
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = DataFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(Modifier.width(10.dp))
            StatusPill(status = row.status, planned = row.planned, target = row.chain.target)
            Spacer(Modifier.width(6.dp))
            // A2-8: rækkerne har altid været klikbare, men uden affordance — justeringsstien
            // (leverandør → SupplierSetEditorSheet) var dermed usynlig, hvilket auditen læste
            // som "ingen primær handling". Samme chevron-mønster som BaselinesFold/zero-gruppen.
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null, // rækken selv har onClickLabel ("Toggle … details")
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }

        if (expanded) {
            Spacer(Modifier.height(8.dp))
            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(8.dp))

            Text(
                text = "${row.chain.renderChain()} · BAND ${band.first}–${band.last}",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = DataFontFamily,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 6.dp)
            )

            if (row.suppliers.isNotEmpty()) {
                row.suppliers.forEach { s ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            // #VC-14: 40dp var under 48dp-minimum, og det her er den primære
                            // vej til at redigere planlagte sæt. Samme token som scan-linjen.
                            .heightIn(min = SecondaryActionHeight)
                            .clip(MaterialTheme.shapes.small)
                            .clickable { onSupplier(s) }
                            .padding(vertical = 4.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = s.exerciseName,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${s.dayName} · ${s.countedSets} ${if (s.countedSets == 1) "SET" else "SETS"}",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = DataFontFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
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