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
import com.example.mymenuapp.ui.theme.IronLogAxisLabel
import com.example.mymenuapp.ui.theme.IronLogCellValue
import com.example.mymenuapp.ui.theme.IronLogLabelMicro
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

// ═════════════════════════════════════════════════════════════════
// GOLDEN IMAGES FOR THE DESIGN SYSTEM
// ═════════════════════════════════════════════════════════════════
//
// Theme.kt is 800 lines of argued, MEASURED decisions — DividerHairline at 2.53:1, the volume
// ramp's worst point at 4.47:1, RestDayMarkerAlpha needing two values because one alpha cannot
// clear the bar in both schemes. Every one of those numbers was found by someone pulling a
// screenshot off the phone and probing pixels, and several were found only after an earlier
// audit had measured the wrong thing and passed it.
//
// Nothing re-checks them. A token edit that quietly undoes one stays invisible until the next
// person happens to audit that screen — which is how `outlineVariant` reached ~1.2:1 three
// separate times under three different names (the row divider, the badge outline, the grid's
// column rules), each found and fixed on its own.
//
// These are the standing check. They render against the real Theme.kt in BOTH schemes and diff
// against a checked-in PNG. They do not know what 2.53:1 means; they know this pixel was
// #9FA3AC yesterday. That is a weaker claim than ui-measure makes and a far broader one — every
// token at once, for no human attention.
//
// USAGE
//   ./gradlew recordRoborazziDebug    write/refresh the goldens in src/test/screenshots/
//   ./gradlew verifyRoborazziDebug    fail on any pixel diff
//   ./gradlew compareRoborazziDebug   write side-by-side diffs to build/outputs/roborazzi/
//   ./gradlew verifyDesign            these goldens + the K13/colour/TouchRole rules
//
// **`testDebugUnitTest` ALONE DOES NOT ENFORCE THESE.** Without a Roborazzi task in the graph,
// `captureRoboImage` is a no-op: the tests run, pass, and compare nothing. Verified rather than
// assumed — DividerHairline was pushed from 0.65 to 0.40 and a plain `testDebugUnitTest` came
// back BUILD SUCCESSFUL, while `verifyRoborazziDebug` failed both token sheets on the same tree.
//
// That matters because CLAUDE.md's required loop is `testDebugUnitTest` + `assembleDebug`, and
// neither of them is this. Until `verifyDesign` joins that loop, these goldens guard a command
// nobody has been told to run — see the note on the task in app/build.gradle.kts.
//
// Accepting a change means running `record` and then LOOKING at the diff before committing the
// new PNG. A golden updated without being looked at is worse than no golden at all — it converts
// a regression into a commit that claims the regression was intended.

private val SwatchShape = RoundedCornerShape(6.dp)

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(Modifier.padding(bottom = 14.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.labelSmall,
            color = TextBlue,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 6.dp)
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
            modifier = Modifier.padding(start = 10.dp)
        )
    }
}

/**
 * The type scale, every named tier at once.
 *
 * Catches the failure `bodySmall` actually had: nine call sites asked for it, nothing defined it,
 * and they silently rendered in M3's default family — neither Inter nor JetBrains Mono. A missing
 * rung is invisible in a diff and obvious in a picture of the whole ladder.
 */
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
        "IronLogCellValue" to IronLogCellValue,
        "IronLogAxisLabel" to IronLogAxisLabel,
        "IronLogLabelMicro" to IronLogLabelMicro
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
                horizontalArrangement = Arrangement.spacedBy(6.dp),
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

/**
 * Both continuous ramps, sampled ACROSS their range rather than at their stops.
 *
 * Theme.kt says why in as many words — "a lerp's worst point is usually between them" — and both
 * ramps have already failed contrast at a midpoint that no stop-level check would have looked at.
 */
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
            Row(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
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
        Column(Modifier.padding(top = 6.dp)) {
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

/**
 * The numpad — the one real screen surface here rather than a swatch board.
 *
 * Its colours have been re-measured more than anything else in the app. LX18 found nine of
 * sixteen keys existing only as their label (1.05:1 key against container, in BOTH themes), and
 * LX9 had to fix the STEP/NEXT weighting twice because the first fix swapped two tokens that
 * trade places between the schemes. Both are failures of RANKING between adjacent fills, which
 * is exactly what a picture shows and what a contrast number for a single pair does not.
 */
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
// 393x873dp at 440dpi is the owner's actual phone, the one every handoff in docs/ was measured
// on ("1080x2400 px, density 440 -> 2,75 px/dp"). Matching it means a golden and a device capture
// describe the same layout, so ui-measure's numbers stay comparable to what these images show.
//
// The default is 320x480dp, and it silently CLIPPED the token sheet on the first run — the ramps
// and surface sections were simply not in the PNG. A golden that ends halfway down still passes
// forever; it just stops covering anything below the fold.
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

    // ── The press highlight ──────────────────────────────────────
    //
    // The stepper is the reason this whole change exists: it is built on a raw `pointerInput`,
    // which brings no `indication`, so a press drew nothing and vibrated nothing. Two goldens
    // per theme — resting and held — because the ONLY thing worth proving is that they differ.
    //
    // Captured here rather than on the phone on purpose, and not merely for convenience.
    // RepeatablePressBox steps on DOWN, not on UP: `pressed = true` fires the LaunchedEffect
    // immediately. So the run-ironlog skill's DOWN/CANCEL recipe for photographing a pressed
    // state — which is safe precisely because CANCEL fires no click — would still have
    // incremented a real weekly target in the owner's Configure Volume sheet. A component that
    // acts on touch-down cannot be photographed under press on live data.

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

    // The clock is deliberately left auto-advancing, which looks wrong for a component holding a
    // `while (pressed)` loop on a 90ms delay and is not. Two attempts with `autoAdvance = false`
    // produced goldens byte-identical to the resting ones, and a probe proved why: with the clock
    // stopped, `down()` never reaches `awaitFirstDown` at all — `onIncrease` did not fire once.
    // The pointer event needs the clock to move to be dispatched.
    //
    // The loop is harmless to `waitForIdle` because it recomposes nothing: it calls `onStep` and
    // fires a haptic, neither of which writes a snapshot state, so Compose reaches idle while the
    // loop spins in virtual time. Only `pressed` itself recomposes, once, on the way in.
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
