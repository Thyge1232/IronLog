package com.example.mymenuapp.ui.screens.analytics

import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.ui.theme.IronLogTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

/** The coach button hands the export the chip's calendar dates, never its week count (R5:LOGIC-017). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class CoachExportRangeTest {

    @get:Rule
    val compose = createComposeRule()

    private val today = LocalDate.of(2026, 3, 2)

    @Test
    fun `the 6M and 1Y chips span calendar months, not 26 and 52 weeks`() {
        assertEquals(today.minusWeeks(4) to today, chartPeriodRange(ChartPeriod.LAST_4_WEEKS, today))
        assertEquals(today.minusWeeks(12) to today, chartPeriodRange(ChartPeriod.LAST_12_WEEKS, today))
        assertEquals(today.minusMonths(6) to today, chartPeriodRange(ChartPeriod.LAST_6_MONTHS, today))
        assertEquals(today.minusYears(1) to today, chartPeriodRange(ChartPeriod.LAST_YEAR, today))
        assertEquals(ALL_HISTORY_START_DATE to today, chartPeriodRange(ChartPeriod.ALL, today))
    }

    @Test
    fun `captions name calendar months for the 6M and 1Y chips`() {
        assertEquals("4 weeks", chartPeriodSpanLabel(ChartPeriod.LAST_4_WEEKS))
        assertEquals("12 weeks", chartPeriodSpanLabel(ChartPeriod.LAST_12_WEEKS))
        assertEquals("6 months", chartPeriodSpanLabel(ChartPeriod.LAST_6_MONTHS))
        assertEquals("1 year", chartPeriodSpanLabel(ChartPeriod.LAST_YEAR))
        assertEquals("all time", chartPeriodSpanLabel(ChartPeriod.ALL))
    }

    @Test
    fun `the 6M key-lift caption reads six months, never 26 weeks`() {
        compose.setContent {
            IronLogTheme {
                ProgressContent(
                    uiState = AnalyticsUiState(
                        selectedPeriod = ChartPeriod.LAST_6_MONTHS,
                        today = today,
                        keyLifts = listOf(
                            KeyLiftRow(exerciseId = 1L, exerciseName = "Bench Press", topSet = null)
                        ),
                        hardSets = 12
                    ),
                    onSelectPeriod = {},
                    onNavigateToAiExport = { _, _, _ -> }
                )
            }
        }

        compose.onNodeWithText("e1RM · 6 months").assertExists()
        compose.onNodeWithText("26 weeks", substring = true).assertDoesNotExist()
    }

    @Test
    fun `the coach button sends the 6M chip's dates and the shown key lifts`() {
        var from: LocalDate? = null
        var to: LocalDate? = null
        var exerciseIds: List<Long>? = null

        compose.setContent {
            IronLogTheme {
                ProgressContent(
                    uiState = AnalyticsUiState(
                        selectedPeriod = ChartPeriod.LAST_6_MONTHS,
                        today = today,
                        keyLifts = listOf(
                            KeyLiftRow(exerciseId = 1L, exerciseName = "Bench Press", topSet = null)
                        ),
                        hardSets = 12
                    ),
                    onSelectPeriod = {},
                    onNavigateToAiExport = { rangeFrom, rangeTo, ids ->
                        from = rangeFrom
                        to = rangeTo
                        exerciseIds = ids
                    }
                )
            }
        }
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Ask the coach", substring = true))
        compose.onNodeWithText("Ask the coach", substring = true).performClick()
        compose.waitForIdle()

        assertEquals(today.minusMonths(6), from)
        assertEquals(today, to)
        assertEquals(listOf(1L), exerciseIds)
    }
}
