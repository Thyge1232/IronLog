package com.example.mymenuapp.ui.screens.training.program.create

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Lucide
import com.example.mymenuapp.domain.volume.LedgerRow
import com.example.mymenuapp.domain.volume.VolumeRowStatus
import com.example.mymenuapp.ui.theme.CardContainer
import com.example.mymenuapp.ui.theme.CardHairline
import com.example.mymenuapp.ui.theme.CardShadowElevation
import com.example.mymenuapp.ui.theme.IronLogAutoSizeFloorMeta
import com.example.mymenuapp.ui.theme.LocalIsDarkTheme
import com.example.mymenuapp.ui.theme.warning

// Testhåndtag: kortet måles alene i ProgramBuilderScreenshotTest (360dp, fontScale 1,3).
internal const val ProgramBuilderVolumeCardTag = "program-builder-volume-card"

/** Kun muskler med planlagt volumen tælles (#47), og båndet kommer fra row.status (VolumeTolerance),
 *  så builderen og cockpittet dømmer ens; uden planlagt volumen findes der intet bånd at rapportere. */
internal fun volumeBandSummary(rows: List<LedgerRow>): String {
    val trained = rows.filter { it.planned > 0 }
    // Læses altid efter "Volume: ", så sætningen er ikke egennavn-stor (R9:UX-023).
    if (trained.isEmpty()) return "no volume planned yet"
    val inBand = trained.count { it.status == VolumeRowStatus.IN_BAND }
    val head = "$inBand of ${trained.size} in band"
    return when (val attention = trained.size - inBand) {
        0 -> "$head · all in band"
        1 -> "$head · 1 needs attention"
        else -> "$head · $attention need attention"
    }
}

@Composable
internal fun VolumeRotationCard(
    summary: VolumeSummary,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onOpen,
        modifier = modifier.fillMaxWidth().testTag(ProgramBuilderVolumeCardTag),
        shape = MaterialTheme.shapes.large,
        color = CardContainer,
        border = if (LocalIsDarkTheme.current ?: isSystemInDarkTheme()) {
            null
        } else {
            BorderStroke(1.dp, CardHairline)
        },
        shadowElevation = CardShadowElevation
    ) {
        val labelColor = MaterialTheme.colorScheme.onSurface
        val metaColor = MaterialTheme.colorScheme.onSurfaceVariant
        val trained = summary.rows.filter { it.planned > 0 }
        val statusDotColor: Color? = when {
            trained.isEmpty() -> null
            trained.all { it.status == VolumeRowStatus.IN_BAND } -> MaterialTheme.colorScheme.tertiary
            else -> warning
        }
        // Én linje (R9:UX-023): "Volume: 2 of 6 in band ›", krymp i stedet for at ombryde.
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (statusDotColor != null) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(statusDotColor)
                )
            }
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = labelColor)) {
                        append("Volume: ")
                    }
                    withStyle(SpanStyle(color = metaColor)) {
                        append(volumeBandSummary(summary.rows))
                    }
                },
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Visible,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = IronLogAutoSizeFloorMeta,
                    maxFontSize = MaterialTheme.typography.bodyMedium.fontSize
                ),
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() }
            )
            Icon(
                imageVector = Lucide.ChevronRight,
                contentDescription = null,
                tint = metaColor,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
