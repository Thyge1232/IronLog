package com.example.mymenuapp.ui.screens.training.program.create

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.ui.theme.IronLogTheme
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

/** T-04: ved systemskala 1,3 må undertitlen ikke miste vægten bag en ellipsis. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ProgramBuilderExerciseCardFontScaleTest {

    @get:Rule
    val compose = createComposeRule()

    private val slot = ExerciseSlotDraft(
        id = 102L,
        exerciseId = 2L,
        exerciseName = "Dumbbell Bench Press",
        equipment = "DUMBBELL",
        sets = "3",
        reps = "8",
        weight = "32.5",
        rpe = "8.0",
        progressionPreset = ProgressionPreset.BLOCK_DEFAULT,
        primaryMuscles = listOf(MuscleGroup.CHEST)
    )

    private fun showCard(fontScale: Float) {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = density.density, fontScale = fontScale)
            ) {
                IronLogTheme {
                    Surface(color = MaterialTheme.colorScheme.background) {
                        ExerciseSlotCard(
                            slot = slot,
                            dayName = "Upper 1",
                            blockPreview = null,
                            jsonParser = Json { ignoreUnknownKeys = true },
                            dragHandleModifier = null,
                            onCellTap = {},
                            onSwipeStep = { _, _ -> },
                            onUpdatePreset = {},
                            onSetDoubleProgressionRange = { _, _ -> },
                            onSaveCustom = { _, _, _, _ -> },
                            onRemove = {},
                            onSaveNotes = {},
                            onFetchHistoryNotes = { emptyList() },
                            today = LocalDate.of(2026, 10, 29)
                        )
                    }
                }
            }
        }
    }

    private fun subtitleLayout(): TextLayoutResult {
        val layouts = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText("32.5 kg", substring = true, useUnmergedTree = true)
            .fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!.invoke(layouts)
        return layouts.first()
    }

    @Test
    fun `at font scale 1 point 3 the subtitle keeps its weight without ellipsis`() {
        showCard(1.3f)

        val layout = subtitleLayout()
        assertTrue("undertitlen må højst fylde to linjer", layout.lineCount <= 2)
        assertFalse("vægten må ikke afkortes i bredden", layout.isLineEllipsized(layout.lineCount - 1))
        assertFalse("vægten må ikke afkortes i højden", layout.didOverflowHeight)
        assertTrue("kg står før RPE på instruktionslinjen (R9:UX-024)", layout.layoutInput.text.text.endsWith("32.5 kg @8"))
    }

    @Test
    fun `at font scale 1 the subtitle stays on one line`() {
        showCard(1.0f)

        assertEquals(1, subtitleLayout().lineCount)
    }
}
