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
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingFlat
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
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
 * Weeks between x-axis labels, for every chart on this screen.
 *
 * All four asked for a label every week and got different answers. Vico's aligned placer does not
 * use the requested spacing directly — it multiplies it:
 *
 *     spacing * ceil(maxLabelWidth / (layerDimensions.xSpacing * spacing))
 *
 * `xSpacing` is pixels per x-unit, so the multiplier falls out of each chart's own plot WIDTH,
 * which is whatever is left after its y-axis labels. Strength's are "170 kg" and Readiness's are
 * "10", so at three months Strength got a multiplier of 2 and showed W21 · W23 · W25 …, while
 * Readiness and Form Gap kept the multiplier of 1 and printed all twelve weeks touching each
 * other. Same constant in the source, two axes on screen.
 *
 * Asking for a spacing that is already coarse enough leaves the multiplier at 1 on every card, so
 * the request and the result agree. Twelve weekly labels do not fit any of these plots; six do.
 *
 * Returned in WEEKS because the line charts carry one x-unit per day and Volume one per week —
 * each converts. The yearly view is a month index everywhere and needs no conversion.
 */
private fun weeksPerTick(periodWeeks: Int): Int = if (periodWeeks >= 12) 2 else 1

/**
 * The width every chart's start axis reserves for its labels.
 *
 * A plot begins where its y-axis labels end, so four charts with labels of different widths start
 * at four different x — and the same week then sits in four different places down the column.
 * Measured at three months before this: W21 at x=170 on Readiness, 175 on Form Gap and 218 on
 * Strength, because "170 kg" is wider than "10". Nothing about that is visible while reading one
 * card; it only bites when comparing a spike in one against the week in another, which is the
 * whole reason these four are stacked.
 *
 * A reference STRING rather than a dp value, so Vico measures it in the font the labels actually
 * use — a hardcoded width would be wrong the moment the type scale moves. "888 kg" is the widest
 * label any of the four produces: three digits is the ceiling for an e1RM in kilos, and it is
 * wider than Volume's "10.0t", Form Gap's "100%" and Readiness's "10".
 *
 * The narrow axes pay about 15dp of plot width for this. That is the trade, made deliberately.
 */
private val AxisLabelMinWidth = TextComponent.MinWidth.text("888 kg")

@OptIn(ExperimentalMaterial3Api::class)
/**
 * The two questions this screen answers, and the split the cards already made.
 *
 * Scope, not topic. Every card on [Exercise] is downstream of the ViewModel's `_selectedExercise`;
 * nothing on [Body] reads it at all. Before the split the exercise picker was pinned above both
 * groups, so choosing a lift left the heatmap unchanged while the control still looked global —
 * the picker appeared to govern a screen it governed half of.
 *
 * Two, deliberately. The bottom bar already has five tabs, and tabs inside a tab is two levels of
 * horizontal navigation; it survives three at most and reads best at two.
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
 * [AnalyticsScreen] without its ViewModel: state, callbacks and Vico model producers are passed
 * in, so a screenshot golden can pin the date and feed fixed series under [LocalInspectionMode]
 * instead of building the eight-repository [AnalyticsViewModel]. Behaviour-neutral — the screen
 * is the only production caller and passes its collected state straight through.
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

    // A12: dates only. The subtitle used to lead with the ISO week span — "W29–W33 · Jul 13–Aug
    // 12" — while the control above it said "4 weeks". Both were true and they read as a
    // contradiction: a 28-day window snapped back to the previous Monday covers 31 days and
    // TOUCHES five week numbers, one of them partial at each end. Counting the W's gave five.
    //
    // The dates are the half a lifter can check against their own log, so they are the half that
    // stays. Week numbers keep their job on the charts' x-axis, where they are a compact tick
    // label for a column and not a claim about the window's length.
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
    // A15: one list state per tab, hoisted so the PR drill-down can reach the Exercise tab's.
    // They must be separate instances — a shared one would tie the two tabs' scroll together,
    // which is not what either of them does today. Hoisting changes nothing else: a LazyColumn
    // inside a pager page already keeps its position across swipes, and it still does.
    val haptic = LocalHapticFeedback.current
    val exerciseListState = rememberLazyListState()
    val bodyListState = rememberLazyListState()

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { snackbarHostState.showSnackbar(it) }
    }

    // Hoisted out of the old ScopeCard: the exercise row now lives in the pinned header, so the
    // sheet it opens has to live at screen level too.
    var showExercisePicker by rememberSaveable { mutableStateOf(false) }

    // A3: a row that names a lift opens it. It selects the exercise and swipes to the tab that
    // reads that selection, rather than navigating anywhere — every card on the Exercise tab is
    // already downstream of this one value, so there is nothing else to route to. The period is
    // untouched, so you land on the same window you were just looking at.
    //
    // One definition, two callers: the PR rows and PR-14's block-lift rows are the same gesture on
    // the same tab, and two copies would be husregel 6's trap one card apart.
    val openLift: (Long) -> Unit = { exerciseId ->
        onSelectExercise(exerciseId)
        scope.launch {
            // A15: to the top, not to wherever the Exercise tab was left. Verified on device: a
            // tap on the Hack Squat row landed halfway down its Form Gap card, because the tab
            // keeps its scroll position. The tap means "show me this lift" and the answer to that
            // starts at Coach's Corner.
            //
            // Only here. A plain swipe between tabs still keeps its place, which is correct — that
            // is navigation, not a request for a different subject.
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
                    title = "ANALYTICS",
                    // Was "<exercise> · <period> · <weeks> · <dates>": four chunks in the chrome,
                    // wrapping to two lines with a lone "11" on the second. Three of the four are
                    // visible as controls a few dp below — the exercise in the row under this bar,
                    // the period as a selected chip — so the bar keeps only the one fact that is
                    // stated nowhere else.
                    //
                    // It is the readout for the period control in the filter bar below, which is
                    // what stops the two being a duplicate: "4 weeks" as a control and
                    // "W28–W32 · Jul 6–Aug 12" as the window it resolves to.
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

            // A TabRow, not a bare pager. The log screen swipes between DATES: a homogeneous,
            // ordered run with "today" as an anchor and a DateStrip permanently saying where you
            // are. These are TOPICS, with no order and no anchor, and a page you cannot see is a
            // page you never find. The tabs make the second one discoverable; the swipe stays
            // because it is the faster way once you know it is there.
            // `surface`, not `background`. background is 0xFFE9ECF0 in the light theme — a grey
            // that made the whole header read as a dimmed strip above the content. surface is the
            // card colour, so the chrome now matches the cards it introduces.
            //
            // contentColor is a token rather than Color.Black, which is what was actually asked
            // for: onSurface is Charcoal in light and OffWhite in dark, so "black text" holds
            // where it was asked for without blacking out the dark theme.
            PrimaryTabRow(
                selectedTabIndex = pagerState.currentPage,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface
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

            // ONE bar for everything that decides what you are looking at, pinned under the tabs
            // and reshaped by the tab you are on. The owner's design, and it is the better one.
            //
            // Three rows of chrome had accumulated here — period chips, then the exercise row
            // below them, then a 16dp seam of `background` grey between the two. Measured against
            // the tokens that was 209dp above the first card on a 763dp content area, 27%, which
            // the owner counted before I measured it. Two of those rows are one row now.
            //
            // The period sits on the LEFT and never moves between tabs, because it governs both;
            // the exercise fills the rest and exists only where it means something. A control
            // that changes position when you swipe reads as a different control.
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
                        // One lift. Every card here is downstream of _selectedExercise, which is
                        // why the picker belongs on this tab and only this tab. It used to be
                        // pinned above the whole screen, where three of seven cards ignored it:
                        // choosing Bench Press left the heatmap unchanged while the control still
                        // looked like it governed everything below it.
                        AnalyticsTab.Exercise -> {
                            // The exercise picker was the first item of this list and scrolled
                            // away with it. It is pinned in AnalyticsFilterBar now, at the owner's
                            // request: the cards below are all about one lift, and which lift that
                            // is should not be a fact you have to scroll back up to recover.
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
                                // Below the session list, not between the curve and its own
                                // sets: those two are one thought (B6). This card answers the
                                // next question — whether the kilos moved because the lifter
                                // got stronger or because they got heavier.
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
                            // OC-01: one card where there were three. The verdict, how often the
                            // lifter trained, how close to plan, and how long — all of it opens
                            // the tab that holds everything program-wide, and all of it is one
                            // card because three identical frames in a row told the lifter the
                            // four facts weighed the same.
                            //
                            // BTB-01 put the verdict here (it lived in Coach's Corner until
                            // 2026-08-17, on the tab scoped to ONE lift, with a `Block:` prefix
                            // doing the work the wrong tab could not). The group header that used
                            // to open this tab is gone entirely: it stated the scope the tab
                            // already states, and the one fact it carried alone — how far into the
                            // rotation the counts reach — now sits in the heatmap's own subtitle.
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



/**
 * One of the three delta figures under the verdict.
 *
 * Takes a [modifier] so the row can give it a share of the width. Without one the three tiles
 * sized themselves to their own content inside a `SpaceEvenly` row, which is fine at font scale
 * 1.0 and collides at 1.3: the three sublabels ran together into
 * "vs prev 4wvs prev 4wlatest · vs", with "baseline" pushed off the end. Three separate captions
 * reading as one string, in the row a lifter checks first.
 */
@Composable
private fun KpiTile(
    label: String,
    value: String,
    color: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier,
    sublabel: String? = null,
) {
    val (numberPart, unitPart) = remember(value) {
        val trimmed = value.trim()
        val match = Regex("""^([^\d]*\d+(?:[.,]\d+)?)\s*(.*)$""").matchEntire(trimmed)
        if (match != null && match.groupValues[2].isNotEmpty()) {
            match.groupValues[1] to match.groupValues[2]
        } else {
            trimmed to ""
        }
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = numberPart,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = DataFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = color
            )
            if (unitPart.isNotEmpty()) {
                Spacer(Modifier.width(2.dp))
                Text(
                    text = unitPart,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = DataFontFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (sublabel != null) {
            Text(
                text = sublabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    lineHeight = 14.sp
                ),
                // P31: no alpha. onSurfaceVariant IS the secondary-text role, and three sites
                // here dimmed it a second time to 0.7 — measured 4.33:1 light / 4.03:1 dark,
                // just under the 4.5:1 floor for 11sp. Undimmed it is 10.31:1 / 6.86:1, and
                // the tier below it is still onSurfaceVariant-against-onSurface.
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                // Wraps rather than ellipsising: "vs prev 12w" losing its number would leave the
                // figure above it comparing against nothing stated. Two short lines are readable;
                // "vs prev" is not.
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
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
    // R1: the axis' right edge is the window's real length, matching the series exactly. It was
    // `periodWeeks * 7`, which is short whenever `startDate` snaps back to a Monday — and rule 12
    // is precisely that a card's getMaxX and the series it plots must agree, or points fall
    // outside the range and never render. Fixing the calculators alone would have moved the
    // silently-dropped days from the data into the axis.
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
                    // Month-index space (x = months + intra-month fraction): right edge is
                    // the month count, matching the ViewModel's monthCount exactly — edit the
                    // two together or the last dot falls outside the plotted range.
                    // Right edge is the CURRENT month; it used to be now.plusMonths(1), which
                    // reserved a slot for a month that has not happened yet and left this chart
                    // one month wider than Fatigue and Volume directly below it.
                    ChronoUnit.MONTHS.between(
                        startDate,
                        today.withDayOfMonth(1)
                    ).toDouble()
                } else {
                    periodDays.toDouble()
                }
            }

            // Padding in whole steps, not in percent of the span. The percentages were 15% below
            // and 25% above, which is nothing at all when the span is zero — one session in the
            // period, or several at the same e1RM with the trend and PR lines on top of them,
            // collapsed the range to a single value and the axis showed exactly one label.
            override fun getMinY(minY: Double, maxY: Double, extraStore: ExtraStore) =
                AxisScale.snapRange(minY, maxY, yStep, floorAtZero = true).start

            override fun getMaxY(minY: Double, maxY: Double, extraStore: ExtraStore) =
                AxisScale.snapRange(minY, maxY, yStep, floorAtZero = true).endInclusive
        }
    }

    val bottomAxis = HorizontalAxis.rememberBottom(
        label = rememberTextComponent(color = labelColor, textSize = IronLogAxisLabel.fontSize),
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
            // Subtitle removed: it named the dots, the trend line and the PR line, all three of
            // which the legend below the chart already names with their own colours and dashes.
            // Distance to PR: the one number on this screen that is motivating rather than
            // diagnostic. Both halves are already in uiState — the PR line is drawn from
            // historicalPR and latestOneRM is the right end of the same scatter — so this
            // costs no query. On the yearly view "latest" is the current month's peak, which
            // is why the wording avoids claiming it was the last session.
            val pr = uiState.historicalPR
            val latest = uiState.latestOneRM
            if (pr != null && pr > 0.0 && latest != null && latest > 0f) {
                val gap = pr.toFloat() - latest
                // R7 reopened the negative gap that R5 had closed by construction: the line is a
                // measured single again, so an estimate that has passed it puts the dot above the
                // line. `gap <= 0.05` alone would call that "At PR", which is the exact sentence
                // R5 existed to stop. Three states, not two — the rejected alternative was to
                // clamp the gap at zero, which hides a real fact about the lifter's training.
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
                    // Q1: `onTint`, not `base`. This is text on the plain card surface, and
                    // `labelMedium` is 12sp — SemiBold does not reach WCAG's large-text
                    // exemption, which needs 18sp or 14sp bold, so the floor here is 4.5:1 and
                    // not 3:1. SignalGreen measures 3.30:1 on the light card and 5.28:1 on the
                    // dark one: a light-theme-only failure, at a stricter threshold than the
                    // KPI tiles A5 fixed, because this text is smaller. The on-tint tier gives
                    // 7.13:1 and 9.99:1.
                    //
                    // A5 was written as one place when it was a pattern. The rule is that a
                    // role's `base` is not a text colour on the card surface, whichever card
                    // the text sits in; legend swatches and chart lines keep it, which is what
                    // it is for.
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
            // Keyed on yStep so the whole host is rebuilt when the step changes.
            //
            // Vico places labels at `minY + k * step` (DefaultVerticalAxisItemPlacer, and it only
            // ever multiplies the requested step by an integer), so every label is round as long
            // as minY is a multiple of the step — which `AxisScale.snapRange` guarantees. It held
            // only within one composition. Switching 4 weeks → 3 months moves yStep 2 → 5, and
            // the host kept the range snapped to the OLD step while the axis already used the new
            // one: minY 142 with a step of 5 printed 142 · 147 · 152 · 157 · 162. Round spacing,
            // no round number in sight, and it persisted until something forced a recomposition —
            // navigating away and back was enough to show the correct 140 · 145 · … · 170.
            //
            // Measured on device, not inferred: the log read `yStep=2.0` then `yStep=5.0` across
            // the switch, with the wrong axis rendered in between.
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
                        // round, not truncate. toInt() cuts toward zero, so 139.9 read "139 kg" —
                        // the Form Gap axis beside it already rounds for exactly this reason, and
                        // two charts labelling the same kind of number by different rules is what
                        // this pass exists to end.
                        valueFormatter = { _, value, _ -> "${Math.round(value)} kg" },
                        itemPlacer = remember(yStep) {
                            VerticalAxis.ItemPlacer.step({ yStep }, true)
                        }
                    ),

                    bottomAxis = bottomAxis,
                    marker = rememberAnalyticsMarker(markerFormatter),
                    // Vico's default is `getXDeltaGcd()`, and the axis places a label every
                    // `spacing * xStep`. That made the week labels depend on how the lifter's
                    // sessions happen to fall: four sessions exactly a week apart give a GCD of 7,
                    // so a 28-day window got ONE label instead of five. The PR line had been
                    // hiding it — its x=0 point pulled the GCD down to 1 — so R7 exposed the bug
                    // rather than causing it. x is days here and a month index on the yearly
                    // branch; 1.0 is the natural step for both.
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
 * PR-07. Bodyweight in kg against e1RM/bodyweight, on two y-axes and one x-space.
 *
 * The dots are weigh-ins, the kg line between them is interpolation, and it breaks over a gap
 * wider than [RelativeStrengthCalculator.MAX_GAP_DAYS] — see the calculator for why that
 * distinction is what makes filling gaps compatible with a codebase that otherwise refuses to.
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
                            text = "+ LOG",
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
    // Dashed = filled in. Measured: teal against this card's blue is 1.06:1 in the light theme,
    // separated by hue alone, so the dash is also the second channel K12 asks for.
    //
    // A6: unbroken on the yearly view. There the points are monthly averages of MEASURED
    // weigh-ins — nothing is interpolated — so a dash would claim something untrue.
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
                        text = "+ LOG",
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
                // A2: the ratio layer, its axis and its legend appear together or not at all.
                // One point cannot be drawn as a line, and an axis for an invisible curve is
                // worse than no axis.
                //
                // Two branches rather than one spread call. `rememberCartesianChart(*layers)`
                // compiles, runs, throws nothing — and renders an empty plot. Caught only by the
                // golden; the unit tests and assembleDebug were both green over a blank chart.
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
 * PR-07's bubble.
 *
 * [analyticsMarkerFormatter] cannot serve this card: it formats every series with one unit and
 * indexes its names within a single layer. Here there are two layers and two units. Targets
 * arrive in layer order, kg first — verify that on device if the bubble ever reads "78.4×".
 * Coincident points inside one layer are the same value twice (the weigh-in dot and the line
 * through it), so one reading per layer is enough.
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
        // The marker was the one Vico site in this file still on a literal — the other eight
        // pass the token through `.fontSize`, which is how a TextStyle reaches an API that wants
        // a TextUnit. Same 12sp as before, so nothing moves on screen; the difference is that
        // the axis tier now has one owner instead of one owner and an exception.
        textSize = IronLogAxisLabel.fontSize,
        // [analyticsMarkerFormatter] puts every series after the first on its OWN line, and Vico's
        // TextComponent defaults to `lineCount = 1` (Defaults.TEXT_COMPONENT_LINE_COUNT). So the
        // formatter wrote three lines and the component rendered one, ellipsising it: holding a
        // point on the strength chart showed "W30 · Est. 1RM 146.7 kg…" and silently dropped the
        // EMA Trend and Lifted PR values the marker exists to reveal.
        //
        // A ceiling, not a count: it is a maximum, so the bubble is still one line where only one
        // series is hit. Four covers the widest chart here (three named series plus the x line).
        // Raise it if a chart ever plots more than four named series — too high is harmless, too
        // low silently truncates, which is how this shipped.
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
        // AroundPoint, not the default Top — and the two are not interchangeable once the label
        // can be more than one line. `updateLayerMargins` reserves `label.getHeight()` at the top
        // of the plot for Top/AbovePoint, and `getHeight` pads to `lineCount` blank lines, so
        // raising lineCount to 4 above reserved four lines of margin PERMANENTLY, marker shown or
        // not. Inside a fixed 160dp chart that flattened the plot to a sliver — a regression the
        // owner spotted on the device within minutes of the truncation fix landing.
        //
        // AroundPoint contributes no margin (`-> Unit` in updateLayerMargins) and puts the bubble
        // above the marked point, flipping below it when there is no room. So the label is free to
        // be tall without the chart paying for it while idle.
        labelPosition = DefaultCartesianMarker.LabelPosition.AroundPoint,
        indicator = { indicatorComponent },
        guideline = guidelineComponent
    )
}


/**
 * The post-session survey over time — the only chart on this screen that MEASURES fatigue
 * instead of inferring it from performance. Sits under the whole-body heading because sleep,
 * stress and session RPE belong to the day, not to the lift selected at the top.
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
    // R1: the axis' right edge is the window's real length, matching the series exactly. It was
    // `periodWeeks * 7`, which is short whenever `startDate` snaps back to a Monday — and rule 12
    // is precisely that a card's getMaxX and the series it plots must agree, or points fall
    // outside the range and never render. Fixing the calculators alone would have moved the
    // silently-dropped days from the data into the axis.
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

    // Same x-space and the same tick cadence as the other charts — the cadence comes from
    // [weeksPerTick] rather than from a 7 repeated at four call sites.
    //
    // The vertical alignment that follows from it is real, but it did not come for free. A plot
    // starts where its y-axis labels end, and "170 kg" is wider than "10", so W21 measured x=170
    // here against 218 on Strength — the same week in two places down one column.
    // [AxisLabelMinWidth] pins the axes to one width; the line charts now agree to within 4px.
    // Volume keeps a ~13px offset because it is a COLUMN layer and its bars are centred in
    // week-wide slots, which is a different x-mapping, not a width left unfixed.
    val bottomAxis = HorizontalAxis.rememberBottom(
        label = rememberTextComponent(color = labelColor, textSize = IronLogAxisLabel.fontSize),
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
                    // No coerceAtMost(11) here. The ViewModel emits a bar for every month from
                    // startDate through the current month inclusive — 13 columns at x = 0..12 —
                    // so clamping the right edge to 11 pushed the CURRENT month's bar outside the
                    // range and it never rendered on the 1-year view. Same expression as the
                    // Strength and Fatigue cards, so all three yearly charts now share an x-axis.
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
            // Tonnage alone cannot say whether a heavier week was heavier work or just more
            // of it, so the intensity side of the same comparison sits with it rather than in
            // a fourth KPI tile (three tiles already fill the Coach's Corner row on a phone).
            // "Hard sets" is the same population the heatmap counts — both now resolve a
            // missing RPE to 8.0 (HardSetConstants / the COALESCE in AnalyticsDao), so the two
            // numbers on this screen cannot contradict each other.
            if (kpiData.baselineWeeks > 0) {
                val intensityText = remember(kpiData) {
                    val sign = if (kpiData.intensityChangePercent >= 0) "+" else ""
                    "Hard sets $sign${
                        String.format(Locale.US, "%.0f", kpiData.intensityChangePercent)
                    }% vs prev ${kpiData.baselineWeeks}w"
                }
                Text(
                    text = intensityText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = DataFontFamily,
                        fontFeatureSettings = "tnum"
                    ),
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
                    // "Day 3 of 8" came down from the group header above this tab when that header
                    // was deleted. It is not decoration: the count is a RUNNING one, so 4/16 on
                    // day 2 is on pace and the same 4/16 on day 7 is not, and nothing else on the
                    // card can tell those apart. It belongs beside the numbers it qualifies
                    // anyway — the header stated it once, four cards further up.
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
 * Colour for a signed KPI figure, decided by the figure.
 *
 * It used to be decided by the verdict's [ReadinessTone]: a negative delta only got a warning
 * colour if the tone was already WARN or ERROR, so with tone GOOD it fell through to NEUTRAL and
 * a −8.1 kg trend printed in plain onSurface — while the label right beneath it read "▼",
 * because the ARROW was derived from the number. Label and colour on one tile, disagreeing.
 *
 * [higherIsBetter] is why this cannot simply be "negative is bad": a planned volume drop in a
 * deload is not a loss, and the Form Gap tile (which keeps its own thresholds) counts upward
 * toward worse.
 *
 * #3: [neutralBand] is the tile's own "this is noise" window. The Tonnage label shows a neutral
 * Δ inside ±5, but the colour graded any negative red — "-4.8%" under "Tonnage Δ" in the danger
 * tint, two channels of one tile disagreeing about whether anything is wrong. Inside the band
 * the value keeps the same full-strength onSurface the NEUTRAL role already returns; outside it
 * the colour and the arrow turn together. Default 0 keeps every other call site unchanged.
 */
@Composable
private fun kpiDeltaColor(
    delta: Float,
    higherIsBetter: Boolean = true,
    neutralBand: Float = 0f
): Color {
    if (neutralBand > 0f && kotlin.math.abs(delta) <= neutralBand) {
        return MaterialTheme.colorScheme.onSurface
    }
    val role = signalRoleForDelta(delta.toDouble(), higherIsBetter)
    // Deliberate exception: an unsignalled KPI value keeps full-strength onSurface rather than
    // the palette's dimmer neutral. This is the tile's headline number, and legibility of a
    // figure the lifter reads first outranks palette purity.
    //
    // A5: `onTint`, not `base`. The palette's own doc says base is "the raw signal, for borders,
    // icons and full-strength marks" — it is not a text colour, and these tiles are text on the
    // plain card surface. Measured against that surface: SignalGreen base is 3.30:1 in light,
    // which clears WCAG's 3:1 for 18sp bold and nothing more, while the screen's own bar for a
    // number read under gym glare is 7:1. The onTint tier is the signal-800 in light and the
    // signal-400 in dark, so the hue that makes the tile scannable survives: green 7.13:1 light
    // / 9.99:1 dark, amber 7.09 / 10.43, red 8.31 / 6.29.
    return if (role == SignalRole.NEUTRAL) MaterialTheme.colorScheme.onSurface
    else signalPalette(role).base
}

/**
 * A count bound to the word that says what it counts.
 *
 * Same no-break space and same reason as [BlockOutcome.NBSP]'s own doc: at `font_scale` 1.3 these
 * detail lines wrap, and a break between a figure and its unit leaves a bare numeral ending one
 * line and a bare noun opening the next. Only the pair is bound — the rest of the line keeps
 * ordinary spaces so a wrap always has somewhere to go, since `Text`'s default overflow is Clip.
 */
private fun count(n: Int, unit: String): String = "$n${BlockOutcome.NBSP}$unit"

private fun plural(n: Int, singular: String): String = if (n == 1) singular else "${singular}s"

/**
 * One labelled figure inside [OverallCard]: what it is on the left, the number on the right, and
 * what the number rests on underneath it.
 *
 * The tiles this replaces put the label UNDER the value and centred it, which is what made three
 * cards of them read as one repeated shape (OC-01's AI-slop finding). A row also has width the
 * tile did not, which is the whole of OC-05: `pp` and `RPE points` existed because a third of a
 * card is narrow, not because the content is short.
 *
 * [details] are right-aligned, under the value rather than under the label, so the number and the
 * thing it is computed from read as one block. Nothing is `maxLines`-capped: at large font scales
 * an ellipsis would drop the end of a figure's own explanation, and a wrap that keeps every pair
 * intact is the better failure — see AC4 and `LargeFontWrapScreenshotTest`.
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
                // bodySmall, not labelSmall. Theme.kt's own note on this tier says why it exists:
                // short prose had a choice between 14sp Inter and 11sp JetBrains Mono and kept
                // picking the mono. These lines are sentences with numbers in them, and at 11sp
                // mono the longest of them needs three lines where Inter needs one.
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
 * OC-02. Sessions, and nothing that can be worked out from them.
 *
 * `Rest days/week` and its `11 in 29 days` are gone from the card. Not because they are "7 minus
 * the rate" — they are not, and the trap is worth stating: rest days are counted from DISTINCT
 * training days while the session rate is counted from sessions, so on a week with a two-a-day the
 * two rates do not sum to 7. They are gone because a day without training carries nothing the
 * training days do not already say, and stating it a second way put `29` on the card twice.
 *
 * `TrainingFrequency.restDays` and `restDaysPerWeek` are left untouched in the domain, but NOT for
 * the reason the handoff gives. It says the AI export "uses the same numbers"; it does not read
 * these — `AiReportEngine` has its own `restDaysIn` (`:609`) over ISO weeks, and the only
 * `restDaysPerRotation` hits elsewhere are a different field on `ProgramTemplate`. Searched:
 * `grep -rn "restDaysPerWeek|\.restDays" app/src/main --include=*.kt`, and after this round every
 * hit is inside `TrainingFrequencyCalculator.kt` itself. They are kept because removing a domain
 * field is a decision the owner has not made, not because something still reads them — logged as a
 * candidate finding in `implementation_log.md`.
 */
@Composable
private fun TrainedRow(frequency: TrainingFrequency?) {
    if (frequency == null || !frequency.hasData) {
        OverallRow("Trained", "—", listOf("No sessions in this period"))
        return
    }
    if (frequency.tooShortToRate) {
        // A rate needs a week to be a rate. Under seven days the row shows the raw count instead
        // of multiplying two days of data up to a weekly figure — an extrapolation presented in
        // the same type as a measurement is the thing this screen keeps having to be talked out
        // of. AC5.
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
 * How closely the lifter trained at the intensity they programmed — whole body, over the period.
 *
 * The one figure that says something about EXECUTION rather than about result. Volume says how
 * much was done and the strength curve says what came of it; neither can tell a block that was
 * followed from one that was consistently overshot by a point and a half of RPE.
 *
 * All three of its figures survive the move off the tile row (OC-05, not OC-02): the share, the
 * average deviation and the change against the previous window are three different facts and none
 * can be derived from the others. What changes is that a row can afford to name them — `Avg vs
 * plan` / `RPE points` and `vs prev 4w` / `pp` were written that short because a tile is a third
 * of a card wide.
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
            // Coverage, separate from adherence on purpose — the AI export learned the same
            // lesson. Folded together, a lifter who logs RPE on half their sets and hits target on
            // every one of them reads as 50% adherent, which reports a logging gap as poor
            // execution.
            if (current.rated < current.total) {
                add("${current.rated} of ${count(current.total, "sets")} carried an RPE")
            }
        }
    )
}

/**
 * OC-03 and OC-04. Mean session length, or no row at all.
 *
 * The row is absent below `SessionDurationCalculator.COVERAGE_THRESHOLD_PERCENT`, which is the
 * half of OC-04 the owner has not ruled on — see `owner_decisions.md`. Absent rather than shown
 * with a caveat: a mean over 10 of 455 sessions is not a period figure with a footnote, it is a
 * different number, and this screen has already been talked out of printing one of those twice
 * (`tooShortToRate` above, and FrequencyCard's own rate before it).
 *
 * The detail says what the mean rests on and stops there. It does NOT restate the period's session
 * total — the row above already carries it, and putting `10 of 18` here would be OC-02's exact
 * fault reintroduced one row down.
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

@Composable
private fun CoachCornerCard(
    verdict: ReadinessVerdict,
    kpiData: AnalyticsKpiData,
    modifier: Modifier = Modifier
) {
    // The verdict's tone is the domain's name for the same idea the theme calls a role. Mapping
    // it keeps one set of colours: this screen used to pick its own, and had drifted to orange
    // for a warning while the log and the builder used amber.
    val verdictPalette = signalPalette(verdict.tone.toSignalRole())
    val tint = verdictPalette.base
    val onTint = verdictPalette.onTint
    val verdictIcon = when (verdict.icon) {
        ReadinessIcon.TREND_UP -> Icons.AutoMirrored.Filled.TrendingUp
        ReadinessIcon.TREND_DOWN -> Icons.AutoMirrored.Filled.TrendingDown
        ReadinessIcon.TREND_FLAT -> Icons.AutoMirrored.Filled.TrendingFlat
        ReadinessIcon.SPEED -> Icons.Default.Speed
    }
    // Recovery channel overrides the strip only when fatigue is critical.
    val highFatigue =
        kpiData.formGapReliable && kpiData.fatiguePercent > FormGapCalculator.HIGH_GAP_PERCENT
    val fatiguePalette = signalPalette(SignalRole.WARNING)
    val stripTint = if (highFatigue) fatiguePalette.base else tint
    val stripFg = if (highFatigue) fatiguePalette.onTint else onTint
    val stripIcon = if (highFatigue) Icons.Default.Speed else verdictIcon
    // Threshold interpolated, not spelled out — the string used to hardcode "7%" beside a
    // constant that could move without it.
    // 28 characters at a 7% threshold. The strip is one line with ellipsis and its budget is
    // ~35 (measured — see ReadinessAdvisor.verdictFor); "— monitor recovery" put this at 37 and
    // it truncated on device without anyone seeing it, because this state was never captured.
    val stripText = if (highFatigue) {
        "HIGH FATIGUE (>${FormGapCalculator.HIGH_GAP_PERCENT.toInt()}%) — recover"
    } else verdict.headline
    // #3: one band for the label's arrow AND the value's colour. They used to read two
    // different rules — the arrow neutral inside ±5, the colour signalled on any non-zero
    // delta — so a -4.8% tile showed a danger-red number under a neutral Δ.
    val volumeBand = 5f
    // In a deload the volume drop is the plan, so the tile carries no signal either way — the
    // same neutralisation the verdict applies, and for the same reason it is spelled out there:
    // it must not read as progress any more than as a loss.
    val volColor = if (kpiData.expectedVolumeDrop) MaterialTheme.colorScheme.onSurface
    else kpiDeltaColor(kpiData.volumeChangePercent, neutralBand = volumeBand)
    val oneRmColor = kpiDeltaColor(kpiData.oneRMChangeKg)
    // "—" rather than "+0.0%" when there is no previous period. A zero delta and an absent
    // comparison are different facts, and the tiles rendered them identically.
    val volText = remember(kpiData) {
        if (!kpiData.hasPreviousBaseline) "—"
        else "${if (kpiData.volumeChangePercent >= 0) "+" else ""}${String.format(Locale.US, "%.1f", kpiData.volumeChangePercent)}%"
    }
    val oneRMText = remember(kpiData) {
        if (!kpiData.hasPreviousBaseline) "—"
        else "${if (kpiData.oneRMChangeKg >= 0) "+" else ""}${String.format(Locale.US, "%.1f", kpiData.oneRMChangeKg)}kg"
    }
    val fatigueText = remember(kpiData) { "${String.format(Locale.US, "%.1f", kpiData.fatiguePercent)}%" }
    val baseLabel = remember(kpiData) {
        when {
            !kpiData.hasPreviousBaseline -> "no earlier data"
            kpiData.baselineWeeks > 0 -> "vs prev ${kpiData.baselineWeeks}w"
            else -> null
        }
    }
    // The period label moves into the card's `trailing` slot, which is what that slot is for.
    // The exercise name was an eyebrow ABOVE the heading; it now sits below it, because the
    // shared card puts its title first. Card name, then subject — which is also the order the
    // rest of the app reads in.
    // No exercise eyebrow and no period label any more. Both were right when the scope lived in
    // a card that scrolled away — the lifter needed to know what the verdict was about. The scope
    // row is pinned under the top bar now and the selected period chip is a few dp above, so the
    // card was repeating two things that cannot leave the screen. Removing the earlier duplicates
    // is what made these two duplicates.
    AnalyticsCard(modifier = modifier, title = "Coach's Corner") {
        Column {
            // ── VERDICT BLOCK ──
            // One box, not two. There used to be a status strip and a prose box stacked with an
            // 8dp gap, in the same tint, carrying the same icon at 20dp and 28dp, and ending in
            // the same sentence — "PROGRESSING — block is working" directly above "… Block is
            // working." The tint measures 1.10:1 against the card in light, so the pair did not
            // read as two boxes anyway; it read as one green block wearing two arrows, and the
            // repetition cost the headline the emphasis it was there to have.
            //
            // The tint stays the verdict's, EXCEPT when high fatigue overrides the headline —
            // then the whole block takes the fatigue colour, because a box coloured for one
            // verdict with a headline about another is the same fault one level down.
            Surface(shape = MaterialTheme.shapes.small, color = stripTint.copy(alpha = 0.12f)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(stripIcon, contentDescription = null, tint = stripFg, modifier = Modifier.size(28.dp))
                    Column {
                        // P36: two lines. This is the VERDICT — the one sentence the screen
                        // exists to deliver — and it was the only text in the card capped to a
                        // single line, while the detail beneath it wrapped freely. At
                        // font_scale 1.30 that read "PROGRESSING ON HIGH VO…" above four
                        // comfortable lines of explanation.
                        Text(
                            text = stripText,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = stripFg,
                            maxLines = 2, overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = verdict.detail,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
            // ── DIVIDER + KPI FOOTER (folded AtAGlanceRow; numbers keep DataFont scan-weight) ──
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(12.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KpiTile(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .defaultMinSize(minWidth = 96.dp),
                    // A2: "Tonnage", not "Vol". This figure is the change in weekly TONNAGE
                    // (AnalyticsRepository's volumeChangePercent). Three cards down, the Volume
                    // card's own subtitle says "Hard sets +13% vs prev 4w" — a different
                    // statistic, correctly computed, carrying the same "vs prev 4w" tail. With
                    // "Vol" naming neither of them, the two read as one number contradicting
                    // itself by a factor of six. Nothing is recomputed here; the label just says
                    // which of the two quantities it is.
                    label = when {
                        kpiData.volumeChangePercent > volumeBand -> "Tonnage ▲"
                        kpiData.volumeChangePercent < -volumeBand -> "Tonnage ▼"
                        else -> "Tonnage Δ"
                    },
                    value = volText,
                    sublabel = baseLabel,
                    color = volColor
                )
                KpiTile(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .defaultMinSize(minWidth = 96.dp),
                    // "Trend", not "1RM". The figure is the change in the mean daily top-set
                    // e1RM — the same series the Strength card plots as "EMA Trend" — not the
                    // change in your best. Labelling a trend delta "1RM" is what let the number
                    // and the verdict be read as the same claim while they were computed from
                    // different statistics. Your actual best is two cards down, as
                    // "x kg from PR · <PR>".
                    label = when {
                        kpiData.oneRMChangeKg > 0 -> "Trend ▲"
                        kpiData.oneRMChangeKg < 0 -> "Trend ▼"
                        else -> "Trend Δ"
                    },
                    value = oneRMText,
                    sublabel = baseLabel,
                    color = oneRmColor
                )
                KpiTile(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .defaultMinSize(minWidth = 96.dp),
                    label = "Form Gap",
                    value = fatigueText,
                    // Was "vs trend" — left behind when the gap moved from an EMA deviation to
                    // an acute-vs-chronic comparison.
                    sublabel = "vs baseline",
                    // Warning at both thresholds, not danger: the readiness strip calls the same
                    // HIGH_GAP_PERCENT crossing "monitor recovery", and two tiles describing one
                    // number must not disagree about how alarmed to be.
                    //
                    // A1: the two warning levels used to differ by an alpha, and both were
                    // unreadable in light. Measured on the white card: raw SignalAmber is 2.15:1
                    // and the 0.7 variant 1.72:1, against a 3:1 floor for 18sp bold. The same two
                    // measure 10.13:1 and 4.57:1 on the dark surface, which is why nothing caught
                    // it — the failure exists in one theme only, and it was worst in the state
                    // that means "you are notably weaker than baseline".
                    //
                    // The dimmed variant is gone rather than corrected. A signal made harder to
                    // read because it is less severe is still a number the lifter has to read, and
                    // the two levels are already distinguished three other ways: by the figure
                    // itself, by the chart's 3% and 7% threshold lines directly below, and by the
                    // verdict strip flipping to "HIGH FATIGUE" only at the upper crossing.
                    color = when {
                        !kpiData.formGapReliable -> signalPalette(SignalRole.NEUTRAL).base
                        kpiData.fatiguePercent > FormGapCalculator.NOTABLE_GAP_PERCENT ->
                            signalPalette(SignalRole.WARNING).base
                        else -> signalPalette(SignalRole.SUCCESS).base
                    }
                )
            }
        }
    }
}


/**
 * Everything that decides what you are looking at, in one pinned row that reshapes per tab.
 *
 * This replaced two rows and the seam between them. The period was three chips in a full-width
 * row; the exercise was a second full-width row below it, scrolling away with the list; and the
 * list's 16dp top padding painted a strip of `background` grey between the two white rows that
 * read as a join rather than as spacing. Measured against the tokens, the chrome above the first
 * card had reached 209dp of a 763dp content area — 27%, counted by the owner before I measured it.
 *
 * The period is on the LEFT and holds that position on both tabs, because it governs both. The
 * exercise fills the remainder and appears only where it means something: no card on the Whole
 * Body tab reads it. A control that moves when you swipe reads as a different control, so the one
 * that survives the swipe is the one that must not move.
 */
@Composable
private fun AnalyticsFilterBar(
    selectedPeriod: ChartPeriod,
    onSelectPeriod: (ChartPeriod) -> Unit,
    /** False on the Whole Body tab, where nothing reads the selection. */
    showExercise: Boolean,
    /** Null means nothing is selected yet — a different state from [showExercise] being false. */
    exerciseName: String?,
    onPickExercise: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    Surface(color = MaterialTheme.colorScheme.surface, modifier = modifier.fillMaxWidth()) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = SecondaryActionHeight)
                    // Only 8dp at the start: PeriodPicker carries its own 10dp so its tap target
                    // extends past the text, and stacking both would set it in from the screen
                    // edge further than the card titles below it.
                    .padding(start = 8.dp, end = ScreenPadding),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PeriodPicker(
                    selectedPeriod = selectedPeriod,
                    onSelectPeriod = onSelectPeriod
                )
                if (showExercise) {
                    Spacer(Modifier.width(4.dp))
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = SecondaryActionHeight)
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                haptic.perform(TouchRole.TICK)
                                onPickExercise()
                            }
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.End
                    ) {
                        Text(
                            text = exerciseName ?: "Select exercise",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (exerciseName == null)
                                MaterialTheme.colorScheme.onSurfaceVariant
                            else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Change exercise",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 2.dp).size(18.dp)
                        )
                    }
                }
            }
            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )
        }
    }
}


/**
 * The window every card on both tabs is drawn over.
 *
 * Deliberately NOT the app's `ValuePicker` from the settings screen, though it is the same shape:
 * that one is `private` to its file and sized for a settings row's trailing slot. Two copies of a
 * small control is the hazard B3 was about — if a third site ever wants this, the answer is to
 * lift ONE of them into `ui/components/`, not to write a third.
 *
 * The label is the same string the chips it replaced carried, so the top bar's subtitle still
 * reads as this control's expansion rather than as a competing statement of the period.
 */
@Composable
private fun PeriodPicker(
    selectedPeriod: ChartPeriod,
    onSelectPeriod: (ChartPeriod) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var expanded by remember { mutableStateOf(false) }
    Box {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable {
                    haptic.perform(TouchRole.TICK)
                    expanded = true
                }
                // #4: the clickable used to end at the pill's own content — a labelMedium line
                // plus 8dp top and bottom, ~30dp — inside a bar that is 48dp tall and beside an
                // exercise picker that fills those 48dp. A thumb landing in the dead strip above
                // or below the label did nothing. The height sits OUTSIDE the clickable so the
                // whole 48dp is the hit target; the clip keeps the ripple a pill, and with no
                // background on the row nothing changes visually at rest.
                .heightIn(min = SecondaryActionHeight)
                .padding(horizontal = 8.dp, vertical = 8.dp)
                .semantics { contentDescription = "Period: ${selectedPeriod.label}" },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = selectedPeriod.label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1
            )
            Icon(
                imageVector = Icons.Default.ArrowDropDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            ChartPeriod.entries.forEach { period ->
                DropdownMenuItem(
                    text = { Text(period.label) },
                    onClick = {
                        haptic.perform(TouchRole.TICK)
                        onSelectPeriod(period)
                        expanded = false
                    },
                    trailingIcon = {
                        // A menu has no fill to show selection with, so the current value is
                        // marked rather than merely listed — same reasoning as ValuePicker's.
                        if (period == selectedPeriod) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                )
            }
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AnalyticsExercisePickerSheet(
    exercises: List<ExerciseOption>,
    selectedId: Long?,
    onSelect: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var searchQuery by remember { mutableStateOf("") }
    val filtered = remember(exercises, searchQuery) {
        val base = if (searchQuery.isBlank()) exercises
        else exercises.filter { it.name.contains(searchQuery, ignoreCase = true) }
        base.sortedWith(compareByDescending<ExerciseOption> { it.sessionCount > 0 }.thenBy { it.name })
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
                // P17: this sheet's whole point is its search field; without imePadding the
                // keyboard covered the results it filters.
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // The shared sheet header, like the other three sheets in the app. This one had a
            // bare title row and no close control — the only way out was the scrim or a back
            // gesture. It is the same kind of picker as the library's, which does use it.
            IronLogSheetHeader(
                onClose = onDismiss,
                closeContentDescription = "Close exercise picker"
            ) {
                Text(
                    "SELECT EXERCISE",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f).semantics { heading() }
                )
                Text(
                    // Trained-in-period out of the whole library, rather than a bare count of a
                    // silently period-filtered list. Both numbers are now on screen, so neither
                    // can be mistaken for the other.
                    "${exercises.count { it.sessionCount > 0 }}/${exercises.size} with data",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = DataFontFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IronLogTextField(
                value = searchQuery, onValueChange = { searchQuery = it },
                placeholder = { Text("Search exercises...") }, singleLine = true,
                leadingIcon = { Icon(Icons.Default.Search, null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Clear search"
                            )
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        // The list is the whole library now, so an empty one means the library is
                        // empty — not that nothing was trained in the selected period.
                        text = if (searchQuery.isBlank()) "No exercises in your library yet" else "No match for \"$searchQuery\"",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 148.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    // The 400dp cap was sized for a list the period filter kept at 26 or fewer.
                    // Showing the whole library tripled it to 68, and a 400dp window over 34 rows
                    // is a keyhole. `weight(1f)` lets the grid take the sheet's remaining height
                    // instead — the sheet is already `skipPartiallyExpanded`, so that height is
                    // the full screen minus the header and search field.
                    modifier = Modifier.weight(1f)
                ) {
                    items(filtered, key = { it.id }) { ex ->
                        val isSelected = ex.id == selectedId
                        Card(
                            onClick = {
                                haptic.perform(TouchRole.TICK)
                                onSelect(ex.id)
                            },
                            shape = IronLogCompactShape,
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                            ),
                            border = if (isSelected) BorderStroke(
                                2.dp,
                                MaterialTheme.colorScheme.primary
                            ) else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 64.dp)
                                .semantics {
                                    stateDescription = if (isSelected) "Selected" else "Not selected"
                                }
                        ) {
                            Column(
                                modifier = Modifier.padding(
                                    horizontal = 12.dp,
                                    vertical = 8.dp
                                )
                            ) {
                                Row(verticalAlignment = Alignment.Top) {
                                    Text(
                                        text = ex.name, style = MaterialTheme.typography.bodySmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        maxLines = 2, overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    // U3/K10 SSOT Single-Select Cirkel-Dot Indikator
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .border(
                                                width = 2.dp,
                                                color = if (isSelected) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSelected) {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .background(
                                                        MaterialTheme.colorScheme.primary,
                                                        CircleShape
                                                    )
                                            )
                                        }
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
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = DataFontFamily,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    } else {
                                        // These used to be missing from the list entirely. Saying
                                        // "the charts will be empty" is a different message from
                                        // "this exercise does not exist", and only one of them
                                        // was true.
                                        Text(
                                            text = "no data",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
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
 * The readiness chart's three keys, wrapping BY ITEM.
 *
 * `FlowRow`, not `Row`, and that is the whole reason this is its own composable. A `Row` gives its
 * last child whatever width is left over, so at `font_scale` 1.3 the third item was squeezed and
 * its LABEL broke inside itself — measured, not guessed (`LargeFontWrapScreenshotTest` reads the
 * rendered `TextLayoutResult` and got `[Sleep , debt]`):
 *
 * ```
 * 1.0   — Session RPE   — Life stress   --- Sleep debt
 * 1.3   — Session RPE   — Life stress   --- Sleep
 *                                           debt
 * ```
 *
 * "debt" landed on its own line with no key beside it, which is the one thing a legend cannot
 * afford to lose: its entire job is to pair a key with a name. `FlowRow` moves an item that does
 * not fit down as a WHOLE, key included, and gives it the full width there.
 *
 * **Not a no-break space in the label**, unlike the count-and-unit pairs in the cards above. The
 * pair here is two composables — a `Canvas` and a `Text` — with no character between them to bind,
 * and making the label itself unbreakable inside a `Row` that still squeezes it would only trade
 * the wrap for a clipped label. The container is the only level at which this pair can be held
 * together.
 *
 * Own composable also so the wrapping can be measured against the real card width in a test rather
 * than on a device. The chart cannot come along: Vico
 * delivers its model over a real dispatcher, which is what `LocalInspectionMode` exists to work
 * around in the goldens that do carry a chart. It sits below the legend and constrains nothing
 * about its width.
 *
 * The three colours are passed in rather than looked up here. They are the same values the chart's
 * three lines are built from, and a second lookup would be a second definition of which channel
 * owns which colour — the drift `lines` above is ordered to prevent.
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
 * The surface every analytics chart sits on — now the app's own card, not a local look-alike.
 *
 * This Card was written out seven times in this file, byte for byte, and differed from
 * `IndustrialSectionCard` on two properties: `shapes.medium` (8dp) and flat, against the house
 * card's `shapes.large` (12dp) with a 1dp shadow. That difference was drift, not a decision —
 * confirmed by the owner — so the charts now sit on the same surface as every other card in the
 * app and this wrapper is a one-line delegation rather than a second implementation.
 *
 * Kept as a named wrapper rather than calling `IndustrialSectionCard` at seven sites only so the
 * charts have one place to change. An earlier version of this comment claimed the charts could
 * not use the shared title slot because of their subtitles and legends — that was wrong. Those
 * belong in `content`, which is where they now sit, and the headings go through `title` like
 * every other card in the app.
 */
@Composable
private fun AnalyticsCard(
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
 * What the lifter has beaten lately (AC6).
 *
 * The app has always known its PRs — `getActualPR` computes them and the post-session summary
 * says "3 PRs" — but the number appeared for a few seconds after a session and was then gone.
 * This is the same fact with a memory.
 *
 * Placed directly under the strength chart because that chart plots the line these are the peaks
 * of. Follows the period chips like every other card; an empty period says so rather than
 * disappearing, since a card that vanishes reads as a bug rather than as "nothing this month".
 *
 * Renders nothing at all only when the lifter has never set a PR anywhere — a first program has
 * no records by definition, and an explanation of that on the analytics screen would be noise.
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
                    // A3: SecondaryActionHeight is 48dp, so the row was already tall enough to be
                    // a target — it simply was not one. `clickable` before the padding so the
                    // whole row height belongs to the touch area, and the ripple is clipped to
                    // the row rather than bleeding over the card's corners.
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
                        // The bodyweight multiple only appears once a session has recorded one,
                        // so every record set before AC6 shows the date alone rather than a
                        // fabricated 1.0x.
                        // Locale.ENGLISH like the date above it and like formatWeight beside
                        // it. Without it the phone's locale put a comma in "0,71x BW" next to a
                        // period in "152.5", inside one row.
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
 * A weight that reached here as a `Float`, printed the way a barbell is loaded.
 *
 * `formatWeight` ends in `v.toString()`, which is exactly right for a logged plate weight — an
 * exact `Double` straight out of the DB — and wrong for anything that has been through a `Float`.
 * Widening one carries its binary expansion along: `147.56227f.toDouble()` is
 * `147.56227111816406`, and every digit of that was printed. It put
 * "147.5622711181 6406" in the session list, wrapped over three lines, in a 60dp column.
 *
 * Rounding to two decimals rather than one keeps 1.25kg fractional plates honest while leaving
 * nothing for the expansion to hide in.
 */
private fun formatLiftedWeight(kg: Float): String =
    formatWeight(kotlin.math.round(kg * 100.0) / 100.0)

/**
 * A signed RPE deviation, with the sign decided by what is PRINTED rather than by the raw float.
 *
 * A8: the sign used to come from `value > 0f`, so an average deviation of 0.04 rendered "+0.0" —
 * a signed zero, in a tile whose neighbour already uses "—" to mean "nothing to compare with".
 * A reader has three states to tell apart (above plan, on plan, no data) and two of them looked
 * like a rounding artefact. Rounding first and signing the result collapses every deviation that
 * displays as zero onto one string, in both directions.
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
 * B6 — the sessions behind the strength curve.
 *
 * "What have I done on bench press, session by session, with date, weight, reps and RPE" had no
 * screen. The trend line above answered a version of it and could not be clicked into, which
 * makes a curve an assertion rather than a summary.
 *
 * One row per session, showing that session's TOP set — the same set each dot on the chart above
 * is computed from. Not every set of every session: that is a different and much larger screen,
 * and it would stop this card from being readable as "the numbers behind the graph".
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
        // A19: the count appears ONLY when the list is capped.
        //
        // It used to show unconditionally, as a bare "8" in the corner — an unlabelled number,
        // the same fault A16 fixed one row below it. But labelling it just moved the problem:
        // over eight visible rows, "8 sessions" states a fact the reader can get by counting.
        // The number earns its place in exactly one case, and it is the case where the list
        // CANNOT show it: 40 rows drawn out of 99 that exist. Then it is the only thing on the
        // card saying that 59 sessions are missing, and dropping it would let the card read as
        // the whole history. Rule 26 cuts the redundant instance, not the load-bearing one.
        //
        // A18 turned that answer around, and the same test is why. As a horizontal strip the card
        // shows three tiles at a time whatever the period holds, so the total is never derivable
        // from what is on screen — not at eight sessions and not at ninety-nine. The count is now
        // load-bearing in every case, so it is always shown.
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

        // A18 + A17: a horizontal strip, not a vertical table.
        //
        // Two problems had one answer. The card was a Column of 48dp rows inside a single
        // LazyColumn item: eight sessions took 384dp of a 565dp viewport, and because a Column
        // composes every child whether or not it is on screen, a year of a twice-weekly lift had
        // to be capped at 40 of ~99 rows with no way to reach the rest.
        //
        // A LazyRow fixes both. It virtualises — only the tiles on screen compose — so the cap is
        // gone entirely and a year is as cheap as a month. And the card is now one tile tall
        // instead of eight rows.
        //
        // Horizontal inside a vertical page is also the SAFE nesting, which a vertical inner list
        // would not have been: Compose splits the gesture by axis, so sideways drags move the
        // strip and vertical ones move the tab. An inner vertical scroller on a full-width card
        // traps the page instead — your thumb scrolls the card and the screen stands still until
        // the inner list hits its end.
        //
        // The cost, stated plainly: you can no longer scan a column of e1RM values down the page.
        // Three sessions are visible at a time and each tile carries its own labels. That is the
        // trade the owner chose — glance at the last few, rather than compare the whole column.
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
                        // The unit rides with the number, because the strip has no column header
                        // to carry it — that was A16's answer for a table and it does not survive
                        // the layout change. Naming it per tile costs four characters and keeps
                        // each tile readable on its own; leaving the colour to say "estimate"
                        // would make hue the only channel.
                        //
                        // One decimal: this is an ESTIMATE, and the extra digits formatWeight
                        // used to emit here were the float's binary expansion, not precision.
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

/**
 * A17 + A18: width of one session tile in the horizontal strip.
 *
 * The rows this replaced used `SecondaryActionHeight` (48dp) — a TOUCH TARGET token, on a list
 * nothing could touch — and eight of them took 384dp of a 565dp viewport. The strip is one tile
 * tall instead.
 *
 * 104dp holds the widest realistic line, "47.5 x 17" at 14sp in the monospaced data face, and
 * puts three tiles plus a sliver of the fourth on a 329dp card — the sliver being what says the
 * strip scrolls, together with the edge fade.
 */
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

    // The three text columns are sized in dp, which does not move when the user scales text. At
    // font scale 1.30 "Hamstrings" no longer fitted 90dp and wrapped to "Hamstring / s": the row
    // doubled in height and its bar stopped lining up with its own name. A column whose whole job
    // is to hold text has to grow with the text, so the widths scale by the same factor the
    // glyphs do. The bar absorbs the difference — it is the only flexible element in the row.
    val textScale = LocalDensity.current.fontScale

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                // FIX BUG-009: Accessibility state
                // A4: English. The app's UI is English and this was the only Danish left in the
                // screen's semantics, so TalkBack read "2 af 9 sæt, 3 færre end sidste uge" in
                // the middle of an otherwise English screen. Same class as CLAUDE.md rule 28:
                // the language has to be the app's, not whichever one was nearest when the line
                // was written. It survived this long because nothing renders it visually — only
                // a screen reader ever says it out loud.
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
            // R3: scale the track to max(target, hardSets). An over-target muscle no
            // longer clamps to a full bar that hides the surplus, and the target tick
            // gets a meaningful, always-visible x: at the right edge when under target
            // (the goal line), inside the bar when over (you passed it). The tick is a
            // SHAPE channel so a colour-blind lifter reads compliance without the heat
            // gradient — combined with the bold "x/y" text this is 3 independent
            // channels (S10 REGEL 1). No per-recomposition allocation (float math only).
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
        // Direction vs last week. Deliberately NOT colour-coded: more sets than last week is
        // only "good" while you are under target, and this column cannot know that. Compliance
        // already has two channels (the heat gradient and the target tick), so the arrow adds
        // a third — direction — without asserting a judgement the number does not support.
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