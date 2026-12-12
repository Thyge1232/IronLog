package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.ui.theme.IronLogTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/** T-02 + UX-15: ved fontScale >= 1.3 forkortes "Today" til "Td", så nabo-etiketter aldrig støder sammen. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w360dp-h873dp-440dpi")
// Native grafik måler rigtig tekst; uden den er etiketter 0 dp brede.
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DateStripFontScaleTest {

    @get:Rule
    val compose = createComposeRule()

    private val today = LocalDate.of(2026, 10, 29)

    private fun showAtScale(fontScale: Float) {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = density.density, fontScale = fontScale)
            ) {
                IronLogTheme {
                    Surface(color = MaterialTheme.colorScheme.background) {
                        DateStrip(
                            today = today,
                            selectedDate = today,
                            dayLabels = emptyMap(),
                            onDateSelected = {}
                        )
                    }
                }
            }
        }
    }

    @Test
    fun `at font scale 2 Today stays whole via autosize on one line and day numbers share a top`() {
        showAtScale(2.0f)

        compose.onNodeWithText("Td", useUnmergedTree = true).assertDoesNotExist()
        val label = compose.onNodeWithText("Today", useUnmergedTree = true)
        val layout = label.textLayout()
        assertEquals("Today skal stå på én linje", 1, layout.lineCount)
        assertFalse("Today må ikke klippes i bredden", layout.didOverflowWidth)

        val todayNumber = compose.onNodeWithText("29", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val neighbourNumber = compose.onNodeWithText("28", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertEquals(
            "datotallene skal stå på samme linje",
            neighbourNumber.top.value,
            todayNumber.top.value,
            0.5f
        )
    }

    @Test
    fun `at font scale 1_3 Today does not collide with neighbor day labels`() {
        showAtScale(1.3f)

        val todayBounds = compose.onNodeWithText("Today", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val wedBounds = compose.onNodeWithText("Wed", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val friBounds = compose.onNodeWithText("Fri", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue("Wed må ikke overlappe Today", wedBounds.right.value <= todayBounds.left.value)
        assertTrue("Today må ikke overlappe Fri", todayBounds.right.value <= friBounds.left.value)
    }

    @Test
    fun `at normal font scale Today keeps its full label`() {
        showAtScale(1.0f)

        compose.onNodeWithText("Today", useUnmergedTree = true).assertExists()
    }

    private fun SemanticsNodeInteraction.textLayout(): TextLayoutResult {
        val layouts = mutableListOf<TextLayoutResult>()
        fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!.invoke(layouts)
        return layouts.first()
    }
}
