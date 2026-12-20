package com.example.ironlog.ui.screens.training.program.create

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.ironlog.data.models.MuscleGroup
import com.example.ironlog.domain.ProgressionPreset
import com.example.ironlog.ui.theme.IronLogTheme
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

// Handle, title/subtitle and preset chip share one vertical axis with even spacing.
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
// Native graphics measures real text; without it labels are 0 dp wide and the chip pads to 48 dp.
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ProgramBuilderExerciseCardTest {

    @get:Rule
    val compose = createComposeRule()

    private val slot = ExerciseSlotDraft(
        id = 101L,
        exerciseId = 1L,
        exerciseName = "Squat",
        equipment = "BARBELL",
        sets = "3",
        reps = "5",
        weight = "140",
        rpe = "8.0",
        progressionPreset = ProgressionPreset.BLOCK_DEFAULT,
        primaryMuscles = listOf(MuscleGroup.QUADS)
    )

    private fun showCard(
        cardSlot: ExerciseSlotDraft = slot,
        restSeconds: Int? = null,
        defaultRestSeconds: Int = 180,
        onRemove: () -> Unit = {},
        onReplace: () -> Unit = {},
        onSetRestSeconds: (Int) -> Unit = {}
    ) {
        compose.setContent {
            IronLogTheme {
                var expanded by remember { mutableStateOf(false) }
                Surface(color = MaterialTheme.colorScheme.background) {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        Box(Modifier.testTag("card")) {
                            ExerciseSlotCard(
                                slot = cardSlot,
                                dayName = "Lower 1",
                                blockPreview = null,
                                jsonParser = Json { ignoreUnknownKeys = true },
                                dragHandleModifier = null,
                                onCellTap = {},
                                onSwipeStep = { _, _ -> },
                                onUpdatePreset = {},
                                onSetDoubleProgressionRange = { _, _ -> },
                                onSaveCustom = { _, _, _, _ -> },
                                onRemove = onRemove,
                                onSaveNotes = {},
                                onFetchHistoryNotes = { emptyList() },
                                today = LocalDate.of(2026, 10, 29),
                                restSeconds = restSeconds,
                                defaultRestSeconds = defaultRestSeconds,
                                onReplace = onReplace,
                                onSetRestSeconds = onSetRestSeconds,
                                isExpanded = expanded,
                                onToggleExpand = { expanded = !expanded }
                            )
                        }
                    }
                }
            }
        }
    }

    @Test
    fun `handle title subtitle and preset chip share one vertical axis`() {
        showCard()

        val card = compose.onNodeWithTag("card", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val handle = compose.onNodeWithContentDescription("Reorder Squat", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        val title = compose.onNodeWithText("Squat \u00B7\u00A0Barbell", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val subtitle = compose.onNodeWithText("3 × 5", substring = true, useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        val chip = compose.onNode(hasText("Block sync") and hasClickAction())
            .getUnclippedBoundsInRoot()

        val textCenter = (title.top.value + subtitle.bottom.value) / 2f
        assertEquals("håndtaget skal dele akse med teksten", textCenter, handle.centerY(), 0.5f)
        assertEquals("chippen skal dele akse med teksten", textCenter, chip.centerY(), 0.5f)
        assertTrue("chippen må ikke stå over titlen", chip.centerY() >= title.centerY())
        val chipCenter = chip.centerY()
        assertTrue("chippen skal stå centreret i kortet", card.centerY() in (chipCenter - 0.5f)..(chipCenter + 0.5f))

        val above = title.top.value - card.top.value
        val below = card.bottom.value - subtitle.bottom.value
        assertEquals("der skal være lige meget luft over og under teksten", above, below, 0.5f)
        assertEquals(
            "håndtaget skal have lige meget luft over og under sig",
            handle.top.value - card.top.value,
            card.bottom.value - handle.bottom.value,
            0.5f
        )
        assertEquals(
            "chippen skal have lige meget luft over og under sig",
            chip.top.value - card.top.value,
            card.bottom.value - chip.bottom.value,
            0.5f
        )
    }

    @Test
    fun `the preset chip keeps clear of the card edge and the title`() {
        showCard()

        val card = compose.onNodeWithTag("card", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val title = compose.onNodeWithText("Squat \u00B7\u00A0Barbell", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val chip = compose.onNode(hasText("Block sync") and hasClickAction())
            .getUnclippedBoundsInRoot()

        assertEquals("chippen skal have 16dp luft til højre kant", 16f, card.right.value - chip.right.value, 0.5f)
        assertTrue(
            "chippen skal have mindst 4dp luft til over- og underkant",
            chip.top.value - card.top.value >= 4f && card.bottom.value - chip.bottom.value >= 4f
        )
        assertTrue("chippen må ikke røre titlen", chip.left.value - title.right.value >= 8f)
        assertOnGrid(card.right.value - chip.right.value, "luften til højre kant")
        assertOnGrid(chip.top.value - card.top.value, "luften over chippen")
    }

    @Test
    fun `a legacy strategy json still shows the back-off prescription`() {
        val legacy = """{"targetRpe":8.0,"targetReps":5,"backoffPercentage":0.85,""" +
            """"backoffSetCount":2,"smallestIncrementKg":2.5}"""
        showCard(slot.copy(progressionStrategyJson = legacy))

        compose.onNodeWithText("1 × 5 + 2 back-off", substring = true).assertExists()
    }

    // Equipment belongs to the title, so kg (what the user looks for) comes before RPE on the instruction line.
    @Test
    fun `equipment shares the title line and the load comes before the rpe`() {
        showCard()

        compose.onNodeWithText("Squat \u00B7\u00A0Barbell", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("3 × 5 · 140 kg @8", useUnmergedTree = true).assertExists()
    }

    // Delete happens immediately from the header icon with a 48dp touch target; no bottom CTA.
    @Test
    fun `removing an exercise from the expanded card takes effect without a confirmation`() {
        var removed = 0
        showCard(onRemove = { removed++ })

        compose.onNode(hasText("Squat \u00B7\u00A0Barbell", substring = true) and hasClickAction()).performClick()
        compose.waitForIdle()

        val removeNode = compose.onNodeWithText("Remove from day")
        val removeBounds = removeNode.getUnclippedBoundsInRoot()
        assertTrue(
            "Remove-knappen skal have mindst 48dp touch target",
            (removeBounds.bottom.value - removeBounds.top.value) >= 48f
        )
        val progressionBottom = compose.onNodeWithText("Progression", useUnmergedTree = true)
            .getUnclippedBoundsInRoot().bottom.value
        assertTrue("Remove-knappen skal sidde i bunden under Progression", removeBounds.top.value >= progressionBottom)

        removeNode.performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Delete exercise?").assertDoesNotExist()
        assertEquals(1, removed)
    }

    // The explanation and "Switch to Custom" sit directly under locked Sets (before Reps/kg/RPE), and Reps/kg/RPE are separate input tiles with 8dp gaps.
    @Test
    fun `locked sets hint and Switch to Custom sit above separated Reps kg RPE fields`() {
        val backoffJson = """{"type":"RpeAuto","targetRpe":8.0,"targetReps":5,"backoffPercentage":0.85,""" +
            """"backoffSetCount":2,"smallestIncrementKg":2.5}"""
        showCard(slot.copy(progressionStrategyJson = backoffJson))

        compose.onNode(hasText("Squat \u00B7\u00A0Barbell", substring = true) and hasClickAction()).performClick()
        compose.waitForIdle()

        val setsBounds = compose.onNodeWithContentDescription("Sets", substring = true).getUnclippedBoundsInRoot()
        val hintBounds = compose.onNodeWithText("Sets follow the block", substring = true).getUnclippedBoundsInRoot()
        val switchBounds = compose.onNodeWithText("Switch to Custom").getUnclippedBoundsInRoot()
        val repsBounds = compose.onNodeWithContentDescription("Reps", substring = true).getUnclippedBoundsInRoot()
        val kgBounds = compose.onNodeWithContentDescription("kg", substring = true).getUnclippedBoundsInRoot()
        val rpeBounds = compose.onNodeWithContentDescription("RPE", substring = true).getUnclippedBoundsInRoot()

        assertTrue("forklaringen skal stå under Sets", hintBounds.top.value >= setsBounds.bottom.value)
        assertTrue("Switch to Custom skal stå under forklaringen", switchBounds.top.value >= hintBounds.bottom.value)
        assertTrue("Switch to Custom skal stå over Reps", repsBounds.top.value >= switchBounds.bottom.value)
        assertEquals("Reps og kg skal have 8dp mellemrum", 8f, kgBounds.left.value - repsBounds.right.value, 0.5f)
        assertEquals("kg og RPE skal have 8dp mellemrum", 8f, rpeBounds.left.value - kgBounds.right.value, 0.5f)

        compose.onNodeWithText("Switch to Custom").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Apply custom").assertExists()
    }

    @Test
    fun `edit sheet exposes Default rest timer and Replace exercise`() {
        var replaced = 0
        var chosenRest: Int? = null
        showCard(
            restSeconds = 120,
            onReplace = { replaced++ },
            onSetRestSeconds = { chosenRest = it }
        )

        compose.onNode(hasText("Squat \u00B7\u00A0Barbell", substring = true) and hasClickAction()).performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Default rest timer").performScrollTo().assertExists()
        compose.onNodeWithText("2:00", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Default rest timer").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Custom").assertExists()
        compose.onNodeWithText("2:30").performClick()
        compose.waitForIdle()
        assertEquals(150, chosenRest)

        compose.onNodeWithText("Replace exercise").performScrollTo().performClick()
        compose.waitForIdle()
        assertEquals(1, replaced)
    }

    private fun assertOnGrid(value: Float, what: String) {
        val steps = value / 4f
        val offGrid = kotlin.math.abs(steps - kotlin.math.round(steps))
        assertTrue("$what (${value}dp) skal følge 4-dp-gitteret", offGrid <= 0.125f)
    }

    private fun androidx.compose.ui.unit.DpRect.centerY(): Float = (top.value + bottom.value) / 2f
}
