package com.example.mymenuapp.nav

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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

    private var fontScaleInComposition = 0f

    private fun showAtFontScale(fontScale: Float, onQuickAdjust: ((Int) -> Unit)? = null) {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = density.density, fontScale = fontScale)
            ) {
                IronLogTheme {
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
                                onSkip = {},
                                onQuickAdjust = onQuickAdjust
                            )
                        }
                    }
                }
            }
        }
    }

    @Test
    fun `timeren viser kun tiden uden Rest-label`() {
        showAtFontScale(1f)
        compose.onNodeWithText("1:42", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("Rest", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `efter nul viser baren optaelling og Done`() {
        var doneClicks = 0
        compose.setContent {
            IronLogTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Spacer(Modifier.weight(1f))
                        RestTimerBar(
                            secondsRemaining = 0,
                            selectedDuration = 180,
                            onPresetSelected = {},
                            onAdd30 = {},
                            onSkip = { doneClicks++ },
                            doneSecondsAgo = 23
                        )
                    }
                }
            }
        }
        compose.onNodeWithText("+0:23").assertIsDisplayed()
        compose.onNodeWithContentDescription("Rest finished 23 seconds ago").assertExists()
        compose.onNodeWithText("Skip").assertDoesNotExist()
        compose.onNodeWithText("+30").assertDoesNotExist()
        compose.onNodeWithText("Done").performClick()
        assertEquals(1, doneClicks)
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

    @Test
    fun `preset menuen viser hurtigjustering naar timer koerer`() {
        val deltas = mutableListOf<Int>()
        showAtFontScale(2f, onQuickAdjust = { deltas += it })
        compose.onAllNodesWithText("2:30 ▾").assertCountEquals(1).onFirst().performClick()
        compose.onAllNodesWithText("-15s").assertCountEquals(1).onFirst().performClick()
        compose.onAllNodesWithText("+15s").assertCountEquals(1).onFirst().performClick()
        assertEquals(listOf(-15, 15), deltas)
    }

    @Test
    fun `topBarTimerPill har mindst 48dp target, Role_Button og beskrivende label`() {
        var clicked = 0
        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    TimerPillBadge(secondsRemaining = 102, onClick = { clicked++ })
                }
            }
        }
        val expectedDesc = "Rest timer, 1 minute 42 seconds remaining. Tap to show timer controls"
        val pill = compose.onAllNodesWithContentDescription(expectedDesc)
            .assertCountEquals(1)
            .onFirst()
        val bounds = pill.getUnclippedBoundsInRoot()
        assertTrue("TopBarTimerPill bredde ${bounds.width} < 48dp", bounds.width >= 48.dp)
        assertTrue("TopBarTimerPill hoejde ${bounds.height} < 48dp", bounds.height >= 48.dp)
        assertEquals(
            Role.Button,
            pill.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role)
        )
        pill.performClick()
        assertEquals(1, clicked)
    }

    private fun assertSkipNotClipped() {
        assertEquals("fontScale skal vaere 2,0 i denne test", 2f, fontScaleInComposition)
        compose.onNodeWithText("1:42").assertIsDisplayed()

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
