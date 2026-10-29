package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.WorkoutDayTemplate
import com.example.mymenuapp.ui.theme.IronLogTheme
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * S1's sticky header, keyed on the programme id rather than its name.
 *
 * S1 gave this sheet its first `LazyColumn`, and the header it pinned was keyed on
 * `program.name`. `ProgramTemplate.name` is a bare column (`ProgramDomain.kt:15`) with no unique
 * index anywhere in `data/local` and nothing in the builder validating it, while
 * `availableTemplatesByProgram` is keyed on the whole `ProgramTemplate` — so two programmes with
 * one name are two entries in the map and were two sticky headers with one key. Compose's
 * `SaveableStateHolder` throws when two items composed at the same time share a key, which takes
 * the sheet down rather than degrading it.
 *
 * The fix was committed without a test, and that is what this file is: until something can fail,
 * `key = "program-${program.id}"` is an assertion in a comment. Verified red by hand before it was
 * written — with the key put back to `program.name`, `two programmes with one name` fails and
 * `two programmes with two names` stays green, which is what locates the failure on the duplicate
 * rather than on the fixture.
 *
 * The pair is kept as a pair for that reason. The second test is the control: it renders the same
 * shape with distinct names, so a red first test cannot be blamed on the sheet simply failing to
 * render two programmes at all.
 *
 * Both days are asserted, not just the headers — a "fix" that deduplicated the groups by name
 * would keep the key unique and silently drop a whole programme's training days, which is the
 * failure the crash was protecting against.
 *
 * Existence, not `assertIsDisplayed`: the sheet renders into its own dialog window and Robolectric
 * gives that window no laid-out bounds, so every node in it reads as not displayed. Same reason as
 * `QuickExercisePickerSheetTest`.
 *
 * `createdAt` and `targetDate` are pinned so neither the fixture nor the subtitle moves with the
 * calendar.
 */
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

    /**
     * Two rows of one day each: both programmes, both headers and both days are composed at the
     * same time, which is the condition the duplicate key crashes on.
     */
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

    /**
     * The regression. Nothing stops two programmes from being called the same thing — a duplicate
     * is one press of "duplicate programme" away — and before the fix this composition threw
     * instead of rendering.
     */
    @Test
    fun `two programmes with one name both keep their sticky header`() {
        show(firstName = "Full Body", secondName = "Full Body")

        compose.onAllNodesWithText("Full Body").assertCountEquals(2)
        compose.onNodeWithText("Day A").assertExists()
        compose.onNodeWithText("Day B").assertExists()
    }

    /** Control: distinct names through the identical fixture. */
    @Test
    fun `two programmes with two names both keep their sticky header`() {
        show(firstName = "Full Body", secondName = "Upper Lower")

        compose.onNodeWithText("Full Body").assertExists()
        compose.onNodeWithText("Upper Lower").assertExists()
        compose.onNodeWithText("Day A").assertExists()
        compose.onNodeWithText("Day B").assertExists()
    }

    /** R6:LOGIC-019c: a picker with nothing to pick says why instead of opening blank. */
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
