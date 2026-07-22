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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mymenuapp.ui.components.CompactIndustrialTopBar
import java.time.LocalDate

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

    var showAdvanced by rememberSaveable { mutableStateOf(false) }
    var showFullPrompt by rememberSaveable { mutableStateOf(false) }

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
                is ExportEvent.CopyAndOpenGemini -> { // ✅ Håndtering af Gemini deep-link
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("IronLog Prompt", event.prompt))
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://gemini.google.com")).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                }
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
            BottomExportActions(
                isLoading = uiState.isLoading,
                onShare = { viewModel.onSharePromptClicked() },
                onChatGpt = { viewModel.onOpenInChatGptClicked() },
                onGemini = { viewModel.onOpenInGeminiClicked() }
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
                    Text("Period", style = MaterialTheme.typography.labelMedium)
                    PeriodPresetsRow(uiState.config.dateRange) { start, end ->
                        viewModel.setCustomDateRange(start, end)
                    }
                }
            }


            // 3. Trend Exercises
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
                TokenAndPreviewSection(
                    tokenCount = uiState.tokenCount,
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
}

// ────────────────────────────────────────────────────────────────────────────────
// SUB-KOMPONENTER
// ────────────────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TrendExerciseSection(
    selectedIds: Set<Long>,
    availableExercises: List<ExerciseOption>,
    onManageClick: () -> Unit,
    onRemove: (Long) -> Unit
) {
    val selectedEx = remember(availableExercises, selectedIds) {
        availableExercises.filter { it.id in selectedIds }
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
                selectedEx.forEach { ex ->
                    AssistChip(
                        onClick = { onRemove(ex.id) },
                        label = { Text(ex.name) },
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
                            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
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
                containerColor = MaterialTheme.colorScheme.tertiaryContainer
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

@Composable
private fun TokenAndPreviewSection(
    tokenCount: Int,
    previewText: String,
    onShowFull: () -> Unit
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
}

@Composable
private fun BottomExportActions(
    isLoading: Boolean,
    onShare: () -> Unit,
    onChatGpt: () -> Unit,
    onGemini: () -> Unit
) {
    Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 8.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onShare,
                enabled = !isLoading,
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Share, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Share", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
            Button(
                onClick = onGemini,
                enabled = !isLoading,
                modifier = Modifier
                    .weight(1.2f)
                    .height(52.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
            ) {
                Icon(Icons.Default.AutoAwesome, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Gemini", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
            }
            Button(
                onClick = onChatGpt,
                enabled = !isLoading,
                modifier = Modifier
                    .weight(1.2f)
                    .height(52.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.OpenInBrowser, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("ChatGPT", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun PeriodPresetsRow(currentRange: Pair<LocalDate, LocalDate>?, onSelect: (LocalDate, LocalDate) -> Unit) {
    val today = LocalDate.now()
    val presets = remember(today) {
        listOf(
            "7 days" to (today.minusDays(7) to today),
            "4 weeks" to (today.minusWeeks(4) to today),
            "12 weeks" to (today.minusWeeks(12) to today),
            "YTD" to (today.withDayOfYear(1) to today),
        )
    }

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