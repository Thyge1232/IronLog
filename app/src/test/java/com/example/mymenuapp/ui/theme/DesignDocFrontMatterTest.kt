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
            Pair("primary", { s: ColorScheme -> s.primary }),
            Pair("onPrimary", { s: ColorScheme -> s.onPrimary }),
            Pair("primaryContainer", { s: ColorScheme -> s.primaryContainer }),
            Pair("onPrimaryContainer", { s: ColorScheme -> s.onPrimaryContainer }),
            Pair("inversePrimary", { s: ColorScheme -> s.inversePrimary }),
            Pair("secondary", { s: ColorScheme -> s.secondary }),
            Pair("onSecondary", { s: ColorScheme -> s.onSecondary }),
            Pair("secondaryContainer", { s: ColorScheme -> s.secondaryContainer }),
            Pair("onSecondaryContainer", { s: ColorScheme -> s.onSecondaryContainer }),
            Pair("tertiary", { s: ColorScheme -> s.tertiary }),
            Pair("onTertiary", { s: ColorScheme -> s.onTertiary }),
            Pair("tertiaryContainer", { s: ColorScheme -> s.tertiaryContainer }),
            Pair("onTertiaryContainer", { s: ColorScheme -> s.onTertiaryContainer }),
            Pair("error", { s: ColorScheme -> s.error }),
            Pair("onError", { s: ColorScheme -> s.onError }),
            Pair("errorContainer", { s: ColorScheme -> s.errorContainer }),
            Pair("onErrorContainer", { s: ColorScheme -> s.onErrorContainer }),
            Pair("background", { s: ColorScheme -> s.background }),
            Pair("onBackground", { s: ColorScheme -> s.onBackground }),
            Pair("surface", { s: ColorScheme -> s.surface }),
            Pair("onSurface", { s: ColorScheme -> s.onSurface }),
            Pair("surfaceVariant", { s: ColorScheme -> s.surfaceVariant }),
            Pair("onSurfaceVariant", { s: ColorScheme -> s.onSurfaceVariant }),
            Pair("inverseSurface", { s: ColorScheme -> s.inverseSurface }),
            Pair("inverseOnSurface", { s: ColorScheme -> s.inverseOnSurface }),
            Pair("outline", { s: ColorScheme -> s.outline }),
            Pair("outlineVariant", { s: ColorScheme -> s.outlineVariant }),
            Pair("surfaceDim", { s: ColorScheme -> s.surfaceDim }),
            Pair("surfaceBright", { s: ColorScheme -> s.surfaceBright }),
            Pair("surfaceContainerLowest", { s: ColorScheme -> s.surfaceContainerLowest }),
            Pair("surfaceContainerLow", { s: ColorScheme -> s.surfaceContainerLow }),
            Pair("surfaceContainer", { s: ColorScheme -> s.surfaceContainer }),
            Pair("surfaceContainerHigh", { s: ColorScheme -> s.surfaceContainerHigh }),
            Pair("surfaceContainerHighest", { s: ColorScheme -> s.surfaceContainerHighest }),
            Pair("scrim", { s: ColorScheme -> s.scrim })
        )
    }
}
