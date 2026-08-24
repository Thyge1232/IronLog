package com.example.mymenuapp.ui.screens.training.volume

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.domain.volume.CyclePlan
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.example.mymenuapp.ui.theme.ScreenPadding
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

    /**
     * #VC-11: PEAK og DELOAD er begge 1-uges segmenter yderst til højre, så deres centrerede
     * positioner konvergerer. Ved fontScale 1,3 blev ordene tegnet oven i hinanden ("K" og "D"
     * i samme kolonne) — den gamle `coerceIn` klemte kun mod skærmkanten, aldrig mod naboen.
     * Kravet er nabo-adskillelse, ikke centrering: to labels må ikke overlappe på x-aksen.
     */
    @Test
    @Config(qualifiers = "w360dp-h640dp-440dpi", fontScale = 1.3f)
    fun `block labels never overlap at large font on a narrow screen`() = assertNoOverlap()

    /** Samme kontrol ved den anden dokumenterede bredde — fejlen fandtes i begge. */
    @Test
    @Config(qualifiers = "w393dp-h873dp-440dpi", fontScale = 1.3f)
    fun `block labels never overlap at large font on a normal screen`() = assertNoOverlap()

    private fun assertNoOverlap() {
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                // Stripen har ALDRIG hele skærmens bredde: VolumeCockpitScreen lægger den i
                // en IndustrialSectionCard bag ScreenPadding, altså 16dp skærm + 16dp kort i
                // hver side. Måles den fuldbredde, er kollisionen ~1dp i stedet for de ~60dp
                // goldenen viser, og testen bliver et svagere værn end fejlen fortjener.
                Box(modifier = Modifier.padding(horizontal = ScreenPadding + 16.dp)) {
                    CycleStrip(
                        cycle = CyclePlan.cycle,
                        segments = CyclePlan.blockSegments,
                        selectedIndex = 0,
                        currentIndex = null,
                        onSelect = {}
                    )
                }
            }
        }

        val bounds = CyclePlan.blockSegments.map { (label, _) ->
            compose.onNodeWithText(label).getUnclippedBoundsInRoot()
        }
        val root = compose.onRoot().getUnclippedBoundsInRoot()

        bounds.zipWithNext().forEachIndexed { i, (left, right) ->
            assertTrue(
                "label ${CyclePlan.blockSegments[i].first} slutter på ${left.right} men " +
                    "${CyclePlan.blockSegments[i + 1].first} begynder på ${right.left}",
                left.right.value <= right.left.value
            )
        }
        // Adskillelsen må ikke være købt ved at skubbe nogen ud over kanten.
        bounds.forEach {
            assertTrue("label starter uden for skærmen: ${it.left}", it.left.value >= -0.5f)
            assertTrue(
                "label slutter uden for skærmen: ${it.right} > ${root.right}",
                it.right.value <= root.right.value + 0.5f
            )
        }
    }
}
