package com.example.mymenuapp.ui.components

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Plus
import com.example.mymenuapp.ui.theme.CardContainer
import com.example.mymenuapp.ui.theme.ControlOutline
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.example.mymenuapp.ui.theme.PressedStateAlpha
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class IndustrialStepperTest {

    @get:Rule
    val compose = createComposeRule()

    private data class RestProbe(val scheme: ColorScheme, val rest: Color, val pressed: Color)

    private fun probeRest(dark: Boolean): RestProbe {
        var result: RestProbe? = null
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                result = RestProbe(
                    MaterialTheme.colorScheme,
                    industrialStepperContainerColor(),
                    pressedStateTone()
                )
            }
        }
        compose.waitForIdle()
        return requireNotNull(result)
    }

    private data class ValueProbe(
        val onSurface: Color,
        val onSurfaceVariant: Color,
        val card: Color
    )

    private fun showCard(dark: Boolean): ValueProbe {
        var probe: ValueProbe? = null
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                probe = ValueProbe(
                    onSurface = MaterialTheme.colorScheme.onSurface,
                    onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant,
                    card = MaterialTheme.colorScheme.surfaceVariant
                )
                Surface(color = MaterialTheme.colorScheme.background) {
                    IndustrialStepperCard(
                        label = "Rest",
                        value = "90",
                        onDecrease = {},
                        onIncrease = {}
                    )
                }
            }
        }
        compose.waitForIdle()
        return requireNotNull(probe)
    }

    private fun layoutOf(text: String): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText(text)
            .fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult]
            .action!!
            .invoke(results)
        return results.first()
    }

    private fun assertRestIsBrightTonal(dark: Boolean) {
        val probe = probeRest(dark)
        assertEquals(probe.scheme.surfaceBright, probe.rest)
        assertNotEquals(probe.scheme.primary.copy(alpha = PressedStateAlpha), probe.rest)
        assertTrue(
            "minus/plus paa hvilefladen skal maale mindst 4,5:1, var ${contrast(probe.scheme.onSurface, probe.rest)}",
            contrast(probe.scheme.onSurface, probe.rest) >= 4.5
        )
    }

    private fun assertValueIsOnSurface(dark: Boolean) {
        val probe = showCard(dark)
        val color = layoutOf("90").layoutInput.style.color
        assertEquals(probe.onSurface, color)
        assertNotEquals(probe.onSurfaceVariant, color)
    }

    /** DS-007: labelen er neutral; blå ville gøre et ikon eller en label til en handling. */
    private fun assertLabelIsOnSurfaceVariant(dark: Boolean) {
        val probe = showCard(dark)
        val color = layoutOf("Rest").layoutInput.style.color
        assertEquals(probe.onSurfaceVariant, color)
        assertTrue(
            "labelen skal maale mindst 4,5:1 mod kortet, var ${contrast(color, probe.card)}",
            contrast(color, probe.card) >= 4.5
        )
    }

    @Test
    fun `hvilefladen er tonal surfaceBright i lyst tema`() = assertRestIsBrightTonal(dark = false)

    @Test
    fun `hvilefladen er tonal surfaceBright i moerkt tema`() = assertRestIsBrightTonal(dark = true)

    @Test
    fun `vaerdien staar i onSurface i lyst tema`() = assertValueIsOnSurface(dark = false)

    @Test
    fun `vaerdien staar i onSurface i moerkt tema`() = assertValueIsOnSurface(dark = true)

    @Test
    fun `labelen staar i onSurfaceVariant i lyst tema`() = assertLabelIsOnSurfaceVariant(dark = false)

    @Test
    fun `labelen staar i onSurfaceVariant i moerkt tema`() = assertLabelIsOnSurfaceVariant(dark = true)

    @Test
    fun `pressed-tilstand bruger primaer tint og beholder mindst 4,5 til 1 ikonkontrast i moerkt tema`() {
        val probe = probeRest(dark = true)
        assertEquals(probe.scheme.primary.copy(alpha = PressedStateAlpha), probe.pressed)
        val pressedSurface = composite(probe.pressed, probe.rest)
        val ratio = contrast(probe.scheme.onSurface, pressedSurface)
        assertTrue("ikon paa pressed flade skal maale mindst 4,5:1, var $ratio", ratio >= 4.5)
    }

    @Test
    fun `pressed-tilstand bruger primaer tint og beholder mindst 4,5 til 1 ikonkontrast i lyst tema`() {
        val probe = probeRest(dark = false)
        assertEquals(probe.scheme.primary.copy(alpha = PressedStateAlpha), probe.pressed)
        val pressedSurface = composite(probe.pressed, probe.rest)
        val ratio = contrast(probe.scheme.onSurface, pressedSurface)
        assertTrue("ikon paa pressed flade skal maale mindst 4,5:1, var $ratio", ratio >= 4.5)
    }

    private data class DisabledProbe(val backdrop: Color, val tint: Color)

    private fun probeDisabled(dark: Boolean): DisabledProbe {
        var result: DisabledProbe? = null
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                val scheme = MaterialTheme.colorScheme
                result = DisabledProbe(
                    backdrop = composite(
                        industrialStepperButtonContainer(enabled = false),
                        scheme.surfaceVariant
                    ),
                    tint = industrialStepperIconTint(enabled = false)
                )
            }
        }
        compose.waitForIdle()
        return requireNotNull(result)
    }

    private fun assertDisabledIconContrast(dark: Boolean) {
        val probe = probeDisabled(dark)
        val icon = composite(probe.tint, probe.backdrop)
        val ratio = contrast(icon, probe.backdrop)
        val theme = if (dark) "moerkt tema" else "lyst tema"
        val measured = String.format(java.util.Locale.US, "%.2f", ratio)
        assertTrue(
            "deaktiveret stepper-ikon maalte $measured:1 i $theme",
            ratio >= 3.0
        )
    }

    @Test
    fun `deaktiveret ikon maaler mindst 3 til 1 i lyst tema`() =
        assertDisabledIconContrast(dark = false)

    @Test
    fun `deaktiveret ikon maaler mindst 3 til 1 i moerkt tema`() =
        assertDisabledIconContrast(dark = true)

    private fun showPressableCard(): androidx.compose.runtime.MutableIntState {
        val value = mutableIntStateOf(0)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    IndustrialStepperCard(
                        label = "Step",
                        value = value.intValue.toString(),
                        onDecrease = { value.intValue-- },
                        onIncrease = { value.intValue++ }
                    )
                }
            }
        }
        compose.mainClock.advanceTimeByFrame()
        return value
    }

    @Test
    fun `tryk uden slip aendrer ikke vaerdien`() {
        val value = showPressableCard()
        val increase = compose.onNodeWithContentDescription("Increase Step")
        increase.performTouchInput { down(center) }
        compose.mainClock.advanceTimeBy(200)

        assertEquals("et tryk uden slip maa ikke aendre vaerdien", 0, value.intValue)

        increase.performTouchInput { up() }
        compose.mainClock.advanceTimeByFrame()
        assertEquals("slip skal give praecis et trin", 1, value.intValue)
    }

    @Test
    fun `afbrudt tryk aendrer ikke vaerdien`() {
        val value = showPressableCard()
        val increase = compose.onNodeWithContentDescription("Increase Step")
        increase.performTouchInput { down(center) }
        compose.mainClock.advanceTimeByFrame()
        increase.performTouchInput { cancel() }
        compose.mainClock.advanceTimeByFrame()

        assertEquals("et afbrudt tryk maa ikke aendre vaerdien", 0, value.intValue)
    }

    @Test
    fun `langt tryk gentager og slip giver ikke et ekstra trin`() {
        val value = showPressableCard()
        val increase = compose.onNodeWithContentDescription("Increase Step")
        increase.performTouchInput { down(center) }
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeBy(1_000)

        val held = value.intValue
        assertTrue("langt tryk skal gentage, var $held trin", held >= 2)

        increase.performTouchInput { up() }
        compose.mainClock.advanceTimeByFrame()
        assertEquals("slip efter gentagelse maa ikke give et ekstra trin", held, value.intValue)
    }

    private fun showStepperCard(increaseEnabled: Boolean = true): androidx.compose.runtime.MutableIntState {
        val value = mutableIntStateOf(0)
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    IndustrialStepperCard(
                        label = "Step",
                        value = value.intValue.toString(),
                        onDecrease = { value.intValue-- },
                        onIncrease = { value.intValue++ },
                        increaseEnabled = increaseEnabled
                    )
                }
            }
        }
        compose.waitForIdle()
        return value
    }

    @Test
    fun `semantisk klik paa plus og minus aendrer vaerdien`() {
        val value = showStepperCard()
        val increase = compose.onNodeWithContentDescription("Increase Step")
        val decrease = compose.onNodeWithContentDescription("Decrease Step")
        increase.assertHasClickAction()
        decrease.assertHasClickAction()

        increase.performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        assertEquals("TalkBack-tryk paa plus skal give praecis et trin", 1, value.intValue)

        decrease.performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        assertEquals("TalkBack-tryk paa minus skal give praecis et trin tilbage", 0, value.intValue)
    }

    @Test
    fun `deaktiveret knap har ingen klik-handling og melder deaktiveret`() {
        showStepperCard(increaseEnabled = false)
        compose.onNodeWithContentDescription("Increase Step")
            .assertHasNoClickAction()
            .assertIsNotEnabled()
    }

    @Test
    fun `stepperknappen beholder sit 48dp-trykareal`() {
        showStepperCard()
        compose.onNodeWithContentDescription("Increase Step")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun `label har mindst 8dp luft ned til stepper-cirklerne`() {
        showStepperCard()
        val labelBounds = compose.onNodeWithText("Step").getUnclippedBoundsInRoot()
        val buttonBounds = compose.onNodeWithContentDescription("Increase Step").getUnclippedBoundsInRoot()
        val gap = buttonBounds.top - labelBounds.bottom
        assertTrue("afstand mellem label og cirkel skal vaere mindst 8dp, var $gap", gap >= 8.dp)
    }

    @Test
    fun `standalone stepper i lyst tema bruger surfaceContainerHigh og ControlOutline med mindst 3 til 1 kontrast`() {
        var container = Color.Unspecified
        var borderColor: Color? = null
        var lightScheme: ColorScheme? = null
        var cardSurface = Color.Unspecified
        var clicked = 0
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                lightScheme = MaterialTheme.colorScheme
                cardSurface = CardContainer
                container = industrialStepperButtonContainer(enabled = true, standalone = true)
                borderColor = industrialStepperButtonBorder(enabled = true, standalone = true)
                    ?.brush?.let { ControlOutline }
                IndustrialStepperButton(
                    icon = Lucide.Plus,
                    onClick = { clicked++ },
                    label = "Standalone increase",
                    standalone = true
                )
            }
        }
        compose.waitForIdle()

        val scheme = requireNotNull(lightScheme)
        assertEquals(scheme.surfaceContainerHigh, container)
        assertNotEquals(scheme.surfaceBright, container)
        val outline = requireNotNull(borderColor)
        assertTrue(contrast(outline, cardSurface) >= 3.0)
        assertTrue(contrast(outline, scheme.surfaceContainerHighest) >= 3.0)

        compose.onNodeWithContentDescription("Standalone increase")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        compose.waitForIdle()
        assertEquals(1, clicked)
    }
}

private fun composite(foreground: Color, background: Color): Color {
    val alpha = foreground.alpha.toDouble()
    return Color(
        red = (alpha * foreground.red + (1 - alpha) * background.red).toFloat(),
        green = (alpha * foreground.green + (1 - alpha) * background.green).toFloat(),
        blue = (alpha * foreground.blue + (1 - alpha) * background.blue).toFloat()
    )
}

private fun luminance(color: Color): Double =
    0.2126 * linear(color.red) + 0.7152 * linear(color.green) + 0.0722 * linear(color.blue)

private fun linear(channel: Float): Double {
    val c = channel.toDouble()
    return if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
}

private fun contrast(a: Color, b: Color): Double {
    val la = luminance(a)
    val lb = luminance(b)
    return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)
}
