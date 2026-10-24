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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.mymenuapp.ui.components.FlowChipGroup
import com.example.mymenuapp.ui.components.IndustrialSectionCard
import com.example.mymenuapp.ui.components.IronLogFilterChip
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IronLogRemovableChip
import com.example.mymenuapp.ui.components.IronLogTertiaryButton
import com.example.mymenuapp.ui.components.IronLogTextField
import com.example.mymenuapp.ui.components.ironLogAssistChipOutlineColors
import com.example.mymenuapp.ui.theme.ChipMinHeight
import com.example.mymenuapp.ui.theme.ControlBorder
import com.example.mymenuapp.ui.theme.DataFontFamily
import com.example.mymenuapp.ui.theme.PrimaryActionHeight
import com.example.mymenuapp.ui.theme.TextBlue
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import kotlinx.collections.immutable.toImmutableList
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

private val GRANULARITIES = Granularity.entries


@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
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

        // A10: "Add exercise" udgår frem for at stå grå — en grå knap inviterer
        // stadig til et tryk, og arket bag den ville give et ubrugeligt resultat.
        if (enabled) {
            val haptic = LocalHapticFeedback.current
            AssistChip(
                onClick = {
                    haptic.perform(TouchRole.TICK)
                    onAdd()
                },
                leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp)) },
                label = { Text("Add exercise", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold) },
                colors = ironLogAssistChipOutlineColors(),
                // null, ikke udeladt: M3's default er en 1dp outline (CH-01: tonal uden kant).
                border = null,
                shape = RoundedCornerShape(50),
                modifier = Modifier.heightIn(min = ChipMinHeight)
            )
        }
    }

    // Regel 26-undtagelse: årsagen til at kortet er inaktivt ligger på et andet kort
    // længere nede, og kan ikke udledes af titel eller chips.
    if (!enabled) {
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Turn on Strength Trend to edit — these stay saved",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}



@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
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
    val haptic = LocalHapticFeedback.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GRANULARITIES.forEach { gran ->
                IronLogFilterChip(
                    selected = config.granularity == gran,
                    onClick = {
                        haptic.perform(TouchRole.TICK)
                        onGranularityChange(gran)
                    },
                    label = { Text(gran.name) }
                )
            }
        }

        val granularityHelp = when (config.granularity) {
            Granularity.Insight -> "Insight — weekly averages & high-level trends"
            Granularity.Summary -> "Summary — working sets per session"
            Granularity.Raw -> "Raw — all logged sets"
        }
        Text(
            text = granularityHelp,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun IncludeMetricsContent(
    config: ExportConfig,
    onMetricToggle: (MetricType) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    FlowChipGroup(
        items = METRIC_TYPES.toImmutableList(),
        selected = config.includedMetrics,
        onSelect = {
            haptic.perform(TouchRole.TICK)
            onMetricToggle(it)
        },
        multiSelect = true,
        label = { metricLabel(it) }
    )
}


@Composable
internal fun PromptPreviewWithExportSection(
    previewText: String,
    isLoading: Boolean,
    lastUsedDestination: String?,
    onShowFull: () -> Unit,
    onExportCsv: () -> Unit,
    onChatGpt: () -> Unit,
    onGemini: () -> Unit,
    onRecordDestination: (String) -> Unit
) {
    // A4: colorScheme.primary målte 4,11:1 på surfaceVariant i mørkt tema ved 12sp.
    // TextBlue er rollens eget token: 7,93:1 lyst, 8,39:1 mørkt.
    val headingColor = TextBlue
    val onSurfaceVariantColor = MaterialTheme.colorScheme.onSurfaceVariant
    val surfaceVariantColor = MaterialTheme.colorScheme.surfaceVariant
    val outlineVariantColor = MaterialTheme.colorScheme.outlineVariant
    val haptic = LocalHapticFeedback.current
    val isTruncated = previewText.length > 300

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        val annotatedPreview = remember(previewText, headingColor, onSurfaceVariantColor) {
            val truncated = previewText.take(300) + if (isTruncated) "..." else ""
            buildAnnotatedString {
                val lines = truncated.split("\n")
                lines.forEachIndexed { index, line ->
                    if (line.trimStart().startsWith("#")) {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = headingColor)) {
                            append(line)
                        }
                    } else {
                        withStyle(SpanStyle(color = onSurfaceVariantColor)) {
                            append(line)
                        }
                    }
                    if (index < lines.lastIndex) append("\n")
                }
            }
        }

        Surface(
            onClick = {
                haptic.perform(TouchRole.TICK)
                onShowFull()
            },
            shape = MaterialTheme.shapes.medium,
            color = surfaceVariantColor,
            border = BorderStroke(1.dp, outlineVariantColor),
            modifier = Modifier.fillMaxWidth().heightIn(min = 96.dp)
        ) {
            Text(
                text = annotatedPreview,
                modifier = Modifier.padding(12.dp),
                style = MaterialTheme.typography.bodySmall,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
            )
        }

        HorizontalDivider(thickness = 1.dp, color = outlineVariantColor)

        val primaryKey = lastUsedDestination ?: "gemini"
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ExportButton(
                primary = primaryKey == "csv",
                onClick = { haptic.perform(TouchRole.COMMIT); onRecordDestination("csv"); onExportCsv() },
                enabled = !isLoading,
                icon = Icons.Default.Download,
                label = "CSV",
                modifier = Modifier.weight(0.9f)
            )
            ExportButton(
                primary = primaryKey == "gemini",
                onClick = { haptic.perform(TouchRole.COMMIT); onRecordDestination("gemini"); onGemini() },
                enabled = !isLoading,
                icon = Icons.Default.AutoAwesome,
                label = "Gemini",
                modifier = Modifier.weight(1.1f)
            )
            ExportButton(
                primary = primaryKey == "chatgpt",
                onClick = { haptic.perform(TouchRole.COMMIT); onRecordDestination("chatgpt"); onChatGpt() },
                enabled = !isLoading,
                icon = Icons.Default.OpenInBrowser,
                label = "ChatGPT",
                modifier = Modifier.weight(1.2f)
            )
        }

    }
}


internal fun metricLabel(metric: MetricType): String = when (metric) {
    MetricType.Program_CTX -> "Program Context"
    else -> metric.name.replace("_", " ")
}

internal fun metricHelp(metric: MetricType): String = when (metric) {
    MetricType.Volume -> "Volume: weekly hard-set counts per muscle vs targets"
    MetricType.Strength_Trend -> "Strength Trend: max e1RM lines for the selected exercises"
    MetricType.Recovery -> "Recovery: sleep, stress & session RPE per workout"
    MetricType.Program_CTX -> "Program Context: active block, split & progression scheme"
    MetricType.Notes -> "Notes: exercise & per-set notes logged during sessions"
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
    isRotationBased: Boolean,
    today: LocalDate,
    onCustomClick: () -> Unit,
    onSelect: (LocalDate, LocalDate) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val presets = remember(today) { periodPresets(today) }
    val isCustom = currentRange != null && presets.none { it.second == currentRange }
    val bucket = if (isRotationBased) "rotation" else "calendar week"
    val helpText = remember(currentRange, presets, isCustom, today, bucket) {
        val shortFmt = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)
        when {
            currentRange == null -> null
            isCustom -> {
                val (from, to) = currentRange
                val days = ChronoUnit.DAYS.between(from, to).toInt() + 1
                "Custom $days-day window · ${from.format(shortFmt)}–${to.format(shortFmt)} (rolling, ending today)"
            }

            else -> {
                val label = presets.firstOrNull { it.second == currentRange }?.first
                "Rolling ${label ?: ""} window ending today · trends aggregated per $bucket"
            }
        }
    }
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
        if (helpText != null) {
            Text(
                text = helpText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}


@Composable
private fun ExportButton(
    primary: Boolean,
    onClick: () -> Unit,
    enabled: Boolean,
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier
) {
    if (primary) {
        IronLogPrimaryButton(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier,
            contentPadding = PaddingValues(horizontal = 8.dp)
        ) {
            Icon(icon, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        }
    } else {
        IronLogTertiaryButton(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier,
            height = PrimaryActionHeight,
            contentPadding = PaddingValues(horizontal = 8.dp),
            border = BorderStroke(1.dp, ControlBorder),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.onSurface
            )
        ) {
            Icon(icon, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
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
                        val diffItems = mutableListOf<Triple<String, String, String>>()
                        action.newTargetWeight?.let { newW ->
                            val oldW = action.currentTargetWeight?.let { "${it}\u00A0kg" } ?: "−"
                            diffItems.add(Triple("Target: ", oldW, "${newW}\u00A0kg"))
                        }
                        action.newTargetReps?.let { newR ->
                            val oldR = action.currentTargetReps?.toString() ?: "−"
                            diffItems.add(Triple("Reps: ", oldR, "$newR"))
                        }
                        action.newTargetRpe?.let { newR ->
                            val oldR = action.currentTargetRpe?.let { "@$it" } ?: "−"
                            diffItems.add(Triple("RPE: ", oldR, "@$newR"))
                        }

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
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = DataFontFamily,
                                fontFeatureSettings = "tnum"
                            )
                        )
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
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = DataFontFamily,
                                fontFeatureSettings = "tnum"
                            )
                        )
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

