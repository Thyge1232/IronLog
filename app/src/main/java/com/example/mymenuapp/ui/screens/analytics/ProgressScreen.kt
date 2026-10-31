package com.example.mymenuapp.ui.screens.analytics

import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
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
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.TrendingUp
import com.example.mymenuapp.domain.HardSetConstants
import com.example.mymenuapp.domain.RelativeStrengthTrend
import com.example.mymenuapp.domain.TrainingFrequency
import com.example.mymenuapp.ui.theme.motionEnabled
import com.example.mymenuapp.ui.components.EmptyStateCompact
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IronLogRootHeader
import com.example.mymenuapp.ui.components.IronLogSnackbarHost
import com.example.mymenuapp.ui.components.IronLogTertiaryButton
import com.example.mymenuapp.ui.components.LocalBottomBarPadding
import com.example.mymenuapp.ui.components.PeriodChips
import com.example.mymenuapp.ui.components.ProgressSkeleton
import com.example.mymenuapp.ui.components.formatComputedKg
import com.example.mymenuapp.ui.components.formatRpe
import com.example.mymenuapp.ui.components.formatSignedKg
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
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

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
            IronLogRootHeader(
                title = "Progress",
                onOpenSettings = onOpenSettings
            )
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
                    CoachCta(
                        period = uiState.selectedPeriod,
                        today = uiState.today,
                        exerciseIds = emptyList(),
                        onNavigateToAiExport = onNavigateToAiExport,
                        modifier = Modifier
                            .padding(horizontal = ScreenPadding)
                            .padding(bottom = 8.dp)
                    )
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
                if (uiState.isLoading) {
                    item(key = "refreshing_indicator") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics { contentDescription = "Refreshing progress" },
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                            Text(
                                text = "Refreshing",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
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
private fun ProgressCard(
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
private fun SectionHeader(title: String, caption: String, modifier: Modifier = Modifier) {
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
        maxLines = 2,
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
                        caption = if (isRelativeStrength) "relative strength · change over $span" else "e1RM · change over $span",
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                if (bodyweightKg != null && bodyweightKg > 0.0) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Row(
                        modifier = Modifier
                            .background(
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = PillShape
                            )
                            // design-rules:allow GRID-4dp — segmented pill inner track inset (2dp)
                            .padding(2.dp),
                        // design-rules:allow GRID-4dp — segmented pill inner option gap (2dp)
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .background(
                                    color = if (!isRelativeStrength) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
                                    shape = PillShape
                                )
                                .clickable { onToggleRelativeStrength(false) }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "kg",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (!isRelativeStrength) FontWeight(650) else FontWeight(500),
                                color = if (!isRelativeStrength) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Box(
                            modifier = Modifier
                                .background(
                                    color = if (isRelativeStrength) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
                                    shape = PillShape
                                )
                                .clickable { onToggleRelativeStrength(true) }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "×BW",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isRelativeStrength) FontWeight(650) else FontWeight(500),
                                color = if (isRelativeStrength) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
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
                text = row.topSet?.let { "top set ${formatWeight(it.weightKg)}\u00A0kg × ${it.reps}" }
                    ?: "No top set in period",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
        if (isRelativeStrength) {
            val relTrend = row.relativeTrend
            if (relTrend.series.isNotEmpty()) {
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
                            text = String.format(Locale.US, "%+.2f×", delta),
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
            } else {
                Text(
                    text = "Log bodyweight to see",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight(650),
                    maxLines = 2,
                    textAlign = TextAlign.End,
                    modifier = Modifier
                        .clickable(onClick = onOpenBodyweightSheet)
                        .padding(4.dp)
                )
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
                            text = formatDeltaKg(delta),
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
                            contentDescription = "No e1RM for ${row.exerciseName}"
                        }
                    )
                }
            }
        }
    }
}

/** Aktie-stil trend-afgørelse (#108): sand hvis serien har ≥ 2 punkter og slutter ≥ starten.
 *  Styrer slutpunktet; linje og fyld farves pr. side af startlinjen (#110). */
internal fun sparklineIsGain(series: List<Float>): Boolean =
    series.size >= 2 && series.last() >= series.first()

/** Startværdi for tal-optælling: første visning tæller fra 0, senere fra forrige værdi. */
internal fun countUpStart(previousTarget: Float?): Float = previousTarget ?: 0f

/** Afgør om en sparkline skal tegnes ind: kun når serien ikke allerede er tegnet. */
internal fun sparklineShouldAnimate(playedHash: Int?, seriesHash: Int): Boolean = playedHash != seriesHash

/** Tæller op til [target] (~400 ms); første gang fra 0, ved ændring fra forrige værdi. */
@Composable
internal fun animatedCountUp(target: Float): Float {
    if (!motionEnabled()) return target
    var previous by rememberSaveable { mutableStateOf<Float?>(null) }
    val anim = remember { Animatable(countUpStart(previous)) }
    LaunchedEffect(target) {
        previous = target
        anim.animateTo(target, tween(400, easing = FastOutSlowInEasing))
    }
    return anim.value
}

@Composable
internal fun E1rmSparkline(
    series: List<Float>,
    modifier: Modifier = Modifier,
    isRelativeStrength: Boolean = false
) {
    if (series.isEmpty()) return
    val isGain = sparklineIsGain(series)
    val gainColor = MaterialTheme.colorScheme.tertiary
    val lossColor = MaterialTheme.colorScheme.onSurfaceVariant
    val trendColor = if (isGain) gainColor else lossColor
    val outlineColor = MaterialTheme.colorScheme.outline
    val density = LocalDensity.current
    val dashEffect = remember(density) {
        with(density) {
            PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))
        }
    }
    val description = if (isRelativeStrength) {
        String.format(Locale.US, "Relative strength %.2f×BW to %.2f×BW", series.first(), series.last())
    } else {
        "e1RM ${formatE1rm(series.first())} to ${formatE1rm(series.last())}\u00A0kg"
    }
    val hash = series.hashCode()
    var playedHash by rememberSaveable { mutableStateOf<Int?>(null) }
    val animate = motionEnabled() && sparklineShouldAnimate(playedHash, hash)
    val progress = remember(hash) { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(hash) {
        val run = animate
        playedHash = hash
        if (run) progress.animateTo(1f, tween(450, easing = FastOutSlowInEasing))
    }
    Canvas(modifier.semantics { contentDescription = description }) {
        val p = progress.value
        val fractions = sparklineFractions(series)
        if (fractions.isEmpty()) return@Canvas
        val pad = 3.dp.toPx()
        val usableWidth = (size.width - pad * 2).coerceAtLeast(0f)
        val usableHeight = (size.height - pad * 2).coerceAtLeast(0f)
        val stepX = if (fractions.size > 1) usableWidth / (fractions.size - 1) else 0f
        val points = fractions.mapIndexed { index, fraction ->
            val x = if (fractions.size > 1) pad + index * stepX else size.width / 2f
            Offset(x, pad + (1f - fraction) * usableHeight)
        }
        if (points.size > 1) {
            val baselineY = points.first().y
            if (p >= 1f) {
                drawLine(
                    color = outlineColor,
                    start = Offset(pad, baselineY),
                    end = Offset(size.width - pad, baselineY),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = dashEffect
                )
            }
            val fillPath = Path().apply {
                moveTo(points.first().x, points.first().y)
                points.drop(1).forEach { lineTo(it.x, it.y) }
                lineTo(points.last().x, baselineY)
                lineTo(points.first().x, baselineY)
                close()
            }
            val linePath = Path().apply {
                moveTo(points.first().x, points.first().y)
                points.drop(1).forEach { lineTo(it.x, it.y) }
            }
            val stroke = Stroke(
                width = 2.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
            // Farve pr. side af startlinjen: under = onSurfaceVariant, over = tertiary. Den øvre
            // klipning når en halv stregbredde under startlinjen, så en flad serie står helt i tertiary.
            val bottomY = pad + usableHeight
            clipRect(right = pad + usableWidth * p) {
                clipRect(top = baselineY, bottom = size.height) {
                    if (bottomY > baselineY) {
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(lossColor.copy(alpha = 0f), lossColor.copy(alpha = 0.32f)),
                                startY = baselineY,
                                endY = bottomY
                            )
                        )
                    }
                    drawPath(path = linePath, color = lossColor, style = stroke)
                }
                clipRect(top = 0f, bottom = baselineY + stroke.width / 2f) {
                    if (baselineY > pad) {
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(gainColor.copy(alpha = 0.32f), gainColor.copy(alpha = 0f)),
                                startY = pad,
                                endY = baselineY
                            )
                        )
                    }
                    drawPath(path = linePath, color = gainColor, style = stroke)
                }
            }
        }
        if (p >= 1f) drawCircle(color = trendColor, radius = 2.5.dp.toPx(), center = points.last())
    }
}

@Composable
private fun PersonalRecordsCard(prs: List<PrRow>, span: String, onOpenDetail: (Long, String) -> Unit) {
    ProgressCard {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            // recentPrs har alle øvelser inkl. key lifts, også nu hvor key-lift-rækken har sit eget
            // PR-flag (#86g); listen deles derfor ikke i "other exercises", og captionen er perioden.
            // Periodens bedste sæt pr. øvelse; PR-mærket kun hvor sættet også er all-time rekord (#112).
            SectionHeader(title = "Best this period", caption = "best set · last $span")
            if (prs.isEmpty()) {
                EmptySectionText("No sets logged in period")
            } else {
                prs.forEach { pr -> RecordRow(pr, onClick = { onOpenDetail(pr.exerciseId, pr.exerciseName) }) }
            }
        }
    }
}

@Composable
private fun RecordRow(pr: PrRow, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClickLabel = "Open ${pr.exerciseName} details", onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Fast 28 dp-plads, så navnene flugter med og uden PR-mærke.
        // design-rules:allow GRID-4dp — samme bredde som RecordBadge (28 dp)
        if (pr.isRecord) RecordBadge() else Spacer(Modifier.size(28.dp))
        Text(
            text = pr.exerciseName,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "${formatWeight(pr.weight)}\u00A0kg × ${pr.reps}",
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight(650),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
        val maxDateSize = MaterialTheme.typography.bodySmall.fontSize
        val minDateSize = ironLogScaleIndependentFloor(10f, maxDateSize)
        Text(
            text = pr.date.format(PROGRESS_DATE_FORMAT),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            maxLines = 1,
            softWrap = false,
            autoSize = TextAutoSize.StepBased(
                minFontSize = minDateSize,
                maxFontSize = maxDateSize
            ),
            modifier = Modifier.widthIn(min = 64.dp)
        )
    }
}

// Tavlens PR-mærke: 12-takket burst, `poly(12, 0.1, 0, 17)` i 40-enheders viewBox
// (C1-Progress.dc.html:60); DESIGN.md:295.
private const val PrBurstLobes = 12
private const val PrBurstAmplitude = 0.1f
private const val PrBurstBaseRatio = 17f / 20f
private const val PrBurstSegments = 96
private val TwoPi = (2 * PI).toFloat()

private val PrBurstShape = GenericShape { size, _ ->
    val centerX = size.width / 2f
    val centerY = size.height / 2f
    val baseRadius = size.minDimension / 2f * PrBurstBaseRatio
    for (segment in 0 until PrBurstSegments) {
        val angle = segment.toFloat() / PrBurstSegments * TwoPi
        val radius = baseRadius * (1f + PrBurstAmplitude * cos(PrBurstLobes * angle))
        val x = centerX + radius * cos(angle)
        val y = centerY + radius * sin(angle)
        if (segment == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

@Composable
private fun RecordBadge() {
    Surface(
        shape = PrBurstShape,
        color = MaterialTheme.colorScheme.tertiary,
        modifier = Modifier.semantics { contentDescription = "Personal record" }
    ) {
        Box(
            modifier = Modifier.size(28.dp),
            contentAlignment = Alignment.Center
        ) {
            // Badgen er fast 28 dp; "PR" krymper i stedet for at skubbe kanten ud ved stor skrift.
            val maxBadgeSize = MaterialTheme.typography.bodySmall.fontSize
            val minBadgeSize = ironLogScaleIndependentFloor(8f, maxBadgeSize)
            Text(
                text = "PR",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight(650),
                color = MaterialTheme.colorScheme.onTertiary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
                autoSize = TextAutoSize.StepBased(minFontSize = minBadgeSize, maxFontSize = maxBadgeSize)
            )
        }
    }
}

@Composable
private fun WholeBodyStats(
    frequency: TrainingFrequency?,
    relativeStrength: RelativeStrengthTrend,
    hardSets: Int?,
    span: String,
    onOpenBodyweightSheet: () -> Unit
) {
    val sessions = frequency?.takeIf { it.hasData }
    val weighIns = relativeStrength.weighInY

    val sessionsTile: @Composable (Modifier) -> Unit = { m ->
        KpiTile(
            label = "Sessions",
            value = sessions?.sessions?.toString() ?: "—",
            sub = sessions?.takeIf { !it.tooShortToRate }
                ?.let { String.format(Locale.US, "%.1f / week", it.sessionsPerWeek) },
            modifier = m
        )
    }
    val hardSetsTile: @Composable (Modifier) -> Unit = { m ->
        KpiTile(
            label = "Hard sets",
            value = hardSets?.let { Math.round(animatedCountUp(it.toFloat())).toString() } ?: "—",
            valueDescription = hardSets?.toString(),
            sub = "RPE ≥ ${formatRpe(HardSetConstants.RPE_THRESHOLD)} or unrated",
            modifier = m
        )
    }
    val bodyweightTile: @Composable (Modifier) -> Unit = { m ->
        KpiTile(
            label = "Bodyweight",
            value = relativeStrength.latestWeighInKg?.let { formatComputedKg(it.toDouble()) } ?: "—",
            sub = if (weighIns.isEmpty()) "Tap to log" else bodyweightSub(weighIns, span),
            modifier = m,
            onClick = onOpenBodyweightSheet
        )
    }

    // Fra 1,5x er en tredjedel for smal til tallet: fliserne stables i fuld bredde.
    if (LocalDensity.current.fontScale >= KPI_STACK_FONT_SCALE) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            sessionsTile(Modifier.fillMaxWidth())
            hardSetsTile(Modifier.fillMaxWidth())
            bodyweightTile(Modifier.fillMaxWidth())
        }
    } else {
        // Fast højde: Bodyweight-deltaet fylder to linjer i den smalle tredjedel.
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top
        ) {
            sessionsTile(Modifier.weight(1f).fillMaxHeight())
            hardSetsTile(Modifier.weight(1f).fillMaxHeight())
            bodyweightTile(Modifier.weight(1f).fillMaxHeight())
        }
    }
}

private const val KPI_STACK_FONT_SCALE = 1.5f

@Composable
private fun KpiTile(
    label: String,
    value: String,
    sub: String?,
    modifier: Modifier = Modifier,
    valueDescription: String? = null,
    onClick: (() -> Unit)? = null
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = if (LocalIsDarkTheme.current ?: isSystemInDarkTheme()) {
            null
        } else {
            BorderStroke(1.dp, CardHairline)
        },
        shadowElevation = CardShadowElevation
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {}
                .then(
                    if (onClick != null) {
                        Modifier.clickable(
                            role = Role.Button,
                            onClickLabel = "Log bodyweight",
                            onClick = onClick
                        )
                    } else {
                        Modifier
                    }
                )
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Eén linje, der krymper i stedet for at klippe: "Bodyweight" blev "Bodywe…" ved 1,3x.
            val maxLabelSize = MaterialTheme.typography.labelMedium.fontSize
            // 10 dp uanset skrifttypeskala: et sp-gulv vokser med skalaen og stoppede aldrig krympningen.
            val floorSize = ironLogScaleIndependentFloor(10f, maxLabelSize)
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = floorSize,
                    maxFontSize = maxLabelSize
                )
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                val maxValueSize = MaterialTheme.typography.displayMedium.fontSize
                val minValueSize = ironLogScaleIndependentFloor(14f, maxValueSize)
                Text(
                    text = value,
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(
                        minFontSize = minValueSize,
                        maxFontSize = maxValueSize
                    ),
                    modifier = if (valueDescription != null) {
                        Modifier.semantics { contentDescription = valueDescription }
                    } else {
                        Modifier
                    }
                )
                if (onClick != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Lucide.Plus,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            if (sub != null) {
                Text(
                    text = sub,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight(500),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** The chip's calendar span in words, so a caption never names 26 or 52 weeks for 6M/1Y (K4-01). */
internal fun chartPeriodSpanLabel(period: ChartPeriod): String = when (period) {
    ChartPeriod.LAST_4_WEEKS -> "4 weeks"
    ChartPeriod.LAST_12_WEEKS -> "12 weeks"
    ChartPeriod.LAST_6_MONTHS -> "6 months"
    ChartPeriod.LAST_YEAR -> "1 year"
}

/** The button names the chip the lifter picked, so "6M" never reads as "26 weeks". */
internal fun coachCtaLabel(period: ChartPeriod): String = when (period) {
    ChartPeriod.LAST_4_WEEKS -> "Ask the coach about the last 4 weeks"
    ChartPeriod.LAST_12_WEEKS -> "Ask the coach about the last 12 weeks"
    ChartPeriod.LAST_6_MONTHS -> "Ask the coach about the last 6 months"
    ChartPeriod.LAST_YEAR -> "Ask the coach about the last year"
}

/** The chip's calendar span; 6M and 1Y are months, not 26/52 weeks (R5:LOGIC-017). */
internal fun chartPeriodRange(period: ChartPeriod, today: LocalDate): Pair<LocalDate, LocalDate> {
    val from = when (period) {
        ChartPeriod.LAST_6_MONTHS -> today.minusMonths(6)
        ChartPeriod.LAST_YEAR -> today.minusYears(1)
        else -> today.minusWeeks(period.weeks.toLong())
    }
    return from to today
}

@Composable
private fun CoachCta(
    period: ChartPeriod,
    today: LocalDate,
    exerciseIds: List<Long>,
    onNavigateToAiExport: (fromDate: LocalDate, toDate: LocalDate, exerciseIds: List<Long>) -> Unit,
    modifier: Modifier = Modifier
) {
    IronLogPrimaryButton(
        onClick = {
            val (fromDate, toDate) = chartPeriodRange(period, today)
            onNavigateToAiExport(fromDate, toDate, exerciseIds)
        },
        modifier = modifier.fillMaxWidth(),
        height = SecondaryActionHeight,
        shape = PillShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        )
    ) {
        Text(
            text = coachCtaLabel(period),
            style = MaterialTheme.typography.labelLarge,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun EmptySectionText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 8.dp)
    )
}

private fun bodyweightSub(weighIns: List<Float>, span: String): String =
    if (weighIns.size >= 2) {
        "${formatDeltaKg(weighIns.last() - weighIns.first())} · $span"
    } else {
        "\u00A0kg"
    }

/** Progression may be green; a regression is neutral, never a danger signal (DESIGN.md:206). */
internal fun deltaSignalRole(delta: Float): SignalRole =
    if (delta > 0f) SignalRole.SUCCESS else SignalRole.NEUTRAL

/** Delta i kg: "±0\u00A0kg" ved nul som på tavlen, ellers fortegn med ægte minus (B10-P2-6). */
internal fun formatDeltaKg(delta: Float): String =
    if (formatComputedKg(kotlin.math.abs(delta).toDouble()) == "0.0") {
        "±0\u00A0kg"
    } else {
        formatSignedKg(delta.toDouble()).replace(" kg", "\u00A0kg")
    }

internal fun formatE1rm(value: Float): String = String.format(Locale.US, "%.0f", value)

/** Egen skala pr. løft (#68): 0 = seriens min, 1 = seriens max; en flad serie ligger på midterlinjen. */
internal fun sparklineFractions(series: List<Float>): List<Float> {
    val minValue = series.minOrNull() ?: return emptyList()
    val maxValue = series.maxOrNull() ?: return emptyList()
    val span = (maxValue - minValue).takeIf { it > 0f } ?: return series.map { 0.5f }
    return series.map { (it - minValue) / span }
}

private val PROGRESS_DATE_FORMAT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
