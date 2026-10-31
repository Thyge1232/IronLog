package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.ui.theme.IronLogTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** R8:A11Y-005: PartialDayBanner finish vs discard adskillelse og handlinger. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class PartialDayBannerTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `partial day banner renders prompt and actions trigger callbacks`() {
        var finished = 0
        var discarded = 0
        compose.setContent {
            IronLogTheme {
                PartialDayBanner(
                    onFinish = { finished++ },
                    onDiscard = { discarded++ }
                )
            }
        }

        compose.onNodeWithText("Never finished").assertExists()

        compose.onNodeWithText("Finish").performClick()
        assertEquals(1, finished)
        assertEquals(0, discarded)

        compose.onNodeWithText("Discard").performClick()
        assertEquals(1, finished)
        assertEquals(1, discarded)
    }
}
