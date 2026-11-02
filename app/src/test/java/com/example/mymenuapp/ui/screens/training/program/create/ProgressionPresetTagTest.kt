package com.example.mymenuapp.ui.screens.training.program.create

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.ui.screens.training.log.ActiveInputTarget
import com.example.mymenuapp.ui.screens.training.log.ExerciseGridCard
import com.example.mymenuapp.ui.screens.training.log.ExerciseWithSets
import com.example.mymenuapp.ui.theme.IronLogTheme
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class ProgressionPresetTagTest {

    @get:Rule
    val compose = createComposeRule()

    private val jsonParser = Json { ignoreUnknownKeys = true }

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

    private val workoutCard = ExerciseWithSets(
        clientId = "ex_1",
        exercise = PlannedExercise(
            id = 101L,
            exerciseId = 1L,
            workoutId = 10L,
            order = 0,
            targetSets = 1,
            targetReps = 5,
            targetWeight = 140.0
        ),
        template = Exercise(
            id = 1L,
            name = "Squat",
            isCustom = false,
            equipment = EquipmentType.BARBELL
        ),
        sets = persistentListOf(
            SetInput(
                id = 1001L,
                plannedExerciseId = 101L,
                setNumber = 1,
                weight = 140.0,
                reps = 5,
                volume = 700.0,
                estimated1RM = 163.0
            )
        ),
        progressionPreset = ProgressionPreset.BLOCK_DEFAULT
    )

    @Test
    fun `both cards draw the preset, each with its own colour role and text style`() {
        var builderTagColor: Color? = null
        var libraryTagColor: Color? = null
        var labelSmallFontSize: TextUnit? = null
        var labelSmallFontWeight: FontWeight? = null
        var bodySmallFontSize: TextUnit? = null
        var bodySmallFontWeight: FontWeight? = null

        compose.setContent {
            IronLogTheme {
                builderTagColor = MaterialTheme.colorScheme.onSurface
                libraryTagColor = MaterialTheme.colorScheme.onSurfaceVariant
                labelSmallFontSize = MaterialTheme.typography.labelSmall.fontSize
                labelSmallFontWeight = MaterialTheme.typography.labelSmall.fontWeight
                bodySmallFontSize = MaterialTheme.typography.bodySmall.fontSize
                bodySmallFontWeight = MaterialTheme.typography.bodySmall.fontWeight
                Surface(color = MaterialTheme.colorScheme.background) {
                    Column(Modifier.fillMaxSize()) {
                        ExerciseSlotCard(
                            slot = slot,
                            dayName = "Day 1",
                            blockPreview = null,
                            jsonParser = jsonParser,
                            dragHandleModifier = null,
                            onCellTap = {},
                            onSwipeStep = { _, _ -> },
                            onUpdatePreset = {},
                            onSetDoubleProgressionRange = { _, _ -> },
                            onSaveCustom = { _, _, _, _ -> },
                            onRemove = {},
                            onSaveNotes = {},
                            onFetchHistoryNotes = { emptyList() },
                            today = LocalDate.of(2026, 10, 28)
                        )
                        ExerciseGridCard(
                            item = workoutCard,
                            activeFocusTarget = null,
                            isExpanded = true,
                            onToggleExpand = {},
                            activeInputFlow = remember { MutableStateFlow<ActiveInputTarget?>(null) },
                            onCellTap = { _, _, _, _ -> },
                            onLogSet = { _, _ -> },
                            onUpdateSet = { _, _, _, _ -> },
                            onSwap = {},
                            onAddSet = {},
                            onDeleteSet = {},
                            onDeleteExercise = {},
                            onSaveNotes = {},
                            today = LocalDate.of(2026, 10, 28)
                        )
                    }
                }
            }
        }

        compose.onAllNodesWithText("Block sync", useUnmergedTree = true).assertCountEquals(2)
        val styles = (0 until 2).map { index -> presetTagStyle(index) }

        assertEquals("Builder card tag must use onSurface (R9:A11Y-011)", builderTagColor, styles[0].color)
        assertEquals("Library card label must use onSurfaceVariant", libraryTagColor, styles[1].color)
        // Tavlen: 650, som labelSmall selv bærer; mærket må ikke overskrive vægten.
        // §3-B2a: kun builder-kortet har et interaktivt tag. Log-kortet viser preset som ren label
        // i kortets metatekst (bodySmall), samme stil som i det sammenklappede kort.
        assertEquals("Builder card must keep the labelSmall weight", labelSmallFontWeight, styles[0].fontWeight)
        assertEquals(labelSmallFontSize, styles[0].fontSize)
        assertEquals("Library card label must use bodySmall", bodySmallFontWeight, styles[1].fontWeight)
        assertEquals(bodySmallFontSize, styles[1].fontSize)
    }

    @Test
    fun `clicking the builder preset tag opens the progression strategy sheet`() {
        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    ExerciseSlotCard(
                        slot = slot,
                        dayName = "Day 1",
                        blockPreview = null,
                        jsonParser = jsonParser,
                        dragHandleModifier = null,
                        onCellTap = {},
                        onSwipeStep = { _, _ -> },
                        onUpdatePreset = {},
                        onSetDoubleProgressionRange = { _, _ -> },
                        onSaveCustom = { _, _, _, _ -> },
                        onRemove = {},
                        onSaveNotes = {},
                        onFetchHistoryNotes = { emptyList() },
                        today = LocalDate.of(2026, 10, 28)
                    )
                }
            }
        }

        compose.onNodeWithText("Block sync").performClick()

        compose.onNode(hasText("Progression") and SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
            .assertExists()
    }

    private fun presetTagStyle(index: Int): TextStyle {
        val node: SemanticsNodeInteraction = compose.onAllNodesWithText("Block sync", useUnmergedTree = true)[index]
        val layouts = mutableListOf<TextLayoutResult>()
        node.fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!.invoke(layouts)
        return layouts.first().layoutInput.style
    }
}
