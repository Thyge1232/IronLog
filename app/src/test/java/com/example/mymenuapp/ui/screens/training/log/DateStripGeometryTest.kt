package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import org.junit.Assert.assertEquals
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.DayLabel
import com.example.mymenuapp.ui.theme.IronLogTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

// 360dp er den smalle referencedbredde: 8dp riller giver syv celler à (360−16)/7 = 49,1dp (R4:A11Y-004).
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w360dp-h873dp-440dpi")
class DateStripGeometryTest {

    @get:Rule
    val compose = createComposeRule()

    private val today = LocalDate.of(2026, 10, 28)
    private val monday = LocalDate.of(2026, 10, 26)
    private val dayFormatter = DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH)

    private fun show(selectedDate: LocalDate = today) {
        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    DateStrip(
                        today = today,
                        selectedDate = selectedDate,
                        dayLabels = emptyMap(),
                        onDateSelected = {}
                    )
                }
            }
        }
    }

    @Test
    fun `every day cell keeps a 48dp target on a 360dp screen`() {
        show()

        (0..6).forEach { offset ->
            val date = monday.plusDays(offset.toLong())
            val label = "${date.format(dayFormatter)} ${date.dayOfMonth}" +
                if (date == today) ", today" else ""
            compose.onNodeWithContentDescription(label).assertWidthIsAtLeast(48.dp)
        }
    }

    @Test
    fun `the strip carries no month line and no legend`() {
        show()

        compose.onNodeWithText("October 2026").assertDoesNotExist()
        compose.onNodeWithText("Done").assertDoesNotExist()
        compose.onNodeWithText("Missed").assertDoesNotExist()
        compose.onNodeWithText("Planned").assertDoesNotExist()
    }

    // UX-002: 74 dp er stribens budget; cellen må ikke vokse ud over det med en ekstra bundgutter.
    @Test
    fun `the strip fits its 74dp height budget`() {
        show()

        val strip = compose.onNodeWithTag(DateStripTag).getUnclippedBoundsInRoot()
        assertEquals("stribens højde", 74f, strip.height.value, 1f)
    }

    @Test
    fun `a past unfinished day with logged sets reads partial, not missed`() {
        val pastDay = monday
        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    DateStrip(
                        today = today,
                        selectedDate = today,
                        dayLabels = mapOf(pastDay to DayLabel("Push", isCompleted = false)),
                        onDateSelected = {},
                        partialDates = setOf(pastDay)
                    )
                }
            }
        }

        compose.onNodeWithContentDescription("Mon 26").assertExists()
        compose.onNode(
            hasContentDescription("Mon 26") and
                SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "partial")
        ).assertExists()
    }

    @Test
    fun `swiping horizontally scrolls the week without changing selectedDate`() {
        var selected = today
        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    DateStrip(
                        today = today,
                        selectedDate = selected,
                        dayLabels = emptyMap(),
                        onDateSelected = { selected = it }
                    )
                }
            }
        }

        compose.onNodeWithContentDescription("Wed 28, today").assertExists()

        compose.onNodeWithContentDescription("Sun 1").performTouchInput {
            swipeLeft(startX = right, endX = 0f)
        }

        compose.onNodeWithContentDescription("Mon 2").assertExists()
        assertEquals(today, selected)

        compose.onNodeWithContentDescription("Mon 2").performClick()
        assertEquals(LocalDate.of(2026, 11, 2), selected)
    }
}
