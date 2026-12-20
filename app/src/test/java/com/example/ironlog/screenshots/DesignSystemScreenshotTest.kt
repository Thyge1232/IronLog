package com.example.ironlog.screenshots

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import com.example.ironlog.ui.components.CompactIndustrialTopBar
import com.example.ironlog.ui.components.CustomNumpad
import com.example.ironlog.ui.components.IndustrialStepperCard
import com.example.ironlog.ui.components.IronLogFilterChip
import com.example.ironlog.ui.components.IronLogPrimaryButton
import com.example.ironlog.ui.components.IronLogRootHeader
import com.example.ironlog.ui.components.IronLogRow
import com.example.ironlog.ui.components.IronLogSecondaryButton
import com.example.ironlog.ui.components.IronLogSettingRow
import com.example.ironlog.ui.components.IronLogTertiaryButton
import com.example.ironlog.ui.components.NumpadConfig
import com.example.ironlog.ui.components.PeriodChips
import com.example.ironlog.ui.components.RowTitle
import com.example.ironlog.ui.screens.training.log.WEIGHT_ECHO_WARNING
import com.example.ironlog.ui.theme.CardHairline
import com.example.ironlog.ui.theme.ControlBorder
import com.example.ironlog.ui.theme.IronLogCellValue
import com.example.ironlog.ui.theme.IronLogTheme
import com.example.ironlog.ui.theme.InputShape
import com.example.ironlog.ui.theme.SignalRole
import com.example.ironlog.ui.theme.TextBlue
import com.example.ironlog.ui.theme.signalPalette
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// Goldens for Theme.kt in both schemes, diffed as PNG; only a Roborazzi task enforces them.

private val SwatchShape = InputShape

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(Modifier.padding(bottom = 16.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.labelSmall,
            color = TextBlue,
            fontWeight = FontWeight(650),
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

// The whole type scale at once: a missing step is invisible in a diff but visible in an image of the ladder.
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
            // Digits on purpose: most of this scale exists to render numbers under fatigue, and tnum only shows itself on digits.
            Text(
                "$name  120.5 x 8 @ 7.5",
                style = style,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

// The four semantic roles, in all three forms `SignalPalette` exposes.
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

// The surface ramp and the hand-named boundary tokens.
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
            Swatch("CardHairline", CardHairline)
            Swatch("ControlBorder", ControlBorder)
            Swatch("outline", s.outline)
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
            Section("SURFACES & LINES") { SurfacesAndLines() }
        }
    }
}

// Shared components on one board: header, chips, buttons, rows and stepper.
@Composable
private fun ComponentBoard() {
    val longLabel = "Bench press med meget langt øvelsesnavn der ombrydes"
    Surface(color = MaterialTheme.colorScheme.background) {
        Column {
            IronLogRootHeader(title = "Program", onOpenSettings = {})
            CompactIndustrialTopBar(
                title = "Backup",
                subtitle = "Upper Lower · Block 2",
                onBack = {}
            )
            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Section("CHIPS") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IronLogFilterChip(
                                selected = true,
                                onClick = {},
                                label = { Text("Chest") }
                            )
                            IronLogFilterChip(
                                selected = false,
                                onClick = {},
                                label = { Text("Back") }
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IronLogFilterChip(
                                selected = true,
                                onClick = {},
                                multiSelect = true,
                                label = { Text("Chest") }
                            )
                            IronLogFilterChip(
                                selected = false,
                                onClick = {},
                                multiSelect = true,
                                label = { Text("Back") }
                            )
                        }
                        PeriodChips(
                            items = listOf("1M", "3M", "1Y"),
                            selected = "3M",
                            onSelect = {},
                            label = { it }
                        )
                    }
                }
                Section("BUTTONS") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IronLogPrimaryButton(text = "Start", onClick = {})
                        IronLogSecondaryButton(text = "Edit", onClick = {})
                        IronLogTertiaryButton(text = "Cancel", onClick = {})
                    }
                }
                Section("ROWS") {
                    Column(Modifier.width(220.dp)) {
                        IronLogRow { RowTitle(text = longLabel, maxLines = 2) }
                        IronLogSettingRow(
                            label = longLabel,
                            subtitle = "3 sets · last 2026-10-30",
                            trailing = {}
                        )
                    }
                }
                Section("STEPPER") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IndustrialStepperCard(
                            label = "REPS",
                            value = "8",
                            onDecrease = {},
                            onIncrease = {},
                            modifier = Modifier.width(160.dp)
                        )
                        IndustrialStepperCard(
                            label = "BACKOFFS",
                            value = "2",
                            onDecrease = {},
                            onIncrease = {},
                            modifier = Modifier.width(160.dp)
                        )
                    }
                }
            }
        }
    }
}

// The numpad: the one real screen surface here rather than a swatch board.
@Composable
private fun NumpadSample() = CustomNumpad(
    config = NumpadConfig(
        echoLabel = "KG",
        echoValue = "102.5",
        echoContext = "Bench Press (Speed) · Set 2",
        contextStepAdd = "+2.5",
        contextStepSub = "-2.5",
        decimalSeparatorEnabled = true,
        onKeyPress = {},
        onBackspace = {},
        onContextAdd = {},
        onContextSub = {},
        showNextButton = true,
        showDoneButton = true,
        onNext = {},
        onDone = {},
        onCancel = {}
    )
)

// The numpad with the 2x echo warning: same pad, one extra line.
@Composable
private fun NumpadWarningSample() = CustomNumpad(
    config = NumpadConfig(
        echoLabel = "KG",
        echoValue = "250",
        echoContext = "Bench Press · Set 2",
        echoWarning = WEIGHT_ECHO_WARNING,
        contextStepAdd = "+2.5",
        contextStepSub = "-2.5",
        decimalSeparatorEnabled = true,
        onKeyPress = {},
        onBackspace = {},
        onContextAdd = {},
        onContextSub = {},
        showNextButton = true,
        showDoneButton = true,
        onNext = {},
        onDone = {},
        onCancel = {}
    )
)

@RunWith(AndroidJUnit4::class)
// NATIVE is required, not optional: Robolectric's default LEGACY graphics mode draws nothing, so every golden would be a blank rectangle agreeing with itself.
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// 393x873dp at 440dpi matches a real phone; a shorter board silently clips the token sheet.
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

    // Taller than any phone so every token fits in one image; width stays at the device's.
    @Test
    @Config(qualifiers = "w393dp-h1400dp-440dpi")
    fun tokenSheet_light() = capture("tokens-light", dark = false) { TokenSheet() }

    @Test
    @Config(qualifiers = "w393dp-h1400dp-440dpi")
    fun tokenSheet_dark() = capture("tokens-dark", dark = true) { TokenSheet() }

    @Test
    @Config(qualifiers = "w393dp-h1400dp-440dpi")
    fun componentBoard_light() = capture("components-light", dark = false) { ComponentBoard() }

    @Test
    @Config(qualifiers = "w393dp-h1400dp-440dpi")
    fun componentBoard_dark() = capture("components-dark", dark = true) { ComponentBoard() }

    @Test
    fun numpad_light() = capture("numpad-light", dark = false) { NumpadSample() }

    @Test
    fun numpad_dark() = capture("numpad-dark", dark = true) { NumpadSample() }

    @Test
    fun numpad_warning_light() = capture("numpad-warning-light", dark = false) { NumpadWarningSample() }

    @Test
    fun numpad_warning_dark() = capture("numpad-warning-dark", dark = true) { NumpadWarningSample() }

    // Resting and held per theme prove the press draws; callbacks are no-ops so a hold cannot change the value.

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

    // The clock auto-advances so down() reaches awaitFirstDown; the repeat loop only writes pressed/repeated, so Compose reaches idle.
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
