package com.example.mymenuapp.ui.screens.analytics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mymenuapp.domain.ActualRepPr
import com.example.mymenuapp.domain.OneRMCalculator
import com.example.mymenuapp.domain.RelativeStrengthTrend
import com.example.mymenuapp.domain.TrainingFrequency
import com.example.mymenuapp.nav.SettingsTopBarAction
import com.example.mymenuapp.ui.components.CompactIndustrialTopBar
import com.example.mymenuapp.ui.components.IndustrialSectionCard
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.LocalBottomBarPadding
import com.example.mymenuapp.ui.components.formatWeight
import com.example.mymenuapp.ui.theme.DataFontFamily
import com.example.mymenuapp.ui.theme.PillShape
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Sparkles
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun ProgressScreen(
    onNavigateToAiExport: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    viewModel: AnalyticsViewModel = hiltViewModel()
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.refreshHeatmapWeek()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    ProgressContent(
        uiState = uiState,
        onSelectPeriod = { viewModel.onEvent(AnalyticsEvent.SelectPeriod(it)) },
        onNavigateToAiExport = onNavigateToAiExport,
        onOpenSettings = onOpenSettings
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProgressContent(
    uiState: AnalyticsUiState,
    onSelectPeriod: (ChartPeriod) -> Unit,
    onNavigateToAiExport: () -> Unit,
    onOpenSettings: () -> Unit = {}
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
                item { KeyLiftsCard(prs = uiState.keyLiftPrs, weeks = uiState.selectedPeriod.weeks) }
                item { PersonalRecordsCard(prs = uiState.recentPrs) }
                item {
                    WholeBodyCard(
                        frequency = uiState.frequency,
                        relativeStrength = uiState.relativeStrength
                    )
                }
                item {
                    CoachCta(weeks = uiState.selectedPeriod.weeks, onClick = onNavigateToAiExport)
                }
            }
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

@Composable
private fun KeyLiftsCard(prs: List<ActualRepPr>, weeks: Int) {
    IndustrialSectionCard(
        title = "Key lifts",
        titleStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        trailing = { SectionCaption("e1RM · last $weeks weeks") }
    ) {
        if (prs.isEmpty()) {
            EmptySectionText("No key lifts yet")
            return@IndustrialSectionCard
        }
        prs.forEachIndexed { index, pr ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            KeyLiftRow(pr)
        }
    }
}

@Composable
private fun KeyLiftRow(pr: ActualRepPr) {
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
                text = "top set ${formatWeight(pr.weightKg)}\u00A0kg × ${pr.reps}",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = DataFontFamily,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
        // Above the reliable rep ceiling the estimate is a different quantity, so it is not printed.
        if (pr.reps <= OneRMCalculator.E1RM_RELIABLE_REP_CEILING) {
            Spacer(Modifier.width(8.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = formatE1rm(OneRMCalculator.estimate1RM(pr.weightKg, pr.reps, pr.rpe)),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Text(
                    text = "kg",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 2.dp, bottom = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun PersonalRecordsCard(prs: List<PrRow>) {
    IndustrialSectionCard(
        title = "Personal records",
        titleStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        trailing = { SectionCaption("best e1RM per exercise") }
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
private fun WholeBodyCard(frequency: TrainingFrequency?, relativeStrength: RelativeStrengthTrend) {
    val sessions = frequency?.takeIf { it.hasData }
    val weighIns = relativeStrength.weighInY
    IndustrialSectionCard(
        title = "Whole body",
        titleStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KpiColumn(
                label = "Sessions",
                value = sessions?.sessions?.toString() ?: "—",
                sub = sessions?.takeIf { !it.tooShortToRate }
                    ?.let { String.format(Locale.US, "%.1f / week", it.sessionsPerWeek) },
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
private fun CoachCta(weeks: Int, onClick: () -> Unit) {
    IronLogPrimaryButton(
        text = "Ask the coach about these $weeks weeks",
        onClick = onClick,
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

/** Whole-window drift between the first and last measured weigh-in in the window. */
private fun bodyweightSub(weighIns: List<Float>): String {
    val delta = if (weighIns.size >= 2) weighIns.last() - weighIns.first() else null
    return if (delta == null) "kg" else "kg · ${formatSignedKg(delta)}"
}

private fun formatSignedKg(delta: Float): String {
    val rounded = kotlin.math.round(delta * 10f) / 10f
    val printed = String.format(Locale.US, "%.1f", rounded)
    return when {
        rounded == 0f -> "±0"
        printed.startsWith("-") -> printed
        else -> "+$printed"
    }
}

private fun formatE1rm(value: Double): String =
    formatWeight(kotlin.math.round(value * 10.0) / 10.0)

private val PROGRESS_DATE_FORMAT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
