package com.example.mymenuapp.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/** #76, L51, UI-004 og DS-013: farve-, højde- og typografiregler der ellers kun ses i en golden. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class ThemeTokensTest {

    @get:Rule
    val compose = createComposeRule()

    private fun probe(dark: Boolean): Pair<Color, Color> {
        var fill: Color? = null
        var onFill: Color? = null
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                fill = DestructiveFill
                onFill = OnDestructiveFill
            }
        }
        compose.waitForIdle()
        return requireNotNull(fill) to requireNotNull(onFill)
    }

    private fun scheme(dark: Boolean): ColorScheme {
        var result: ColorScheme? = null
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                result = MaterialTheme.colorScheme
            }
        }
        compose.waitForIdle()
        return requireNotNull(result)
    }

    private fun source(path: String): String {
        var dir: File? = File(System.getProperty("user.dir") ?: ".").absoluteFile
        while (dir != null) {
            val file = File(dir, path)
            if (file.isFile) return file.readText()
            dir = dir.parentFile
        }
        error("Kunne ikke finde $path fra ${System.getProperty("user.dir")}")
    }

    @Test
    fun `moerk destruktiv flade er EF5350 med moerk tekst`() {
        val (fill, onFill) = probe(dark = true)
        assertEquals(Color(0xFFEF5350), fill)
        assertEquals(Color(0xFF1C2026), onFill)
    }

    @Test
    fun `lys destruktiv flade er uaendret`() {
        val (fill, onFill) = probe(dark = false)
        assertEquals(Color(0xFFC62828), fill)
        assertEquals(Color.White, onFill)
    }

    @Test
    fun `chip-hoejden er 40dp`() {
        assertEquals(40.dp, ChipMinHeight)
    }

    /** UI-004: den mørke sekundærflade skal kunne læses som en knap, ikke som en tekstlabel. */
    @Test
    fun `moerk primaercontainer maaler mindst 1_5 mod surfaceContainer`() {
        val s = scheme(dark = true)
        val ratio = contrast(s.primaryContainer, s.surfaceContainer)
        assertTrue(
            "mørk primaryContainer måler ${String.format(java.util.Locale.US, "%.2f", ratio)}:1 mod surfaceContainer",
            ratio >= 1.5
        )
        assertTrue(
            "TextBlue på primaryContainer skal fortsat måle mindst 4,5:1",
            contrast(s.onPrimaryContainer, s.primaryContainer) >= 4.5
        )
    }

    /** AP-22: strengt monoton skala med tre body-trin og slettede 12sp-duplikater (DS-013). */
    @Test
    fun `body-trinene foelger monoton skala og de to 12sp-kopier er slettet`() {
        var largeSize = 0f
        var mediumSize = 0f
        var smallSize = 0f
        compose.setContent {
            IronLogTheme {
                largeSize = MaterialTheme.typography.bodyLarge.fontSize.value
                mediumSize = MaterialTheme.typography.bodyMedium.fontSize.value
                smallSize = MaterialTheme.typography.bodySmall.fontSize.value
            }
        }
        compose.waitForIdle()
        assertEquals(15f, largeSize, 0.01f)
        assertEquals(14f, mediumSize, 0.01f)
        assertEquals(12f, smallSize, 0.01f)

        val theme = source("app/src/main/java/com/example/mymenuapp/ui/theme/Theme.kt")
        assertFalse("IronLogRowStatusStyle er tilbage", theme.contains("IronLogRowStatusStyle"))
        assertFalse("IronLogRowSubtitleStyle er tilbage", theme.contains("IronLogRowSubtitleStyle"))
    }

    @Test
    fun `typografiskala er strengt monoton og ciffertokens er frikoblet`() {
        var typo: Typography? = null
        var timerStyle: TextStyle? = null
        var activeCellStyle: TextStyle? = null
        var numpadStyle: TextStyle? = null
        var heroStyle: TextStyle? = null
        compose.setContent {
            IronLogTheme {
                typo = MaterialTheme.typography
                timerStyle = IronLogTimerValue
                activeCellStyle = IronLogActiveCellValue
                numpadStyle = IronLogNumpadDigit
                heroStyle = IronLogHeroValue
            }
        }
        compose.waitForIdle()
        val t = requireNotNull(typo)
        val displayTitle = listOf(
            t.displayLarge, t.displayMedium, t.displaySmall,
            t.headlineLarge, t.headlineMedium, t.headlineSmall,
            t.titleLarge, t.titleMedium, t.titleSmall
        )
        displayTitle.zipWithNext().forEach { (higher, lower) ->
            assertTrue(
                "Skal være monoton: ${higher.fontSize} > ${lower.fontSize}",
                higher.fontSize.value > lower.fontSize.value
            )
        }
        assertEquals(36f, t.displayLarge.fontSize.value, 0.01f)
        assertEquals(FontWeight(800), t.displayLarge.fontWeight)
        assertEquals(32f, t.displayMedium.fontSize.value, 0.01f)
        assertEquals(FontWeight(650), t.displayMedium.fontWeight)
        assertEquals(28f, t.displaySmall.fontSize.value, 0.01f)
        assertEquals(24f, t.headlineLarge.fontSize.value, 0.01f)
        assertEquals(22f, t.headlineMedium.fontSize.value, 0.01f)
        assertEquals(20f, t.headlineSmall.fontSize.value, 0.01f)
        assertEquals(18f, t.titleLarge.fontSize.value, 0.01f)
        assertEquals(FontWeight(500), t.titleLarge.fontWeight)
        assertEquals(16f, t.titleMedium.fontSize.value, 0.01f)
        assertEquals(FontWeight(650), t.titleMedium.fontWeight)
        assertEquals(14f, t.titleSmall.fontSize.value, 0.01f)
        assertTrue(t.bodyLarge.fontSize.value > t.bodyMedium.fontSize.value)
        assertTrue(t.bodyMedium.fontSize.value > t.bodySmall.fontSize.value)
        assertTrue(t.labelLarge.fontSize.value > t.labelMedium.fontSize.value)
        assertEquals(t.labelMedium.fontSize.value, t.labelSmall.fontSize.value, 0.01f)

        val timer = requireNotNull(timerStyle)
        assertEquals(36.sp, timer.fontSize)
        assertEquals(FontWeight(800), timer.fontWeight)
        assertEquals("tnum", timer.fontFeatureSettings)

        listOf(activeCellStyle, numpadStyle, heroStyle).forEach { token ->
            val s = requireNotNull(token)
            assertEquals(24.sp, s.fontSize)
            assertEquals(FontWeight(800), s.fontWeight)
            assertEquals("tnum", s.fontFeatureSettings)
            assertTrue(s.fontSize != t.displayMedium.fontSize)
        }
    }

    @Test
    fun `light mode bruger koelig graa rampe, hvid CardContainer, 0dp skygge og rammeloest neutral-badge`() {
        var shadow: androidx.compose.ui.unit.Dp? = null
        var neutralBorder: Color? = Color.Black
        var lightCardContainer: Color? = null
        var darkCardContainer: Color? = null
        var s: ColorScheme? = null
        var darkS: ColorScheme? = null
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                s = MaterialTheme.colorScheme
                shadow = CardShadowElevation
                neutralBorder = signalPalette(SignalRole.NEUTRAL).border
                lightCardContainer = CardContainer
            }
            IronLogTheme(darkTheme = true) {
                darkS = MaterialTheme.colorScheme
                darkCardContainer = CardContainer
            }
        }
        compose.waitForIdle()
        val light = requireNotNull(s)
        val dark = requireNotNull(darkS)
        assertEquals(Color(0xFFF4F6F9), light.background)
        assertEquals(Color(0xFFF4F6F9), light.surface)
        assertEquals(Color(0xFFFFFFFF), light.surfaceContainerLowest)
        assertEquals(Color(0xFFF7F9FC), light.surfaceContainerLow)
        assertEquals(Color(0xFFEEF2F6), light.surfaceContainer)
        assertEquals(Color(0xFFE5EAF0), light.surfaceContainerHigh)
        assertEquals(Color(0xFFDCE2EA), light.surfaceContainerHighest)
        assertEquals(light.surfaceContainerLowest, lightCardContainer)
        assertEquals(dark.surfaceContainer, darkCardContainer)
        assertEquals(0.dp, shadow)
        assertEquals(null, neutralBorder)
    }

    @Test
    fun `warning signalPalette bruger WarningContainerLight i lyst tema og bevarer kontrast`() {
        var lightWarning: SignalPalette? = null
        var darkWarning: SignalPalette? = null
        compose.setContent {
            IronLogTheme(darkTheme = false) { lightWarning = signalPalette(SignalRole.WARNING) }
            IronLogTheme(darkTheme = true) { darkWarning = signalPalette(SignalRole.WARNING) }
        }
        compose.waitForIdle()
        val light = requireNotNull(lightWarning)
        val dark = requireNotNull(darkWarning)
        assertEquals(WarningContainerLight, light.tint)
        assertTrue(contrast(light.base, light.tint) >= 4.5)
        assertTrue(contrast(light.onTint, light.tint) >= 4.5)
        assertEquals(WarningDark.copy(alpha = 0.12f), dark.tint)
    }

    @Test
    fun `autosize meta floor er 12dp og Theme bruger ikke legacy statusBarColor`() {
        var metaFloor: TextUnit? = null
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 1f)) {
                IronLogTheme { metaFloor = IronLogAutoSizeFloorMeta }
            }
        }
        compose.waitForIdle()
        assertEquals(12.sp, metaFloor)

        val theme = source("app/src/main/java/com/example/mymenuapp/ui/theme/Theme.kt")
        assertFalse(theme.contains("statusBarColor"))
        assertFalse(theme.contains("SideEffect"))
    }

    @Test
    fun `moerk snackbar bruger haevet moerk flade med border og hoej kontrast`() {
        var darkContainer: Color? = null
        var darkContent: Color? = null
        var darkAction: Color? = null
        var darkBorderPresent = false
        var darkHighest: Color? = null
        compose.setContent {
            IronLogTheme(darkTheme = true) {
                darkContainer = SnackbarContainer
                darkContent = SnackbarContent
                darkAction = SnackbarAction
                darkBorderPresent = SnackbarBorder != null
                darkHighest = MaterialTheme.colorScheme.surfaceContainerHighest
            }
        }
        compose.waitForIdle()
        assertEquals(darkHighest, darkContainer)
        assertTrue("moerk snackbar skal have subtil border", darkBorderPresent)
        assertTrue(
            "moerk snackbar-tekst skal maale >= 4,5:1",
            contrast(requireNotNull(darkContent), requireNotNull(darkContainer)) >= 4.5
        )
        assertTrue(
            "moerk snackbar Undo skal maale >= 4,5:1",
            contrast(requireNotNull(darkAction), requireNotNull(darkContainer)) >= 4.5
        )
    }

    @Test
    fun `lys snackbar har mindst 7 til 1 Undo-kontrast`() {
        var lightContainer: Color? = null
        var lightAction: Color? = null
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                lightContainer = SnackbarContainer
                lightAction = SnackbarAction
            }
        }
        compose.waitForIdle()
        val lightRatio = contrast(requireNotNull(lightAction), requireNotNull(lightContainer))
        assertTrue(
            "lyst tema snackbar Undo skal maale >= 7:1, var ${String.format(java.util.Locale.US, "%.2f", lightRatio)}",
            lightRatio >= 7.0
        )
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
