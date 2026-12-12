package com.example.mymenuapp.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.nav.WorkoutBottomSlotHeight
import com.example.mymenuapp.ui.screens.training.log.ActiveInputTarget
import com.example.mymenuapp.ui.screens.training.log.AdjustType
import com.example.mymenuapp.ui.screens.training.log.SwipeAdjustCell
import com.example.mymenuapp.ui.screens.training.log.UnifiedSetRow
import com.example.mymenuapp.ui.screens.training.log.WEIGHT_ECHO_WARNING
import com.example.mymenuapp.ui.screens.training.log.setRowStatus
import com.example.mymenuapp.ui.screens.training.log.weightEchoWarning
import com.example.mymenuapp.ui.theme.IronLogActiveCellValue
import com.example.mymenuapp.ui.theme.IronLogCellValue
import com.example.mymenuapp.ui.theme.IronLogNumpadDigit
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.example.mymenuapp.ui.theme.IronLogTimerValue
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/** 3-knaps bundnavigation tager 48dp; gestenavigation 24dp. Værst tænkelige inset skal med. */
private val NavigationBarInset = 48.dp

/** Fit-modellen: det frie bånd, når bundnavigationens inset også tages fra skærmen. */
private fun setRowFreeBand(screen: Dp, topBar: Dp, finishBar: Dp, navInset: Dp, reserve: Dp): Dp =
    screen - topBar - finishBar - navInset - reserve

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

    private fun show(config: NumpadConfig = defaultConfig(), modifier: Modifier = Modifier) {
        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    CustomNumpad(config = config, modifier = modifier)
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

        assertEquals("fontScale skal vaere 1,5 i denne test", 1.5f, fontScale)
        assertTrue(
            "echo-striben skal bevare kompakt slank højde (>= 44dp), var $echoHeight",
            echoHeight >= 44.dp
        )
        val valueNode = compose.onNodeWithText("102.5", useUnmergedTree = true)
        val value = layoutOf(valueNode)
        assertFalse("echo-vaerdien blev klippet horisontalt", value.hasVisualOverflow)
        assertFalse("echo-vaerdien blev klippet horisontalt", value.isLineEllipsized(0))
        assertTrue(
            "echo-vaerdien ${valueNode.getUnclippedBoundsInRoot().height} maa ikke vaere hoejere end striben $echoHeight",
            valueNode.getUnclippedBoundsInRoot().height <= echoHeight
        )
    }

    @Test
    fun `a weight over twice the last session warns without hiding the typed value`() {
        val weight = ActiveInputTarget(
            exerciseId = 1L,
            setId = 1L,
            type = AdjustType.WEIGHT,
            currentValue = "102.5",
            weightEcho = true
        )
        show(defaultConfig().copy(echoWarning = weightEchoWarning(weight)))

        compose.onNodeWithText(WEIGHT_ECHO_WARNING).assertExists()
        compose.onNodeWithText("102.5", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("1").assertIsDisplayed()
    }

    @Test
    fun `echoWarning vises ogsaa naar echoLabel og onCancel begge er null`() {
        show(
            NumpadConfig(
                echoLabel = null,
                echoValue = null,
                echoContext = null,
                echoWarning = WEIGHT_ECHO_WARNING,
                onCancel = null,
                onKeyPress = {},
                onBackspace = {}
            )
        )

        compose.onNodeWithText(WEIGHT_ECHO_WARNING).assertIsDisplayed()
        compose.onNodeWithText("1").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [34], qualifiers = "w360dp-h640dp-440dpi", fontScale = 2.0f)
    fun `echoContext mases ikke til nul bredde ved fontScale 2_0`() {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = density.density, fontScale = 2.0f)
            ) {
                IronLogTheme {
                    Surface(color = MaterialTheme.colorScheme.background) {
                        CustomNumpad(
                            config = defaultConfig().copy(
                                echoValue = "102.5",
                                echoContext = "Bench Press · Set 2",
                                onCancel = {}
                            )
                        )
                    }
                }
            }
        }

        val contextBounds = compose
            .onNodeWithText("Bench Press · Set 2", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        assertTrue(
            "echoContext maa ikke mases til 0dp ved stor skrift, maalte ${contextBounds.width}",
            contextBounds.width >= 48.dp
        )
    }

    @Test
    fun `the warning ink keeps 4_5 to 1 on the pad surface in light mode`() =
        assertWarningContrast(dark = false)

    @Test
    fun `the warning ink keeps 4_5 to 1 on the pad surface in dark mode`() =
        assertWarningContrast(dark = true)

    private fun assertWarningContrast(dark: Boolean) {
        var ink: Color? = null
        var surface: Color? = null
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                ink = numpadWarningColor()
                surface = MaterialTheme.colorScheme.surfaceContainerHigh
            }
        }
        compose.waitForIdle()

        val ratio = contrast(requireNotNull(ink), requireNotNull(surface))
        assertTrue("warning ink measured $ratio:1", ratio >= 4.5)
    }

    @Test
    fun `standardhandlingerne er neutrale`() {
        show()

        compose.onNodeWithText("Next").assertIsDisplayed()
        compose.onNodeWithText("Save").assertIsDisplayed()
        compose.onAllNodesWithText("Next set").assertCountEquals(0)
        compose.onAllNodesWithText("Done").assertCountEquals(0)
        compose.onAllNodesWithText("NEXT").assertCountEquals(0)
        compose.onAllNodesWithText("SAVE").assertCountEquals(0)
    }

    @Test
    fun `log-fladen kan kalde naeste handling naeste saet`() {
        show(defaultConfig().copy(nextLabel = "Next set"))

        compose.onNodeWithText("Next set").assertIsDisplayed()
    }

    @Test
    fun `mobil cifferorden og plus over minus med Save skilt fra trin`() {
        show(
            defaultConfig().copy(
                contextStepAdd = "+2.5",
                contextStepSub = "−2.5"
            )
        )

        val add = compose.onNodeWithText("+2.5").getUnclippedBoundsInRoot()
        val sub = compose.onNodeWithText("−2.5").getUnclippedBoundsInRoot()
        val next = compose.onNodeWithText("Next").getUnclippedBoundsInRoot()
        val backspace = compose.onNodeWithContentDescription("Backspace").getUnclippedBoundsInRoot()
        val save = compose.onNodeWithText("Save").getUnclippedBoundsInRoot()
        val decimal = compose.onNodeWithText(".").getUnclippedBoundsInRoot()
        val zero = compose.onNodeWithText("0").getUnclippedBoundsInRoot()
        val one = compose.onNodeWithText("1").getUnclippedBoundsInRoot()
        val two = compose.onNodeWithText("2").getUnclippedBoundsInRoot()
        val four = compose.onNodeWithText("4").getUnclippedBoundsInRoot()
        val seven = compose.onNodeWithText("7").getUnclippedBoundsInRoot()

        assertEquals("«1» og «2» skal dele øverste række", one.top.value, two.top.value, 0.5f)
        assertTrue("1-2-3 skal ligge over 4-5-6", four.top > one.bottom)
        assertTrue("4-5-6 skal ligge over 7-8-9", seven.top > four.bottom)
        assertEquals("«+» og «−» skal stå i samme kolonne", add.left.value, sub.left.value, 0.5f)
        assertTrue("«+» skal stå over «−»", sub.top > add.bottom)
        assertEquals("Next skal dele fjerde kolonne med trinene", sub.left.value, next.left.value, 0.5f)
        assertTrue("Next skal stå under «−»", next.top > sub.bottom)
        assertEquals("Save skal stå i bundrækken", zero.top.value, save.top.value, 0.5f)
        assertEquals("Save skal dele fjerde kolonne med Next", next.left.value, save.left.value, 0.5f)
        assertTrue("Save skal være skilt fra trinene af Next", save.top >= next.bottom)
        assertEquals("«.» skal stå i fjerde række, første kolonne", seven.left.value, decimal.left.value, 0.5f)
        assertEquals("«.» skal dele række med 0", zero.top.value, decimal.top.value, 0.5f)
        assertEquals("⌫ skal dele række med 0", zero.top.value, backspace.top.value, 0.5f)
        assertTrue("⌫ skal stå til højre for 0", backspace.left > zero.right)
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
            "1", "2", "3", "+2.5",
            "4", "5", "6", "−2.5",
            "7", "8", "9", "Next",
            ".", "0", "Save"
        ).forEach { compose.onNodeWithText(it).assertIsDisplayed() }
        compose.onNodeWithContentDescription("Backspace").assertIsDisplayed()
    }

    @Test
    fun `backspace er et ikon og ikke en tekstglyf`() {
        show()

        compose.onAllNodesWithText("⌫").assertCountEquals(0)
        val backspace = compose.onNodeWithContentDescription("Backspace").getUnclippedBoundsInRoot()
        assertTrue("backspace-target ${backspace.width} x ${backspace.height} skal fylde tasten", backspace.height >= 48.dp)
    }

    @Test
    fun `liveRegion sidder paa vaerdien og ikke paa enheden`() {
        show()

        val value = compose.onNodeWithText("102.5", useUnmergedTree = true).fetchSemanticsNode().config
        assertEquals(LiveRegionMode.Polite, value[SemanticsProperties.LiveRegion])
        val label = compose.onNodeWithText("KG", useUnmergedTree = true).fetchSemanticsNode().config
        assertNull("KG maa ikke annonceres som live region", label.getOrNull(SemanticsProperties.LiveRegion))
    }

    @Test
    fun `clip-overflow fanges af hasVisualOverflow og ikke af isLineEllipsized`() {
        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    Box(Modifier.size(width = 48.dp, height = 56.dp)) {
                        Text(
                            text = "1234567890",
                            maxLines = 1,
                            overflow = TextOverflow.Clip,
                            style = MaterialTheme.typography.displayLarge
                        )
                    }
                }
            }
        }

        val layout = layoutOf(compose.onNodeWithText("1234567890", useUnmergedTree = true))
        assertTrue("opsaetningen skal klippe teksten", layout.hasVisualOverflow)
        assertFalse("Clip klipper uden ellipsis, saa isLineEllipsized er blind", layout.isLineEllipsized(0))
    }

    @Test
    fun `reserven levner en hel saet-raekke paa 640dp ved 1_0`() = assertReserveLeavesSetRow(fontScale = 1f)

    @Test
    fun `reserven levner en hel saet-raekke paa 640dp ved 1_3`() = assertReserveLeavesSetRow(fontScale = 1.3f)

    private fun assertReserveLeavesSetRow(fontScale: Float) {
        var reserve = 0.dp
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = density.density, fontScale = fontScale)
            ) {
                IronLogTheme {
                    // Samme formel som WorkoutSessionScreen.kt:154 — testen skal maale reserven,
                    // ikke pad'ens egne maal, ellers kan en formindsket reserve gaa ubemaerket hen.
                    reserve = NumpadHeight + NumpadEchoHeight + 16.dp
                    Surface(color = MaterialTheme.colorScheme.background) {
                        CustomNumpad(config = defaultConfig(), modifier = Modifier.testTag("numpad"))
                    }
                }
            }
        }

        val padHeight = compose.onNodeWithTag("numpad").getUnclippedBoundsInRoot().height
        assertTrue(
            "reserven ${reserve.value}dp skal daekke pad'en ${padHeight.value}dp, " +
                "ellers daekker pad'en listen",
            reserve >= padHeight
        )
        // 640dp-skærm minus topbarens 56dp-gulv (IronLogScreenHeader.kt:30), bundslotten
        // (ScaffoldBars.kt:270) og bundnavigationens inset.
        val freeBand = setRowFreeBand(
            screen = 640.dp,
            topBar = 56.dp,
            finishBar = WorkoutBottomSlotHeight,
            navInset = NavigationBarInset,
            reserve = reserve
        )
        assertTrue(
            "reserven ${reserve.value}dp ved fontScale $fontScale levner ${freeBand.value}dp, " +
                "en saet-raekke kraever 56dp",
            freeBand >= 56.dp
        )
        assertEquals(
            "fit-modellen skal traekke bundnavigationens ${NavigationBarInset.value}dp fra; " +
                "uden den lover modellen 48dp mere, end skaermen har",
            640.dp - 56.dp - WorkoutBottomSlotHeight - NavigationBarInset - reserve,
            freeBand
        )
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

        val rows = listOf("1", "4", "7", "0")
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

        compose.onNodeWithText("Save").performClick()
        assertEquals(1, done)
    }

    @Test
    fun `cancel staar i stribens forkant vaek fra backspace`() {
        show(defaultConfig().copy(onCancel = {}))

        val cancel = compose.onNodeWithText("Cancel").getUnclippedBoundsInRoot()
        val backspace = compose.onNodeWithContentDescription("Backspace").getUnclippedBoundsInRoot()
        val firstKey = compose.onNodeWithText("1").getUnclippedBoundsInRoot()

        assertTrue(
            "Cancel-target ${cancel.width} x ${cancel.height} skal vaere mindst 48 x 48dp",
            cancel.width >= 48.dp && cancel.height >= 48.dp
        )
        assertTrue(
            "Cancel bund ${cancel.bottom} skal ligge over taltastaturets top ${firstKey.top}",
            cancel.bottom <= firstKey.top
        )
        assertEquals(
            "Cancel skal flugte med tastaturets forkant",
            firstKey.left.value,
            cancel.left.value,
            0.5f
        )
        assertTrue(
            "Cancel hoejre kant ${cancel.right} skal vaere mindst 96dp fra backspace venstre kant ${backspace.left}",
            backspace.left.value - cancel.right.value >= 96f
        )
    }

    private data class KeyProbe(val scheme: ColorScheme, val colors: Map<NumpadKeyRole, NumpadKeyColors>)

    private fun probeKeys(dark: Boolean): KeyProbe {
        var probe: KeyProbe? = null
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                probe = KeyProbe(
                    scheme = MaterialTheme.colorScheme,
                    colors = NumpadKeyRole.values().associateWith { numpadKeyColors(it) }
                )
            }
        }
        compose.waitForIdle()
        return requireNotNull(probe)
    }

    private fun assertActionTilesAreBorderlessAndDarkerThanDigits(dark: Boolean) {
        val probe = probeKeys(dark)
        val digit = probe.colors.getValue(NumpadKeyRole.DIGIT)
        listOf(NumpadKeyRole.STEP, NumpadKeyRole.BACKSPACE, NumpadKeyRole.NEXT).forEach { role ->
            val colors = probe.colors.getValue(role)
            assertNull("$role maa ikke have haard 1dp-ramme", colors.border)
            assertNotEquals("$role skal adskille sig tonalt fra cifferfliser", digit.container, colors.container)
            assertTrue(
                "$role-flade skal vaere moerkere end cifferflisen",
                luminance(colors.container) < luminance(digit.container)
            )
            assertTrue(
                "$role-tekst skal maale mindst 4,5:1, var ${contrast(colors.content, colors.container)}",
                contrast(colors.content, colors.container) >= 4.5
            )
        }
    }

    private fun assertDigitsAreBorderlessWithContrast(dark: Boolean) {
        val probe = probeKeys(dark)
        val digit = probe.colors.getValue(NumpadKeyRole.DIGIT)
        assertNull("taltasten maa ikke have haard 1dp-ramme", digit.border)
        assertEquals(probe.scheme.onSurface, digit.content)
        assertTrue(
            "taltastens tekst skal maale mindst 4,5:1, var ${contrast(digit.content, digit.container)}",
            contrast(digit.content, digit.container) >= 4.5
        )
        assertNotEquals("taltasten skal loeftes fra pad'ens flade", probe.scheme.surfaceContainerHigh, digit.container)
    }

    @Test
    fun `aktionsfliser er rammelose og moerkere end cifre i lyst tema`() =
        assertActionTilesAreBorderlessAndDarkerThanDigits(dark = false)

    @Test
    fun `aktionsfliser er rammelose og moerkere end cifre i moerkt tema`() =
        assertActionTilesAreBorderlessAndDarkerThanDigits(dark = true)

    @Test
    fun `taltaster er rammelose og har hoej kontrast i lyst tema`() =
        assertDigitsAreBorderlessWithContrast(dark = false)

    @Test
    fun `taltaster er rammelose og har hoej kontrast i moerkt tema`() =
        assertDigitsAreBorderlessWithContrast(dark = true)
}

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class SetRowAndStatusTest {

    @get:Rule
    val compose = createComposeRule()

    private val activeInput = MutableStateFlow<ActiveInputTarget?>(null)
    private val cellInput = MutableStateFlow<ActiveInputTarget?>(null)

    private fun plannedSet(
        id: Long = 1L,
        number: Int = 2,
        weight: Double = 100.0,
        reps: Int = 5,
        completed: Boolean = false
    ) = SetInput(
        id = id,
        plannedExerciseId = 1L,
        setNumber = number,
        weight = weight,
        reps = reps,
        rpe = 8.0f,
        isCompleted = completed,
        volume = if (completed) weight * reps else 0.0,
        estimated1RM = 0.0
    )

    private fun layoutOf(node: SemanticsNodeInteraction): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        node.fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!.invoke(results)
        return results.first()
    }

    private fun renderRow(set: SetInput) {
        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    Column {
                        UnifiedSetRow(
                            set = set,
                            activeInputFlow = activeInput,
                            onToggleCompleted = {},
                            onUpdateSet = { _, _, _ -> },
                            onCellTap = { _, _ -> },
                            onDelete = {}
                        )
                    }
                }
            }
        }
    }

    @Test
    fun `aktivt felt giver Active-status og gennemfoert vinder`() {
        assertEquals(SetStatus.Planned, setRowStatus(isCompleted = false))
        assertEquals(SetStatus.Active, setRowStatus(isCompleted = false, isActive = true))
        assertEquals(SetStatus.Done, setRowStatus(isCompleted = true, isActive = true))
    }

    @Test
    fun `log-knappens label siger nummer vaegt reps RPE og status`() {
        renderRow(plannedSet(number = 2, weight = 100.0, reps = 5))

        compose.onAllNodesWithContentDescription("Log set 2, 100 kg, 5 reps, RPE 8").assertCountEquals(1)
        compose.onNodeWithContentDescription("Log set 2, 100 kg, 5 reps, RPE 8")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Not logged"))
    }

    @Test
    fun `kun det aktive felt faar IronLogActiveCellValue`() {
        var cellValueSize = 0f
        var activeCellValueSize = 0f
        compose.setContent {
            IronLogTheme {
                cellValueSize = IronLogCellValue.fontSize.value
                activeCellValueSize = IronLogActiveCellValue.fontSize.value
                Surface(color = MaterialTheme.colorScheme.background) {
                    Column {
                        UnifiedSetRow(
                            set = plannedSet(),
                            activeInputFlow = activeInput,
                            onToggleCompleted = {},
                            onUpdateSet = { _, _, _ -> },
                            onCellTap = { _, _ -> },
                            onDelete = {}
                        )
                    }
                }
            }
        }
        compose.runOnIdle {
            activeInput.value = ActiveInputTarget(
                exerciseId = 1L,
                setId = 1L,
                type = AdjustType.WEIGHT,
                currentValue = "100"
            )
        }
        compose.waitForIdle()

        val weightSize = layoutOf(compose.onNodeWithText("100", useUnmergedTree = true))
            .layoutInput.style.fontSize.value
        val repsSize = layoutOf(compose.onNodeWithText("5", useUnmergedTree = true))
            .layoutInput.style.fontSize.value
        assertEquals(activeCellValueSize, weightSize, 0.01f)
        assertEquals(cellValueSize, repsSize, 0.01f)
        assertTrue("reps ${repsSize}sp skal vaere mindre end aktiv ${weightSize}sp", repsSize < weightSize)
    }

    @Test
    fun `numpad echo bruger IronLogTimerValue og taster bruger IronLogNumpadDigit`() {
        var timerSize = 0f
        var digitSize = 0f
        compose.setContent {
            IronLogTheme {
                timerSize = IronLogTimerValue.fontSize.value
                digitSize = IronLogNumpadDigit.fontSize.value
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
        compose.waitForIdle()

        val echoSize = layoutOf(compose.onNodeWithText("102.5", useUnmergedTree = true))
            .layoutInput.style.fontSize.value
        val keySize = layoutOf(compose.onNodeWithText("5", useUnmergedTree = true))
            .layoutInput.style.fontSize.value
        assertEquals(timerSize, echoSize, 0.01f)
        assertEquals(digitSize, keySize, 0.01f)
    }

    private fun renderCell(onCommit: (Double) -> Unit) {
        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    SwipeAdjustCell(
                        currentValue = 100.0,
                        activeInputFlow = cellInput,
                        setId = 1L,
                        adjustType = AdjustType.WEIGHT,
                        fallbackText = "100",
                        isCompleted = false,
                        modifier = Modifier.size(width = 96.dp, height = 56.dp),
                        step = 2.5,
                        onCommit = onCommit,
                        onTap = {}
                    )
                }
            }
        }
    }

    private fun renderPlaceholderCell(onCommit: (Double) -> Unit) {
        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    SwipeAdjustCell(
                        currentValue = 0.0,
                        activeInputFlow = cellInput,
                        setId = 1L,
                        adjustType = AdjustType.WEIGHT,
                        fallbackText = "0",
                        isCompleted = false,
                        modifier = Modifier.size(width = 96.dp, height = 56.dp),
                        step = 2.5,
                        targetValue = 140.0,
                        onCommit = onCommit,
                        onTap = {}
                    )
                }
            }
        }
    }

    @Test
    fun `langt tryk uden traek gemmer ikke pladsholderen`() {
        val committed = mutableListOf<Double>()
        renderPlaceholderCell { committed += it }

        compose.onNodeWithText("140").performTouchInput {
            down(center)
            advanceEventTime(1_000L)
            up()
        }
        compose.waitForIdle()

        assertTrue("langt tryk uden traek gemte $committed", committed.isEmpty())
        compose.onNodeWithText("140").assertIsDisplayed()
    }

    @Test
    fun `afbrudt traek gemmer ikke og ruller tilbage`() {
        val committed = mutableListOf<Double>()
        renderCell { committed += it }

        // Eet trin er 35dp = 96px ved 440dpi. Det andet traek er 150px, saa det passerer praecis
        // eet trin, og begge traek tilsammen (170px) bliver ikke to.
        compose.onNodeWithText("100").performTouchInput {
            down(center)
            advanceEventTime(1_000L)
            moveBy(Offset(0f, -20f))
            moveBy(Offset(0f, -150f))
        }
        compose.waitForIdle()

        // Traekket skal have flyttet praecis eet trin, foer afbrydelsen ruller det tilbage;
        // ellers beviser testen kun at intet blev gemt.
        compose.onNodeWithText("102.5").assertIsDisplayed()

        compose.onNodeWithText("102.5").performTouchInput { cancel() }
        compose.waitForIdle()

        assertTrue("afbrudt traek gemte $committed", committed.isEmpty())
        compose.onNodeWithText("100").assertIsDisplayed()

        // Næste træk skal starte på 100, ikke på den afbrudte 102,5.
        compose.onNodeWithText("100").performTouchInput {
            down(center)
            advanceEventTime(1_000L)
            moveBy(Offset(0f, -20f))
            moveBy(Offset(0f, -150f))
            up()
        }
        compose.waitForIdle()

        assertEquals(1, committed.size)
        assertEquals(102.5, committed.single(), 0.001)
    }

    @Test
    fun `afsluttet traek gemmer en trinvaerdi`() {
        val committed = mutableListOf<Double>()
        renderCell { committed += it }

        compose.onNodeWithText("100").performTouchInput {
            down(center)
            advanceEventTime(1_000L)
            moveBy(Offset(0f, -20f))
            moveBy(Offset(0f, -150f))
            up()
        }
        compose.waitForIdle()

        assertEquals(1, committed.size)
        assertEquals(102.5, committed.single(), 0.001)
    }

    @Test
    fun `fjern animationer slar status-morphen fra`() {
        assertFalse(statusAnimationEnabled(0f))
        assertTrue(statusAnimationEnabled(0.5f))
        assertTrue(statusAnimationEnabled(1f))

        val instant = statusMorph(
            from = SetStatus.Planned,
            target = SetStatus.Done,
            animationsEnabled = false
        )
        assertEquals(SetStatus.Planned, instant?.from)
        assertEquals(SetStatus.Done, instant?.to)
        assertFalse(
            "reduceret bevaegelse skal skifte formen i samme frame",
            instant?.animate ?: true
        )

        val animated = statusMorph(
            from = SetStatus.Planned,
            target = SetStatus.Done,
            animationsEnabled = true
        )
        assertTrue("uden reduceret bevaegelse maa morph animeres", animated?.animate ?: false)

        assertNull(
            "uændret status maa ikke starte en morph",
            statusMorph(from = SetStatus.Done, target = SetStatus.Done, animationsEnabled = true)
        )
    }

    @Test
    fun `resolveWindowLayoutMode splits standard compact and landscape side dock`() {
        assertEquals(
            WindowLayoutMode.PortraitStandard,
            resolveWindowLayoutMode(widthDp = 393.dp, heightDp = 873.dp)
        )
        assertEquals(
            WindowLayoutMode.PortraitCompactHeight,
            resolveWindowLayoutMode(widthDp = 360.dp, heightDp = 640.dp)
        )
        assertEquals(
            WindowLayoutMode.LandscapeSideDock,
            resolveWindowLayoutMode(widthDp = 800.dp, heightDp = 393.dp)
        )
    }

    @Test
    fun `portrait compact height reduces key height to 48dp not 44dp`() {
        assertEquals(48.dp, NumpadCompactKeyHeight)
        assertTrue(numpadContentHeight(WindowLayoutMode.PortraitCompactHeight) < NumpadHeight)
        assertEquals(0.dp, numpadContentHeight(WindowLayoutMode.LandscapeSideDock))
    }

    @Test
    fun `compact portrait keeps SET header above numpad at 640dp`() {
        val compactReserve =
            numpadContentHeight(WindowLayoutMode.PortraitCompactHeight) + 32.dp + 16.dp
        val freeBand = setRowFreeBand(
            screen = 640.dp,
            topBar = 56.dp,
            finishBar = 64.dp,
            navInset = NavigationBarInset,
            reserve = compactReserve
        )
        assertTrue("free band at 640dp ($freeBand) must exceed header + row (120dp)", freeBand >= 120.dp)
    }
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
