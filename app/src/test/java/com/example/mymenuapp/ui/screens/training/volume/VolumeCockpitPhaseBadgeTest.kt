package com.example.mymenuapp.ui.screens.training.volume

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.volume.CycleWeek
import com.example.mymenuapp.ui.theme.IronLogTheme
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** #34: fase-badgen er information, ikke et valg — derfor neutrale tokens, aldrig valgt-tilstandens blå. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class VolumeCockpitPhaseBadgeTest {

    @get:Rule
    val compose = createComposeRule()

    private data class Probe(val visual: BlockPhaseBadgeVisual, val scheme: ColorScheme)

    /** Læser de faktiske tokens gennem temaet — samme probe-mønster som `SetRowVisualTest`. */
    private fun probe(dark: Boolean): Probe {
        var result: Probe? = null
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                result = Probe(blockPhaseBadgeVisual(), MaterialTheme.colorScheme)
            }
        }
        compose.waitForIdle()
        return requireNotNull(result)
    }

    private fun assertBadgeIsNeutral(dark: Boolean) {
        val p = probe(dark)
        assertEquals(p.scheme.surfaceContainerHigh, p.visual.container)
        assertEquals(p.scheme.onSurfaceVariant, p.visual.content)
        // Vagten: valgt-tilstandens blå må ikke være badge-fladens indhold.
        assertNotEquals(p.scheme.onPrimaryContainer, p.visual.content)
        assertNotEquals(p.scheme.secondaryContainer, p.visual.container)
    }

    @Test
    fun `phase badge is neutral in light theme`() = assertBadgeIsNeutral(dark = false)

    @Test
    fun `phase badge is neutral in dark theme`() = assertBadgeIsNeutral(dark = true)

    @Test
    fun `peak and deload weeks render the neutral phase badge`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                Column {
                    Dashboard(week(BlockType.PEAK))
                    Dashboard(week(BlockType.DELOAD))
                }
            }
        }
        compose.onAllNodesWithText("Taper").fetchSemanticsNodes().isNotEmpty().let(::assertTrue)
        compose.onAllNodesWithText("Deload").fetchSemanticsNodes().isNotEmpty().let(::assertTrue)
    }

    /** Kilde-vagt: den blå valgt-tilstands-tekst må ikke snige sig ind i panelet igen. */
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

    private fun week(block: BlockType) = CycleWeek(
        index = 0,
        block = block,
        weekInBlock = 1,
        multiplier = 1f,
        baseRpe = 7f
    )

    @Composable
    private fun Dashboard(week: CycleWeek) {
        KpiDashboard(
            week = week,
            delta = null,
            totalPlanned = 12,
            totalTargets = 12,
            hasTargets = true,
            isFirstWeek = true
        )
    }

    private companion object {
        const val PANELS_PATH =
            "app/src/main/java/com/example/mymenuapp/ui/screens/training/volume/VolumeCockpitPanels.kt"
    }
}
