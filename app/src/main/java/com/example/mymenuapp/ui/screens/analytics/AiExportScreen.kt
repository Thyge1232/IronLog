package com.example.mymenuapp.ui.screens.analytics

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.example.mymenuapp.ui.components.IronLogTertiaryButton
import com.example.mymenuapp.ui.components.LocalBottomBarPadding
import com.example.mymenuapp.ui.theme.IronLogCompactShape
import com.example.mymenuapp.ui.theme.LocalIsDarkTheme
import com.example.mymenuapp.ui.theme.PillShape
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.footerTopEdge
import com.example.mymenuapp.ui.theme.perform
import java.time.LocalDate


internal val METRIC_TYPES = MetricType.entries

// design-rules:allow GRID-4dp — 6dp lodret er tavlens tab-pille (R6:UI-008b).
private val StudioTabPillVerticalPadding = 6.dp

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
                csvDisclosureSeen = true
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
            confirmLabel = "Continue",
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
            confirmLabel = "Continue",
            onConfirm = {
                showCsvDisclosure = false
                viewModel.onShareCsvClicked()
            },
            onDismiss = { showCsvDisclosure = false },
            destructive = false
        )
    }
}

/** The consent names the sections the prompt actually carries, built from the same toggles. */
internal fun promptDisclosure(config: ExportConfig): String {
    val parts = buildList {
        add(granularityDisclosure(config.granularity))
        MetricType.entries
            .filter { it in config.includedMetrics }
            .forEach { add(metricDisclosure(it)) }
    }
    return "Copies to the clipboard: ${parts.joinToString(", ")}. " +
        "Nothing leaves the app before you paste it."
}

/** The CSV ignores the metric toggles: every logged set and its session context is written. */
internal fun csvDisclosure(): String =
    "Exports every logged set to a CSV file: weight, reps, RPE, estimated 1RM and volume, " +
        "plus sleep, stress, session RPE, duration and the program block."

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

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            SnackbarHost(
                snackbarHostState,
                modifier = Modifier.padding(
                    bottom = if (selectedStudioTab == 0) 16.dp else 16.dp + LocalBottomBarPadding.current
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
                    onSelect = {
                        haptic.perform(TouchRole.TICK)
                        selectedStudioTab = it
                    }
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
                    statusLabel = promptStatusLabel(
                        tokenCount = uiState.tokenCount,
                        prompt = uiState.generatedPrompt,
                        isBusy = uiState.isLoading || uiState.isGenerating
                    ),
                    enabled = !uiState.isLoading && !uiState.isGenerating &&
                        uiState.generatedPrompt.isNotBlank(),
                    onShowFullPrompt = onShowFullPrompt,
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
                        onApplyActions = onApplyActions,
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ScreenPadding)
            .padding(bottom = 12.dp)
            .selectableGroup()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        listOf("Prompt Export", "Import AI Coaching").forEachIndexed { index, label ->
            val selected = selectedTab == index
            val shape = segmentShape(index, 2)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .heightIn(min = SecondaryActionHeight)
                    .then(
                        if (selected) {
                            Modifier.background(MaterialTheme.colorScheme.secondaryContainer, shape)
                        } else {
                            Modifier.border(1.dp, MaterialTheme.colorScheme.outline, shape)
                        }
                    )
                    .clip(shape)
                    .selectable(
                        selected = selected,
                        role = Role.Tab,
                        onClick = { onSelect(index) }
                    )
                    .padding(vertical = StudioTabPillVerticalPadding, horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 2,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun ExportSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    val dark = LocalIsDarkTheme.current ?: isSystemInDarkTheme()
    IndustrialSectionCard(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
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

@Composable
private fun PromptExportBar(
    statusLabel: String,
    enabled: Boolean,
    onShowFullPrompt: () -> Unit,
    onCopyPrompt: () -> Unit,
    onExportCsv: () -> Unit,
    onGemini: () -> Unit,
    onChatGpt: () -> Unit
) {
    val appBarPadding = LocalBottomBarPadding.current
    var openInMenuExpanded by remember { mutableStateOf(false) }
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 8.dp,
        modifier = Modifier
            .padding(bottom = appBarPadding)
            .fillMaxWidth()
            .footerTopEdge()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (appBarPadding > 0.dp) Modifier else Modifier.navigationBarsPadding())
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = onShowFullPrompt,
                    enabled = enabled,
                    modifier = Modifier.heightIn(min = SecondaryActionHeight),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                ) {
                    Text("View full prompt", style = MaterialTheme.typography.labelMedium)
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            IronLogPrimaryButton(
                text = "Copy prompt",
                onClick = onCopyPrompt,
                enabled = enabled,
                shape = PillShape,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                ExportSegment(
                    label = "CSV",
                    shape = segmentShape(0, 2),
                    enabled = enabled,
                    onClick = onExportCsv,
                    modifier = Modifier.weight(1f)
                )
                Box(modifier = Modifier.weight(1f)) {
                    ExportSegment(
                        label = "Open in…",
                        shape = segmentShape(1, 2),
                        enabled = enabled,
                        onClick = { openInMenuExpanded = true },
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
                    }
                }
            }
        }
    }
}

@Composable
private fun ExportSegment(
    label: String,
    shape: RoundedCornerShape,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    IronLogTertiaryButton(
        text = label,
        onClick = onClick,
        enabled = enabled,
        height = SecondaryActionHeight,
        shape = shape,
        border = BorderStroke(0.dp, Color.Transparent),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        ),
        contentPadding = PaddingValues(horizontal = 8.dp),
        modifier = modifier
    )
}

private fun segmentShape(index: Int, count: Int): RoundedCornerShape = RoundedCornerShape(
    topStart = if (index == 0) PillShape.topStart else IronLogCompactShape.topStart,
    topEnd = if (index == count - 1) PillShape.topEnd else IronLogCompactShape.topEnd,
    bottomEnd = if (index == count - 1) PillShape.bottomEnd else IronLogCompactShape.bottomEnd,
    bottomStart = if (index == 0) PillShape.bottomStart else IronLogCompactShape.bottomStart
)

private const val PromptLongThreshold = 1_500

// Tærskel for "long": 1.500 tokens ≈ 6.000 tegn (AiReportEngine deler promptlængden med 4).
// Mærket viser kun længden: ejerbeslutning #62 fjerner både tallet og ordet "tokens" fra fladen.
internal fun tokenLabel(tokenCount: Int): String =
    if (tokenCount >= PromptLongThreshold) "Prompt · long" else "Prompt · short"

/** A generation in flight keeps the previous label; an empty period says why Copy is disabled. */
internal fun promptStatusLabel(tokenCount: Int, prompt: String, isBusy: Boolean): String =
    if (!isBusy && prompt.isBlank()) "No sessions in this period" else tokenLabel(tokenCount)
