package com.example.mymenuapp.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Løse radier giver samme pixels som tokenet; derfor læses kilden, ikke en golden. */
class ShapeTokenUsageTest {

    private val main = "app/src/main/java/com/example/mymenuapp"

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
    fun `radius tokens are the five documented steps`() {
        assertEquals(RoundedCornerShape(8.dp), InputShape)
        assertEquals(InputShape, IronLogTextFieldShape)
        assertEquals(InputShape, IronLogCompactShape)
        assertEquals(RoundedCornerShape(12.dp), ActionShape)
        assertEquals(RoundedCornerShape(16.dp), GroupShape)
        assertEquals(RoundedCornerShape(28.dp), DialogShape)
        assertEquals(RoundedCornerShape(28.dp), TimerBarShape)
        assertEquals(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp), SheetShape)
        assertEquals(RoundedCornerShape(999.dp), PillShape)
    }

    @Test
    fun `theme has no radii outside the five steps`() {
        val theme = source("$main/ui/theme/Theme.kt")
        listOf(6, 10, 14, 20, 24, 32).forEach { dp ->
            assertFalse(
                "Theme.kt har stadig en rå ${dp}dp-radius",
                Regex("""RoundedCornerShape\(\s*(?:topStart = )?$dp\.dp""").containsMatchIn(theme)
            )
        }
    }

    @Test
    fun `chip shape comes from the pill token`() {
        val chips = source("$main/ui/components/ChipColors.kt")
        assertFalse("chippen maler en rå 50-procent-radius", chips.contains("RoundedCornerShape(50)"))
        assertTrue("chippen skal bruge ironLogChipShape", chips.contains("shape = ironLogChipShape(multiSelect)"))
    }

    @Test
    fun `card and picker row surfaces use their shape tokens`() {
        assertEquals(GroupShape, CardShape)
        assertEquals(ActionShape, PickerRowShape)

        val flash = source("$main/ui/screens/training/log/PostSessionFlashScreen.kt")
        val calendar = source("$main/ui/screens/training/log/WorkoutCalendarComponents.kt")
        assertTrue("StatTile mangler CardShape", flash.contains("shape = CardShape,"))
        val volumeBar = calendar.substringAfter("fun RotationVolumeBar").substringBefore("internal fun rotationVolumeLine")
        assertFalse("RotationVolumeBar er én tekstlinje (#92e) og har intet kort", volumeBar.contains("CardShape"))
        listOf(flash, calendar).forEach { file ->
            assertFalse(
                "Løs kortradius fundet",
                Regex("""RoundedCornerShape\((1[6-9]|2[0-9])\.dp\)""").containsMatchIn(file)
            )
        }

        val edit = source("$main/ui/screens/training/exercises/library/EditExerciseScreen.kt")
        val brandSelector = edit.substringAfter("private fun BrandSelector")
            .substringBefore("private fun FormSection")
        assertTrue(
            "BrandSelector åbner et ark og skal bruge PickerRowShape",
            brandSelector.contains("shape = PickerRowShape,")
        )
        assertFalse(
            "BrandSelector er ikke et tekstfelt og må ikke bruge SetCellShape",
            brandSelector.contains("SetCellShape")
        )
        assertTrue(
            "Vælger-rækken skal bevare 48dp-højden",
            brandSelector.contains(".height(SecondaryActionHeight)")
        )
    }
}
