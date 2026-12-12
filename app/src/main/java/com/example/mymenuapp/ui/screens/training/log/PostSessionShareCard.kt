package com.example.mymenuapp.ui.screens.training.log

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.composables.icons.lucide.Dumbbell
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Trophy
import com.example.mymenuapp.domain.AnalyticsCalculator
import com.example.mymenuapp.ui.components.formatComputedKg
import com.example.mymenuapp.ui.components.formatSetSummary
import com.example.mymenuapp.ui.components.formatSignedKg
import com.example.mymenuapp.ui.theme.CardDefaultBorder
import com.example.mymenuapp.ui.theme.CardHairline
import com.example.mymenuapp.ui.theme.CardShape
import com.example.mymenuapp.ui.theme.IronLogHeroValue
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.example.mymenuapp.ui.theme.PillShape
import java.io.File
import java.io.FileOutputStream

private const val MAX_SHARE_PRS = 4
private const val SHARE_CARD_ASPECT_RATIO = 1080f / 1350f
private const val SHARE_CACHE_MAX_AGE_MS = 24L * 60L * 60L * 1000L

/** AP-31: shareable 4:5 (1080×1350 target) session card; never includes bodyweight. */
@Composable
fun PostSessionShareCard(
    summary: AnalyticsCalculator.SessionSummary,
    workoutTitle: String,
    dateLabel: String,
    modifier: Modifier = Modifier
) {
    val prHighlights = summary.liftDeltas
        .filter { it.deltaKg > 0.0 }
        .ifEmpty { summary.blockLiftDeltas.filter { it.deltaKg > 0.0 } }
        .take(MAX_SHARE_PRS)

    IronLogTheme(darkTheme = true) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .aspectRatio(SHARE_CARD_ASPECT_RATIO),
            shape = CardShape,
            color = MaterialTheme.colorScheme.background,
            border = CardDefaultBorder
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Lucide.Dumbbell,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "IRONLOG",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = workoutTitle.ifBlank { "Workout complete" },
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (dateLabel.isNotBlank()) {
                        Text(
                            text = dateLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    shape = CardShape,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ShareStatColumn(
                            label = "Duration",
                            value = formatSessionDuration(summary.durationMinutes)
                        )
                        ShareStatColumn(
                            label = "Sets",
                            value = summary.totalCompletedSets.toString()
                        )
                        ShareStatColumn(
                            label = "Volume",
                            value = "${formatTonnage(summary.totalTonnage)} kg"
                        )
                    }
                }

                if (prHighlights.isNotEmpty()) {
                    Surface(
                        shape = CardShape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Lucide.Trophy,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (prHighlights.size == 1) "Personal Record" else "Personal Records",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                            HorizontalDivider(color = CardHairline)
                            prHighlights.forEach { lift ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = lift.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val w = lift.bestWeight
                                        val r = lift.bestReps
                                        val e1rm = lift.bestE1rm
                                        if (w != null && w > 0.0 && r != null && r > 0) {
                                            val e1rmSuffix = e1rm?.takeIf { it > 0.0 }
                                                ?.let { " · ${formatComputedKg(it)} kg e1RM" }
                                                .orEmpty()
                                            Text(
                                                text = "${formatSetSummary(w, r.toString())}$e1rmSuffix",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Surface(
                                        shape = PillShape,
                                        color = MaterialTheme.colorScheme.tertiaryContainer
                                    ) {
                                        Text(
                                            text = formatSignedKg(lift.deltaKg),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = CardShape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Text(
                                text = "Session logged",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${summary.completedExercises} exercises completed",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShareStatColumn(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = IronLogHeroValue,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

internal fun shareBitmapAsCard(
    context: Context,
    bitmap: ImageBitmap,
    fileNameDate: String
) {
    val cutoffMs = System.currentTimeMillis() - SHARE_CACHE_MAX_AGE_MS
    listOf("shares", "exports").forEach { dirName ->
        File(context.cacheDir, dirName).listFiles()?.forEach { file ->
            if (file.isFile && file.lastModified() < cutoffMs) {
                runCatching { file.delete() }
            }
        }
    }
    val sharesDir = File(context.cacheDir, "shares").apply { mkdirs() }
    val outFile = File(sharesDir, "ironlog-share-$fileNameDate.png")
    FileOutputStream(outFile).use { stream ->
        bitmap.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, stream)
    }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        clipData = ClipData.newUri(context.contentResolver, "IronLog workout card", uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(
        Intent.createChooser(intent, "Share workout card").apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    )
}
