package com.example.mymenuapp.screenshots

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.ui.components.CustomNumpad
import com.example.mymenuapp.ui.components.IndustrialStepperCard
import com.example.mymenuapp.ui.components.NumpadConfig
import com.example.mymenuapp.ui.theme.CardHairline
import com.example.mymenuapp.ui.theme.ControlBorder
import com.example.mymenuapp.ui.theme.DividerHairline
import com.example.mymenuapp.ui.theme.IronLogCellValue
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.example.mymenuapp.ui.theme.LogoTile
import com.example.mymenuapp.ui.theme.NeutralActionContainer
import com.example.mymenuapp.ui.theme.SignalRole
import com.example.mymenuapp.ui.theme.TextBlue
import com.example.mymenuapp.ui.theme.heatRampColor
import com.example.mymenuapp.ui.theme.signalPalette
import com.example.mymenuapp.ui.theme.volumeRampColor
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// Goldens for Theme.kt's measured tokens in both schemes: a token edit that undoes a ratio
// shows up as pixels here. Only a Roborazzi task enforces them — `testDebugUnitTest` alone
// records nothing, so run `verifyDesign` (see app/build.gradle.kts and DESIGN.md).

private val SwatchShape = RoundedCornerShape(6.dp)

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(Modifier.padding(bottom = 16.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.labelSmall,
            color = TextBlue,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        content()
    }
}

@Composable
private fun Swatch(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 2.dp)
    ) {
        Box(Modifier.size(28.dp).background(color, SwatchShape))
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(start = 8.dp)
        )
    }
}

/** Hele typeskalaen på én gang: en manglende trin ses ikke i en diff, men i et billede af stigen. */
@Composable
private fun TypeScale() {
    val s = MaterialTheme.typography
    val rows: List<Pair<String, TextStyle>> = listOf(
        "displayMedium" to s.displayMedium,
        "headlineLarge" to s.headlineLarge,
        "titleLarge" to s.titleLarge,
        "titleMedium" to s.titleMedium,
        "bodyLarge" to s.bodyLarge,
        "bodyMedium" to s.bodyMedium,
        "bodySmall" to s.bodySmall,
        "labelLarge" to s.labelLarge,
        "labelMedium" to s.labelMedium,
        "labelSmall" to s.labelSmall,
        "IronLogCellValue" to IronLogCellValue
    )
    Column {
        rows.forEach { (name, style) ->
            // Digits on purpose: most of this scale exists to render numbers under fatigue, and
            // `tnum` only shows itself on digits.
            Text(
                "$name  120.5 x 8 @ 7.5",
                style = style,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

/** The four semantic roles, in all three forms `SignalPalette` exposes. */
@Composable
private fun SignalRoles() {
    Column {
        SignalRole.entries.forEach { role ->
            val p = signalPalette(role)
            val border = p.border
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(vertical = 3.dp)
            ) {
                Box(Modifier.size(24.dp).background(p.base, SwatchShape))
                Box(
                    Modifier
                        .height(24.dp)
                        .width(120.dp)
                        .background(p.tint, SwatchShape)
                        .then(
                            if (border != null) Modifier.border(1.dp, border, SwatchShape)
                            else Modifier
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(role.name, style = MaterialTheme.typography.labelMedium, color = p.onTint)
                }
            }
        }
    }
}

/** Begge ramps samplet hen over intervallet: et lerp's værst punkt ligger mellem stoppene. */
@Composable
private fun Ramps() {
    val track = MaterialTheme.colorScheme.surfaceVariant
    Column {
        listOf("volume" to true, "heat" to false).forEach { (name, isVolume) ->
            Text(
                name,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                (0..13).forEach { i ->
                    val t = i / 10f
                    val c = if (isVolume) volumeRampColor(t) else heatRampColor(t, track)
                    Box(Modifier.weight(1f).height(20.dp).background(c))
                }
            }
        }
    }
}

/** The surface ramp, plus the hand-named boundary tokens that keep failing against it. */
@Composable
private fun SurfacesAndLines() {
    val s = MaterialTheme.colorScheme
    Column {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf(
                s.surfaceContainerLowest, s.surfaceContainerLow, s.surfaceContainer,
                s.surfaceContainerHigh, s.surfaceContainerHighest, s.surfaceVariant, s.background
            ).forEach {
                Box(
                    Modifier.weight(1f).height(30.dp).background(it)
                        .border(1.dp, s.outlineVariant)
                )
            }
        }
        Column(Modifier.padding(top = 8.dp)) {
            Swatch("DividerHairline", DividerHairline)
            Swatch("CardHairline", CardHairline)
            Swatch("ControlBorder", ControlBorder)
            Swatch("outline", s.outline)
            Swatch("NeutralActionContainer", NeutralActionContainer)
            Swatch("LogoTile", LogoTile)
            Swatch("TextBlue", TextBlue)
        }
    }
}

@Composable
private fun TokenSheet() {
    Surface(color = MaterialTheme.colorScheme.background) {
        Column(Modifier.padding(12.dp)) {
            Section("TYPE SCALE") { TypeScale() }
            Section("SIGNAL ROLES") { SignalRoles() }
            Section("RAMPS (0.0 -> 1.3)") { Ramps() }
            Section("SURFACES & LINES") { SurfacesAndLines() }
        }
    }
}

/** Numpad — eneste rigtige skærmflade her; rangordenen mellem naboflader er det, et billede viser. */
@Composable
private fun NumpadSample() = CustomNumpad(
    config = NumpadConfig(
        echoLabel = "WEIGHT",
        echoValue = "102.5",
        echoContext = "Bench Press (Speed) - Set 2",
        contextStepAdd = "+2.5",
        contextStepSub = "-2.5",
        decimalSeparatorEnabled = true,
        onKeyPress = {},
        onBackspace = {},
        onContextAdd = {},
        onContextSub = {},
        onNext = {},
        onDone = {}
    )
)

@RunWith(AndroidJUnit4::class)
// NATIVE is required, not optional: Robolectric's default LEGACY graphics mode draws nothing at
// all, so every golden would be a blank rectangle that agrees with itself forever.
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// 393x873dp @ 440dpi er ejerens telefon, så ui-measure-tal og tavle beskriver samme layout;
// Robolectrics standard 320x480dp klippede arket uden at fejle.
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class DesignSystemScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun capture(name: String, dark: Boolean, content: @Composable () -> Unit) {
        compose.setContent {
            IronLogTheme(darkTheme = dark) { content() }
        }
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    // The token sheet is a board, not a screen — it is allowed to be taller than any phone,
    // because its job is to get every token into ONE image. Height only; the width stays the
    // device's so type wrapping matches reality.
    @Test
    @Config(qualifiers = "w393dp-h1400dp-440dpi")
    fun tokenSheet_light() = capture("tokens-light", dark = false) { TokenSheet() }

    @Test
    @Config(qualifiers = "w393dp-h1400dp-440dpi")
    fun tokenSheet_dark() = capture("tokens-dark", dark = true) { TokenSheet() }

    @Test
    fun numpad_light() = capture("numpad-light", dark = false) { NumpadSample() }

    @Test
    fun numpad_dark() = capture("numpad-dark", dark = true) { NumpadSample() }

    // Presse-highlight: stepperen har rå `pointerInput` uden indication, så to tavler pr. tema
    // (hvilende/holdt) beviser at de er forskellige. Den stepper ved DOWN, så et telefonfoto ville
    // have incrementeret et rigtigt muskelmål.

    @Composable
    private fun StepperSample() {
        Surface(color = MaterialTheme.colorScheme.background) {
            Box(Modifier.padding(16.dp)) {
                IndustrialStepperCard(
                    label = "CHEST",
                    value = "8",
                    onDecrease = {},
                    onIncrease = {}
                )
            }
        }
    }

    // Uret løber med vilje: med `autoAdvance = false` blev tavlerne identiske med de hvilende,
    // fordi `down()` aldrig nåede `awaitFirstDown`. Løkken recomposer intet, så `waitForIdle` er upåvirket.
    private fun captureStepper(name: String, dark: Boolean, pressed: Boolean) {
        compose.setContent { IronLogTheme(darkTheme = dark) { StepperSample() } }
        if (pressed) {
            compose.onNodeWithContentDescription("Increase CHEST")
                .performTouchInput { down(center) }
            compose.waitForIdle()
        }
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun stepper_resting_light() = captureStepper("stepper-rest-light", dark = false, pressed = false)

    @Test
    fun stepper_pressed_light() = captureStepper("stepper-press-light", dark = false, pressed = true)

    @Test
    fun stepper_resting_dark() = captureStepper("stepper-rest-dark", dark = true, pressed = false)

    @Test
    fun stepper_pressed_dark() = captureStepper("stepper-press-dark", dark = true, pressed = true)
}
