package com.example.mymenuapp.ui.screens.analytics

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.domain.ai.ExportConfig
import com.example.mymenuapp.domain.ai.Granularity
import com.example.mymenuapp.ui.theme.IronLogTheme
import java.io.File
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class AiExportExercisePickerSheetTest {

    @get:Rule
    val compose = createComposeRule()

    private val today = LocalDate.of(2026, 10, 27)

    private val state = AiExportUiState(
        today = today,
        availableExercises = listOf(
            ExerciseOption(id = 1L, name = "Bench Press", sessionCount = 5, equipment = "BARBELL"),
            ExerciseOption(id = 2L, name = "Back Squat", sessionCount = 3, equipment = "BARBELL")
        ),
        config = ExportConfig(
            strengthTrendExerciseIds = setOf(1L),
            granularity = Granularity.Summary,
            dateRange = today.minusWeeks(12) to today
        )
    )

    private fun setSheet(onClearAll: () -> Unit = {}) {
        compose.setContent {
            IronLogTheme {
                AiExportExercisePickerSheet(
                    uiState = state,
                    onSearch = {},
                    onToggle = { _, _ -> },
                    onSelectActive = {},
                    onClearAll = onClearAll,
                    onDismiss = {},
                    snackbarHostState = remember { SnackbarHostState() }
                )
            }
        }
    }

    @Test
    fun `clear all asks before the selection is emptied`() {
        var cleared = 0
        setSheet(onClearAll = { cleared++ })

        compose.onNodeWithText("Clear all").performClick()

        compose.onNodeWithText("Clear all selected exercises?").assertIsDisplayed()
        compose.onNodeWithText("The selected exercises are removed from the export.")
            .assertIsDisplayed()
        assertEquals("Clear all må ikke tømme valget før bekræftelse", 0, cleared)
    }

    @Test
    fun `confirming the dialog clears the selection once`() {
        var cleared = 0
        setSheet(onClearAll = { cleared++ })

        compose.onNodeWithText("Clear all").performClick()
        compose.onNodeWithText("Clear").performClick()

        assertEquals(1, cleared)
        compose.onNodeWithText("Clear all selected exercises?").assertDoesNotExist()
    }

    @Test
    fun `dismissing the dialog keeps the selection and the sheet unchanged`() {
        var cleared = 0
        setSheet(onClearAll = { cleared++ })

        compose.onNodeWithText("Clear all").performClick()
        compose.onNodeWithText("Cancel").performClick()

        assertEquals(0, cleared)
        compose.onNodeWithText("Clear all selected exercises?").assertDoesNotExist()
        compose.onNodeWithText("Done · 1").assertIsDisplayed()
        compose.onNodeWithText("Search exercises").assertIsDisplayed()
    }

    @Test
    fun `the header carries the title and no subtitle`() {
        setSheet()

        compose.onNodeWithText("Trend exercises").assertIsDisplayed()
        compose.onNodeWithText("Shown in the Strength Trend section").assertDoesNotExist()
    }

    @Test
    fun `both selected and unselected rows show circle indicators`() {
        setSheet()

        compose.onAllNodesWithTag(AiPickerSelectionIndicatorTag, useUnmergedTree = true).assertCountEquals(2)
    }

    @Test
    fun `clear all is disabled when nothing is selected`() {
        val emptyState = state.copy(
            config = state.config.copy(strengthTrendExerciseIds = emptySet())
        )
        compose.setContent {
            IronLogTheme {
                AiExportExercisePickerSheet(
                    uiState = emptyState,
                    onSearch = {},
                    onToggle = { _, _ -> },
                    onSelectActive = {},
                    onClearAll = {},
                    onDismiss = {},
                    snackbarHostState = remember { SnackbarHostState() }
                )
            }
        }
        compose.onNodeWithText("Clear all").assertIsNotEnabled()
    }

    @Test
    fun `select logged is disabled when no exercises have sessions`() {
        val noLoggedState = state.copy(
            availableExercises = listOf(
                ExerciseOption(id = 1L, name = "Bench Press", sessionCount = 0, equipment = "BARBELL")
            )
        )
        compose.setContent {
            IronLogTheme {
                AiExportExercisePickerSheet(
                    uiState = noLoggedState,
                    onSearch = {},
                    onToggle = { _, _ -> },
                    onSelectActive = {},
                    onClearAll = {},
                    onDismiss = {},
                    snackbarHostState = remember { SnackbarHostState() }
                )
            }
        }
        compose.onNodeWithText("Select logged (0)").assertIsNotEnabled()
    }

    @Test
    fun `clear all uses neutral onSurfaceVariant color instead of error`() {
        val source = generateSequence(File("").absoluteFile) { it.parentFile }
            .map { File(it, SOURCE_PATH) }
            .firstOrNull { it.isFile }
        assertNotNull("AiExportExercisePickerSheet.kt skal kunne læses", source)

        val text = source!!.readText()
        val clearAllIndex = text.indexOf("Text(\"Clear all\"")
        assertTrue("Clear all-labelen skal findes i sheeten", clearAllIndex > 600)
        val clearAllBlock = text.substring(clearAllIndex - 600, clearAllIndex)
        assertTrue(
            "Clear all skal bruge neutral onSurfaceVariant",
            clearAllBlock.contains("colorScheme.onSurfaceVariant")
        )
        assertFalse(
            "Clear all må ikke bruge rød error-farve",
            clearAllBlock.contains("contentColor = MaterialTheme.colorScheme.error")
        )
    }

    private companion object {
        const val SOURCE_PATH =
            "app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AiExportExercisePickerSheet.kt"
    }
}
