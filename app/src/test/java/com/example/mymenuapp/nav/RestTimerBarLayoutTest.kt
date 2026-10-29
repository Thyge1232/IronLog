package com.example.mymenuapp.nav

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.ui.theme.IronLogTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class RestTimerBarLayoutTest {

    @get:Rule
    val compose = createComposeRule()

    private var labelMediumSize = 0f
    private var fontScaleInComposition = 0f

    private fun showAtFontScale(fontScale: Float) {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = density.density, fontScale = fontScale)
            ) {
                IronLogTheme {
                    labelMediumSize = MaterialTheme.typography.labelMedium.fontSize.value
                    fontScaleInComposition = LocalDensity.current.fontScale
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Spacer(Modifier.weight(1f))
                            RestTimerBar(
                                secondsRemaining = 102,
                                selectedDuration = 150,
                                onPresetSelected = {},
                                onAdd30 = {},
                                onSkip = {}
                            )
                        }
                    }
                }
            }
        }
    }

    @Test
    fun `Rest staar over tiden i temaets labelstil`() {
        showAtFontScale(1f)

        val rest = compose.onNodeWithText("Rest", useUnmergedTree = true)
        rest.assertIsDisplayed()
        assertEquals(
            "Rest skal bruge MaterialTheme.typography.labelMedium",
            labelMediumSize,
            rest.textLayout().layoutInput.style.fontSize.value,
            0.01f
        )

        val label = rest.getUnclippedBoundsInRoot()
        val time = compose.onNodeWithText("1:42", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        assertEquals("Rest og tiden skal starte samme sted", label.left.value, time.left.value, 0.5f)
        assertTrue("Rest skal staa over tiden", label.bottom.value <= time.top.value + 0.5f)
        assertEquals(
            "Rest + tid skal fylde de 56dp, baren havde foer labelen",
            56f,
            time.bottom.value - label.top.value,
            0.5f
        )
    }

    @Test
    fun `Skip har fuld tekst og 48dp target ved fontScale 2_0`() {
        showAtFontScale(2f)
        assertSkipNotClipped()
    }

    @Test
    @Config(qualifiers = "w360dp-h873dp-440dpi")
    fun `Skip har fuld tekst og 48dp target ved fontScale 2_0 paa 360dp`() {
        showAtFontScale(2f)
        assertSkipNotClipped()
    }

    private fun assertSkipNotClipped() {
        assertEquals("fontScale skal vaere 2,0 i denne test", 2f, fontScaleInComposition)
        compose.onNodeWithText("Rest").assertIsDisplayed()

        val skipButton = compose.onNodeWithText("Skip").assertIsDisplayed()
        val button = skipButton.getUnclippedBoundsInRoot()
        assertTrue("Skip-knappen er ${button.height}, skal vaere mindst 48dp", button.height >= 48.dp)

        val layout = compose.onNodeWithText("Skip", useUnmergedTree = true).textLayout()
        assertEquals("Skip skal staa paa én linje", 1, layout.lineCount)
        assertFalse("Skip blev klippet lodret eller vandret", layout.hasVisualOverflow)
        assertFalse("Skip blev ellipseret", layout.isLineEllipsized(0))
        val inkWidth = layout.getLineRight(0) - layout.getLineLeft(0)
        assertTrue(
            "Skip rager ud af tekstfladen: $inkWidth px i ${layout.size.width} px",
            inkWidth <= layout.size.width + 0.5f
        )
        assertTrue(
            "Skip-knappen er ${button.width}, teksten maaler ${layout.size.width} px",
            with(compose.density) { button.width.toPx() } >= layout.size.width
        )
    }

    private fun SemanticsNodeInteraction.textLayout(): TextLayoutResult {
        val layouts = mutableListOf<TextLayoutResult>()
        fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!.invoke(layouts)
        return layouts.first()
    }
}
