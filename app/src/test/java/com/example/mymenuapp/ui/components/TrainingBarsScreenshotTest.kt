package com.example.mymenuapp.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.DayLabel
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.nav.RestTimerBar
import com.example.mymenuapp.ui.screens.training.log.DateStrip
import com.example.mymenuapp.ui.screens.training.log.MuscleVolume
import com.example.mymenuapp.ui.screens.training.log.NoWorkoutContent
import com.example.mymenuapp.ui.screens.training.log.RotationVolumeBar
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import kotlinx.collections.immutable.persistentListOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

@OptIn(ExperimentalRoborazziApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class TrainingBarsScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val today = LocalDate.of(2026, 10, 23)

    private fun capture(name: String, dark: Boolean, verify: () -> Unit = {}, content: @Composable () -> Unit) {
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    content()
                }
            }
        }
        compose.waitForIdle()
        verify()
        captureScreenRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun `date strip light`() = capture("k1-datestrip-light", dark = false, verify = ::assertTodaySelected) {
        DateStripSample()
    }

    @Test
    fun `date strip dark`() = capture("k1-datestrip-dark", dark = true, verify = ::assertTodaySelected) {
        DateStripSample()
    }

    // Tavlen viser valgt = i dag, så "Today"-label og cirkel peger på samme dato.
    private fun assertTodaySelected() {
        compose.onNodeWithContentDescription("Fri 23, today").assertIsSelected()
        compose.onNode(
            hasContentDescription("Fri 23, today") and
                SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "selected")
        ).assertExists()
    }

    @Test
    fun `date strip marks today and the selected day differently`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    DateStripSample(selectedDate = today.plusDays(1))
                }
            }
        }

        compose.onNodeWithText("Today").assertExists()
        compose.onNodeWithText("24").assertIsSelected()
        compose.onNodeWithText("23").assertIsNotSelected()
    }

    // #51: datoen læses som én sætning, og ✓/× annonceres som tilstand — kun for planlagte pas.
    @Test
    fun `date strip announces the day and its workout state`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    DateStripSample(selectedDate = today.plusDays(1))
                }
            }
        }

        compose.onNodeWithContentDescription("Fri 23, today").assertExists()
        compose.onNode(
            hasContentDescription("Mon 19") and
                SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "workout completed")
        ).assertExists()
        compose.onNode(
            hasContentDescription("Tue 20") and
                SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "missed")
        ).assertExists()
        compose.onNode(
            hasContentDescription("Sat 24") and
                SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "selected")
        ).assertExists()
    }

    // #64: tom valgt dag annonceres som "selected" alene; "workout completed" kræver et gennemført pas.
    @Test
    fun `date strip selected empty day is not announced as completed`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    DateStripSample(selectedDate = today.plusDays(1))
                }
            }
        }

        compose.onNode(
            hasContentDescription("Sat 24") and
                SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "selected")
        ).assertExists()
        compose.onNode(
            hasContentDescription("Sat 24") and
                SemanticsMatcher.expectValue(
                    SemanticsProperties.StateDescription,
                    "selected, workout completed"
                )
        ).assertDoesNotExist()
    }

    // B9-14/B1-P2-2: legenden forklarer ✓/×/ring; dagenes egen semantik er uændret.
    @Test
    fun `date strip explains its status icons`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    DateStripSample(selectedDate = today.plusDays(1))
                }
            }
        }

        listOf("Done", "Missed", "Planned").forEach { label ->
            compose.onNodeWithText(label).assertExists()
        }
        compose.onNodeWithContentDescription("Fri 23, today").assertExists()
    }

    @Test
    fun `rest timer light`() = capture("k1-resttimer-light", dark = false) { RestTimerSample() }

    @Test
    fun `rest timer dark`() = capture("k1-resttimer-dark", dark = true) { RestTimerSample() }

    @Test
    fun `muscle bar light`() = capture("k1-musclebar-light", dark = false) { MuscleBarSample() }

    @Test
    fun `muscle bar dark`() = capture("k1-musclebar-dark", dark = true) { MuscleBarSample() }

    @Test
    @Config(sdk = [34], qualifiers = "w360dp-h873dp-440dpi", fontScale = 1.3f)
    fun `muscle bar 360dp light`() =
        capture("k1-musclebar-360dp-light", dark = false) { MuscleBarSample() }

    // #65: 2×2-grid — alle fire celler på skærmen ved 360dp/1,3 uden vandret scroll.
    @Test
    @Config(sdk = [34], qualifiers = "w360dp-h873dp-440dpi", fontScale = 1.3f)
    fun `muscle bar is a two by two grid at 360dp`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    MuscleBarSample()
                }
            }
        }

        val chest = compose.onNodeWithText("Chest").getUnclippedBoundsInRoot()
        val triceps = compose.onNodeWithText("Triceps").getUnclippedBoundsInRoot()
        val back = compose.onNodeWithText("Back").getUnclippedBoundsInRoot()
        val quads = compose.onNodeWithText("Quads").getUnclippedBoundsInRoot()

        assertEquals("Chest og Triceps deler første række", chest.top.value, triceps.top.value, 0.5f)
        assertEquals("Back og Quads deler anden række", back.top.value, quads.top.value, 0.5f)
        assertTrue("Triceps står i højre kolonne", triceps.left.value > chest.left.value)
        assertTrue("Back står under Chest", back.top.value > chest.top.value)

        listOf("Chest", "Triceps", "Back", "Quads").forEach { muscle ->
            compose.onNodeWithText(muscle).assertIsDisplayed()
            val bounds = compose.onNodeWithText(muscle).getUnclippedBoundsInRoot()
            assertTrue("$muscle må ikke klippes af skærmkanten", bounds.right.value <= 360f)
        }
        compose.onNodeWithText("2/8 sets").assertIsDisplayed()
        compose.onNodeWithText("4/4 sets").assertIsDisplayed()
    }

    @Test
    fun `empty day names the planned workout in the subtitle, not on the action`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    NoWorkoutContent(
                        date = today.minusDays(1),
                        isToday = false,
                        isFuture = false,
                        plannedDayType = "Legs A",
                        rotationDays = 4,
                        onStart = {},
                        onImportFromProgram = {},
                        onCopyFromHistory = {},
                        onGoToToday = {}
                    )
                }
            }
        }

        // R4:UX-002: den planlagte dag nævnes i underteksten; handlingen må ikke love en anden
        // dags skabelon ("Log Legs A" oprettede dagens pas på den forkerte dato).
        compose.onNodeWithText("Legs A was planned for this day. No sets were recorded.").assertExists()
        compose.onNodeWithText("Log Legs A").assertDoesNotExist()
        compose.onNodeWithText("Log it now").assertExists()
    }

    @Test
    fun `empty day keeps the generic log action without a planned workout`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    NoWorkoutContent(
                        date = today.minusDays(1),
                        isToday = false,
                        isFuture = false,
                        plannedDayType = null,
                        rotationDays = 4,
                        onStart = {},
                        onImportFromProgram = {},
                        onCopyFromHistory = {},
                        onGoToToday = {}
                    )
                }
            }
        }

        compose.onNodeWithText("Log it now").assertExists()
    }

    @Composable
    private fun DateStripSample(selectedDate: LocalDate = today) {
        DateStrip(
            today = today,
            selectedDate = selectedDate,
            dayLabels = mapOf(
                today.minusDays(4) to DayLabel(dayType = "Push A", isCompleted = true),
                today.minusDays(3) to DayLabel(dayType = "Pull A", isCompleted = false),
                today.minusDays(1) to DayLabel(dayType = "Legs A", isCompleted = false),
                today to DayLabel(dayType = "Push B", isCompleted = false)
            ),
            onDateSelected = {}
        )
    }

    @Composable
    private fun RestTimerSample() {
        Column(modifier = Modifier.fillMaxSize()) {
            Spacer(Modifier.weight(1f))
            RestTimerBar(
                secondsRemaining = 102,
                selectedDuration = 150,
                onPresetSelected = {},
                onSub30 = {},
                onAdd30 = {},
                onSkip = {}
            )
        }
    }

    @Composable
    private fun MuscleBarSample() {
        Column(modifier = Modifier.fillMaxSize()) {
            RotationVolumeBar(
                muscleVolumes = persistentListOf(
                    MuscleVolume(muscleGroup = MuscleGroup.CHEST, hardSetsDone = 2, weeklyTarget = 8),
                    MuscleVolume(muscleGroup = MuscleGroup.TRICEPS, hardSetsDone = 4, weeklyTarget = 4),
                    MuscleVolume(muscleGroup = MuscleGroup.BACK, hardSetsDone = 6, weeklyTarget = 12),
                    MuscleVolume(muscleGroup = MuscleGroup.QUADS, hardSetsDone = 10, weeklyTarget = 10)
                )
            )
        }
    }
}
