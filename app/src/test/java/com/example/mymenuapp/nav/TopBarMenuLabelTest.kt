package com.example.mymenuapp.nav

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.ui.screens.training.log.ScaffoldUiState
import com.example.mymenuapp.ui.theme.IronLogTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** UX-017: topmenuen lover ikke vægt × reps, når den åbner ugentlige sæt pr. muskel. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class TopBarMenuLabelTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `topmenuen navngiver ugentlige muskelmaal`() {
        var targetsClicks = 0
        compose.setContent {
            IronLogTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    WorkoutLogTopBar(
                        title = "Workout",
                        subtitle = null,
                        state = ScaffoldUiState(hasActiveWorkout = true),
                        canFinish = true,
                        onSettingsClick = {},
                        onFinishClick = {},
                        onEditTargetsClick = { targetsClicks++ },
                        onEditSetsClick = {},
                        onDeleteClick = {}
                    )
                }
            }
        }
        compose.onNodeWithContentDescription("More options").performClick()
        compose.onNodeWithText("Edit targets").assertDoesNotExist()
        compose.onNodeWithText("Weekly muscle targets").assertExists()
        compose.onNodeWithText("Weekly muscle targets").performClick()
        assertEquals(1, targetsClicks)
    }
}
