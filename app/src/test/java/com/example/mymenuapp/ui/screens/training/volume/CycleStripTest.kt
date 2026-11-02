package com.example.mymenuapp.ui.screens.training.volume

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
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.volume.CyclePlan
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Ugechippen ved fontScale 1,3: én linje med ellipsis, uden overlap med pilene (fundregister §3-B7a). */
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
            // To linjer = 2 × 16sp × 1,3 ≈ 41,6dp; én linje + 8dp lodret padding ≈ 28,8dp.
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

    /** Lodret drag skal ramme scroll-containeren; uge 2 er ikke valgt, så et tab-fallback ville afsløre sig. */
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

        compose.onNodeWithContentDescription(weekDescription(2))
            .performTouchInput { swipeUp() }

        assertEquals(0, selected.intValue)
        assertTrue("lodret drag nåede ikke scroll-containeren: ${scroll.value}", scroll.value > 0)
    }

    /** Et ugestep til højre: fingeren slippes midt på uge 2, ikke på kanten mellem to uger. */
    @Test
    fun `horizontal drag over a week selects the week under the finger`() {
        selected.intValue = 0
        render()

        compose.onNodeWithContentDescription(weekDescription(1))
            .performTouchInput { swipeRight(startX = centerX, endX = centerX + width / CyclePlan.cycle.size) }

        assertEquals(1, selected.intValue)
    }

    private fun weekDescription(index: Int) =
        cycleWeekDescription(CyclePlan.cycle[index], index + 1, CyclePlan.cycle.size)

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
