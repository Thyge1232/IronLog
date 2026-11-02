package com.example.mymenuapp.nav

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnit
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.ui.theme.IronLogTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** UI-002: ved 2,0× får alle fanelabels én fælles størrelse — ikke hver sin. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class BottomNavLabelSizeTest {

    @get:Rule
    val compose = createComposeRule()

    private fun showAtFontScale(fontScale: Float) {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = density.density, fontScale = fontScale)
            ) {
                IronLogTheme {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Spacer(Modifier.weight(1f))
                            BottomNavBar(
                                selectedTab = BottomNavDestination.Library,
                                onTabClick = {},
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }

    @Test
    fun `alle fire labels har samme stoerrelse ved 2_0`() {
        showAtFontScale(2f)
        val sizes = listOf("Today", "Program", "Exercises", "Progress")
            .map { label -> compose.onNodeWithText(label, useUnmergedTree = true).textFontSize() }
        assertEquals("fanelabels skal dele én størrelse: $sizes", 1, sizes.distinct().size)
    }

    @Test
    fun `Exercises klippes ikke ved 2_0`() {
        showAtFontScale(2f)
        val layout = compose.onNodeWithText("Exercises", useUnmergedTree = true).textLayout()
        // The label is laid out unwrapped (softWrap = false), so clipping means wider than its slot.
        assertTrue(
            "Exercises blev klippet",
            layout.multiParagraph.intrinsics.maxIntrinsicWidth <= layout.layoutInput.constraints.maxWidth
        )
        assertFalse("Exercises blev ellipseret", layout.isLineEllipsized(0))
    }

    private fun SemanticsNodeInteraction.textFontSize(): TextUnit = textLayout().layoutInput.style.fontSize

    private fun SemanticsNodeInteraction.textLayout(): TextLayoutResult {
        val layouts = mutableListOf<TextLayoutResult>()
        fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!.invoke(layouts)
        return layouts.first()
    }
}
