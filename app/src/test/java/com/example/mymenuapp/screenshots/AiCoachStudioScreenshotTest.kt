package com.example.mymenuapp.screenshots

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.domain.ai.ValidatedAiAction
import com.example.mymenuapp.domain.ai.ValidatedAiPatch
import com.example.mymenuapp.ui.screens.analytics.AiExportScreenContent
import com.example.mymenuapp.ui.screens.analytics.AiExportUiState
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class AiCoachStudioScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val today = LocalDate.of(2026, 3, 2)

    private val samplePatch = ValidatedAiPatch(
        summary = "Deload Bench Press and reduce JM Press volume",
        actions = listOf(
            ValidatedAiAction.AdjustTarget(
                id = "action_0",
                exerciseId = 1L,
                exerciseName = "Bench Press",
                currentTargetWeight = 125.0,
                newTargetWeight = 122.5,
                currentTargetReps = 3,
                newTargetReps = 3,
                currentTargetRpe = 9.0f,
                newTargetRpe = 8.5f,
                reason = "Deload 2.5 kg to reset momentum"
            ),
            ValidatedAiAction.AdjustSets(
                id = "action_1",
                slotId = 1002L,
                dayId = 10L,
                dayName = "Upper 1 - Strength",
                exerciseId = 2L,
                exerciseName = "JM Press Smith",
                currentSets = 2,
                newSets = 1,
                reason = "Reduce elbow fatigue"
            ),
            ValidatedAiAction.SwapExercise(
                id = "action_2",
                slotId = 1003L,
                dayId = 11L,
                dayName = "Lower 1 - Quads",
                currentExerciseId = 3L,
                currentExerciseName = "Back Squat",
                replacementExerciseId = 4L,
                replacementExerciseName = "Safety Bar Squat",
                reason = "Shoulder friendly variation"
            )
        )
    )

    private fun capture(name: String, dark: Boolean, state: AiExportUiState, initialTab: Int = 1) {
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                AiExportScreenContent(
                    uiState = state,
                    initialTab = initialTab,
                    onBack = {},
                    onImportTextChanged = {},
                    onParseClick = {},
                    onToggleAction = {},
                    onApplyActions = {}
                )
            }
        }
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun `ai coach studio import tab with diff card dark`() {
        val state = AiExportUiState(
            today = today,
            parsedPatch = samplePatch,
            selectedActionIds = setOf("action_0", "action_1", "action_2"),
            importedRawText = "AI Response with patch..."
        )
        capture("ai-coach-studio-import-diff-dark", dark = true, state = state, initialTab = 1)
    }

    @Test
    fun `ai coach studio import tab with diff card light`() {
        val state = AiExportUiState(
            today = today,
            parsedPatch = samplePatch,
            selectedActionIds = setOf("action_0", "action_1", "action_2"),
            importedRawText = "AI Response with patch..."
        )
        capture("ai-coach-studio-import-diff-light", dark = false, state = state, initialTab = 1)
    }

    @Test
    fun `ai coach studio import tab empty dark`() {
        val state = AiExportUiState(today = today)
        capture("ai-coach-studio-import-empty-dark", dark = true, state = state, initialTab = 1)
    }
}
