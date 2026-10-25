package com.example.mymenuapp.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.nav.RestTimerBar
import com.example.mymenuapp.ui.theme.IronLogTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class RestTimerBarTest {

    @get:Rule
    val compose = createComposeRule()

    private fun show() {
        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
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
        }
    }

    @Test
    fun `minus 30 og plus 30 har samme affordance og DESIGN-hoejde`() {
        show()

        val minus = compose.onNodeWithText("−30").assertHeightIsAtLeast(56.dp).assertHasClickAction()
        val plus = compose.onNodeWithText("+30").assertHeightIsAtLeast(56.dp).assertHasClickAction()

        assertEquals(
            "−30 og +30 skal have samme hoejde (DESIGN.md:247)",
            minus.fetchSemanticsNode().size.height,
            plus.fetchSemanticsNode().size.height
        )
    }

    @Test
    fun `Skip er stadig en knap paa DESIGN-hoejde`() {
        show()

        compose.onNodeWithText("Skip").assertHeightIsAtLeast(56.dp).assertHasClickAction()
    }
}
