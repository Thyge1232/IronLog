package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.ui.theme.IronLogTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** UX-010: banneret er ren status; afslut-baren er skærmens eneste Finish. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class PartialDayBannerTest {

    @get:Rule
    val compose = createComposeRule()

    private fun show(logged: Int, total: Int, onDiscard: () -> Unit = {}) {
        compose.setContent {
            IronLogTheme {
                PartialDayBanner(loggedSets = logged, totalSets = total, onDiscard = onDiscard)
            }
        }
    }

    @Test
    fun `the banner states how much of the day is logged`() {
        show(logged = 3, total = 8)

        compose.onNodeWithText("Never finished · 3 of 8 sets logged").assertExists()
    }

    @Test
    fun `the banner offers no second Finish`() {
        show(logged = 3, total = 8)

        compose.onNodeWithText("Finish").assertDoesNotExist()
        assertTrue(partialDayStatus(3, 8).startsWith("Never finished · 3 of 8 sets logged"))
    }

    @Test
    fun `discard still leaves the banner`() {
        var discarded = 0
        show(logged = 3, total = 8, onDiscard = { discarded++ })

        compose.onNodeWithText("Discard").performClick()
        assertEquals(1, discarded)
    }
}
