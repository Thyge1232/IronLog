package com.example.mymenuapp.ui.screens.analytics

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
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
import com.example.mymenuapp.ui.components.CompactIndustrialTopBar
import com.example.mymenuapp.ui.components.IndustrialSectionCard
import com.example.mymenuapp.ui.components.IronLogFilterChip
import com.example.mymenuapp.ui.components.MetaBadges
import com.example.mymenuapp.ui.components.ironLogAssistChipColors
import com.example.mymenuapp.ui.theme.DataFontFamily
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SheetPadding
import com.example.mymenuapp.ui.theme.SignalAmber
import com.example.mymenuapp.ui.theme.SignalAmberOnTint
import com.example.mymenuapp.ui.theme.SignalGreen
import com.example.mymenuapp.ui.theme.SignalGreenOnTint
import com.example.mymenuapp.ui.theme.SignalOrange
import com.example.mymenuapp.ui.theme.SignalOrangeOnTint
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

private val GRANULARITIES = Granularity.entries
private val METRIC_TYPES = MetricType.entries


@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AiExportScreen(
    onBack: () -> Unit,
    viewModel: AiExportViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var showAdvanced by rememberSaveable { mutableStateOf(false) }
    var showFullPrompt by rememberSaveable { mutableStateOf(false) }
    var showCustomRange by rememberSaveable { mutableStateOf(false) }
    val todayForPresets = LocalDate.now()
    val _aiExportPresetDay = LocalDate.now()
    val _aiExportPresetRanges = remember(_aiExportPresetDay) {
        periodPresets(_aiExportPresetDay).map { it.second }
    }
    val isPresetRange = uiState.config.dateRange?.let { it in _aiExportPresetRanges } ?: false
    val scope = rememberCoroutineScope()

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { snackbarHostState.showSnackbar(it) }
    }
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is ExportEvent.SharePrompt -> {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, event.prompt)
                    }
                    val chooser = Intent.createChooser(intent, "Share AI Prompt").apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    runCatching { context.startActivity(chooser) }
                        .onFailure { snackbarHostState.showSnackbar("No app available to share the prompt.") }
                }
                is ExportEvent.CopyAndOpenChatGpt -> {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("IronLog Prompt", event.prompt))
                    snackbarHostState.showSnackbar("Prompt copied to clipboard. Ready to paste!")
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://chat.openai.com")).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    runCatching { context.startActivity(intent) }
                        .onFailure { snackbarHostState.showSnackbar("Could not open ChatGPT. Prompt copied to clipboard.") }
                }
                is ExportEvent.CopyAndOpenGemini -> {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("IronLog Prompt", event.prompt))
                    snackbarHostState.showSnackbar("Prompt copied to clipboard. Ready to paste!")
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://gemini.google.com")).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    runCatching { context.startActivity(intent) }
                        .onFailure { snackbarHostState.showSnackbar("Could not open Gemini. Prompt copied to clipboard.") }
                }
                is ExportEvent.ShowInfo -> snackbarHostState.showSnackbar(event.message)

            }
        }

    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
// Efter: AiExportScreen.kt (topBar)
        topBar = {
            Column {
                CompactIndustrialTopBar(
                    title = "AI COACH STUDIO",
                    onBack = onBack
                )
                AnimatedVisibility(
                    visible = uiState.isLoading,
                    enter = fadeIn(animationSpec = tween(150)),
                    exit = fadeOut(animationSpec = tween(150))
                ) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                TokenTierBar(tokenCount = uiState.tokenCount) // system-status i top (K12 tier-farver bevaret)
            }
        },
         bottomBar = {
                BottomExportActions(
                    isLoading = uiState.isLoading,
                    onShare = { viewModel.onSharePromptClicked() },
                    onExportCsv = { viewModel.onShareCsvClicked() },
                    onChatGpt = {                                        // #6: soft-warn near ceiling
                        if (uiState.tokenCount > 128_000) {
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    "Prompt exceeds ChatGPT's context window — Gemini recommended. Opening anyway."
                                )
                                viewModel.onOpenInChatGptClicked()
                            }
                        } else {
                            viewModel.onOpenInChatGptClicked()
                        }
                    },
                    onGemini = { viewModel.onOpenInGeminiClicked() }
                )

        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(start = ScreenPadding, top = ScreenPadding, end = ScreenPadding, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Period Selection Container
            item {
                IndustrialSectionCard(title = "Period") {
                    PeriodPresetsRow(
                        currentRange = uiState.config.dateRange,
                        onCustomClick = { showCustomRange = true }
                    ) { start, end ->
                        viewModel.setCustomDateRange(start, end)
                    }
                }
            }
            if (MetricType.Strength_Trend in uiState.config.includedMetrics) {
                item {
                    IndustrialSectionCard(
                        title = "Trend Exercises",
                        trailing = {
                            TextButton(
                                onClick = { viewModel.toggleExercisePicker(true) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.padding(end = 4.dp)
                            ) {
                                Icon(Icons.Default.Edit, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Manage", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    ) {
// Efter: AiExportScreen.kt
                        TrendExerciseSection(
                            selectedIds = uiState.config.strengthTrendExerciseIds,
                            availableExercises = uiState.availableExercises,
                            orphanNames = uiState.orphanExerciseNames,
                            onRemove = { id ->                       // #1: optimistic remove + Undo
                                viewModel.onExerciseToggled(id, false)
                                scope.launch {
                                    val result = snackbarHostState.showSnackbar(
                                        message = "Exercise removed from trends",
                                        actionLabel = "Undo",
                                        duration = SnackbarDuration.Short
                                    )
                                    if (result == SnackbarResult.ActionPerformed) {
                                        viewModel.onExerciseToggled(id, true)
                                    }
                                }
                            },
                            onAdd = { viewModel.toggleExercisePicker(true) }   // #7
                        )
                    }
                }
            }

            item {
                IndustrialSectionCard(
                    title = "Advanced Options",
                    onHeaderClick = { showAdvanced = !showAdvanced },
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val activeSummary = remember(uiState.config) {
                                "${uiState.config.granularity.name} · ${uiState.config.includedMetrics.size} metrics"
                            }
                            Text(
                                text = activeSummary,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(end = 6.dp)
                            )
                            IconButton(
                                onClick = { showAdvanced = !showAdvanced },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = if (showAdvanced) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = if (showAdvanced) "Collapse" else "Expand",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                ) {
                    AnimatedVisibility(visible = showAdvanced) {
                        Column(modifier = Modifier.padding(top = 8.dp)) {
// Efter: AiExportScreen.kt (kald af AdvancedOptionsContent)
                            AdvancedOptionsContent(
                                config = uiState.config,
                                onGranularityChange = { viewModel.setGranularity(it) },
                                onMetricToggle = { metric ->
                                    val emptiesMetrics =
                                        uiState.config.includedMetrics.size == 1 &&
                                                metric in uiState.config.includedMetrics
                                    viewModel.toggleMetric(metric)
                                    if (emptiesMetrics) {
                                        scope.launch {
                                            val result = snackbarHostState.showSnackbar(
                                                message = "All metrics removed — prompt has no performance context",
                                                actionLabel = "Undo",
                                                duration = SnackbarDuration.Short
                                            )
                                            if (result == SnackbarResult.ActionPerformed) {
                                                viewModel.toggleMetric(metric) // toggle er involutorisk
                                            }
                                        }
                                    }
                                },
                                onLocaleChange = { viewModel.setLocale(it) }
                            )
                        }
                    }
                }
            }
            item {
                IndustrialSectionCard(title = "Prompt Preview") {
                    PromptPreviewCard(
                        previewText = uiState.generatedPrompt,
                        onShowFull = { showFullPrompt = true }
                    )
                }
            }
        }
    }

    if (uiState.isExercisePickerVisible) {
        AiExportExercisePickerSheet(
            uiState = uiState,
            onSearch = { viewModel.setSearchQuery(it) },
            onToggle = { id, selected -> viewModel.onExerciseToggled(id, selected) },
            onSelectActive = { viewModel.selectActiveExercises() },
            onClearAll = { viewModel.clearAllExercises() },
            onDismiss = { viewModel.toggleExercisePicker(false) }
        )
    }

    if (uiState.showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissPrivacyDialog() },
            title = { Text("Data Privacy", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Your training data (sets, weights, RPE, recovery metrics) will be " +
                            "formatted into a text prompt and shared with an external AI service. " +
                            "No data leaves your device until you explicitly share it."
                )
            },
            confirmButton = {
                TextButton(onClick = { viewModel.acceptPrivacy() }) {
                    Text("Accept & Continue", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissPrivacyDialog() }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showFullPrompt) {
        ModalBottomSheet(
            onDismissRequest = { showFullPrompt = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SheetPadding, vertical = 16.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    text = "Full AI Prompt",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(12.dp))
                SelectionContainer {
                    Text(
                        text = uiState.generatedPrompt,
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
    if (showCustomRange) {
        CustomDateRangeSheet(
            initialRange = uiState.config.dateRange,
            isPresetRange = isPresetRange,
            onConfirm = { from, to ->
                viewModel.setCustomDateRange(from, to)
                showCustomRange = false
            },
            onDismiss = { showCustomRange = false }
        )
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
    val initFromMs = remember(initFrom, zone) { initFrom.atStartOfDay(zone).toInstant().toEpochMilli() }
    val initToMs = remember(initTo, zone) { initTo.atStartOfDay(zone).toInstant().toEpochMilli() }
    val fromState = rememberDatePickerState(initialSelectedDateMillis = initFromMs)
    val toState = rememberDatePickerState(initialSelectedDateMillis = initToMs)
    var showFromPicker by remember { mutableStateOf(false) }
    var showToPicker by remember { mutableStateOf(false) }

    val fromLocal = remember(fromState.selectedDateMillis, zone) {
        fromState.selectedDateMillis?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }
    }
    val toLocal = remember(toState.selectedDateMillis, zone) {
        toState.selectedDateMillis?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }
    }
    val fromFuture = fromLocal != null && fromLocal.isAfter(today)
    val toFuture = toLocal != null && toLocal.isAfter(today)
    val orderInvalid = fromLocal != null && toLocal != null && !fromLocal.isBefore(toLocal)
    val rangeValid = fromLocal != null && toLocal != null && fromLocal.isBefore(toLocal) && !fromFuture && !toFuture
    val dayCount = if (fromLocal != null && toLocal != null && fromLocal.isBefore(toLocal))
        ChronoUnit.DAYS.between(fromLocal, toLocal).toInt() + 1 else 0

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = SheetPadding).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Custom Date Range", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            DateFieldRow("From", fromLocal, dateFmt) { showFromPicker = true }
            if (fromFuture) Text("Start date cannot be in the future", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
            DateFieldRow("To", toLocal, dateFmt) { showToPicker = true }
            when {
                toFuture -> Text("End date cannot be in the future", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                orderInvalid -> Text("End date must be after start date", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
// Efter
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(SecondaryActionHeight)) { Text("CANCEL") }
                Button(
                    onClick = { if (rangeValid && fromLocal != null && toLocal != null) onConfirm(fromLocal, toLocal) },
                    enabled = rangeValid,
                    modifier = Modifier.weight(1f).height(SecondaryActionHeight)
                ) { Text(if (rangeValid) "Apply · $dayCount days" else "Apply") }
            }
        }
    }

    if (showFromPicker) {
        DatePickerDialog(
            onDismissRequest = { showFromPicker = false },
            confirmButton = { TextButton(onClick = { showFromPicker = false }) { Text("OK") } },
            dismissButton = { TextButton(onClick = { showFromPicker = false }) { Text("Cancel") } }
        ) { DatePicker(state = fromState) }
    }
    if (showToPicker) {
        DatePickerDialog(
            onDismissRequest = { showToPicker = false },
            confirmButton = { TextButton(onClick = { showToPicker = false }) { Text("OK") } },
            dismissButton = { TextButton(onClick = { showToPicker = false }) { Text("Cancel") } }
        ) { DatePicker(state = toState) }
    }
}

@Composable
private fun DateFieldRow(label: String, date: LocalDate?, formatter: DateTimeFormatter, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.CalendarMonth, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                Text(date?.format(formatter) ?: "Select date", style = MaterialTheme.typography.bodyMedium, color = if (date != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Default.Edit, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
        }
    }
}


// Efter: AiExportScreen.kt
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TrendExerciseSection(
    selectedIds: Set<Long>,
    availableExercises: List<ExerciseOption>,
    orphanNames: Map<Long, String>,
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
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        if (selectedIds.isEmpty()) {
            Text(
                "All exercises included",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodySmall
            )
        } else {
            chips.forEach { (id, name, isOrphan) ->
                AssistChip(
                    onClick = { onRemove(id) },
                    label = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (isOrphan) {
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    "no data",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                )
                            }
                        }
                    },
                    trailingIcon = { Icon(Icons.Default.Close, null, Modifier.size(16.dp)) },
                    colors = ironLogAssistChipColors()
                )
            }
        }
        // #7: inline add — opens the existing picker in situ (no route change).
        // Default (un-colored) AssistChip = neutral/outlined, so it reads as an
        // action, not as a selected/removable tag (which use ironLogAssistChipColors).
        AssistChip(
            onClick = onAdd,
            leadingIcon = { Icon(Icons.Default.Add, null, Modifier.size(16.dp)) },
            label = { Text("Add") }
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
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SheetPadding)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Select Exercises",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    val selectedCount = uiState.config.strengthTrendExerciseIds.size
                    if (selectedCount > 0) {
                        Surface( // RowCountBadge-pattern; onPrimaryContainer-on-primaryContainer = K18-pass
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(
                                text = "$selectedCount selected",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        text = "${uiState.availableExercises.size} available",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                // Search field
                OutlinedTextField(
                    value = uiState.exerciseSearchQuery,
                    onValueChange = onSearch,
                    placeholder = { Text("Search exercises...") },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    trailingIcon = {
                        if (uiState.exerciseSearchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearch("") }) {
                                Icon(Icons.Default.Close, null)
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                // Quick‑actions
                Row(modifier = Modifier.padding(vertical = 4.dp)) {
                    TextButton(onClick = onSelectActive) { Text("Select Logged") }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onClearAll) { Text("Clear All") }
                }

                // Filtered list
                val filtered = remember(uiState.availableExercises, uiState.exerciseSearchQuery) {
                    uiState.availableExercises.filter {
                        it.name.contains(uiState.exerciseSearchQuery, ignoreCase = true)
                    }
                }

                if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(80.dp),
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
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 148.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxHeight(0.65f)
                    ) {
                        items(filtered, key = { it.id }) { ex ->
                            val isSelected = ex.id in uiState.config.strengthTrendExerciseIds
                            Card(
                                onClick = { onToggle(ex.id, !isSelected) },
                                shape = RoundedCornerShape(6.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected)
                                        MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant
                                ),
                                border = BorderStroke(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected)
                                        MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier.fillMaxWidth().height(64.dp)
                            ) {
// Efter: AiExportScreen.kt (navn-Row m. trailing check + tæller-ikon)
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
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
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer, // K18: primary-on-primaryContainer = 4.24:1 (AA-fail); onPrimaryContainer = 5.49:1 (AA-pass) — survives gym glare
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.weight(1f))
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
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
                                                    style = MaterialTheme.typography.labelSmall,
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

                // Done button
            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
            ) {
                val doneCount = uiState.config.strengthTrendExerciseIds.size
                Text(if (doneCount > 0) "Done · $doneCount" else "Done") // 0 = "All included"-semantik i AI; vis kun tal når >0 (paritet med QuickExercisePickerSheet "Add N")
            }
            }
        }
    }


@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdvancedOptionsContent(
    config: ExportConfig,
    onGranularityChange: (Granularity) -> Unit,
    onMetricToggle: (MetricType) -> Unit,
    onLocaleChange: (PromptLocale) -> Unit
) {
    Column(modifier = Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column {
            Text("Response Language", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PromptLocale.entries.forEach { locale ->
                    IronLogFilterChip(
                        selected = config.locale == locale,
                        onClick = { onLocaleChange(locale) },
                        label = { Text(locale.name) }
                    )
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Data Granularity", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GRANULARITIES.forEach { gran ->
                    IronLogFilterChip(
                        selected = config.granularity == gran,
                        onClick = { onGranularityChange(gran) },
                        label = { Text(gran.name) }
                    )
                }
            }
            val granularityHelp = when (config.granularity) {
                Granularity.Insight -> "Weekly averages & high-level trends only (fewest tokens)"
                Granularity.Summary -> "Grouped working sets per session (recommended)"
                Granularity.Raw -> "Every single set logged with e1RM (highest detail)"
            }
            Text(
                text = granularityHelp,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
// Efter: AiExportScreen.kt → Include Metrics-blok i AdvancedOptionsContent
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Include Metrics", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                METRIC_TYPES.forEach { metric ->
                    val checked = metric in config.includedMetrics
                    IronLogFilterChip(
                        selected = checked,
                        onClick = { onMetricToggle(metric) },
                        leadingIcon = {
                            if (checked) {
                                Icon(Icons.Default.Check, null, Modifier.size(18.dp))
                            } else {
                                Box(
                                    Modifier
                                        .size(18.dp)
                                        .border(2.dp, MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.shapes.small)
                                )
                            }
                        },
                        label = { Text(metricLabel(metric)) }   // #3: "Program Context" (K31: enum untouched)
                    )
                }
            }
            val selectedHelp = METRIC_TYPES.filter { it in config.includedMetrics }.map { metricHelp(it) }
            if (selectedHelp.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    selectedHelp.forEach { line ->
                        Text(
                            text = "• $line",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (MetricType.Volume in config.includedMetrics) {
                        Text(
                            text = "• Hard set = RPE ≥ ${HardSetConstants.RPE_THRESHOLD} (fixed threshold)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Text(
                    text = "No metrics selected — the prompt will omit performance context.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun TokenTierBar(tokenCount: Int) {
    val formattedTokens = remember(tokenCount) {
        String.format(Locale.US, "%,d", tokenCount)
    }
// Efter: AiExportScreen.kt → TokenTierBar when-blok
    val (tierLabel, tierColor, tierBg) = when {
        tokenCount > 128_000 -> Triple(              // hard warning
            "Exceeds ChatGPT · use Gemini",
            SignalOrangeOnTint,                      // FIX 1: AA-safe text on orange tint
            SignalOrange.copy(alpha = 0.15f)
        )
        tokenCount > 8_000 -> Triple(                // mild warning
            "Extended Context (GPT-4o / Gemini)",
            SignalAmberOnTint,                       // FIX 1: AA-safe text on amber tint
            SignalAmber.copy(alpha = 0.15f)
        )
        else -> Triple(                              // OK / positive (K12: green = good)
            "Universal (Fits all LLMs)",
            SignalGreenOnTint,                       // FIX 1: AA-safe text on green tint
            SignalGreen.copy(alpha = 0.15f)
        )
    }
    Surface(color = MaterialTheme.colorScheme.surface) {
        Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ScreenPadding, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$formattedTokens tokens",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = DataFontFamily,
                        fontFeatureSettings = "tnum",
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(color = tierBg, shape = MaterialTheme.shapes.small) {
                    Text(
                        text = tierLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = tierColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }


@Composable
private fun PromptPreviewCard(
    previewText: String,
    onShowFull: () -> Unit
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val onSurfaceVariantColor = MaterialTheme.colorScheme.onSurfaceVariant
    val surfaceColor = MaterialTheme.colorScheme.surface
    val isTruncated = previewText.length > 600
    Card(
        onClick = onShowFull,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // #5: top-corner affordance — visible immediately, not only at the bottom.
            // Decorative only: the whole Card is the tap target (no nested clickable).
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "PREVIEW",
                    style = MaterialTheme.typography.labelSmall,
                    color = primaryColor,
                    fontWeight = FontWeight.Bold
                )
                Icon(
                    Icons.Default.OpenInFull,
                    contentDescription = "View full prompt",
                    modifier = Modifier.size(16.dp),
                    tint = primaryColor
                )
            }
            Spacer(Modifier.height(6.dp))
            val annotatedPreview = remember(previewText, primaryColor, onSurfaceVariantColor) {
                val truncated = previewText.take(600) + if (isTruncated) "..." else ""

                buildAnnotatedString {
                    val lines = truncated.split("\n")
                    lines.forEachIndexed { index, line ->
                        if (line.trimStart().startsWith("#")) {
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = primaryColor)) {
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
            // #5: bottom fade = "there is more" signifier (only when truncated)
            Box(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = annotatedPreview,
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.labelSmall,
                    lineHeight = 14.sp,
                    maxLines = 9,
                    overflow = TextOverflow.Ellipsis
                )
                if (isTruncated) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    0.6f to Color.Transparent,
                                    1f to surfaceColor
                                )
                            )
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Tap card to view full prompt",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Icon(
                    Icons.Default.OpenInFull,
                    contentDescription = "Expand",
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}




// Efter: AiExportScreen.kt
@Composable
private fun BottomExportActions(
    isLoading: Boolean,
    onShare: () -> Unit,
    onExportCsv: () -> Unit,
    onChatGpt: () -> Unit,
    onGemini: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 8.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // ── ARTEFACT ZONE: get the data out (text / file) ──
            OutlinedButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onShare()
                },
                enabled = !isLoading,
                contentPadding = PaddingValues(horizontal = 6.dp),
                modifier = Modifier
                    .weight(0.85f)
                    .height(SecondaryActionHeight),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.Share, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Share", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
            }
            OutlinedButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onExportCsv()
                },
                enabled = !isLoading,
                contentPadding = PaddingValues(horizontal = 6.dp),
                modifier = Modifier
                    .weight(0.7f)
                    .height(SecondaryActionHeight),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.Download, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("CSV", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
            }
            // Zone separator: artefacts | LLM destinations (#4 mapping)
            VerticalDivider(
                modifier = Modifier.height(28.dp),
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )
            // ── LLM ZONE: open in an AI — single filled primary = ChatGPT (#2) ──
            FilledTonalButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onGemini()
                },
                enabled = !isLoading,
                contentPadding = PaddingValues(horizontal = 6.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(SecondaryActionHeight),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.AutoAwesome, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Gemini", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, maxLines = 1)
            }
            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onChatGpt()
                },
                enabled = !isLoading,
                contentPadding = PaddingValues(horizontal = 6.dp),
                modifier = Modifier
                    .weight(1.1f)
                    .height(SecondaryActionHeight),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.OpenInBrowser, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "ChatGPT",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    softWrap = false
                )
            }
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
}

private fun periodPresets(today: LocalDate): List<Pair<String, Pair<LocalDate, LocalDate>>> = listOf(
    "7 days" to (today.minusDays(7) to today),
    "4 weeks" to (today.minusWeeks(4) to today),
    "12 weeks" to (today.minusWeeks(12) to today),
    "YTD" to (today.withDayOfYear(1) to today),
)

// Efter: AiExportScreen.kt → PeriodPresetsRow
// Efter: AiExportScreen.kt (PeriodPresetsRow)
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PeriodPresetsRow(
    currentRange: Pair<LocalDate, LocalDate>?,
    onCustomClick: () -> Unit,
    onSelect: (LocalDate, LocalDate) -> Unit
) {
    val today = LocalDate.now()
    val presets = remember(today) { periodPresets(today) }
    val isCustom = currentRange != null && presets.none { it.second == currentRange }
    val helpText = remember(currentRange, presets, isCustom, today) {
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
                "Rolling ${label ?: ""} window ending today · trends aggregated per ISO week"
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
                    onClick = { onSelect(range.first, range.second) },
                    label = { Text(label) }
                )
            }
            IronLogFilterChip(
                selected = isCustom,
                onClick = onCustomClick,
                leadingIcon = { Icon(Icons.Default.CalendarMonth, null, Modifier.size(16.dp)) },
                label = { Text("Custom") }
            )
        }
        if (helpText != null) {
            Text(
                text = helpText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
