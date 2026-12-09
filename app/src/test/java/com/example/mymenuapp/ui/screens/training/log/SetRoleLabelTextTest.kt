package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.ui.theme.IronLogTheme
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class SetRoleLabelTextTest {

    @get:Rule
    val compose = createComposeRule()

    private fun item(strategy: ProgressionStrategy.RpeAuto) = ExerciseWithSets(
        clientId = "ex_bench_1",
        exercise = PlannedExercise(
            id = 101L,
            exerciseId = 2L,
            workoutId = 10L,
            order = 0,
            targetSets = 1,
            targetReps = 8,
            targetWeight = 100.0
        ),
        template = Exercise(id = 2L, name = "Bench Press", isCustom = false),
        sets = persistentListOf(
            SetInput(
                id = 1001L, plannedExerciseId = 101L, setNumber = 1,
                weight = 100.0, reps = 8, rpe = 7.5f, volume = 800.0, estimated1RM = 127.0
            ),
            SetInput(
                id = 1002L, plannedExerciseId = 101L, setNumber = 2,
                weight = 85.0, reps = 8, rpe = 7f, volume = 0.0, estimated1RM = 0.0
            ),
            SetInput(
                id = 1003L, plannedExerciseId = 101L, setNumber = 3,
                weight = 85.0, reps = 8, rpe = 7f, volume = 0.0, estimated1RM = 0.0
            )
        ),
        progressionStrategy = strategy,
        targetDisplay = "→ 100 kg × 8 @ 7.5"
    )

    private fun show(item: ExerciseWithSets) {
        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    ExerciseGridCard(
                        item = item,
                        activeFocusTarget = null,
                        isExpanded = true,
                        onToggleExpand = {},
                        activeInputFlow = remember { MutableStateFlow<ActiveInputTarget?>(null) },
                        onCellTap = { _, _, _, _ -> },
                        onLogSet = { _, _ -> },
                        onUpdateSet = { _, _, _, _ -> },
                        onSwap = {},
                        onAddSet = {},
                        onDeleteSet = {},
                        onDeleteExercise = {},
                        onSaveNotes = {},
                        today = LocalDate.of(2026, 10, 28)
                    )
                }
            }
        }
    }

    @Test
    fun `a back-off strategy labels the top set and the back-offs`() {
        show(
            item(
                ProgressionStrategy.RpeAuto(
                    targetReps = 8, targetRpe = 7.5f, backoffPercentage = 0.85f,
                    backoffSetCount = 2, smallestIncrementKg = 2.5f
                )
            )
        )

        compose.onNodeWithText("Top set").assertIsDisplayed()
        compose.onNodeWithText("set 1").assertIsDisplayed()
        compose.onAllNodesWithText("Back-off").assertCountEquals(2)
        compose.onNodeWithText("2 · 85% of 100 kg").assertIsDisplayed()
        compose.onNodeWithText("3 · 85% of 100 kg").assertIsDisplayed()
        compose.onNodeWithText("· then 2 back-offs at 85%", substring = true).assertExists()
    }

    @Test
    @Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 1.5f)
    fun `at large font back-off rows keep set numbers without space before percent`() {
        show(
            item(
                ProgressionStrategy.RpeAuto(
                    targetReps = 8, targetRpe = 7.5f, backoffPercentage = 0.85f,
                    backoffSetCount = 2, smallestIncrementKg = 2.5f
                )
            )
        )

        compose.onAllNodesWithText("B/O").assertCountEquals(2)
        compose.onNodeWithText("2 · 85%").assertIsDisplayed()
        compose.onNodeWithText("3 · 85%").assertIsDisplayed()
    }

    @Test
    fun `without back-offs the row keeps its set number and no label`() {
        show(
            item(
                ProgressionStrategy.RpeAuto(
                    targetReps = 8, targetRpe = 7.5f, backoffPercentage = 0f,
                    backoffSetCount = 0, smallestIncrementKg = 2.5f
                )
            )
        )

        compose.onAllNodesWithText("Top set").assertCountEquals(0)
        compose.onAllNodesWithText("Back-off").assertCountEquals(0)
        compose.onNodeWithText("1").assertIsDisplayed()
    }
}
