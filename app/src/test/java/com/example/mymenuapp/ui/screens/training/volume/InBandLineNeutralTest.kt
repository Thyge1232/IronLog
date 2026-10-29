package com.example.mymenuapp.ui.screens.training.volume

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Test

/** #92c: "0 muscles in band" er information (fx i deload), aldrig en advarsel. */
class InBandLineNeutralTest {

    @Test
    fun `in band line carries no warning icon or warning colour`() {
        val file = generateSequence(File("").absoluteFile) { it.parentFile }
            .map { File(it, SCREEN_PATH) }
            .firstOrNull { it.isFile }
        assertNotNull("VolumeCockpitScreen.kt skal kunne læses", file)

        val text = file!!.readText()
        val start = text.indexOf("private fun InBandLine")
        val end = text.indexOf("private fun RestDaysCard")
        val body = text.substring(start, end)
        assertFalse(body.contains("Warning"))
        assertFalse(body.contains("SignalRole.WARNING"))
    }

    private companion object {
        const val SCREEN_PATH =
            "app/src/main/java/com/example/mymenuapp/ui/screens/training/volume/VolumeCockpitScreen.kt"
    }
}
