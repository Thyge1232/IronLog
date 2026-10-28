package com.example.mymenuapp.ui.screens.training.program.create

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.domain.volume.LedgerRow
import com.example.mymenuapp.domain.volume.VolumeRowStatus
import com.example.mymenuapp.ui.theme.CardHairline
import com.example.mymenuapp.ui.theme.CardShadowElevation
import com.example.mymenuapp.ui.theme.IronLogAutoSizeFloorMeta
import com.example.mymenuapp.ui.theme.IronLogAutoSizeFloorTitle
import com.example.mymenuapp.ui.theme.LocalIsDarkTheme

// Testhåndtag: kortet måles alene i ProgramBuilderScreenshotTest (360dp, fontScale 1,3).
internal const val ProgramBuilderVolumeCardTag = "program-builder-volume-card"

/** Kun muskler med planlagt volumen tælles (#47), og båndet kommer fra row.status (VolumeTolerance),
 *  så builderen og cockpittet dømmer ens; uden planlagt volumen findes der intet bånd at rapportere. */
internal fun volumeBandSummary(rows: List<LedgerRow>): String {
    val trained = rows.filter { it.planned > 0 }
    if (trained.isEmpty()) return "No volume planned yet"
    val muscleWord = if (trained.size == 1) "muscle" else "muscles"
    val inBand = trained.count { it.status == VolumeRowStatus.IN_BAND }
    val head = "$inBand of ${trained.size} $muscleWord in band"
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
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = if (LocalIsDarkTheme.current ?: isSystemInDarkTheme()) {
            null
        } else {
            BorderStroke(1.dp, CardHairline)
        },
        shadowElevation = CardShadowElevation
    ) {
        Column(
            modifier = Modifier.padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Én linje, krymp i stedet for at ombryde: fast højde klipper descenders.
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Volume per rotation",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Visible,
                    autoSize = TextAutoSize.StepBased(
                        minFontSize = IronLogAutoSizeFloorTitle,
                        maxFontSize = MaterialTheme.typography.titleMedium.fontSize
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() }
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Open cockpit",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Visible,
                        autoSize = TextAutoSize.StepBased(
                            minFontSize = IronLogAutoSizeFloorMeta,
                            maxFontSize = MaterialTheme.typography.labelLarge.fontSize
                        )
                    )
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            Text(
                text = volumeBandSummary(summary.rows),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Visible,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = IronLogAutoSizeFloorMeta,
                    maxFontSize = MaterialTheme.typography.bodyMedium.fontSize
                )
            )
        }
    }
}
