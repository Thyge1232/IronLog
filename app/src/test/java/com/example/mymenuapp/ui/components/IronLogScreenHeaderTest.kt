package com.example.mymenuapp.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.ui.theme.IronLogTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** DS-001: ét skærmhoved i to størrelser — samme højde, indryk og tilbage-knap overalt. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class IronLogScreenHeaderTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `back button is 48dp and labelled Back`() {
        compose.setContent {
            IronLogTheme {
                IronLogScreenHeader(title = "Progress", onBack = {})
            }
        }

        val back = compose.onNodeWithContentDescription("Back")
        back.assertIsDisplayed()
        val bounds = back.getUnclippedBoundsInRoot()
        assertEquals(48f, bounds.width.value, 0.5f)
        assertEquals(48f, bounds.height.value, 0.5f)
    }

    @Test
    fun `back button pushes the title to the shared start padding`() {
        compose.setContent {
            IronLogTheme {
                IronLogScreenHeader(title = "Progress", onBack = {})
            }
        }

        val left = compose.onNodeWithText("Progress").getUnclippedBoundsInRoot().left
        assertEquals(56f, left.value, 0.5f)
    }

    @Test
    fun `root screen title starts at ScreenPadding without a back button`() {
        compose.setContent {
            IronLogTheme {
                Column {
                    IronLogScreenHeader(title = "Program")
                }
            }
        }

        val left = compose.onNodeWithText("Program").getUnclippedBoundsInRoot().left
        assertEquals(16f, left.value, 0.5f)
    }

    @Test
    fun `root and compact headers share the 56dp height`() {
        compose.setContent {
            IronLogTheme {
                Column {
                    IronLogScreenHeader(title = "Program", modifier = Modifier.testTag("root"))
                    CompactIndustrialTopBar(title = "Backup", modifier = Modifier.testTag("compact"))
                }
            }
        }

        listOf("root", "compact").forEach { tag ->
            val height = compose.onNodeWithTag(tag).getUnclippedBoundsInRoot().height
            assertEquals("$tag-højden skal være 56dp", 56f, height.value, 0.5f)
        }
    }

    @Test
    fun `compact header puts the back chevron on the same start padding as the root header`() {
        compose.setContent {
            IronLogTheme {
                CompactIndustrialTopBar(title = "Backup", onBack = {})
            }
        }

        val back = compose.onNodeWithContentDescription("Back").getUnclippedBoundsInRoot()
        assertEquals(48f, back.width.value, 0.5f)
        assertEquals(48f, back.height.value, 0.5f)
        assertEquals(56f, compose.onNodeWithText("Backup").getUnclippedBoundsInRoot().left.value, 0.5f)
    }

    @Test
    fun `compact header shows the subtitle under the title`() {
        compose.setContent {
            IronLogTheme {
                CompactIndustrialTopBar(
                    title = "Today",
                    subtitle = "Upper Lower · Block 2",
                    onBack = {}
                )
            }
        }

        compose.onNodeWithText("Today").assertIsDisplayed()
        compose.onNodeWithText("Upper Lower · Block 2").assertIsDisplayed()
    }
}
