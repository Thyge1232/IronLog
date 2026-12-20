package com.example.ironlog.ui.components

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Test

// Shared components use Lucide stroke icons, not filled Material glyphs.
class LucideIconAdoptionTest {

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
    fun `delte komponenter importerer ingen material-glyffer`() {
        val files = listOf(
            "ChipColors.kt",
            "CompactIndustrialTopBar.kt",
            "IndustrialStepper.kt",
            "IronLogButtons.kt",
            "IronLogRows.kt",
            "IronLogScreenHeader.kt",
            "IronLogSettingRow.kt"
        )
        files.forEach { name ->
            val text = source("app/src/main/java/com/example/ironlog/ui/components/$name")
            assertFalse(
                "$name importerer Material-glyffer; brug Lucide i stedet",
                text.contains("androidx.compose.material.icons")
            )
        }
    }
}
