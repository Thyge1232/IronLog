package com.example.mymenuapp.ui.screens.analytics

import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mymenuapp.domain.ActualRepPr
import com.example.mymenuapp.domain.AxisScale
import com.example.mymenuapp.domain.BlockOutcome
import com.example.mymenuapp.domain.RelativeStrengthCalculator
import com.example.mymenuapp.domain.FormGapCalculator
import com.example.mymenuapp.domain.ReadinessIcon
import com.example.mymenuapp.domain.ReadinessTrendCalculator
import com.example.mymenuapp.domain.ReadinessTone
import com.example.mymenuapp.domain.ReadinessVerdict
import com.example.mymenuapp.domain.RpeAdherenceTrend
import com.example.mymenuapp.domain.Session1RMPoint
import com.example.mymenuapp.domain.SessionDuration
import com.example.mymenuapp.domain.TrainingFrequency
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.ui.components.scrollAwareFadeEdges
import com.example.mymenuapp.ui.components.scrollAwareFadeEdgesVertical
import com.example.mymenuapp.ui.components.IndustrialSectionCard
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IronLogTertiaryButton
import com.example.mymenuapp.ui.components.IronLogTextField
import com.example.mymenuapp.ui.components.CompactIndustrialTopBar
import com.example.mymenuapp.ui.components.formatRpe
import com.example.mymenuapp.ui.components.formatWeight
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.ui.components.MetaBadges
import com.example.mymenuapp.ui.theme.IronLogCompactShape
import com.example.mymenuapp.ui.theme.CardHairline
import com.example.mymenuapp.ui.theme.ChartLine
import com.example.mymenuapp.ui.theme.ChartSleep
import com.example.mymenuapp.ui.theme.DataFontFamily
import com.example.mymenuapp.ui.theme.IronLogAxisLabel
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SheetPadding
import com.example.mymenuapp.ui.theme.SignalRole
import com.example.mymenuapp.ui.theme.TextBlue
import com.example.mymenuapp.ui.theme.heatRampColor
import com.example.mymenuapp.ui.theme.signalPalette
import com.example.mymenuapp.ui.theme.signalRoleForDelta
import com.example.mymenuapp.ui.theme.toSignalRole
import com.example.mymenuapp.ui.theme.SignalOrange
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberBottom
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberEnd
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberStart
import com.patrykandpatrick.vico.compose.cartesian.layer.continuous
import com.patrykandpatrick.vico.compose.cartesian.layer.dashed
import com.patrykandpatrick.vico.compose.cartesian.layer.point
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLine
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.marker.rememberDefaultCartesianMarker
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoZoomState
import com.patrykandpatrick.vico.compose.common.component.rememberLineComponent
import com.patrykandpatrick.vico.compose.common.component.rememberShapeComponent
import com.patrykandpatrick.vico.compose.common.component.rememberTextComponent
import com.patrykandpatrick.vico.compose.common.fill
import com.patrykandpatrick.vico.compose.common.insets
import com.patrykandpatrick.vico.core.cartesian.Zoom
import com.patrykandpatrick.vico.core.cartesian.axis.Axis
import com.patrykandpatrick.vico.core.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.core.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.core.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.core.cartesian.data.CartesianLayerRangeProvider
import com.patrykandpatrick.vico.core.cartesian.layer.ColumnCartesianLayer
import com.patrykandpatrick.vico.core.cartesian.layer.LineCartesianLayer
import com.patrykandpatrick.vico.core.cartesian.layer.LineCartesianLayer.LineProvider.Companion.series
import com.patrykandpatrick.vico.core.cartesian.marker.CartesianMarker
import com.patrykandpatrick.vico.core.cartesian.marker.ColumnCartesianLayerMarkerTarget
import com.patrykandpatrick.vico.core.cartesian.marker.DefaultCartesianMarker
import com.patrykandpatrick.vico.core.cartesian.marker.LineCartesianLayerMarkerTarget
import com.patrykandpatrick.vico.core.common.component.TextComponent
import com.patrykandpatrick.vico.core.common.data.ExtraStore
import com.patrykandpatrick.vico.core.common.shape.CorneredShape
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.IsoFields
import java.time.temporal.TemporalAdjusters
import java.util.Locale

/** Maximum lines in a chart marker's bubble — see [rememberAnalyticsMarker]. */
private const val MARKER_MAX_LINES = 4

/**
 * Weeks between x-axis labels: 2 weeks for periods >= 12w, else 1 week.
 */
private fun weeksPerTick(periodWeeks: Int): Int = if (periodWeeks >= 12) 2 else 1

// Aligns start-axis margin across stacked charts using widest reference label.
private val AxisLabelMinWidth = TextComponent.MinWidth.text("888 kg")

@OptIn(ExperimentalMaterial3Api::class)
/**
 * Tab split: [Exercise] scoped to selected lift, [Body] whole-body program metrics.
 */
private enum class AnalyticsTab(val label: String) {
    Exercise("Exercise"),
    Body("Whole Body")
}

@Composable
fun AnalyticsScreen(
    // AC3: the AI export left the bottom bar, because a tab is somewhere you return to and that
    // screen is a way out — it builds a prompt and hands it to another app. Here it sits beside
    // the numbers it exports, which is where someone is standing when they want it.
    onNavigateToAiExport: () -> Unit = {},
    viewModel: AnalyticsViewModel = hiltViewModel()
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshHeatmapWeek()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val kpiData by viewModel.kpiData.collectAsStateWithLifecycle()

    AnalyticsContent(
        uiState = uiState,
        kpiData = kpiData,
        onNavigateToAiExport = onNavigateToAiExport,
        onSelectPeriod = { viewModel.onEvent(AnalyticsEvent.SelectPeriod(it)) },
        onSelectExercise = { viewModel.onEvent(AnalyticsEvent.SelectExercise(it)) },
        onLogBodyweight = { weight, date -> viewModel.logBodyweight(weight, date) },
        onToggleKeyLiftPicker = { viewModel.toggleKeyLiftPicker(it) },
        onToggleKeyLiftPinned = { id, pinned -> viewModel.toggleKeyLiftPinned(id, pinned) },
        strengthModelProducer = viewModel.oneRMModelProducer,
        relativeStrengthModelProducer = viewModel.relativeStrengthModelProducer,
        volumeModelProducer = viewModel.volumeModelProducer,
        readinessModelProducer = viewModel.readinessModelProducer,
        today = remember { LocalDate.now() }
    )
}

/**
 * Stateless content host for AnalyticsScreen to support inspection and screenshot tests.
 */
@Composable
internal fun AnalyticsContent(
    uiState: AnalyticsUiState,
    kpiData: AnalyticsKpiData,
    onNavigateToAiExport: () -> Unit,
    onSelectPeriod: (ChartPeriod) -> Unit,
    onSelectExercise: (Long) -> Unit,
    onLogBodyweight: (Double, LocalDate) -> Unit,
    onToggleKeyLiftPicker: (Boolean) -> Unit,
    onToggleKeyLiftPinned: (Long, Boolean) -> Unit,
    strengthModelProducer: CartesianChartModelProducer,
    relativeStrengthModelProducer: CartesianChartModelProducer,
    volumeModelProducer: CartesianChartModelProducer,
    readinessModelProducer: CartesianChartModelProducer,
    today: LocalDate = LocalDate.now()
) {
    val selectedExerciseName =
        uiState.availableExercises.find { it.id == uiState.selectedExerciseId }?.name
    // R5: surface the concrete date window the charts plot, so the lifter never has
    // to count ISO weeks backwards from "today". Computed once per period (remembered);
    // the per-chart startDate stays local to each card (unchanged, out of R5 scope).
    val periodStart = remember(uiState.selectedPeriod, today) {
        val base = today.minusWeeks(uiState.selectedPeriod.weeks.toLong())
        if (uiState.selectedPeriod.weeks >= 52) base.withDayOfMonth(1)
        else base.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    }
    // Dates-only subtitle: lifter-verifiable date span without redundant week count.
    val dateRangeLabel = remember(periodStart, today, uiState.selectedPeriod) {
        val crossesYear = periodStart.year != today.year
        val fmt = if (uiState.selectedPeriod.weeks >= 52 || crossesYear)
            DateTimeFormatter.ofPattern("MMM d, ''yy", Locale.ENGLISH)
        else
            DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)
        "${periodStart.format(fmt)}–${today.format(fmt)}"
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val pagerState = rememberPagerState(pageCount = { AnalyticsTab.entries.size })
    val scope = rememberCoroutineScope()
    // Distinct scroll states per tab so switching preserves individual positions.
    val haptic = LocalHapticFeedback.current
    val exerciseListState = rememberLazyListState()
    val bodyListState = rememberLazyListState()

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { snackbarHostState.showSnackbar(it) }
    }

    // Hoisted out of the old ScopeCard: the exercise row now lives in the pinned header, so the
    // sheet it opens has to live at screen level too.
    var showExercisePicker by rememberSaveable { mutableStateOf(false) }
    // Selecting an exercise switches to Exercise tab keeping current period.
    val openLift: (Long) -> Unit = { exerciseId ->
        onSelectExercise(exerciseId)
        scope.launch {
            // Scroll to top of Exercise tab so the tapped lift's header is visible.
            exerciseListState.scrollToItem(0)
            pagerState.animateScrollToPage(
                AnalyticsTab.entries.indexOf(AnalyticsTab.Exercise)
            )
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column {
                CompactIndustrialTopBar(
                    title = "Analytics",
                    // Compact date span readout corresponding to active period.
                    subtitle = dateRangeLabel,
                    actions = {
                        IconButton(onClick = onNavigateToAiExport) {
                            Icon(
                                imageVector = Icons.Default.Memory,
                                contentDescription = "AI export",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            // Primary topic tab bar with surface container color matching cards.
            PrimaryTabRow(
                selectedTabIndex = pagerState.currentPage,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                divider = {}
            ) {
                AnalyticsTab.entries.forEachIndexed { index, tab ->
                    Tab(
                        selected = pagerState.currentPage == index,
                        onClick = {
                            haptic.perform(TouchRole.TICK)
                            scope.launch { pagerState.animateScrollToPage(index) }
                        },
                        text = {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    )
                }
            }
            // Pinned filter bar: period selector and tab-specific exercise picker.
            AnalyticsFilterBar(
                selectedPeriod = uiState.selectedPeriod,
                onSelectPeriod = {
                    haptic.perform(TouchRole.TICK)
                    onSelectPeriod(it)
                },
                // currentPage, not targetPage: targetPage flips the moment a drag begins, so the
                // exercise half would vanish on any stray horizontal touch. currentPage changes
                // at the halfway point, where the tab underline moves too.
                showExercise =
                    AnalyticsTab.entries[pagerState.currentPage] == AnalyticsTab.Exercise,
                exerciseName = selectedExerciseName,
                onPickExercise = {
                    haptic.perform(TouchRole.TICK)
                    showExercisePicker = true
                }
            )
            if (uiState.isLoading) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = ScreenPadding)
                )
            }

            HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                LazyColumn(
                    state = if (AnalyticsTab.entries[page] == AnalyticsTab.Exercise)
                        exerciseListState else bodyListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = ScreenPadding, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (AnalyticsTab.entries[page]) {
                        // Exercise-specific cards downstream of selected exercise.
                        AnalyticsTab.Exercise -> {
                            // Pinned in AnalyticsFilterBar rather than scrolling away.
                            item {
                                CoachCornerCard(
                                    verdict = uiState.readinessVerdict,
                                    kpiData = kpiData,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = ScreenPadding)
                                )
                            }
                            item {
                                StrengthCard(
                                    uiState = uiState,
                                    strengthModelProducer = strengthModelProducer,
                                    today = today,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = ScreenPadding)
                                )
                            }
                            item {
                                // Directly under the curve it lists, not at the end of the tab.
                                // The two are one thought — the shape, then the sets that made it
                                // — and B6 exists because the shape had nothing behind it.
                                SessionHistoryCard(
                                    sessions = uiState.exerciseSessions,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = ScreenPadding)
                                )
                            }
                            item {
                                // Placed below session list to separate e1RM from BW ratio.
                                RelativeStrengthCard(
                                    uiState = uiState,
                                    relativeStrengthModelProducer = relativeStrengthModelProducer,
                                    onLogBodyweight = onLogBodyweight,
                                    clockToday = today,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = ScreenPadding)
                                )
                            }
                            item {
                                VolumeCard(
                                    uiState = uiState,
                                    volumeModelProducer = volumeModelProducer,
                                    kpiData = kpiData,
                                    today = today,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = ScreenPadding)
                                )
                            }
                        }

                        // Whole body. Nothing here reads the exercise selection: readiness
                        // follows only the period (setupReadinessFlow), the heatmap is a rotation
                        // window, and the PR list spans every lift.
                        AnalyticsTab.Body -> {
                            // Whole-body overview card combining frequency, adherence and duration.
                            item {
                                OverallCard(
                                    keyLiftPrs = uiState.keyLiftPrs,
                                    onEditKeyLifts = { onToggleKeyLiftPicker(true) },
                                    frequency = uiState.frequency,
                                    rpe = uiState.rpeAdherence,
                                    duration = uiState.sessionDuration,
                                    periodWeeks = uiState.selectedPeriod.weeks,
                                    onSelectLift = openLift,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = ScreenPadding)
                                )
                            }
                            item {
                                ReadinessCard(
                                    uiState = uiState,
                                    readinessModelProducer = readinessModelProducer,
                                    today = today,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = ScreenPadding)
                                )
                            }
                            item {
                                MuscleHeatmapSection(
                                    // "Whole-Body Balance" was the third statement of the scope on
                                    // one screen. The card's own job is the balance between
                                    // muscles; the tab says whose body.
                                    title = "Balance",
                                    rotation = uiState.rotation,
                                    entries = uiState.muscleHeatmap,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = ScreenPadding)
                                )
                            }
                            item {
                                RecentPrsCard(
                                    prs = uiState.recentPrs,
                                    onSelectPr = openLift,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = ScreenPadding)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showExercisePicker) {
        AnalyticsExercisePickerSheet(
            exercises = uiState.availableExercises,
            selectedId = uiState.selectedExerciseId,
            onSelect = {
                onSelectExercise(it)
                showExercisePicker = false
            },
            onDismiss = { showExercisePicker = false }
        )
    }

    if (uiState.isKeyLiftPickerVisible) {
        KeyLiftPickerSheet(
            exercises = uiState.availableExercises,
            pinnedIds = uiState.pinnedKeyLiftIds,
            onTogglePinned = { id, pinned -> onToggleKeyLiftPinned(id, pinned) },
            onDismiss = { onToggleKeyLiftPicker(false) }
        )
    }
}




@Composable
private fun StrengthCard(
    uiState: AnalyticsUiState,
    strengthModelProducer: CartesianChartModelProducer,
    modifier: Modifier = Modifier,
    today: LocalDate = LocalDate.now()
) {


    val labelColor = MaterialTheme.colorScheme.onSurface
    val isYearly = uiState.selectedPeriod.weeks >= 52

    val startDate = remember(uiState.selectedPeriod, today) {
        val base = today.minusWeeks(uiState.selectedPeriod.weeks.toLong())
        if (isYearly) base.withDayOfMonth(1)
        else base.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    }
    // Window length matching plotted series bounds exactly (regel 12).
    val periodDays = ChronoUnit.DAYS.between(startDate, today).toInt()
    if (!uiState.hasOneRMData) {
        EmptyChartPlaceholder("Log working sets to start strength curve", modifier)
        return
    }


    // Yearly x is a month index, so one label per month is one label per entry; the shorter
    // periods carry a daily x, so a week is seven. Different numbers, same weekly cadence on
    // screen — which is the point, and why they are written next to each other.
    val tickSpacing = if (isYearly) 1 else weeksPerTick(uiState.selectedPeriod.weeks) * 7

    // The kg step both the range and the labels are built from. AnalyticsUiState.strengthYRange
    // was added for this and then never read, so the axis fell back to Vico choosing a step from
    // the plot height — the same thing the Form Gap axis had to be rescued from.
    val yStep = remember(uiState.strengthYRange) {
        val range = uiState.strengthYRange
        AxisScale.niceKgStep(
            if (range != null) (range.second - range.first).toDouble() else 0.0
        )
    }

    val rangeProvider = remember(isYearly, periodDays, startDate, today, yStep) {
        object : CartesianLayerRangeProvider {
            override fun getMinX(minX: Double, maxX: Double, extraStore: ExtraStore) = 0.0
            override fun getMaxX(minX: Double, maxX: Double, extraStore: ExtraStore): Double {
                return if (isYearly) {
                    // Month-index space matching ViewModel's month count.
                    ChronoUnit.MONTHS.between(
                        startDate,
                        today.withDayOfMonth(1)
                    ).toDouble()
                } else {
                    periodDays.toDouble()
                }
            }
            // Snaps y-range to multiples of yStep.
            override fun getMinY(minY: Double, maxY: Double, extraStore: ExtraStore) =
                AxisScale.snapRange(minY, maxY, yStep, floorAtZero = true).start

            override fun getMaxY(minY: Double, maxY: Double, extraStore: ExtraStore) =
                AxisScale.snapRange(minY, maxY, yStep, floorAtZero = true).endInclusive
        }
    }

    val bottomAxis = HorizontalAxis.rememberBottom(
        label = rememberTextComponent(color = labelColor, textSize = IronLogAxisLabel.fontSize),
        guideline = null,
        valueFormatter = { _, value, _ ->
            // yearly x is a month index (truncate the intra-month fraction); non-yearly x is days.
            val date = if (isYearly) startDate.plusMonths(value.toLong())
            else startDate.plusDays(value.toLong())
            if (isYearly) {
                when (date.month) {
                    Month.JANUARY -> "J"; Month.FEBRUARY -> "F"; Month.MARCH -> "M"
                    Month.APRIL -> "A"; Month.MAY -> "M"; Month.JUNE -> "J"
                    Month.JULY -> "J"; Month.AUGUST -> "A"; Month.SEPTEMBER -> "S"
                    Month.OCTOBER -> "O"; Month.NOVEMBER -> "N"; Month.DECEMBER -> "D"
                    else -> "·"
                }
            } else {
                val weekNum = date.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)
                val startYear = startDate.year
                val currentYear = date.year
                if (currentYear != startYear) "$currentYear-W$weekNum"
                else "W$weekNum"
            }
        },
        itemPlacer = remember(tickSpacing) {
            // Both branches used to be spelled out here, and the yearly one hardcoded 1 while
            // tickSpacing computed 30 for that case — a number nothing read. One expression now.
            HorizontalAxis.ItemPlacer.aligned(
                spacing = { tickSpacing },
                addExtremeLabelPadding = true
            )
        }
    )


    val zoomState = rememberVicoZoomState(initialZoom = Zoom.Content, zoomEnabled = false)
    val markerFormatter = remember(startDate, isYearly) {
        analyticsMarkerFormatter(
            xLabel = { markerXLabel(startDate, isYearly, it) },
            yLabel = { "%.1f kg".format(Locale.US, it) },
            seriesNames = listOf("Est. 1RM", "EMA Trend", "Lifted PR")
        )
    }
    AnalyticsCard(modifier = modifier, title = "Estimated 1RM (kg)") {
        Column {
            // Distance to PR displayed directly when historical PR is available.
            val pr = uiState.historicalPR
            val latest = uiState.latestOneRM
            if (pr != null && pr > 0.0 && latest != null && latest > 0f) {
                val gap = pr.toFloat() - latest
                // Difference relative to historical PR.
                val atPr = gap in -0.05f..0.05f
                val aboveMeasured = gap < -0.05f
                Text(
                    text = when {
                        aboveMeasured -> String.format(Locale.US, "Est. above PR · %.1f kg", pr)
                        atPr -> String.format(Locale.US, "At PR · %.1f kg", pr)
                        else -> String.format(Locale.US, "%.1f kg from PR · %.1f kg", gap, pr)
                    },
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = DataFontFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.SemiBold,
                    // onTint ensures WCAG >= 4.5:1 contrast against card background.
                    color = if (atPr || aboveMeasured) signalPalette(SignalRole.SUCCESS).onTint
                    else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
            Row(
                modifier = Modifier.padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendItem(
                    color = ChartLine.copy(alpha = 0.6f),
                    text = "Est. 1RM",
                    style = LegendStyle.Dot
                )
                LegendItem(color = ChartLine, text = "EMA Trend", style = LegendStyle.SolidLine)
                if (pr != null && pr > 0.0) {
                    LegendItem(
                        color = signalPalette(SignalRole.SUCCESS).base,
                        text = "Lifted PR",
                        style = LegendStyle.DashedLine
                    )
                }
            }
            // Rebuilds host when yStep changes to snap axis correctly.
            key(yStep) {
            CartesianChartHost(
                chart = rememberCartesianChart(
                    rememberLineCartesianLayer(
                        lineProvider = series(

                            LineCartesianLayer.rememberLine(
                                fill = LineCartesianLayer.LineFill.single(fill(Color.Transparent)),
                                pointProvider = LineCartesianLayer.PointProvider.single(
                                    LineCartesianLayer.point(
                                        component = rememberShapeComponent(
                                            shape = CorneredShape.Pill,
                                            fill = fill(ChartLine.copy(alpha = 0.6f))
                                        ),
                                        size = 5.dp
                                    )
                                )
                            ),

                            LineCartesianLayer.rememberLine(
                                fill = LineCartesianLayer.LineFill.single(fill(ChartLine)),
                                stroke = LineCartesianLayer.LineStroke.continuous(thickness = 3.dp)
                            ),

                            LineCartesianLayer.rememberLine(
                                fill = LineCartesianLayer.LineFill.single(
                                    fill(
                                        // Must stay the legend's colour; going through the role
                                        // is what guarantees the two cannot drift apart.
                                        signalPalette(SignalRole.SUCCESS).base.copy(
                                            alpha = 0.6f
                                        )
                                    )
                                ),
                                stroke = LineCartesianLayer.LineStroke.dashed(
                                    thickness = 1.5.dp,
                                    dashLength = 4.dp,
                                    gapLength = 4.dp
                                )
                            )
                        ),
                        rangeProvider = rangeProvider
                    ),
                    startAxis = VerticalAxis.rememberStart(
                        label = rememberTextComponent(
                            color = labelColor,
                            textSize = IronLogAxisLabel.fontSize,
                            minWidth = AxisLabelMinWidth
                        ),
                        guideline = rememberLineComponent(
                            fill = fill(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f)),
                            thickness = 1.dp
                        ),
                        // Rounding prevents truncation bias on integer kg labels.
                        valueFormatter = { _, value, _ -> "${Math.round(value)} kg" },
                        itemPlacer = remember(yStep) {
                            VerticalAxis.ItemPlacer.step({ yStep }, true)
                        }
                    ),

                    bottomAxis = bottomAxis,
                    marker = rememberAnalyticsMarker(markerFormatter),
                    // Constant 1.0 step avoids GCD collapsing labels when sessions are sparse.
                    getXStep = { 1.0 }
                ),
                modelProducer = strengthModelProducer,
                zoomState = zoomState,
                // A10: charts are invisible to TalkBack — Vico handles touch itself, so the
                // marker bubble is the only route to an exact value and it is touch-only.
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .semantics {
                        contentDescription = buildString {
                            append("Estimated 1RM")
                            uiState.latestOneRM?.let {
                                append(String.format(Locale.US, ", latest %.1f kg", it))
                            }
                            uiState.historicalPR?.takeIf { it > 0.0 }?.let { pr ->
                                append(String.format(Locale.US, ", PR %.1f kg", pr))
                            }
                            if (uiState.latestOneRM == null && uiState.historicalPR == null) {
                                append(" chart")
                            }
                        }
                    }
            )
            }
        }
    }
}

/**
 * Bodyweight against e1RM/bodyweight on dual y-axes sharing common x-space.
 */
@Composable
internal fun RelativeStrengthCard(
    uiState: AnalyticsUiState,
    relativeStrengthModelProducer: CartesianChartModelProducer,
    modifier: Modifier = Modifier,
    onLogBodyweight: ((Double, LocalDate) -> Unit)? = null,
    // A parameter so a screenshot golden can pin it. Without that the week labels and the
    // window's right edge move every day and the image never matches twice.
    clockToday: LocalDate = LocalDate.now()
) {
    val trend = uiState.relativeStrength
    var showLogWeightSheet by remember { mutableStateOf(false) }

    if (showLogWeightSheet) {
        LogBodyweightSheet(
            latestBodyweight = trend.latestBodyweight,
            onDismiss = { showLogWeightSheet = false },
            onSave = { weight, date ->
                onLogBodyweight?.invoke(weight, date)
            }
        )
    }

    // `hasData` already means "both layers have a series" — the same flag the ViewModel gates its
    // Vico transaction on, so the host is never composed against a producer that was skipped.
    if (!trend.hasData) {
        AnalyticsCard(
            modifier = modifier,
            title = "Relative Strength (× bodyweight)",
            trailing = {
                val haptic = LocalHapticFeedback.current
                Box(
                    modifier = Modifier.defaultMinSize(
                        minWidth = SecondaryActionHeight,
                        minHeight = SecondaryActionHeight
                    ),
                    contentAlignment = Alignment.Center
                ) {
                    IronLogTertiaryButton(
                        onClick = {
                            haptic.perform(TouchRole.TICK)
                            showLogWeightSheet = true
                        },
                        height = 28.dp,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        shape = IronLogCompactShape
                    ) {
                        Text(
                            text = "+ Log",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                    }
                }
            }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 88.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Log bodyweight to track relative strength",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    val labelColor = MaterialTheme.colorScheme.onSurface
    val isYearly = uiState.selectedPeriod.weeks >= 52
    val today = clockToday
    val startDate = remember(uiState.selectedPeriod, today) {
        val base = today.minusWeeks(uiState.selectedPeriod.weeks.toLong())
        if (isYearly) base.withDayOfMonth(1)
        else base.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    }
    // R1 again: the window we were given, not the one its name implies. Must match the
    // calculator's own maxX or the last point falls outside the plot.
    val periodDays = ChronoUnit.DAYS.between(startDate, today).toInt()
    val tickSpacing = if (isYearly) 1 else weeksPerTick(uiState.selectedPeriod.weeks) * 7

    val kgStep = remember(trend.kgRange) {
        AxisScale.niceKgStep(trend.kgRange?.let { (it.second - it.first).toDouble() } ?: 0.0)
    }
    val ratioStep = remember(trend.ratioRange) {
        AxisScale.niceRatioStep(trend.ratioRange?.let { (it.second - it.first).toDouble() } ?: 0.0)
    }

    // Two providers, one per layer. Both x-bounds are identical on purpose — the two layers share
    // the bottom axis, and a difference there would slide one curve against the other.
    val kgRangeProvider = remember(isYearly, periodDays, startDate, today, kgStep) {
        object : CartesianLayerRangeProvider {
            override fun getMinX(minX: Double, maxX: Double, extraStore: ExtraStore) = 0.0
            override fun getMaxX(minX: Double, maxX: Double, extraStore: ExtraStore): Double =
                if (isYearly)
                    ChronoUnit.MONTHS.between(startDate, today.withDayOfMonth(1)).toDouble()
                else periodDays.toDouble()

            // No floorAtZero: an axis from 0 kg would flatten a lifter's whole weight history
            // into the top eighth of the plot.
            override fun getMinY(minY: Double, maxY: Double, extraStore: ExtraStore) =
                AxisScale.snapRange(minY, maxY, kgStep).start

            override fun getMaxY(minY: Double, maxY: Double, extraStore: ExtraStore) =
                AxisScale.snapRange(minY, maxY, kgStep).endInclusive
        }
    }
    val ratioRangeProvider = remember(isYearly, periodDays, startDate, today, ratioStep) {
        object : CartesianLayerRangeProvider {
            override fun getMinX(minX: Double, maxX: Double, extraStore: ExtraStore) = 0.0
            override fun getMaxX(minX: Double, maxX: Double, extraStore: ExtraStore): Double =
                if (isYearly)
                    ChronoUnit.MONTHS.between(startDate, today.withDayOfMonth(1)).toDouble()
                else periodDays.toDouble()

            override fun getMinY(minY: Double, maxY: Double, extraStore: ExtraStore) =
                AxisScale.snapRange(minY, maxY, ratioStep).start

            override fun getMaxY(minY: Double, maxY: Double, extraStore: ExtraStore) =
                AxisScale.snapRange(minY, maxY, ratioStep).endInclusive
        }
    }

    val bottomAxis = HorizontalAxis.rememberBottom(
        label = rememberTextComponent(color = labelColor, textSize = IronLogAxisLabel.fontSize),
        guideline = null,
        valueFormatter = { _, value, _ ->
            val date = if (isYearly) startDate.plusMonths(value.toLong())
            else startDate.plusDays(value.toLong())
            if (isYearly) {
                when (date.month) {
                    Month.JANUARY -> "J"; Month.FEBRUARY -> "F"; Month.MARCH -> "M"
                    Month.APRIL -> "A"; Month.MAY -> "M"; Month.JUNE -> "J"
                    Month.JULY -> "J"; Month.AUGUST -> "A"; Month.SEPTEMBER -> "S"
                    Month.OCTOBER -> "O"; Month.NOVEMBER -> "N"; Month.DECEMBER -> "D"
                    else -> "·"
                }
            } else {
                val weekNum = date.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)
                if (date.year != startDate.year) "${date.year}-W$weekNum" else "W$weekNum"
            }
        },
        itemPlacer = remember(tickSpacing) {
            HorizontalAxis.ItemPlacer.aligned(
                spacing = { tickSpacing },
                addExtremeLabelPadding = true
            )
        }
    )

    // Teal is already the app's second data hue (sleep debt, on the other tab); the ratio takes
    // the primary blue because it is what this card is for. A third hue would be the palette
    // drift SignalRole was introduced to stop.
    val bodyweightColor = ChartSleep
    val ratioColor = ChartLine

    val weighInDots = LineCartesianLayer.rememberLine(
        fill = LineCartesianLayer.LineFill.single(fill(Color.Transparent)),
        pointProvider = LineCartesianLayer.PointProvider.single(
            LineCartesianLayer.point(
                component = rememberShapeComponent(
                    shape = CorneredShape.Pill,
                    fill = fill(bodyweightColor)
                ),
                size = 5.dp
            )
        )
    )
    // Dashed line indicates interpolated weigh-in intervals on non-yearly views.
    val bodyweightLine = LineCartesianLayer.rememberLine(
        fill = LineCartesianLayer.LineFill.single(fill(bodyweightColor)),
        stroke = if (isYearly) {
            LineCartesianLayer.LineStroke.continuous(thickness = 2.dp)
        } else {
            LineCartesianLayer.LineStroke.dashed(
                thickness = 2.dp, dashLength = 5.dp, gapLength = 3.dp
            )
        }
    )
    val ratioLine = LineCartesianLayer.rememberLine(
        fill = LineCartesianLayer.LineFill.single(fill(ratioColor)),
        stroke = LineCartesianLayer.LineStroke.continuous(thickness = 3.dp)
    )
    // Built from the same `trend` the ViewModel emitted its series from, in the same order.
    val kgLines = buildList {
        if (trend.weighInX.isNotEmpty()) add(weighInDots)
        repeat(trend.bodyweightSegments.size) { add(bodyweightLine) }
    }
    val showRatio = trend.hasRatioLine
    val ratioLines = List(trend.ratioSegments.size) { ratioLine }

    val zoomState = rememberVicoZoomState(initialZoom = Zoom.Content, zoomEnabled = false)
    val markerFormatter = remember(startDate, isYearly) {
        relativeStrengthMarkerFormatter(startDate, isYearly)
    }

    AnalyticsCard(
        modifier = modifier,
        title = "Relative Strength (× bodyweight)",
        trailing = {
            val haptic = LocalHapticFeedback.current
            Box(
                modifier = Modifier.defaultMinSize(
                    minWidth = SecondaryActionHeight,
                    minHeight = SecondaryActionHeight
                ),
                contentAlignment = Alignment.Center
            ) {
                IronLogTertiaryButton(
                    onClick = {
                        haptic.perform(TouchRole.TICK)
                        showLogWeightSheet = true
                    },
                    height = 28.dp,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    shape = IronLogCompactShape
                ) {
                    Text(
                        text = "+ Log",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                }
            }
        }
    ) {
        Column {
            Text(
                // A6: the yearly view aggregates measured weigh-ins to monthly averages and
                // fills nothing, so it must not promise a fill.
                text = if (isYearly) "Monthly averages of your weigh-ins"
                else "Weigh-ins as dots · gaps up to " +
                        "${RelativeStrengthCalculator.MAX_GAP_DAYS} days filled",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp)
            )
            val ratio = trend.latestRatio
            val bodyweight = trend.latestBodyweight
            if (ratio != null && bodyweight != null) {
                val isMeasured = trend.latestRatioMeasured
                Text(
                    text = if (isMeasured) {
                        String.format(Locale.US, "%.2f× BW · %.1f kg", ratio, bodyweight)
                    } else {
                        String.format(Locale.US, "~%.2f× BW · %.1f kg", ratio, bodyweight)
                    },
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = DataFontFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = if (isMeasured) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isMeasured) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
            Row(
                modifier = Modifier.padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // A5: the unit IS the axis attribution — the left axis prints kg, the right ×.
                LegendItem(
                    color = bodyweightColor,
                    text = "Bodyweight (kg)",
                    style = LegendStyle.Dot
                )
                if (showRatio) {
                    LegendItem(
                        color = ratioColor,
                        text = "e1RM / BW (×)",
                        style = LegendStyle.SolidLine
                    )
                }
            }
            // Same reason as StrengthCard: a step change must rebuild the host, or the range
            // stays snapped to the old step while the axis already uses the new one.
            key(kgStep, ratioStep, showRatio) {
            // Rebuilds chart when step or ratio visibility changes.
                val kgLayer = rememberLineCartesianLayer(
                    lineProvider = series(kgLines),
                    rangeProvider = kgRangeProvider,
                    verticalAxisPosition = Axis.Position.Vertical.Start
                )
                val startAxis = VerticalAxis.rememberStart(
                    label = rememberTextComponent(
                        color = labelColor,
                        textSize = IronLogAxisLabel.fontSize,
                        minWidth = AxisLabelMinWidth
                    ),
                    guideline = rememberLineComponent(
                        fill = fill(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f)),
                        thickness = 1.dp
                    ),
                    valueFormatter = { _, value, _ -> "${Math.round(value)} kg" },
                    itemPlacer = remember(kgStep) {
                        VerticalAxis.ItemPlacer.step({ kgStep }, true)
                    }
                )
                val marker = rememberAnalyticsMarker(markerFormatter)
                val chart = if (showRatio) {
                    rememberCartesianChart(
                        kgLayer,
                        rememberLineCartesianLayer(
                            lineProvider = series(ratioLines),
                            rangeProvider = ratioRangeProvider,
                            verticalAxisPosition = Axis.Position.Vertical.End
                        ),
                        startAxis = startAxis,
                        endAxis = VerticalAxis.rememberEnd(
                            label = rememberTextComponent(
                                color = labelColor,
                                textSize = IronLogAxisLabel.fontSize
                            ),
                            guideline = null,
                            valueFormatter = { _, value, _ ->
                                String.format(Locale.US, "%.2f×", value)
                            },
                            itemPlacer = remember(ratioStep) {
                                VerticalAxis.ItemPlacer.step({ ratioStep }, true)
                            }
                        ),
                        bottomAxis = bottomAxis,
                        marker = marker,
                        getXStep = { 1.0 }
                    )
                } else {
                    rememberCartesianChart(
                        kgLayer,
                        startAxis = startAxis,
                        bottomAxis = bottomAxis,
                        marker = marker,
                        getXStep = { 1.0 }
                    )
                }
                CartesianChartHost(
                    chart = chart,
                    modelProducer = relativeStrengthModelProducer,
                    zoomState = zoomState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .semantics {
                            contentDescription = buildString {
                                append("Relative strength")
                                if (trend.latestRatio != null) {
                                    append(String.format(Locale.US, ", latest %.2f× bodyweight", trend.latestRatio))
                                }
                                if (trend.latestBodyweight != null) {
                                    append(String.format(Locale.US, ", bodyweight %.1f kg", trend.latestBodyweight))
                                }
                                if (trend.latestRatio == null && trend.latestBodyweight == null) {
                                    append(" chart")
                                }
                            }
                        }
                )
            }
        }
    }
}

/**
 * Dual-layer marker formatting both bodyweight (kg) and ratio (x) series.
 */
private fun relativeStrengthMarkerFormatter(
    startDate: LocalDate,
    isYearly: Boolean
): DefaultCartesianMarker.ValueFormatter = DefaultCartesianMarker.ValueFormatter { _, targets ->
    val lineTargets = targets.filterIsInstance<LineCartesianLayerMarkerTarget>()
    if (lineTargets.isEmpty()) return@ValueFormatter ""
    val x = lineTargets.first().points.firstOrNull()?.entry?.x
    val kg = lineTargets.getOrNull(0)?.points?.firstOrNull()?.entry?.y
    val ratio = lineTargets.getOrNull(1)?.points?.firstOrNull()?.entry?.y
    buildString {
        if (x != null) append(markerXLabel(startDate, isYearly, x.toFloat()))
        if (kg != null) {
            if (isNotEmpty()) append(" · ")
            append(String.format(Locale.US, "%.1f kg", kg))
        }
        if (ratio != null) {
            if (isNotEmpty()) append(" · ")
            append(String.format(Locale.US, "%.2f×", ratio))
        }
    }
}

private fun analyticsMarkerFormatter(
    xLabel: (Float) -> String,
    yLabel: (Float) -> String,
    seriesNames: List<String>
): DefaultCartesianMarker.ValueFormatter = DefaultCartesianMarker.ValueFormatter { _, targets ->
    if (targets.isEmpty()) return@ValueFormatter ""
    // Vico entry.x / entry.y are Double — cast at the boundary so the lambdas stay Float-typed.
    val x: Double? = when (val t = targets.first()) {
        is LineCartesianLayerMarkerTarget -> t.points.firstOrNull()?.entry?.x
        is ColumnCartesianLayerMarkerTarget -> t.columns.firstOrNull()?.entry?.x
        else -> null
    }
    val pairs = mutableListOf<Pair<String?, String>>() // (seriesName?, valueString) in series order
    targets.forEach { t ->
        when (t) {
            is LineCartesianLayerMarkerTarget -> t.points.forEachIndexed { i, p ->
                seriesNames.getOrNull(i)?.let { name ->
                    pairs.add(name to yLabel(p.entry.y.toFloat()))
                }
            }

            is ColumnCartesianLayerMarkerTarget -> t.columns.forEach { c ->
                pairs.add(null to yLabel(c.entry.y.toFloat()))
            }

            else -> Unit
        }
    }
    if (x == null && pairs.isEmpty()) return@ValueFormatter ""
    val xStr = x?.let { xLabel(it.toFloat()) }
    val firstFormatted = pairs.firstOrNull()?.let { (n, v) -> if (n != null) "$n $v" else v }
    val firstLine = when {
        xStr != null && firstFormatted != null -> "$xStr · $firstFormatted"
        xStr != null -> xStr
        else -> firstFormatted.orEmpty()
    }
    buildString {
        append(firstLine)
        for (i in 1 until pairs.size) {
            append('\n')
            val (n, v) = pairs[i]
            append(if (n != null) "$n $v" else v)
        }
    }
}

// N3: a bubble x-label more readable than the 1-letter axis tick ("Oct '25" / "W41"), since the
// bubble has room the axis does not.
private fun markerXLabel(startDate: LocalDate, isYearly: Boolean, value: Float): String {
    val date = if (isYearly) startDate.plusMonths(value.toLong())
    else startDate.plusDays(value.toLong())
    return if (isYearly) {
        date.format(DateTimeFormatter.ofPattern("MMM ''yy", Locale.ENGLISH))
    } else {
        val weekNum = date.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)
        if (date.year != startDate.year) "${date.year}-W$weekNum" else "W$weekNum"
    }
}

@Composable
private fun rememberAnalyticsMarker(
    valueFormatter: DefaultCartesianMarker.ValueFormatter
): CartesianMarker {
    val labelComponent = rememberTextComponent(
        color = MaterialTheme.colorScheme.onSurface,
        background = rememberShapeComponent(
            shape = CorneredShape.Pill,
            fill = fill(MaterialTheme.colorScheme.surfaceVariant)
        ),
        padding = insets(horizontal = 8.dp, vertical = 4.dp),
        // Uses token fontSize for consistent axis tier sizing.
        textSize = IronLogAxisLabel.fontSize,
        // Multi-line budget for bubble displaying x-label and series values.
        lineCount = MARKER_MAX_LINES
    )
    val indicatorComponent = rememberShapeComponent(
        shape = CorneredShape.Pill,
        fill = fill(MaterialTheme.colorScheme.primary)
    )
    val guidelineComponent = rememberLineComponent(
        fill = fill(MaterialTheme.colorScheme.outlineVariant),
        thickness = 1.dp
    )
    return rememberDefaultCartesianMarker(
        label = labelComponent,
        valueFormatter = valueFormatter,
        // AroundPoint avoids reserving fixed top margin when marker is idle.
        labelPosition = DefaultCartesianMarker.LabelPosition.AroundPoint,
        indicator = { indicatorComponent },
        guideline = guidelineComponent
    )
}


/**
 * Surveyed fatigue, stress and sleep trends over the selected period.
 */
@Composable
private fun ReadinessCard(
    uiState: AnalyticsUiState,
    readinessModelProducer: CartesianChartModelProducer,
    modifier: Modifier = Modifier,
    today: LocalDate = LocalDate.now()
) {
    val channels = uiState.readinessChannels
    if (!channels.hasAny) {
        EmptyChartPlaceholder(
            "Log sleep and stress to track readiness",
            modifier
        )
        return
    }
    val labelColor = MaterialTheme.colorScheme.onSurface
    val isYearly = uiState.selectedPeriod.weeks >= 52
    val startDate = remember(uiState.selectedPeriod, today) {
        val base = today.minusWeeks(uiState.selectedPeriod.weeks.toLong())
        if (isYearly) base.withDayOfMonth(1)
        else base.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    }
    // Real window length matching plotted series range (regel 12).
    val periodDays = ChronoUnit.DAYS.between(startDate, today).toInt()

    // Fixed 0..10. The scale is bounded by definition, so pinning it keeps the line's height
    // meaningful when switching periods instead of silently rescaling to whatever was logged.
    val rangeProvider = remember(isYearly, periodDays, startDate, today) {
        object : CartesianLayerRangeProvider {
            override fun getMinX(minX: Double, maxX: Double, extraStore: ExtraStore) = 0.0
            override fun getMaxX(minX: Double, maxX: Double, extraStore: ExtraStore): Double =
                if (isYearly)
                    ChronoUnit.MONTHS.between(startDate, today.withDayOfMonth(1)).toDouble()
                else periodDays.toDouble()

            override fun getMinY(minY: Double, maxY: Double, extraStore: ExtraStore) = 0.0
            override fun getMaxY(minY: Double, maxY: Double, extraStore: ExtraStore) =
                ReadinessTrendCalculator.WORST.toDouble()
        }
    }
    // Tick cadence from weeksPerTick aligned with start axis label reservation.
    val bottomAxis = HorizontalAxis.rememberBottom(
        label = rememberTextComponent(color = labelColor, textSize = IronLogAxisLabel.fontSize),
        guideline = null,
        valueFormatter = { _, value, _ ->
            if (isYearly) {
                val date = startDate.plusMonths(value.toLong())
                when (date.month) {
                    Month.JANUARY -> "J"; Month.FEBRUARY -> "F"; Month.MARCH -> "M"
                    Month.APRIL -> "A"; Month.MAY -> "M"; Month.JUNE -> "J"
                    Month.JULY -> "J"; Month.AUGUST -> "A"; Month.SEPTEMBER -> "S"
                    Month.OCTOBER -> "O"; Month.NOVEMBER -> "N"; Month.DECEMBER -> "D"
                    else -> ""
                }
            } else {
                val date = startDate.plusDays(value.toLong())
                val weekNum = date.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)
                if (date.year != startDate.year) "${date.year}-W$weekNum" else "W$weekNum"
            }
        },
        itemPlacer = remember(isYearly, periodDays) {
            HorizontalAxis.ItemPlacer.aligned(
                spacing = { if (isYearly) 1 else weeksPerTick(uiState.selectedPeriod.weeks) * 7 },
                addExtremeLabelPadding = true
            )
        }
    )

    val fatigueColor = ChartLine
    // Orange is a data-series colour and nothing else now. It used to double as the readiness
    // warning tint, which is exactly what the theme's K12 note forbids: a chart line the same
    // hue as a status badge reads as an alarm. WARNING is amber; orange belongs to this series.
    val stressColor = SignalOrange
    val sleepColor = ChartSleep
    val zoomState = rememberVicoZoomState(initialZoom = Zoom.Content, zoomEnabled = false)
    val markerFormatter = remember(startDate, isYearly, channels) {
        analyticsMarkerFormatter(
            xLabel = { markerXLabel(startDate, isYearly, it) },
            yLabel = { "%.1f".format(Locale.US, it) },
            seriesNames = buildList {
                if (channels.fatigue) add("Session RPE")
                if (channels.stress) add("Life stress")
                if (channels.sleep) add("Sleep debt")
            }
        )
    }

    // Built OUTSIDE buildList on purpose: inside it the receiver is a MutableList, and Vico's
    // fill(Color) then resolves to kotlin.collections.fill instead — which returns Unit and
    // fails with a type error several lines away from the actual cause.
    val fatigueLine = LineCartesianLayer.rememberLine(
        fill = LineCartesianLayer.LineFill.single(fill(fatigueColor)),
        stroke = LineCartesianLayer.LineStroke.continuous(thickness = 3.dp)
    )
    val stressLine = LineCartesianLayer.rememberLine(
        fill = LineCartesianLayer.LineFill.single(fill(stressColor)),
        stroke = LineCartesianLayer.LineStroke.continuous(thickness = 2.dp)
    )
    val sleepLine = LineCartesianLayer.rememberLine(
        fill = LineCartesianLayer.LineFill.single(fill(sleepColor)),
        stroke = LineCartesianLayer.LineStroke.dashed(
            thickness = 2.dp, dashLength = 5.dp, gapLength = 3.dp
        )
    )
    // Same flags and same order the ViewModel used to emit the series, so colours cannot drift
    // onto the wrong channel when a question goes unanswered.
    val lines = listOfNotNull(
        fatigueLine.takeIf { channels.fatigue },
        stressLine.takeIf { channels.stress },
        sleepLine.takeIf { channels.sleep }
    )

    AnalyticsCard(modifier = modifier, title = "Reported Readiness") {
        Column {
            Text(
                text = "Readiness trend · RPE 8 target",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp)
            )
            ReadinessLegend(
                channels = channels,
                fatigueColor = fatigueColor,
                stressColor = stressColor,
                sleepColor = sleepColor,
                modifier = Modifier.padding(vertical = 4.dp)
            )
            CartesianChartHost(
                chart = rememberCartesianChart(
                    rememberLineCartesianLayer(
                        // List overload — the line list and the emitted series are associated
                        // by index, and both are built from uiState.readinessChannels.
                        lineProvider = series(lines),
                        rangeProvider = rangeProvider
                    ),
                    startAxis = VerticalAxis.rememberStart(
                        label = rememberTextComponent(
                            color = labelColor,
                            textSize = IronLogAxisLabel.fontSize,
                            minWidth = AxisLabelMinWidth
                        ),
                        guideline = rememberLineComponent(
                            fill = fill(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f)),
                            thickness = 1.dp
                        ),
                        valueFormatter = { _, value, _ -> "${Math.round(value)}" },
                        itemPlacer = remember { VerticalAxis.ItemPlacer.step({ 2.0 }, true) }
                    ),
                    bottomAxis = bottomAxis,
                    marker = rememberAnalyticsMarker(markerFormatter)
                ),
                modelProducer = readinessModelProducer,
                zoomState = zoomState,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .semantics {
                        contentDescription = buildString {
                            append("Reported readiness")
                            val activeChannels = buildList {
                                if (channels.sleep) add("sleep debt")
                                if (channels.stress) add("life stress")
                                if (channels.fatigue) add("session RPE")
                            }
                            if (activeChannels.isNotEmpty()) {
                                append(": ")
                                append(activeChannels.joinToString(", "))
                            }
                            if (uiState.readinessVerdict.headline.isNotBlank()) {
                                append(". Status: ")
                                append(uiState.readinessVerdict.headline)
                            }
                        }
                    }
            )
        }
    }
}

@Composable
private fun VolumeCard(
    uiState: AnalyticsUiState,
    volumeModelProducer: CartesianChartModelProducer,
    kpiData: AnalyticsKpiData,
    modifier: Modifier = Modifier,
    today: LocalDate = LocalDate.now()
) {
    val isMonthly = uiState.selectedPeriod.weeks >= 52
    val periodDays = uiState.selectedPeriod.weeks * 7

    val startDate = remember(uiState.selectedPeriod, today) {
        val base = today.minusWeeks(uiState.selectedPeriod.weeks.toLong())
        if (isMonthly) base.withDayOfMonth(1)
        else base.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    }

    if (!uiState.hasVolumeData) {
        EmptyChartPlaceholder("Log completed sets to track weekly volume", modifier)
        return
    }

    val labelColor = MaterialTheme.colorScheme.onSurface

    // One step for the range and the labels alike. It used to be computed inside getMaxY, where
    // the item placer could not see it: the top of the axis landed on a round tonnage while
    // everything below it was subdivided by Vico on its own terms.
    val yStep = remember(uiState.volumeYMax) {
        AxisScale.niceVolumeStep((uiState.volumeYMax ?: 0f).toDouble())
    }

    val rangeProvider = remember(isMonthly, periodDays, startDate, today, yStep) {
        object : CartesianLayerRangeProvider {
            override fun getMinX(minX: Double, maxX: Double, extraStore: ExtraStore) = 0.0
            override fun getMaxX(minX: Double, maxX: Double, extraStore: ExtraStore): Double =
                if (isMonthly) {
                    // Month span through current month inclusive.
                    ChronoUnit.MONTHS.between(
                        startDate.withDayOfMonth(1),
                        today.withDayOfMonth(1)
                    ).toDouble()
                } else {
                    (periodDays - 1).toDouble()
                }

            override fun getMinY(minY: Double, maxY: Double, extraStore: ExtraStore) = 0.0
            override fun getMaxY(minY: Double, maxY: Double, extraStore: ExtraStore): Double {
                val maxVal = if (maxY <= 0.0) yStep else maxY
                return Math.ceil(maxVal / yStep) * yStep
            }
        }
    }

    // Volume carries one entry per WEEK where the line charts carry one per day, so the shared
    // cadence from [weeksPerTick] applies here without the ×7. It is only comparable to their
    // spacing because the ViewModel emits weekly columns — change that and this must change.
    val forcedSpacing = if (isMonthly) 1 else weeksPerTick(uiState.selectedPeriod.weeks)

    val bottomAxis = HorizontalAxis.rememberBottom(
        label = rememberTextComponent(color = labelColor, textSize = IronLogAxisLabel.fontSize),
        guideline = null,
        valueFormatter = { _, value, _ ->
            if (isMonthly) {
                val date = startDate.plusMonths(value.toLong())
                when (date.month) {
                    Month.JANUARY -> "J"; Month.FEBRUARY -> "F"; Month.MARCH -> "M"
                    Month.APRIL -> "A"; Month.MAY -> "M"; Month.JUNE -> "J"
                    Month.JULY -> "J"; Month.AUGUST -> "A"; Month.SEPTEMBER -> "S"
                    Month.OCTOBER -> "O"; Month.NOVEMBER -> "N"; Month.DECEMBER -> "D"
                    else -> ""
                }
            } else {
                val date = startDate.plusDays(value.toLong())
                val weekNum = date.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)
                val startYear = startDate.year
                val currentYear = date.year
                if (currentYear != startYear) "$currentYear-W$weekNum"
                else "W$weekNum"
            }
        },
        // Keyed on the spacing. It was an unkeyed `remember`, which was harmless only while the
        // value was the constant 1; now that it varies by period, an unkeyed one would hold the
        // first period's placer for the life of the composition.
        itemPlacer = remember(forcedSpacing) {
            HorizontalAxis.ItemPlacer.aligned(
                spacing = { forcedSpacing }, addExtremeLabelPadding = true
            )
        })

        val zoomState = rememberVicoZoomState(
            initialZoom = Zoom.Content,
    zoomEnabled = false
    )
    val markerFormatter = remember(startDate, isMonthly) {
        analyticsMarkerFormatter(
            xLabel = { markerXLabel(startDate, isMonthly, it) },
            yLabel = { "%.1ft".format(Locale.US, it / 1000.0) },
            seriesNames = emptyList() // column layer: single unnamed series -> x · value on line 1
        )
    }
    AnalyticsCard(modifier = modifier, title = "Volume") {
        Column {
            Text(
                text = "Weekly tonnage (completed sets)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 2.dp)
            )
            // Hard set intensity delta compared against previous baseline.
            if (kpiData.baselineWeeks > 0) {
                val intensityText = remember(kpiData) {
                    val sign = if (kpiData.intensityChangePercent >= 0) "+" else ""
                    "Hard sets $sign${
                        String.format(Locale.US, "%.0f", kpiData.intensityChangePercent)
                    }% vs prev ${kpiData.baselineWeeks}w"
                }
                Text(
                    text = intensityText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
            } else {
                Spacer(Modifier.height(10.dp))
            }
            CartesianChartHost(
                chart = rememberCartesianChart(
                    rememberColumnCartesianLayer(
                        columnProvider = ColumnCartesianLayer.ColumnProvider.series(
                            rememberLineComponent(
                                fill = fill(ChartLine),
                                thickness = 12.dp,
                                shape = CorneredShape.rounded(allPercent = 25)
                            )
                        ), rangeProvider = rangeProvider
                    ),
                    startAxis = VerticalAxis.rememberStart(
                        label = rememberTextComponent(
                            color = labelColor,
                            textSize = IronLogAxisLabel.fontSize,
                            minWidth = AxisLabelMinWidth
                        ),
                        guideline = rememberLineComponent(
                            fill = fill(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f)),
                            thickness = 1.dp
                        ),
                        valueFormatter = { _, value, _ ->
                            String.format(
                                Locale.US,
                                "%.1ft",
                                value / 1000.0
                            )
                        },
                        itemPlacer = remember(yStep) {
                            VerticalAxis.ItemPlacer.step({ yStep }, true)
                        }
                    ),
                    bottomAxis = bottomAxis,
                    marker = rememberAnalyticsMarker(markerFormatter)
                ),
                modelProducer = volumeModelProducer,
                zoomState = zoomState,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .semantics {
                        contentDescription = buildString {
                            append("Weekly tonnage")
                            uiState.latestVolumeTonnage?.let {
                                append(String.format(Locale.US, ", latest %.1f tonnes", it / 1000f))
                            }
                            if (kpiData.baselineWeeks > 0) {
                                val sign = if (kpiData.intensityChangePercent >= 0) "+" else ""
                                append(String.format(Locale.US, ", hard sets %s%.0f%% vs prev %dw", sign, kpiData.intensityChangePercent, kpiData.baselineWeeks))
                            }
                            if (uiState.latestVolumeTonnage == null && kpiData.baselineWeeks <= 0) {
                                append(" chart")
                            }
                        }
                    }
            )
        }
    }
}

@Composable
private fun MuscleHeatmapSection(
    title: String,
    rotation: RotationInfo,
    entries: List<MuscleHeatmapEntry>,
    modifier: Modifier = Modifier
) {
    if (entries.isEmpty()) {
        EmptyChartPlaceholder("No sets recorded in rotation", modifier)
        return
    }
    AnalyticsCard(modifier = modifier, title = title) {
        Column {
            Text(
                // Says what the running count means and what it is measured against, because
                // both changed: the window is the rotation, and the target was scaled onto it.
                text = buildString {
                    // Running day count relative to rotation schedule.
                    if (rotation.anchored) append("Day ${rotation.dayInRotation} of ${rotation.lengthDays} · ")
                    append("hard sets vs your ${rotation.lengthDays}-day target")
                    // It follows the rotation and ignores the period picker entirely, so
                    // switching 4 weeks to 1 year leaves every number here byte for byte
                    // identical.
                    append(" — not the selected period")
                    if (!rotation.anchored) append(", rolling ${rotation.lengthDays}-day window")
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 2.dp)
            )
            // The symbols get their own line. Answering "which window is this?" and "what is
            // that tick?" by appending both to the same prose made this the densest block on the
            // screen at four lines. A key is glanced at once; prose is re-read left to right.
            Text(
                text = buildString {
                    // The tick is a shape channel for compliance (see MuscleHeatmapRow) and only
                    // works if the lifter knows what it is. With every muscle under target it
                    // sits at the same x on every row and reads as the end of the track.
                    append("│ target")
                    if (rotation.hasPreviousRotation) append("   ▲▼ vs last rotation")
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            entries.forEachIndexed { index, entry ->
                key(entry.muscleGroup) {
                    MuscleHeatmapRow(entry)
                    if (index < entries.lastIndex) {
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "LOW",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.width(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(0.1f, 0.35f, 0.6f, 0.8f, 1.0f).forEach { intensity ->
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(RoundedCornerShape(1.dp))
                                .background(
                                    heatRampColor(
                                        intensity,
                                        MaterialTheme.colorScheme.outlineVariant
                                    )
                                )
                        )
                    }
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    "HIGH",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}


/**
 * Non-breaking space binding value and unit to prevent awkward wrapping.
 */
private fun count(n: Int, unit: String): String = "$n${BlockOutcome.NBSP}$unit"

private fun plural(n: Int, singular: String): String = if (n == 1) singular else "${singular}s"

/**
 * Labeled KPI row in OverallCard pairing metric name with right-aligned value.
 */
@Composable
private fun OverallRow(
    label: String,
    value: String,
    details: List<String> = emptyList(),
    unit: String? = null
) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = value,
                    // The KpiTile treatment one tier down: titleLarge was a tile's headline, and at
                    // 18sp beside a 14sp label in a row it would outweigh the card's own title.
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = DataFontFamily,
                        fontFeatureSettings = "tnum",
                        fontWeight = FontWeight.Bold
                    ),
                    // A5's exception, unchanged: the figure the lifter reads first keeps full-strength
                    // onSurface. Nothing here is graded good/bad by colour — the tiles' deltas were,
                    // and that judgement moved into the detail line's sign.
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (unit != null) {
                    Text(
                        text = unit,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        details.forEach { detail ->
            Text(
                text = detail,
                // bodySmall Inter for readable prose sentences with embedded numbers.
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.End,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/**
 * OC-01. The Whole Body tab's opening card: key lifts, then how the block was run.
 */
private val KEY_LIFT_DATE_FORMAT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)

@Composable
internal fun OverallCard(
    keyLiftPrs: List<ActualRepPr> = emptyList(),
    onEditKeyLifts: () -> Unit = {},
    frequency: TrainingFrequency?,
    rpe: RpeAdherenceTrend,
    duration: SessionDuration?,
    periodWeeks: Int,
    onSelectLift: (Long) -> Unit = {},
    modifier: Modifier = Modifier
) {
    AnalyticsCard(modifier = modifier, title = "Overall") {
        KeyLiftsSection(
            keyLiftPrs = keyLiftPrs,
            onSelectLift = onSelectLift,
            onEditKeyLifts = onEditKeyLifts
        )

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 8.dp),
            color = MaterialTheme.colorScheme.outlineVariant
        )

        TrainedRow(frequency)
        RpeOnTargetRow(rpe, periodWeeks)
        DurationRow(duration)
    }
}

@Composable
private fun KeyLiftsSection(
    keyLiftPrs: List<ActualRepPr>,
    onSelectLift: (Long) -> Unit,
    onEditKeyLifts: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Key Lifts",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            IconButton(
                onClick = {
                    haptic.perform(TouchRole.TICK)
                    onEditKeyLifts()
                },
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Edit key lifts",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        if (keyLiftPrs.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            ) {
                Text(
                    text = "No key lifts selected",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Tap edit to add key lifts",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            keyLiftPrs.forEach { pr ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(IronLogCompactShape)
                        .clickable {
                            haptic.perform(TouchRole.TICK)
                            onSelectLift(pr.exerciseId)
                        }
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = pr.exerciseName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.width(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${formatWeight(pr.weightKg)}\u00A0kg × ${pr.reps}",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = DataFontFamily,
                                fontFeatureSettings = "tnum",
                                fontWeight = FontWeight.Bold
                            ),
                            color = TextBlue
                        )
                        if (pr.rpe != null) {
                            Text(
                                text = "@${formatRpe(pr.rpe)}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = DataFontFamily,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 4.dp)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = pr.date.format(KEY_LIFT_DATE_FORMAT),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

/**
 * Training frequency: completed sessions count and weekly rate.
 */
@Composable
private fun TrainedRow(frequency: TrainingFrequency?) {
    if (frequency == null || !frequency.hasData) {
        OverallRow("Trained", "—", listOf("No sessions in this period"))
        return
    }
    if (frequency.tooShortToRate) {
        // Raw session count shown when period is shorter than one full week.
        OverallRow(
            label = "Trained",
            value = count(frequency.sessions, plural(frequency.sessions, "session")),
            details = listOf("in ${count(frequency.daysElapsed, "days")}")
        )
        return
    }
    OverallRow(
        label = "Trained",
        value = formatOneDecimal(frequency.sessionsPerWeek),
        details = buildList {
            add(
                "${count(frequency.sessions, plural(frequency.sessions, "session"))} " +
                    "in ${count(frequency.daysElapsed, "days")}"
            )
            // Only when they differ. On a normal week they are the same number, and stating it
            // twice would be the redundant subtitle rule 26 is about — and OC-02's own fault.
            if (frequency.sessions > frequency.trainingDays) {
                add("on ${count(frequency.trainingDays, "training")} ${plural(frequency.trainingDays, "day")}")
            }
        },
        unit = "\u00A0/week"
    )
}

/**
 * Intensity adherence: target RPE compliance and deviation vs program.
 */
@Composable
private fun RpeOnTargetRow(rpe: RpeAdherenceTrend, periodWeeks: Int) {
    val current = rpe.current
    if (current == null || current.rated == 0) {
        // Two different empty states, because the fixes are different: nothing logged at all,
        // versus sets logged without an RPE on them.
        OverallRow(
            label = "RPE on target",
            value = "—",
            details = listOf(
                if (current == null) "No sets logged in this period"
                else "No RPE logged on this period's ${count(current.total, "sets")}"
            )
        )
        return
    }
    val delta = rpe.deltaPercentagePoints
    OverallRow(
        label = "RPE on target",
        // Deliberately NOT graded good/bad by the percentage itself. Exact-match adherence of 40%
        // is normal for a lifter who rounds RPE to whole points, and colouring it red would assert
        // a judgement the number does not support.
        value = "${current.percent}%",
        details = buildList {
            current.avgDeviation?.let {
                // Above target is not "bad" and below is not "good": both are the plan not being
                // followed, and the sign says which way.
                add("${formatSignedRpe(it)}${BlockOutcome.NBSP}RPE points vs plan")
            }
            add(
                if (delta == null) "no previous ${count(periodWeeks, "weeks")} to compare"
                else "${(if (delta > 0) "+" else "")}$delta${BlockOutcome.NBSP}percentage points " +
                    "vs previous ${count(periodWeeks, "weeks")}"
            )
            // Explicit RPE coverage tracked separately from adherence score.
            if (current.rated < current.total) {
                add("${current.rated} of ${count(current.total, "sets")} carried an RPE")
            }
        }
    )
}

/**
 * Mean workout duration when sufficient session timing data is logged.
 */
@Composable
private fun DurationRow(duration: SessionDuration?) {
    if (duration == null || !duration.reliable) return
    OverallRow(
        label = "Duration",
        value = "${duration.averageMinutes}${BlockOutcome.NBSP}min",
        details = listOf(
            "${count(duration.timedSessions, "timed")} ${plural(duration.timedSessions, "session")}"
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun KeyLiftPickerSheet(
    exercises: List<ExerciseOption>,
    pinnedIds: Set<Long>,
    onTogglePinned: (Long, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val filtered = remember(searchQuery, exercises) {
        if (searchQuery.isBlank()) exercises
        else exercises.filter { it.name.contains(searchQuery, ignoreCase = true) }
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
                .padding(bottom = 16.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IronLogSheetHeader(
                onClose = onDismiss,
                closeContentDescription = "Close key lifts"
            ) {
                Text(
                    text = "Key Lifts",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f).semantics { heading() }
                )
                Text(
                    text = "${pinnedIds.size} selected",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = DataFontFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IronLogTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search exercises...") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Default.Search, null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear search")
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (searchQuery.isBlank()) "No exercises in your library yet" else "No match for \"$searchQuery\"",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                val listState = rememberLazyListState()
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .scrollAwareFadeEdgesVertical(
                            color = MaterialTheme.colorScheme.surface,
                            canScrollUp = listState.canScrollBackward,
                            canScrollDown = listState.canScrollForward
                        ),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filtered, key = { it.id }) { ex ->
                        val isPinned = pinnedIds.contains(ex.id)
                        Card(
                            onClick = {
                                haptic.perform(TouchRole.TICK)
                                onTogglePinned(ex.id, !isPinned)
                            },
                            shape = IronLogCompactShape,
                            colors = CardDefaults.cardColors(
                                containerColor = if (isPinned) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                                else MaterialTheme.colorScheme.surfaceVariant
                            ),
                            border = if (isPinned) BorderStroke(
                                1.5.dp,
                                MaterialTheme.colorScheme.primary
                            ) else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics {
                                    stateDescription = if (isPinned) "Pinned" else "Not pinned"
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isPinned,
                                    onCheckedChange = null,
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ex.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isPinned) FontWeight.Bold else FontWeight.Normal,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (ex.brand != null) {
                                        Text(
                                            text = ex.brand,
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

            IronLogPrimaryButton(
                text = "Done",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private enum class LegendStyle { Dot, SolidLine, DashedLine }

/**
 * Readiness legend wrapping items as units via FlowRow to prevent split keys.
 */
@Composable
internal fun ReadinessLegend(
    channels: ReadinessChannels,
    fatigueColor: Color,
    stressColor: Color,
    sleepColor: Color,
    modifier: Modifier = Modifier
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        // Only in play once an item has wrapped. At 1.0 all three still sit on one line and this
        // adds nothing.
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (channels.fatigue) {
            LegendItem(color = fatigueColor, text = "Session RPE", style = LegendStyle.SolidLine)
        }
        if (channels.stress) {
            LegendItem(color = stressColor, text = "Life stress", style = LegendStyle.SolidLine)
        }
        if (channels.sleep) {
            LegendItem(color = sleepColor, text = "Sleep debt", style = LegendStyle.DashedLine)
        }
    }
}

@Composable
private fun LegendItem(
    color: Color,
    text: String,
    style: LegendStyle = LegendStyle.Dot
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        when (style) {
            LegendStyle.Dot -> Box(
                modifier = Modifier
                    .size(12.dp)
                    .background(color, CircleShape)
            )

            LegendStyle.SolidLine -> Box(
                modifier = Modifier
                    .width(16.dp)
                    .height(3.dp)
                    .background(color, RoundedCornerShape(1.5.dp))
            )

            LegendStyle.DashedLine -> Canvas(
                modifier = Modifier
                    .width(16.dp)
                    .height(3.dp)
            ) {
                drawLine(
                    color = color,
                    start = Offset(0f, size.height / 2f),
                    end = Offset(size.width, size.height / 2f),
                    strokeWidth = 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(
                        intervals = floatArrayOf(4.dp.toPx(), 3.dp.toPx()),
                        phase = 0f
                    )
                )
            }
        }
        Spacer(Modifier.width(4.dp))
        Text(text, style = MaterialTheme.typography.labelSmall)
    }
}

/**
 * Shared container card for analytics sections backed by IndustrialSectionCard.
 */
@Composable
internal fun AnalyticsCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    trailing: @Composable (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    IndustrialSectionCard(
        title = title,
        modifier = modifier,
        trailing = trailing,
        content = content
    )
}

/**
 * Personal records set within the selected analytics time window.
 */
@Composable
private fun RecentPrsCard(
    prs: List<PrRow>,
    onSelectPr: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    AnalyticsCard(modifier = modifier, title = "Recent PRs") {
        if (prs.isEmpty()) {
            Text(
                text = "No PRs recorded in period",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp)
            )
            return@AnalyticsCard
        }

        prs.forEach { pr ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    // Full 48dp SecondaryActionHeight touch target for exercise navigation.
                    .clip(MaterialTheme.shapes.small)
                    .heightIn(min = SecondaryActionHeight)
                    .clickable {
                        haptic.perform(TouchRole.TICK)
                        onSelectPr(pr.exerciseId)
                    }
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = pr.exerciseName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        // Bodyweight multiple displayed only when recorded; Locale.ENGLISH for decimal dot.
                        text = pr.bodyweightMultiple
                            ?.let {
                                "${pr.date.format(PR_DATE_FORMAT)}  ·  " +
                                        String.format(Locale.ENGLISH, "%.2f×\u00A0BW", it)
                            }
                            ?: pr.date.format(PR_DATE_FORMAT),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${formatWeight(pr.weight)}\u00A0kg × ${pr.reps}",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = DataFontFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

// Locale.ENGLISH, like every other string on this screen. The default locale rendered the app's
// English UI as "11 aug." on a Danish phone.
private val PR_DATE_FORMAT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)

// Locale.US: these are decimal numbers in an English UI, and a Danish phone's default would print
// "+0,4" two lines from the "116.4" formatWeight produces. CLAUDE.md rule 28.
private fun formatOneDecimal(value: Float): String = String.format(Locale.US, "%.1f", value)

/**
 * Formats a Float weight to avoid IEEE binary float expansion artifacts.
 */
private fun formatLiftedWeight(kg: Float): String =
    formatWeight(kotlin.math.round(kg * 100.0) / 100.0)

/**
 * Formats signed RPE deviation based on rounded printed value.
 */
private fun formatSignedRpe(value: Float): String {
    // `formatOneDecimal` is Locale.US, so this always parses back and "-0.0" == 0.0 catches the
    // negative side of the same rounding.
    val printed = formatOneDecimal(value)
    return when {
        printed.toDouble() == 0.0 -> "0.0"
        printed.startsWith("-") -> printed
        else -> "+$printed"
    }
}

/**
 * Horizontal strip of recent top sets backing the strength progression curve.
 */
@Composable
private fun SessionHistoryCard(
    sessions: List<Session1RMPoint>,
    modifier: Modifier = Modifier
) {
    val stripState = rememberLazyListState()

    AnalyticsCard(
        modifier = modifier,
        title = "Sessions",
        // Session count header badge indicating total sessions in period.
        trailing = if (sessions.isNotEmpty()) {
            {
                Text(
                    text = if (sessions.size == 1) "1 session" else "${sessions.size} sessions",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = DataFontFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        } else null
    ) {
        if (sessions.isEmpty()) {
            Text(
                text = "No sessions in period",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp)
            )
            return@AnalyticsCard
        }
        // Virtualized horizontal strip displaying top set per session.
        LazyRow(
            state = stripState,
            modifier = Modifier
                .fillMaxWidth()
                .scrollAwareFadeEdges(
                    color = MaterialTheme.colorScheme.surface,
                    canScrollLeft = stripState.canScrollBackward,
                    canScrollRight = stripState.canScrollForward
                ),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // `count`, not the `items(List)` extension: this file already imports the grid
            // package's `items`, and the two collide by name.
            items(sessions.size, key = { sessions[it].date.toString() }) { index ->
                val session = sessions[index]
                Column(modifier = Modifier.width(SessionTileWidth)) {
                    Text(
                        text = session.date.format(PR_DATE_FORMAT),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Text(
                        // The lift itself. reps of 0 means the row predates topReps being carried
                        // through, which no live query produces — guarded rather than "x 0".
                        text = if (session.topReps > 0)
                            "${formatLiftedWeight(session.topWeight)} x ${session.topReps}"
                        else formatLiftedWeight(session.topWeight),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = DataFontFamily,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    Text(
                        // An unrated set shows nothing rather than a zero. The strength chart
                        // plots it on a different e1RM scale for the same reason.
                        text = session.topRpe?.let { "@${formatOneDecimal(it)}" } ?: "",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = DataFontFamily,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Text(
                        // Single-decimal e1RM estimate per session tile.
                        text = "e1RM ${formatOneDecimal(session.raw1RM)}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = DataFontFamily,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

// Width of one session tile in horizontal strip.
private val SessionTileWidth = 104.dp

@Composable
private fun EmptyChartPlaceholder(message: String, modifier: Modifier = Modifier) {
    // A9: 220dp was the height of the chart it replaces, so two lines of text got half a screen.
    // Wraps its own content now, with a floor that keeps it reading as a card.
    AnalyticsCard(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 88.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}


@Composable
private fun MuscleHeatmapRow(entry: MuscleHeatmapEntry) {
    val progress =
        (entry.hardSets.toFloat() / entry.weeklyTarget.toFloat()).coerceIn(0f, 1.0f)

    val emptyColor = MaterialTheme.colorScheme.surfaceVariant
    val color = heatRampColor(progress, emptyColor)
    val label = muscleGroupLabel(entry.muscleGroup)
    val delta = entry.previousHardSets?.let { entry.hardSets - it }
    // Scales text column widths proportionally with user font scaling.
    val textScale = LocalDensity.current.fontScale

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                // English contentDescription for accessibility compliance.
                stateDescription = buildString {
                    append("${entry.hardSets} of ${entry.weeklyTarget} sets")
                    when {
                        delta == null -> {}
                        delta > 0 -> append(", $delta more than last week")
                        delta < 0 -> append(", ${-delta} fewer than last week")
                        else -> append(", unchanged from last week")
                    }
                }
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.width(90.dp * textScale),
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.width(8.dp))
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
                .clip(RoundedCornerShape(1.dp))
                .background(emptyColor)
        ) {
            // Scale track to max(target, hardSets); target tick acts as shape channel.
            val maxRef = maxOf(entry.weeklyTarget, entry.hardSets).coerceAtLeast(1)
            val fillFraction = (entry.hardSets.toFloat() / maxRef).coerceIn(0f, 1f)
            val tickFraction = (entry.weeklyTarget.toFloat() / maxRef).coerceIn(0f, 1f)
            val trackWidth = maxWidth
            Box(
                modifier = Modifier
                    .fillMaxWidth(fillFraction)
                    .fillMaxHeight()
                    .background(color)
            )
            Box(
                modifier = Modifier
                    .offset(x = trackWidth * tickFraction - 1.dp)
                    .width(2.dp)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.onSurface)
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = "${entry.hardSets}/${entry.weeklyTarget}",
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = DataFontFamily,
                fontFeatureSettings = "tnum"
            ),
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(44.dp * textScale), textAlign = TextAlign.End,
            color = if (entry.hardSets >= entry.weeklyTarget) color else MaterialTheme.colorScheme.onSurface
        )
        // Direction indicator vs previous week without normative color tint.
        Spacer(Modifier.width(8.dp))
        Text(
            text = when {
                delta == null -> ""
                delta > 0 -> "▲$delta"
                delta < 0 -> "▼${-delta}"
                else -> "–"
            },
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = DataFontFamily,
                fontFeatureSettings = "tnum"
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            modifier = Modifier.width(34.dp * textScale), textAlign = TextAlign.End
        )
    }
}

// UI2-#14: heatColor er flyttet til Theme.kt som heatRampColor og gjort
// tema-bevidst. De tre 700-farver var kun målt mod hvid.

private fun muscleGroupLabel(group: MuscleGroup): String = when (group) {
    MuscleGroup.CHEST -> "Chest"; MuscleGroup.BACK -> "Back"; MuscleGroup.QUADS -> "Quads"
    MuscleGroup.HAMSTRINGS -> "Hamstrings"; MuscleGroup.GLUTES -> "Glutes"; MuscleGroup.SHOULDERS -> "Shoulders"
    MuscleGroup.TRICEPS -> "Triceps"; MuscleGroup.BICEPS -> "Biceps"; MuscleGroup.CALVES -> "Calves"
    MuscleGroup.CORE -> "Core"
    else -> group.name.lowercase().replaceFirstChar { it.uppercase(Locale.ENGLISH) }
}