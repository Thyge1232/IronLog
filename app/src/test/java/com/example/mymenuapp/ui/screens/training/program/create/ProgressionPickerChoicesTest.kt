package com.example.mymenuapp.ui.screens.training.program.create

import android.app.Application
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.ui.theme.IronLogTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", application = Application::class)
class ProgressionPickerChoicesTest {

    @get:Rule
    val compose = createComposeRule()

    private fun show(current: ProgressionPreset) {
        compose.setContent {
            IronLogTheme {
                ProgressionStrategySheet(
                    currentPreset = current,
                    exerciseName = "Bench Press",
                    onSelectPreset = {},
                    onOpenCustom = {},
                    onDismiss = {}
                )
            }
        }
    }

    @Test
    fun `picker shows exactly the four PICKER_PRESETS choices`() {
        show(ProgressionPreset.BLOCK_DEFAULT)

        compose.onAllNodes(isSelectable()).assertCountEquals(PICKER_PRESETS.size)
        compose.onAllNodesWithText("HIT Standard").assertCountEquals(0)
        compose.onAllNodesWithText("Double progression").assertCountEquals(0)
        compose.onNode(isSelectable() and hasText("Straight sets", substring = true)).assertExists()
    }

    @Test
    fun `a stored HIT preset lights up Custom`() = assertLit(ProgressionPreset.HIT_STANDARD, "Custom…")

    @Test
    fun `a stored Double progression preset lights up Custom`() =
        assertLit(ProgressionPreset.DOUBLE_PROGRESSION, "Custom…")

    @Test
    fun `a stored Straight sets preset lights up Straight sets`() =
        assertLit(ProgressionPreset.STRAIGHT_SETS, "Straight sets")

    private fun assertLit(stored: ProgressionPreset, label: String) {
        show(stored)
        compose.onNode(isSelectable() and hasText(label, substring = true)).assertIsSelected()
    }
}
