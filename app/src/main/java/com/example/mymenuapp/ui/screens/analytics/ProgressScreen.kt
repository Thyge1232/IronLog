package com.example.mymenuapp.ui.screens.analytics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mymenuapp.domain.ActualRepPr
import com.example.mymenuapp.domain.BlockProgress
import com.example.mymenuapp.domain.BlockVerdict
import com.example.mymenuapp.domain.HardSetConstants
import com.example.mymenuapp.domain.RelativeStrengthTrend
import com.example.mymenuapp.domain.TrainingFrequency
import com.example.mymenuapp.nav.SettingsTopBarAction
import com.example.mymenuapp.ui.components.CompactIndustrialTopBar
import com.example.mymenuapp.ui.components.IndustrialSectionCard
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IronLogTertiaryButton
import com.example.mymenuapp.ui.components.LocalBottomBarPadding
import com.example.mymenuapp.ui.components.formatRpe
import com.example.mymenuapp.ui.components.formatSignedKg
import com.example.mymenuapp.ui.components.formatWeight
import com.example.mymenuapp.ui.theme.DataFontFamily
import com.example.mymenuapp.ui.theme.PillShape
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SignalRole
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import com.example.mymenuapp.ui.theme.signalPalette
import com.example.mymenuapp.ui.theme.signalRoleForDelta
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Sparkles
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

@Composable
fun ProgressScreen(
    onNavigateToAiExport: (weeks: Int, exerciseIds: List<Long>) -> Unit = { _, _ -> },
    onOpenSettings: () -> Unit = {},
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
        onKeyLiftPickerVisibilityChange = viewModel::toggleKeyLiftPicker,
        onToggleKeyLiftPinned = viewModel::toggleKeyLiftPinned,
        onLogBodyweight = viewModel::logBodyweight
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProgressContent(
    uiState: AnalyticsUiState,
    onSelectPeriod: (ChartPeriod) -> Unit,
    onNavigateToAiExport: (weeks: Int, exerciseIds: List<Long>) -> Unit,
    onOpenSettings: () -> Unit = {},
    onKeyLiftPickerVisibilityChange: (Boolean) -> Unit = {},
    onToggleKeyLiftPinned: (Long, Boolean) -> Unit = { _, _ -> },
    onLogBodyweight: (Double, LocalDate) -> Unit = { _, _ -> }
) {
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { snackbarHostState.showSnackbar(it) }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            SnackbarHost(
                snackbarHostState,
                Modifier.padding(bottom = LocalBottomBarPadding.current)
            )
        },
        topBar = {
            CompactIndustrialTopBar(
                title = "Progress",
                actions = { SettingsTopBarAction(onClick = onOpenSettings) }
            )
        }
    ) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding)) {
            if (uiState.isLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = ScreenPadding,
                    end = ScreenPadding,
                    top = 4.dp,
                    bottom = ScreenPadding + LocalBottomBarPadding.current
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    PeriodSegments(
                        selected = uiState.selectedPeriod,
                        onSelect = onSelectPeriod
                    )
                }
                uiState.blockVerdict?.let { verdict ->
                    item { LastBlockCard(verdict) }
                }
                item {
                    KeyLiftsCard(
                        prs = uiState.keyLiftPrs,
                        trends = uiState.keyLiftE1rm,
                        weeks = uiState.selectedPeriod.weeks,
                        onEditKeyLifts = { onKeyLiftPickerVisibilityChange(true) }
                    )
                }
                item { PersonalRecordsCard(prs = uiState.recentPrs, weeks = uiState.selectedPeriod.weeks) }
                item {
                    WholeBodyCard(
                        frequency = uiState.frequency,
                        relativeStrength = uiState.relativeStrength,
                        hardSets = uiState.hardSets,
                        today = uiState.today,
                        onLogBodyweight = onLogBodyweight
                    )
                }
                item {
                    CoachCta(
                        weeks = uiState.selectedPeriod.weeks,
                        keyLiftPrs = uiState.keyLiftPrs,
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
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PeriodSegments(selected: ChartPeriod, onSelect: (ChartPeriod) -> Unit) {
    val haptic = LocalHapticFeedback.current
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        ChartPeriod.entries.forEachIndexed { index, period ->
            SegmentedButton(
                selected = period == selected,
                onClick = {
                    haptic.perform(TouchRole.TICK)
                    onSelect(period)
                },
                shape = SegmentedButtonDefaults.itemShape(index, ChartPeriod.entries.size)
            ) {
                Text(text = period.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

private val BlockProgress.label: String
    get() = when (this) {
        BlockProgress.PROGRESSING -> "Progressing"
        BlockProgress.HOLDING -> "Holding"
        BlockProgress.REGRESSING -> "Regressing"
    }

@Composable
private fun LastBlockCard(verdict: BlockVerdict) {
    val role = when (verdict.progress) {
        BlockProgress.PROGRESSING -> SignalRole.SUCCESS
        BlockProgress.HOLDING -> SignalRole.NEUTRAL
        BlockProgress.REGRESSING -> SignalRole.DANGER
    }
    IndustrialSectionCard(
        title = "Last block",
        titleStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = verdict.progress.label,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = signalPalette(role).base
            )
            Text(
                text = "${verdict.blockType.displayName} · ${verdict.sessionCount} sessions · " +
                    "${verdict.weekCount} weeks",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "${verdict.up} up · ${verdict.flat} flat · ${verdict.down} down",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            verdict.averageRpe?.let { rpe ->
                Text(
                    text = "avg RPE ${formatRpe(rpe)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun KeyLiftsCard(
    prs: List<ActualRepPr>,
    trends: Map<Long, KeyLiftE1rmTrend>,
    weeks: Int,
    onEditKeyLifts: () -> Unit
) {
    IndustrialSectionCard(
        title = "Key lifts",
        titleStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        trailing = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SectionCaption("e1RM · last $weeks weeks")
                IronLogTertiaryButton(
                    text = "Edit",
                    onClick = onEditKeyLifts,
                    contentPadding = PaddingValues(horizontal = 12.dp)
                )
            }
        }
    ) {
        if (prs.isEmpty()) {
            EmptySectionText("No key lifts yet")
            return@IndustrialSectionCard
        }
        prs.forEachIndexed { index, pr ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            KeyLiftRow(pr, trends[pr.exerciseId])
        }
    }
}

@Composable
private fun KeyLiftRow(pr: ActualRepPr, trend: KeyLiftE1rmTrend?) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = pr.exerciseName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${formatWeight(pr.weightKg)}\u00A0kg × ${pr.reps}",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = DataFontFamily,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
        if (trend != null && trend.series.isNotEmpty()) {
            Spacer(Modifier.width(8.dp))
            E1rmSparkline(
                series = trend.series,
                modifier = Modifier.width(96.dp).height(32.dp)
            )
            Spacer(Modifier.width(8.dp))
            Column(
                modifier = Modifier.width(72.dp),
                horizontalAlignment = Alignment.End
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = formatE1rm(trend.latest),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = DataFontFamily,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    Text(
                        text = " kg",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                Text(
                    text = formatE1rmDelta(trend.delta),
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.SemiBold,
                    color = signalPalette(signalRoleForDelta(trend.delta.toDouble())).base,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun E1rmSparkline(series: List<Float>, modifier: Modifier = Modifier) {
    val strokeColor = MaterialTheme.colorScheme.primary
    val description = "e1RM ${formatE1rm(series.first())} to ${formatE1rm(series.last())} kg"
    Canvas(modifier.semantics { contentDescription = description }) {
        val minValue = series.minOrNull() ?: return@Canvas
        val maxValue = series.maxOrNull() ?: return@Canvas
        val pad = 2.dp.toPx()
        val usableWidth = (size.width - pad * 2).coerceAtLeast(0f)
        val usableHeight = (size.height - pad * 2).coerceAtLeast(0f)
        val span = (maxValue - minValue).takeIf { it > 0f }
        val stepX = if (series.size > 1) usableWidth / (series.size - 1) else 0f
        val points = series.mapIndexed { index, value ->
            val x = if (series.size > 1) pad + index * stepX else size.width / 2f
            val y = if (span == null) size.height / 2f
            else pad + (1f - (value - minValue) / span) * usableHeight
            Offset(x, y)
        }
        if (points.size == 1) {
            drawCircle(color = strokeColor, radius = 1.5.dp.toPx(), center = points.first())
        } else {
            val path = Path().apply {
                moveTo(points.first().x, points.first().y)
                points.drop(1).forEach { lineTo(it.x, it.y) }
            }
            drawPath(
                path = path,
                color = strokeColor,
                style = Stroke(
                    width = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
    }
}

@Composable
private fun PersonalRecordsCard(prs: List<PrRow>, weeks: Int) {
    IndustrialSectionCard(
        title = "Personal records",
        titleStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        trailing = { SectionCaption("new e1RM bests · last $weeks weeks") }
    ) {
        if (prs.isEmpty()) {
            EmptySectionText("No PRs recorded in period")
            return@IndustrialSectionCard
        }
        prs.forEachIndexed { index, pr ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp).padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = pr.exerciseName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${formatWeight(pr.weight)} × ${pr.reps}",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = DataFontFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = pr.date.format(PROGRESS_DATE_FORMAT),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    modifier = Modifier.width(48.dp)
                )
            }
        }
    }
}

@Composable
private fun WholeBodyCard(
    frequency: TrainingFrequency?,
    relativeStrength: RelativeStrengthTrend,
    hardSets: Int?,
    today: LocalDate,
    onLogBodyweight: (Double, LocalDate) -> Unit
) {
    val sessions = frequency?.takeIf { it.hasData }
    val weighIns = relativeStrength.weighInY
    var showLogSheet by rememberSaveable { mutableStateOf(false) }
    IndustrialSectionCard(
        title = "Whole body",
        titleStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        trailing = {
            IronLogTertiaryButton(
                text = "Log weight",
                onClick = { showLogSheet = true },
                contentPadding = PaddingValues(horizontal = 12.dp)
            )
        }
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KpiColumn(
                label = "Sessions",
                value = sessions?.sessions?.toString() ?: "—",
                sub = sessions?.takeIf { !it.tooShortToRate }
                    ?.let { String.format(Locale.US, "%.1f / week", it.sessionsPerWeek) },
                modifier = Modifier.weight(1f)
            )
            KpiColumn(
                label = "Hard sets",
                value = hardSets?.toString() ?: "—",
                sub = "RPE ≥ ${formatRpe(HardSetConstants.RPE_THRESHOLD)}",
                modifier = Modifier.weight(1f)
            )
            if (weighIns.isNotEmpty()) {
                KpiColumn(
                    label = "Bodyweight",
                    value = String.format(Locale.US, "%.1f", weighIns.last()),
                    sub = bodyweightSub(weighIns),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
    if (showLogSheet) {
        LogBodyweightSheet(
            latestBodyweight = weighIns.lastOrNull(),
            today = today,
            onDismiss = { showLogSheet = false },
            onSave = onLogBodyweight
        )
    }
}

@Composable
private fun KpiColumn(
    label: String,
    value: String,
    sub: String?,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
        if (sub != null) {
            Text(
                text = sub,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CoachCta(
    weeks: Int,
    keyLiftPrs: List<ActualRepPr>,
    onNavigateToAiExport: (weeks: Int, exerciseIds: List<Long>) -> Unit
) {
    IronLogPrimaryButton(
        text = "Ask the coach about these $weeks weeks",
        onClick = { onNavigateToAiExport(weeks, keyLiftPrs.map { it.exerciseId }) },
        icon = Lucide.Sparkles,
        modifier = Modifier.fillMaxWidth(),
        shape = PillShape
    )
}

@Composable
private fun SectionCaption(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1
    )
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

private fun bodyweightSub(weighIns: List<Float>): String =
    if (weighIns.size >= 2) formatSignedKg((weighIns.last() - weighIns.first()).toDouble()) else "kg"

private fun formatE1rm(value: Float): String = String.format(Locale.US, "%.0f", value)

private fun formatE1rmDelta(delta: Float): String {
    val magnitude = String.format(Locale.US, "%.1f", abs(delta))
    return when {
        magnitude == "0.0" -> "±0"
        delta > 0f -> "+$magnitude"
        else -> "−$magnitude"
    }
}

private val PROGRESS_DATE_FORMAT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
