package com.example.mymenuapp.ui.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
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
        compose.setContent {
            IronLogTheme {
                IronLogBottomSheet(
                    onDismissRequest = {},
                    footer = { Text("Footer action") }
                ) { Text("Body") }
            }
        }
        compose.waitForIdle()
        val rootBottom = compose.onRoot().getUnclippedBoundsInRoot().bottom
        val footerBottom = compose.onNodeWithText("Footer action").getUnclippedBoundsInRoot().bottom
        val gap = rootBottom - footerBottom
        assertTrue("Footer skal have mindst 16dp til bunden, var $gap", gap >= 16.dp)
    }
}
