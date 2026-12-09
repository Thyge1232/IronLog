package com.example.mymenuapp.screenshots

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.ui.screens.training.log.ActiveInputTarget
import com.example.mymenuapp.ui.screens.training.log.AdjustType
import com.example.mymenuapp.ui.screens.training.log.NextSetMarkerDescription
import com.example.mymenuapp.ui.screens.training.log.SetRoleLabel
import com.example.mymenuapp.ui.screens.training.log.UnifiedSetRow
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class WorkoutSetRowScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val loggedSet = SetInput(
        id = 1L,
        plannedExerciseId = 1L,
        setNumber = 1,
        weight = 100.0,
        reps = 6,
        rpe = 8.0f,
        isCompleted = true,
        volume = 600.0,
        estimated1RM = 120.0
    )

    private val nextSet = SetInput(
        id = 2L,
        plannedExerciseId = 1L,
        setNumber = 2,
        weight = 100.0,
        reps = 6,
        rpe = null,
        isCompleted = false,
        volume = 0.0,
        estimated1RM = 0.0
    )

    private val closedInput = MutableStateFlow<ActiveInputTarget?>(null)

    private val editingInput = MutableStateFlow<ActiveInputTarget?>(
        ActiveInputTarget(
            exerciseId = 1L,
            setId = nextSet.id,
            type = AdjustType.WEIGHT,
            currentValue = "100"
        )
    )

    private fun capture(name: String, dark: Boolean) {
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    Column(Modifier.padding(16.dp)) {
                        UnifiedSetRow(
                            set = loggedSet,
                            activeInputFlow = closedInput,
                            onToggleCompleted = {},
                            onUpdateSet = { _, _, _ -> },
                            onCellTap = { _, _ -> },
                            onDelete = {}
                        )
                        Spacer(Modifier.height(8.dp))
                        UnifiedSetRow(
                            set = nextSet,
                            isNextSet = true,
                            activeInputFlow = editingInput,
                            onToggleCompleted = {},
                            onUpdateSet = { _, _, _ -> },
                            onCellTap = { _, _ -> },
                            onDelete = {}
                        )
                    }
                }
            }
        }
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun `workout set row dark`() = capture("workout-set-row-dark", dark = true)

    @Test
    fun `workout set row light`() = capture("workout-set-row-light", dark = false)

    private val backoffSet = SetInput(
        id = 3L,
        plannedExerciseId = 1L,
        setNumber = 2,
        weight = 85.0,
        reps = 6,
        rpe = 7.0f,
        isCompleted = false,
        volume = 0.0,
        estimated1RM = 0.0
    )

    private fun showBackoff(dark: Boolean) {
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    Column(Modifier.padding(16.dp)) {
                        UnifiedSetRow(
                            set = backoffSet,
                            isNextSet = true,
                            activeInputFlow = closedInput,
                            onToggleCompleted = {},
                            onUpdateSet = { _, _, _ -> },
                            onCellTap = { _, _ -> },
                            onDelete = {},
                            setRole = SetRoleLabel(title = "Back-off", subtitle = "set 2 · 85 %")
                        )
                    }
                }
            }
        }
    }

    private fun captureBackoff(name: String, dark: Boolean) {
        showBackoff(dark)
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun `workout set row backoff light`() = captureBackoff("workout-set-row-backoff-light", dark = false)

    @Test
    fun `workout set row backoff dark`() = captureBackoff("workout-set-row-backoff-dark", dark = true)

    @Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 1.3f)
    @Test
    fun `workout set row backoff large font light`() =
        captureBackoff("workout-set-row-backoff-large-font-light", dark = false)

    @Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 1.3f)
    @Test
    fun `workout set row backoff large font dark`() =
        captureBackoff("workout-set-row-backoff-large-font-dark", dark = true)

    @Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 2.0f)
    @Test
    fun `workout set row backoff 2x light`() =
        captureBackoff("workout-set-row-backoff-2x-light", dark = false)

    @Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 2.0f)
    @Test
    fun `workout set row backoff 2x dark`() =
        captureBackoff("workout-set-row-backoff-2x-dark", dark = true)

    /** 72dp-kolonnen: forkortelsen må ikke klippes, og prikken har egen kolonne til venstre (A11Y-003). */
    private fun assertBackoffFits(title: String, subtitle: String, fullTitle: String) {
        showBackoff(dark = false)

        compose.onNodeWithContentDescription(fullTitle, useUnmergedTree = true).assertExists()
        assertWrappedWithoutClipping(title)
        assertWrappedWithoutClipping(subtitle)

        val marker = compose.onNodeWithContentDescription(NextSetMarkerDescription, useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        val titleBounds = compose.onNodeWithText(title, useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        assertTrue("markøren overlapper titlen", marker.right <= titleBounds.left)
    }

    @Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 1.3f)
    @Test
    fun `backoff label keeps percent unclipped and marker apart at 1_3x`() =
        assertBackoffFits(title = "B/O", subtitle = "2 · 85 %", fullTitle = "Back-off")

    @Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 2.0f)
    @Test
    fun `backoff label fits without clipping or marker overlap at 2x`() =
        assertBackoffFits(title = "B/O", subtitle = "2 · 85 %", fullTitle = "Back-off")

    private fun assertWrappedWithoutClipping(text: String) {
        val node = compose.onNodeWithText(text, useUnmergedTree = true)
        val layouts = mutableListOf<TextLayoutResult>()
        node.fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult]
            .action!!
            .invoke(layouts)
        val layout = layouts.first()

        assertFalse("$text klippes vandret", layout.didOverflowWidth)
        assertFalse("$text klippes lodret", layout.didOverflowHeight)
    }
}
