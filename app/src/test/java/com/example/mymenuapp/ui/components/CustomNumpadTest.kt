package com.example.mymenuapp.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.ui.theme.IronLogTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class CustomNumpadTest {

    @get:Rule
    val compose = createComposeRule()

    private fun defaultConfig() = NumpadConfig(
        echoLabel = "KG",
        echoValue = "102.5",
        echoContext = "Bench Press · Set 2",
        onKeyPress = {},
        onBackspace = {},
        onNext = {},
        onDone = {}
    )

    private fun show(config: NumpadConfig = defaultConfig()) {
        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    CustomNumpad(config = config)
                }
            }
        }
    }

    private fun layoutOf(node: SemanticsNodeInteraction): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        node.fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!.invoke(results)
        return results.first()
    }

    @Test
    fun `den indtastede vaerdi er stoerre end tasterne`() {
        show()

        val echo = layoutOf(compose.onNodeWithText("102.5", useUnmergedTree = true))
        val key = layoutOf(compose.onNodeWithText("1", useUnmergedTree = true))

        assertTrue(
            "echo ${echo.layoutInput.style.fontSize} skal vaere stoerre end tasten ${key.layoutInput.style.fontSize}",
            echo.layoutInput.style.fontSize.value > key.layoutInput.style.fontSize.value
        )
    }

    @Test
    @Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 1.5f)
    fun `echo-striben klipper ikke ved fontScale 1_5`() {
        var lineHeight = 0.dp
        compose.setContent {
            IronLogTheme {
                lineHeight = with(LocalDensity.current) {
                    MaterialTheme.typography.displayLarge.lineHeight.toDp()
                }
                Surface(color = MaterialTheme.colorScheme.background) {
                    CustomNumpad(config = defaultConfig())
                }
            }
        }

        assertTrue(
            "fontScale 1,5 skal give hoejere lineHeight end den gamle faste 48dp-stribe, var $lineHeight",
            lineHeight > 48.dp
        )
        compose.onNodeWithText("102.5", useUnmergedTree = true)
            .assertHeightIsAtLeast(lineHeight - 0.5.dp)
    }

    @Test
    fun `standardhandlingerne er neutrale`() {
        show()

        compose.onNodeWithText("Next").assertIsDisplayed()
        compose.onNodeWithText("Done").assertIsDisplayed()
        compose.onAllNodesWithText("Next set").assertCountEquals(0)
        compose.onAllNodesWithText("NEXT").assertCountEquals(0)
        compose.onAllNodesWithText("DONE").assertCountEquals(0)
    }

    @Test
    fun `log-fladen kan kalde naeste handling naeste saet`() {
        show(defaultConfig().copy(nextLabel = "Next set"))

        compose.onNodeWithText("Next set").assertIsDisplayed()
    }
}
