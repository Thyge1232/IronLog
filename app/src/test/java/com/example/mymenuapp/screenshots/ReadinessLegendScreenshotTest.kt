package com.example.mymenuapp.screenshots

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.ui.components.IndustrialSectionCard
import com.example.mymenuapp.ui.screens.analytics.ReadinessChannels
import com.example.mymenuapp.ui.screens.analytics.ReadinessLegend
import com.example.mymenuapp.ui.theme.ChartLine
import com.example.mymenuapp.ui.theme.ChartSleep
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SignalOrange
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The readiness legend at the font scale almost everyone actually reads it at.
 *
 * `LargeFontWrapScreenshotTest` pins the 1.3 case this round fixed. This one exists because that
 * fix swapped the legend's container — `Row` became `FlowRow` — and a container swap that is only
 * ever photographed in its wrapped state proves nothing about the state the lifter sees. All three
 * items fit on one line here, which is the assertion the picture makes: `FlowRow` lays them out
 * exactly as `Row` did when nothing needs to wrap.
 *
 * The one property that did NOT survive the swap literally is `Row`'s
 * `verticalAlignment = CenterVertically`; `FlowRow` aligns items within a line separately. It is
 * moot — every item is a `Row` of a key and one line of `labelSmall`, so the three have equal
 * height — but "moot" was a reading of the code, and this is the measurement of it.
 *
 * **Light only.** Geometry is what this round changed, and it does not vary with the colour
 * scheme. The legend's colours genuinely do — `ChartSleep` has separate light and dark values —
 * but that gap predates this round and is logged as a candidate finding rather than filled here.
 *
 * `IndustrialSectionCard`, not `AnalyticsCard`: the latter is private and delegates to this one in
 * a single line, so the width the legend is measured in is the real one.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class ReadinessLegendScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `readiness legend`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = ScreenPadding)) {
                        IndustrialSectionCard(
                            title = "Reported Readiness",
                            modifier = Modifier.fillMaxWidth().padding(horizontal = ScreenPadding)
                        ) {
                            ReadinessLegend(
                                channels = ReadinessChannels(
                                    fatigue = true,
                                    stress = true,
                                    sleep = true
                                ),
                                fatigueColor = ChartLine,
                                stressColor = SignalOrange,
                                sleepColor = ChartSleep
                            )
                        }
                    }
                }
            }
        }
        compose.onRoot().captureRoboImage("src/test/screenshots/readiness-legend.png")
    }
}
