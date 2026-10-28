package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.ui.theme.IronLogTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class NoWorkoutContentTest {

    @get:Rule
    val compose = createComposeRule()

    private val date = LocalDate.of(2026, 3, 4)

    private fun show(
        isFuture: Boolean,
        plannedDayType: String? = null,
        onStart: () -> Unit = {}
    ) {
        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    NoWorkoutContent(
                        date = date,
                        isToday = false,
                        isFuture = isFuture,
                        plannedDayType = plannedDayType,
                        rotationDays = 8,
                        onStart = onStart,
                        onImportFromProgram = {},
                        onCopyFromHistory = {},
                        onGoToToday = {}
                    )
                }
            }
        }
    }

    @Test
    fun `a missed planned day offers to log it without naming another day's template`() {
        var started = false
        show(isFuture = false, plannedDayType = "Legs A", onStart = { started = true })

        compose.onNodeWithText("Log Legs A").assertDoesNotExist()
        compose.onNodeWithText("Log it now").assertIsDisplayed().performClick()
        assertTrue("the CTA opens the picker for this date", started)
    }

    @Test
    fun `a future rest day offers to add a workout`() {
        show(isFuture = true)

        compose.onNodeWithText("Add a workout").assertIsDisplayed()
    }
}
