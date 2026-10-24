package com.example.mymenuapp.ui.screens.analytics
import com.example.mymenuapp.ui.components.LocalBottomBarPadding
import android.content.Intent
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import com.example.mymenuapp.domain.ai.Granularity
import com.example.mymenuapp.domain.ai.MetricType
import com.example.mymenuapp.domain.ai.PromptLocale
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mymenuapp.ui.components.CompactIndustrialTopBar
import com.example.mymenuapp.ui.components.IndustrialSectionCard
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import java.time.LocalDate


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
    var showMetricHelp by rememberSaveable { mutableStateOf(false) }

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
                is ExportEvent.ShowImportUndo -> {
                    val result = snackbarHostState.showSnackbar(
                        message = event.message,
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Long
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.undoLastImport()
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

    if (showMetricHelp) {
        MetricHelpSheet(onDismiss = { showMetricHelp = false })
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
        IronLogConfirmDialog(
            title = "Export prompt",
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
                            today = uiState.today,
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
