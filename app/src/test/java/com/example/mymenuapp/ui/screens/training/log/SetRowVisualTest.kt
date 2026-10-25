package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.font.FontWeight
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.example.mymenuapp.ui.theme.PlaceholderAlpha
import com.example.mymenuapp.ui.theme.activeCell
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class SetRowVisualTest {

    @get:Rule
    val compose = createComposeRule()

    private data class Probe(
        val planned: SetCellVisual,
        val completed: SetCellVisual,
        val active: SetCellVisual,
        val placeholderInActiveRow: SetCellVisual,
        val scheme: ColorScheme,
        val activeCellColor: Color
    )

    private fun probe(dark: Boolean): Probe {
        var result: Probe? = null
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                result = Probe(
                    planned = setCellVisual(
                        isEditing = false, isCompleted = false, isReadOnly = false, showPlaceholder = false
                    ),
                    completed = setCellVisual(
                        isEditing = false, isCompleted = true, isReadOnly = false, showPlaceholder = false
                    ),
                    active = setCellVisual(
                        isEditing = true, isCompleted = false, isReadOnly = false, showPlaceholder = false
                    ),
                    placeholderInActiveRow = setCellVisual(
                        isEditing = true, isCompleted = false, isReadOnly = false, showPlaceholder = true
                    ),
                    scheme = MaterialTheme.colorScheme,
                    activeCellColor = activeCell
                )
            }
        }
        compose.waitForIdle()
        return requireNotNull(result)
    }

    private fun assertCompletedIsMuted(dark: Boolean) {
        val p = probe(dark)
        assertEquals(p.scheme.onSurfaceVariant, p.completed.color)
        assertEquals(Color.Transparent, p.completed.container)
        assertEquals(FontWeight.Medium, p.completed.style.fontWeight)
        assertNotEquals(p.planned.color, p.completed.color)
    }

    private fun assertActiveBeatsPlanned(dark: Boolean) {
        val p = probe(dark)
        assertTrue(p.active.style.fontSize.value > p.planned.style.fontSize.value)
        assertTrue(
            (p.active.style.fontWeight ?: FontWeight.Normal).weight >
                (p.planned.style.fontWeight ?: FontWeight.Normal).weight
        )
        assertEquals(p.activeCellColor, p.active.container)
        assertEquals(p.scheme.surfaceContainerHighest, p.planned.container)
    }

    @Test
    fun `gennemfoerte saet er daempet i lyst tema`() = assertCompletedIsMuted(dark = false)

    @Test
    fun `gennemfoerte saet er daempet i moerkt tema`() = assertCompletedIsMuted(dark = true)

    @Test
    fun `aktiv raekke er staerkere end planned i lyst tema`() = assertActiveBeatsPlanned(dark = false)

    @Test
    fun `aktiv raekke er staerkere end planned i moerkt tema`() = assertActiveBeatsPlanned(dark = true)

    @Test
    fun `foreslaaet vaerdi forbliver daempet i den aktive raekke`() {
        val p = probe(dark = false)
        assertEquals(p.scheme.onSurface.copy(alpha = PlaceholderAlpha), p.placeholderInActiveRow.color)
        assertEquals(p.activeCellColor, p.placeholderInActiveRow.container)
    }
}
