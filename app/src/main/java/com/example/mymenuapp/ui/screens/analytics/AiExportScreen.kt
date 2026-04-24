package com.example.mymenuapp.ui.screens.analytics

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiExportScreen(
    onBack: () -> Unit,
    viewModel: AiExportViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Events opsamles her (ren MVI)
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
                is ExportEvent.ShareCsv -> {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/csv"
                        putExtra(Intent.EXTRA_TEXT, event.csvContent)
                        putExtra(Intent.EXTRA_SUBJECT, "IronLog Export ${LocalDate.now()}")
                    }
                    context.startActivity(Intent.createChooser(intent, "Export CSV"))
                }
            }
        }
    }

    // Dato‑pickere og deres state forbliver uændret …
    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("dd MMM yyyy") }


    if (uiState.showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissPrivacyDialog() },
            title = { Text("Privacy Notice") },
            text = {
                Text("Your training data will be sent to an external AI service. Do you want to continue?")
            },
            confirmButton = {
                TextButton(onClick = { viewModel.acceptPrivacy() }) {
                    Text("Accept")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissPrivacyDialog() }) {
                    Text("Cancel")
                }
            }
        )
    }

    // 🆕 START DATE PICKER
    if (showStartPicker) {
        val currentStart = uiState.config.dateRange?.first ?: LocalDate.now().minusWeeks(4)
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = currentStart.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    val selected = Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneId.systemDefault()).toLocalDate()
                    val end = uiState.config.dateRange?.second ?: LocalDate.now()
                    return !selected.isAfter(end)
                }
            }
        )
        DatePickerDialog(
            onDismissRequest = { showStartPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        val selected = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
                        val end = uiState.config.dateRange?.second ?: LocalDate.now()
                        viewModel.setCustomDateRange(selected, end)
                    }
                    showStartPicker = false
                }) { Text("Vælg") }
            },
            dismissButton = {
                TextButton(onClick = { showStartPicker = false }) { Text("Annuller") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    // 🆕 END DATE PICKER
    if (showEndPicker) {
        val currentEnd = uiState.config.dateRange?.second ?: LocalDate.now()
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = currentEnd.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    val selected = Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneId.systemDefault()).toLocalDate()
                    val start = uiState.config.dateRange?.first ?: LocalDate.now().minusWeeks(4)
                    return !selected.isBefore(start)
                }
            }
        )
        DatePickerDialog(
            onDismissRequest = { showEndPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        val selected = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
                        val start = uiState.config.dateRange?.first ?: LocalDate.now().minusWeeks(4)
                        viewModel.setCustomDateRange(start, selected)
                    }
                    showEndPicker = false
                }) { Text("Vælg") }
            },
            dismissButton = {
                TextButton(onClick = { showEndPicker = false }) { Text("Annuller") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    var showFullPrompt by rememberSaveable { mutableStateOf(false) }
    var fullPreviewText by remember { mutableStateOf("") }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Text(
                        text = "AI Coach Studio",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { /* Settings */ }) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                }
                // Loading‑indikator
                if (uiState.isLoading) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.onSharePromptClicked() },
                        enabled = !uiState.isLoading,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Share, null)
                        Spacer(Modifier.width(4.dp))
                        Text("Share")
                    }
                    Button(
                        onClick = { viewModel.onOpenInChatGptClicked() },
                        enabled = !uiState.isLoading,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.OpenInBrowser, null)
                        Spacer(Modifier.width(4.dp))
                        Text("ChatGPT")
                    }
                    IconButton(
                        onClick = { viewModel.onShareCsvClicked() },
                        enabled = !uiState.isLoading
                    ) {
                        Icon(Icons.Default.FileDownload, null)
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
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
            }

            item {
                Text("Period", style = MaterialTheme.typography.labelMedium)

                val presets = listOf(
                    "7 dage" to (LocalDate.now().minusDays(7) to LocalDate.now()),
                    "4 uger" to (LocalDate.now().minusWeeks(4) to LocalDate.now()),
                    "8 uger" to (LocalDate.now().minusWeeks(8) to LocalDate.now()),
                    "12 uger" to (LocalDate.now().minusWeeks(12) to LocalDate.now()),
                    "26 uger" to (LocalDate.now().minusWeeks(26) to LocalDate.now()),
                    "YTD" to (LocalDate.now().withDayOfYear(1) to LocalDate.now()),
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    items(presets) { (label, range) ->
                        val isSelected = uiState.config.dateRange == range
                        FilterChip(
                            selected = isSelected,
                            onClick = { viewModel.setCustomDateRange(range.first, range.second) },
                            label = { Text(label) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val start = uiState.config.dateRange?.first ?: LocalDate.now().minusWeeks(4)
                    val end = uiState.config.dateRange?.second ?: LocalDate.now()

                    OutlinedButton(
                        onClick = { showStartPicker = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(start.format(dateFormatter))
                    }
                    Text("→", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedButton(
                        onClick = { showEndPicker = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(end.format(dateFormatter))
                    }
                }
            }

            item {
                Text("Focus", style = MaterialTheme.typography.labelMedium)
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

            item {
                Text("Granularity", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(Granularity.values()) { gran ->
                        FilterChip(
                            selected = uiState.config.granularity == gran,
                            onClick = { viewModel.setGranularity(gran) },
                            label = { Text(gran.name) }
                        )
                    }
                }
            }

            item {
                Text("Include", style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MetricType.values().forEach { metric ->
                        val isSelected = metric in uiState.config.includedMetrics
                        FilterChip(
                            selected = isSelected,
                            onClick = { viewModel.toggleMetric(metric) },
                            label = { Text(metric.name) }
                        )
                    }
                }
            }

            item {
                val tokenColor = when {
                    uiState.tokenCount > 3500 -> MaterialTheme.colorScheme.error
                    uiState.tokenCount > 2800 -> MaterialTheme.colorScheme.tertiary
                    else -> Color(0xFF16A34A)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        "${uiState.tokenCount} / 4000 tokens",
                        color = tokenColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // ═══════════ PREVIEW KORT (med fuld‑visning i BottomSheet) ═══════════
            item {
                val previewText = if (uiState.config.outputMode == OutputMode.PROMPT)
                    uiState.generatedPrompt
                else
                    uiState.generatedCsv

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        SelectionContainer {
                            Text(
                                text = previewText,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 100.dp, max = 200.dp),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                                maxLines = 12,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (previewText.lines().size > 12) {
                            Spacer(modifier = Modifier.height(4.dp))
                            TextButton(onClick = {
                                fullPreviewText = previewText   // snapshot for at undgå race
                                showFullPrompt = true
                            }) {
                                Text(
                                    "Show full ${
                                        if (uiState.config.outputMode == OutputMode.CSV) "CSV" else "prompt"
                                    }"
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // ═══════════ Fuld preview i ModalBottomSheet ═══════════
    if (showFullPrompt) {
        ModalBottomSheet(
            onDismissRequest = { showFullPrompt = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 200.dp, max = 500.dp)
                    .padding(horizontal = 16.dp, vertical = 24.dp)
            ) {
                Text(
                    "Full Prompt",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                SelectionContainer {
                    Text(
                        text = fullPreviewText,
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        lineHeight = 14.sp
                    )
                }
                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = { showFullPrompt = false },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Close")
                }
            }
        }
    }
}