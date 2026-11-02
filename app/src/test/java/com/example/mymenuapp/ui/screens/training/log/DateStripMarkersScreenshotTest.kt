package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.DayLabel
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/** DS-007/DS-015: færdig, delvis, misset og kommende dag i begge temaer. */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class DateStripMarkersScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val today = LocalDate.of(2026, 11, 5)

    private fun capture(name: String, dark: Boolean) {
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 16.dp),
                        contentAlignment = Alignment.TopCenter
                    ) { DateStripSample() }
                }
            }
        }
        compose.waitForIdle()
        captureScreenRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun `date strip markers light`() = capture("date-strip-markers-light", dark = false)

    @Test
    fun `date strip markers dark`() = capture("date-strip-markers-dark", dark = true)

    @Composable
    private fun DateStripSample() {
        DateStrip(
            today = today,
            selectedDate = today,
            dayLabels = mapOf(
                today.minusDays(3) to DayLabel(dayType = "Push A", isCompleted = true),
                today.minusDays(2) to DayLabel(dayType = "Pull A", isCompleted = false, hasLoggedSets = true),
                today.minusDays(1) to DayLabel(dayType = "Legs A", isCompleted = false),
                today.plusDays(1) to DayLabel(dayType = "Push B", isCompleted = false)
            ),
            onDateSelected = {}
        )
    }
}
