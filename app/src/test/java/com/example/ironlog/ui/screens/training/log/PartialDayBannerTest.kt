package com.example.ironlog.ui.screens.training.log

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.ironlog.ui.theme.IronLogTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

// The banner gives breathing room and a direct Finish button on the right; Discard lives in the top menu.
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class PartialDayBannerTest {

    @get:Rule
    val compose = createComposeRule()

    private fun show(logged: Int, total: Int, onFinish: () -> Unit = {}) {
        compose.setContent {
            IronLogTheme {
                PartialDayBanner(
                    loggedSets = logged,
                    totalSets = total,
                    onFinishWorkout = onFinish
                )
            }
        }
    }

    @Test
    fun `the banner states how much of the day is logged`() {
        show(logged = 3, total = 8)

        compose.onNodeWithText("Unfinished · 3/8 sets").assertIsDisplayed()
        assertTrue(partialDayStatus(3, 8).startsWith("Unfinished · 3/8 sets"))
    }

    @Test
    fun `the banner offers a direct Finish action`() {
        var finished = false
        show(logged = 3, total = 8, onFinish = { finished = true })

        compose.onNodeWithText("Finish").assertIsDisplayed().performClick()
        assertTrue("Finish-knappen kalder onFinishWorkout", finished)
    }

    @Test
    fun `discard lives in the top menu and not in the banner`() {
        show(logged = 3, total = 8)

        compose.onNodeWithText("Discard").assertDoesNotExist()
    }
}
