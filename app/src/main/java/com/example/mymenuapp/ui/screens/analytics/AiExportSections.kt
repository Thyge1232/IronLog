package com.example.mymenuapp.ui.screens.analytics

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.domain.ai.ExportConfig
import com.example.mymenuapp.domain.ai.Granularity
import com.example.mymenuapp.domain.ai.MetricType
import com.example.mymenuapp.domain.ai.PromptLocale
import com.example.mymenuapp.domain.ai.ValidatedAiAction
import com.example.mymenuapp.ui.components.IndustrialSectionCard
import com.example.mymenuapp.ui.components.IronLogFilterChip
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IronLogRemovableChip
import com.example.mymenuapp.ui.components.IronLogSettingRow
import com.example.mymenuapp.ui.components.IronLogTertiaryButton
import com.example.mymenuapp.ui.components.IronLogTextField
import com.example.mymenuapp.ui.components.formatRpeTarget
import com.example.mymenuapp.ui.components.formatWeight
import com.example.mymenuapp.ui.theme.ControlBorder
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.TextBlue
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val GRANULARITIES = Granularity.entries


@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TrendExerciseSection(
    selectedIds: Set<Long>,
    availableExercises: List<ExerciseOption>,
    orphanNames: Map<Long, String>,
    enabled: Boolean,
    onRemove: (Long) -> Unit,
    onAdd: () -> Unit
) {
    val chips = remember(availableExercises, selectedIds, orphanNames) {
        val avail = availableExercises.associateBy { it.id }
        val known = availableExercises
            .filter { it.id in selectedIds }
            .map { Triple(it.id, it.name, false) }
        val orphans = (selectedIds - avail.keys).sorted()
            .map { id -> Triple(id, orphanNames[id] ?: "Exercise $id", true) }
        known + orphans
    }
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        if (selectedIds.isEmpty()) {
            Text(
                "No exercises selected — tap Add exercise to pick",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium
            )
        } else {
            chips.forEach { (id, name, isOrphan) ->
                IronLogRemovableChip(
                    label = name,
                    subLabel = if (isOrphan) "no data" else null,
                    enabled = enabled,
                    onRemove = { onRemove(id) }
                )
            }
        }

        if (enabled) {
            val haptic = LocalHapticFeedback.current
            TextButton(
                onClick = {
                    haptic.perform(TouchRole.TICK)
                    onAdd()
                },
                modifier = Modifier.heightIn(min = SecondaryActionHeight),
                contentPadding = PaddingValues(horizontal = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("Add exercise", style = MaterialTheme.typography.labelLarge)
            }
        }
    }

    if (!enabled) {
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Turn on Strength Trend to edit — these stay saved",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}



@Composable
internal fun ResponseLanguageContent(
    config: ExportConfig,
    onLocaleChange: (PromptLocale) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PromptLocale.entries.forEach { locale ->
            IronLogFilterChip(
                selected = config.locale == locale,
                onClick = {
                    haptic.perform(TouchRole.TICK)
                    onLocaleChange(locale)
                },
                label = { Text(localeLabel(locale)) }
            )
        }
    }
}

private fun localeLabel(locale: PromptLocale): String = when (locale) {
    PromptLocale.En -> "English"
    PromptLocale.Da -> "Dansk"
}

@Composable
internal fun DataGranularityContent(
    config: ExportConfig,
    onGranularityChange: (Granularity) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().selectableGroup()) {
        GRANULARITIES.forEach { gran ->
            GranularityOption(
                label = gran.name,
                description = granularityDescription(gran),
                selected = config.granularity == gran,
                onClick = { onGranularityChange(gran) }
            )
        }
    }
}

private fun granularityDescription(granularity: Granularity): String = when (granularity) {
    Granularity.Insight -> "Weekly averages & high-level trends"
    Granularity.Summary -> "Working sets per session"
    Granularity.Raw -> "All logged sets"
}

@Composable
private fun GranularityOption(
    label: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = SecondaryActionHeight)
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = {
                    haptic.perform(TouchRole.TICK)
                    onClick()
                }
            ),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = null,
            colors = RadioButtonDefaults.colors(
                selectedColor = MaterialTheme.colorScheme.primary,
                unselectedColor = MaterialTheme.colorScheme.outline
            )
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
internal fun IncludeMetricsContent(
    config: ExportConfig,
    onMetricToggle: (MetricType) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Column(modifier = Modifier.fillMaxWidth()) {
        METRIC_TYPES.forEach { metric ->
            IronLogSettingRow(
                label = metricLabel(metric),
                subtitle = metricHelp(metric),
                titleStyle = MaterialTheme.typography.titleMedium,
                subtitleStyle = MaterialTheme.typography.bodyMedium
            ) {
                Switch(
                    checked = metric in config.includedMetrics,
                    onCheckedChange = {
                        haptic.perform(TouchRole.TICK)
                        onMetricToggle(metric)
                    }
                )
            }
        }
    }
}


internal fun metricLabel(metric: MetricType): String = when (metric) {
    MetricType.Program_CTX -> "Program Context"
    else -> metric.name.replace("_", " ")
}

internal fun metricHelp(metric: MetricType): String = when (metric) {
    MetricType.Volume -> "Weekly hard-set counts per muscle vs targets"
    MetricType.Strength_Trend -> "Max e1RM lines for the selected exercises"
    MetricType.Recovery -> "Sleep, stress & session RPE per workout"
    MetricType.Program_CTX -> "Active block, split & progression scheme"
    MetricType.Notes -> "Exercise & per-set notes logged during sessions"
}

internal fun periodPresets(today: LocalDate): List<Pair<String, Pair<LocalDate, LocalDate>>> =
    listOf(
        "7 days" to (today.minusDays(7) to today),
        "4 weeks" to (today.minusWeeks(4) to today),
        "12 weeks" to (today.minusWeeks(12) to today),
        "YTD" to (today.withDayOfYear(1) to today),
    )


@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PeriodPresetsRow(
    currentRange: Pair<LocalDate, LocalDate>?,
    today: LocalDate,
    sessionCount: Int,
    onCustomClick: () -> Unit,
    onSelect: (LocalDate, LocalDate) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val presets = remember(today) { periodPresets(today) }
    val isCustom = currentRange != null && presets.none { it.second == currentRange }
    val summary = remember(currentRange, sessionCount) {
        currentRange?.let { (from, to) ->
            val shortFmt = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)
            val sessions = if (sessionCount == 1) "1 session" else "$sessionCount sessions"
            "${from.format(shortFmt)} – ${to.format(shortFmt)} · $sessions"
        }
    }
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            presets.forEach { (label, range) ->
                IronLogFilterChip(
                    selected = !isCustom && currentRange == range,
                    onClick = {
                        haptic.perform(TouchRole.TICK)
                        onSelect(range.first, range.second)
                    },
                    label = { Text(label) }
                )
            }
            IronLogFilterChip(
                selected = isCustom,
                onClick = {
                    haptic.perform(TouchRole.TICK)
                    onCustomClick()
                },
                leadingIcon = { Icon(Icons.Default.CalendarMonth, null, Modifier.size(16.dp)) },
                label = { Text("Custom") }
            )
        }
        if (summary != null) {
            Text(
                text = summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}


internal fun copyPromptToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("IronLog AI Prompt", text))
}

internal fun openExternalApp(context: Context, packageName: String, fallbackUrl: String) {
    val launch = context.packageManager.getLaunchIntentForPackage(packageName)
    if (launch != null) {
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(launch) }
    } else {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(fallbackUrl)))
        }
    }
}

@Composable
internal fun AiImportSection(
    uiState: AiExportUiState,
    onImportTextChanged: (String) -> Unit,
    onParseClick: () -> Unit,
    onToggleAction: (String) -> Unit,
    onApplyActions: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        IndustrialSectionCard(title = "Paste AI Response") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                IronLogTextField(
                    value = uiState.importedRawText,
                    onValueChange = onImportTextChanged,
                    placeholder = { Text("Paste AI response...") },
                    singleLine = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp, max = 220.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IronLogTertiaryButton(
                        onClick = {
                            haptic.perform(TouchRole.COMMIT)
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clip = clipboard.primaryClip?.getItemAt(0)?.text?.toString()
                            if (!clip.isNullOrBlank()) {
                                onImportTextChanged(clip)
                                onParseClick()
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        // "Paste" keeps the label from clipping when ANALYZE takes weight(0.6f).
                        Text("Paste", maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelMedium)
                    }

                    if (uiState.importedRawText.isNotBlank()) {
                        IronLogPrimaryButton(
                            text = "Analyze",
                            onClick = {
                                haptic.perform(TouchRole.COMMIT)
                                onParseClick()
                            },
                            modifier = Modifier.weight(0.6f)
                        )
                    }
                }
            }
        }

        uiState.parsedPatch?.let { patch ->
            IndustrialSectionCard(title = "Recommended Adjustments") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = patch.summary,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    HorizontalDivider(color = ControlBorder)

                    if (patch.actions.isEmpty()) {
                        Text(
                            text = "No adjustments found.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        patch.actions.forEach { action ->
                            val isSelected = action.id in uiState.selectedActionIds
                            AiActionItemCard(
                                action = action,
                                isSelected = isSelected,
                                onToggle = { onToggleAction(action.id) }
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        IronLogPrimaryButton(
                            text = if (uiState.isImporting) "Applying..." else "Apply Selected (${uiState.selectedActionIds.size})",
                            onClick = {
                                haptic.perform(TouchRole.COMMIT)
                                onApplyActions()
                            },
                            enabled = !uiState.isImporting && uiState.selectedActionIds.isNotEmpty(),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AiActionItemCard(
    action: ValidatedAiAction,
    isSelected: Boolean,
    onToggle: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
    val borderColor = if (isSelected) MaterialTheme.colorScheme.primary else ControlBorder

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                role = Role.Checkbox,
                onClick = {
                    haptic.perform(TouchRole.TICK)
                    onToggle()
                }
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Checkbox(
                checked = isSelected,
                onCheckedChange = null,
                colors = CheckboxDefaults.colors(
                    checkedColor = MaterialTheme.colorScheme.primary
                )
            )

            Spacer(modifier = Modifier.width(8.dp))

            Column(modifier = Modifier.weight(1f)) {
                when (action) {
                    is ValidatedAiAction.AdjustTarget -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.TrendingUp,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = action.exerciseName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        val diffItems = targetDiffItems(
                            currentWeight = action.currentTargetWeight,
                            newWeight = action.newTargetWeight,
                            currentReps = action.currentTargetReps,
                            newReps = action.newTargetReps,
                            currentRpe = action.currentTargetRpe,
                            newRpe = action.newTargetRpe
                        )
                        if (diffItems.isNotEmpty()) {
                            val annotatedDiff = buildAnnotatedString {
                                diffItems.forEachIndexed { index, (prefix, oldVal, newVal) ->
                                    if (index > 0) {
                                        withStyle(SpanStyle(color = mutedColor)) {
                                            append(" · ")
                                        }
                                    }
                                    withStyle(SpanStyle(color = mutedColor)) {
                                        append("$prefix$oldVal ➔ ")
                                    }
                                    withStyle(SpanStyle(color = TextBlue, fontWeight = FontWeight.Bold)) {
                                        append(newVal)
                                    }
                                }
                            }
                            Text(
                                text = annotatedDiff,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }

                    is ValidatedAiAction.AdjustSets -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.FitnessCenter,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${action.exerciseName} (${action.dayName})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        if (action.currentSets != action.newSets) {
                            val oldUnit = if (action.currentSets == 1) "set" else "sets"
                            val newUnit = if (action.newSets == 1) "set" else "sets"
                            val annotatedSetsDiff = buildAnnotatedString {
                                withStyle(SpanStyle(color = mutedColor)) {
                                    append("Volume: ${action.currentSets}\u00A0$oldUnit ➔ ")
                                }
                                withStyle(SpanStyle(color = TextBlue, fontWeight = FontWeight.Bold)) {
                                    append("${action.newSets}\u00A0$newUnit")
                                }
                            }
                            Text(
                                text = annotatedSetsDiff,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }

                    is ValidatedAiAction.SwapExercise -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.SwapHoriz,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Exercise Swap (${action.dayName})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        val annotatedSwapDiff = buildAnnotatedString {
                            withStyle(SpanStyle(color = mutedColor)) {
                                append("${action.currentExerciseName} ➔ ")
                            }
                            withStyle(SpanStyle(color = TextBlue, fontWeight = FontWeight.Bold)) {
                                append(action.replacementExerciseName)
                            }
                        }
                        Text(
                            text = annotatedSwapDiff,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                action.reason?.let { reason ->
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = reason,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/** Kun felter der faktisk ændres; uændrede værdier er støj i en anbefalet diff (UI-16). */
internal fun targetDiffItems(
    currentWeight: Double?,
    newWeight: Double?,
    currentReps: Int?,
    newReps: Int?,
    currentRpe: Float?,
    newRpe: Float?
): List<Triple<String, String, String>> = buildList {
    if (newWeight != null && newWeight != currentWeight) {
        add(
            Triple(
                "Target: ",
                currentWeight?.let { "${formatWeight(it)} kg" } ?: "−",
                "${formatWeight(newWeight)} kg"
            )
        )
    }
    if (newReps != null && newReps != currentReps) {
        add(Triple("Reps: ", currentReps?.toString() ?: "−", "$newReps"))
    }
    if (newRpe != null && newRpe != currentRpe) {
        add(
            Triple(
                "RPE: ",
                currentRpe?.let(::formatRpeTarget) ?: "−",
                formatRpeTarget(newRpe)
            )
        )
    }
}

