package com.example.mymenuapp.ui.screens.training.log

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Test

class PostSessionAdvanceCopyGuardTest {

    @Test
    fun `report screen keeps no local advance dialog copy`() {
        val source = generateSequence(File("").absoluteFile) { it.parentFile }
            .map { File(it, SOURCE_PATH) }
            .firstOrNull { it.isFile }
        assertNotNull("PostSessionFlashScreen.kt skal kunne læses", source)

        val text = source!!.readText()
        assertFalse("lokal dialog-titel er duplikeret", text.contains("\"Advance to Week"))
        assertFalse("lokal dialog-body er duplikeret", text.contains("Advances active program to Week"))
        assertFalse("rapporten må ikke bygge sin egen bekræftelsesdialog", text.contains("IronLogConfirmDialog("))
    }

    private companion object {
        const val SOURCE_PATH =
            "app/src/main/java/com/example/mymenuapp/ui/screens/training/log/PostSessionFlashScreen.kt"
    }
}
