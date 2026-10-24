package com.example.mymenuapp.screenshots

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.ui.screens.training.log.ProgramPeriodization
import com.example.mymenuapp.ui.screens.training.program.create.BlockDefaultPreview
import com.example.mymenuapp.ui.screens.training.program.create.BlockSyncSummary
import com.example.mymenuapp.ui.screens.training.program.create.ProgramPeriodizationSheet
import com.example.mymenuapp.ui.screens.training.program.create.ProgressionStrategySheet
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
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
            onSelectPreset = {},
            onOpenCustom = {},
            onDismiss = {}
        )
    }

    @Composable
    private fun PeriodizationSample() {
        ProgramPeriodizationSheet(
            current = ProgramPeriodization(
                programId = 1L,
                programName = "Push · Pull · Legs",
                blockType = BlockType.ACCUMULATION,
                weekInBlock = 2,
                currentWeek = 2,
                progressionScheme = ""
            ),
            followsBlock = BlockSyncSummary(
                syncedCount = 1,
                totalCount = 4,
                dayName = "Push",
                syncedExerciseNames = listOf("Bench Press")
            ),
            onDismiss = {},
            onSave = { _, _, _ -> }
        )
    }
}
