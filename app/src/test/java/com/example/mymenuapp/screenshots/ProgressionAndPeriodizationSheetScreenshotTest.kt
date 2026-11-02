package com.example.mymenuapp.screenshots

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import androidx.compose.ui.unit.height
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.ui.components.IndustrialSectionCard
import com.example.mymenuapp.ui.screens.training.program.create.BlockDefaultPreview
import com.example.mymenuapp.ui.screens.training.program.create.ProgressionStrategySheet
import com.example.mymenuapp.ui.screens.training.volume.BlockSyncSummary
import com.example.mymenuapp.ui.screens.training.volume.CycleWeekLine
import com.example.mymenuapp.ui.screens.training.volume.VolumeCockpitEditorHost
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalRoborazziApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class ProgressionAndPeriodizationSheetScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun capture(name: String, dark: Boolean, content: @Composable () -> Unit) {
        compose.setContent {
            IronLogTheme(darkTheme = dark) { content() }
        }
        compose.waitForIdle()
        captureScreenRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun `progression sheet light`() =
        capture("redesign-progression-sheet-light", dark = false) { ProgressionSample() }

    @Test
    fun `progression sheet dark`() =
        capture("redesign-progression-sheet-dark", dark = true) { ProgressionSample() }

    @Test
    fun `periodization sheet light`() =
        capture("redesign-periodization-sheet-light", dark = false) { PeriodizationSample() }

    @Test
    fun `periodization sheet dark`() =
        capture("redesign-periodization-sheet-dark", dark = true) { PeriodizationSample() }

    @Composable
    private fun ProgressionSample() {
        ProgressionStrategySheet(
            currentPreset = ProgressionPreset.BLOCK_DEFAULT,
            exerciseName = "Bench Press",
            equipment = "Barbell",
            dayName = "Push",
            blockPreview = BlockDefaultPreview(
                blockType = BlockType.ACCUMULATION,
                weekInBlock = 2,
                topSetReps = "8",
                topSetRpe = 7.5f
            ),
            incrementKg = 2.5f,
            onSelectPreset = {},
            onOpenCustom = {},
            onDismiss = {}
        )
    }

    @Composable
    private fun PeriodizationSample() {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Box(modifier = Modifier.padding(horizontal = ScreenPadding, vertical = 16.dp)) {
                IndustrialSectionCard(
                    title = "Cycle & block",
                    titleStyle = MaterialTheme.typography.titleSmall
                ) {
                    CycleWeekLine(
                        selectedIndex = 1,
                        currentIndex = 0,
                        editorHost = SampleHost
                    )
                }
            }
        }
    }

    private object SampleHost : VolumeCockpitEditorHost {
        override fun setRestDaysPerRotation(days: Int) {}
        override fun requestFocusDay(dayId: Long, slotId: Long) {}
        override fun blockSyncSummary() = BlockSyncSummary(
            syncedCount = 1,
            totalCount = 4,
            dayName = "Push",
            syncedExerciseNames = listOf("Bench Press")
        )
    }

    private fun showDoubleProgression(dark: Boolean = false) {
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                ProgressionStrategySheet(
                    currentPreset = ProgressionPreset.DOUBLE_PROGRESSION,
                    exerciseName = "Bench Press",
                    equipment = "Barbell",
                    dayName = "Push",
                    blockPreview = BlockDefaultPreview(
                        blockType = BlockType.ACCUMULATION,
                        weekInBlock = 2,
                        topSetReps = "8",
                        topSetRpe = 7.5f
                    ),
                    incrementKg = 2.5f,
                    minReps = 8,
                    maxReps = 12,
                    onSelectPreset = {},
                    onOpenCustom = {},
                    onDismiss = {}
                )
            }
        }
        // Scroll til Max, så både Min- og Max-kortet er i billedet ved 1,5.
        compose.onNodeWithText("Max reps").performScrollTo()
        compose.waitForIdle()
    }

    /** To kort à 48dp-knapper må ikke overløbe kortet eller skærmen, og værdien må ikke klippes ved 360dp. */
    private fun assertDoubleProgressionPairFits() {
        val buttons = listOf(
            "Decrease Min reps",
            "Increase Min reps",
            "Decrease Max reps",
            "Increase Max reps"
        ).map { compose.onNodeWithContentDescription(it).getUnclippedBoundsInRoot() }

        buttons.forEach {
            assertEquals("knappen skal være 48dp bred", 48f, it.width.value, 0.5f)
            assertEquals("knappen skal være 48dp høj", 48f, it.height.value, 0.5f)
        }
        assertTrue(
            "Min-kortets knapper overlapper Max-kortet",
            buttons[1].bottom <= buttons[2].top
        )
        assertTrue("Max-kortet løber ud over skærmen", buttons[3].right <= 340.dp)

        assertValueFits("8")
        assertValueFits("12")
    }

    private fun assertValueFits(value: String) {
        val node = compose.onNodeWithText(value, useUnmergedTree = true)
        val results = mutableListOf<TextLayoutResult>()
        node.fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult]
            .action!!
            .invoke(results)
        val layout = results.first()

        assertEquals("$value skal stå på én linje", 1, layout.lineCount)
        assertFalse("$value må ikke ombrydes", layout.layoutInput.softWrap)
        // didOverflowWidth måler den tilbudte bredde, ikke den brugte; mål den tegnede linje i stedet.
        val inkWidth = layout.getLineRight(0) - layout.getLineLeft(0)
        assertTrue(
            "$value må ikke klippes: tekst ${inkWidth}px i ${layout.size.width}px",
            inkWidth <= layout.size.width + 0.5f
        )
        assertTrue(
            "værdien skal være mindst 40dp bred, var ${node.getUnclippedBoundsInRoot().width.value}",
            node.getUnclippedBoundsInRoot().width.value >= 40f
        )
    }

    @Config(sdk = [34], qualifiers = "w360dp-h873dp-440dpi", fontScale = 1.5f)
    @Test
    fun `double progression pair fits 360dp at fontScale 1_5`() {
        showDoubleProgression()

        assertDoubleProgressionPairFits()
    }

    @Config(sdk = [34], qualifiers = "w360dp-h873dp-440dpi", fontScale = 2.0f)
    @Test
    fun `double progression pair fits 360dp at fontScale 2_0`() {
        showDoubleProgression()

        assertDoubleProgressionPairFits()
    }

    @Config(sdk = [34], qualifiers = "w360dp-h873dp-440dpi", fontScale = 1.5f)
    @Test
    fun `double progression pair 360 light`() {
        showDoubleProgression(dark = false)

        captureScreenRoboImage("src/test/screenshots/progression-pair-360-light.png")
    }

    @Config(sdk = [34], qualifiers = "w360dp-h873dp-440dpi", fontScale = 1.5f)
    @Test
    fun `double progression pair 360 dark`() {
        showDoubleProgression(dark = true)

        captureScreenRoboImage("src/test/screenshots/progression-pair-360-dark.png")
    }
}
