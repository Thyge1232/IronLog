package com.example.mymenuapp.ui.screens.analytics

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AiExportScreen(
    onBack: () -> Unit,
    viewModel: AiExportViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var showAdvanced by remember { mutableStateOf(false) }
    var showFullPrompt by rememberSaveable { mutableStateOf(false) }
    var fullPreviewText by remember { mutableStateOf("") }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("dd MMM yyyy") }

    // Event Handling (Share / Copy)
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is ExportEvent.SharePrompt -> {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, event.prompt)
                    }
                    context.startActivity(Intent.createChooser(intent, "Share AI Prompt"))
                }
                is ExportEvent.CopyAndOpenChatGpt -> {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("IronLog Prompt", event.prompt))
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://chat.openai.com"))
                    context.startActivity(intent)
                }
                // ... CSV håndteres af ViewModel direkte via Intent
                else -> {}
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("AI Coach Studio", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                        }
                    },
                    actions = {
                        IconButton(onClick = { /* Settings */ }) {
                            Icon(Icons.Default.Settings, "Settings")
                        }
                    }
                )
                if (uiState.isLoading) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
        },
        bottomBar = {
            BottomExportActions(
                isLoading = uiState.isLoading,
                onShare = { viewModel.onSharePromptClicked() },
                onChatGpt = { viewModel.onOpenInChatGptClicked() },
                onCsv = { viewModel.onShareCsvClicked() }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 1. Output Mode & Period
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = uiState.config.outputMode == OutputMode.PROMPT,
                            onClick = { viewModel.setOutputMode(OutputMode.PROMPT) },
                            label = { Text("Prompt") }
                        )
                        FilterChip(
                            selected = uiState.config.outputMode == OutputMode.CSV,
                            onClick = { viewModel.setOutputMode(OutputMode.CSV) },
                            label = { Text("CSV") }
                        )
                    }

                    Text("Period", style = MaterialTheme.typography.labelMedium)
                    PeriodPresetsRow(uiState.config.dateRange) { start, end ->
                        viewModel.setCustomDateRange(start, end)
                    }
                }
            }

            // 2. Focus Selection
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Analysis Focus", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AiCoachingFocus.values()) { focus ->
                            FilterChip(
                                selected = uiState.config.focus == focus,
                                onClick = { viewModel.onFocusChanged(focus) },
                                label = { Text(focus.name) }
                            )
                        }
                    }
                }
            }

            // 3. Trend Exercises (Den nye ryddelige sektion)
            if (MetricType.STRENGTH_TREND in uiState.config.includedMetrics) {
                item {
                    TrendExerciseSection(
                        selectedIds = uiState.config.strengthTrendExerciseIds,
                        availableExercises = uiState.availableExercises,
                        onManageClick = { viewModel.toggleExercisePicker(true) },
                        onRemove = { viewModel.onExerciseToggled(it, false) }
                    )
                }
            }

            // 4. Advanced Options (Foldbart kort)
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
                        onMetricToggle = { viewModel.toggleMetric(it) }
                    )
                }
            }

            // 5. Token Count & Preview
            item {
                TokenAndPreviewSection(
                    tokenCount = uiState.tokenCount,
                    previewText = if (uiState.config.outputMode == OutputMode.PROMPT) uiState.generatedPrompt else uiState.generatedCsv,
                    onShowFull = {
                        fullPreviewText = it
                        showFullPrompt = true
                    }
                )
            }
        }
    }

    // --- BOTTOM SHEETS ---

    if (uiState.isExercisePickerVisible) {
        ExercisePickerSheet(
            uiState = uiState,
            onSearch = { viewModel.setSearchQuery(it) },
            onToggle = { id, selected -> viewModel.onExerciseToggled(id, selected) },
            onSelectActive = { viewModel.selectActiveExercises() },
            onClearAll = { viewModel.clearAllExercises() },
            onDismiss = { viewModel.toggleExercisePicker(false) }
        )
    }

    if (showFullPrompt) {
        FullPreviewSheet(
            title = if (uiState.config.outputMode == OutputMode.CSV) "Full CSV" else "Full AI Prompt",
            text = fullPreviewText,
            onDismiss = { showFullPrompt = false }
        )
    }
}

// ────────────────────────────────────────────────────────────────────────────────
// SUB-KOMPONENTER (Organiseret for læsbarhed)
// ────────────────────────────────────────────────────────────────────────────────

@Composable
private fun TrendExerciseSection(
    selectedIds: Set<Long>,
    availableExercises: List<ExerciseOption>,
    onManageClick: () -> Unit,
    onRemove: (Long) -> Unit
) {
    val selectedEx = availableExercises.filter { it.id in selectedIds }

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

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selectedIds.isEmpty()) {
                Text("All exercises included", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
            } else {
                selectedEx.take(3).forEach { ex ->
                    AssistChip(
                        onClick = { onRemove(ex.id) },
                        label = { Text(ex.name, maxLines = 1) },
                        trailingIcon = { Icon(Icons.Default.Close, null, Modifier.size(14.dp)) }
                    )
                }
                if (selectedEx.size > 3) {
                    TextButton(onClick = onManageClick) {
                        Text("+${selectedEx.size - 3} more", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExercisePickerSheet(
    uiState: AiExportUiState,
    onSearch: (String) -> Unit,
    onToggle: (Long, Boolean) -> Unit,
    onSelectActive: () -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 32.dp)) {
            OutlinedTextField(
                value = uiState.exerciseSearchQuery,
                onValueChange = onSearch,
                placeholder = { Text("Search exercises...") },
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = { Icon(Icons.Default.Search, null) },
                trailingIcon = {
                    if (uiState.exerciseSearchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearch("") }) { Icon(Icons.Default.Close, null) }
                    }
                }
            )

            Row(modifier = Modifier.padding(vertical = 12.dp)) {
                TextButton(onClick = onSelectActive) { Text("Select Active in Period") }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onClearAll) { Text("Clear All") }
            }

            val filtered = uiState.availableExercises.filter {
                it.name.contains(uiState.exerciseSearchQuery, ignoreCase = true)
            }

            LazyColumn(modifier = Modifier.weight(1f, fill = false).heightIn(max = 400.dp)) {
                items(filtered, key = { it.id }) { ex ->
                    val isSelected = ex.id in uiState.config.strengthTrendExerciseIds
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onToggle(ex.id, !isSelected) }.padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = isSelected, onCheckedChange = null)
                        Spacer(Modifier.width(12.dp))
                        Text(ex.name, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }

            Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
                Text("Done")
            }
        }
    }
}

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
            Text("Advanced Options (Metrics & Granularity)", style = MaterialTheme.typography.labelMedium)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdvancedOptionsContent(
    config: ExportConfig,
    onGranularityChange: (Granularity) -> Unit,
    onMetricToggle: (MetricType) -> Unit
) {
    Column(modifier = Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column {
            Text("Data Granularity", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Granularity.values().forEach { gran ->
                    FilterChip(
                        selected = config.granularity == gran,
                        onClick = { onGranularityChange(gran) },
                        label = { Text(gran.name) }
                    )
                }
            }
        }

        Column {
            Text("Include Metrics", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricType.values().forEach { metric ->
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

@Composable
private fun TokenAndPreviewSection(
    tokenCount: Int,
    previewText: String,
    onShowFull: (String) -> Unit
) {
    val tokenColor = when {
        tokenCount > 3500 -> MaterialTheme.colorScheme.error
        tokenCount > 2800 -> MaterialTheme.colorScheme.tertiary
        else -> Color(0xFF16A34A)
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "$tokenCount / 4000 tokens",
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.End,
            color = tokenColor,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                SelectionContainer {
                    Text(
                        text = previewText,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 100.dp, max = 200.dp),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        maxLines = 10,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TextButton(onClick = { onShowFull(previewText) }, modifier = Modifier.align(Alignment.End)) {
                    Text("Show full preview")
                }
            }
        }
    }
}

@Composable
private fun BottomExportActions(
    isLoading: Boolean,
    onShare: () -> Unit,
    onChatGpt: () -> Unit,
    onCsv: () -> Unit
) {
    Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 8.dp) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(onClick = onShare, enabled = !isLoading, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.Share, null); Spacer(Modifier.width(4.dp)); Text("Share")
            }
            Button(onClick = onChatGpt, enabled = !isLoading, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.OpenInBrowser, null); Spacer(Modifier.width(4.dp)); Text("ChatGPT")
            }
            IconButton(onClick = onCsv, enabled = !isLoading) {
                Icon(Icons.Default.FileDownload, null)
            }
        }
    }
}

@Composable
private fun PeriodPresetsRow(currentRange: Pair<LocalDate, LocalDate>?, onSelect: (LocalDate, LocalDate) -> Unit) {
    val presets = listOf(
        "7 dage" to (LocalDate.now().minusDays(7) to LocalDate.now()),
        "4 uger" to (LocalDate.now().minusWeeks(4) to LocalDate.now()),
        "12 uger" to (LocalDate.now().minusWeeks(12) to LocalDate.now()),
        "YTD" to (LocalDate.now().withDayOfYear(1) to LocalDate.now()),
    )
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(presets) { (label, range) ->
            FilterChip(
                selected = currentRange == range,
                onClick = { onSelect(range.first, range.second) },
                label = { Text(label) }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FullPreviewSheet(title: String, text: String, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().padding(16.dp).padding(bottom = 24.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            SelectionContainer {
                Text(
                    text = text,
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp
                )
            }
        }
    }
}