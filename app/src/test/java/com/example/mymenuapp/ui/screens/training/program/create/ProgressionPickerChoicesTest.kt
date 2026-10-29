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
        compose.onAllNodesWithText("Straight sets").assertCountEquals(0)
    }

    @Test
    fun `a stored HIT preset lights up Custom`() = assertCustomLit(ProgressionPreset.HIT_STANDARD)

    @Test
    fun `a stored Straight sets preset lights up Custom`() = assertCustomLit(ProgressionPreset.STRAIGHT_SETS)

    private fun assertCustomLit(stored: ProgressionPreset) {
        show(stored)
        compose.onNode(isSelectable() and hasText("Custom…", substring = true)).assertIsSelected()
    }
}
