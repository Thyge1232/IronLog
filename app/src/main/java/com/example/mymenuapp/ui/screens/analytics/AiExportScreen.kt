package com.example.mymenuapp.ui.screens.analytics
import com.example.mymenuapp.ui.components.LocalBottomBarPadding
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import com.example.mymenuapp.domain.ai.ValidatedAiAction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mymenuapp.ui.components.IronLogTertiaryButton
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IronLogTextField
import com.example.mymenuapp.ui.components.CompactIndustrialTopBar
import com.example.mymenuapp.ui.components.FlowChipGroup
import com.example.mymenuapp.ui.components.IndustrialSectionCard
import com.example.mymenuapp.ui.components.IronLogFilterChip
import com.example.mymenuapp.ui.components.IronLogRemovableChip
import com.example.mymenuapp.ui.components.ironLogAssistChipOutlineColors
import com.example.mymenuapp.ui.theme.DataFontFamily
import com.example.mymenuapp.ui.theme.ChipMinHeight
import com.example.mymenuapp.ui.theme.ControlBorder
import com.example.mymenuapp.ui.theme.TextBlue
import com.example.mymenuapp.ui.theme.PrimaryActionHeight
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import kotlinx.collections.immutable.toImmutableList
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale


private val GRANULARITIES = Granularity.entries
internal val METRIC_TYPES = MetricType.entries

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiExportScreen(
    onBack: () -> Unit,
    viewModel: AiExportViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }

    // A18: ModalBottomSheet tegner i sit eget vindue, så Scaffold'ens host er dækket.
    // Arket har derfor sin egen host; enkelt-fjern bruger Scaffold'ens.
    val pickerSnackbarHostState = remember { SnackbarHostState() }

    var showFullPrompt by rememberSaveable { mutableStateOf(false) }
    var showCustomRange by rememberSaveable { mutableStateOf(false) }
    // UI2-#16: løftet hertil fra AdvancedOptionsContent, som ikke findes længere.
    var showMetricHelp by rememberSaveable { mutableStateOf(false) }

    // A#2: sekventiel collect = ingen stacked snackbars; errorMessage blev aldrig collectet før.
    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let {
            snackbarHostState.showSnackbar(message = it, duration = SnackbarDuration.Long)
            viewModel.clearError()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is ExportEvent.ShowInfo -> snackbarHostState.showSnackbar(event.message)
                is ExportEvent.ShowUndo -> {
                    val result = snackbarHostState.showSnackbar(
                        message = event.message,
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Long
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.restoreExercise(event.exerciseId)
                    }
                }
                is ExportEvent.ShowUndoAll -> {
                    // Uden forgrening på om arket er åbent: `clearAllExercises()` har
                    // præcis ét kaldssted, og det ligger i arket. To hosts der begge
                    // kunne vise den, ville dele ét event uden replay mellem sig.
                    val result = pickerSnackbarHostState.showSnackbar(
                        message = event.message,
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Long
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.restoreExercises(event.exerciseIds)
                    }
                }
                is ExportEvent.SharePrompt -> {
                    haptic.perform(TouchRole.COMMIT)
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, event.prompt)
                    }
                    runCatching { context.startActivity(Intent.createChooser(send, "Share prompt")) }
                }
                is ExportEvent.CopyAndOpenChatGpt -> {
                    haptic.perform(TouchRole.COMMIT)
                    copyPromptToClipboard(context, event.prompt)
                    snackbarHostState.showSnackbar("Prompt copied — opening ChatGPT")
                    openExternalApp(context, "com.openai.chatgpt", "https://chat.openai.com/")
                }
                is ExportEvent.CopyAndOpenGemini -> {
                    haptic.perform(TouchRole.COMMIT)
                    copyPromptToClipboard(context, event.prompt)
                    snackbarHostState.showSnackbar("Prompt copied — opening Gemini")
                    openExternalApp(context, "com.google.android.apps.bard", "https://gemini.google.com/")
                }
            }
        }
    }

    val scope = rememberCoroutineScope()

    AiExportScreenContent(
        uiState = uiState,
        initialTab = 0,
        onBack = onBack,
        onImportTextChanged = { viewModel.onImportTextChanged(it) },
        onParseClick = { viewModel.parseImportedText() },
        onToggleAction = { viewModel.toggleActionSelected(it) },
        onApplyActions = { viewModel.applySelectedActions() },
        onCustomRangeClick = { showCustomRange = true },
        onDateRangeSelected = { start, end -> viewModel.setCustomDateRange(start, end) },
        onExerciseToggled = { id, enabled -> viewModel.onExerciseToggled(id, enabled) },
        onOpenExercisePicker = { viewModel.toggleExercisePicker(true) },
        onLocaleChange = { viewModel.setLocale(it) },
        onGranularityChange = { viewModel.setGranularity(it) },
        onMetricToggle = { viewModel.toggleMetric(it) },
        onShowMetricHelp = { showMetricHelp = true },
        onShowFullPrompt = { showFullPrompt = true },
        onExportCsv = { viewModel.onShareCsvClicked() },
        onChatGpt = { viewModel.onOpenInChatGptClicked() },
        onGemini = { viewModel.onOpenInGeminiClicked() },
        onRecordDestination = { viewModel.recordExportDestination(it) },
        snackbarHostState = snackbarHostState
    )

    if (showFullPrompt) {
        FullPromptSheet(
            prompt = uiState.generatedPrompt,
            onDismiss = { showFullPrompt = false },
            onCopy = {
                haptic.perform(TouchRole.COMMIT)
                copyPromptToClipboard(context, uiState.generatedPrompt)
                scope.launch { snackbarHostState.showSnackbar("Prompt copied to clipboard") }
            }
        )
    }
    // FIX: Custom date sheet blev aldrig renderet.
    if (showCustomRange) {
        val today = LocalDate.now()
        val presets = periodPresets(today)
        CustomDateRangeSheet(
            initialRange = uiState.config.dateRange,
            isPresetRange = presets.any { it.second == uiState.config.dateRange },
            onConfirm = { start, end ->
                showCustomRange = false
                viewModel.setCustomDateRange(start, end)
            },
            onDismiss = { showCustomRange = false }
        )
    }

    if (showMetricHelp) {
        MetricHelpSheet(onDismiss = { showMetricHelp = false })
    }

    // FIX: Exercise picker blev aldrig renderet.
    if (uiState.isExercisePickerVisible) {
        AiExportExercisePickerSheet(
            uiState = uiState,
            onSearch = { viewModel.setSearchQuery(it) },
            onToggle = { id, selected -> viewModel.onExerciseToggled(id, selected) },
            onSelectActive = { viewModel.selectActiveExercises() },
            onClearAll = { viewModel.clearAllExercises() },
            onDismiss = { viewModel.toggleExercisePicker(false) },
            snackbarHostState = pickerSnackbarHostState
        )
    }

    // FIX: Privacy-gate uden UI gav døde knapper på first run.
    if (uiState.showPrivacyDialog) {
        IronLogConfirmDialog(
            title = "Export Prompt",
            body = "Copies training data to clipboard.",
            confirmLabel = "Continue",
            onConfirm = { viewModel.acceptPrivacy() },
            onDismiss = { viewModel.dismissPrivacyDialog() },
            destructive = false
        )
    }
}


@Composable
fun AiExportScreenContent(
    uiState: AiExportUiState,
    initialTab: Int = 0,
    onBack: () -> Unit = {},
    onImportTextChanged: (String) -> Unit = {},
    onParseClick: () -> Unit = {},
    onToggleAction: (String) -> Unit = {},
    onApplyActions: () -> Unit = {},
    onCustomRangeClick: () -> Unit = {},
    onDateRangeSelected: (LocalDate, LocalDate) -> Unit = { _, _ -> },
    onExerciseToggled: (Long, Boolean) -> Unit = { _, _ -> },
    onOpenExercisePicker: () -> Unit = {},
    onLocaleChange: (PromptLocale) -> Unit = {},
    onGranularityChange: (Granularity) -> Unit = {},
    onMetricToggle: (MetricType) -> Unit = {},
    onShowMetricHelp: () -> Unit = {},
    onShowFullPrompt: () -> Unit = {},
    onExportCsv: () -> Unit = {},
    onChatGpt: () -> Unit = {},
    onGemini: () -> Unit = {},
    onRecordDestination: (String) -> Unit = {},
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    val haptic = LocalHapticFeedback.current
    var selectedStudioTab by rememberSaveable { mutableStateOf(initialTab) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            SnackbarHost(
                snackbarHostState,
                modifier = Modifier.padding(bottom = 80.dp + LocalBottomBarPadding.current)
            )
        },
        topBar = {
            Column {
                CompactIndustrialTopBar(
                    title = "AI Coach Studio",
                    onBack = onBack
                )
                TabRow(
                    selectedTabIndex = selectedStudioTab,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.primary,
                    divider = {}
                ) {
                    Tab(
                        selected = selectedStudioTab == 0,
                        onClick = {
                            haptic.perform(TouchRole.TICK)
                            selectedStudioTab = 0
                        },
                        text = {
                            Text(
                                "Prompt Export",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selectedStudioTab == 0) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    )
                    Tab(
                        selected = selectedStudioTab == 1,
                        onClick = {
                            haptic.perform(TouchRole.TICK)
                            selectedStudioTab = 1
                        },
                        text = {
                            Text(
                                "Import AI Coaching",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selectedStudioTab == 1) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    )
                }
                AnimatedVisibility(
                    visible = uiState.isLoading,
                    enter = fadeIn(animationSpec = tween(150)),
                    exit = fadeOut(animationSpec = tween(150))
                ) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
        }
    ) { innerPadding ->
        if (selectedStudioTab == 1) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(
                    start = ScreenPadding,
                    top = ScreenPadding,
                    end = ScreenPadding,
                    bottom = 32.dp + LocalBottomBarPadding.current
                ),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                item {
                    AiImportSection(
                        uiState = uiState,
                        onImportTextChanged = onImportTextChanged,
                        onParseClick = onParseClick,
                        onToggleAction = onToggleAction,
                        onApplyActions = onApplyActions
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(
                    start = ScreenPadding,
                    top = ScreenPadding,
                    end = ScreenPadding,
                    bottom = 32.dp + LocalBottomBarPadding.current
                ),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                item {
                    IndustrialSectionCard(title = "Period") {
                        PeriodPresetsRow(
                            currentRange = uiState.config.dateRange,
                            isRotationBased = uiState.weeklyVolumeSummary.values.any { it.label != null },
                            onCustomClick = onCustomRangeClick
                        ) { start, end ->
                            onDateRangeSelected(start, end)
                        }
                    }
                }

                item {
                    val trendEnabled = MetricType.Strength_Trend in uiState.config.includedMetrics
                    IndustrialSectionCard(title = "Trend Exercises") {
                        TrendExerciseSection(
                            selectedIds = uiState.config.strengthTrendExerciseIds,
                            availableExercises = uiState.availableExercises,
                            orphanNames = uiState.orphanExerciseNames,
                            enabled = trendEnabled,
                            onRemove = { id -> onExerciseToggled(id, false) },
                            onAdd = onOpenExercisePicker
                        )
                    }
                }

                item {
                    IndustrialSectionCard(title = "Response Language") {
                        ResponseLanguageContent(
                            config = uiState.config,
                            onLocaleChange = onLocaleChange
                        )
                    }
                }
                item {
                    IndustrialSectionCard(title = "Data Granularity") {
                        DataGranularityContent(
                            config = uiState.config,
                            onGranularityChange = onGranularityChange
                        )
                    }
                }
                item {
                    IndustrialSectionCard(
                        title = "Include Metrics",
                        trailing = {
                            IconButton(
                                onClick = {
                                    haptic.perform(TouchRole.TICK)
                                    onShowMetricHelp()
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = "Show metric descriptions",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    ) {
                        IncludeMetricsContent(
                            config = uiState.config,
                            onMetricToggle = onMetricToggle
                        )
                    }
                }

                item {
                    IndustrialSectionCard(
                        title = "Prompt Preview & Export",
                        trailing = {
                            IconButton(
                                onClick = {
                                    haptic.perform(TouchRole.TICK)
                                    onShowFullPrompt()
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.OpenInFull,
                                    contentDescription = "View full prompt",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    ) {
                        PromptPreviewWithExportSection(
                            previewText = uiState.generatedPrompt,
                            isLoading = uiState.isLoading,
                            lastUsedDestination = uiState.lastExportDestination,
                            onShowFull = onShowFullPrompt,
                            onExportCsv = onExportCsv,
                            onChatGpt = onChatGpt,
                            onGemini = onGemini,
                            onRecordDestination = onRecordDestination
                        )
                    }
                }
            }
        }
    }
}



@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun TrendExerciseSection(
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
                // A11: "click" på en telefon.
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
// UI2-#16: sektionsnavnet bæres af korttitlen; ingen ekstra horizontal-padding.

@Composable
private fun ResponseLanguageContent(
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

// A9: chippen viste enum-navnet råt ("En"/"Da"). Alle andre chips er ord, og dette
// var det eneste sted der krævede at afkode en forkortelse.
private fun localeLabel(locale: PromptLocale): String = when (locale) {
    PromptLocale.En -> "English"
    PromptLocale.Da -> "Dansk"
}

@Composable
private fun DataGranularityContent(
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
private fun IncludeMetricsContent(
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
private fun PromptPreviewWithExportSection(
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
                // P-småfund: was bodySmall.copy(13sp/18sp) — a private tier between
                // bodySmall and bodyMedium that nothing else uses (K13).
                style = MaterialTheme.typography.bodySmall,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
            )
        }

        HorizontalDivider(thickness = 1.dp, color = outlineVariantColor)

        // 3. M3-farveintegrerede eksportknapper
        val primaryKey = lastUsedDestination ?: "gemini"
        // A8: linjen gentog knappen under sig, i mono. Slettet (regel 26); samme
        // mono-drift blev rettet i PeriodPresetsRow ved UI2-#16.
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

private fun periodPresets(today: LocalDate): List<Pair<String, Pair<LocalDate, LocalDate>>> =
    listOf(
        "7 days" to (today.minusDays(7) to today),
        "4 weeks" to (today.minusWeeks(4) to today),
        "12 weeks" to (today.minusWeeks(12) to today),
        "YTD" to (today.withDayOfYear(1) to today),
    )


@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PeriodPresetsRow(
    currentRange: Pair<LocalDate, LocalDate>?,
    isRotationBased: Boolean,
    onCustomClick: () -> Unit,
    onSelect: (LocalDate, LocalDate) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val today = remember { LocalDate.now() }
    val presets = remember(today) { periodPresets(today) }
    val isCustom = currentRange != null && presets.none { it.second == currentRange }
    // UI2-#16: ordet udledes af state: WeeklyVolumeData.label er kun sat når rotations-opdeling blev brugt,
    // ellers falder exporten tilbage til kalenderuger.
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
            // UI2-#16: proportional (ikke mono) som granularity-forklaringen; ingen tabeldata.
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

private fun openExternalApp(context: Context, packageName: String, fallbackUrl: String) {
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
private fun AiImportSection(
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
                        // GOLD-03: "Paste" frem for "Paste from clipboard"; Clip klippede labelen når ANALYZE tog weight(0.6f).
                        // Ikonet bærer resten.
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

