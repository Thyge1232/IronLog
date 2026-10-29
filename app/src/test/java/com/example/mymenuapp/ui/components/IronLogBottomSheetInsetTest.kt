package com.example.mymenuapp.ui.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.ui.theme.IronLogTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// T-06: footeren holder afstand til bunden (ingen kollaps af 16dp bundpadding ved nav-bar-fix).
@OptIn(ExperimentalMaterial3Api::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class IronLogBottomSheetInsetTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `sheet footer keeps its distance to the bottom`() {
        var density: Density? = null
        compose.setContent {
            density = LocalDensity.current
            IronLogTheme {
                IronLogBottomSheet(
                    onDismissRequest = {},
                    footer = { Text("Footer action") }
                ) { Text("Body") }
            }
        }
        compose.waitForIdle()
        // Sheetet ligger i dialog-vinduets eget rod; onRoot() ville se to rødder.
        val footer = compose.onNodeWithText("Footer action")
        val footerBottomPx = footer.fetchSemanticsNode().boundsInRoot.bottom
        val rootHeightPx = footer.fetchSemanticsNode().layoutInfo.coordinates
            .findRootCoordinates().size.height
        val gap = with(density!!) { (rootHeightPx - footerBottomPx).toDp() }
        assertTrue("Footer skal have mindst 16dp til bunden, var $gap", gap >= 16.dp)
    }
}
