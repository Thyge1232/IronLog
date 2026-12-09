package com.example.mymenuapp.ui.components

import androidx.compose.ui.unit.height
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.example.mymenuapp.ui.theme.SheetGutter
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalRoborazziApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class IronLogSheetFooterFontScaleTest {

    @get:Rule
    val compose = createComposeRule()

    private fun show(dark: Boolean) {
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column(modifier = Modifier.padding(horizontal = SheetGutter, vertical = 12.dp)) {
                        IronLogSheetFooter(
                            primaryText = "Replace exercise",
                            onPrimaryClick = {},
                            secondaryText = "Cancel",
                            onSecondaryClick = {}
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    @Test
    @Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 2.0f)
    fun `footerknapper stables ved skriftskala 2_0 lyst`() {
        show(dark = false)
        assertStacked()
        captureScreenRoboImage("src/test/screenshots/s15b-footer-font2-light.png")
    }

    @Test
    @Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 2.0f)
    fun `footerknapper stables ved skriftskala 2_0 moerkt`() {
        show(dark = true)
        assertStacked()
        captureScreenRoboImage("src/test/screenshots/s15b-footer-font2-dark.png")
    }

    @Test
    @Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 1.0f)
    fun `footerknapper staar side om side ved skriftskala 1_0`() {
        show(dark = false)
        val primary = compose.onNodeWithText("Replace exercise").getUnclippedBoundsInRoot()
        val secondary = compose.onNodeWithText("Cancel").getUnclippedBoundsInRoot()
        assertEquals(primary.top, secondary.top)
        assertTrue(secondary.left < primary.left)
    }

    private fun assertStacked() {
        val primary = compose.onNodeWithText("Replace exercise").getUnclippedBoundsInRoot()
        val secondary = compose.onNodeWithText("Cancel").getUnclippedBoundsInRoot()
        assertTrue("sekundaer skal ligge under primaer", secondary.top > primary.bottom)
        assertTrue("touch-hoejde skal vaere >= 48 dp, var ${primary.height}", primary.height >= 48.dp)
        assertTrue("touch-hoejde skal vaere >= 48 dp, var ${secondary.height}", secondary.height >= 48.dp)
    }
}
