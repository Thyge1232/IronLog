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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.mymenuapp.ui.components.IronLogTextField
import com.example.mymenuapp.ui.components.CompactIndustrialTopBar
import com.example.mymenuapp.ui.components.FlowChipGroup
import com.example.mymenuapp.ui.components.IndustrialSectionCard
import com.example.mymenuapp.ui.components.IronLogFilterChip
import com.example.mymenuapp.ui.components.IronLogRemovableChip
import com.example.mymenuapp.ui.components.MetaBadges
import com.example.mymenuapp.ui.components.RowChevron
import com.example.mymenuapp.ui.components.ironLogAssistChipColors
import com.example.mymenuapp.ui.components.ironLogAssistChipOutlineColors
import com.example.mymenuapp.ui.theme.ChipMinHeight
import com.example.mymenuapp.ui.theme.ControlBorder
import com.example.mymenuapp.ui.theme.DataFontFamily
import com.example.mymenuapp.ui.theme.PrimaryActionHeight
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SheetPadding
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
    val snackbarHostState = remember { SnackbarHostState() }

    var showAdvanced by rememberSaveable { mutableStateOf(false) }
    var showFullPrompt by rememberSaveable { mutableStateOf(false) }
    var showCustomRange by rememberSaveable { mutableStateOf(false) }

    // A#2: undo- og info-snackbars fra ViewModel-events.
    // Sekventiel collect = ingen stacked snackbars.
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
                is ExportEvent.SharePrompt -> {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, event.prompt)
                    }
                    runCatching { context.startActivity(Intent.createChooser(send, "Share prompt")) }
                }
                is ExportEvent.CopyAndOpenChatGpt -> {
                    copyPromptToClipboard(context, event.prompt)
                    snackbarHostState.showSnackbar("Prompt copied — opening ChatGPT")
                    openExternalApp(context, "com.openai.chatgpt", "https://chat.openai.com/")
                }
                is ExportEvent.CopyAndOpenGemini -> {
                    copyPromptToClipboard(context, event.prompt)
                    snackbarHostState.showSnackbar("Prompt copied — opening Gemini")
                    openExternalApp(context, "com.google.android.apps.bard", "https://gemini.google.com/")
                }
            }
        }
    }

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
            }
        }
    ) { innerPadding ->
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

            // 2. Trend Exercises
            if (MetricType.Strength_Trend in uiState.config.includedMetrics) {
                item {
                    IndustrialSectionCard(title = "Trend Exercises") {
                        TrendExerciseSection(
                            selectedIds = uiState.config.strengthTrendExerciseIds,
                            availableExercises = uiState.availableExercises,
                            orphanNames = uiState.orphanExerciseNames,
                            onRemove = { id -> viewModel.onExerciseToggled(id, false) },
                            onAdd = { viewModel.toggleExercisePicker(true) }
                        )
                    }
                }
            }

            // 3. Advanced Options
            item {
                IndustrialSectionCard(
                    title = "Advanced Options",
                    onHeaderClick = { showAdvanced = !showAdvanced },
                    trailing = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // B#4: ingen dubleret opsummering når ekspanderet.
                            // A#8: ren status-tekst — ingen container, ingen chip-affordance,
                            // ingen clickable bounds. Chunking bevares via divider.
                            if (!showAdvanced) {
                                Text(
                                    text = uiState.config.locale.name.uppercase(),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                                VerticalDivider(
                                    modifier = Modifier.height(12.dp),
                                    thickness = 1.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                                Text(
                                    text = "${uiState.config.includedMetrics.size}/${METRIC_TYPES.size} metrics",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            RowChevron(expanded = showAdvanced)
                        }
                    }
                ) {
                    AnimatedVisibility(visible = showAdvanced) {
                        Column(modifier = Modifier.padding(top = 8.dp)) {
                            AdvancedOptionsContent(
                                config = uiState.config,
                                onGranularityChange = { viewModel.setGranularity(it) },
                                onMetricToggle = { metric -> viewModel.toggleMetric(metric) },
                                onLocaleChange = { viewModel.setLocale(it) }
                            )
                        }
                    }
                }
            }

            // 4. Prompt Preview & Export (Expand-knap ⤢ forankret direkte på IndustrialSectionCard headeren!)
            item {
                IndustrialSectionCard(
                    title = "Prompt Preview & Export",
                    trailing = {
                        IconButton(
                            onClick = { showFullPrompt = true },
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
                        onShowFull = { showFullPrompt = true },
                        onExportCsv = { viewModel.onShareCsvClicked() },
                        onChatGpt = { viewModel.onOpenInChatGptClicked() },
                        onGemini = { viewModel.onOpenInGeminiClicked() },
                        onRecordDestination = { viewModel.recordExportDestination(it) }
                    )
                }
            }
        }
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

    // FIX: Exercise picker blev aldrig renderet.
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

    // FIX: Privacy-gate uden UI gav døde knapper på first run.
    if (uiState.showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissPrivacyDialog() },
            title = { Text("AI Data Export", fontWeight = FontWeight.Bold) },
            text = { Text("The exported prompt contains your training data (weights, RPE, notes) and is copied to another app. Continue?") },
            confirmButton = {
                TextButton(onClick = { viewModel.acceptPrivacy() }) {
                    Text("CONTINUE", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissPrivacyDialog() }) { Text("CANCEL") }
            }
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
    val initFromMs =
        remember(initFrom, zone) { initFrom.atStartOfDay(zone).toInstant().toEpochMilli() }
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
    val rangeValid =
        fromLocal != null && toLocal != null && fromLocal.isBefore(toLocal) && !fromFuture && !toFuture
    val dayCount = if (fromLocal != null && toLocal != null && fromLocal.isBefore(toLocal))
        ChronoUnit.DAYS.between(fromLocal, toLocal).toInt() + 1 else 0

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SheetPadding)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                "Custom Date Range",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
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
// Efter
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(SecondaryActionHeight)
                ) { Text("CANCEL") }
                Button(
                    onClick = {
                        if (rangeValid && fromLocal != null && toLocal != null) onConfirm(
                            fromLocal,
                            toLocal
                        )
                    },
                    enabled = rangeValid,
                    modifier = Modifier
                        .weight(1f)
                        .height(SecondaryActionHeight)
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
private fun DateFieldRow(
    label: String,
    date: LocalDate?,
    formatter: DateTimeFormatter,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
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
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    date?.format(formatter) ?: "Select date",
                    style = MaterialTheme.typography.bodyMedium,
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


// Efter: AiExportScreen.kt
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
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
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        if (selectedIds.isEmpty()) {
            Text(
                "No exercises selected — click Add exercise to pick",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium
            )
        } else {
            chips.forEach { (id, name, isOrphan) ->
                IronLogRemovableChip(
                    label = name,
                    subLabel = if (isOrphan) "no data" else null,
                    onRemove = { onRemove(id) }
                )
            }
        }

        AssistChip(
            onClick = onAdd,
            leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp)) },
            label = { Text("Add exercise", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold) },
            colors = ironLogAssistChipOutlineColors(),
            border = BorderStroke(1.dp, ControlBorder),
            shape = RoundedCornerShape(50),
            modifier = Modifier.heightIn(min = ChipMinHeight)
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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SheetPadding)
                .padding(bottom = 16.dp),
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
                    Surface(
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
                            Icon(Icons.Default.Close, null)
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            // Quick‑actions med dynamisk tilstand og antals-label
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AssistChip(
                    onClick = onSelectActive,
                    enabled = activeLoggedCount > 0,
                    label = {
                        Text(if (activeLoggedCount > 0) "Select Logged ($activeLoggedCount)" else "Select Logged (0)")
                    },
                    colors = ironLogAssistChipColors()
                )
                AssistChip(
                    onClick = onClearAll,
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
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 148.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .heightIn(max = 400.dp) // FIX BUG-008: Sikker højde i stedet for fillMaxHeight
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
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp)
                        ) {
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

            Surface(
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
            ) {
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(PrimaryActionHeight)
                ) {
                    val doneCount = uiState.config.strengthTrendExerciseIds.size
                    Text(if (doneCount > 0) "Done · $doneCount" else "Done")
                }
            }
        }
    }
}


@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun AdvancedOptionsContent(
    config: ExportConfig,
    onGranularityChange: (Granularity) -> Unit,
    onMetricToggle: (MetricType) -> Unit,
    onLocaleChange: (PromptLocale) -> Unit
) {
    var showMetricHelpSheet by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.padding(horizontal = 4.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                "Response Language",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PromptLocale.entries.forEach { locale ->
                    val isSelected = config.locale == locale
                    IronLogFilterChip(
                        selected = isSelected,
                        onClick = { onLocaleChange(locale) },
                        leadingIcon = if (isSelected) {
                            { Icon(Icons.Default.Check, null, Modifier.size(16.dp)) }
                        } else null,
                        label = {
                            Text(
                                locale.name,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    )
                }
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)


        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                "Data Granularity",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GRANULARITIES.forEach { gran ->
                    val isSelected = config.granularity == gran
                    IronLogFilterChip(
                        selected = isSelected,
                        onClick = { onGranularityChange(gran) },
                        leadingIcon = if (isSelected) {
                            { Icon(Icons.Default.Check, null, Modifier.size(16.dp)) }
                        } else null,
                        label = {
                            Text(
                                gran.name,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    )
                }
            }

            val granularityHelp = when (config.granularity) {
                Granularity.Insight -> "Insight — weekly averages & high-level trends only (fewest tokens)"
                Granularity.Summary -> "Summary — grouped working sets per session (recommended)"
                Granularity.Raw -> "Raw — every single set logged with e1RM (highest detail)"
            }
            Text(
                text = granularityHelp,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)


        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Include Metrics",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                IconButton(
                    onClick = { showMetricHelpSheet = true },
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
            FlowChipGroup(
                items = METRIC_TYPES.toImmutableList(),
                selected = config.includedMetrics,
                onSelect = onMetricToggle,
                multiSelect = true,
                label = { metricLabel(it) }
            )
        }
    }

    // #ID 6: Metric Descriptions konverteret til M3 ModalBottomSheet med 56dp knap i tommelfingerzonen
    if (showMetricHelpSheet) {
        ModalBottomSheet(
            onDismissRequest = { showMetricHelpSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SheetPadding)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Metric Descriptions",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        text = "• Hard set = RPE ≥ ${HardSetConstants.RPE_THRESHOLD} (fixed threshold)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = { showMetricHelpSheet = false },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(PrimaryActionHeight),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text("Close", fontWeight = FontWeight.Bold)
                }
            }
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
    val primaryColor = MaterialTheme.colorScheme.primary
    val onSurfaceVariantColor = MaterialTheme.colorScheme.onSurfaceVariant
    val surfaceVariantColor = MaterialTheme.colorScheme.surfaceVariant
    val outlineVariantColor = MaterialTheme.colorScheme.outlineVariant
    val haptic = LocalHapticFeedback.current
    val isTruncated = previewText.length > 300

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        val annotatedPreview = remember(previewText, primaryColor, onSurfaceVariantColor) {
            val truncated = previewText.take(300) + if (isTruncated) "..." else ""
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

        Surface(
            onClick = onShowFull,
            shape = MaterialTheme.shapes.medium,
            color = surfaceVariantColor,
            border = BorderStroke(1.dp, outlineVariantColor),
            modifier = Modifier.fillMaxWidth().heightIn(min = 96.dp)
        ) {
            Text(
                text = annotatedPreview,
                modifier = Modifier.padding(12.dp),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                ),
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
            )
        }

        HorizontalDivider(thickness = 0.5.dp, color = outlineVariantColor)

        // 3. M3-farveintegrerede eksportknapper
        val primaryKey = lastUsedDestination ?: "gemini"
        val primaryLabel = when (primaryKey) {
            "csv" -> "CSV"
            "chatgpt" -> "ChatGPT"
            else -> "Gemini"
        }
// B#1: tekstlig begrundelse for den ene fremhævede knap.
        Text(
            text = "One-tap export: $primaryLabel (${if (lastUsedDestination == null) "default" else "last used"})",
            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = DataFontFamily),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ExportButton(
                primary = primaryKey == "csv",
                onClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); onRecordDestination("csv"); onExportCsv() },
                enabled = !isLoading,
                icon = Icons.Default.Download,
                label = "CSV",
                modifier = Modifier.weight(0.9f)
            )
            ExportButton(
                primary = primaryKey == "gemini",
                onClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); onRecordDestination("gemini"); onGemini() },
                enabled = !isLoading,
                icon = Icons.Default.AutoAwesome,
                label = "Gemini",
                modifier = Modifier.weight(1.1f)
            )
            ExportButton(
                primary = primaryKey == "chatgpt",
                onClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); onRecordDestination("chatgpt"); onChatGpt() },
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
    onCustomClick: () -> Unit,
    onSelect: (LocalDate, LocalDate) -> Unit
) {
    val today = remember { LocalDate.now() }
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
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = DataFontFamily),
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
        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier.height(PrimaryActionHeight),
            shape = MaterialTheme.shapes.medium,
            contentPadding = PaddingValues(horizontal = 8.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        ) {
            Icon(icon, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier.height(PrimaryActionHeight),
            shape = MaterialTheme.shapes.medium,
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
