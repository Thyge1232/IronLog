package com.example.mymenuapp.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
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

    private fun show() {
        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    CustomNumpad(
                        config = NumpadConfig(
                            echoLabel = "KG",
                            echoValue = "102.5",
                            echoContext = "Bench Press · Set 2",
                            onKeyPress = {},
                            onBackspace = {},
                            onNext = {},
                            onDone = {}
                        )
                    )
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
    fun `handlingerne er entydige`() {
        show()

        compose.onNodeWithText("Next set").assertIsDisplayed()
        compose.onNodeWithText("Done").assertIsDisplayed()
        compose.onAllNodesWithText("NEXT").assertCountEquals(0)
        compose.onAllNodesWithText("DONE").assertCountEquals(0)
    }
}
