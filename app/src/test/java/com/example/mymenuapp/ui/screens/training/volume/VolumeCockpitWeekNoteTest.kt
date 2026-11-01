package com.example.mymenuapp.ui.screens.training.volume

import com.example.mymenuapp.domain.BlockType
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class VolumeCockpitWeekNoteTest {

    @Test
    fun `a deload week with visible muscles explains why sets are not counted`() {
        assertEquals(
            DELOAD_NOT_COUNTED,
            weekCountNote(BlockType.DELOAD, hasTargets = true, countedTargets = 0, hasError = false)
        )
        assertEquals(
            DELOAD_NOT_COUNTED,
            weekCountNote(BlockType.DELOAD, hasTargets = true, countedTargets = 24, hasError = false)
        )
    }

    @Test
    fun `a non-deload week without counted sets says so`() {
        assertEquals(
            NO_COUNTED_SETS,
            weekCountNote(BlockType.ACCUMULATION, hasTargets = true, countedTargets = 0, hasError = false)
        )
    }

    @Test
    fun `a week with counted sets carries no note`() {
        assertNull(weekCountNote(BlockType.ACCUMULATION, hasTargets = true, countedTargets = 26, hasError = false))
        assertNull(weekCountNote(BlockType.PEAK, hasTargets = true, countedTargets = 12, hasError = false))
    }

    @Test
    fun `hidden muscles and load errors are left to the ledger`() {
        assertNull(weekCountNote(BlockType.DELOAD, hasTargets = false, countedTargets = 0, hasError = false))
        assertNull(weekCountNote(BlockType.ACCUMULATION, hasTargets = false, countedTargets = 0, hasError = false))
        assertNull(weekCountNote(BlockType.DELOAD, hasTargets = true, countedTargets = 0, hasError = true))
    }

    /** Kilde-vagt: den blå valgt-tilstands-tekst må ikke snige sig ind i panelet igen (#34). */
    @Test
    fun `the cockpit panels file carries no selection tint`() {
        val source = generateSequence(File("").absoluteFile) { it.parentFile }
            .map { File(it, PANELS_PATH) }
            .firstOrNull { it.isFile }
        assertNotNull("VolumeCockpitPanels.kt skal kunne læses", source)

        val text = source!!.readText()
        assertFalse(
            "valgt-tilstandens blå sættes på en flade uden valgt tilstand",
            text.contains("SelectionBlueOnTint")
        )
    }

    private companion object {
        const val PANELS_PATH =
            "app/src/main/java/com/example/mymenuapp/ui/screens/training/volume/VolumeCockpitPanels.kt"
    }
}
