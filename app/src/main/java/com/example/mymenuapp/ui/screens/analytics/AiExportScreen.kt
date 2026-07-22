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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mymenuapp.ui.components.CompactIndustrialTopBar
import com.example.mymenuapp.ui.theme.SignalGreen
import com.example.mymenuapp.ui.theme.SignalOrange
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

private val GRANULARITIES = Granularity.entries
private val METRIC_TYPES = MetricType.entries

private fun Modifier.scrollAwareFade(
    color: Color,
    canLeft: Boolean,
    canRight: Boolean,
    fraction: Float = 0.07f
): Modifier = drawWithContent {
    drawContent()
    val w = size.width.toFloat()
    val fadePx = w * fraction
    if (fadePx > 0f && canLeft) {
        drawRect(Brush.horizontalGradient(0f to color, 1f to Color.Transparent, startX = 0f, endX = fadePx))
    }
    if (fadePx > 0f && canRight) {
        drawRect(Brush.horizontalGradient(0f to Color.Transparent, 1f to color, startX = w - fadePx, endX = w))
    }
}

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
    val presetRanges = remember(todayForPresets) { periodPresets(todayForPresets).map { it.second } }
    val isPresetRange = uiState.config.dateRange?.let { it in presetRanges } ?: false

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
                    context.startActivity(chooser)
                }
                is ExportEvent.CopyAndOpenChatGpt -> {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("IronLog Prompt", event.prompt))
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://chat.openai.com")).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                }
// Efter:
                is ExportEvent.CopyAndOpenGemini -> { // ✅ Håndtering af Gemini deep-link
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("IronLog Prompt", event.prompt))
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://gemini.google.com")).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                }
                is ExportEvent.ShowInfo -> snackbarHostState.showSnackbar(event.message)   // #3
            }
        }

    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column {
                CompactIndustrialTopBar(
                    title = "AI COACH STUDIO",
                    subtitle = "Export structured data for ChatGPT & LLMs",
                    onBack = onBack,
                    actions = {
                        IconButton(
                            onClick = { viewModel.onShareCsvClicked() },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                Icons.Default.FileDownload,
                                contentDescription = "Export CSV",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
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
            Column {
                TokenTierBar(tokenCount = uiState.tokenCount)   // #1 + #2
                BottomExportActions(
                    isLoading = uiState.isLoading,
                    onShare = { viewModel.onSharePromptClicked() },
                    onChatGpt = { viewModel.onOpenInChatGptClicked() },
                    onGemini = { viewModel.onOpenInGeminiClicked() }
                )
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 1. Output Mode & Period
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Period", style = MaterialTheme.typography.labelMedium)
// Efter:
                    PeriodPresetsRow(
                        currentRange = uiState.config.dateRange,
                        onCustomClick = { showCustomRange = true }
                    ) { start, end ->
                        viewModel.setCustomDateRange(start, end)
                    }
                }
            }


            // 3. Trend Exercises
            if (MetricType.STRENGTH_TREND in uiState.config.includedMetrics) {
                item {
// Efter:
                    TrendExerciseSection(
                        selectedIds = uiState.config.strengthTrendExerciseIds,
                        availableExercises = uiState.availableExercises,
                        orphanNames = uiState.orphanExerciseNames,   // A
                        onManageClick = { viewModel.toggleExercisePicker(true) },
                        onRemove = { viewModel.onExerciseToggled(it, false) }
                    )
                }
            }

            // 4. Advanced Options
            item {
                AdvancedOptionsToggle(
                    expanded = showAdvanced,
                    onToggle = { showAdvanced = !showAdvanced }
                )
            }

            if (showAdvanced) {
                item {
                    AdvancedOptionsContent(
                        config = uiState.config,
                        onGranularityChange = { viewModel.setGranularity(it) },
                        onMetricToggle = { viewModel.toggleMetric(it) },
                        onLocaleChange = { viewModel.setLocale(it) }
                    )
                }
            }

            // 5. Token Count & Preview
            item {
                PromptPreviewCard(
                    previewText = uiState.generatedPrompt,
                    onShowFull = { showFullPrompt = true }
                )
            }
        }
    }

    // --- BOTTOM SHEETS ---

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
                    .padding(16.dp)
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
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp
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
    onDismiss: () -> Unit
) {
    val today = remember { LocalDate.now() }
    val zone = remember { ZoneId.systemDefault() }
    val dateFmt = remember { DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.ENGLISH) }
    // Pre-fill: initialRange kun hvis det er en custom (ikke-preset) range
    val (initFrom, initTo) = remember(initialRange, isPresetRange, today) {
        if (!isPresetRange && initialRange != null) initialRange else (today.minusWeeks(4) to today)
    }
    val initFromMs = remember(initFrom, zone) { initFrom.atStartOfDay(zone).toInstant().toEpochMilli() }
    val initToMs = remember(initTo, zone) { initTo.atStartOfDay(zone).toInstant().toEpochMilli() }
    // K4: picker-states top-level (ubetinget) i sheet-scope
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
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Custom Date Range", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            DateFieldRow("FROM", fromLocal, dateFmt) { showFromPicker = true }
            if (fromFuture) Text("Start date cannot be in the future", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
            DateFieldRow("TO", toLocal, dateFmt) { showToPicker = true }
            when {
                toFuture -> Text("End date cannot be in the future", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                orderInvalid -> Text("End date must be after start date", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(48.dp)) { Text("CANCEL") }
                Button(
                    onClick = { if (rangeValid && fromLocal != null && toLocal != null) onConfirm(fromLocal, toLocal) },
                    enabled = rangeValid,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { Text(if (rangeValid) "APPLY · $dayCount days" else "APPLY") }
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
    Surface(onClick = onClick, shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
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

// ────────────────────────────────────────────────────────────────────────────────
// SUB-KOMPONENTER
// ────────────────────────────────────────────────────────────────────────────────

// Efter:
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TrendExerciseSection(
    selectedIds: Set<Long>,
    availableExercises: List<ExerciseOption>,
    orphanNames: Map<Long, String>,                 // A
    onManageClick: () -> Unit,
    onRemove: (Long) -> Unit
) {
    // A: iterér selectedIds (ikke intersection) → orphans bliver synlige + fjernbare
    val chips = remember(availableExercises, selectedIds, orphanNames) {
        val avail = availableExercises.associateBy { it.id }
        val known = availableExercises
            .filter { it.id in selectedIds }
            .map { Triple(it.id, it.name, false) }
        val orphans = (selectedIds - avail.keys).sorted()
            .map { id -> Triple(id, orphanNames[id] ?: "Exercise $id", true) }
        known + orphans
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Trend Exercises", style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onManageClick) {
                Icon(Icons.Default.Edit, null, Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Manage", style = MaterialTheme.typography.labelSmall)
            }
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            itemVerticalAlignment = Alignment.CenterVertically
        ) {
            if (selectedIds.isEmpty()) {
                Text("All exercises included", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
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
                        trailingIcon = { Icon(Icons.Default.Close, null, Modifier.size(14.dp)) }
                    )
                }
            }
        }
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
                .padding(horizontal = 16.dp)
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
                placeholder = { Text("Search…") },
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
                TextButton(onClick = onSelectActive) { Text("Select Active") }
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
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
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
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = ex.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.weight(1f))
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    MetaBadges(equipment = ex.equipment, brand = ex.brand)
                                    if (ex.sessionCount > 0) {
                                        Text(
                                            text = "${ex.sessionCount}×",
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

            // Done button
            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
            ) {
                Text("Done")
            }
        }
    }
}

// ─── Badges ───

@Composable
private fun MetaBadges(
    equipment: String?,
    brand: String?,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (!equipment.isNullOrEmpty()) {
            Badge(label = equipmentShortCode(equipment))
        }
        if (!brand.isNullOrEmpty()) {
            Badge(
                label = brand.uppercase(),
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }
    }
}

@Composable
private fun Badge(
    label: String,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant
) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .background(containerColor, RoundedCornerShape(4.dp))
            .padding(horizontal = 4.dp, vertical = 2.dp)
    )
}

private fun equipmentShortCode(equipment: String): String = when (equipment) {
    "BARBELL" -> "BB"
    "DUMBBELL" -> "DB"
    "CABLE" -> "CB"
    "MACHINE" -> "MC"
    "KETTLEBELL" -> "KB"
    "BODYWEIGHT" -> "BW"
    "BAND" -> "BD"
    else -> equipment.take(3).uppercase()
}

// Efter:
@Composable
private fun AdvancedOptionsToggle(expanded: Boolean, onToggle: () -> Unit) {
    Card(
        onClick = onToggle,
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(Modifier.padding(12.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Icon(if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, null)
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {                       // B: weight(1f) = stabil bredde, ingen mid-word wrap
                Text("Advanced Options", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Text(
                    "Metrics & Granularity",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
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
                    FilterChip(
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
                    FilterChip(
                        selected = config.granularity == gran,
                        onClick = { onGranularityChange(gran) },
                        label = { Text(gran.name) }
                    )
                }
            }
            val granularityHelp = when (config.granularity) {
                Granularity.INSIGHT -> "Weekly averages & high-level trends only (fewest tokens)"
                Granularity.SUMMARY -> "Grouped working sets per session (recommended)"
                Granularity.RAW -> "Every single set logged with e1RM (highest detail)"
            }
            Text(
                text = granularityHelp,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Column {
            Text("Include Metrics", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                METRIC_TYPES.forEach { metric ->
                    FilterChip(
                        selected = metric in config.includedMetrics,
                        onClick = { onMetricToggle(metric) },
                        label = { Text(metric.name.replace("_", " ")) }
                    )
                }
            }
        }
    }
}

// Efter: (#1 footer-strip + #2 kalibrerede, handlingsbare tiers)
@Composable
private fun TokenTierBar(tokenCount: Int) {
    val formattedTokens = remember(tokenCount) {
        String.format(Locale.US, "%,d", tokenCount)
    }
    val (tierLabel, tierColor, tierBg) = when {
        tokenCount > 128_000 -> Triple(
            "Exceeds ChatGPT · use Gemini",
            SignalOrange,
            SignalOrange.copy(alpha = 0.15f)

        )
        tokenCount > 8_000 -> Triple(
            "Extended Context (GPT-4o / Gemini)",
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
        )
        else -> Triple(
            "Universal (Fits all LLMs)",
            SignalGreen,
            SignalGreen.copy(alpha = 0.15f)
        )
    }
    Surface(color = MaterialTheme.colorScheme.surface) {
        Column {
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$formattedTokens tokens",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = FontFamily.Monospace,
                        fontFeatureSettings = "tnum",
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(color = tierBg, shape = RoundedCornerShape(4.dp)) {
                    Text(
                        text = tierLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        ),
                        color = tierColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PromptPreviewCard(
    previewText: String,
    onShowFull: () -> Unit
) {
    Card(
        onClick = onShowFull,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            val truncatedPreview = remember(previewText) {
                previewText.take(400) + if (previewText.length > 400) "..." else ""
            }
            Text(
                text = truncatedPreview,
                modifier = Modifier.fillMaxWidth(),
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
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

@Composable
private fun BottomExportActions(
    isLoading: Boolean,
    onShare: () -> Unit,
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
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onShare()
                },
                enabled = !isLoading,
                contentPadding = PaddingValues(horizontal = 6.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.Share, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Share", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
            }
            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onGemini()
                },
                enabled = !isLoading,
                contentPadding = PaddingValues(horizontal = 6.dp),
                modifier = Modifier
                    .weight(1.1f)
                    .height(48.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
            ) {
                Icon(Icons.Default.AutoAwesome, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Gemini", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, maxLines = 1)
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
                    .height(48.dp),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.OpenInBrowser, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "ChatGPT",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

private fun periodPresets(today: LocalDate): List<Pair<String, Pair<LocalDate, LocalDate>>> = listOf(
    "7 days" to (today.minusDays(7) to today),
    "4 weeks" to (today.minusWeeks(4) to today),
    "12 weeks" to (today.minusWeeks(12) to today),
    "YTD" to (today.withDayOfYear(1) to today),
)

@Composable
private fun PeriodPresetsRow(
    currentRange: Pair<LocalDate, LocalDate>?,
    onCustomClick: () -> Unit,
    onSelect: (LocalDate, LocalDate) -> Unit
) {
    val today = LocalDate.now()
    val presets = remember(today) { periodPresets(today) }
    val isCustom = currentRange != null && presets.none { it.second == currentRange }
    val listState = rememberLazyListState()
    val canLeft by remember { derivedStateOf { listState.canScrollBackward } }
    val canRight by remember { derivedStateOf { listState.canScrollForward } }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LazyRow(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .scrollAwareFade(MaterialTheme.colorScheme.background, canLeft, canRight),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 8.dp)
        ) {
            items(presets, key = { it.first }) { (label, range) ->
                FilterChip(
                    selected = !isCustom && currentRange == range,
                    onClick = { onSelect(range.first, range.second) },
                    label = { Text(label) }
                )
            }
        }
        FilterChip(
            selected = isCustom,
            onClick = onCustomClick,
            leadingIcon = { Icon(Icons.Default.CalendarMonth, null, Modifier.size(16.dp)) },
            label = { Text("Custom") },
            modifier = Modifier.padding(end = 16.dp)
        )
    }
}
