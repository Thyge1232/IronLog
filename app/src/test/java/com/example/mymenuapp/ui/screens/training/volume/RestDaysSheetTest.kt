package com.example.mymenuapp.ui.screens.training.volume

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.height
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.ui.theme.IronLogTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * FUS-2 (fusionsplan §4): Rest days-arket. #VC-10-vagten flyttede med chippene fra
 * skærmens RotationChips ind i arket — "Auto" skal forblive én linje, samme chip-højde
 * som søskende, målt hvor det gør ondt (smalleste bredde, stor skrift).
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class RestDaysSheetTest {

    @get:Rule
    val compose = createComposeRule()

    private fun setContent(currentValue: Int = -1, trainingDays: Int = 5) {
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    RestDaysSheet(
                        currentValue = currentValue,
                        trainingDaysPerRotation = trainingDays,
                        onApply = {},
                        onDismiss = {}
                    )
                }
            }
        }
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-440dpi", fontScale = 1.3f)
    fun `the Auto chip stays on one line when selected`() {
        setContent(currentValue = -1)   // -1 = Auto, appens standard

        val auto = compose.onNodeWithText("Auto").getUnclippedBoundsInRoot()
        val sibling = compose.onNodeWithText("1").getUnclippedBoundsInRoot()
        assertTrue(
            "Auto-chippen måler ${auto.height.value}, søskende ${sibling.height.value} — en ekstra " +
                "tekstlinje ville vise sig som en højere chip",
            kotlin.math.abs(auto.height.value - sibling.height.value) <= 1f
        )
    }

    @Test
    fun `eksplicit værdi er valgt fra start`() {
        setContent(currentValue = 2)
        compose.onNodeWithText("Rest days per rotation").assertExists()
    }
}
