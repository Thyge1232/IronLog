package com.example.mymenuapp.ui.screens.training.volume

import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.domain.volume.CyclePlan
import com.example.mymenuapp.ui.theme.IronLogTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Label-mapping (A2 #5): hver bloklabel skal stå over SINE egne søjler — labels er
 * proportionale med segment-størrelserne (4/3/2/1), så ACC ligger til venstre,
 * DELOAD yderst til højre, og rækkefølgen er strengt stigende. En label der peger
 * på en anden bloks søjler er en mapping-løgn af samme klasse som tal-fusionen.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h640dp-440dpi")
class CycleStripLabelMappingTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `each block label sits over its own segment`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                CycleStrip(
                    cycle = CyclePlan.cycle,
                    segments = CyclePlan.blockSegments,
                    selectedIndex = 0,
                    currentIndex = null,
                    onSelect = {}
                )
            }
        }

        val labels = CyclePlan.blockSegments.map { (label, _) -> label }
        val centers = labels.map { label ->
            val b = compose.onNodeWithText(label).getUnclippedBoundsInRoot()
            (b.left + b.right) / 2f
        }
        val rootBounds = compose.onRoot().getUnclippedBoundsInRoot()
        val rootWidth = rootBounds.right - rootBounds.left

        // Rækkefølgen er strengt stigende — ACC før INT før PEAK før DELOAD.
        centers.zipWithNext().forEach { (a, b) ->
            assertTrue("label-centre skal stige: $a >= $b", a < b)
        }
        // ACC (4/10 af ugerne) ligger i venstre halvdel af skærmen; DELOAD (1/10) i den
        // yderste fjerdedel — før fixet stod DELOAD (lige-fordelt) over PEAK's søjler.
        assertTrue("ACC skal ligge i venstre halvdel", centers[0] < rootWidth / 2f)
        assertTrue("DELOAD skal ligge i højre fjerdedel", centers.last() > rootWidth * 3f / 4f)
    }
}
