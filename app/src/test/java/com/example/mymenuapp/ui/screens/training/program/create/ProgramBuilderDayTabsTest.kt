package com.example.mymenuapp.ui.screens.training.program.create

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.ui.theme.IronLogTheme
import kotlinx.collections.immutable.persistentListOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

// #86d: "Add day" skal nås uden at rulle dagfanerne — også ved 7 dage på 360dp.
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w360dp-h640dp-440dpi")
class ProgramBuilderDayTabsTest {

    @get:Rule
    val compose = createComposeRule()

    private val dayNames = listOf(
        "Lower 1 — Squat",
        "Upper 1 — Bench",
        "Lower 2 — Deadlift",
        "Upper 2 — Press",
        "Lower 3 — Front Squat",
        "Upper 3 — Overhead",
        "Full body — Row"
    )

    private val sevenDays: List<WorkoutDayDraft> = dayNames.mapIndexed { index, name ->
        WorkoutDayDraft(id = index + 1L, name = name, exercises = persistentListOf())
    }

    private fun showSevenDays(onAddDay: () -> Unit = {}) {
        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    Box(Modifier.width(360.dp)) {
                        DayTabsRow(
                            days = sevenDays,
                            selectedDayId = 7L,
                            onSelect = {},
                            onAddDay = onAddDay,
                            onReorderDay = { _, _ -> },
                            onRenameDay = { _, _ -> },
                            onToggleRestDay = {},
                            onRequestDeleteDay = {}
                        )
                    }
                }
            }
        }
    }

    @Test
    fun `add day is reachable without scrolling at seven days and 360dp`() {
        var addClicks = 0
        showSevenDays(onAddDay = { addClicks++ })

        val addDay = compose.onNodeWithContentDescription("Add day").assertIsDisplayed()
        val bounds = addDay.getUnclippedBoundsInRoot()
        assertTrue(
            "Add day skal staa helt inde i 360dp: ${bounds.left} til ${bounds.right}",
            bounds.left.value >= -0.5f && bounds.right.value <= 360.5f
        )
        addDay.performClick()

        assertEquals("Add day skal kunne trykkes uden scroll", 1, addClicks)
    }

    @Test
    fun `day tabs keep 48dp height at seven days`() {
        showSevenDays()

        dayNames.forEach { name ->
            compose.onNodeWithText(name).assertHeightIsAtLeast(48.dp)
        }
    }

    // #111: dagene ombrydes, så alle syv fulde navne står inde i 360dp uden scroll.
    @Test
    fun `all seven day tabs are visible within 360dp without scrolling`() {
        showSevenDays()

        dayNames.forEach { name ->
            val bounds = compose.onNodeWithText(name).assertIsDisplayed().getUnclippedBoundsInRoot()
            assertTrue(
                "$name skal staa helt inde i 360dp: ${bounds.left} til ${bounds.right}",
                bounds.left.value >= -0.5f && bounds.right.value <= 360.5f
            )
        }
    }

    // T-03: den næste fane må aldrig ligge under "Add day" — "+" ligger i samme ombrydende række som fanerne (#111).
    @Test
    fun `add day does not overlap any day tab with three days`() {
        val threeDays = sevenDays.take(3)
        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    Box(Modifier.width(360.dp)) {
                        DayTabsRow(
                            days = threeDays,
                            selectedDayId = 1L,
                            onSelect = {},
                            onAddDay = {},
                            onReorderDay = { _, _ -> },
                            onRenameDay = { _, _ -> },
                            onToggleRestDay = {},
                            onRequestDeleteDay = {}
                        )
                    }
                }
            }
        }
        val add = compose.onNodeWithContentDescription("Add day").getUnclippedBoundsInRoot()
        dayNames.take(3).forEach { name ->
            val tab = compose.onNodeWithText(name).getUnclippedBoundsInRoot()
            val overlaps = tab.left < add.right && add.left < tab.right &&
                tab.top < add.bottom && add.top < tab.bottom
            assertTrue("Add day ($add) overlapper fanen $name ($tab)", !overlaps)
        }
    }

    @Config(sdk = [34], qualifiers = "w360dp-h640dp-440dpi", fontScale = 1.3f)
    @Test
    fun `at fontScale 1_3 day tabs use single-line scroll with fixed add button and clear selected day menu`() {
        var duplicatedDay: Long? = null
        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    Box(Modifier.width(360.dp)) {
                        DayTabsRow(
                            days = sevenDays,
                            selectedDayId = 7L,
                            onSelect = {},
                            onAddDay = {},
                            onReorderDay = { _, _ -> },
                            onRenameDay = { _, _ -> },
                            onToggleRestDay = {},
                            onRequestDeleteDay = {},
                            onDuplicateDay = { duplicatedDay = it }
                        )
                    }
                }
            }
        }

        val addDay = compose.onNodeWithContentDescription("Add day").assertIsDisplayed().getUnclippedBoundsInRoot()
        assertTrue(
            "Add day skal staa fast inde i 360dp ved 1.3x: ${addDay.left}..${addDay.right}",
            addDay.left.value >= -0.5f && addDay.right.value <= 360.5f
        )
        compose.onNodeWithText("Full body — Row · No exercises").assertIsDisplayed()
        compose.onNodeWithTag(DayTabsMenuTag).performClick()
        compose.onNodeWithText("Duplicate day").performClick()

        assertEquals(7L, duplicatedDay)
    }
}
