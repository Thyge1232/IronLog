package com.example.ironlog.ui.screens.training.volume

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.ironlog.domain.BlockType
import com.example.ironlog.domain.volume.CyclePlan
import com.example.ironlog.ui.theme.IronLogTheme
import com.example.ironlog.ui.theme.ScreenPadding
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// Week chip at fontScale 1.3: one line with ellipsis, no overlap with the arrows.
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h640dp-440dpi", fontScale = 1.3f)
class CycleStripTest {

    @get:Rule
    val compose = createComposeRule()

    private val selected = mutableIntStateOf(0)

    private fun render(dark: Boolean = false) {
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    Box(modifier = Modifier.padding(horizontal = ScreenPadding)) {
                        CycleStrip(
                            cycle = CyclePlan.cycle,
                            selectedIndex = selected.intValue,
                            currentIndex = null,
                            onSelect = { selected.intValue = it }
                        )
                    }
                }
            }
        }
    }

    @Test
    fun `week chip stays on one line for every week`() {
        render()

        CyclePlan.cycle.indices.forEach { i ->
            compose.runOnIdle { selected.intValue = i }
            val chip = compose.onNodeWithText(" · W", substring = true).getUnclippedBoundsInRoot()
            // Two lines = 2 x 16sp x 1.3 ≈ 41.6dp; one line + 8dp vertical padding ≈ 28.8dp.
            assertTrue(
                "uge ${i + 1} står på flere linjer: ${chip.height}",
                chip.height <= 32.dp
            )
            val previous = compose.onNodeWithContentDescription("Previous week")
                .getUnclippedBoundsInRoot()
            val next = compose.onNodeWithContentDescription("Next week")
                .getUnclippedBoundsInRoot()
            assertTrue(
                "uge ${i + 1} overlapper Previous: ${chip.left} < ${previous.right}",
                chip.left >= previous.right - 0.5.dp
            )
            assertTrue(
                "uge ${i + 1} overlapper Next: ${chip.right} > ${next.left}",
                chip.right <= next.left + 0.5.dp
            )
        }
    }

    // Vertical drag must hit the scroll container; week 2 is not selected, so a tap fallback would reveal itself.
    @Test
    fun `vertical drag over a week scrolls instead of selecting the week`() {
        selected.intValue = 0
        lateinit var scroll: ScrollState
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                val state = rememberScrollState()
                scroll = state
                Column(
                    modifier = Modifier
                        .padding(horizontal = ScreenPadding)
                        .verticalScroll(state)
                ) {
                    Spacer(Modifier.height(240.dp))
                    CycleStrip(
                        cycle = CyclePlan.cycle,
                        selectedIndex = selected.intValue,
                        currentIndex = null,
                        onSelect = { selected.intValue = it }
                    )
                    Spacer(Modifier.height(400.dp))
                }
            }
        }

        compose.onNodeWithTag(CycleStripTrackTag)
            .performTouchInput { swipeUp() }

        assertEquals(0, selected.intValue)
        assertTrue("lodret drag nåede ikke scroll-containeren: ${scroll.value}", scroll.value > 0)
    }

    // One week step right: the finger lifts mid week 2, not on the edge between two weeks.
    @Test
    fun `horizontal drag over a week selects the week under the finger`() {
        selected.intValue = 0
        render()

        compose.onNodeWithTag(CycleStripTrackTag)
            .performTouchInput {
                val weekWidth = width / CyclePlan.cycle.size.toFloat()
                swipeRight(startX = weekWidth * 0.5f, endX = weekWidth * 1.5f)
            }

        assertEquals(1, selected.intValue)
    }

    @Test
    fun `long week chip at font scale 1_3 light`() = capture("cycle-strip-13-light", dark = false)

    @Test
    fun `long week chip at font scale 1_3 dark`() = capture("cycle-strip-13-dark", dark = true)

    private fun capture(name: String, dark: Boolean) {
        selected.intValue = CyclePlan.cycle.indexOfFirst {
            it.block == BlockType.INTENSIFICATION && it.weekInBlock == 3
        }
        render(dark = dark)
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }
}
