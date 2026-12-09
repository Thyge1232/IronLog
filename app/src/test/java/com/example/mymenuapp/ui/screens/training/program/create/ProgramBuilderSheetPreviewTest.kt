package com.example.mymenuapp.ui.screens.training.program.create

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.ui.theme.IronLogTheme
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class ProgramBuilderSheetPreviewTest {

    @get:Rule
    val compose = createComposeRule()

    private val json = Json { ignoreUnknownKeys = true }

    private val bench = ExerciseSlotDraft(
        id = 101L,
        exerciseId = 1L,
        exerciseName = "Bench Press",
        equipment = "BARBELL",
        sets = "1",
        reps = "6",
        weight = "102.5",
        rpe = "8.0",
        progressionStrategyJson = """{"type":"RpeAuto","targetRpe":8.0,"targetReps":6,"backoffPercentage":0.85,"backoffSetCount":2,"smallestIncrementKg":2.5}""",
        progressionPreset = ProgressionPreset.BLOCK_DEFAULT
    )

    private fun showCard(
        slot: ExerciseSlotDraft,
        onFetchNextSessionReps: suspend (Long) -> Int? = { null },
        onFetchNextSessionRpe: suspend (Long) -> Float? = { null }
    ) {
        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    ExerciseSlotCard(
                        slot = slot,
                        dayName = "Push A",
                        blockPreview = null,
                        jsonParser = json,
                        dragHandleModifier = null,
                        onCellTap = {},
                        onSwipeStep = { _, _ -> },
                        onUpdatePreset = {},
                        onSetDoubleProgressionRange = { _, _ -> },
                        onSaveCustom = { _, _, _, _ -> },
                        onRemove = {},
                        onSaveNotes = {},
                        onFetchHistoryNotes = { emptyList() },
                        today = LocalDate.of(2026, 10, 29),
                        onFetchNextSessionReps = onFetchNextSessionReps,
                        onFetchNextSessionRpe = onFetchNextSessionRpe
                    )
                }
            }
        }
    }

    private fun openEditSheet(
        slot: ExerciseSlotDraft,
        onFetchNextSessionReps: suspend (Long) -> Int? = { null },
        onFetchNextSessionRpe: suspend (Long) -> Float? = { null }
    ) {
        showCard(slot, onFetchNextSessionReps, onFetchNextSessionRpe)
        compose.onNodeWithText("Bench Press", substring = true).performClick()
        compose.waitForIdle()
    }

    // R8:LOGIC-007 (duplikat af R7:LOGIC-009): procentlinjen følger strategiens mindste trin.
    @Test
    fun `slot edit previews the log with the strategy back-off weight`() {
        openEditSheet(bench)

        compose.onNodeWithText("What the log will show").assertExists()
        compose.onNodeWithText("1 × 6 · 102.5 kg @8").assertExists()
        compose.onNodeWithText("2 × 6 · 85 kg @7").assertExists()
        compose.onNodeWithText("85% of 102.5 kg = 87.1 → 85 kg").assertExists()
    }

    @Test
    fun `slot edit previews the reps the log will start the next session with`() {
        openEditSheet(bench, onFetchNextSessionReps = { 8 })

        // R9:UX-039: feltet bærer overleveringen, så det ikke står som et tredje rep-tal.
        compose.onNodeWithText("6→8", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("1 × 8 · 102.5 kg @8").assertExists()
    }

    @Test
    fun `slot edit keeps the slot reps when there is no history`() {
        openEditSheet(bench, onFetchNextSessionReps = { null })

        compose.onNodeWithText("1 × 6 · 102.5 kg @8").assertExists()
    }

    // R7:LOGIC-009: Sets-cellen beskriver slottets reps; kun top-sæt-previewen må bruge næste pas.
    @Test
    fun `slot edit shows next-session reps and rpe in top set while Sets keeps the slot reps`() {
        openEditSheet(bench, onFetchNextSessionReps = { 8 }, onFetchNextSessionRpe = { 9.0f })

        compose.onNodeWithText("1 × 6 + 2 back-off", useUnmergedTree = true).assertExists()
        compose.onAllNodesWithText("1 × 8 + 2 back-off", useUnmergedTree = true).assertCountEquals(0)
        compose.onNodeWithText("1 × 8 · 102.5 kg @9").assertExists()
        compose.onNodeWithText("From last session").assertExists()
        compose.onNodeWithText("Sets follow the block", substring = true).assertExists()
    }

    @Test
    fun `slot edit has no source label without history`() {
        openEditSheet(bench)

        compose.onAllNodesWithText("From last session").assertCountEquals(0)
    }

    @Test
    fun `slot edit asks for the next-session reps once per opening`() {
        var calls = 0
        openEditSheet(bench, onFetchNextSessionReps = { calls++; 8 })

        assertEquals(1, calls)
    }

    // R7:UX-006: numpadden lukkes af Done, og arket feltet blev åbnet fra, skal tilbage.
    @Test
    fun `closing the numpad returns to the slot edit sheet`() {
        var active by mutableStateOf(false)
        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    ExerciseSlotCard(
                        slot = bench,
                        dayName = "Push A",
                        blockPreview = null,
                        jsonParser = json,
                        dragHandleModifier = null,
                        onCellTap = { active = true },
                        onSwipeStep = { _, _ -> },
                        onUpdatePreset = {},
                        onSetDoubleProgressionRange = { _, _ -> },
                        onSaveCustom = { _, _, _, _ -> },
                        onRemove = {},
                        onSaveNotes = {},
                        onFetchHistoryNotes = { emptyList() },
                        today = LocalDate.of(2026, 10, 29),
                        isActive = active
                    )
                }
            }
        }

        compose.onNodeWithText("Bench Press", substring = true).performClick()
        compose.onNodeWithText("Reps").performClick()
        compose.waitForIdle()
        compose.onAllNodesWithText("What the log will show", useUnmergedTree = true).assertCountEquals(0)

        active = false
        compose.waitForIdle()

        compose.onNodeWithText("What the log will show").assertExists()
    }

    // R7:UX-006: numpadden kan gå videre til en anden øvelse; det må ikke åbne det gamle ark bag den.
    @Test
    fun `moving the numpad to another exercise does not reopen the old sheet`() {
        var active by mutableStateOf(false)
        var numpadOpen by mutableStateOf(false)
        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    ExerciseSlotCard(
                        slot = bench,
                        dayName = "Push A",
                        blockPreview = null,
                        jsonParser = json,
                        dragHandleModifier = null,
                        onCellTap = { active = true; numpadOpen = true },
                        onSwipeStep = { _, _ -> },
                        onUpdatePreset = {},
                        onSetDoubleProgressionRange = { _, _ -> },
                        onSaveCustom = { _, _, _, _ -> },
                        onRemove = {},
                        onSaveNotes = {},
                        onFetchHistoryNotes = { emptyList() },
                        today = LocalDate.of(2026, 10, 29),
                        isActive = active,
                        isNumpadOpen = numpadOpen
                    )
                }
            }
        }

        compose.onNodeWithText("Bench Press", substring = true).performClick()
        compose.onNodeWithText("Reps").performClick()
        compose.waitForIdle()
        compose.onAllNodesWithText("What the log will show", useUnmergedTree = true).assertCountEquals(0)

        active = false                        // numpadden står nu på en anden øvelse
        compose.waitForIdle()
        compose.onAllNodesWithText("What the log will show", useUnmergedTree = true).assertCountEquals(0)

        numpadOpen = false                    // Done på den anden øvelse
        compose.waitForIdle()
        compose.onAllNodesWithText("What the log will show", useUnmergedTree = true).assertCountEquals(0)
    }

    @Test
    fun `the sheet shows the Block sync chip`() {
        openEditSheet(bench)

        // Kortets tag + arkets Progression-række.
        compose.onAllNodesWithText("Block sync", useUnmergedTree = true).assertCountEquals(2)
    }

    @Test
    fun `the Block sync chip is gone at Manual`() {
        openEditSheet(
            bench.copy(
                progressionPreset = ProgressionPreset.NONE,
                progressionStrategyJson = null
            )
        )

        compose.onAllNodesWithText("Block sync", useUnmergedTree = true).assertCountEquals(0)
        assertTrue(
            "arket skal vise Manual",
            compose.onAllNodesWithText("Manual", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        )
        // Uden back-offs er der ingen flade at fylde: ingen tom "Back-offs"-linje (tavlen viser den kun med strategi).
        compose.onAllNodesWithText("What the log will show", useUnmergedTree = true).assertCountEquals(0)
        compose.onAllNodesWithText("Back-offs", useUnmergedTree = true).assertCountEquals(0)
    }

    private fun showCustomSheet(dayName: String?) {
        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    CustomProgressionBottomSheet(
                        jsonParser = json,
                        initialJson = bench.progressionStrategyJson,
                        slot = bench,
                        dayName = dayName,
                        onDismiss = {},
                        onSave = { _, _, _, _ -> }
                    )
                }
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun `custom progression subtitle names the day and preview explains the back-off weight`() {
        showCustomSheet(dayName = "Push A")

        compose.onNodeWithText("Bench Press · Push A", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("independent of the block", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("2 × 6 · 85 kg @7", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("85% of 102.5 kg = 87.1 → 85 kg", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `custom progression subtitle without a day names only the exercise`() {
        showCustomSheet(dayName = null)

        compose.onNodeWithText("Bench Press", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `custom progression discard dialog says unsaved instead of uncommitted`() {
        showCustomSheet(dayName = "Push A")

        compose.onNodeWithText("7.5").performClick()
        compose.onNodeWithText("Cancel").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Discard unsaved custom progression settings?").assertExists()
        compose.onAllNodesWithText("uncommitted", substring = true).assertCountEquals(0)
    }

    @Test
    fun `progression sheet collapses block preview when another preset is selected`() {
        var preset by mutableStateOf(ProgressionPreset.BLOCK_DEFAULT)
        val preview = BlockDefaultPreview(
            blockType = BlockType.ACCUMULATION,
            weekInBlock = 1,
            topSetReps = "6",
            topSetRpe = 7.0f
        )
        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    ProgressionStrategySheet(
                        currentPreset = preset,
                        exerciseName = "Bench Press",
                        onSelectPreset = { preset = it },
                        onOpenCustom = {},
                        onDismiss = {},
                        blockPreview = preview,
                        incrementKg = 2.5f
                    )
                }
            }
        }

        compose.onNodeWithText("This week", useUnmergedTree = true).assertExists()

        preset = ProgressionPreset.STRAIGHT_SETS
        compose.waitForIdle()

        compose.onAllNodesWithText("This week", useUnmergedTree = true).assertCountEquals(0)
    }

    @Test
    fun `progression sheet shows tappable increment chip with 1_25 2_5 and 5 kg options`() {
        var chosenIncrement: Float? = null
        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    ProgressionStrategySheet(
                        currentPreset = ProgressionPreset.STRAIGHT_SETS,
                        exerciseName = "Bench Press",
                        onSelectPreset = {},
                        onOpenCustom = {},
                        onDismiss = {},
                        incrementKg = 2.5f,
                        onSelectIncrement = { chosenIncrement = it }
                    )
                }
            }
        }

        compose.onNodeWithText("Increment +2.5 kg").performScrollTo().performClick()
        compose.waitForIdle()

        compose.onNodeWithText("+1.25 kg").assertExists()
        compose.onNodeWithText("+5 kg").assertExists()
        compose.onNodeWithText("+1.25 kg").performClick()
        compose.waitForIdle()

        assertEquals(1.25f, chosenIncrement ?: 0f, 0.001f)
    }
}
