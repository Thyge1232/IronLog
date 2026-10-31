package com.example.mymenuapp.ui.screens.analytics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.TrendingUp
import com.example.mymenuapp.ui.components.IronLogBottomSheet
import com.example.mymenuapp.ui.components.IronLogSheetFooter
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.ui.components.IronLogSheetSection
import com.example.mymenuapp.ui.components.formatDeltaKg
import com.example.mymenuapp.ui.components.formatE1rm
import com.example.mymenuapp.ui.theme.SignalRole
import com.example.mymenuapp.ui.theme.signalPalette
import com.example.mymenuapp.ui.components.formatRpe
import com.example.mymenuapp.ui.components.formatWeight
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Bundark pr. øvelse (#92f): seneste pas, e1RM-kurve og næste planlagte mål. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ExerciseDetailSheet(
    detail: ExerciseDetailState,
    span: String,
    isRelativeStrength: Boolean = false,
    bodyweightKg: Double? = null,
    onDismiss: () -> Unit
) {
    IronLogBottomSheet(
        onDismissRequest = onDismiss,
        header = {
            IronLogSheetHeader(
                onClose = onDismiss,
                icon = Lucide.TrendingUp,
                closeContentDescription = "Close exercise details"
            ) {
                Text(
                    text = detail.exerciseName,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() }
                )
            }
        },
        footer = { IronLogSheetFooter(primaryText = "Done", onPrimaryClick = onDismiss) }
    ) {
        Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
            IronLogSheetSection(title = "Last session") {
                if (detail.isLoading) {
                    SheetLine("Loading")
                } else if (detail.lastDate == null) {
                    SheetLine("No sets logged yet")
                } else {
                    SheetLine(detail.lastDate.format(DETAIL_DATE_FORMAT), emphasised = true)
                    detail.lastSets.forEach { set ->
                        SheetLine(
                            buildString {
                                append("${formatWeight(set.weightKg)}\u00A0kg × ${set.reps}")
                                set.rpe?.let { append(" · RPE ${formatRpe(it)}") }
                            }
                        )
                    }
                }
            }
            val isRel = isRelativeStrength && bodyweightKg != null && bodyweightKg > 0.0
            val sectionTitle = if (isRel) "Relative strength · last $span" else "e1RM · last $span"
            IronLogSheetSection(title = sectionTitle) {
                val series = detail.e1rmSeries
                when {
                    detail.isLoading -> SheetLine("Loading")
                    series.isEmpty() -> SheetLine("No e1RM in this period")
                    else -> {
                        val bwFloat = bodyweightKg?.toFloat() ?: 1f
                        val plotSeries = if (isRel) series.map { it / bwFloat } else series
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            E1rmSparkline(
                                series = plotSeries,
                                modifier = Modifier.weight(1f).height(56.dp)
                            )
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = if (isRel) {
                                        String.format(Locale.US, "%.2f×BW", plotSeries.last())
                                    } else {
                                        "${formatE1rm(series.last())}\u00A0kg"
                                    },
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight(650),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                                if (plotSeries.size >= 2) {
                                    val rawDelta = series.last() - series.first()
                                    val isPositive = rawDelta > 0f
                                    val deltaText = if (isRel) {
                                        String.format(Locale.US, "%+.2f×", plotSeries.last() - plotSeries.first())
                                    } else {
                                        formatDeltaKg(rawDelta)
                                    }
                                    Text(
                                        text = deltaText,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = if (isPositive) FontWeight(650) else FontWeight.Normal,
                                        color = if (isPositive) {
                                            signalPalette(SignalRole.SUCCESS).base
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
            IronLogSheetSection(title = "Next planned") {
                val target = detail.nextTarget
                when {
                    detail.isLoading -> SheetLine("Loading")
                    target == null -> SheetLine("Not in your active program")
                    target.weightKg == null -> SheetLine("${target.reps} reps · no weight set yet")
                    else -> SheetLine(
                        buildString {
                            append("${formatWeight(target.weightKg)}\u00A0kg × ${target.reps}")
                            target.rpe?.let { append(" · RPE ${formatRpe(it)}") }
                        },
                        emphasised = true
                    )
                }
            }
        }
    }
}

@Composable
private fun SheetLine(text: String, emphasised: Boolean = false) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = if (emphasised) FontWeight(650) else null,
        color = if (emphasised) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
    )
}

private val DETAIL_DATE_FORMAT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.ENGLISH)
