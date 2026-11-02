package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.ui.theme.IronLogTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** UX-010: banneret er ren status; Finish ligger i afslut-baren, Discard i topmenuen. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class PartialDayBannerTest {

    @get:Rule
    val compose = createComposeRule()

    private fun show(logged: Int, total: Int) {
        compose.setContent {
            IronLogTheme {
                PartialDayBanner(loggedSets = logged, totalSets = total)
            }
        }
    }

    @Test
    fun `the banner states how much of the day is logged`() {
        show(logged = 3, total = 8)

        compose.onNodeWithText("Never finished · 3 of 8 sets logged").assertExists()
    }

    @Test
    fun `the banner offers no action of its own`() {
        show(logged = 3, total = 8)

        compose.onNodeWithText("Never finished · 3 of 8 sets logged").assertExists()
        compose.onNodeWithText("Finish").assertDoesNotExist()
        compose.onNodeWithText("Discard").assertDoesNotExist()
        assertTrue(partialDayStatus(3, 8).startsWith("Never finished · 3 of 8 sets logged"))
    }
}
