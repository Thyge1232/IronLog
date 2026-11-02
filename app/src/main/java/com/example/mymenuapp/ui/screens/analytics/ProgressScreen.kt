package com.example.mymenuapp.ui.screens.analytics

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Pencil
import com.composables.icons.lucide.TrendingUp
import com.example.mymenuapp.ui.components.EmptyStateCompact
import com.example.mymenuapp.ui.components.IronLogRootHeader
import com.example.mymenuapp.ui.components.IronLogSnackbarHost
import com.example.mymenuapp.ui.components.IronLogTertiaryButton
import com.example.mymenuapp.ui.components.LocalBottomBarPadding
import com.example.mymenuapp.ui.components.PeriodChips
import com.example.mymenuapp.ui.components.ProgressSkeleton
import com.example.mymenuapp.ui.components.formatWeight
import com.example.mymenuapp.ui.theme.CardHairline
import com.example.mymenuapp.ui.theme.CardShadowElevation
import com.example.mymenuapp.ui.theme.LocalIsDarkTheme
import com.example.mymenuapp.ui.theme.PillShape
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SignalRole
import com.example.mymenuapp.ui.theme.ironLogScaleIndependentFloor
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.util.Locale

@Composable
fun ProgressScreen(
    onNavigateToAiExport: (fromDate: LocalDate, toDate: LocalDate, exerciseIds: List<Long>) -> Unit =
        { _, _, _ -> },
    onOpenSettings: () -> Unit = {},
    onNavigateToLog: () -> Unit = {},
    viewModel: AnalyticsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) {
        viewModel.refreshToday()
        onPauseOrDispose { }
    }

    ProgressContent(
        uiState = uiState,
        onSelectPeriod = { viewModel.onEvent(AnalyticsEvent.SelectPeriod(it)) },
        onNavigateToAiExport = onNavigateToAiExport,
        onOpenSettings = onOpenSettings,
        onNavigateToLog = onNavigateToLog,
        onKeyLiftPickerVisibilityChange = viewModel::toggleKeyLiftPicker,
        onToggleKeyLiftPinned = viewModel::toggleKeyLiftPinned,
        onOpenBodyweightSheet = viewModel::openBodyweightSheet,
        onBodyweightDateChange = viewModel::moveBodyweightDate,
        onDismissBodyweightSheet = viewModel::dismissBodyweightSheet,
        onLogBodyweight = viewModel::logBodyweight,
        onRetry = viewModel::retryLoad,
        onToggleRelativeStrength = viewModel::setRelativeStrength,
        onOpenExerciseDetail = viewModel::openExerciseDetail,
        onDismissExerciseDetail = viewModel::dismissExerciseDetail,
        onConsumeBodyweightConfirmation = viewModel::consumeBodyweightConfirmation
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProgressContent(
    uiState: AnalyticsUiState,
    onSelectPeriod: (ChartPeriod) -> Unit,
    onNavigateToAiExport: (fromDate: LocalDate, toDate: LocalDate, exerciseIds: List<Long>) -> Unit,
    onOpenSettings: () -> Unit = {},
    onNavigateToLog: () -> Unit = {},
    onKeyLiftPickerVisibilityChange: (Boolean) -> Unit = {},
    onToggleKeyLiftPinned: (Long, Boolean) -> Unit = { _, _ -> },
    onOpenBodyweightSheet: () -> Unit = {},
    onBodyweightDateChange: (Int) -> Unit = {},
    onDismissBodyweightSheet: () -> Unit = {},
    onLogBodyweight: (Double) -> Unit = {},
    onRetry: () -> Unit = {},
    onToggleRelativeStrength: (Boolean) -> Unit = {},
    onOpenExerciseDetail: (Long, String) -> Unit = { _, _ -> },
    onDismissExerciseDetail: () -> Unit = {},
    onConsumeBodyweightConfirmation: () -> Unit = {}
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val confirmation = uiState.bodyweightConfirmation
    LaunchedEffect(confirmation) {
        if (confirmation != null) {
            snackbarHostState.showSnackbar(confirmation)
            onConsumeBodyweightConfirmation()
        }
    }
    val hasProgressData = uiState.keyLifts.any { it.topSet != null } ||
        uiState.recentPrs.isNotEmpty() ||
        (uiState.hardSets ?: 0) > 0 ||
        uiState.frequency?.hasData == true ||
        uiState.relativeStrength.weighInY.isNotEmpty()
    // Captions name the chip's calendar span, so 6M/1Y never read as 26/52 weeks (K4-01).
    val periodSpan = chartPeriodSpanLabel(uiState.selectedPeriod)
    var showSkeleton by remember { mutableStateOf(false) }
    LaunchedEffect(uiState.isLoading, hasProgressData) {
        if (uiState.isLoading && !hasProgressData) {
            delay(300L)
            showSkeleton = true
        } else {
            showSkeleton = false
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { IronLogSnackbarHost(snackbarHostState) },
        topBar = {
            Column {
                IronLogRootHeader(
                    title = "Progress",
                    onOpenSettings = onOpenSettings
                )
                // En linje under topbaren skubber ikke listen som den gamle "Refreshing"-række (UI-013).
                AnimatedVisibility(
                    visible = uiState.isLoading,
                    enter = fadeIn(animationSpec = tween(150)),
                    exit = fadeOut(animationSpec = tween(150))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics(mergeDescendants = true) {
                                contentDescription = "Refreshing progress"
                            }
                    ) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }
    ) { innerPadding ->
        when {
            uiState.isLoading && !hasProgressData -> {
                if (showSkeleton) {
                    ProgressSkeleton(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    )
                }
            }

            !hasProgressData -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                PeriodChips(
                    items = ChartPeriod.entries,
                    selected = uiState.selectedPeriod,
                    onSelect = onSelectPeriod,
                    label = { it.label },
                    modifier = Modifier.padding(horizontal = ScreenPadding)
                )
                if (uiState.loadFailed) {
                    EmptyStateCompact(
                        title = "Could not load progress",
                        subtitle = "Your training is still saved. Try again.",
                        icon = Icons.Default.ErrorOutline,
                        actionLabel = "Retry",
                        onAction = onRetry,
                        role = SignalRole.DANGER,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                } else {
                    // Logged sets exist, just none in this window: say so instead of "No progress yet".
                    EmptyStateCompact(
                        title = if (uiState.hasHistory) "Nothing in this period" else "No progress yet",
                        subtitle = if (uiState.hasHistory) {
                            "Pick a longer period to see earlier training."
                        } else {
                            "Log a workout and your key lifts and records show up here."
                        },
                        icon = Lucide.TrendingUp,
                        actionLabel = "Log a workout",
                        onAction = onNavigateToLog,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                    // Uden historik har coachen ingen data at læse: kun de to rigtige handlinger (UX-027).
                    if (uiState.hasHistory) {
                        CoachCta(
                            period = uiState.selectedPeriod,
                            today = uiState.today,
                            exerciseIds = emptyList(),
                            onNavigateToAiExport = onNavigateToAiExport,
                            modifier = Modifier
                                .padding(horizontal = ScreenPadding)
                                .padding(bottom = 8.dp)
                        )
                    }
                    // A weigh-in is progress too, and the KPI tile is not on screen while empty.
                    IronLogTertiaryButton(
                        text = "Log bodyweight",
                        onClick = onOpenBodyweightSheet,
                        height = SecondaryActionHeight,
                        shape = PillShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = ScreenPadding)
                            .padding(bottom = ScreenPadding + LocalBottomBarPadding.current)
                    )
                }
            }

            else -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(
                    start = ScreenPadding,
                    end = ScreenPadding,
                    bottom = ScreenPadding + LocalBottomBarPadding.current
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "period_chips") {
                    PeriodChips(
                        items = ChartPeriod.entries,
                        selected = uiState.selectedPeriod,
                        onSelect = onSelectPeriod,
                        label = { it.label }
                    )
                }
                item(key = "key_lifts") {
                    KeyLiftsCard(
                        rows = uiState.keyLifts,
                        span = periodSpan,
                        isRelativeStrength = uiState.isRelativeStrength,
                        bodyweightKg = uiState.relativeStrength.latestWeighInKg?.toDouble(),
                        onToggleRelativeStrength = onToggleRelativeStrength,
                        onEditKeyLifts = { onKeyLiftPickerVisibilityChange(true) },
                        onOpenDetail = onOpenExerciseDetail,
                        onOpenBodyweightSheet = onOpenBodyweightSheet
                    )
                }
                item(key = "records") {
                    PersonalRecordsCard(
                        prs = uiState.recentPrs,
                        span = periodSpan,
                        onOpenDetail = onOpenExerciseDetail
                    )
                }
                item(key = "whole_body_stats") {
                    WholeBodyStats(
                        frequency = uiState.frequency,
                        relativeStrength = uiState.relativeStrength,
                        hardSets = uiState.hardSets,
                        span = periodSpan,
                        onOpenBodyweightSheet = onOpenBodyweightSheet
                    )
                }
                item(key = "coach_cta") {
                    CoachCta(
                        period = uiState.selectedPeriod,
                        today = uiState.today,
                        exerciseIds = uiState.keyLifts.map { it.exerciseId },
                        onNavigateToAiExport = onNavigateToAiExport
                    )
                }
            }
        }
        if (uiState.isKeyLiftPickerVisible) {
            KeyLiftPickerSheet(
                exercises = uiState.availableExercises,
                pinnedIds = uiState.pinnedKeyLiftIds,
                onTogglePinned = onToggleKeyLiftPinned,
                onDismiss = { onKeyLiftPickerVisibilityChange(false) }
            )
        }
        uiState.exerciseDetail?.let { detail ->
            ExerciseDetailSheet(
                detail = detail,
                span = periodSpan,
                isRelativeStrength = uiState.isRelativeStrength,
                bodyweightKg = uiState.relativeStrength.latestWeighInKg?.toDouble(),
                relativeSeries = uiState.keyLifts
                    .firstOrNull { it.exerciseId == detail.exerciseId }
                    ?.relativeTrend
                    ?.series,
                onDismiss = onDismissExerciseDetail
            )
        }
        uiState.bodyweightSheet?.let { sheet ->
            LogBodyweightSheet(
                date = sheet.date,
                today = uiState.today,
                existingKg = sheet.existingKg,
                latestKg = sheet.latestKg,
                isResolving = sheet.isResolving,
                onDateChange = onBodyweightDateChange,
                onDismiss = onDismissBodyweightSheet,
                onSave = onLogBodyweight
            )
        }
    }
}

@Composable
internal fun ProgressCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = if (LocalIsDarkTheme.current ?: isSystemInDarkTheme()) {
            null
        } else {
            BorderStroke(1.dp, CardHairline)
        },
        shadowElevation = CardShadowElevation
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

@Composable
internal fun SectionHeader(title: String, caption: String, modifier: Modifier = Modifier) {
    // Over standardtekst deler titel og caption ikke plads: caption klippedes ved 1,3 (B10-16).
    if (LocalDensity.current.fontScale > 1f) {
        Column(modifier = modifier.fillMaxWidth()) {
            SectionTitle(title)
            SectionCaption(
                caption = caption,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    } else {
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            SectionTitle(title = title, modifier = Modifier.alignByBaseline())
            SectionCaption(caption = caption, modifier = Modifier.alignByBaseline())
        }
    }
}

@Composable
private fun SectionTitle(title: String, modifier: Modifier = Modifier) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight(650),
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.semantics { heading() }
    )
}

@Composable
private fun SectionCaption(caption: String, modifier: Modifier = Modifier) {
    Text(
        text = caption,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 3,
        modifier = modifier
    )
}

@Composable
private fun KeyLiftsCard(
    rows: List<KeyLiftRow>,
    span: String,
    isRelativeStrength: Boolean,
    bodyweightKg: Double?,
    onToggleRelativeStrength: (Boolean) -> Unit,
    onEditKeyLifts: () -> Unit,
    onOpenDetail: (Long, String) -> Unit,
    onOpenBodyweightSheet: () -> Unit
) {
    ProgressCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    SectionTitle(title = "Key lifts")
                    SectionCaption(
                        // e1RM uden RPE antager RPE 8 (OneRMCalculator:18); sig det på fladen (LOGIC-028).
                        caption = if (isRelativeStrength) {
                            "relative strength (no RPE = 8) · change over $span"
                        } else {
                            "e1RM (no RPE = 8) · change over $span"
                        },
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                if (bodyweightKg != null && bodyweightKg > 0.0) {
                    Spacer(modifier = Modifier.width(8.dp))
                    KeyLiftUnitToggle(
                        isRelativeStrength = isRelativeStrength,
                        onToggle = onToggleRelativeStrength
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                IronLogTertiaryButton(
                    onClick = onEditKeyLifts,
                    height = SecondaryActionHeight,
                    shape = PillShape,
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    Icon(
                        imageVector = Lucide.Pencil,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Edit",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight(650)
                    )
                }
            }
            if (rows.isEmpty()) {
                EmptySectionText("No key lifts yet")
            } else {
                rows.forEach { row ->
                    KeyLiftRowItem(
                        row = row,
                        isRelativeStrength = isRelativeStrength,
                        onClick = { onOpenDetail(row.exerciseId, row.exerciseName) },
                        onOpenBodyweightSheet = onOpenBodyweightSheet
                    )
                }
            }
        }
    }
}

/** kg/×BW som én segmenteret kontrol: valgt-tilstand og 48 dp trykflade pr. halvdel (A11Y-007). */
@Composable
private fun KeyLiftUnitToggle(
    isRelativeStrength: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .background(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = PillShape
            )
            // design-rules:allow GRID-4dp — segmented pill inner track inset (2dp)
            .padding(2.dp)
            .selectableGroup(),
        // design-rules:allow GRID-4dp — segmented pill inner option gap (2dp)
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        UnitToggleSegment(
            label = "kg",
            selected = !isRelativeStrength,
            onClick = { onToggle(false) }
        )
        UnitToggleSegment(
            label = "×BW",
            selected = isRelativeStrength,
            onClick = { onToggle(true) }
        )
    }
}

@Composable
private fun UnitToggleSegment(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            // Semantik uden på 48 dp-fladen, så både trykflade og TalkBack ser hele målet (A11Y-007).
            .clip(PillShape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .background(
                color = if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent
            )
            .minimumInteractiveComponentSize()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight(650) else FontWeight(500),
            color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun KeyLiftRowItem(
    row: KeyLiftRow,
    isRelativeStrength: Boolean = false,
    onClick: () -> Unit,
    onOpenBodyweightSheet: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .semantics(mergeDescendants = true) {}
            .clickable(role = Role.Button, onClickLabel = "Open ${row.exerciseName} details", onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = row.exerciseName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight(650),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (row.isPr) RecordBadge()
            }
            Text(
                // #14/#47: sættet er periodens færreste reps, ikke den viste e1RM; navngiv det (LOGIC-006).
                text = row.topSet?.let { "best ${it.reps}-rep set · ${formatWeight(it.weightKg)}\u00A0kg" }
                    ?: "No 1\u201312 rep set in period",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                // Two lines: at 1.3× and up the weight wraps instead of being clipped off.
                maxLines = 2
            )
        }
        if (isRelativeStrength) {
            val relTrend = row.relativeTrend
            if (relativeRowState(row) == RelativeRowState.LOADED) {
                E1rmSparkline(
                    series = relTrend.series,
                    isRelativeStrength = true,
                    modifier = Modifier.width(96.dp).height(32.dp)
                )
                Column(
                    modifier = Modifier.widthIn(min = 72.dp).heightIn(min = 40.dp),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val maxValueSize = MaterialTheme.typography.titleLarge.fontSize
                    val minValueSize = ironLogScaleIndependentFloor(14f, maxValueSize)
                    Text(
                        text = relTrend.latest?.let { String.format(Locale.US, "%.2f×BW", animatedCountUp(it)) } ?: "—",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight(650),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        autoSize = TextAutoSize.StepBased(
                            minFontSize = minValueSize,
                            maxFontSize = maxValueSize
                        ),
                        modifier = Modifier.semantics {
                            contentDescription = relTrend.latest?.let { String.format(Locale.US, "%.2f×BW", it) } ?: "—"
                        }
                    )
                    relTrend.delta?.let { delta ->
                        Text(
                            text = String.format(Locale.US, "%+.2f×BW", delta),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight(650),
                            color = if (delta > 0f) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1
                        )
                    }
                }
            } else if (relativeRowState(row) == RelativeRowState.MISSING_BODYWEIGHT) {
                Text(
                    text = "Log bodyweight to see",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight(650),
                    maxLines = 2,
                    textAlign = TextAlign.End,
                    modifier = Modifier
                        .clickable(
                            role = Role.Button,
                            onClickLabel = "Log bodyweight",
                            onClick = onOpenBodyweightSheet
                        )
                        .minimumInteractiveComponentSize()
                        .padding(4.dp)
                )
            } else {
                // Ingen sæt i perioden: samme "—" som kg-kolonnen, ikke en opfordring til vejning (LOGIC-021).
                EmptyTrendValue(row.exerciseName)
            }
        } else {
            val trend = row.trend
            if (trend.series.isNotEmpty()) {
                E1rmSparkline(
                    series = trend.series,
                    modifier = Modifier.width(96.dp).height(32.dp)
                )
                Column(
                    modifier = Modifier.widthIn(min = 72.dp).heightIn(min = 40.dp),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row {
                        val maxValueSize = MaterialTheme.typography.titleLarge.fontSize
                        val minValueSize = ironLogScaleIndependentFloor(14f, maxValueSize)
                        Text(
                            text = trend.latest?.let { formatE1rm(animatedCountUp(it)) } ?: "—",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight(650),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            autoSize = TextAutoSize.StepBased(
                                minFontSize = minValueSize,
                                maxFontSize = maxValueSize
                            ),
                            modifier = Modifier.alignByBaseline().semantics {
                                contentDescription = trend.latest?.let { formatE1rm(it) } ?: "—"
                            }
                        )
                        Text(
                            text = "\u00A0kg",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight(500),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier.alignByBaseline()
                        )
                    }
                    trend.delta?.let { delta ->
                        Text(
                            text = formatDeltaE1rmKg(delta),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight(650),
                            color = if (deltaSignalRole(delta) == SignalRole.SUCCESS) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1
                        )
                    }
                }
            } else {
                EmptyTrendValue(row.exerciseName)
            }
        }
    }
}

/** Tom trendkolonne: en tankestreg, aldrig et nul (R7:LOGIC-007). */
@Composable
private fun EmptyTrendValue(exerciseName: String) {
    Column(
        modifier = Modifier.widthIn(min = 72.dp),
        horizontalAlignment = Alignment.End
    ) {
        Text(
            text = "—",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight(650),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            modifier = Modifier.semantics {
                contentDescription = "No e1RM for $exerciseName"
            }
        )
    }
}
