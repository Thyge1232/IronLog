package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.example.mymenuapp.ui.theme.PlaceholderAlpha
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class SetRowVisualTest {

    @get:Rule
    val compose = createComposeRule()

    private data class Probe(
        val planned: SetCellVisual,
        val completed: SetCellVisual,
        val active: SetCellVisual,
        val activeRowUnfocused: SetCellVisual,
        val placeholderInActiveRow: SetCellVisual,
        val emptyCell: SetCellVisual,
        val emptyCellCompleted: SetCellVisual,
        val activeLabel: Color,
        val plannedLabel: Color,
        val metadataStyle: TextStyle,
        val scheme: ColorScheme
    )

    private fun probe(dark: Boolean): Probe {
        var result: Probe? = null
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                result = Probe(
                    planned = setCellVisual(
                        isEditing = false, isCompleted = false, isReadOnly = false, showPlaceholder = false
                    ),
                    completed = setCellVisual(
                        isEditing = false, isCompleted = true, isReadOnly = false, showPlaceholder = false
                    ),
                    active = setCellVisual(
                        isEditing = true, isCompleted = false, isReadOnly = false, showPlaceholder = false
                    ),
                    activeRowUnfocused = setCellVisual(
                        isEditing = false,
                        isActiveRow = true,
                        isCompleted = false,
                        isReadOnly = false,
                        showPlaceholder = false
                    ),
                    placeholderInActiveRow = setCellVisual(
                        isEditing = false,
                        isActiveRow = true,
                        isCompleted = false,
                        isReadOnly = false,
                        showPlaceholder = true
                    ),
                    emptyCell = setCellVisual(
                        isEditing = false,
                        isCompleted = false,
                        isReadOnly = false,
                        showPlaceholder = false,
                        isEmptyValue = true
                    ),
                    emptyCellCompleted = setCellVisual(
                        isEditing = false,
                        isCompleted = true,
                        isReadOnly = false,
                        showPlaceholder = false,
                        isEmptyValue = true
                    ),
                    activeLabel = setRowLabelColor(isHighlighted = true),
                    plannedLabel = setRowLabelColor(isHighlighted = false),
                    metadataStyle = MaterialTheme.typography.bodySmall,
                    scheme = MaterialTheme.colorScheme
                )
            }
        }
        compose.waitForIdle()
        return requireNotNull(result)
    }

    private fun assertCompletedIsMuted(dark: Boolean) {
        val p = probe(dark)
        assertEquals(p.scheme.onSurfaceVariant, p.completed.color)
        assertEquals(Color.Transparent, p.completed.container)
        assertEquals(FontWeight.Medium, p.completed.style.fontWeight)
        assertNotEquals(p.planned.color, p.completed.color)
    }

    private fun assertActiveBeatsPlanned(dark: Boolean) {
        val p = probe(dark)
        assertTrue(p.active.style.fontSize.value > p.planned.style.fontSize.value)
        assertTrue(
            (p.active.style.fontWeight ?: FontWeight.Normal).weight >
                (p.planned.style.fontWeight ?: FontWeight.Normal).weight
        )
        // activeCell = primary 10 % i lyst og 16 % i moerkt (Fundament.dc.html:46).
        val activeFillAlpha = if (dark) 0.16f else 0.10f
        assertEquals(p.scheme.primary.copy(alpha = activeFillAlpha), p.active.container)
        assertEquals(p.scheme.primary.copy(alpha = activeFillAlpha), p.activeRowUnfocused.container)
        assertEquals(p.scheme.surfaceContainerHighest, p.planned.container)
        assertNotEquals(p.scheme.surfaceContainerHighest, p.active.container)
        assertEquals("kun det fokuserede felt maa faa displayMedium", p.planned.style, p.activeRowUnfocused.style)
    }

    private fun assertLabelsAreNeutral(dark: Boolean) {
        val p = probe(dark)
        assertEquals(p.scheme.onSurface, p.activeLabel)
        assertEquals(p.scheme.onSurfaceVariant, p.plannedLabel)
        assertNotEquals(p.scheme.primary, p.activeLabel)
    }

    private fun assertEmptyValueIsMetadata(dark: Boolean) {
        val p = probe(dark)
        assertEquals(p.metadataStyle, p.emptyCell.style)
        assertEquals(p.scheme.onSurfaceVariant, p.emptyCell.color)
        assertEquals(p.metadataStyle, p.emptyCellCompleted.style)
        assertEquals(p.scheme.onSurfaceVariant, p.emptyCellCompleted.color)
        assertEquals(Color.Transparent, p.emptyCellCompleted.container)
    }

    @Test
    fun `gennemfoerte saet er daempet i lyst tema`() = assertCompletedIsMuted(dark = false)

    @Test
    fun `gennemfoerte saet er daempet i moerkt tema`() = assertCompletedIsMuted(dark = true)

    @Test
    fun `aktiv raekke er staerkere end planned i lyst tema`() = assertActiveBeatsPlanned(dark = false)

    @Test
    fun `aktiv raekke er staerkere end planned i moerkt tema`() = assertActiveBeatsPlanned(dark = true)

    @Test
    fun `saetnummeret er neutralt i lyst tema`() = assertLabelsAreNeutral(dark = false)

    @Test
    fun `saetnummeret er neutralt i moerkt tema`() = assertLabelsAreNeutral(dark = true)

    @Test
    fun `foreslaaet vaerdi forbliver daempet i den aktive raekke`() {
        val p = probe(dark = false)
        assertEquals(p.scheme.onSurface.copy(alpha = PlaceholderAlpha), p.placeholderInActiveRow.color)
        assertEquals(p.scheme.primary.copy(alpha = 0.10f), p.placeholderInActiveRow.container)
    }

    @Test
    fun `tom vaerdi vises i metadata-stil i lyst tema`() = assertEmptyValueIsMetadata(dark = false)

    @Test
    fun `tom vaerdi vises i metadata-stil i moerkt tema`() = assertEmptyValueIsMetadata(dark = true)

    @Test
    fun `tom rpe i logget raekke vises som tankestreg og er klikbar`() {
        var tappedType: AdjustType? = null
        var tappedValue: String? = null
        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    Column {
                        UnifiedSetRow(
                            set = SetInput(
                                id = 8L,
                                plannedExerciseId = 1L,
                                setNumber = 1,
                                weight = 100.0,
                                reps = 5,
                                rpe = null,
                                isCompleted = true,
                                volume = 500.0,
                                estimated1RM = 116.0
                            ),
                            activeInputFlow = MutableStateFlow<ActiveInputTarget?>(null),
                            onToggleCompleted = {},
                            onUpdateSet = { _, _, _ -> },
                            onCellTap = { type, value ->
                                tappedType = type
                                tappedValue = value
                            },
                            onDelete = {}
                        )
                    }
                }
            }
        }
        compose.onNodeWithContentDescription("Edit RPE, currently $EmptyCellValue", substring = true)
            .assertIsDisplayed()
            .assert(hasClickAction())
            .performClick()
        compose.runOnIdle {
            assertEquals(AdjustType.RPE, tappedType)
            assertEquals("", tappedValue)
        }
    }

    @Test
    fun `tom rpe vises som lang tankestreg`() {
        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    Column {
                        UnifiedSetRow(
                            set = SetInput(
                                id = 7L,
                                plannedExerciseId = 1L,
                                setNumber = 1,
                                weight = 100.0,
                                reps = 5,
                                rpe = null,
                                isCompleted = false,
                                volume = 0.0,
                                estimated1RM = 0.0
                            ),
                            activeInputFlow = MutableStateFlow<ActiveInputTarget?>(null),
                            onToggleCompleted = {},
                            onUpdateSet = { _, _, _ -> },
                            onCellTap = { _, _ -> },
                            onDelete = {}
                        )
                    }
                }
            }
        }
        compose.onNodeWithContentDescription("Edit RPE, currently $EmptyCellValue", substring = true).assertIsDisplayed()
    }
}
