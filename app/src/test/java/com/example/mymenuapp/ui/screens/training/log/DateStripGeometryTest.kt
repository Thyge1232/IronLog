package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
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
    fun `the strip names the month the week belongs to`() {
        show()

        compose.onNodeWithText("October 2026").assertExists()
    }
}
