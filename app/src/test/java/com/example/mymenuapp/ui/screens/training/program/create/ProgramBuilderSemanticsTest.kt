package com.example.mymenuapp.ui.screens.training.program.create

import android.app.Application
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.volume.CyclePlan
import com.example.mymenuapp.ui.screens.training.volume.BlockSyncSummary
import com.example.mymenuapp.ui.screens.training.volume.CycleWeekLine
import com.example.mymenuapp.ui.screens.training.volume.SetAsCurrentTag
import com.example.mymenuapp.ui.screens.training.volume.VolumeCockpitEditorHost
import com.example.mymenuapp.ui.theme.IronLogTheme
import kotlinx.collections.immutable.persistentListOf
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", application = Application::class)
class ProgramBuilderSemanticsTest {

    @get:Rule
    val compose = createComposeRule()

    private val testToday = LocalDate.of(2026, 10, 29)

    private val testState = ProgramBuilderUiState(
        programName = "A1 Test Program",
        days = persistentListOf(
            WorkoutDayDraft(
                id = 1L,
                name = "Day 1",
                exercises = persistentListOf(
                    ExerciseSlotDraft(
                        id = 101L,
                        exerciseId = 1L,
                        exerciseName = "Squat",
                        sets = "3",
                        reps = "5",
                        weight = "140",
                        rpe = "8.0",
                        progressionPreset = ProgressionPreset.BLOCK_DEFAULT,
                        preferredIncrementKg = 2.5f,
                        primaryMuscles = listOf(MuscleGroup.QUADS)
                    ),
                    ExerciseSlotDraft(
                        id = 102L,
                        exerciseId = 2L,
                        exerciseName = "Bench Press",
                        sets = "3",
                        reps = "8",
                        weight = "100",
                        rpe = "7.5",
                        progressionPreset = ProgressionPreset.HIT_STANDARD,
                        preferredIncrementKg = 2.5f,
                        primaryMuscles = listOf(MuscleGroup.CHEST)
                    ),
                    ExerciseSlotDraft(
                        id = 103L,
                        exerciseId = 3L,
                        exerciseName = "Deadlift",
                        sets = "3",
                        reps = "5",
                        weight = "180",
                        rpe = "8.5",
                        progressionPreset = ProgressionPreset.STRAIGHT_SETS,
                        preferredIncrementKg = 2.5f,
                        primaryMuscles = listOf(MuscleGroup.HAMSTRINGS)
                    )
                )
            ),
            WorkoutDayDraft(
                id = 2L,
                name = "Day 2",
                exercises = persistentListOf()
            )
        ),
        expandedDayId = 1L
    )

    @Test
    fun `volume card title has heading semantics`() {
        compose.setContent {
            IronLogTheme {
                ProgramBuilderContent(
                    uiState = testState,
                    canUndo = false,
                    deleteConfirmDayId = null,
                    jsonParser = Json { ignoreUnknownKeys = true },
                    snackbarHostState = SnackbarHostState(),
                    today = testToday,
                    actions = ProgramBuilderActions()
                )
            }
        }

        val headingNodes = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        val count = headingNodes.fetchSemanticsNodes().size
        assertTrue("Der skal findes mindst én node med Heading-semantik (volume-kortet)", count >= 1)
        compose.onNode(hasText("Volume", substring = true) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
            .assertExists()
    }

    @Test
    fun `day tab selects the tapped day`() {
        var toggledDay: Long? = null

        compose.setContent {
            IronLogTheme {
                ProgramBuilderContent(
                    uiState = testState,
                    canUndo = false,
                    deleteConfirmDayId = null,
                    jsonParser = Json { ignoreUnknownKeys = true },
                    snackbarHostState = SnackbarHostState(),
                    today = testToday,
                    actions = ProgramBuilderActions(
                        onToggleDayExpanded = { dayId -> toggledDay = dayId }
                    )
                )
            }
        }

        compose.onNodeWithText("Day 2").performClick()

        assertEquals(2L, toggledDay)
    }

    @Test
    fun `exercise card expands inline`() {
        compose.setContent {
            IronLogTheme {
                var state by androidx.compose.runtime.remember {
                    androidx.compose.runtime.mutableStateOf(testState)
                }
                ProgramBuilderContent(
                    uiState = state,
                    canUndo = false,
                    deleteConfirmDayId = null,
                    jsonParser = Json { ignoreUnknownKeys = true },
                    snackbarHostState = SnackbarHostState(),
                    today = testToday,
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

        compose.onNodeWithText("Squat", substring = true).performClick()

        compose.onNodeWithText("Notes").assertExists()
    }

    @Test
    fun `preset tag opens the progression strategy sheet`() {
        compose.setContent {
            IronLogTheme {
                ProgramBuilderContent(
                    uiState = testState,
                    canUndo = false,
                    deleteConfirmDayId = null,
                    jsonParser = Json { ignoreUnknownKeys = true },
                    snackbarHostState = SnackbarHostState(),
                    today = testToday,
                    actions = ProgramBuilderActions()
                )
            }
        }

        compose.onNodeWithText("Block sync").performClick()

        compose.onNode(hasText("Progression") and SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)).assertExists()
    }

    @Test
    fun `exercise rows expose reorder accessibility actions and invoke callbacks`() {
        var reorderedExercise: Pair<Long, Long>? = null

        compose.setContent {
            IronLogTheme {
                ProgramBuilderContent(
                    uiState = testState,
                    canUndo = false,
                    deleteConfirmDayId = null,
                    jsonParser = Json { ignoreUnknownKeys = true },
                    snackbarHostState = SnackbarHostState(),
                    today = testToday,
                    actions = ProgramBuilderActions(
                        onReorderExercise = { fromId, toId ->
                            reorderedExercise = Pair(fromId, toId)
                        }
                    )
                )
            }
        }

        val customActionNodes = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions))
            .fetchSemanticsNodes()

        // Filtrer noder der har øvelses-actions
        val squatActions = customActionNodes
            .mapNotNull { it.config.getOrNull(SemanticsActions.CustomActions) }
            .firstOrNull { actions -> actions.any { it.label.contains("Squat") } }

        assertNotNull("Squat række skal have custom actions", squatActions)
        assertEquals("Første øvelse må kun have 'down' action", listOf("Move Squat down"), squatActions!!.map { it.label })

        // Udfør action
        val squatDown = squatActions.first()
        val result = squatDown.action()
        assertTrue("Action skal returnere true", result)
        assertEquals("onReorderExercise skal kaldes med (101L, 102L)", Pair(101L, 102L), reorderedExercise)

        // Midterste øvelse: Bench Press har både op og ned
        val benchActions = customActionNodes
            .mapNotNull { it.config.getOrNull(SemanticsActions.CustomActions) }
            .firstOrNull { actions -> actions.any { it.label.contains("Bench Press") } }

        assertNotNull("Bench Press række skal have custom actions", benchActions)
        assertEquals(
            "Midterste øvelse skal have både up og down actions",
            listOf("Move Bench Press up", "Move Bench Press down"),
            benchActions!!.map { it.label }
        )

        // Sidste øvelse: Deadlift må kun have op
        val deadliftActions = customActionNodes
            .mapNotNull { it.config.getOrNull(SemanticsActions.CustomActions) }
            .firstOrNull { actions -> actions.any { it.label.contains("Deadlift") } }

        assertNotNull("Deadlift række skal have custom actions", deadliftActions)
        assertEquals("Sidste øvelse må kun have 'up' action", listOf("Move Deadlift up"), deadliftActions!!.map { it.label })
    }

    @Test
    fun `day headers expose reorder accessibility actions and invoke callbacks`() {
        var reorderedDay: Pair<Long, Long>? = null

        compose.setContent {
            IronLogTheme {
                ProgramBuilderContent(
                    uiState = testState,
                    canUndo = false,
                    deleteConfirmDayId = null,
                    jsonParser = Json { ignoreUnknownKeys = true },
                    snackbarHostState = SnackbarHostState(),
                    today = testToday,
                    actions = ProgramBuilderActions(
                        onReorderDay = { fromId, toId ->
                            reorderedDay = Pair(fromId, toId)
                        }
                    )
                )
            }
        }

        val customActionNodes = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions))
            .fetchSemanticsNodes()

        val day1Actions = customActionNodes
            .mapNotNull { it.config.getOrNull(SemanticsActions.CustomActions) }
            .firstOrNull { actions -> actions.any { it.label.contains("Day 1") } }

        assertNotNull("Day 1 skal have custom actions", day1Actions)
        assertEquals("Første dag må kun have 'right' action", listOf("Move Day 1 right"), day1Actions!!.map { it.label })

        val day1Right = day1Actions.first()
        val result = day1Right.action()
        assertTrue("Action skal returnere true", result)
        assertEquals("onReorderDay skal kaldes med (1L, 2L)", Pair(1L, 2L), reorderedDay)

        val day2Actions = customActionNodes
            .mapNotNull { it.config.getOrNull(SemanticsActions.CustomActions) }
            .firstOrNull { actions -> actions.any { it.label.contains("Day 2") } }

        assertNotNull("Day 2 skal have custom actions", day2Actions)
        assertEquals("Sidste dag må kun have 'left' action", listOf("Move Day 2 left"), day2Actions!!.map { it.label })
    }

    @Test
    fun `day actions are reachable from a visible overflow menu`() {
        compose.setContent {
            IronLogTheme {
                ProgramBuilderContent(
                    uiState = testState,
                    canUndo = false,
                    deleteConfirmDayId = null,
                    jsonParser = Json { ignoreUnknownKeys = true },
                    snackbarHostState = SnackbarHostState(),
                    today = testToday,
                    actions = ProgramBuilderActions()
                )
            }
        }

        compose.onNodeWithTag(DayTabsMenuTag).performClick()

        compose.onNodeWithText("Rename day").assertExists()
    }

    @Test
    fun `the header shows the save status instead of a save button`() {
        // #76: the FAB went away; autosave reports itself in the header.
        compose.setContent {
            IronLogTheme {
                ProgramBuilderContent(
                    uiState = testState.copy(originalProgramId = 1L, lastSavedText = "Saved 07:24"),
                    canUndo = false,
                    deleteConfirmDayId = null,
                    jsonParser = Json { ignoreUnknownKeys = true },
                    snackbarHostState = SnackbarHostState(),
                    today = testToday,
                    actions = ProgramBuilderActions()
                )
            }
        }

        compose.onNodeWithText("Saved 07:24")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
        compose.onAllNodesWithText("Save program").assertCountEquals(0)
    }

    @Test
    fun `an empty name shows the Untitled program placeholder`() {
        compose.setContent {
            IronLogTheme {
                ProgramBuilderContent(
                    uiState = testState.copy(programName = ""),
                    canUndo = false,
                    deleteConfirmDayId = null,
                    jsonParser = Json { ignoreUnknownKeys = true },
                    snackbarHostState = SnackbarHostState(),
                    today = testToday,
                    actions = ProgramBuilderActions()
                )
            }
        }

        compose.onNodeWithText("Untitled program").assertExists()
    }

    @Test
    fun `Make active shows for an inactive saved program and calls back`() {
        var activated = 0
        compose.setContent {
            IronLogTheme {
                ProgramBuilderContent(
                    uiState = testState.copy(originalProgramId = 1L, originalIsActive = false),
                    canUndo = false,
                    deleteConfirmDayId = null,
                    jsonParser = Json { ignoreUnknownKeys = true },
                    snackbarHostState = SnackbarHostState(),
                    today = testToday,
                    actions = ProgramBuilderActions(onActivateProgram = { activated++ })
                )
            }
        }

        compose.onNodeWithText("Make active").performClick()
        assertEquals(1, activated)
    }

    @Test
    fun `Make active is hidden for the active program`() {
        compose.setContent {
            IronLogTheme {
                ProgramBuilderContent(
                    uiState = testState.copy(originalProgramId = 1L, originalIsActive = true),
                    canUndo = false,
                    deleteConfirmDayId = null,
                    jsonParser = Json { ignoreUnknownKeys = true },
                    snackbarHostState = SnackbarHostState(),
                    today = testToday,
                    actions = ProgramBuilderActions()
                )
            }
        }

        compose.onAllNodesWithText("Make active").assertCountEquals(0)
    }

    @Test
    fun `the RPE question is shown over the builder`() {
        compose.setContent {
            IronLogTheme {
                ProgramBuilderContent(
                    uiState = testState,
                    canUndo = false,
                    deleteConfirmDayId = null,
                    jsonParser = Json { ignoreUnknownKeys = true },
                    snackbarHostState = SnackbarHostState(),
                    today = testToday,
                    actions = ProgramBuilderActions(),
                    pendingRpeCustom = PendingRpeCustom(1L, 101L, opensInput = true)
                )
            }
        }

        compose.onNodeWithText("Use a custom RPE?").assertExists()
        compose.onNodeWithText("Custom RPE").assertExists()
    }

    private class RecordingHost(
        private val summary: BlockSyncSummary? = null
    ) : VolumeCockpitEditorHost {
        val weekIndexes = mutableListOf<Int>()
        override fun setRestDaysPerRotation(days: Int) {}
        override fun requestFocusDay(dayId: Long, slotId: Long) {}
        override fun setProgramWeekIndex(cycleIndex: Int) { weekIndexes += cycleIndex }
        override fun blockSyncSummary(): BlockSyncSummary? = summary
    }

    private fun showWeekLine(selected: Int, current: Int?, host: VolumeCockpitEditorHost?) {
        compose.setContent {
            IronLogTheme {
                CycleWeekLine(selectedIndex = selected, currentIndex = current, editorHost = host)
            }
        }
    }

    @Test
    fun `cycle week line folds the selected week into one line`() {
        val accWeek2 = CyclePlan.currentWeekIndex(BlockType.ACCUMULATION, 2)!!
        showWeekLine(selected = accWeek2, current = accWeek2, host = RecordingHost())

        compose.onNodeWithText("Volume +25% · RPE 7.5 · 2 back-offs at 85%").assertExists()
        compose.onAllNodesWithText("Volume target").assertCountEquals(0)
        compose.onNodeWithText("Now:", substring = true).assertDoesNotExist()
        compose.onNodeWithTag(SetAsCurrentTag).assertDoesNotExist()
    }

    @Test
    fun `deload line drops the back-off part instead of showing a dash`() {
        val deload = CyclePlan.currentWeekIndex(BlockType.DELOAD, 1)!!
        showWeekLine(selected = deload, current = 0, host = null)

        compose.onNodeWithText("Volume −50% · RPE 6.5").assertExists()
        compose.onNodeWithText("—", substring = true).assertDoesNotExist()
    }

    @Test
    fun `set as current writes the inspected week when it differs from the program week`() {
        val host = RecordingHost()
        val current = CyclePlan.currentWeekIndex(BlockType.ACCUMULATION, 1)!!
        val selected = CyclePlan.currentWeekIndex(BlockType.INTENSIFICATION, 2)!!
        showWeekLine(selected = selected, current = current, host = host)

        compose.onNodeWithText("Set as current").performClick()

        assertEquals(listOf(selected), host.weekIndexes)
    }

    @Test
    fun `set as current is hidden without a builder host`() {
        val selected = CyclePlan.currentWeekIndex(BlockType.PEAK, 1)!!
        showWeekLine(selected = selected, current = 0, host = null)

        compose.onNodeWithText("Volume ", substring = true).assertExists()
        compose.onNodeWithTag(SetAsCurrentTag).assertDoesNotExist()
        compose.onNodeWithText("Only Block sync exercises change", substring = true).assertDoesNotExist()
    }

    @Test
    fun `set as current is hidden when the program has no current week`() {
        showWeekLine(selected = 3, current = null, host = RecordingHost())

        compose.onNodeWithTag(SetAsCurrentTag).assertDoesNotExist()
    }

    @Test
    fun `block sync summary stays under the line with a builder host`() {
        val host = RecordingHost(BlockSyncSummary(1, 4, "Push", listOf("Bench Press")))
        showWeekLine(selected = 0, current = 0, host = host)

        compose.onNodeWithText(
            "Only Block sync exercises change: 1 of 4 exercises on Push (Bench Press).",
            substring = true
        ).assertExists()
    }

    @Test
    fun `builder header has no periodization chip`() {
        compose.setContent {
            IronLogTheme {
                ProgramBuilderContent(
                    uiState = testState,
                    canUndo = false,
                    deleteConfirmDayId = null,
                    jsonParser = Json { ignoreUnknownKeys = true },
                    snackbarHostState = SnackbarHostState(),
                    today = testToday,
                    actions = ProgramBuilderActions()
                )
            }
        }

        assertTrue(compose.onAllNodesWithText("Programs").fetchSemanticsNodes().isNotEmpty())
        compose.onNodeWithTag("program-builder-periodization-chip").assertDoesNotExist()
        compose.onNodeWithText(" · week ", substring = true).assertDoesNotExist()
    }
}
