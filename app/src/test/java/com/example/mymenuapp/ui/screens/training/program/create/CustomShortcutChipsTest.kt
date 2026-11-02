package com.example.mymenuapp.ui.screens.training.program.create

import android.app.Application
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.ui.theme.IronLogTheme
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", application = Application::class)
class CustomShortcutChipsTest {

    @get:Rule
    val compose = createComposeRule()

    private val slot = ExerciseSlotDraft(
        id = 1L, exerciseId = 1L, exerciseName = "Bench Press", sets = "3", reps = "6",
        weight = "100", rpe = "8.0", progressionPreset = ProgressionPreset.CUSTOM,
        preferredIncrementKg = 2.5f
    )

    private fun show(
        current: ProgressionPreset,
        initialJson: String? = null,
        onShortcut: (ProgressionPreset) -> Unit = {}
    ) {
        compose.setContent {
            IronLogTheme {
                CustomProgressionBottomSheet(
                    jsonParser = Json { ignoreUnknownKeys = true },
                    initialJson = initialJson,
                    slot = slot,
                    onDismiss = {},
                    onSave = { _, _, _, _ -> },
                    currentPreset = current,
                    onApplyShortcut = onShortcut
                )
            }
        }
    }

    @Test
    fun `both shortcut chips exist and call the apply path`() {
        val applied = mutableListOf<ProgressionPreset>()
        show(ProgressionPreset.CUSTOM) { applied += it }

        CUSTOM_SHORTCUT_PRESETS.forEach { preset ->
            compose.onNodeWithText(preset.tagLabel()).performSemanticsAction(SemanticsActions.OnClick)
        }

        assertEquals(
            listOf(ProgressionPreset.HIT_STANDARD, ProgressionPreset.DOUBLE_PROGRESSION),
            applied
        )
    }

    @Test
    fun `the active shortcut is marked`() {
        show(ProgressionPreset.HIT_STANDARD)

        compose.onNodeWithText("Heavy top set").assertIsSelected()
    }

    @Test
    fun `a stored Double progression marks the Double progression chip`() {
        show(ProgressionPreset.DOUBLE_PROGRESSION)

        compose.onNodeWithText("Double progression").assertIsSelected()
    }

    // K3:DATA-10 + R9:LOGIC-017: et gemt top-sæt under 7 løftes til gulvet, fordi back-offs gulves ved 7.
    @Test
    fun `a legacy strategy json below the volume floor opens on RPE 7`() {
        val legacy = """{"targetRpe":6.5,"targetReps":8,"backoffPercentage":0.85,""" +
            """"backoffSetCount":1,"smallestIncrementKg":2.5}"""
        show(ProgressionPreset.CUSTOM, initialJson = legacy)

        compose.onNodeWithText("7").assertIsSelected()
        compose.onAllNodesWithText("6.5").assertCountEquals(0)
    }

    // R9:A11Y-006: intensiteten ombrydes i stedet for at gemme 70/75 % bag en vandret scroll.
    @Config(sdk = [34], qualifiers = "w360dp-h873dp-440dpi", fontScale = 2.0f)
    @Test
    fun `intensity chips wrap instead of scrolling at 2x`() {
        show(ProgressionPreset.CUSTOM)

        // FlowRow: a chip that does not fit moves to the next row, so none ends past the 360 dp screen.
        val rights = listOf("70%", "75%", "80%", "85%", "90%")
            .map { compose.onNodeWithText(it).getUnclippedBoundsInRoot().right.value }
        assertTrue("chips må ikke skjules uden for skærmen ved 2×: $rights", rights.all { it <= 360f })
        compose.onNodeWithText("independent of the block").assertExists()
    }
}
