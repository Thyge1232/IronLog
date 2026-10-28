package com.example.mymenuapp.ui.screens.training.volume

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodes
import androidx.compose.ui.test.onNode
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.domain.volume.CyclePlan
import com.example.mymenuapp.ui.theme.IronLogTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Ugerne er tabs for TalkBack, ikke en progressbar (DS-009e). */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class CycleStripA11yTest {

    @get:Rule
    val compose = createComposeRule()

    private fun render(selectedIndex: Int = 2) {
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                CycleStrip(
                    cycle = CyclePlan.cycle,
                    selectedIndex = selectedIndex,
                    currentIndex = null,
                    onSelect = {}
                )
            }
        }
    }

    @Test
    fun `every week is a tab and only the selected one is marked`() {
        render(selectedIndex = 2)

        val tabs = compose.onAllNodes(
            SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)
        )
        tabs.assertCountEquals(CyclePlan.cycle.size)
        compose.onNode(
            SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab) and isSelected()
        ).assertExists()
    }

    @Test
    fun `the progress bar semantics are gone`() {
        render()

        compose.onAllNodes(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)
        ).assertCountEquals(0)
    }

    @Test
    fun `a tab names block, week in block and cycle week`() {
        render(selectedIndex = 2)

        compose.onNodeWithContentDescription("Accumulation, Week 3 of 4, Cycle 3 of 10")
            .assertExists()
    }
}
