package com.example.ironlog.ui.screens.training.volume

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.ironlog.domain.volume.CyclePlan
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import com.example.ironlog.ui.theme.IronLogTheme
import com.example.ironlog.ui.theme.ScreenPadding
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// Week numbers 1..10 sit above their own bars in increasing order; the pill shows block and week.
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h640dp-440dpi")
class CycleStripLabelMappingTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `each week number sits over its own bar and status pill shows block details`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                CycleStrip(
                    cycle = CyclePlan.cycle,
                    selectedIndex = 0,
                    currentIndex = null,
                    onSelect = {}
                )
            }
        }

        // Centered status pill
        compose.onNodeWithText("Accumulation · Week 1/4").assertExists()

        val labels = (1..CyclePlan.cycle.size).map { it.toString() }
        val centers = labels.map { label ->
            val b = compose.onNodeWithText(label).getUnclippedBoundsInRoot()
            (b.left + b.right) / 2f
        }
        val rootBounds = compose.onRoot().getUnclippedBoundsInRoot()
        val rootWidth = rootBounds.right - rootBounds.left

        // The order is strictly increasing — week 1 before week 2 before week 3 ... week 10.
        centers.zipWithNext().forEach { (a, b) ->
            assertTrue("tal-centre skal stige: $a >= $b", a < b)
        }
        assertTrue("Uge 1 skal ligge i venstre fjerdedel", centers.first() < rootWidth / 4f)
        assertTrue("Uge 10 skal ligge i højre fjerdedel", centers.last() > rootWidth * 3f / 4f)
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-440dpi", fontScale = 1.3f)
    fun `week number labels never overlap at large font on a narrow screen`() = assertNoOverlap()

    // Same check at the other documented width.
    @Test
    @Config(qualifiers = "w393dp-h873dp-440dpi", fontScale = 1.3f)
    fun `week number labels never overlap at large font on a normal screen`() = assertNoOverlap()

    @Test
    fun `block boundaries are labelled under the bars (UX-021)`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                CycleStrip(
                    cycle = CyclePlan.cycle,
                    selectedIndex = 0,
                    currentIndex = null,
                    onSelect = {}
                )
            }
        }

        listOf("ACC", "INT", "PEAK", "DEL").forEach { code ->
            compose.onNodeWithText(code).assertExists()
        }
    }

    @Test
    fun `compact status pill keeps block, week and cycle`() {
        val week = CyclePlan.cycle[2]
        assertEquals(
            "Accumulation · Week 3/4",
            cycleStatusLabel(week, compact = false)
        )
        assertEquals(
            "ACC · W3/4",
            cycleStatusLabel(week, compact = true)
        )
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-440dpi", fontScale = 1.3f)
    fun `status pill stays on one line and keeps block and week at large text`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                Box(modifier = Modifier.padding(horizontal = ScreenPadding + 16.dp)) {
                    CycleStrip(
                        cycle = CyclePlan.cycle,
                        selectedIndex = 0,
                        currentIndex = null,
                        onSelect = {}
                    )
                }
            }
        }

        val pill = compose.onNodeWithText("ACC · W1/4")
            .getUnclippedBoundsInRoot()
        val root = compose.onRoot().getUnclippedBoundsInRoot()
        // Two lines would measure about 50dp; one line with 4dp padding measures about 29dp.
        assertTrue("pillen skal være én linje, var ${pill.height}", pill.height < 40.dp)
        assertTrue(
            "pillen må ikke klippes: ${pill.right} > ${root.right}",
            pill.right.value <= root.right.value + 0.5f
        )
    }

    private fun assertNoOverlap() {
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                Box(modifier = Modifier.padding(horizontal = ScreenPadding + 16.dp)) {
                    CycleStrip(
                        cycle = CyclePlan.cycle,
                        selectedIndex = 0,
                        currentIndex = null,
                        onSelect = {}
                    )
                }
            }
        }

        val labels = (1..CyclePlan.cycle.size).map { it.toString() }
        val bounds = labels.map { label ->
            compose.onNodeWithText(label).getUnclippedBoundsInRoot()
        }
        val root = compose.onRoot().getUnclippedBoundsInRoot()

        bounds.zipWithNext().forEachIndexed { i, (left, right) ->
            assertTrue(
                "uge ${i + 1} slutter på ${left.right} men uge ${i + 2} begynder på ${right.left}",
                left.right.value <= right.left.value
            )
        }
        // The separation must not be bought by pushing anyone past the edge.
        bounds.forEach {
            assertTrue("label starter uden for skærmen: ${it.left}", it.left.value >= -0.5f)
            assertTrue(
                "label slutter uden for skærmen: ${it.right} > ${root.right}",
                it.right.value <= root.right.value + 0.5f
            )
        }
    }
}
