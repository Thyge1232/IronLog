package com.example.mymenuapp.screenshots

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.domain.BodyweightReading
import com.example.mymenuapp.domain.RelativeStrengthCalculator
import com.example.mymenuapp.domain.Session1RMPoint
import com.example.mymenuapp.ui.screens.analytics.AnalyticsUiState
import com.example.mymenuapp.ui.screens.analytics.ChartPeriod
import com.example.mymenuapp.ui.screens.analytics.RelativeStrengthCard
import com.example.mymenuapp.ui.screens.analytics.relativeStrengthSeries
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.github.takahirom.roborazzi.captureRoboImage
import com.patrykandpatrick.vico.core.cartesian.data.CartesianChartModelProducer
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/**
 * PR-07's card, on data that contains the one shape the owner's own history does not.
 *
 * Every completed session since 2025-02-01 carries a measured bodyweight, so on the real device
 * the interpolation never fires and the line never breaks. Both are still rules the card has to
 * render correctly the day a stretch goes unlogged — this is where they can be seen.
 *
 * The date is pinned. Otherwise the week labels and the window's right edge move daily and the
 * image never matches twice.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class RelativeStrengthCardScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val today = LocalDate.of(2026, 3, 30)          // a Monday
    private val start = today.minusWeeks(12)               // ChartPeriod.LAST_3_MONTHS

    /**
     * Twelve weeks: weigh-ins twice a week, then a four-week hole that exceeds the ceiling, then
     * weigh-ins again. Sessions run throughout, so the middle stretch has lifts with no weight.
     */
    private val weighIns: List<BodyweightReading> = buildList {
        for (day in 0..28 step 3) add(BodyweightReading(start.plusDays(day.toLong()), 84f - day * 0.05f))
        for (day in 56..84 step 3) add(BodyweightReading(start.plusDays(day.toLong()), 81f - (day - 56) * 0.04f))
    }

    private val sessions: List<Session1RMPoint> = (0..84 step 7).map { day ->
        Session1RMPoint(
            date = start.plusDays(day.toLong()),
            raw1RM = 140f + day * 0.25f,
            topWeight = 120f,
            hasRpe = false,
            topReps = 3
        )
    }

    private val trend = RelativeStrengthCalculator.compute(
        points = sessions,
        weighIns = weighIns,
        startDate = start,
        periodWeeks = ChartPeriod.LAST_3_MONTHS.weeks,
        today = today
    )

    private val producer = CartesianChartModelProducer().also { producer ->
        runBlocking { producer.runTransaction { relativeStrengthSeries(trend) } }
    }

    /**
     * A2: one session is one ratio point, and a one-point line draws nothing. The card must drop
     * the ratio layer, its right axis and its legend entry rather than framing an empty curve.
     */
    private val oneSessionTrend = RelativeStrengthCalculator.compute(
        points = listOf(sessions.first()),
        weighIns = weighIns,
        startDate = start,
        periodWeeks = ChartPeriod.LAST_3_MONTHS.weeks,
        today = today
    )

    private val oneSessionProducer = CartesianChartModelProducer().also { producer ->
        runBlocking { producer.runTransaction { relativeStrengthSeries(oneSessionTrend) } }
    }

    @Composable
    private fun Card(
        state: com.example.mymenuapp.domain.RelativeStrengthTrend,
        modelProducer: CartesianChartModelProducer
    ) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                RelativeStrengthCard(
                    uiState = AnalyticsUiState(
                        selectedPeriod = ChartPeriod.LAST_3_MONTHS,
                        relativeStrength = state
                    ),
                    relativeStrengthModelProducer = modelProducer,
                    modifier = Modifier.fillMaxWidth(),
                    clockToday = today
                )
            }
        }
    }

    private fun capture(
        name: String,
        dark: Boolean,
        state: com.example.mymenuapp.domain.RelativeStrengthTrend = trend,
        modelProducer: CartesianChartModelProducer = producer
    ) {
        // Inspection mode is what makes this test order-independent, and it is not cosmetic.
        // Vico hands the model to the host over `Dispatchers.Default`
        // (`CartesianChartModelProducer.getDispatcher`), a real thread pool that neither
        // `waitForIdle` nor Roborazzi can wait for — so the capture raced the model and could win,
        // writing a card with its heading, figure and legend around an empty plot. Measured:
        // `DesignSystemScreenshotTest`'s `tokenSheet_*`/`numpad_*` running first lost the race for
        // this class's FIRST test, while the class alone passed. `LocalInspectionMode` is Vico's
        // own synchronous path — registration under `runBlocking` on `Unconfined`, diff animation
        // skipped — so the model is set during composition. Rejected: `forkEvery = 1` (hides the
        // race, slows the suite) and a sleep before the capture (still a race, just a longer one).
        compose.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) {
                IronLogTheme(darkTheme = dark) { Card(state, modelProducer) }
            }
        }
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun `relative strength card light`() = capture("relative-strength-card-light", dark = false)

    @Test
    fun `relative strength card dark`() = capture("relative-strength-card-dark", dark = true)

    @Test
    fun `relative strength card with a single session`() = capture(
        "relative-strength-card-one-point",
        dark = false,
        state = oneSessionTrend,
        modelProducer = oneSessionProducer
    )
}
