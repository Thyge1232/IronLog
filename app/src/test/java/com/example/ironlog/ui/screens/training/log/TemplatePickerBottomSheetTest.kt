package com.example.ironlog.ui.screens.training.log

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.ironlog.data.models.ProgramTemplate
import com.example.ironlog.data.models.WorkoutDayTemplate
import com.example.ironlog.ui.theme.IronLogTheme
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

// Sticky header keyed on programme id, not name: duplicate names would share one key and crash SaveableStateHolder.
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class TemplatePickerBottomSheetTest {

    @get:Rule
    val compose = createComposeRule()

    private fun program(id: Long, name: String) = ProgramTemplate(
        id = id,
        name = name,
        createdAt = 0L
    )

    private fun day(id: Long, programId: Long, name: String) = WorkoutDayTemplate(
        id = id,
        programId = programId,
        name = name,
        orderIndex = 0
    )

    // Two programmes on one day: both headers and both days compose at once, the condition for a duplicate-key crash.
    private fun show(firstName: String, secondName: String) {
        val first = program(id = 1L, name = firstName)
        val second = program(id = 2L, name = secondName)
        compose.setContent {
            IronLogTheme {
                TemplatePickerBottomSheet(
                    programsWithDays = persistentMapOf(
                        first to persistentListOf(day(id = 10L, programId = 1L, name = "Day A")),
                        second to persistentListOf(day(id = 20L, programId = 2L, name = "Day B"))
                    ),
                    onDismiss = {},
                    onSelect = {},
                    targetDate = LocalDate.of(2026, 8, 14)
                )
            }
        }
    }

    // A duplicate programme name must render instead of throwing on a shared key.
    @Test
    fun `two programmes with one name both keep their sticky header`() {
        show(firstName = "Full Body", secondName = "Full Body")

        compose.onAllNodesWithText("Full Body").assertCountEquals(2)
        compose.onNodeWithText("Day A").assertExists()
        compose.onNodeWithText("Day B").assertExists()
    }

    // Control: distinct names through the identical fixture.
    @Test
    fun `two programmes with two names both keep their sticky header`() {
        show(firstName = "Full Body", secondName = "Upper Lower")

        compose.onNodeWithText("Full Body").assertExists()
        compose.onNodeWithText("Upper Lower").assertExists()
        compose.onNodeWithText("Day A").assertExists()
        compose.onNodeWithText("Day B").assertExists()
    }

    // A picker with nothing to pick says why instead of opening blank.
    @Test
    fun `a picker without any training day explains itself`() {
        compose.setContent {
            IronLogTheme {
                TemplatePickerBottomSheet(
                    programsWithDays = persistentMapOf(
                        program(id = 1L, name = "Empty") to persistentListOf<WorkoutDayTemplate>()
                    ),
                    onDismiss = {},
                    onSelect = {},
                    targetDate = LocalDate.of(2026, 8, 14)
                )
            }
        }

        compose.onNodeWithText("No templates yet").assertExists()
    }
}
