package com.example.mymenuapp.ui.screens.analytics

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mymenuapp.domain.ai.ExportConfig
import com.example.mymenuapp.domain.ai.Granularity
import com.example.mymenuapp.domain.ai.MetricType
import com.example.mymenuapp.ui.components.CompactIndustrialTopBar
import com.example.mymenuapp.ui.components.IndustrialSectionCard
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import com.example.mymenuapp.ui.components.IronLogOverflowMenu
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IronLogSecondaryButton
import com.example.mymenuapp.ui.components.IronLogSegmentedControl
import com.example.mymenuapp.ui.components.IronLogSnackbarHost
import com.example.mymenuapp.ui.components.LocalBottomBarPadding
import com.example.mymenuapp.ui.theme.CardContainer
import com.example.mymenuapp.ui.theme.LocalIsDarkTheme
import com.example.mymenuapp.ui.theme.PillShape
import com.example.mymenuapp.ui.theme.PrimaryActionHeight
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.footerTopEdge
import com.example.mymenuapp.ui.theme.perform
import java.time.LocalDate


internal val METRIC_TYPES = MetricType.entries
private val StudioTabLabels = listOf("Export", "Import")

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

    // The picker sheet draws in its own window, so it hosts its own snackbar; single removal uses this one.
    val pickerSnackbarHostState = remember { SnackbarHostState() }
    val isExercisePickerVisible by rememberUpdatedState(uiState.isExercisePickerVisible)

    var showFullPrompt by rememberSaveable { mutableStateOf(false) }
    var showCustomRange by rememberSaveable { mutableStateOf(false) }
    var showCsvDisclosure by rememberSaveable { mutableStateOf(false) }
    var csvDisclosureSeen by rememberSaveable { mutableStateOf(false) }

    LifecycleResumeEffect(Unit) {
        viewModel.refreshToday()
        onPauseOrDispose { }
    }

    // Sequential collect: avoids stacked snackbars.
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
                    val host = if (isExercisePickerVisible) pickerSnackbarHostState else snackbarHostState
                    val result = host.showSnackbar(
                        message = event.message,
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Long
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.restoreExercise(event.exerciseId)
                    }
                }
                is ExportEvent.ShowUndoAll -> {
                    // Two hosts would share the event without replay; clearAll only has one caller.
                    val result = pickerSnackbarHostState.showSnackbar(
                        message = event.message,
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Long
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.restoreExercises(event.exerciseIds)
                    }
                }
                is ExportEvent.CopyAndOpenChatGpt -> {
                    haptic.perform(TouchRole.COMMIT)
                    copyPromptToClipboard(context, event.prompt)
                    // The app must open even if the snackbar is still on screen; showSnackbar suspends.
                    openExternalApp(context, "com.openai.chatgpt", "https://chat.openai.com/")
                    snackbarHostState.showSnackbar("Prompt copied — opening ChatGPT")
                }
                is ExportEvent.CopyAndOpenGemini -> {
                    haptic.perform(TouchRole.COMMIT)
                    copyPromptToClipboard(context, event.prompt)
                    openExternalApp(context, "com.google.android.apps.bard", "https://gemini.google.com/")
                    snackbarHostState.showSnackbar("Prompt copied — opening Gemini")
                }
            }
        }
    }

    AiExportScreenContent(
        uiState = uiState,
        initialTab = 0,
        onBack = onBack,
        onImportTextChanged = { viewModel.onImportTextChanged(it) },
        onParseClick = { viewModel.parseImportedText() },
        onToggleAction = { viewModel.toggleActionSelected(it) },
        onApplyActions = { viewModel.applySelectedActions() },
        onUndoImport = { viewModel.undoLastImport() },
        onDismissImportConfirmation = { viewModel.dismissImportConfirmation() },
        onCustomRangeClick = { showCustomRange = true },
        onDateRangeSelected = { start, end -> viewModel.setCustomDateRange(start, end) },
        onExerciseToggled = { id, enabled -> viewModel.onExerciseToggled(id, enabled) },
        onOpenExercisePicker = { viewModel.toggleExercisePicker(true) },
        onGranularityChange = { viewModel.setGranularity(it) },
        onMetricToggle = { viewModel.toggleMetric(it) },
        onShowFullPrompt = { showFullPrompt = true },
        onExportCsv = {
            if (uiState.hasAcceptedPrivacy && !csvDisclosureSeen) {
                showCsvDisclosure = true
            } else {
                viewModel.onShareCsvClicked()
            }
        },
        onChatGpt = { viewModel.onOpenInChatGptClicked() },
        onGemini = { viewModel.onOpenInGeminiClicked() },
        onCopyPrompt = { viewModel.onCopyPromptClicked() },
        snackbarHostState = snackbarHostState
    )

    if (showFullPrompt) {
        FullPromptSheet(
            prompt = uiState.generatedPrompt,
            onDismiss = { showFullPrompt = false },
            onCopy = {
                haptic.perform(TouchRole.COMMIT)
                viewModel.onCopyPromptClicked()
                // The copy is the action; the sheet must not stay on top of the screen.
                showFullPrompt = false
            }
        )
    }
    if (showCustomRange) {
        val today = uiState.today
        val presets = periodPresets(today)
        CustomDateRangeSheet(
            initialRange = uiState.config.dateRange,
            isPresetRange = presets.any { it.second == uiState.config.dateRange },
            today = today,
            onConfirm = { start, end ->
                showCustomRange = false
                viewModel.setCustomDateRange(start, end)
            },
            onDismiss = { showCustomRange = false }
        )
    }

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

    if (uiState.showPrivacyDialog) {
        val isCsv = uiState.pendingAction == AiExportPendingAction.CSV
        IronLogConfirmDialog(
            title = if (isCsv) "Export CSV" else "Export prompt",
            body = if (isCsv) csvDisclosure() else promptDisclosure(uiState.config),
            confirmLabel = if (isCsv) "Export CSV" else "Copy prompt",
            icon = Icons.Default.Shield,
            onConfirm = { viewModel.acceptPrivacy() },
            onDismiss = { viewModel.dismissPrivacyDialog() },
            destructive = false
        )
    }
    // The CSV leaves the app as a file, so its contents are named the first time it is chosen.
    if (showCsvDisclosure) {
        IronLogConfirmDialog(
            title = "Export CSV",
            body = csvDisclosure(),
            confirmLabel = "Export CSV",
            icon = Icons.Default.Shield,
            onConfirm = {
                csvDisclosureSeen = true
                showCsvDisclosure = false
                viewModel.onShareCsvClicked()
            },
            onDismiss = { showCsvDisclosure = false },
            destructive = false
        )
    }
}

/** The consent names the sections the prompt actually carries, grouped into up to 3 lines. */
internal fun promptDisclosure(config: ExportConfig): String {
    val workouts = buildList {
        add(granularityDisclosure(config.granularity))
        if (MetricType.Volume in config.includedMetrics) add(metricDisclosure(MetricType.Volume))
    }
    val trendsAndNotes = listOf(MetricType.Strength_Trend, MetricType.Notes)
        .filter { it in config.includedMetrics }
        .map(::metricDisclosure)
    val programAndRecovery = listOf(MetricType.Program_CTX, MetricType.Recovery)
        .filter { it in config.includedMetrics }
        .map(::metricDisclosure)

    val groups = buildList {
        add("• Workouts: ${workouts.joinToString(", ")}")
        if (trendsAndNotes.isNotEmpty()) {
            add("• Trends & notes: ${trendsAndNotes.joinToString(", ")}")
        }
        if (programAndRecovery.isNotEmpty()) {
            add("• Program & recovery: ${programAndRecovery.joinToString(", ")}")
        }
    }
    return "Copies to the clipboard:\n${groups.joinToString("\n")}"
}

/** The CSV ignores the metric toggles: every logged set and its session context is written. */
internal fun csvDisclosure(): String = "Every logged set with session context, as CSV"

private fun granularityDisclosure(granularity: Granularity): String = when (granularity) {
    Granularity.Insight -> "weekly summary"
    Granularity.Summary -> "working sets per session"
    Granularity.Raw -> "every logged set"
}

private fun metricDisclosure(metric: MetricType): String = when (metric) {
    MetricType.Volume -> "hard-set volume vs targets"
    MetricType.Strength_Trend -> "e1RM trends"
    MetricType.Recovery -> "sleep, stress and bodyweight"
    MetricType.Program_CTX -> "program, block and next session"
    MetricType.Notes -> "exercise notes"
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
    onUndoImport: () -> Unit = {},
    onDismissImportConfirmation: () -> Unit = {},
    onCustomRangeClick: () -> Unit = {},
    onDateRangeSelected: (LocalDate, LocalDate) -> Unit = { _, _ -> },
    onExerciseToggled: (Long, Boolean) -> Unit = { _, _ -> },
    onOpenExercisePicker: () -> Unit = {},
    onGranularityChange: (Granularity) -> Unit = {},
    onMetricToggle: (MetricType) -> Unit = {},
    onShowFullPrompt: () -> Unit = {},
    onExportCsv: () -> Unit = {},
    onChatGpt: () -> Unit = {},
    onGemini: () -> Unit = {},
    onCopyPrompt: () -> Unit = {},
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    val haptic = LocalHapticFeedback.current
    var selectedStudioTab by rememberSaveable { mutableStateOf(initialTab) }
    val importPatchActions = uiState.parsedPatch?.actions.orEmpty()
    val hasImportBottomBar = selectedStudioTab == 1 && importPatchActions.isNotEmpty()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            IronLogSnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(
                    bottom = if (selectedStudioTab == 0 || hasImportBottomBar) 16.dp else 16.dp + LocalBottomBarPadding.current
                )
            )
        },
        topBar = {
            Column {
                CompactIndustrialTopBar(
                    title = "AI Coach Studio",
                    titleStyle = MaterialTheme.typography.headlineMedium,
                    onBack = onBack
                )
                StudioTabSelector(
                    selectedTab = selectedStudioTab,
                    onSelect = { selectedStudioTab = it }
                )
                AnimatedVisibility(
                    visible = uiState.isLoading,
                    enter = fadeIn(animationSpec = tween(150)),
                    exit = fadeOut(animationSpec = tween(150))
                ) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
        },
        bottomBar = {
            if (selectedStudioTab == 0) {
                PromptExportBar(
                    enabled = !uiState.isLoading && !uiState.isGenerating &&
                        uiState.generatedPrompt.isNotBlank(),
                    onCopyPrompt = {
                        haptic.perform(TouchRole.COMMIT)
                        onCopyPrompt()
                    },
                    onExportCsv = {
                        haptic.perform(TouchRole.COMMIT)
                        onExportCsv()
                    },
                    onGemini = {
                        haptic.perform(TouchRole.COMMIT)
                        onGemini()
                    },
                    onChatGpt = {
                        haptic.perform(TouchRole.COMMIT)
                        onChatGpt()
                    }
                )
            } else if (hasImportBottomBar) {
                val selectedCount = importPatchActions.count { it.id in uiState.selectedActionIds }
                ImportApplyBar(
                    statusText = if (uiState.isImporting) {
                        ImportingStatusLabel
                    } else {
                        applySummary(selectedCount, importPatchActions.size)
                    },
                    selectedCount = selectedCount,
                    isImporting = uiState.isImporting,
                    enabled = !uiState.isImporting && !uiState.isAnalyzing && selectedCount > 0,
                    onApplyActions = {
                        haptic.perform(TouchRole.COMMIT)
                        onApplyActions()
                    }
                )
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
                    bottom = if (hasImportBottomBar) 16.dp else 32.dp + LocalBottomBarPadding.current
                ),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                item {
                    AiImportSection(
                        uiState = uiState,
                        onImportTextChanged = onImportTextChanged,
                        onParseClick = onParseClick,
                        onToggleAction = onToggleAction,
                        onUndoImport = onUndoImport,
                        onDismissImportConfirmation = onDismissImportConfirmation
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
                    bottom = 16.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    PromptStatusRow(
                        statusLabel = promptStatusLabel(
                            tokenCount = uiState.tokenCount,
                            prompt = uiState.generatedPrompt,
                            isBusy = uiState.isLoading || uiState.isGenerating
                        ),
                        enabled = !uiState.isLoading && !uiState.isGenerating &&
                            uiState.generatedPrompt.isNotBlank(),
                        onShowFullPrompt = onShowFullPrompt
                    )
                }

                item {
                    ExportSection(title = "Period") {
                        PeriodPresetsRow(
                            currentRange = uiState.config.dateRange,
                            today = uiState.today,
                            sessionCount = uiState.workouts.size,
                            onCustomClick = onCustomRangeClick
                        ) { start, end ->
                            onDateRangeSelected(start, end)
                        }
                    }
                }

                item {
                    val trendEnabled = MetricType.Strength_Trend in uiState.config.includedMetrics
                    ExportSection(title = "Trend exercises") {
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
                    ExportSection(title = "Data granularity") {
                        DataGranularityContent(
                            config = uiState.config,
                            onGranularityChange = onGranularityChange
                        )
                    }
                }
                item {
                    ExportSection(title = "Include metrics") {
                        IncludeMetricsContent(
                            config = uiState.config,
                            onMetricToggle = onMetricToggle
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioTabSelector(
    selectedTab: Int,
    onSelect: (Int) -> Unit
) {
    IronLogSegmentedControl(
        items = StudioTabLabels.indices.toList(),
        selected = selectedTab,
        onSelect = onSelect,
        label = { StudioTabLabels[it] },
        equalWidth = true,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ScreenPadding)
            .padding(bottom = 12.dp)
    )
}

@Composable
private fun ExportSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    val dark = LocalIsDarkTheme.current ?: isSystemInDarkTheme()
    IndustrialSectionCard(
        containerColor = CardContainer,
        border = if (dark) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() }
                )
            }
            content()
        }
    }
}

/** The prompt's length and full-text entry sit with the settings; the footer keeps the two actions. */
@Composable
private fun PromptStatusRow(
    statusLabel: String,
    enabled: Boolean,
    onShowFullPrompt: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = statusLabel,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        TextButton(
            onClick = onShowFullPrompt,
            enabled = enabled,
            modifier = Modifier.heightIn(min = SecondaryActionHeight),
            contentPadding = PaddingValues(horizontal = 8.dp)
        ) {
            Text("View full prompt", style = MaterialTheme.typography.labelMedium)
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun AiStudioBottomBarSurface(content: @Composable () -> Unit) {
    val appBarPadding = LocalBottomBarPadding.current
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 8.dp,
        modifier = Modifier
            .padding(bottom = appBarPadding)
            .fillMaxWidth()
            .footerTopEdge()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (appBarPadding > 0.dp) Modifier else Modifier.navigationBarsPadding())
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            content()
        }
    }
}

/** Two actions, one row: a 188 dp footer pushed the export list down to a sliver. */
@Composable
private fun PromptExportBar(
    enabled: Boolean,
    onCopyPrompt: () -> Unit,
    onExportCsv: () -> Unit,
    onGemini: () -> Unit,
    onChatGpt: () -> Unit
) {
    var openInMenuExpanded by remember { mutableStateOf(false) }
    val copyLabel = if (LocalDensity.current.fontScale >= 1.5f) "Copy" else "Copy prompt"
    val barPadding = PaddingValues(horizontal = 12.dp)
    AiStudioBottomBarSurface {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IronLogPrimaryButton(
                text = copyLabel,
                onClick = onCopyPrompt,
                enabled = enabled,
                height = PrimaryActionHeight,
                shape = PillShape,
                contentPadding = barPadding,
                modifier = Modifier.weight(1f)
            )
            Box(modifier = Modifier.weight(1f)) {
                IronLogSecondaryButton(
                    text = "Open in…",
                    onClick = { openInMenuExpanded = true },
                    enabled = enabled,
                    // Same height as the primary: a 48 dp pill beside a 56 dp one reads as a mistake.
                    height = PrimaryActionHeight,
                    contentPadding = barPadding,
                    modifier = Modifier.fillMaxWidth()
                )
                IronLogOverflowMenu(
                    expanded = openInMenuExpanded,
                    onDismissRequest = { openInMenuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("ChatGPT") },
                        onClick = {
                            openInMenuExpanded = false
                            onChatGpt()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Gemini") },
                        onClick = {
                            openInMenuExpanded = false
                            onGemini()
                        }
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("Export CSV") },
                        onClick = {
                            openInMenuExpanded = false
                            onExportCsv()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ImportApplyBar(
    statusText: String,
    selectedCount: Int,
    isImporting: Boolean,
    enabled: Boolean,
    onApplyActions: () -> Unit
) {
    AiStudioBottomBarSurface {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = statusText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            IronLogPrimaryButton(
                // The label stays put while importing: a swap to "Applying..." takes
                // the action off screen exactly when the thumb is already on it.
                text = "Apply Selected ($selectedCount)",
                onClick = onApplyActions,
                enabled = enabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics {
                        if (isImporting) stateDescription = "Applying"
                    }
            )
        }
    }
}

private const val PromptLongThreshold = 1_500

// Tærskel for "long": 1.500 tokens ≈ 6.000 tegn (AiReportEngine deler promptlængden med 4).
// Mærket viser kun længden: ejerbeslutning #62 fjerner både tallet og ordet "tokens" fra fladen.
internal fun tokenLabel(tokenCount: Int): String =
    if (tokenCount >= PromptLongThreshold) "Prompt · long" else "Prompt · short"

/** A generation in flight keeps the previous label; an empty period says why Copy is disabled. */
internal fun promptStatusLabel(tokenCount: Int, prompt: String, isBusy: Boolean): String =
    if (!isBusy && prompt.isBlank()) "No sessions in this period" else tokenLabel(tokenCount)
