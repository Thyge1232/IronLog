package com.example.mymenuapp.ui.screens.analytics
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import androidx.compose.runtime.CompositionLocalProvider
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.example.mymenuapp.domain.ai.ValidatedAiAction
import com.example.mymenuapp.domain.ai.ValidatedAiPatch
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mymenuapp.domain.HardSetConstants
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.ui.components.scrollAwareFadeEdgesVertical
import com.example.mymenuapp.ui.components.IronLogTertiaryButton
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IronLogTextField
import com.example.mymenuapp.ui.components.CompactIndustrialTopBar
import com.example.mymenuapp.ui.components.FlowChipGroup
import com.example.mymenuapp.ui.components.IndustrialSectionCard
import com.example.mymenuapp.ui.components.IronLogFilterChip
import com.example.mymenuapp.ui.components.IronLogRemovableChip
import com.example.mymenuapp.ui.components.MetaBadges
import com.example.mymenuapp.ui.components.ironLogAssistChipColors
import com.example.mymenuapp.ui.components.ironLogAssistChipOutlineColors
import com.example.mymenuapp.ui.theme.DataFontFamily
import com.example.mymenuapp.ui.theme.IronLogCompactShape
import com.example.mymenuapp.ui.theme.ChipMinHeight
import com.example.mymenuapp.ui.theme.ControlBorder
import com.example.mymenuapp.ui.theme.TextBlue
import com.example.mymenuapp.ui.theme.SlateGray
import com.example.mymenuapp.ui.theme.PrimaryActionHeight
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SheetPadding
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import kotlinx.collections.immutable.toImmutableList
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale


private val GRANULARITIES = Granularity.entries
private val METRIC_TYPES = MetricType.entries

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

    // A18: en ModalBottomSheet tegner i sit EGET vindue oven på Scaffold'en, så
    // Scaffold'ens SnackbarHost er dækket mens arket er åbent. "Clear All" bor kun
    // i arket, og dens fortrydelse blev derfor aldrig set — vist, men usynlig.
    // Arket har sin egen host; enkelt-fjern beholder Scaffold'ens, fordi den sker
    // på hovedskærmen hvor intet ark er åbent.
    val pickerSnackbarHostState = remember { SnackbarHostState() }

    var showFullPrompt by rememberSaveable { mutableStateOf(false) }
    var showCustomRange by rememberSaveable { mutableStateOf(false) }
    // UI2-#16: løftet hertil fra AdvancedOptionsContent, som ikke findes længere.
    var showMetricHelp by rememberSaveable { mutableStateOf(false) }

    // A#2: undo- og info-snackbars fra ViewModel-events.
    // Sekventiel collect = ingen stacked snackbars.
    // Same gap as WorkoutCalendarScreen: the ViewModel set errorMessage on five paths — prompt
    // generation, CSV export, no-app-available — and nothing collected it.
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
        ModalBottomSheet(
            onDismissRequest = { showFullPrompt = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            // P16: the one sheet of twenty without this. NOT redundant: M3's sheet default
            // is surfaceContainerLow, which is #FAFAFB in light — surface is #FFFFFF, so
            // this sheet alone rendered a shade off beside its siblings.
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SheetPadding, vertical = 16.dp)
                    .padding(bottom = 16.dp)
                    .navigationBarsPadding()
            ) {
                IronLogSheetHeader(onClose = { showFullPrompt = false }, closeContentDescription = "Close full prompt") {
                    Text(
                        text = "Full AI Prompt",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f).semantics { heading() }
                    )
                    IconButton(
                        onClick = {
                            haptic.perform(TouchRole.COMMIT)
                            copyPromptToClipboard(context, uiState.generatedPrompt)
                            scope.launch {
                                snackbarHostState.showSnackbar("Prompt copied to clipboard")
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentPaste,
                            contentDescription = "Copy prompt",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                SelectionContainer {
                    val promptScrollState = rememberScrollState()
                    Text(
                        text = uiState.generatedPrompt,
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(promptScrollState)
                            .scrollAwareFadeEdgesVertical(
                                color = MaterialTheme.colorScheme.surface,
                                canScrollUp = promptScrollState.canScrollBackward,
                                canScrollDown = promptScrollState.canScrollForward
                            ),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = DataFontFamily,
                            fontFeatureSettings = "tnum"
                        )
                    )
                }
            }
        }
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
            confirmLabel = "CONTINUE",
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
                modifier = Modifier.padding(bottom = 80.dp)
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
                    divider = { HorizontalDivider(color = ControlBorder) }
                ) {
                    Tab(
                        selected = selectedStudioTab == 0,
                        onClick = {
                            haptic.perform(TouchRole.TICK)
                            selectedStudioTab = 0
                        },
                        text = {
                            Text(
                                "PROMPT EXPORT",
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
                                "IMPORT AI COACHING",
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
                    bottom = 32.dp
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
                    bottom = 32.dp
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomDateRangeSheet(
    initialRange: Pair<LocalDate, LocalDate>?,
    isPresetRange: Boolean,
    onConfirm: (LocalDate, LocalDate) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val today = remember { LocalDate.now() }
    val zone = remember { ZoneId.systemDefault() }
    val dateFmt = remember { DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.ENGLISH) }
    val (initFrom, initTo) = remember(initialRange, isPresetRange, today) {
        if (!isPresetRange && initialRange != null) initialRange else (today.minusWeeks(4) to today)
    }
    val initFromMs =
        remember(initFrom, zone) { initFrom.atStartOfDay(zone).toInstant().toEpochMilli() }
    val initToMs = remember(initTo, zone) { initTo.atStartOfDay(zone).toInstant().toEpochMilli() }
    val fromState = rememberDatePickerState(initialSelectedDateMillis = initFromMs)
    val toState = rememberDatePickerState(initialSelectedDateMillis = initToMs)
    var showFromPicker by rememberSaveable { mutableStateOf(false) }
    var showToPicker by rememberSaveable { mutableStateOf(false) }

    val fromLocal = remember(fromState.selectedDateMillis, zone) {
        fromState.selectedDateMillis?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }
    }
    val toLocal = remember(toState.selectedDateMillis, zone) {
        toState.selectedDateMillis?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }
    }
    val fromFuture = fromLocal != null && fromLocal.isAfter(today)
    val toFuture = toLocal != null && toLocal.isAfter(today)
    val orderInvalid = fromLocal != null && toLocal != null && !fromLocal.isBefore(toLocal)
    val rangeValid =
        fromLocal != null && toLocal != null && fromLocal.isBefore(toLocal) && !fromFuture && !toFuture
    val dayCount = if (fromLocal != null && toLocal != null && fromLocal.isBefore(toLocal))
        ChronoUnit.DAYS.between(fromLocal, toLocal).toInt() + 1 else 0

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SheetPadding)
                .padding(bottom = 16.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            IronLogSheetHeader(onClose = onDismiss, closeContentDescription = "Close date range") {
                Text(
                    "Custom Date Range",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
            }
            DateFieldRow("From", fromLocal, dateFmt) { showFromPicker = true }
            if (fromFuture) Text(
                "Start date cannot be in the future",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error
            )
            DateFieldRow("To", toLocal, dateFmt) { showToPicker = true }
            when {
                toFuture -> Text(
                    "End date cannot be in the future",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )

                orderInvalid -> Text(
                    "End date must be after start date",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                IronLogTertiaryButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) { Text("CANCEL") }
                IronLogPrimaryButton(
                    text = if (rangeValid) "Apply · $dayCount days" else "Apply",
                    onClick = {
                        if (rangeValid && fromLocal != null && toLocal != null) onConfirm(
                            fromLocal,
                            toLocal
                        )
                    },
                    enabled = rangeValid,
                    modifier = Modifier.weight(1f),
                    height = SecondaryActionHeight
                )
            }
        }
    }

    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val haptic = LocalHapticFeedback.current
    val englishConfiguration = remember(configuration) {
        Configuration(configuration).apply { setLocale(Locale.ENGLISH) }
    }
    val englishContext = remember(context, englishConfiguration) {
        context.createConfigurationContext(englishConfiguration)
    }

    if (showFromPicker) {
        CompositionLocalProvider(
            LocalConfiguration provides englishConfiguration,
            LocalContext provides englishContext
        ) {
            DatePickerDialog(
                onDismissRequest = {
                    haptic.perform(TouchRole.TICK)
                    showFromPicker = false
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            haptic.perform(TouchRole.COMMIT)
                            showFromPicker = false
                        },
                        modifier = Modifier.heightIn(min = SecondaryActionHeight)
                    ) {
                        Text("OK", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            haptic.perform(TouchRole.TICK)
                            showFromPicker = false
                        },
                        modifier = Modifier.heightIn(min = SecondaryActionHeight)
                    ) {
                        Text("CANCEL")
                    }
                }
            ) {
                CompositionLocalProvider(
                    LocalConfiguration provides englishConfiguration,
                    LocalContext provides englishContext
                ) {
                    DatePicker(state = fromState)
                }
            }
        }
    }
    if (showToPicker) {
        CompositionLocalProvider(
            LocalConfiguration provides englishConfiguration,
            LocalContext provides englishContext
        ) {
            DatePickerDialog(
                onDismissRequest = {
                    haptic.perform(TouchRole.TICK)
                    showToPicker = false
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            haptic.perform(TouchRole.COMMIT)
                            showToPicker = false
                        },
                        modifier = Modifier.heightIn(min = SecondaryActionHeight)
                    ) {
                        Text("OK", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            haptic.perform(TouchRole.TICK)
                            showToPicker = false
                        },
                        modifier = Modifier.heightIn(min = SecondaryActionHeight)
                    ) {
                        Text("CANCEL")
                    }
                }
            ) {
                CompositionLocalProvider(
                    LocalConfiguration provides englishConfiguration,
                    LocalContext provides englishContext
                ) {
                    DatePicker(state = toState)
                }
            }
        }
    }
}

@Composable
private fun DateFieldRow(
    label: String,
    date: LocalDate?,
    formatter: DateTimeFormatter,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Surface(
        onClick = {
            haptic.perform(TouchRole.TICK)
            onClick()
        },
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.CalendarMonth,
                null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall,
                    // P15: TextBlue is the kicker/section-label colour (H2-#4); primary was drift.
                    color = TextBlue,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    date?.format(formatter) ?: "Select date",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = DataFontFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    color = if (date != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                Icons.Default.Edit,
                null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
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
                border = BorderStroke(1.dp, ControlBorder),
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AiExportExercisePickerSheet(
    uiState: AiExportUiState,
    onSearch: (String) -> Unit,
    onToggle: (Long, Boolean) -> Unit,
    onSelectActive: () -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit,
    snackbarHostState: SnackbarHostState
) {
    val haptic = LocalHapticFeedback.current
    // 1. Udregn unikt antal gennemførte øvelser fra indlæste træningspas
    val activeLoggedCount = remember(uiState.workouts) {
        uiState.workouts
            .flatMap { it.exercises }
            .filter { ex -> ex.sets.any { s -> s.isCompleted } }
            .map { it.exercise.exerciseId }
            .distinct()
            .size
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
      // A18: arkets egen SnackbarHost ligger OVENPÅ indholdet, ikke i kolonnen.
      // Som child ville den koste 12dp af griddets højde, fordi spacedBy sætter
      // mellemrum omkring hver child — også en tom en. En snackbar skal dække,
      // ikke skubbe. Afstanden op fra bunden er Done-knappens egen højde plus
      // kolonnens bundpadding, så den lander lige over knappen frem for på den.
      Box(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SheetPadding)
                .padding(bottom = 16.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IronLogSheetHeader(onClose = onDismiss, closeContentDescription = "Close exercise filter") {
                Text(
                    text = "EXERCISE FILTER",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f).semantics { heading() }
                )
                val selectedCount = uiState.config.strengthTrendExerciseIds.size
                if (selectedCount > 0) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = "$selectedCount selected",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = DataFontFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = "${uiState.availableExercises.size} available",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = DataFontFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Search field
            IronLogTextField(
                value = uiState.exerciseSearchQuery,
                onValueChange = onSearch,
                placeholder = { Text("Search exercises...") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Default.Search, null) },
                trailingIcon = {
                    if (uiState.exerciseSearchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearch("") }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear search")
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            // Quick‑actions med dynamisk tilstand og antals-label
            // A6: `padding(vertical = 4.dp)` lå oven på kolonnens spacedBy(12.dp) og
            // gav 8dp dobbelt-afstand omkring netop denne række. De 8dp går nu til
            // griddet, som er det eneste her der kan bruge dem.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AssistChip(
                    onClick = {
                        haptic.perform(TouchRole.TICK)
                        onSelectActive()
                    },
                    enabled = activeLoggedCount > 0,
                    label = {
                        Text(if (activeLoggedCount > 0) "Select Logged ($activeLoggedCount)" else "Select Logged (0)")
                    },
                    colors = ironLogAssistChipColors()
                )
                AssistChip(
                    onClick = {
                        haptic.perform(TouchRole.TICK)
                        onClearAll()
                    },
                    enabled = uiState.config.strengthTrendExerciseIds.isNotEmpty(),
                    label = { Text("Clear All") },
                    colors = ironLogAssistChipColors()
                )
            }

            // Filtered list med fleksibel højde
            val filtered = remember(uiState.availableExercises, uiState.exerciseSearchQuery) {
                uiState.availableExercises.filter {
                    it.name.contains(uiState.exerciseSearchQuery, ignoreCase = true)
                }
            }

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(min = 120.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (uiState.exerciseSearchQuery.isBlank()) "No exercises in this period"
                        else "No match for \"${uiState.exerciseSearchQuery}\"",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                // A6: fast 400dp gav 4,5 af 13 rækker. fillMaxHeight kan ikke bruges
                // (BUG-008: cirkulær constraint i et ark der wrapper indhold), så
                // loftet er en andel af VINDUET — 0,65, da 787dp ≠ skærmens 873dp.
                //
                // Målt frem for regnet denne gang: rækkeafstanden er 197px = 71,6dp,
                // ikke 72dp glat, og griddets loft er det eneste der binder — at fjerne
                // 8dp padding fra søskende gjorde kun arket lavere.
                val maxGridHeight = (LocalConfiguration.current.screenHeightDp * 0.65f).dp
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 148.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .heightIn(max = maxGridHeight)
                ) {
                    items(filtered, key = { it.id }) { ex ->
                        val isSelected = ex.id in uiState.config.strengthTrendExerciseIds
                        Card(
                            onClick = {
                                haptic.perform(TouchRole.TICK)
                                onToggle(ex.id, !isSelected)
                            },
                            shape = IronLogCompactShape,
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected)
                                    MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant
                            ),
                            // A5: outlineVariant målte 2,53:1 lyst / 2,26:1 mørkt mod
                            // WCAG 1.4.11's 3:1, og kanten er hele affordancen her.
                            // SlateGray, som chipsene allerede fik: 4,39:1 / 3,13:1.
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected)
                                    MaterialTheme.colorScheme.primary
                                else SlateGray
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.Top) {
                                    Text(
                                        text = ex.name,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isSelected) {
                                        Spacer(Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.weight(1f))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    MetaBadges(equipment = ex.equipment, brand = ex.brand)
                                    if (ex.sessionCount > 0) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.CalendarMonth,
                                                contentDescription = null,
                                                modifier = Modifier.size(12.dp),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = "${ex.sessionCount}",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = DataFontFamily,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
            ) {
                val doneCount = uiState.config.strengthTrendExerciseIds.size
                IronLogPrimaryButton(
                    text = if (doneCount > 0) "Done · $doneCount" else "Done",
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        SnackbarHost(
            snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = SheetPadding)
                .padding(bottom = PrimaryActionHeight + 16.dp)
        )
      }
    }
}


@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
// UI2-#16: de tre sektioner er nu hvert sit kort, så sektionsnavnet bæres af
// korttitlen ligesom på Create Exercise. De blå 11sp mono-labels er væk, og med
// dem det ekstra `padding(horizontal = 4.dp)` der rykkede hele kortets indhold
// 4dp længere ind end alle andre kort — inklusive dets egen titel.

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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MetricHelpSheet(onDismiss: () -> Unit) {
    // #ID 6: Metric Descriptions konverteret til M3 ModalBottomSheet med 56dp knap i tommelfingerzonen
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
            val scrollState = rememberScrollState()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SheetPadding)
                    .padding(bottom = 16.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                IronLogSheetHeader(onClose = onDismiss, closeContentDescription = "Close metric descriptions") {
                    Text(
                        text = "Metric Descriptions",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(scrollState)
                        .scrollAwareFadeEdgesVertical(
                            color = MaterialTheme.colorScheme.surface,
                            canScrollUp = scrollState.canScrollBackward,
                            canScrollDown = scrollState.canScrollForward
                        ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    METRIC_TYPES.forEach { metric ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = metricLabel(metric),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = metricHelp(metric),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        text = "• Hard set = RPE ≥ ${HardSetConstants.RPE_THRESHOLD} (fixed threshold)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IronLogPrimaryButton(
                    text = "Close",
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                )
            }
    }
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


private fun metricLabel(metric: MetricType): String = when (metric) {
    MetricType.Program_CTX -> "Program Context"
    else -> metric.name.replace("_", " ")
}

private fun metricHelp(metric: MetricType): String = when (metric) {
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
    // UI2-#16: teksten lovede "per ISO week". Exporten blev lagt om til at skære
    // på rotationer 2026-08-10, så skærmen fortalte noget andet end det dokument
    // den laver. Den falder stadig tilbage til kalenderuger når en rotation ikke
    // kan forankres, og det kan aflæses direkte: WeeklyVolumeData.label er kun
    // sat når rotations-opdelingen faktisk blev brugt. Derfor udledes ordet af
    // state i stedet for at være en fast streng, der uundgåeligt bliver forkert
    // i den ene af de to tilstande.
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
            // UI2-#16: var mono (DataFontFamily). Den anden hjælpetekst på skærmen
            // — granularity-forklaringen — er proportional, og de to har samme
            // rolle og sidder samme sted i forhold til deres chip-række. Der er
            // ingen tabeldata i nogen af dem, så mono var den forkerte af de to.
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

private fun copyPromptToClipboard(context: Context, text: String) {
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
                        // GOLD-03: "Paste" og ikke "Paste from clipboard". Med maxLines = 1 og
                        // Compose's default TextOverflow.Clip klippede labelen til "Paste from"
                        // uden ellipse, saa snart ANALYZE dukkede op i samme Row og tog sin
                        // weight(0.6f). Ikonet er en clipboard og baerer resten. Ellipsis staar
                        // som vagt, ikke som loesning.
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

