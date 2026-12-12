package com.example.mymenuapp.ui.screens.training.program.create

import android.app.Application
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.ui.theme.IronLogTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", application = Application::class)
class ProgressionPickerChoicesTest {

    @get:Rule
    val compose = createComposeRule()

    private fun show(
        current: ProgressionPreset,
        onSelectPreset: (ProgressionPreset) -> Unit = {},
        onDismiss: () -> Unit = {}
    ) {
        compose.setContent {
            IronLogTheme {
                ProgressionSheet(
                    currentPreset = current,
                    exerciseName = "Bench Press",
                    onSelectPreset = onSelectPreset,
                    onDismiss = onDismiss
                )
            }
        }
    }

    @Test
    fun `picker shows the four PICKER_PRESETS choices and 7 increment chips`() {
        show(ProgressionPreset.BLOCK_DEFAULT)

        compose.onAllNodes(isSelectable()).assertCountEquals(PICKER_PRESETS.size + 7)
        compose.onAllNodesWithText("HIT Standard").assertCountEquals(0)
        compose.onAllNodesWithText("Double progression").assertCountEquals(0)
        listOf("Block sync", "Straight sets", "Manual", "Custom…").forEach { label ->
            compose.onNode(isSelectable() and hasText(label, substring = true)).assertExists()
        }
        listOf("0.25\u00A0kg", "0.5\u00A0kg", "1\u00A0kg", "1.25\u00A0kg", "2\u00A0kg", "2.5\u00A0kg", "5\u00A0kg").forEach { inc ->
            compose.onNode(isSelectable() and hasText(inc)).assertExists()
        }
    }

    @Test
    fun `a stored HIT preset lights up Custom`() = assertLit(ProgressionPreset.HIT_STANDARD, "Custom…")

    @Test
    fun `a stored Double progression preset lights up Custom`() =
        assertLit(ProgressionPreset.DOUBLE_PROGRESSION, "Custom…")

    @Test
    fun `a stored Straight sets preset lights up Straight sets`() =
        assertLit(ProgressionPreset.STRAIGHT_SETS, "Straight sets")

    @Test
    fun `selecting Double progression shortcut keeps ProgressionSheet open for Min and Max reps`() {
        var dismissed = 0
        var selected: ProgressionPreset? = null
        show(
            current = ProgressionPreset.CUSTOM,
            onSelectPreset = { selected = it },
            onDismiss = { dismissed++ }
        )

        compose.onNode(isSelectable() and hasText("Double progression")).performScrollTo().performClick()
        compose.waitForIdle()

        assertEquals(ProgressionPreset.DOUBLE_PROGRESSION, selected)
        assertEquals(0, dismissed)
    }

    private fun assertLit(stored: ProgressionPreset, label: String) {
        show(stored)
        compose.onNode(isSelectable() and hasText(label, substring = true)).assertIsSelected()
    }
}
