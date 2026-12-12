package com.example.mymenuapp.ui.screens.analytics

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.PersistableBundle
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.TextAutoSize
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ArrowLeftRight
import com.composables.icons.lucide.ClipboardPaste
import com.composables.icons.lucide.Copy
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.TrendingDown
import com.composables.icons.lucide.TrendingUp
import com.example.mymenuapp.domain.HardSetConstants
import com.example.mymenuapp.domain.ai.ExportConfig
import com.example.mymenuapp.domain.ai.Granularity
import com.example.mymenuapp.domain.ai.MetricType
import com.example.mymenuapp.domain.ai.ValidatedAiAction
import com.example.mymenuapp.ui.components.IndustrialSectionCard
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IronLogRemovableChip
import com.example.mymenuapp.ui.components.IronLogSecondaryButton
import com.example.mymenuapp.ui.components.IronLogSettingRow
import com.example.mymenuapp.ui.components.IronLogTertiaryButton
import com.example.mymenuapp.ui.components.IronLogTextField
import com.example.mymenuapp.ui.components.PeriodChips
import com.example.mymenuapp.ui.components.formatRpe
import com.example.mymenuapp.ui.components.formatRpeTarget
import com.example.mymenuapp.ui.components.formatWeight
import com.example.mymenuapp.ui.theme.ActionShape
import com.example.mymenuapp.ui.theme.CardContainer
import com.example.mymenuapp.ui.theme.CardHairline
import com.example.mymenuapp.ui.theme.CardShape
import com.example.mymenuapp.ui.theme.ControlBorder
import com.example.mymenuapp.ui.theme.IronLogAutoSizeFloorMeta
import com.example.mymenuapp.ui.theme.LocalIsDarkTheme
import com.example.mymenuapp.ui.theme.PillShape
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.TextBlue
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.findActivity
import com.example.mymenuapp.ui.theme.groupedVerticalCardShape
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
                "No exercises selected",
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
                    imageVector = Lucide.Plus,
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
            text = "Turn on Strength Trend to edit",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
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
            val checked = metric in config.includedMetrics
            IronLogSettingRow(
                label = metricLabel(metric),
                subtitle = metricHelp(metric),
                titleStyle = MaterialTheme.typography.titleMedium,
                subtitleStyle = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.toggleable(
                    value = checked,
                    role = Role.Switch,
                    onValueChange = {
                        haptic.perform(TouchRole.TICK)
                        onMetricToggle(metric)
                    }
                )
            ) {
                Switch(
                    checked = checked,
                    onCheckedChange = null
                )
            }
        }
        Text(
            text = hardSetRuleText(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

/** One definition of the volume rule: an unrated set counts at DEFAULT_RPE, so it is not excluded. */
internal fun hardSetRuleText(): String =
    "Hard set = RPE ≥ ${formatRpe(HardSetConstants.RPE_THRESHOLD)}, or no RPE logged"


internal fun metricLabel(metric: MetricType): String = when (metric) {
    MetricType.Program_CTX -> "Program Context"
    else -> metric.name.replace("_", " ")
}

internal fun metricHelp(metric: MetricType): String = when (metric) {
    MetricType.Volume -> "Hard-set counts per muscle vs targets"
    MetricType.Strength_Trend -> "Max e1RM lines for the selected exercises"
    MetricType.Recovery -> "Sleep, stress & session RPE per workout"
    MetricType.Program_CTX -> "Active block, split & progression scheme"
    MetricType.Notes -> "Exercise notes logged during sessions"
}

private const val CustomPeriodChipLabel = "Custom"
private const val CustomPeriodLabel = "Edit custom range"

internal fun periodPresets(today: LocalDate): List<Pair<String, Pair<LocalDate, LocalDate>>> =
    listOf(
        "4W" to (today.minusWeeks(4) to today),
        "12W" to (today.minusWeeks(12) to today),
        "6M" to (today.minusMonths(6) to today),
        "1Y" to (today.minusYears(1) to today),
    )

private val PeriodShortDate = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)
private val PeriodDateWithYear = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH)

// Under fire sessioner kan prompten ikke erklære en trend (AiReportEngine kræver 2+2).
private const val ThinBasisBelowSessions = 4

internal fun periodSummary(from: LocalDate, to: LocalDate, sessionCount: Int): String {
    val range = if (from.year == to.year) {
        "${from.format(PeriodShortDate)} – ${to.format(PeriodDateWithYear)}"
    } else {
        "${from.format(PeriodDateWithYear)} – ${to.format(PeriodDateWithYear)}"
    }
    val sessions = if (sessionCount == 1) "1 session" else "$sessionCount sessions"
    val basis = if (sessionCount < ThinBasisBelowSessions) " · Limited data for trends" else ""
    return "$range · $sessions$basis"
}


@Composable
internal fun PeriodPresetsRow(
    currentRange: Pair<LocalDate, LocalDate>?,
    today: LocalDate,
    sessionCount: Int,
    onCustomClick: () -> Unit,
    onSelect: (LocalDate, LocalDate) -> Unit
) {
    val presets = remember(today) { periodPresets(today) }
    val isCustom = currentRange != null && presets.none { it.second == currentRange }
    val summary = remember(currentRange, sessionCount) {
        currentRange?.let { (from, to) -> periodSummary(from, to, sessionCount) }
    }
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val segmentLabels = remember(presets) { presets.map { it.first } + CustomPeriodChipLabel }
        val selectedLabel = if (isCustom) {
            CustomPeriodChipLabel
        } else {
            presets.firstOrNull { it.second == currentRange }?.first.orEmpty()
        }
        PeriodChips(
            items = segmentLabels,
            selected = selectedLabel,
            onSelect = { label ->
                if (label == CustomPeriodChipLabel) {
                    onCustomClick()
                } else {
                    presets.firstOrNull { it.first == label }?.second?.let { onSelect(it.first, it.second) }
                }
            },
            label = { it }
        )
        if (isCustom) {
            TextButton(
                onClick = onCustomClick,
                modifier = Modifier.heightIn(min = SecondaryActionHeight),
                contentPadding = PaddingValues(horizontal = 8.dp)
            ) {
                Text(
                    text = CustomPeriodLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = TextBlue
                )
            }
        }
        if (summary != null) {
            Text(
                text = summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}


internal fun copyPromptToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText("IronLog AI Prompt", text).apply {
        description.extras = PersistableBundle().apply {
            putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
        }
    }
    clipboard.setPrimaryClip(clip)
}

internal fun sharePromptText(context: Context, prompt: String) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, prompt)
    }
    val chooser = Intent.createChooser(sendIntent, "Share prompt").apply {
        if (context.findActivity() == null) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(chooser) }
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

internal fun LazyListScope.aiImportItems(
    uiState: AiExportUiState,
    hasClipboardContent: Boolean,
    onImportTextChanged: (String) -> Unit,
    onParseClick: () -> Unit,
    onToggleAction: (String) -> Unit,
    onUndoImport: () -> Unit = {},
    onDismissImportConfirmation: () -> Unit = {},
    onFollowUpPromptCopied: () -> Unit = {}
) {
    val confirmation = uiState.importConfirmation
    if (confirmation != null) {
        item(key = "import_confirmation", contentType = "import_confirmation") {
            ImportConfirmationLine(
                message = confirmation,
                onUndo = onUndoImport,
                onDismiss = onDismissImportConfirmation
            )
        }
    }

    item(key = "import_input", contentType = "import_input") {
        ImportInputCard(
            uiState = uiState,
            hasClipboardContent = hasClipboardContent,
            onImportTextChanged = onImportTextChanged,
            onParseClick = onParseClick,
            onFollowUpPromptCopied = onFollowUpPromptCopied
        )
    }

    val patch = uiState.parsedPatch
    if (patch != null) {
        item(key = "patch_summary", contentType = "patch_summary") {
            PatchSummaryCard(patch = patch)
        }
        itemsIndexed(
            items = patch.actions,
            key = { _, action -> action.id },
            contentType = { _, _ -> "patch_action" }
        ) { index, action ->
            val dark = LocalIsDarkTheme.current ?: isSystemInDarkTheme()
            val isSelected = action.id in uiState.selectedActionIds
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = groupedVerticalCardShape(index, patch.actions.size),
                color = CardContainer,
                border = if (dark) null else BorderStroke(1.dp, CardHairline)
            ) {
                AiActionItemCard(
                    action = action,
                    isSelected = isSelected,
                    onToggle = { onToggleAction(action.id) }
                )
            }
        }
    }
}

@Composable
private fun ImportInputCard(
    uiState: AiExportUiState,
    hasClipboardContent: Boolean,
    onImportTextChanged: (String) -> Unit,
    onParseClick: () -> Unit,
    onFollowUpPromptCopied: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val canAnalyze = uiState.importedRawText.contains("\"actions\"")
    val isBusy = uiState.isAnalyzing || uiState.isImporting
    var expandInputCard by rememberSaveable(uiState.parsedPatch) { mutableStateOf(false) }
    val showCollapsedStatus = uiState.parsedPatch != null && !expandInputCard
    var showFormat by rememberSaveable { mutableStateOf(false) }

    val parsedPatch = uiState.parsedPatch
    if (showCollapsedStatus && parsedPatch != null) {
        ParsedImportStatusLine(
            actionCount = parsedPatch.actions.size,
            onReplace = { expandInputCard = true }
        )
    } else {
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

                if (uiState.importedRawText.isNotBlank() && !canAnalyze) {
                    MissingActionsGuidanceCard(
                        onCopyFollowUp = {
                            haptic.perform(TouchRole.COMMIT)
                            copyPromptToClipboard(context, FollowUpJsonPrompt)
                            onFollowUpPromptCopied()
                        }
                    )
                } else if (!canAnalyze) {
                    Text(
                        text = if (hasClipboardContent) {
                            "Clipboard ready — tap Paste & analyze to extract program changes"
                        } else {
                            "Paste the AI's full reply — we automatically extract the program changes"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(
                        onClick = { showFormat = !showFormat },
                        modifier = Modifier.heightIn(min = SecondaryActionHeight),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Text(
                            text = if (showFormat) "Hide format" else "Show format",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    if (showFormat) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = ImportExample,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }
                }

                ImportActionButtons(
                    isInputEmpty = uiState.importedRawText.isBlank(),
                    canAnalyze = canAnalyze,
                    hasClipboardContent = hasClipboardContent,
                    isBusy = isBusy,
                    onPasteAndAnalyze = {
                        haptic.perform(TouchRole.COMMIT)
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clip = clipboard.primaryClip
                            ?.takeIf { it.itemCount > 0 }
                            ?.getItemAt(0)
                            ?.text
                            ?.toString()
                        if (!clip.isNullOrBlank()) {
                            onImportTextChanged(clip)
                            expandInputCard = false
                            onParseClick()
                        }
                    },
                    onAnalyze = {
                        haptic.perform(TouchRole.COMMIT)
                        expandInputCard = false
                        onParseClick()
                    }
                )
            }
        }
    }
}

@Composable
private fun MissingActionsGuidanceCard(onCopyFollowUp: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = ActionShape,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "No \"actions\" list found in this reply",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight(650),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Ask your AI assistant to include the JSON block with an \"actions\" array.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            IronLogTertiaryButton(
                onClick = onCopyFollowUp,
                height = SecondaryActionHeight,
                shape = PillShape,
                contentPadding = PaddingValues(horizontal = 12.dp)
            ) {
                Icon(
                    imageVector = Lucide.Copy,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Copy follow-up prompt",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun PatchSummaryCard(patch: com.example.mymenuapp.domain.ai.ValidatedAiPatch) {
    IndustrialSectionCard(title = "Recommended Adjustments") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = patch.summary,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight(650),
                color = MaterialTheme.colorScheme.onSurface
            )

            HorizontalDivider(color = ControlBorder)

            patch.unresolvableErrors.forEach { UnresolvedActionCard(it) }

            if (patch.actions.isEmpty()) {
                Text(
                    text = "No adjustments found.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ParsedImportStatusLine(
    actionCount: Int,
    onReplace: () -> Unit
) {
    val dark = LocalIsDarkTheme.current ?: isSystemInDarkTheme()
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = CardShape,
        color = CardContainer,
        border = if (dark) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 4.dp, end = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "AI coaching parsed · ${adjustmentCount(actionCount)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = onReplace,
                modifier = Modifier.heightIn(min = SecondaryActionHeight),
                contentPadding = PaddingValues(horizontal = 8.dp)
            ) {
                Text(
                    text = "Replace",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextBlue
                )
            }
        }
    }
}

@Composable
private fun ImportActionButtons(
    isInputEmpty: Boolean,
    canAnalyze: Boolean,
    hasClipboardContent: Boolean,
    isBusy: Boolean,
    onPasteAndAnalyze: () -> Unit,
    onAnalyze: () -> Unit
) {
    val stack = LocalDensity.current.fontScale >= 1.5f
    val buttonPadding = PaddingValues(horizontal = 12.dp)
    val pasteIsPrimary = isInputEmpty || !canAnalyze
    val pasteButton: @Composable (Modifier) -> Unit = { m ->
        val pasteContent: @Composable () -> Unit = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(Lucide.ClipboardPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Paste & analyze",
                    maxLines = 1,
                    softWrap = false,
                    style = MaterialTheme.typography.labelLarge,
                    autoSize = TextAutoSize.StepBased(
                        minFontSize = IronLogAutoSizeFloorMeta,
                        maxFontSize = MaterialTheme.typography.labelLarge.fontSize
                    )
                )
            }
        }
        if (pasteIsPrimary) {
            IronLogPrimaryButton(
                onClick = onPasteAndAnalyze,
                enabled = !isBusy,
                height = SecondaryActionHeight,
                shape = PillShape,
                contentPadding = buttonPadding,
                modifier = m,
                content = { pasteContent() }
            )
        } else {
            IronLogTertiaryButton(
                onClick = onPasteAndAnalyze,
                enabled = !isBusy,
                contentPadding = buttonPadding,
                modifier = m,
                content = { pasteContent() }
            )
        }
    }
    val analyzeButton: @Composable (Modifier) -> Unit = { m ->
        if (canAnalyze && !isInputEmpty) {
            IronLogPrimaryButton(
                text = "Analyze",
                onClick = onAnalyze,
                enabled = !isBusy,
                height = SecondaryActionHeight,
                shape = PillShape,
                contentPadding = buttonPadding,
                modifier = m
            )
        } else {
            IronLogSecondaryButton(
                text = "Analyze",
                onClick = onAnalyze,
                enabled = canAnalyze && !isBusy,
                contentPadding = buttonPadding,
                modifier = m
            )
        }
    }
    if (stack) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            pasteButton(Modifier.fillMaxWidth())
            analyzeButton(Modifier.fillMaxWidth())
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            pasteButton(Modifier.weight(1f))
            analyzeButton(Modifier.weight(1f))
        }
    }
}

private const val FollowUpJsonPrompt =
    "Return the program adjustments strictly as a JSON object with a top-level \"summary\" string and an \"actions\" array matching the IronLog schema."

/** Synlig status mens importen koerer; knap-labelen bliver staaende (se [aiImportItems]). */
internal const val ImportingStatusLabel = "Applying adjustments…"

private const val ImportExample =
    "{\"summary\":\"Deload bench\",\"actions\":[{\"type\":\"ADJUST_TARGET\",\"day\":\"Day 1\"," +
        "\"exercise\":\"Bench Press\",\"targetWeightKg\":90}]}"

internal fun applySummary(selected: Int, total: Int): String = when {
    selected == 0 -> "No adjustments selected"
    selected == total -> if (total == 1) "1 adjustment selected" else "All $total adjustments selected"
    else -> "$selected of ${adjustmentCount(total)} selected"
}

private fun adjustmentCount(count: Int): String =
    if (count == 1) "1 adjustment" else "$count adjustments"

/** One title shape for every action: "name (day)" when the day is known. */
internal fun actionTitle(action: ValidatedAiAction): String = when (action) {
    is ValidatedAiAction.AdjustTarget -> action.dayName
        ?.let { "${action.exerciseName} ($it)" } ?: action.exerciseName
    is ValidatedAiAction.AdjustSets -> "${action.exerciseName} (${action.dayName})"
    is ValidatedAiAction.SwapExercise -> "${action.currentExerciseName} (${action.dayName})"
}

@Composable
internal fun UnresolvedActionCard(message: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "Not applicable: $message",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(12.dp)
        )
    }
}

@Composable
private fun AiActionItemCard(
    action: ValidatedAiAction,
    isSelected: Boolean,
    onToggle: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    // No own frame: the card sits inside a section card, and the checkbox shows the selection.
    Surface(
        color = Color.Transparent,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(
                value = isSelected,
                role = Role.Checkbox,
                onValueChange = {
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
                        val dir = targetDirection(action)
                        ActionCardHeader(
                            icon = if (dir == DiffDirection.DOWN) Lucide.TrendingDown else Lucide.TrendingUp,
                            tint = if (dir == DiffDirection.DOWN) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                            title = actionTitle(action)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        val diffItems = targetDiffItems(
                            currentWeight = action.currentTargetWeight,
                            newWeight = action.newTargetWeight,
                            currentReps = action.currentTargetReps,
                            newReps = action.newTargetReps,
                            currentRpe = action.currentTargetRpe,
                            newRpe = action.newTargetRpe
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            diffItems.forEach { item -> DiffLine(item) }
                        }
                    }

                    is ValidatedAiAction.AdjustSets -> {
                        val isReduction = action.newSets < action.currentSets
                        ActionCardHeader(
                            icon = if (isReduction) Lucide.TrendingDown else Lucide.TrendingUp,
                            tint = if (isReduction) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                            title = actionTitle(action)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        if (action.currentSets != action.newSets) {
                            DiffLine(
                                TargetDiffItem(
                                    label = "Sets",
                                    before = setsLabel(action.currentSets),
                                    after = setsLabel(action.newSets),
                                    delta = signedCount(
                                        delta = action.newSets - action.currentSets,
                                        unit = "set"
                                    )
                                )
                            )
                        }
                    }

                    is ValidatedAiAction.SwapExercise -> {
                        ActionCardHeader(
                            icon = Lucide.ArrowLeftRight,
                            tint = MaterialTheme.colorScheme.primary,
                            title = actionTitle(action)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        DiffLine(
                            TargetDiffItem(
                                label = "Exercise",
                                before = action.currentExerciseName,
                                after = action.replacementExerciseName,
                                delta = null
                            )
                        )
                    }
                }

                action.reason?.let { reason ->
                    Spacer(modifier = Modifier.height(8.dp))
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

internal enum class DiffDirection { UP, DOWN }

internal fun targetDirection(action: ValidatedAiAction.AdjustTarget): DiffDirection = when {
    action.newTargetWeight != null && action.currentTargetWeight != null &&
        action.newTargetWeight != action.currentTargetWeight ->
        if (action.newTargetWeight < action.currentTargetWeight) DiffDirection.DOWN else DiffDirection.UP
    action.newTargetReps != null && action.currentTargetReps != null &&
        action.newTargetReps != action.currentTargetReps ->
        if (action.newTargetReps < action.currentTargetReps) DiffDirection.DOWN else DiffDirection.UP
    action.newTargetRpe != null && action.currentTargetRpe != null &&
        action.newTargetRpe != action.currentTargetRpe ->
        if (action.newTargetRpe < action.currentTargetRpe) DiffDirection.DOWN else DiffDirection.UP
    else -> DiffDirection.UP
}

@Composable
private fun ActionCardHeader(
    icon: ImageVector,
    tint: Color,
    title: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight(650),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

internal data class TargetDiffItem(
    val label: String,
    val before: String,
    val after: String,
    val delta: String?
)

@Composable
private fun DiffLine(item: TargetDiffItem) {
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
    val displayBefore = when {
        item.before.endsWith(" kg") && item.after.endsWith(" kg") -> item.before.removeSuffix(" kg")
        item.label == "Sets" -> item.before.removeSuffix(" sets").removeSuffix(" set")
        else -> item.before
    }
    val displayAfter = if (item.label == "Sets") {
        item.after.removeSuffix(" sets").removeSuffix(" set")
    } else {
        item.after
    }
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(color = mutedColor)) {
                append("${item.label} · $displayBefore → ")
            }
            withStyle(SpanStyle(color = TextBlue, fontWeight = FontWeight(650))) {
                append(displayAfter)
            }
            item.delta?.let { delta ->
                withStyle(SpanStyle(color = mutedColor)) {
                    append(" ($delta)")
                }
            }
        },
        style = MaterialTheme.typography.bodyMedium
    )
}

private fun setsLabel(count: Int): String = if (count == 1) "1 set" else "$count sets"

private fun signedCount(delta: Int, unit: String): String {
    val sign = if (delta < 0) "−" else "+"
    val plural = if (kotlin.math.abs(delta) == 1) unit else "${unit}s"
    return "$sign${kotlin.math.abs(delta)} $plural"
}

/** Kun felter der faktisk ændres; uændrede værdier er støj i en anbefalet diff (UI-16). */
internal fun targetDiffItems(
    currentWeight: Double?,
    newWeight: Double?,
    currentReps: Int?,
    newReps: Int?,
    currentRpe: Float?,
    newRpe: Float?
): List<TargetDiffItem> = buildList {
    if (newWeight != null && newWeight != currentWeight) {
        add(
            TargetDiffItem(
                label = "Weight",
                before = currentWeight?.let { "${formatWeight(it)} kg" } ?: "−",
                after = "${formatWeight(newWeight)} kg",
                delta = currentWeight?.let {
                    val delta = newWeight - it
                    val sign = if (delta < 0) "−" else "+"
                    "$sign${formatWeight(kotlin.math.abs(delta))} kg"
                }
            )
        )
    }
    if (newReps != null && newReps != currentReps) {
        add(
            TargetDiffItem(
                label = "Reps",
                before = currentReps?.toString() ?: "−",
                after = "$newReps",
                delta = currentReps?.let { signedCount(newReps - it, "rep") }
            )
        )
    }
    if (newRpe != null && newRpe != currentRpe) {
        add(
            TargetDiffItem(
                label = "RPE",
                before = currentRpe?.let(::formatRpeTarget) ?: "−",
                after = formatRpeTarget(newRpe),
                delta = currentRpe?.let {
                    val delta = newRpe - it
                    val sign = if (delta < 0) "−" else "+"
                    "$sign${formatRpe(kotlin.math.abs(delta))}"
                }
            )
        )
    }
}


/** Stays until undone or dismissed, also after the lifter leaves and returns. */
@Composable
private fun ImportConfirmationLine(message: String, onUndo: () -> Unit, onDismiss: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 8.dp, end = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            IronLogTertiaryButton(text = "Undo", onClick = onUndo)
            IronLogTertiaryButton(text = "Keep", onClick = onDismiss)
        }
    }
}
