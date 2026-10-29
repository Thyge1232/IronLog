package com.example.mymenuapp.ui.screens.analytics

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Pencil
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.Settings
import com.composables.icons.lucide.TrendingUp
import com.example.mymenuapp.domain.HardSetConstants
import com.example.mymenuapp.domain.RelativeStrengthTrend
import com.example.mymenuapp.domain.TrainingFrequency
import com.example.mymenuapp.ui.components.EmptyStateCompact
import com.example.mymenuapp.ui.components.IronLogFilterChip
import com.example.mymenuapp.ui.components.IronLogOverflowMenu
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IronLogScreenHeader
import com.example.mymenuapp.ui.components.IronLogSnackbarHost
import com.example.mymenuapp.ui.components.IronLogTertiaryButton
import com.example.mymenuapp.ui.components.LocalBottomBarPadding
import com.example.mymenuapp.ui.components.ProgressSkeleton
import com.example.mymenuapp.ui.components.formatComputedKg
import com.example.mymenuapp.ui.components.formatRpe
import com.example.mymenuapp.ui.components.formatSignedKg
import com.example.mymenuapp.ui.components.formatWeight
import com.example.mymenuapp.ui.theme.CardHairline
import com.example.mymenuapp.ui.theme.CardShape
import com.example.mymenuapp.ui.theme.CardShadowElevation
import com.example.mymenuapp.ui.theme.LocalIsDarkTheme
import com.example.mymenuapp.ui.theme.PillShape
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SignalRole
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ProgressScreen(
    onNavigateToAiExport: (weeks: Int, exerciseIds: List<Long>) -> Unit = { _, _ -> },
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
    onNavigateToAiExport: (weeks: Int, exerciseIds: List<Long>) -> Unit,
    onOpenSettings: () -> Unit = {},
    onNavigateToLog: () -> Unit = {},
    onKeyLiftPickerVisibilityChange: (Boolean) -> Unit = {},
    onToggleKeyLiftPinned: (Long, Boolean) -> Unit = { _, _ -> },
    onOpenBodyweightSheet: () -> Unit = {},
    onBodyweightDateChange: (Int) -> Unit = {},
    onDismissBodyweightSheet: () -> Unit = {},
    onLogBodyweight: (Double) -> Unit = {},
    onRetry: () -> Unit = {},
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
        uiState.relativeStrength.hasData

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { IronLogSnackbarHost(snackbarHostState) },
        topBar = {
            IronLogScreenHeader(
                title = "Progress",
                actions = { ProgressSettingsMenu(onOpenSettings = onOpenSettings) }
            )
        }
    ) { innerPadding ->
        when {
            uiState.isLoading && !hasProgressData -> ProgressSkeleton(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(top = ScreenPadding)
            )

            !hasProgressData -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                PeriodChips(
                    selected = uiState.selectedPeriod,
                    onSelect = onSelectPeriod,
                    modifier = Modifier.padding(horizontal = ScreenPadding)
                )
                if (uiState.loadFailed) {
                    EmptyStateCompact(
                        title = "Could not load progress",
                        subtitle = "Your training is still saved. Try again.",
                        icon = Icons.Default.ErrorOutline,
                        actionLabel = "Try again",
                        onAction = onRetry,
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
                item {
                    PeriodChips(
                        selected = uiState.selectedPeriod,
                        onSelect = onSelectPeriod
                    )
                }
                if (uiState.isLoading) {
                    item {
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
                item {
                    KeyLiftsCard(
                        rows = uiState.keyLifts,
                        weeks = uiState.selectedPeriod.weeks,
                        onEditKeyLifts = { onKeyLiftPickerVisibilityChange(true) },
                        onOpenDetail = onOpenExerciseDetail
                    )
                }
                item {
                    PersonalRecordsCard(
                        prs = uiState.recentPrs,
                        weeks = uiState.selectedPeriod.weeks,
                        onOpenDetail = onOpenExerciseDetail
                    )
                }
                item {
                    WholeBodyStats(
                        frequency = uiState.frequency,
                        relativeStrength = uiState.relativeStrength,
                        hardSets = uiState.hardSets,
                        weeks = uiState.selectedPeriod.weeks,
                        onOpenBodyweightSheet = onOpenBodyweightSheet
                    )
                }
                item {
                    CoachCta(
                        weeks = uiState.selectedPeriod.weeks,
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
                weeks = uiState.selectedPeriod.weeks,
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
private fun ProgressSettingsMenu(onOpenSettings: () -> Unit) {
    var showMenu by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { showMenu = true }, modifier = Modifier.size(48.dp)) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = "More options",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
        }
        IronLogOverflowMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
            DropdownMenuItem(
                text = { Text("Settings") },
                leadingIcon = { Icon(Lucide.Settings, contentDescription = null) },
                onClick = {
                    showMenu = false
                    onOpenSettings()
                }
            )
        }
    }
}

@Composable
private fun PeriodChips(
    selected: ChartPeriod,
    onSelect: (ChartPeriod) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        ChartPeriod.entries.forEach { period ->
            IronLogFilterChip(
                selected = period == selected,
                onClick = { onSelect(period) },
                minHeight = SecondaryActionHeight,
                // Fluebenet tager 26dp og klippede "12W" ved fontScale 1,3; valget bæres af flade, kant og fed skrift.
                showSelectedCheck = false,
                modifier = Modifier.weight(1f),
                label = { Text(text = period.label, maxLines = 1) }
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
        modifier = modifier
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
    weeks: Int,
    onEditKeyLifts: () -> Unit,
    onOpenDetail: (Long, String) -> Unit
) {
    ProgressCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionHeader(
                    title = "Key lifts",
                    caption = "e1RM · change over $weeks weeks",
                    modifier = Modifier
                        .weight(1f)
                        .clickable(
                            role = Role.Button,
                            onClickLabel = "Edit key lifts",
                            onClick = onEditKeyLifts
                        )
                )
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
                    KeyLiftRowItem(row = row, onClick = { onOpenDetail(row.exerciseId, row.exerciseName) })
                }
            }
        }
    }
}

@Composable
private fun KeyLiftRowItem(row: KeyLiftRow, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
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
                text = row.topSet?.let { "top set ${formatWeight(it.weightKg)} × ${it.reps}" }
                    ?: "No top set in period",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
        val trend = row.trend
        if (trend.series.isNotEmpty()) {
            E1rmSparkline(
                series = trend.series,
                modifier = Modifier.width(96.dp).height(32.dp)
            )
            Column(
                modifier = Modifier.width(72.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row {
                    Text(
                        text = trend.latest?.let { formatE1rm(it) } ?: "—",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight(650),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        modifier = Modifier.alignByBaseline()
                    )
                    Text(
                        text = " kg",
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
            // Pinned but empty in this period: a dash says "no measurement", not "zero kg".
            Column(
                modifier = Modifier.width(72.dp),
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

@Composable
internal fun E1rmSparkline(
    series: List<Float>,
    modifier: Modifier = Modifier
) {
    val strokeColor = MaterialTheme.colorScheme.onSurfaceVariant
    val endpointColor = MaterialTheme.colorScheme.onSurface
    val description = "e1RM ${formatE1rm(series.first())} to ${formatE1rm(series.last())} kg"
    Canvas(modifier.semantics { contentDescription = description }) {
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
        drawCircle(color = endpointColor, radius = 2.5.dp.toPx(), center = points.last())
    }
}

@Composable
private fun PersonalRecordsCard(prs: List<PrRow>, weeks: Int, onOpenDetail: (Long, String) -> Unit) {
    ProgressCard {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            // recentPrs har alle øvelser inkl. key lifts, også nu hvor key-lift-rækken har sit eget
            // PR-flag (#86g); listen deles derfor ikke i "other exercises", og captionen er perioden.
            SectionHeader(title = "New records", caption = "best set · last $weeks weeks")
            if (prs.isEmpty()) {
                EmptySectionText("No PRs recorded in period")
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
            .height(48.dp)
            .clickable(role = Role.Button, onClickLabel = "Open ${pr.exerciseName} details", onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RecordBadge()
        Text(
            text = pr.exerciseName,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "${formatWeight(pr.weight)} × ${pr.reps}",
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight(650),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
        Text(
            text = pr.date.format(PROGRESS_DATE_FORMAT),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            maxLines = 1,
            modifier = Modifier.width(64.dp)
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
            val minBadgeSize = (8f / LocalDensity.current.fontScale).sp
                .let { if (it.value > maxBadgeSize.value) maxBadgeSize else it }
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
    weeks: Int,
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
            value = hardSets?.toString() ?: "—",
            sub = "RPE ≥ ${formatRpe(HardSetConstants.RPE_THRESHOLD)} or unrated",
            modifier = m
        )
    }
    val bodyweightTile: @Composable (Modifier) -> Unit = { m ->
        KpiTile(
            label = "Bodyweight",
            value = weighIns.lastOrNull()?.let { formatComputedKg(it.toDouble()) } ?: "—",
            sub = if (weighIns.isEmpty()) "Tap to log" else bodyweightSub(weighIns, weeks),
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
    onClick: (() -> Unit)? = null
) {
    Surface(
        modifier = modifier,
        shape = CardShape,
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
            val floorSize = (10f / LocalDensity.current.fontScale).sp
                .let { if (it.value > maxLabelSize.value) maxLabelSize else it }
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
                Text(
                    text = value,
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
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

@Composable
private fun CoachCta(
    weeks: Int,
    exerciseIds: List<Long>,
    onNavigateToAiExport: (weeks: Int, exerciseIds: List<Long>) -> Unit
) {
    IronLogPrimaryButton(
        onClick = { onNavigateToAiExport(weeks, exerciseIds) },
        modifier = Modifier.fillMaxWidth(),
        height = SecondaryActionHeight,
        shape = PillShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        )
    ) {
        Text(
            text = "Ask the coach about these $weeks weeks",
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

private fun bodyweightSub(weighIns: List<Float>, weeks: Int): String =
    if (weighIns.size >= 2) {
        "${formatDeltaKg(weighIns.last() - weighIns.first())} · $weeks weeks"
    } else {
        "kg"
    }

/** Progression may be green; a regression is neutral, never a danger signal (DESIGN.md:206). */
internal fun deltaSignalRole(delta: Float): SignalRole =
    if (delta > 0f) SignalRole.SUCCESS else SignalRole.NEUTRAL

/** Delta i kg: "±0 kg" ved nul som på tavlen, ellers fortegn med ægte minus (B10-P2-6). */
internal fun formatDeltaKg(delta: Float): String =
    if (formatComputedKg(kotlin.math.abs(delta).toDouble()) == "0.0") {
        "±0 kg"
    } else {
        formatSignedKg(delta.toDouble())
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
