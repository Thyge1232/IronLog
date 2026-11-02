package com.example.mymenuapp.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** DS-008: front-matterens farver skal være de samme som `Theme.kt`s to schemes, ikke en kopi der driver. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class DesignDocFrontMatterTest {

    @get:Rule
    val compose = createComposeRule()

    private fun designDoc(): String {
        var dir: File? = File(System.getProperty("user.dir") ?: ".").absoluteFile
        while (dir != null) {
            val file = File(dir, "DESIGN.md")
            if (file.isFile) return file.readText()
            dir = dir.parentFile
        }
        error("Kunne ikke finde DESIGN.md")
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

    private fun frontMatter(doc: String): Map<String, String> {
        val block = doc.substringAfter("---").substringBefore("\n---")
        return Regex("""^\s+([a-z-]+):\s+"#([0-9A-Fa-f]{6})"""", RegexOption.MULTILINE)
            .findAll(block)
            .associate { it.groupValues[1] to it.groupValues[2].uppercase(Locale.US) }
    }

    private fun kebab(role: String): String =
        role.replace(Regex("([A-Z])")) { "-" + it.value.lowercase(Locale.US) }

    @Test
    fun `front-matter matcher det lyse scheme`() = assertFrontMatter(dark = false)

    @Test
    fun `front-matter matcher det moerke scheme`() = assertFrontMatter(dark = true)

    private fun assertFrontMatter(dark: Boolean) {
        val doc = frontMatter(designDoc())
        val s = scheme(dark = dark)
        val prefix = if (dark) "dark-" else "light-"
        roles.forEach { (role, value) ->
            val key = prefix + kebab(role)
            val expected = String.format(Locale.US, "%06X", value(s).toArgb() and 0xFFFFFF)
            assertEquals("DESIGN.md $key afviger fra Theme.kt", expected, doc[key])
        }
    }

    private companion object {
        val roles: List<Pair<String, (ColorScheme) -> Color>> = listOf(
            "primary" to { s: ColorScheme -> s.primary },
            "onPrimary" to { s: ColorScheme -> s.onPrimary },
            "primaryContainer" to { s: ColorScheme -> s.primaryContainer },
            "onPrimaryContainer" to { s: ColorScheme -> s.onPrimaryContainer },
            "inversePrimary" to { s: ColorScheme -> s.inversePrimary },
            "secondary" to { s: ColorScheme -> s.secondary },
            "onSecondary" to { s: ColorScheme -> s.onSecondary },
            "secondaryContainer" to { s: ColorScheme -> s.secondaryContainer },
            "onSecondaryContainer" to { s: ColorScheme -> s.onSecondaryContainer },
            "tertiary" to { s: ColorScheme -> s.tertiary },
            "onTertiary" to { s: ColorScheme -> s.onTertiary },
            "tertiaryContainer" to { s: ColorScheme -> s.tertiaryContainer },
            "onTertiaryContainer" to { s: ColorScheme -> s.onTertiaryContainer },
            "error" to { s: ColorScheme -> s.error },
            "onError" to { s: ColorScheme -> s.onError },
            "errorContainer" to { s: ColorScheme -> s.errorContainer },
            "onErrorContainer" to { s: ColorScheme -> s.onErrorContainer },
            "background" to { s: ColorScheme -> s.background },
            "onBackground" to { s: ColorScheme -> s.onBackground },
            "surface" to { s: ColorScheme -> s.surface },
            "onSurface" to { s: ColorScheme -> s.onSurface },
            "surfaceVariant" to { s: ColorScheme -> s.surfaceVariant },
            "onSurfaceVariant" to { s: ColorScheme -> s.onSurfaceVariant },
            "inverseSurface" to { s: ColorScheme -> s.inverseSurface },
            "inverseOnSurface" to { s: ColorScheme -> s.inverseOnSurface },
            "outline" to { s: ColorScheme -> s.outline },
            "outlineVariant" to { s: ColorScheme -> s.outlineVariant },
            "surfaceDim" to { s: ColorScheme -> s.surfaceDim },
            "surfaceBright" to { s: ColorScheme -> s.surfaceBright },
            "surfaceContainerLowest" to { s: ColorScheme -> s.surfaceContainerLowest },
            "surfaceContainerLow" to { s: ColorScheme -> s.surfaceContainerLow },
            "surfaceContainer" to { s: ColorScheme -> s.surfaceContainer },
            "surfaceContainerHigh" to { s: ColorScheme -> s.surfaceContainerHigh },
            "surfaceContainerHighest" to { s: ColorScheme -> s.surfaceContainerHighest },
            "scrim" to { s: ColorScheme -> s.scrim }
        )
    }
}
