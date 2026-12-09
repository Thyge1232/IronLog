package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.ui.theme.IronLogTheme
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class ExerciseCardTest {

    @get:Rule
    val compose = createComposeRule()

    private fun item(
        name: String,
        equipment: EquipmentType,
        brand: String?,
        sets: ImmutableList<SetInput> = persistentListOf(
            SetInput(
                id = 1001L,
                plannedExerciseId = 101L,
                setNumber = 1,
                weight = 100.0,
                reps = 8,
                volume = 800.0,
                estimated1RM = 127.0
            )
        ),
        history: ImmutableList<SetInput> = persistentListOf(),
        nextWeight: Double? = null,
        nextReps: Int? = null,
        nextRpe: Float? = null
    ) = ExerciseWithSets(
        clientId = "ex_1",
        exercise = PlannedExercise(
            id = 101L,
            exerciseId = 1L,
            workoutId = 10L,
            order = 0,
            targetSets = 1,
            targetReps = 8,
            targetWeight = 100.0,
            nextSessionTargetWeight = nextWeight,
            nextSessionTargetReps = nextReps,
            nextSessionTargetRpe = nextRpe
        ),
        template = Exercise(
            id = 1L,
            name = name,
            isCustom = false,
            equipment = equipment,
            brand = brand
        ),
        sets = sets,
        history = history,
        targetDisplay = "→ 100 kg × 8 @ 8"
    )

    private fun completedSet(id: Long, setNumber: Int, weight: Double, reps: Int) = SetInput(
        id = id,
        plannedExerciseId = 101L,
        setNumber = setNumber,
        weight = weight,
        reps = reps,
        isCompleted = true,
        volume = weight * reps,
        estimated1RM = weight
    )

    private fun inputSet(id: Long, setNumber: Int, completed: Boolean) = SetInput(
        id = id,
        plannedExerciseId = 101L,
        setNumber = setNumber,
        weight = 100.0,
        reps = 8,
        isCompleted = completed,
        volume = 800.0,
        estimated1RM = 127.0
    )

    private fun show(
        card: ExerciseWithSets,
        expanded: Boolean,
        onDeleteSet: (Long) -> Unit = {},
        onDeleteExercise: () -> Unit = {},
        onSwap: () -> Unit = {},
        onSetRestSeconds: (Int) -> Unit = {},
        currentRestSeconds: Int? = null,
        isReadOnly: Boolean = false,
        setsEditable: Boolean = false
    ) {
        compose.setContent {
            IronLogTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Box(Modifier.padding(horizontal = 16.dp)) {
                        ExerciseGridCard(
                            item = card,
                            activeFocusTarget = null,
                            isExpanded = expanded,
                            onToggleExpand = {},
                            activeInputFlow = remember { MutableStateFlow<ActiveInputTarget?>(null) },
                            onCellTap = { _, _, _, _ -> },
                            onLogSet = { _, _ -> },
                            onUpdateSet = { _, _, _, _ -> },
                            onSwap = onSwap,
                            onAddSet = {},
                            onDeleteSet = onDeleteSet,
                            onDeleteExercise = onDeleteExercise,
                            onSaveNotes = {},
                            onSetRestSeconds = onSetRestSeconds,
                            currentRestSeconds = currentRestSeconds,
                            today = LocalDate.of(2026, 10, 28),
                            isReadOnly = isReadOnly,
                            setsEditable = setsEditable
                        )
                    }
                }
            }
        }
    }

    private fun layoutOf(node: SemanticsNodeInteraction): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        node.fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!.invoke(results)
        return results.first()
    }

    @Test
    fun `langt navn klippes ikke for at holde paa udstyret`() {
        show(item("Incline Dumbbell Press Wide Grip", EquipmentType.MACHINE, "Hammer Strength"), expanded = true)

        val name = layoutOf(compose.onNodeWithText("Incline Dumbbell Press Wide Grip", useUnmergedTree = true))
        val meta = layoutOf(compose.onNodeWithText("Hammer Strength", useUnmergedTree = true))
        assertEquals("Det udfoldede kort maa bruge to linjer paa navnet (UI-03)", 2, name.lineCount)
        assertFalse("Navnet blev klippet paa foerste linje (UI-03)", name.isLineEllipsized(0))
        assertFalse("Navnet blev klippet paa anden linje (UI-03)", name.isLineEllipsized(1))
        assertTrue("Udstyret skal vige foer navnet (UI-03)", meta.isLineEllipsized(0))
    }

    @Test
    fun `kort navn lader udstyret staa paa samme linje`() {
        show(item("Squat", EquipmentType.MACHINE, "Hammer Strength"), expanded = true)

        val name = layoutOf(compose.onNodeWithText("Squat", useUnmergedTree = true))
        val meta = layoutOf(compose.onNodeWithText("Hammer Strength", useUnmergedTree = true))
        assertEquals(1, name.lineCount)
        assertFalse("Det korte navn blev klippet (UI-03)", name.isLineEllipsized(0))
        assertEquals("Udstyret skal blive paa navnets linje", 1, meta.lineCount)
        assertFalse("Udstyret behøver ikke ellipsis ved kort navn naar preset-label har egen linje (R7:UI-006)", meta.isLineEllipsized(0))
    }

    @Test
    fun `sammenklappet kort lader navnet fylde foer udstyret`() {
        show(item("Incline Dumbbell Press", EquipmentType.MACHINE, "Hammer Strength"), expanded = false)

        val name = layoutOf(compose.onNodeWithText("Incline Dumbbell Press", useUnmergedTree = true))
        val meta = layoutOf(compose.onNodeWithText("Hammer Strength", useUnmergedTree = true))
        assertEquals(1, name.lineCount)
        assertFalse("Navnet blev klippet i det sammenklappede kort (UI-03)", name.isLineEllipsized(0))
        assertTrue("Udstyret skal vige for navnet i det sammenklappede kort (UI-03)", meta.isLineEllipsized(0))
    }

    // A11Y-009: onClickLabel names the action; the state must say whether the card is open.
    @Test
    fun `det sammenklappede kort melder at det er lukket`() {
        show(item("Squat", EquipmentType.MACHINE, "Hammer Strength"), expanded = false)

        compose.onNodeWithText("Squat").assert(
            SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Collapsed")
        )
    }

    @Test
    fun `det udfoldede kort melder at det er aabent`() {
        show(item("Squat", EquipmentType.MACHINE, "Hammer Strength"), expanded = true)

        compose.onNodeWithText("Squat").assert(
            SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Expanded")
        )
    }

    @Test
    @Config(qualifiers = "w360dp-h873dp-440dpi")
    fun `navnet beholder mindst 96dp ved 360dp med langt udstyrsmaerke`() {
        show(item("Seated Cable Row Wide Grip", EquipmentType.MACHINE, "Hammer Strength"), expanded = false)

        val name = compose.onNodeWithText("Seated Cable Row Wide Grip", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        val meta = compose.onNodeWithText("Hammer Strength", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()

        val nameWidth = name.right - name.left
        assertTrue("Navnet fik kun $nameWidth; kravet er mindst 96dp", nameWidth >= 96.dp)
        // Naar maerket faar 0dp tilbage, ligger det praecis paa navnets kant (og er usynligt) — derfor <=.
    assertTrue("Navnet skal slutte foer udstyrsmaerket begynder (navn.right=${name.right}, meta.left=${meta.left})", name.right <= meta.left + 0.5.dp)
    }

    @Test
    fun `Target viser top-saettet fra sidste pas som en linje`() {
        show(
            item(
                "Squat",
                EquipmentType.BARBELL,
                null,
                history = persistentListOf(
                    completedSet(900L, 1, 135.0, 6),
                    completedSet(901L, 2, 140.0, 5)
                )
            ),
            expanded = true
        )

        val last = layoutOf(
            compose.onNodeWithText("Last 140 kg × 5 (+1 set)", useUnmergedTree = true)
        )
        assertEquals("Sidste saet maa kun fylde én linje (B2-02)", 1, last.lineCount)
        assertFalse("Sidste saet blev klippet (B2-02)", last.isLineEllipsized(0))
    }

    @Test
    fun `Target skjuler Last naar historikken er tom`() {
        show(item("Squat", EquipmentType.BARBELL, null), expanded = true)

        compose.onNodeWithText("Last", substring = true, useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `per-side vaegt skrives som total side plus plader`() {
        show(
            item("Squat", EquipmentType.BARBELL, null, nextWeight = 100.0, nextReps = 5, nextRpe = 8f),
            expanded = true
        )

        compose.onNodeWithText("40 kg/side: 2 x 20", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `statuskolonnen viser flueben naar alle saet er logget`() {
        show(
            item(
                "Squat",
                EquipmentType.BARBELL,
                null,
                sets = persistentListOf(inputSet(1L, 1, true), inputSet(2L, 2, true), inputSet(3L, 3, true))
            ),
            expanded = false
        )

        compose.onNodeWithContentDescription("3 of 3 sets logged").assertExists()
        compose.onNodeWithText("3/3", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `statuskolonnen viser taelling indtil alle saet er logget`() {
        show(
            item(
                "Squat",
                EquipmentType.BARBELL,
                null,
                sets = persistentListOf(inputSet(1L, 1, true), inputSet(2L, 2, true), inputSet(3L, 3, false))
            ),
            expanded = false
        )

        compose.onNodeWithContentDescription("2 of 3 sets logged").assertExists()
        compose.onNodeWithText("2/3", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `preset er en ren label i udvidet kort`() {
        show(item("Squat", EquipmentType.BARBELL, null), expanded = true)

        val label = compose.onNodeWithText("Block sync", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        assertTrue(
            "Preset maa ikke staa i en pille (B2a): hoejde ${label.bottom - label.top}",
            label.bottom - label.top < 24.dp
        )
    }

    @Test
    fun `preset skjules i sammenklappet kort`() {
        show(item("Squat", EquipmentType.BARBELL, null), expanded = false)

        compose.onNodeWithText("Block sync", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    @Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 2.0f)
    fun `sammenklappet maallinje ombrydes i stedet for at blive klippet`() {
        show(
            item("Squat", EquipmentType.BARBELL, null)
                .copy(targetDisplay = "→ 100 kg × 8 @ 8 · back-off at 85%"),
            expanded = false
        )

        val target = layoutOf(
            compose.onNodeWithText("100 kg × 8 @ 8 · back-off at 85%", useUnmergedTree = true)
        )
        assertTrue("Maallinjen skal ombrydes ved 2x (A11Y-008)", target.lineCount >= 2)
        assertFalse(
            "Maallinjen blev klippet ved 2x (A11Y-008)",
            target.isLineEllipsized(target.lineCount - 1)
        )
    }

    @Test
    fun `Remove sets i overflow aabner slette-tilstand uden at slette`() {
        var deleted = 0
        show(item("Squat", EquipmentType.BARBELL, null), expanded = true, onDeleteSet = { deleted++ })

        compose.onNodeWithText("Add set").assertHeightIsAtLeast(48.dp)
        compose.onNodeWithText("Remove sets").assertDoesNotExist()

        compose.onNodeWithContentDescription("More options for Squat").performClick()
        compose.onNodeWithText("Remove sets")
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertEquals("Remove sets maa ikke slette et saet ved klik", 0, deleted)
        compose.onNodeWithText("Done").assertHeightIsAtLeast(48.dp).assertIsDisplayed()
        compose.onNodeWithText("Add set").assertDoesNotExist()
        compose.onNodeWithText("Remove sets").assertDoesNotExist()

        compose.onNodeWithContentDescription("Delete set 1").performClick()
        assertEquals("Foerst et saet-kryds maa slette", 1, deleted)
        compose.onNodeWithText("Done").performClick()
        compose.onNodeWithText("Add set").assertIsDisplayed()
        compose.onNodeWithText("Done").assertDoesNotExist()
    }

    @Test
    fun `slette-tilstanden har ingen teksttast i kolonneoverskriften`() {
        show(item("Squat", EquipmentType.BARBELL, null), expanded = true)

        compose.onNodeWithContentDescription("More options for Squat").performClick()
        compose.onNodeWithText("Remove sets").performClick()

        // DS-016: "⊖" er et teksttegn, ikke fra ikonfamilien; kolonnen har ingen overskrift.
        compose.onNodeWithText("⊖").assertDoesNotExist()
        compose.onNodeWithContentDescription("Delete set 1").assertExists()
    }

    @Test
    fun `Remove sets er slukket paa et kort uden saet`() {
        show(
            item("Squat", EquipmentType.BARBELL, null, sets = persistentListOf()),
            expanded = true
        )

        compose.onNodeWithContentDescription("More options for Squat").performClick()
        compose.onNodeWithText("Remove sets").assertIsNotEnabled()
    }

    @Test
    fun `Done lukker slette-tilstand i en laast session der redigeres`() {
        // Faerdig session under redigering: menuen er aaben, men Add set-raekken er skjult.
        show(
            item("Squat", EquipmentType.BARBELL, null),
            expanded = true,
            isReadOnly = true,
            setsEditable = true
        )

        compose.onNodeWithText("Add set").assertDoesNotExist()
        compose.onNodeWithContentDescription("More options for Squat").performClick()
        compose.onNodeWithText("Remove sets").performClick()

        compose.onNodeWithText("Add set").assertDoesNotExist()
        compose.onNodeWithText("Done").assertIsDisplayed().performClick()
        compose.onNodeWithText("Done").assertDoesNotExist()
    }

    @Test
    fun `swap uden loggede saet sker uden bekraeftelse`() {
        var swapped = 0
        show(item("Squat", EquipmentType.BARBELL, null), expanded = true, onSwap = { swapped++ })
        compose.onNodeWithContentDescription("More options for Squat").performClick()
        compose.onNodeWithText("Swap exercise").performClick()

        compose.runOnIdle { assertEquals(1, swapped) }
        compose.onNodeWithText("Swap exercise?").assertDoesNotExist()
    }

    @Test
    fun `swap med loggede saet spoerger foerst og kalder onSwap ved Swap`() {
        var swapped = 0
        val logged = item(
            "Squat", EquipmentType.BARBELL, null,
            sets = persistentListOf(completedSet(1001L, 1, 100.0, 8))
        )
        show(logged, expanded = true, onSwap = { swapped++ })
        compose.onNodeWithContentDescription("More options for Squat").performClick()
        compose.onNodeWithText("Swap exercise").performClick()

        compose.runOnIdle { assertEquals(0, swapped) }
        compose.onNodeWithText("Swap exercise?").assertIsDisplayed()
        compose.onNodeWithText("Swap").performClick()
        compose.runOnIdle { assertEquals(1, swapped) }
    }

    /** K3-06: one time format, and the menu names the exercise's current rest length. */
    @Test
    fun `rest time menu marks the exercise's current choice in the shared format`() {
        var chosen = -1
        show(
            item("Squat", EquipmentType.BARBELL, null),
            expanded = true,
            onSetRestSeconds = { chosen = it },
            currentRestSeconds = 120
        )

        compose.onNodeWithContentDescription("More options for Squat").performClick()
        compose.onNodeWithText("Rest time").performClick()

        compose.onNodeWithText("Rest time · 2:00").assertExists()
        compose.onNodeWithText("2:00").assertIsSelected()
        compose.onNodeWithText("4:00").assertExists()
        compose.onNodeWithText("1:30").performClick()

        compose.runOnIdle { assertEquals(90, chosen) }
        compose.onNodeWithText("Rest time · 2:00").assertDoesNotExist()
    }

    private fun deleteFromMenu(card: ExerciseWithSets, onDelete: () -> Unit) {
        show(card, expanded = true, onDeleteExercise = onDelete)
        compose.onNodeWithContentDescription("More options for Bench Press").performClick()
        compose.onNodeWithText("Delete exercise").performClick()
    }

    @Test
    fun `equipment meta stacks only above 1_15x fontScale`() {
        assertFalse(shouldStackEquipmentMeta(1.0f))
        assertFalse(shouldStackEquipmentMeta(1.15f))
        assertTrue(shouldStackEquipmentMeta(1.3f))
        assertTrue(shouldStackEquipmentMeta(2.0f))
    }

    @Test
    @Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 2.0f)
    fun `collapsed card moves equipment to secondary meta line at 2x so neither is clipped`() {
        show(item("Incline Dumbbell Press", EquipmentType.MACHINE, "Hammer Strength"), expanded = false)

        val nameNode = compose.onNodeWithText("Incline Dumbbell Press", useUnmergedTree = true)
        val metaNode = compose.onNodeWithText("Hammer Strength", useUnmergedTree = true)
        val nameBounds = nameNode.getUnclippedBoundsInRoot()
        val metaBounds = metaNode.getUnclippedBoundsInRoot()
        assertTrue("Udstyr skal staa under navnet ved 2x", metaBounds.top >= nameBounds.bottom)
        assertFalse("Udstyret maa ikke klippes ved 2x", layoutOf(metaNode).isLineEllipsized(0))
    }

    @Test
    fun `sletning uden loggede saet springer bekraeftelsen over`() {
        var deleted = 0
        deleteFromMenu(item("Bench Press", EquipmentType.BARBELL, null)) { deleted++ }

        compose.runOnIdle { assertEquals(1, deleted) }
        compose.onNodeWithText("Delete exercise?").assertDoesNotExist()
    }

    @Test
    fun `sletning med loggede saet spoerger og navngiver dagens saet`() {
        var deleted = 0
        val logged = item(
            "Bench Press", EquipmentType.BARBELL, null,
            sets = persistentListOf(completedSet(1001L, 1, 100.0, 8))
        )
        deleteFromMenu(logged) { deleted++ }

        compose.runOnIdle { assertEquals(0, deleted) }
        compose.onNodeWithText("Delete exercise?").assertIsDisplayed()
        compose.onNodeWithText(
            "Removes Bench Press and its 1 logged set from this workout. Earlier sessions are kept."
        ).assertIsDisplayed()
    }
}
