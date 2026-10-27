package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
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
        )
    ) = ExerciseWithSets(
        clientId = "ex_1",
        exercise = PlannedExercise(
            id = 101L,
            exerciseId = 1L,
            workoutId = 10L,
            order = 0,
            targetSets = 1,
            targetReps = 8,
            targetWeight = 100.0
        ),
        template = Exercise(
            id = 1L,
            name = name,
            isCustom = false,
            equipment = equipment,
            brand = brand
        ),
        sets = sets,
        targetDisplay = "→ 100×8 @8"
    )

    private fun show(
        card: ExerciseWithSets,
        expanded: Boolean,
        onDeleteSet: (Long) -> Unit = {},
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
                            onSwap = {},
                            onAddSet = {},
                            onDeleteSet = onDeleteSet,
                            onDeleteExercise = {},
                            onSaveNotes = {},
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
        show(item("Incline Dumbbell Press", EquipmentType.MACHINE, "Hammer Strength"), expanded = true)

        val name = layoutOf(compose.onNodeWithText("Incline Dumbbell Press", useUnmergedTree = true))
        val meta = layoutOf(compose.onNodeWithText("Machine · Hammer Strength", useUnmergedTree = true))
        assertEquals("Det udfoldede kort maa bruge to linjer paa navnet (UI-03)", 2, name.lineCount)
        assertFalse("Navnet blev klippet paa foerste linje (UI-03)", name.isLineEllipsized(0))
        assertFalse("Navnet blev klippet paa anden linje (UI-03)", name.isLineEllipsized(1))
        assertTrue("Udstyret skal vige foer navnet (UI-03)", meta.isLineEllipsized(0))
    }

    @Test
    fun `kort navn lader udstyret staa paa samme linje`() {
        show(item("Squat", EquipmentType.MACHINE, "Hammer Strength"), expanded = true)

        val name = layoutOf(compose.onNodeWithText("Squat", useUnmergedTree = true))
        val meta = layoutOf(compose.onNodeWithText("Machine · Hammer Strength", useUnmergedTree = true))
        assertEquals(1, name.lineCount)
        assertFalse("Det korte navn blev klippet (UI-03)", name.isLineEllipsized(0))
        assertEquals("Udstyret skal blive paa navnets linje", 1, meta.lineCount)
        assertTrue("Udstyret skal vige med ellipsis, naar pladsen ikke slaaer til (UI-03)", meta.isLineEllipsized(0))
    }

    @Test
    fun `sammenklappet kort lader navnet fylde foer udstyret`() {
        show(item("Incline Dumbbell Press", EquipmentType.MACHINE, "Hammer Strength"), expanded = false)

        val name = layoutOf(compose.onNodeWithText("Incline Dumbbell Press", useUnmergedTree = true))
        val meta = layoutOf(compose.onNodeWithText("Machine · Hammer Strength", useUnmergedTree = true))
        assertEquals(1, name.lineCount)
        assertFalse("Navnet blev klippet i det sammenklappede kort (UI-03)", name.isLineEllipsized(0))
        assertTrue("Udstyret skal vige for navnet i det sammenklappede kort (UI-03)", meta.isLineEllipsized(0))
    }

    @Test
    @Config(qualifiers = "w360dp-h873dp-440dpi")
    fun `navnet beholder mindst 96dp ved 360dp med langt udstyrsmaerke`() {
        show(item("Seated Cable Row Wide Grip", EquipmentType.MACHINE, "Hammer Strength"), expanded = false)

        val name = compose.onNodeWithText("Seated Cable Row Wide Grip", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        val meta = compose.onNodeWithText("Machine · Hammer Strength", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()

        val nameWidth = name.right - name.left
        assertTrue("Navnet fik kun $nameWidth; kravet er mindst 96dp", nameWidth >= 96.dp)
        // Naar maerket faar 0dp tilbage, ligger det praecis paa navnets kant (og er usynligt) — derfor <=.
    assertTrue("Navnet skal slutte foer udstyrsmaerket begynder (navn.right=${name.right}, meta.left=${meta.left})", name.right <= meta.left + 0.5.dp)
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
}
