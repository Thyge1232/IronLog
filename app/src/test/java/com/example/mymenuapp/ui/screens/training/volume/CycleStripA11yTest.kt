package com.example.mymenuapp.ui.screens.training.volume

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.domain.volume.CyclePlan
import com.example.mymenuapp.ui.theme.IronLogTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** CycleStrip eksponeres som én scrubber med ProgressBarRangeInfo og SetProgress (AP-21). */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class CycleStripA11yTest {

    @get:Rule
    val compose = createComposeRule()

    private fun render(selectedIndex: Int = 2, onSelect: (Int) -> Unit = {}) {
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                CycleStrip(
                    cycle = CyclePlan.cycle,
                    selectedIndex = selectedIndex,
                    currentIndex = null,
                    onSelect = onSelect
                )
            }
        }
    }

    @Test
    fun `track exposes range info state description and setProgress without per-week tabs`() {
        var selected by mutableIntStateOf(2)
        render(selectedIndex = selected, onSelect = { selected = it })

        compose.onAllNodes(
            SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)
        ).assertCountEquals(0)

        compose.onNodeWithTag(CycleStripTrackTag)
            .assert(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.ProgressBarRangeInfo,
                    ProgressBarRangeInfo(2f, 0f..9f, 8)
                )
            )
            .assert(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.StateDescription,
                    "Accumulation, Week 3 of 4, Cycle 3 of 10"
                )
            )
            .performSemanticsAction(SemanticsActions.SetProgress) { action ->
                action(5f)
            }

        assertEquals(5, selected)
    }

    @Test
    fun `decorative axis numbers and block labels are hidden from talkback`() {
        render(selectedIndex = 2)

        val hidden = SemanticsMatcher.keyIsDefined(SemanticsProperties.HideFromAccessibility)
        compose.onNodeWithText("ACC").assert(hidden)
        compose.onNodeWithText("INT").assert(hidden)
        compose.onNodeWithText("1").assert(hidden)
    }
}
