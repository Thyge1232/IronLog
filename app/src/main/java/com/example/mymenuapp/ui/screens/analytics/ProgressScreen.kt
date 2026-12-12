package com.example.mymenuapp.ui.screens.analytics

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.composables.icons.lucide.CalendarRange
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Pencil
import com.composables.icons.lucide.TrendingUp
import com.composables.icons.lucide.TriangleAlert
import com.example.mymenuapp.nav.MultiPaneMinWidthBreakpoint
import com.example.mymenuapp.nav.WideListMaxWidth
import com.example.mymenuapp.nav.adaptiveMaxWidth
import com.example.mymenuapp.nav.rememberWindowWidthDp
import com.example.mymenuapp.ui.components.EmptyStateCompact
import com.example.mymenuapp.ui.components.IronLogRootHeader
import com.example.mymenuapp.ui.components.IronLogSegmentedControl
import com.example.mymenuapp.ui.components.IronLogSnackbarHost
import com.example.mymenuapp.ui.components.IronLogTertiaryButton
import com.example.mymenuapp.ui.components.LocalBottomBarPadding
import com.example.mymenuapp.ui.components.PeriodChips
import com.example.mymenuapp.ui.components.ProgressSkeleton
import com.example.mymenuapp.ui.components.formatWeight
import com.example.mymenuapp.ui.theme.CardContainer
import com.example.mymenuapp.ui.theme.CardHairline
import com.example.mymenuapp.ui.theme.CardShadowElevation
import com.example.mymenuapp.ui.theme.LocalIsDarkTheme
import com.example.mymenuapp.ui.theme.PillShape
import com.example.mymenuapp.ui.theme.PrimaryActionHeight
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
    onNavigateToWorkoutDate: (LocalDate) -> Unit = {},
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
        onSelectLens = { viewModel.onEvent(AnalyticsEvent.SelectLens(it)) },
        onSelectCustomRange = { start, end ->
            viewModel.onEvent(AnalyticsEvent.SelectCustomRange(start, end))
        },
        onNavigateToAiExport = onNavigateToAiExport,
        onOpenSettings = onOpenSettings,
        onNavigateToLog = onNavigateToLog,
        onNavigateToWorkoutDate = onNavigateToWorkoutDate,
        onKeyLiftPickerVisibilityChange = viewModel::toggleKeyLiftPicker,
        onToggleKeyLiftPinned = viewModel::toggleKeyLiftPinned,
        onOpenBodyweightSheet = viewModel::openBodyweightSheet,
        onOpenBodyweightSheetWithHint = viewModel::openBodyweightSheetWithHint,
        onBodyweightDateChange = viewModel::moveBodyweightDate,
        onDismissBodyweightSheet = viewModel::dismissBodyweightSheet,
        onLogBodyweight = viewModel::logBodyweight,
        onDeleteBodyweightEntry = viewModel::deleteBodyweight,
        onUndoDeleteBodyweight = viewModel::undoDeleteBodyweight,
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
    onNavigateToWorkoutDate: (LocalDate) -> Unit = {},
    onSelectLens: (ProgressLens) -> Unit = {},
    onSelectCustomRange: (LocalDate, LocalDate) -> Unit = { _, _ -> },
    onKeyLiftPickerVisibilityChange: (Boolean) -> Unit = {},
    onToggleKeyLiftPinned: (Long, Boolean) -> Unit = { _, _ -> },
    onOpenBodyweightSheet: () -> Unit = {},
    onOpenBodyweightSheetWithHint: (String) -> Unit = { onOpenBodyweightSheet() },
    onBodyweightDateChange: (Int) -> Unit = {},
    onDismissBodyweightSheet: () -> Unit = {},
    onLogBodyweight: (Double) -> Unit = {},
    onDeleteBodyweightEntry: (LocalDate) -> Unit = {},
    onUndoDeleteBodyweight: () -> Unit = {},
    onRetry: () -> Unit = {},
    onToggleRelativeStrength: (Boolean) -> Unit = {},
    onOpenExerciseDetail: (Long, String) -> Unit = { _, _ -> },
    onDismissExerciseDetail: () -> Unit = {},
    onConsumeBodyweightConfirmation: () -> Unit = {}
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var showCustomRangeSheet by rememberSaveable { mutableStateOf(false) }
    val confirmation = uiState.bodyweightConfirmation
    LaunchedEffect(confirmation) {
        if (confirmation != null) {
            snackbarHostState.showSnackbar(confirmation)
            onConsumeBodyweightConfirmation()
        }
    }
    val showCoachCta = hasWorkoutsInPeriod(uiState)
    val isMultiPane = rememberWindowWidthDp() >= MultiPaneMinWidthBreakpoint
    val hasProgressData = showCoachCta ||
        uiState.relativeStrength.weighInY.isNotEmpty() ||
        uiState.recoverySummary.checkIns.isNotEmpty() ||
        uiState.selectedLens != ProgressLens.OVERVIEW
    // Captions name the chip's calendar span, so 6M/1Y never read as 26/52 weeks (K4-01).
    val periodSpan = windowSpanLabel(uiState.selectedPeriod, uiState.customRange)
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
                PeriodFilterRow(
                    selectedPeriod = uiState.selectedPeriod,
                    customRange = uiState.customRange,
                    onSelectPeriod = onSelectPeriod,
                    onOpenCustomRange = { showCustomRangeSheet = true },
                    modifier = Modifier.padding(horizontal = ScreenPadding)
                )
                if (uiState.loadFailed) {
                    EmptyStateCompact(
                        title = "Could not load progress",
                        subtitle = "Your training is still saved. Try again.",
                        icon = Lucide.TriangleAlert,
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
                item(key = "period_chips") {
                    PeriodFilterRow(
                        selectedPeriod = uiState.selectedPeriod,
                        customRange = uiState.customRange,
                        onSelectPeriod = onSelectPeriod,
                        onOpenCustomRange = { showCustomRangeSheet = true }
                    )
                }
                item(key = "lens_selector") {
                    IronLogSegmentedControl(
                        items = ProgressLens.entries,
                        selected = uiState.selectedLens,
                        onSelect = onSelectLens,
                        label = { it.label },
                        equalWidth = true,
                        minHeight = PrimaryActionHeight
                    )
                }
                when (uiState.selectedLens) {
                    ProgressLens.OVERVIEW -> {
                        val wholeBodyStatsBlock: @Composable () -> Unit = {
                            WholeBodyStats(
                                frequency = uiState.frequency,
                                relativeStrength = uiState.relativeStrength,
                                hardSets = uiState.hardSets,
                                span = periodSpan,
                                onOpenBodyweightSheet = onOpenBodyweightSheet,
                                avgRpe = uiState.avgRpe,
                                streakWeeks = uiState.streakWeeks
                            )
                        }
                        val keyLiftsBlock: @Composable () -> Unit = {
                            KeyLiftsCard(
                                rows = uiState.keyLifts,
                                span = periodSpan,
                                isRelativeStrength = uiState.isRelativeStrength,
                                bodyweightKg = uiState.relativeStrength.latestWeighInKg?.toDouble(),
                                onToggleRelativeStrength = onToggleRelativeStrength,
                                onEditKeyLifts = { onKeyLiftPickerVisibilityChange(true) },
                                onOpenDetail = onOpenExerciseDetail,
                                onOpenBodyweightSheet = onOpenBodyweightSheet,
                                onUnlockRelativeStrength = {
                                    onOpenBodyweightSheetWithHint("Log a weigh-in to unlock ×BW relative strength")
                                }
                            )
                        }
                        val recordsBlock: @Composable () -> Unit = {
                            PersonalRecordsCard(
                                prs = uiState.recentPrs,
                                span = periodSpan,
                                onOpenDetail = onOpenExerciseDetail
                            )
                        }
                        val volumeStatusBlock: @Composable () -> Unit = {
                            VolumeOverviewBanner(
                                rows = uiState.muscleVolumeRows,
                                onOpenVolumeLens = { onSelectLens(ProgressLens.VOLUME) }
                            )
                        }
                        val coachCtaBlock: @Composable () -> Unit = {
                            val keyLiftExerciseIds = remember(uiState.keyLifts) {
                                uiState.keyLifts.map { it.exerciseId }
                            }
                            CoachCta(
                                period = uiState.selectedPeriod,
                                today = uiState.today,
                                exerciseIds = keyLiftExerciseIds,
                                onNavigateToAiExport = onNavigateToAiExport,
                                customRange = uiState.customRange
                            )
                        }

                        if (isMultiPane) {
                            item(key = "overview_two_pane") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        wholeBodyStatsBlock()
                                        keyLiftsBlock()
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        recordsBlock()
                                        volumeStatusBlock()
                                        if (showCoachCta) {
                                            coachCtaBlock()
                                        }
                                    }
                                }
                            }
                        } else {
                            item(key = "whole_body_stats") { wholeBodyStatsBlock() }
                            item(key = "key_lifts") { keyLiftsBlock() }
                            item(key = "records") { recordsBlock() }
                            item(key = "volume_status") { volumeStatusBlock() }
                            if (showCoachCta) {
                                item(key = "coach_cta") { coachCtaBlock() }
                            }
                        }
                    }

                    ProgressLens.VOLUME -> {
                        item(key = "volume_lens") {
                            Box(
                                modifier = if (isMultiPane) Modifier.adaptiveMaxWidth(WideListMaxWidth) else Modifier
                            ) {
                                VolumeLensSection(
                                    rows = uiState.muscleVolumeRows,
                                    span = periodSpan
                                )
                            }
                        }
                    }

                    ProgressLens.BODY_RECOVERY -> {
                        item(key = "recovery_lens") {
                            Box(
                                modifier = if (isMultiPane) Modifier.adaptiveMaxWidth(WideListMaxWidth) else Modifier
                            ) {
                                BodyAndRecoveryLensSection(
                                    relativeStrength = uiState.relativeStrength,
                                    bodyweightTrend = uiState.bodyweightTrend,
                                    recoverySummary = uiState.recoverySummary,
                                    span = periodSpan,
                                    onOpenBodyweightSheet = onOpenBodyweightSheet
                                )
                            }
                        }
                    }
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
        if (showCustomRangeSheet) {
            CustomDateRangeSheet(
                initialRange = uiState.customRange ?: chartPeriodRange(uiState.selectedPeriod, uiState.today),
                isPresetRange = uiState.customRange == null,
                today = uiState.today,
                onConfirm = { start, end ->
                    onSelectCustomRange(start, end)
                    showCustomRangeSheet = false
                },
                onDismiss = { showCustomRangeSheet = false }
            )
        }
        uiState.exerciseDetail?.let { detail ->
            ExerciseDetailSheet(
                detail = detail,
                span = periodSpan,
                isRelativeStrength = uiState.isRelativeStrength,
                bodyweightKg = uiState.relativeStrength.latestWeighInKg?.toDouble(),
                relativeSeries = detail.relativeSeries,
                onDismiss = onDismissExerciseDetail,
                onNavigateToWorkoutDate = { date ->
                    onDismissExerciseDetail()
                    onNavigateToWorkoutDate(date)
                }
            )
        }
        uiState.bodyweightSheet?.let { sheet ->
            LogBodyweightSheet(
                date = sheet.date,
                today = uiState.today,
                existingKg = sheet.existingKg,
                latestKg = sheet.latestKg,
                isResolving = sheet.isResolving,
                isSaving = sheet.isSaving,
                onDateChange = onBodyweightDateChange,
                onDismiss = onDismissBodyweightSheet,
                onSave = onLogBodyweight,
                history = sheet.history,
                lastDeleted = sheet.lastDeleted,
                unlockHint = sheet.unlockHint,
                onDeleteEntry = onDeleteBodyweightEntry,
                onUndoDelete = onUndoDeleteBodyweight
            )
        }
    }
}

@Composable
private fun PeriodFilterRow(
    selectedPeriod: ChartPeriod,
    customRange: Pair<LocalDate, LocalDate>?,
    onSelectPeriod: (ChartPeriod) -> Unit,
    onOpenCustomRange: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PeriodChips<ChartPeriod?>(
            items = ChartPeriod.entries,
            selected = if (customRange != null) null else selectedPeriod,
            onSelect = { it?.let(onSelectPeriod) },
            label = { it?.label.orEmpty() },
            modifier = Modifier.weight(1f)
        )
        IconButton(
            onClick = onOpenCustomRange,
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = if (customRange != null) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                contentColor = if (customRange != null) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            ),
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                imageVector = Lucide.CalendarRange,
                contentDescription = "Custom date range"
            )
        }
    }
}

/** Skjuler Ask the coach, når perioden har 0 træningspas (UX-24). */
internal fun hasWorkoutsInPeriod(uiState: AnalyticsUiState): Boolean =
    (uiState.frequency?.sessions ?: 0) > 0 ||
        (uiState.hardSets ?: 0) > 0 ||
        uiState.keyLifts.any { it.topSet != null } ||
        uiState.recentPrs.isNotEmpty()

@Composable
internal fun ProgressCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = CardContainer,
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
internal fun SectionHeader(
    title: String,
    caption: String,
    modifier: Modifier = Modifier,
    stacked: Boolean = false
) {
    val isMultiPane = rememberWindowWidthDp() >= MultiPaneMinWidthBreakpoint
    val stackedContent: @Composable (Modifier) -> Unit = { m ->
        Column(modifier = m.fillMaxWidth()) {
            SectionTitle(title)
            SectionCaption(
                caption = caption,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
    // Over standardtekst eller smalle kort deler titel og caption ikke plads: caption klippedes ved 1,3 (B10-16).
    when {
        stacked || LocalDensity.current.fontScale > 1f -> stackedContent(modifier)
        isMultiPane -> BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
            if (maxWidth < 360.dp) {
                stackedContent(Modifier)
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SectionTitle(title = title, modifier = Modifier.weight(1f).alignByBaseline())
                    SectionCaption(caption = caption, modifier = Modifier.alignByBaseline())
                }
            }
        }
        else -> Row(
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
    onOpenBodyweightSheet: () -> Unit,
    onUnlockRelativeStrength: () -> Unit = onOpenBodyweightSheet
) {
    val hasBodyweight = bodyweightKg != null && bodyweightKg > 0.0
    val isMultiPane = rememberWindowWidthDp() >= MultiPaneMinWidthBreakpoint
    val fontScale = LocalDensity.current.fontScale
    ProgressCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val titleColumn: @Composable (Modifier) -> Unit = { m ->
                Column(modifier = m) {
                    SectionTitle(title = "Key lifts")
                    SectionCaption(
                        // RPE 8-antagelsen (LOGIC-028) står i øvelsesarket, ikke på kortet (#132 R-3).
                        caption = if (isRelativeStrength) {
                            "×BW · $span"
                        } else {
                            "e1RM · $span"
                        },
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
            val controlsRow: @Composable () -> Unit = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    KeyLiftUnitToggle(
                        isRelativeStrength = isRelativeStrength,
                        hasBodyweight = hasBodyweight,
                        onToggle = onToggleRelativeStrength,
                        onMissingBodyweightTap = onUnlockRelativeStrength
                    )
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
            }
            val headerBlock: @Composable (Boolean) -> Unit = { stack ->
                if (stack) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        titleColumn(Modifier.fillMaxWidth())
                        controlsRow()
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        titleColumn(Modifier.weight(1f))
                        controlsRow()
                    }
                }
            }
            if (isMultiPane) {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    headerBlock(fontScale >= 1.3f || maxWidth < 360.dp)
                }
            } else {
                headerBlock(fontScale >= 1.3f)
            }
            if (rows.isEmpty()) {
                EmptySectionText("No key lifts yet")
            } else {
                rows.forEach { row ->
                    key(row.exerciseId) {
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
}

/** kg/×BW som skarp IronLogSegmentedControl med 48 dp minimum trykflade pr. segment (A11Y-007). */
@Composable
private fun KeyLiftUnitToggle(
    isRelativeStrength: Boolean,
    hasBodyweight: Boolean,
    onToggle: (Boolean) -> Unit,
    onMissingBodyweightTap: () -> Unit
) {
    IronLogSegmentedControl(
        items = listOf(false, true),
        selected = isRelativeStrength,
        onSelect = { wantRelative ->
            if (wantRelative && !hasBodyweight) {
                onMissingBodyweightTap()
            } else {
                onToggle(wantRelative)
            }
        },
        label = { if (it) "×BW" else "kg" },
        modifier = Modifier.width(124.dp),
        equalWidth = true,
        minHeight = 56.dp
    )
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
        horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                // #14/#47: sættet er periodens færreste reps, ikke den viste e1RM; "8RM 100 kg" navngiver det (#136).
                text = row.topSet?.let { "${it.reps}RM ${formatWeight(it.weightKg)}\u00A0kg" }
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
                    modifier = Modifier.width(88.dp).height(32.dp)
                )
                Column(
                    modifier = Modifier.widthIn(min = 72.dp).heightIn(min = 40.dp),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AnimatedXbwValueText(latest = relTrend.latest)
                    relTrend.delta?.let { delta ->
                        Text(
                            text = formatTrendDeltaXbw(delta, relTrend.isFlat),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight(650),
                            color = if (deltaSignalRole(delta, relTrend.isFlat, isRelativeStrength = true) == SignalRole.SUCCESS) {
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
                    modifier = Modifier.width(88.dp).height(32.dp)
                )
                Column(
                    modifier = Modifier.widthIn(min = 72.dp).heightIn(min = 40.dp),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row {
                        AnimatedE1rmValueText(
                            latest = trend.latest,
                            modifier = Modifier.alignByBaseline()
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
                            text = formatTrendDeltaKg(delta, trend.isFlat),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight(650),
                            color = if (deltaSignalRole(delta, trend.isFlat, isRelativeStrength = false) == SignalRole.SUCCESS) {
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
        Icon(
            imageVector = Lucide.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun AnimatedXbwValueText(
    latest: Float?,
    modifier: Modifier = Modifier
) {
    val maxValueSize = MaterialTheme.typography.titleLarge.fontSize
    val minValueSize = ironLogScaleIndependentFloor(14f, maxValueSize)
    Text(
        text = latest?.let { String.format(Locale.US, "%.2f×BW", animatedCountUp(it)) } ?: "—",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight(650),
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        autoSize = TextAutoSize.StepBased(
            minFontSize = minValueSize,
            maxFontSize = maxValueSize
        ),
        modifier = modifier.semantics {
            contentDescription = latest?.let { String.format(Locale.US, "%.2f×BW", it) } ?: "—"
        }
    )
}

@Composable
private fun AnimatedE1rmValueText(
    latest: Float?,
    modifier: Modifier = Modifier
) {
    val maxValueSize = MaterialTheme.typography.titleLarge.fontSize
    val minValueSize = ironLogScaleIndependentFloor(14f, maxValueSize)
    Text(
        text = latest?.let { formatE1rm(animatedCountUp(it)) } ?: "—",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight(650),
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        autoSize = TextAutoSize.StepBased(
            minFontSize = minValueSize,
            maxFontSize = maxValueSize
        ),
        modifier = modifier.semantics {
            contentDescription = latest?.let { formatE1rm(it) } ?: "—"
        }
    )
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
