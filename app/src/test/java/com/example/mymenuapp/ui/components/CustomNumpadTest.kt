package com.example.mymenuapp.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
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

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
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
        var echoHeight = 0.dp
        var fontScale = 0f
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = density.density, fontScale = 1.5f)
            ) {
                IronLogTheme {
                    echoHeight = NumpadEchoHeight
                    fontScale = LocalDensity.current.fontScale
                    Surface(color = MaterialTheme.colorScheme.background) {
                        CustomNumpad(config = defaultConfig())
                    }
                }
            }
        }

        assertEquals("fontScale skal vaere 1,5 i denne test", 1.5f, fontScale)
        assertTrue(
            "echo-striben skal vokse ud over den gamle faste 48dp-stribe, var $echoHeight",
            echoHeight > 48.dp
        )
        val valueNode = compose.onNodeWithText("102.5", useUnmergedTree = true)
        val value = layoutOf(valueNode)
        assertFalse("echo-vaerdien blev klippet horisontalt", value.isLineEllipsized(0))
        assertTrue(
            "echo-vaerdien ${valueNode.getUnclippedBoundsInRoot().height} maa ikke vaere hoejere end striben $echoHeight",
            valueNode.getUnclippedBoundsInRoot().height <= echoHeight
        )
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

    @Test
    fun `fire tasteraekker paa 288dp med alle taster synlige`() {
        show(
            defaultConfig().copy(
                contextStepAdd = "+2.5",
                contextStepSub = "-2.5"
            )
        )

        assertEquals(288.dp, NumpadHeight)
        listOf(
            "7", "8", "9", "⌫",
            "4", "5", "6", ".",
            "1", "2", "3", "-2.5",
            "Next", "0", "+2.5", "Done"
        ).forEach { compose.onNodeWithText(it).assertIsDisplayed() }
    }

    @Test
    fun `skjulte trin- og decimaltaster bevarer 56dp raekkehoejde`() {
        show(
            defaultConfig().copy(
                decimalSeparatorEnabled = false,
                contextStepAdd = null,
                contextStepSub = null
            )
        )

        val rows = listOf("7", "4", "1", "0")
            .map { compose.onNodeWithText(it).getUnclippedBoundsInRoot() }
        rows.forEach { row ->
            assertEquals("hver tast skal stadig vaere 56dp hoej", 56.dp.value, row.height.value, 0.5f)
        }
        rows.zipWithNext().forEach { (upper, lower) ->
            assertEquals(
                "en skjult tast maa ikke aendre raekkehøjden",
                64.dp.value,
                lower.top.value - upper.top.value,
                0.5f
            )
        }
    }

    @Test
    fun `cancel lukker uden at gemme og done gemmer`() {
        var cancelled = 0
        var done = 0
        show(defaultConfig().copy(onCancel = { cancelled++ }, onDone = { done++ }))

        compose.onNodeWithText("Cancel").performClick()
        assertEquals(1, cancelled)
        assertEquals(0, done)

        compose.onNodeWithText("Done").performClick()
        assertEquals(1, done)
    }
}
