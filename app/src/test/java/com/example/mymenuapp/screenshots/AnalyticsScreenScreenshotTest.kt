package com.example.mymenuapp.screenshots

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.domain.BodyweightReading
import com.example.mymenuapp.domain.OneRmTrendCalculator
import com.example.mymenuapp.domain.ReadinessIcon
import com.example.mymenuapp.domain.ReadinessTone
import com.example.mymenuapp.domain.ReadinessVerdict
import com.example.mymenuapp.domain.RelativeStrengthCalculator
import com.example.mymenuapp.domain.Session1RMPoint
import com.example.mymenuapp.ui.screens.analytics.AnalyticsContent
import com.example.mymenuapp.ui.screens.analytics.AnalyticsKpiData
import com.example.mymenuapp.ui.screens.analytics.AnalyticsUiState
import com.example.mymenuapp.ui.screens.analytics.ChartPeriod
import com.example.mymenuapp.ui.screens.analytics.ExerciseOption
import com.example.mymenuapp.ui.screens.analytics.relativeStrengthSeries
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.github.takahirom.roborazzi.captureRoboImage
import com.patrykandpatrick.vico.core.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.core.cartesian.data.columnSeries
import com.patrykandpatrick.vico.core.cartesian.data.lineSeries
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/**
 * The analytics screen as a WHOLE, in both themes — where the isolated card goldens
 * (`overall-card-*`, `relative-strength-card-*`, `readiness-legend`) stop.
 *
 * The existing card goldens prove each card renders; this one proves the chrome they sit inside
 * (top bar, tabs, filter row, pager) and the Exercise tab's stack hold together on one screen.
 *
 * The date is pinned: `AnalyticsContent.today` feeds the top bar's window, the axis edges and the
 * week labels, so the image never matches twice otherwise — the same reason RelativeStrengthCard
 * takes `clockToday`.
 *
 * `LocalInspectionMode` is what makes the Vico charts render at all in Robolectric — the model
 * producers deliver over `Dispatchers.Default` (a real thread pool), so without it the capture
 * races the model and can photograph an empty plot. See `RelativeStrengthCardScreenshotTest`.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class AnalyticsScreenScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val today = LocalDate.of(2026, 3, 30)          // a Monday
    private val start = today.minusWeeks(ChartPeriod.LAST_4_WEEKS.weeks.toLong())

    /** Four weekly sessions across the 4-week window, e1RM climbing 150 → 159. */
    private val sessions: List<Session1RMPoint> = (0..3).map { week ->
        Session1RMPoint(
            date = start.plusWeeks(week.toLong()),
            raw1RM = 150f + week * 3f,
            topWeight = 120f + week * 2f,
            hasRpe = true,
            topRpe = 8f,
            topReps = 5
        )
    }

    /** A weigh-in on every session day, drifting 84 → 82.8 kg. */
    private val weighIns: List<BodyweightReading> = (0..3).map { week ->
        BodyweightReading(start.plusWeeks(week.toLong()), 84f - week * 0.4f)
    }

    private val oneRmTrend = OneRmTrendCalculator.compute(
        points = sessions,
        startDate = start,
        periodWeeks = ChartPeriod.LAST_4_WEEKS.weeks,
        measuredSingle = 180.0,
        today = today
    )

    private val relativeTrend = RelativeStrengthCalculator.compute(
        points = sessions,
        weighIns = weighIns,
        startDate = start,
        periodWeeks = ChartPeriod.LAST_4_WEEKS.weeks,
        today = today
    )

    /** Weekly tonnage in kg, one column per week — the ViewModel's non-yearly x-space (x = 0,7,14,21). */
    private val volumeXs: List<Float> = (0 until ChartPeriod.LAST_4_WEEKS.weeks).map { (it * 7).toFloat() }
    private val volumeYs: List<Float> = listOf(5200f, 6100f, 5800f, 6400f)

    private val strengthProducer = CartesianChartModelProducer().also { producer ->
        runBlocking {
            producer.runTransaction {
                lineSeries {
                    series(oneRmTrend.scatterX, oneRmTrend.scatterY)
                    series(oneRmTrend.trendX, oneRmTrend.trendY)
                    val pr = oneRmTrend.historicalPR
                    if (pr != null && pr > 0) {
                        val maxDay = oneRmTrend.scatterX.maxOrNull() ?: 0f
                        series(listOf(0f, maxDay), listOf(pr.toFloat(), pr.toFloat()))
                    }
                }
            }
        }
    }

    private val relativeStrengthProducer = CartesianChartModelProducer().also { producer ->
        runBlocking { producer.runTransaction { relativeStrengthSeries(relativeTrend) } }
    }

    private val volumeProducer = CartesianChartModelProducer().also { producer ->
        runBlocking {
            producer.runTransaction { columnSeries { series(x = volumeXs, y = volumeYs) } }
        }
    }

    // The readiness chart lives on the Whole Body tab, off-screen in the default pager position,
    // and its card draws a placeholder unless a channel has data — an empty producer is never read.
    private val readinessProducer = CartesianChartModelProducer()

    private val strengthYRange: Pair<Float, Float>? = run {
        val ys = oneRmTrend.scatterY + oneRmTrend.trendY +
            (oneRmTrend.historicalPR?.let { listOf(it.toFloat()) } ?: emptyList())
        val lo = ys.minOrNull()
        val hi = ys.maxOrNull()
        if (lo != null && hi != null) lo to hi else null
    }

    private val uiState = AnalyticsUiState(
        selectedPeriod = ChartPeriod.LAST_4_WEEKS,
        selectedExerciseId = 1L,
        availableExercises = listOf(
            ExerciseOption(id = 1L, name = "Bench Press", sessionCount = 4, equipment = "Barbell")
        ),
        hasOneRMData = oneRmTrend.hasData,
        strengthYRange = strengthYRange,
        historicalPR = oneRmTrend.historicalPR,
        latestOneRM = oneRmTrend.scatterY.lastOrNull(),
        exerciseSessions = oneRmTrend.sessions,
        readinessVerdict = ReadinessVerdict(
            tone = ReadinessTone.GOOD,
            icon = ReadinessIcon.TREND_UP,
            headline = "PROGRESSING — block is working",
            detail = "1RM trend +2.1kg over 4w (+8% volume). Block is working."
        ),
        relativeStrength = relativeTrend,
        hasVolumeData = true,
        volumeYMax = volumeYs.maxOrNull(),
        latestVolumeTonnage = volumeYs.lastOrNull { it > 0f }
    )

    /** Kept consistent with [uiState.readinessVerdict] — the Coach's Corner tiles echo these. */
    private val kpiData = AnalyticsKpiData(
        volumeChangePercent = 8.2f,
        oneRMChangeKg = 2.1f,
        workoutCount = 12,
        fatiguePercent = 3.2f,
        baselineWeeks = 4,
        formGapReliable = true,
        inHighVolumeBlock = false,
        expectedVolumeDrop = false,
        intensityChangePercent = 13f,
        hasPreviousBaseline = true
    )

    private fun capture(name: String, dark: Boolean) {
        compose.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) {
                IronLogTheme(darkTheme = dark) {
                    AnalyticsContent(
                        uiState = uiState,
                        kpiData = kpiData,
                        onNavigateToAiExport = {},
                        onSelectPeriod = {},
                        onSelectExercise = {},
                        onLogBodyweight = { _, _ -> },
                        onToggleKeyLiftPicker = {},
                        onToggleKeyLiftPinned = { _, _ -> },
                        strengthModelProducer = strengthProducer,
                        relativeStrengthModelProducer = relativeStrengthProducer,
                        volumeModelProducer = volumeProducer,
                        readinessModelProducer = readinessProducer,
                        today = today
                    )
                }
            }
        }
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun `analytics light`() = capture("analytics-light", dark = false)

    @Test
    fun `analytics dark`() = capture("analytics-dark", dark = true)
}
