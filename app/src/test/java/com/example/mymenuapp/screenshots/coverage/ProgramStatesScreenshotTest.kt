package com.example.mymenuapp.screenshots.coverage

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.local.ProgramDao.ProgramSummary
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.volume.CyclePlan
import com.example.mymenuapp.domain.volume.Supplier
import com.example.mymenuapp.ui.components.IndustrialSectionCard
import com.example.mymenuapp.ui.screens.training.program.create.CustomProgressionBottomSheet
import com.example.mymenuapp.ui.screens.training.program.create.ExerciseSlotDraft
import com.example.mymenuapp.ui.screens.training.program.create.TrainingProgramListEffect
import com.example.mymenuapp.ui.screens.training.program.create.TrainingProgramListScreen
import com.example.mymenuapp.ui.screens.training.program.create.TrainingProgramListUiState
import com.example.mymenuapp.ui.screens.training.program.create.TrainingProgramListViewModel
import com.example.mymenuapp.ui.screens.training.volume.BlockSyncSummary
import com.example.mymenuapp.ui.screens.training.volume.CycleWeekLine
import com.example.mymenuapp.ui.screens.training.volume.SupplierSetEditorSheet
import com.example.mymenuapp.ui.screens.training.volume.VolumeCockpitEditorHost
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/** Fase 2b g-program: dialoger, ark og menu i lys og mørk. Temaet flippes i samme komposition. */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class ProgramStatesScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private var darkTheme by mutableStateOf(false)

    private val json = Json { ignoreUnknownKeys = true }

    /** Fast dato: recency-teksten skal ikke afhænge af, hvornår testen kører. */
    private val screenDate = LocalDate.of(2026, 10, 29)

    private val programs = listOf(
        ProgramSummary(
            program = ProgramTemplate(
                id = 1L,
                name = "Upper/Lower Bench Specialization",
                isActive = true
            ),
            dayNames = "Upper Heavy, Lower Quad, Upper Hypertrophy, Lower Hams",
            daysCount = 4,
            exerciseCount = 22,
            lastTrainedDate = screenDate
        ),
        ProgramSummary(
            program = ProgramTemplate(
                id = 2L,
                name = "Push Pull Legs Hypertrophy",
                isActive = false
            ),
            dayNames = "Push 1, Pull 1, Legs 1, Push 2, Pull 2, Legs 2",
            daysCount = 6,
            exerciseCount = 30,
            lastTrainedDate = screenDate.minusDays(3)
        )
    )

    private val customSlot = ExerciseSlotDraft(
        id = 202L,
        exerciseId = 2L,
        exerciseName = "Bench Press",
        equipment = "BARBELL",
        sets = "3",
        reps = "6",
        weight = "102.5",
        rpe = "8.0",
        progressionStrategyJson = """{"type":"RpeAuto","targetRpe":8.0,"targetReps":6,"backoffPercentage":0.85,"backoffSetCount":2,"smallestIncrementKg":2.5}""",
        progressionPreset = ProgressionPreset.BLOCK_DEFAULT,
        preferredIncrementKg = 2.5f
    )

    private fun captureBoth(
        name: String,
        interact: () -> Unit = {},
        content: @Composable () -> Unit
    ) {
        darkTheme = false
        compose.setContent {
            IronLogTheme(darkTheme = darkTheme) {
                Surface(color = MaterialTheme.colorScheme.background) { content() }
            }
        }
        compose.waitForIdle()
        interact()
        compose.waitForIdle()
        captureScreenRoboImage("src/test/screenshots/$name-light.png")
        compose.runOnIdle { darkTheme = true }
        compose.waitForIdle()
        captureScreenRoboImage("src/test/screenshots/$name-dark.png")
    }

    private fun listContent(state: TrainingProgramListUiState): @Composable () -> Unit {
        val viewModel = mockk<TrainingProgramListViewModel>(relaxed = true)
        every { viewModel.uiState } returns MutableStateFlow(state)
        every { viewModel.effect } returns emptyFlow<TrainingProgramListEffect>()
        every { viewModel.today } returns screenDate
        return {
            TrainingProgramListScreen(
                onNavigateToProgramBuilder = {},
                onCreateNewProgram = {},
                onStartWorkout = {},
                viewModel = viewModel
            )
        }
    }

    private fun populatedList(
        deleteFor: Long? = null,
        activateFor: Long? = null
    ): @Composable () -> Unit = listContent(
        TrainingProgramListUiState(
            programs = programs,
            isLoading = false,
            showDeleteConfirmForId = deleteFor,
            showActivateConfirmForId = activateFor
        )
    )

    private val accumulationWeek2 = CyclePlan.currentWeekIndex(BlockType.ACCUMULATION, 2)!!

    private fun periodizationLine(
        selectedIndex: Int = accumulationWeek2,
        followsBlock: BlockSyncSummary? = null
    ): @Composable () -> Unit = {
        Box(modifier = Modifier.padding(horizontal = ScreenPadding, vertical = 16.dp)) {
            IndustrialSectionCard(
                title = "Cycle & block",
                titleStyle = MaterialTheme.typography.titleSmall
            ) {
                CycleWeekLine(
                    selectedIndex = selectedIndex,
                    currentIndex = accumulationWeek2,
                    editorHost = object : VolumeCockpitEditorHost {
                        override fun setRestDaysPerRotation(days: Int) {}
                        override fun requestFocusDay(dayId: Long, slotId: Long) {}
                        override fun blockSyncSummary() = followsBlock
                    }
                )
            }
        }
    }

    /** Reps = 12 er den bredeste værdi, der skal kunne læses i værdiboksen ved 2,0. */
    private val customSlotTwelve = customSlot.copy(
        reps = "12",
        progressionStrategyJson = """{"type":"RpeAuto","targetRpe":8.0,"targetReps":12,"backoffPercentage":0.85,"backoffSetCount":2,"smallestIncrementKg":2.5}"""
    )

    private fun customProgression(slot: ExerciseSlotDraft = customSlot): @Composable () -> Unit = {
        CustomProgressionBottomSheet(
            jsonParser = json,
            initialJson = slot.progressionStrategyJson,
            slot = slot,
            dayName = "Push A",
            onDismiss = {},
            onSave = { _, _, _, _ -> }
        )
    }

    @Test
    fun `program list delete confirm`() = captureBoth(
        name = "program-list-delete-confirm",
        content = populatedList(deleteFor = 2L)
    )

    @Test
    fun `program list switch active`() = captureBoth(
        name = "program-list-switch-active",
        content = populatedList(activateFor = 2L)
    )

    @Test
    fun `program list row menu`() = captureBoth(
        name = "program-list-row-menu",
        interact = {
            compose.onNodeWithContentDescription(
                "More options for Push Pull Legs Hypertrophy"
            ).performSemanticsAction(SemanticsActions.OnClick)
        },
        content = populatedList()
    )

    @Test
    fun `program builder periodization edit`() = captureBoth(
        name = "program-builder-periodization-edit",
        content = periodizationLine(
            selectedIndex = CyclePlan.currentWeekIndex(BlockType.INTENSIFICATION, 1)!!
        )
    )

    @Test
    fun `program builder periodization follows block`() = captureBoth(
        name = "program-builder-periodization-follows-block",
        content = periodizationLine(
            followsBlock = BlockSyncSummary(
                syncedCount = 2,
                totalCount = 4,
                dayName = "Push A",
                syncedExerciseNames = listOf("Bench Press", "Overhead Press")
            )
        )
    )

    @Test
    fun `program builder custom progression`() = captureBoth(
        name = "program-builder-custom-progression",
        content = customProgression()
    )

    @Test
    fun `program builder custom progression discard`() = captureBoth(
        name = "program-builder-custom-progression-discard",
        interact = {
            compose.onNodeWithText("7.5").performSemanticsAction(SemanticsActions.OnClick)
            compose.onNodeWithText("Cancel").performSemanticsAction(SemanticsActions.OnClick)
        },
        content = customProgression()
    )

    @Config(sdk = [34], qualifiers = "w360dp-h873dp-440dpi", fontScale = 2.0f)
    @Test
    fun `program builder custom progression 2x`() = captureBoth(
        name = "program-builder-custom-progression-2x",
        content = customProgression(customSlotTwelve)
    )

    @Config(sdk = [34], qualifiers = "w360dp-h873dp-440dpi", fontScale = 2.0f)
    @Test
    fun `custom progression reps value fits the card at 2x`() {
        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    customProgression(customSlotTwelve)()
                }
            }
        }
        compose.waitForIdle()

        val valueNode = compose.onNodeWithText("12", useUnmergedTree = true)
        val layouts = mutableListOf<TextLayoutResult>()
        valueNode.fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult]
            .action!!
            .invoke(layouts)
        val layout = layouts.first()

        val card = compose.onNodeWithText("Reps", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val value = valueNode.getUnclippedBoundsInRoot()
        val minus = compose.onNodeWithContentDescription("Decrease Reps").getUnclippedBoundsInRoot()
        val plus = compose.onNodeWithContentDescription("Increase Reps").getUnclippedBoundsInRoot()

        assertEquals("12 skal stå på én linje", 1, layout.lineCount)
        // Mål den tegnede linje mod den faktiske boks, ikke mod layout-flaget.
        val lineWidth = layout.getLineRight(0) - layout.getLineLeft(0)
        val boxWidthPx = with(compose.density) { value.width.toPx() }
        assertTrue(
            "12 må ikke klippes: linje ${lineWidth}px i boks ${boxWidthPx}px",
            lineWidth <= boxWidthPx + 0.5f
        )
        assertTrue(
            "værdiboksen skal vokse ved 2,0: ${value.width.value}dp",
            value.width.value >= 79.5f
        )
        assertTrue("værdien overlapper minus", value.left >= minus.right - 0.5.dp)
        assertTrue("plus overlapper værdien", plus.left >= value.right - 0.5.dp)
        assertTrue("plus-knappen stikker ud af kortet", plus.right <= card.right + 0.5.dp)
        assertTrue("minus-knappen er under 48dp", minus.width.value >= 47.5f)
        assertTrue("plus-knappen er under 48dp", plus.width.value >= 47.5f)
    }

    @Test
    fun `volume supplier set editor`() = captureBoth(
        name = "volume-supplier-set-editor",
        content = {
            SupplierSetEditorSheet(
                supplier = Supplier(
                    exerciseName = "Bench Press",
                    dayName = "Push A",
                    dayId = 1L,
                    slotId = 1L,
                    countedSets = 4
                ),
                onUpdateSets = {},
                onDismiss = {}
            )
        }
    )
}
