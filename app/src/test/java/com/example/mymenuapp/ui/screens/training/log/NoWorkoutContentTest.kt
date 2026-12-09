package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.ui.theme.IronLogTheme
import kotlinx.collections.immutable.persistentListOf
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class NoWorkoutContentTest {

    @get:Rule
    val compose = createComposeRule()

    private val date = LocalDate.of(2026, 3, 4)

    private fun show(
        isFuture: Boolean,
        plannedDayType: String? = null,
        onStart: () -> Unit = {},
        isToday: Boolean = false,
        hasProgram: Boolean = true,
        hasWorkoutHistory: Boolean = true,
        nextUpDayName: String? = null,
        onStartNextUp: () -> Unit = {},
        onCreateProgram: () -> Unit = {},
        nextUpPreview: NextUpPreview? = null,
        isRestDay: Boolean = false
    ) {
        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    NoWorkoutContent(
                        date = date,
                        isToday = isToday,
                        isFuture = isFuture,
                        plannedDayType = plannedDayType,
                        rotationDays = 8,
                        onStart = onStart,
                        onImportFromProgram = {},
                        onCopyFromHistory = {},
                        onGoToToday = {},
                        hasProgram = hasProgram,
                        hasWorkoutHistory = hasWorkoutHistory,
                        nextUpDayName = nextUpDayName,
                        onStartNextUp = onStartNextUp,
                        onCreateProgram = onCreateProgram,
                        nextUpPreview = nextUpPreview,
                        isRestDay = isRestDay
                    )
                }
            }
        }
    }

    @Test
    fun `a missed planned day offers to log it without naming another day's template`() {
        var started = false
        show(isFuture = false, plannedDayType = "Legs A", onStart = { started = true })

        compose.onNodeWithText("Log Legs A").assertDoesNotExist()
        compose.onNodeWithText("Log it now").assertIsDisplayed().performClick()
        assertTrue("the CTA opens the picker for this date", started)
    }

    @Test
    fun `a future empty day offers to add a workout`() {
        show(isFuture = true)

        compose.onNodeWithText("Add a workout").assertIsDisplayed()
    }

    @Test
    fun `without a program the empty day says so and hides the template source`() {
        var created = false
        show(isFuture = false, isToday = true, hasProgram = false, onCreateProgram = { created = true })

        compose.onNodeWithText("No workout yet").assertIsDisplayed()
        compose.onNodeWithText("Pick a program to plan your days, or log a workout by hand.").assertDoesNotExist()
        compose.onNodeWithText("Import template").assertDoesNotExist()
        // UX-025: syv seedede programmer ligger klar; "Create" lovede en blindgyde.
        compose.onNodeWithText("Pick a program").assertIsDisplayed().performClick()
        assertTrue("the CTA goes to the program picker", created)
    }

    // R7:UX-010
    @Test
    fun `without any logged workout the empty day hides copy from history`() {
        show(isFuture = true, hasWorkoutHistory = false)

        compose.onNodeWithText("Copy from history").assertDoesNotExist()
    }

    @Test
    fun `with a program an empty today names the next day and starts it`() {
        var started = false
        show(
            isFuture = false,
            isToday = true,
            nextUpDayName = "Pull A",
            onStartNextUp = { started = true }
        )

        compose.onNodeWithText("Next up: Pull A").assertIsDisplayed()
        compose.onNodeWithText("Start Pull A").assertIsDisplayed().performClick()
        assertTrue("the primary action starts the next day", started)
    }

    // LOGIC-009: "Next up" er en sekvens, ikke en hviledag.
    @Test
    fun `today with next up is a rotation step and not a rest day`() {
        show(isFuture = false, isToday = true, nextUpDayName = "Pull A")

        compose.onNodeWithText("8-day rotation").assertIsDisplayed()
        compose.onNodeWithText("Rest day · 8-day rotation").assertDoesNotExist()
    }

    // LOGIC-009: en fremtidig tom dag er ikke en hviledag.
    @Test
    fun `a future empty day says nothing is logged instead of rest day`() {
        show(isFuture = true)

        compose.onNodeWithText("Nothing logged yet").assertIsDisplayed()
        compose.onNodeWithText("Rest day · 8-day rotation").assertDoesNotExist()
        compose.onNodeWithText("Nothing planned").assertDoesNotExist()
    }

    @Test
    fun `rich next up preview card displays exercises, planned sets, muscles, and starts workout`() {
        var started = false
        val preview = NextUpPreview(
            dayId = 5L,
            dayName = "Push A",
            rotationDays = 6,
            exercises = persistentListOf(
                NextUpExercisePreview("Bench Press", targetSets = 3, targetReps = 6),
                NextUpExercisePreview("Overhead Press", targetSets = 4, targetReps = 8)
            ),
            targetMuscles = persistentListOf(MuscleGroup.CHEST, MuscleGroup.SHOULDERS)
        )
        show(
            isFuture = false,
            isToday = true,
            nextUpPreview = preview,
            onStartNextUp = { started = true }
        )

        compose.onNodeWithText("Next up: Push A").assertIsDisplayed()
        compose.onNodeWithText("6-day rotation").assertIsDisplayed()
        compose.onNodeWithText("Chest · Shoulders").assertIsDisplayed()
        compose.onNodeWithText("Bench Press").assertIsDisplayed()
        compose.onNodeWithText("3 × 6").assertIsDisplayed()
        compose.onNodeWithText("Overhead Press").assertIsDisplayed()
        compose.onNodeWithText("4 × 8").assertIsDisplayed()
        compose.onNodeWithText("Start Push A").assertIsDisplayed().performClick()
        assertTrue(started)
    }

    @Test
    fun `rest day shows discreet next up shortcut to train extra`() {
        var started = false
        show(
            isFuture = false,
            isToday = true,
            nextUpDayName = "Pull A",
            isRestDay = true,
            onStartNextUp = { started = true }
        )

        compose.onNodeWithText("Nothing planned").assertIsDisplayed()
        compose.onNodeWithText("Rest day · 8-day rotation").assertIsDisplayed()
        compose.onNodeWithText("Next up: Pull A").assertIsDisplayed().performClick()
        assertTrue(started)
    }

    @Test
    fun `missed past day does not show Next up shortcut even when nextUpDayName is passed`() {
        show(
            isFuture = false,
            isToday = false,
            plannedDayType = "Legs A",
            nextUpDayName = "Pull A"
        )

        compose.onNodeWithText("Legs A planned · no sets logged").assertIsDisplayed()
        compose.onNodeWithText("Next up: Pull A").assertDoesNotExist()
    }
}
