package com.example.mymenuapp.screenshots

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.StarterSplitId
import com.example.mymenuapp.domain.volume.CycleWeek
import com.example.mymenuapp.ui.screens.training.program.create.AddFirstDayButtonTag
import com.example.mymenuapp.ui.screens.training.program.create.BuilderStarterPresetTagPrefix
import com.example.mymenuapp.ui.screens.training.program.create.DayTabsRow
import com.example.mymenuapp.ui.screens.training.program.create.DayTabsRowTag
import com.example.mymenuapp.ui.screens.training.program.create.ExerciseSlotDraft
import com.example.mymenuapp.ui.screens.training.program.create.ProgramBuilderActions
import com.example.mymenuapp.ui.screens.training.program.create.ProgramBuilderContent
import com.example.mymenuapp.ui.screens.training.program.create.ProgramBuilderUiState
import com.example.mymenuapp.ui.screens.training.program.create.ProgramBuilderVolumeCardTag
import com.example.mymenuapp.ui.screens.training.program.create.VolumeRotationCard
import com.example.mymenuapp.ui.screens.training.program.create.VolumeSummary
import com.example.mymenuapp.ui.screens.training.program.create.WorkoutDayDraft
import com.example.mymenuapp.ui.screens.training.program.create.buildVolumeSummary
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import kotlinx.collections.immutable.persistentListOf
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

// Goldens stay date-free: the fixture's "Saved 07:24" is a fixed string, never the clock.
private const val VolumeCardStackTag = "program-builder-volume-card-stack"

@OptIn(ExperimentalRoborazziApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class ProgramBuilderScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val today = LocalDate.of(2026, 10, 29)

    private val populatedState = ProgramBuilderUiState(
        programName = "Upper/Lower Strength",
        days = persistentListOf(
            WorkoutDayDraft(
                id = 1L,
                name = "Lower 1 — Squat",
                exercises = persistentListOf(
                    ExerciseSlotDraft(
                        id = 101L,
                        exerciseId = 1L,
                        exerciseName = "Squat",
                        equipment = "BARBELL",
                        sets = "3",
                        reps = "5",
                        weight = "140",
                        rpe = "8.0",
                        progressionPreset = ProgressionPreset.BLOCK_DEFAULT,
                        preferredIncrementKg = 2.5f,
                        primaryMuscles = listOf(MuscleGroup.QUADS, MuscleGroup.GLUTES)
                    ),
                    ExerciseSlotDraft(
                        id = 102L,
                        exerciseId = 2L,
                        exerciseName = "Bench Press",
                        equipment = "BARBELL",
                        sets = "1",
                        reps = "6",
                        weight = "102.5",
                        rpe = "8.0",
                        progressionStrategyJson = """{"type":"RpeAuto","targetRpe":8.0,"targetReps":6,"backoffPercentage":0.85,"backoffSetCount":2,"smallestIncrementKg":2.5}""",
                        progressionPreset = ProgressionPreset.BLOCK_DEFAULT,
                        preferredIncrementKg = 2.5f,
                        primaryMuscles = listOf(MuscleGroup.CHEST, MuscleGroup.TRICEPS, MuscleGroup.SHOULDERS)
                    ),
                    ExerciseSlotDraft(
                        id = 103L,
                        exerciseId = 3L,
                        exerciseName = "Romanian Deadlift",
                        equipment = "DUMBBELL",
                        sets = "3",
                        reps = "10",
                        weight = "120",
                        rpe = "8.0",
                        progressionPreset = ProgressionPreset.STRAIGHT_SETS,
                        preferredIncrementKg = 2.5f,
                        primaryMuscles = listOf(MuscleGroup.HAMSTRINGS, MuscleGroup.GLUTES)
                    )
                )
            ),
            WorkoutDayDraft(
                id = 2L,
                name = "Upper 1 — Bench",
                exercises = persistentListOf()
            )
        ),
        expandedDayId = 1L,
        originalProgramId = 1L,
        autoSyncTargets = true,
        canSave = true,
        isDirty = false,
        lastSavedText = "Saved 07:24",
        restDaysPerRotation = 3,
        muscleGroupTargetBaselines = mapOf(
            MuscleGroup.QUADS to 12,
            MuscleGroup.GLUTES to 8,
            MuscleGroup.CHEST to 12,
            MuscleGroup.TRICEPS to 6,
            MuscleGroup.SHOULDERS to 8,
            MuscleGroup.HAMSTRINGS to 10
        )
    )

    private val emptyState = ProgramBuilderUiState()

    private val newProgramState = ProgramBuilderUiState(
        programName = "Upper / Lower",
        days = persistentListOf(
            WorkoutDayDraft(id = 1L, name = "Upper A", exercises = persistentListOf()),
            WorkoutDayDraft(id = 2L, name = "Lower A", exercises = persistentListOf())
        ),
        expandedDayId = 1L,
        originalProgramId = null,
        canSave = true,
        isDirty = true,
        restDaysPerRotation = 2
    )

    private fun showBuilder(state: ProgramBuilderUiState, dark: Boolean = false) {
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    ProgramBuilderContent(
                        uiState = state,
                        canUndo = false,
                        deleteConfirmDayId = null,
                        jsonParser = Json { ignoreUnknownKeys = true },
                        snackbarHostState = SnackbarHostState(),
                        today = today,
                        actions = ProgramBuilderActions()
                    )
                }
            }
        }
    }

    private fun capture(name: String, dark: Boolean, state: ProgramBuilderUiState) {
        showBuilder(state, dark)
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    private val dayTabDays = persistentListOf(
        WorkoutDayDraft(id = 1L, name = "Lower 1 — Squat", exercises = persistentListOf()),
        WorkoutDayDraft(id = 2L, name = "Upper 1 — Bench", exercises = persistentListOf()),
        WorkoutDayDraft(id = 3L, name = "Lower 2 — Deadlift", exercises = persistentListOf()),
        WorkoutDayDraft(id = 4L, name = "Upper 2 — Press", exercises = persistentListOf())
    )

    private fun captureDayTabs(name: String, dark: Boolean) {
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    DayTabsRow(
                        days = dayTabDays,
                        selectedDayId = 2L,
                        onSelect = {},
                        onAddDay = {},
                        onReorderDay = { _, _ -> },
                        onRenameDay = { _, _ -> },
                        onToggleRestDay = {},
                        onRequestDeleteDay = {}
                    )
                }
            }
        }
        compose.onNodeWithTag(DayTabsRowTag)
            .captureRoboImage("src/test/screenshots/$name.png")
    }

    private fun captureEditSheet(name: String, dark: Boolean) {
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                var state by androidx.compose.runtime.remember {
                    androidx.compose.runtime.mutableStateOf(populatedState)
                }
                Surface(color = MaterialTheme.colorScheme.background) {
                    ProgramBuilderContent(
                        uiState = state,
                        canUndo = false,
                        deleteConfirmDayId = null,
                        jsonParser = Json { ignoreUnknownKeys = true },
                        snackbarHostState = SnackbarHostState(),
                        today = today,
                        actions = ProgramBuilderActions(
                            onToggleSlotExpanded = { uiKey ->
                                state = state.copy(
                                    expandedSlotUiKey = if (state.expandedSlotUiKey == uiKey) null else uiKey
                                )
                            }
                        )
                    )
                }
            }
        }
        compose.onNodeWithText("Bench Press", substring = true).performScrollTo().performClick()
        compose.waitForIdle()
        captureScreenRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun `program builder light`() =
        capture("program-builder-light", dark = false, state = populatedState)

    @Test
    fun `program builder dark`() =
        capture("program-builder-dark", dark = true, state = populatedState)

    @Test
    fun `program builder empty light`() =
        capture("program-builder-empty-light", dark = false, state = emptyState)

    @Test
    fun `program builder empty dark`() =
        capture("program-builder-empty-dark", dark = true, state = emptyState)

    @Test
    fun `program builder empty state offers a single add day action`() {
        showBuilder(emptyState)
        compose.onAllNodesWithText("Add day").assertCountEquals(1)
    }

    @Test
    fun `program builder empty state exposes Add first day and starter split presets`() {
        var addedDays = 0
        var chosenSplit: StarterSplitId? = null
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    ProgramBuilderContent(
                        uiState = emptyState,
                        canUndo = false,
                        deleteConfirmDayId = null,
                        jsonParser = Json { ignoreUnknownKeys = true },
                        snackbarHostState = SnackbarHostState(),
                        today = today,
                        actions = ProgramBuilderActions(onAddDay = { addedDays++ }),
                        onApplyStarterSplit = { chosenSplit = it }
                    )
                }
            }
        }

        compose.onNodeWithTag(AddFirstDayButtonTag).assertHeightIsAtLeast(48.dp)
        compose.onNodeWithTag("${BuilderStarterPresetTagPrefix}${StarterSplitId.PPL_6D.name}")
            .assertHeightIsAtLeast(48.dp)
        compose.onNodeWithText("Full Body 3d").assertExists()
        compose.onNodeWithText("Upper/Lower 4d").assertExists()

        compose.onNodeWithText("Add first day").performClick()
        compose.onNodeWithText("PPL 6d").performClick()

        assertEquals(1, addedDays)
        assertEquals(StarterSplitId.PPL_6D, chosenSplit)
    }

    @Test
    fun `program builder new program light`() =
        capture("program-builder-new-light", dark = false, state = newProgramState)

    @Test
    fun `program builder new program dark`() =
        capture("program-builder-new-dark", dark = true, state = newProgramState)

    @Test
    fun `program builder edit sheet light`() =
        captureEditSheet("program-builder-edit-sheet-light", dark = false)

    @Test
    fun `program builder edit sheet dark`() =
        captureEditSheet("program-builder-edit-sheet-dark", dark = true)

    /** Tre sæt pr. muskel: QUADS-baseline 7 giver target 4 (bånd 3..5), GLUTES-baseline 8 target 5 (4..6),
     *  så kun Quads er i bånd; baseline 5 og 6 giver target 3 og to i bånd. 0-sæt-muskler tælles ikke (#47). */
    private fun volumeSummary(quadsBaseline: Int, glutesBaseline: Int): VolumeSummary = buildVolumeSummary(
        days = listOf(
            WorkoutDayDraft(
                id = 1L,
                name = "Lower 1",
                exercises = persistentListOf(
                    ExerciseSlotDraft(
                        id = 101L,
                        exerciseId = 1L,
                        exerciseName = "Squat",
                        equipment = "BARBELL",
                        sets = "3",
                        reps = "5",
                        rpe = "9.0",
                        progressionPreset = ProgressionPreset.STRAIGHT_SETS,
                        primaryMuscles = listOf(MuscleGroup.QUADS, MuscleGroup.GLUTES)
                    )
                )
            )
        ),
        rawBaselines = mapOf(MuscleGroup.QUADS to quadsBaseline, MuscleGroup.GLUTES to glutesBaseline),
        hidden = emptySet(),
        restDaysRaw = 3,
        week = CycleWeek(index = 0, block = BlockType.ACCUMULATION, weekInBlock = 1, multiplier = 1.0f, baseRpe = 7.0f)
    )

    private val mixedSummary: VolumeSummary get() = volumeSummary(quadsBaseline = 7, glutesBaseline = 8)
    private val allInBandSummary: VolumeSummary get() = volumeSummary(quadsBaseline = 5, glutesBaseline = 6)

    private fun setVolumeCards(
        summaries: List<VolumeSummary>,
        dark: Boolean = false,
        onOpen: () -> Unit = {}
    ) {
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    Column(
                        modifier = Modifier.padding(vertical = 4.dp).testTag(VolumeCardStackTag),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        summaries.forEach { summary ->
                            VolumeRotationCard(
                                summary = summary,
                                onOpen = onOpen,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    /** Briefens grænse: 360dp bredde og fontScale 1,3 må ikke gøre kortet højere end 96dp. */
    @Config(sdk = [34], qualifiers = "w360dp-h873dp-440dpi", fontScale = 1.3f)
    @Test
    fun `volume card stays within 96dp at 360dp and fontScale 1_3`() {
        setVolumeCards(listOf(mixedSummary))

        val card = compose.onNodeWithTag(ProgramBuilderVolumeCardTag).getUnclippedBoundsInRoot()
        assertTrue("kortet er ${card.height.value}dp, grænsen er 96dp", card.height.value <= 96f)

        // Kun de to muskler med planlagt volumen tælles; de øvrige ledger-rækker har 0 sæt (#47).
        compose.onNodeWithText("1 of 2 in band · 1 needs attention", substring = true, useUnmergedTree = true)
            .assertExists()

        val summaryLine = compose.onNodeWithText("in band", substring = true, useUnmergedTree = true)
        val summaryBounds = summaryLine.getUnclippedBoundsInRoot()
        assertTrue(
            "resuméet må ikke klippes: ${summaryBounds.right} > ${card.right}",
            summaryBounds.right.value <= card.right.value + 0.5f
        )
        // R9:UX-023: kortet er én linje: "Volume: 1 of 2 in band · 1 needs attention ›".
        assertSingleUnclippedLine(summaryLine, "volumen-linjen")

        val muscleRows = compose.onAllNodesWithText("Quads", useUnmergedTree = true).fetchSemanticsNodes()
        assertEquals("muskelbjælker må ikke optræde i builderen", 0, muscleRows.size)
    }

    /** TextLayoutResult er det eneste sted, en autoSize-tekst afslører om den klippes eller ombrydes. */
    private fun assertSingleUnclippedLine(node: SemanticsNodeInteraction, what: String) {
        val layouts = mutableListOf<TextLayoutResult>()
        node.fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!.invoke(layouts)
        val layout = layouts.first()
        assertEquals("$what skal være én linje", 1, layout.lineCount)
        assertFalse("$what flyder ud over kortet", layout.didOverflowWidth)
    }

    /** Samme billede viser begge båndtilstande, så en golden dækker både "alle" og "nogle" i bånd. */
    private fun captureVolumeCards(name: String, dark: Boolean) {
        setVolumeCards(listOf(mixedSummary, allInBandSummary), dark = dark)
        compose.onNodeWithText("2 of 2 in band · all in band", substring = true, useUnmergedTree = true).assertExists()
        compose.onNodeWithTag(VolumeCardStackTag).captureRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun `volume card light`() = captureVolumeCards("program-builder-volume-card-light", dark = false)

    @Test
    fun `volume card dark`() = captureVolumeCards("program-builder-volume-card-dark", dark = true)

    @Test
    fun `volume card keeps the cockpit action on the whole card`() {
        var opened = 0
        setVolumeCards(listOf(mixedSummary), onOpen = { opened++ })

        compose.onNodeWithTag(ProgramBuilderVolumeCardTag).performClick()

        assertEquals("hele kortet skal åbne cockpittet", 1, opened)
    }
    @Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 1.3f)
    @Test
    fun `program builder day tabs large font light`() =
        captureDayTabs("program-builder-day-tabs-large-font-light", dark = false)

    @Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 1.3f)
    @Test
    fun `program builder day tabs large font dark`() =
        captureDayTabs("program-builder-day-tabs-large-font-dark", dark = true)

    @Config(sdk = [34], qualifiers = "w360dp-h873dp-440dpi", fontScale = 2.0f)
    @Test
    fun `program builder header large font light`() =
        capture("program-builder-header-large-font-light", dark = false, state = newProgramState)

    @Config(sdk = [34], qualifiers = "w360dp-h873dp-440dpi", fontScale = 2.0f)
    @Test
    fun `program builder header large font dark`() =
        capture("program-builder-header-large-font-dark", dark = true, state = newProgramState)

    /** Opret-feltet har min. 56dp: ved 2,0 skal det vokse med 22sp-teksten i stedet for at klippe. */
    @Config(sdk = [34], qualifiers = "w360dp-h873dp-440dpi", fontScale = 2.0f)
    @Test
    fun `program builder create name field is not clipped at fontScale 2_0`() {
        showBuilder(newProgramState)

        val field = compose.onNodeWithContentDescription("Program name: Upper / Lower")
        val layouts = mutableListOf<TextLayoutResult>()
        field.fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult]
            .action!!
            .invoke(layouts)
        val layout = layouts.first()
        val fieldHeight = field.getUnclippedBoundsInRoot().height.value
        val textHeight = with(compose.density) { layout.size.height.toDp() }.value

        assertFalse("navnet må ikke klippes lodret", layout.didOverflowHeight)
        assertTrue(
            "navnefeltet (${fieldHeight}dp) er lavere end teksten (${textHeight}dp)",
            fieldHeight >= textHeight
        )
    }
}
