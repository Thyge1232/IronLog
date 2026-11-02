package com.example.mymenuapp.nav

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.ui.theme.IronLogTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** UX-003: bundpladsen har samme højde, uanset om hvile- eller afslut-baren vises. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class WorkoutBottomSlotTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `hvilebaren fylder hele bundpladsen`() {
        showSlot(WorkoutBottomSlotContent.RestTimer)
        assertSlotHeight()
    }

    @Test
    fun `afslut-baren fylder ikke mere end hvilebaren`() {
        showSlot(WorkoutBottomSlotContent.Finish)
        assertSlotHeight()
    }

    @Test
    fun `den rigtige afslut-bar holder sig inden for bundpladsen`() {
        compose.setContent {
            IronLogTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Spacer(Modifier.weight(1f))
                        WorkoutBottomSlot(
                            content = WorkoutBottomSlotContent.Finish,
                            restBar = { TimerBarStandIn(height = 72.dp) },
                            finishBar = { FinishWorkoutBar(loggedSetCount = 1, onFinish = {}) }
                        )
                    }
                }
            }
        }
        assertSlotHeight()
        val slot = compose.onNodeWithTag(WorkoutBottomSlotTag).getUnclippedBoundsInRoot()
        val finish = compose.onNodeWithText("Finish workout").getUnclippedBoundsInRoot()
        assertTrue(
            "afslut-baren rager ud under bundpladsen",
            finish.bottom <= slot.bottom + 0.5.dp
        )
    }

    @Test
    fun `bundpladsen vokser ved 2_0, saa hvilebaren ikke klippes`() {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = density.density, fontScale = 2f)
            ) {
                IronLogTheme {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Spacer(Modifier.weight(1f))
                            WorkoutBottomSlot(
                                content = WorkoutBottomSlotContent.RestTimer,
                                restBar = {
                                    RestTimerBar(
                                        secondsRemaining = 102,
                                        selectedDuration = 150,
                                        onPresetSelected = {},
                                        onAdd30 = {},
                                        onSkip = {}
                                    )
                                },
                                finishBar = { TimerBarStandIn(height = 68.dp) }
                            )
                        }
                    }
                }
            }
        }
        val slot = compose.onNodeWithTag(WorkoutBottomSlotTag).getUnclippedBoundsInRoot()
        assertTrue(
            "bundpladsen blev ${slot.height.value}dp og klipper hvilebaren ved 2,0",
            slot.height > WorkoutBottomSlotHeight
        )
        val skip = compose.onNodeWithText("Skip").getUnclippedBoundsInRoot()
        assertTrue(
            "'Skip' rager ud under bundpladsen",
            skip.bottom <= slot.bottom + 0.5.dp
        )
    }

    private fun assertSlotHeight() {
        val slot = compose.onNodeWithTag(WorkoutBottomSlotTag).getUnclippedBoundsInRoot()
        assertEquals(
            "bundpladsen skal holde ${WorkoutBottomSlotHeight.value}dp",
            WorkoutBottomSlotHeight.value,
            slot.height.value,
            0.5f
        )
    }

    private fun showSlot(content: WorkoutBottomSlotContent) {
        compose.setContent {
            IronLogTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Spacer(Modifier.weight(1f))
                        WorkoutBottomSlot(
                            content = content,
                            restBar = { TimerBarStandIn(height = 72.dp) },
                            finishBar = { TimerBarStandIn(height = 68.dp) }
                        )
                    }
                }
            }
        }
    }

    @Composable
    private fun TimerBarStandIn(height: Dp) {
        Box(modifier = Modifier.fillMaxWidth().height(height))
    }
}
