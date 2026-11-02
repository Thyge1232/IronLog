package com.example.mymenuapp.ui.components

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.ui.theme.IronLogTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** R5:DS-002: én rod-header med Settings yderst og heading() på titlen. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class IronLogRootHeaderTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `title keeps heading semantics and Settings opens from the trailing slot`() {
        var opened = false
        compose.setContent {
            IronLogTheme {
                IronLogRootHeader(
                    title = "Progress",
                    onOpenSettings = { opened = true }
                )
            }
        }

        compose.onNodeWithText("Progress")
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        compose.onNodeWithContentDescription("Settings").performClick()

        assertTrue("the shared header must route the Settings tap", opened)
    }

    @Test
    fun `Settings itself renders the header without its own Settings action`() {
        compose.setContent {
            IronLogTheme {
                IronLogRootHeader(title = "Settings", onBack = {})
            }
        }

        compose.onNodeWithContentDescription("Back").assertExists()
        compose.onNodeWithContentDescription("Settings").assertDoesNotExist()
    }
}
