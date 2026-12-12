package com.example.mymenuapp.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.nav.BottomNavBar
import com.example.mymenuapp.nav.BottomNavDestination
import com.example.mymenuapp.nav.WorkoutLogTopBar
import com.example.mymenuapp.nav.bottomNavItems
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IronLogSecondaryButton
import com.example.mymenuapp.ui.components.IronLogTertiaryButton
import com.example.mymenuapp.ui.screens.training.log.ScaffoldUiState
import com.example.mymenuapp.ui.theme.IronLogTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Verificerer WCAG / M3 minimum touch target (48×48 dp) på interaktive kernekomponenter. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class AccessibilityBoundsTest {

    @get:Rule
    val compose = createComposeRule()

    private fun assertTouchTargetAtLeast48Dp(
        node: SemanticsNodeInteraction,
        label: String
    ) {
        node.assertExists()
        val bounds = node.getUnclippedBoundsInRoot()
        assertTrue(
            "$label width was ${bounds.width}, expected >= 48.dp",
            bounds.width >= 48.dp
        )
        assertTrue(
            "$label height was ${bounds.height}, expected >= 48.dp",
            bounds.height >= 48.dp
        )
    }

    @Test
    fun `action buttons meet 48dp minimum width and height`() {
        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        IronLogPrimaryButton(text = "OK", onClick = {})
                        IronLogSecondaryButton(text = "Edit", onClick = {})
                        IronLogTertiaryButton(text = "No", onClick = {})
                    }
                }
            }
        }
        compose.waitForIdle()

        assertTouchTargetAtLeast48Dp(compose.onNodeWithText("OK"), "IronLogPrimaryButton")
        assertTouchTargetAtLeast48Dp(compose.onNodeWithText("Edit"), "IronLogSecondaryButton")
        assertTouchTargetAtLeast48Dp(compose.onNodeWithText("No"), "IronLogTertiaryButton")
    }

    @Test
    fun `top bar menu and settings buttons meet 48dp minimum width and height`() {
        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    WorkoutLogTopBar(
                        title = "Today",
                        subtitle = "Upper A",
                        state = ScaffoldUiState(hasActiveWorkout = true),
                        canFinish = true,
                        onSettingsClick = {},
                        onFinishClick = {},
                        onEditTargetsClick = {},
                        onEditSetsClick = {},
                        onDeleteClick = {}
                    )
                }
            }
        }
        compose.waitForIdle()

        assertTouchTargetAtLeast48Dp(
            compose.onNodeWithContentDescription("More options"),
            "WorkoutLogTopBar menu button"
        )
        assertTouchTargetAtLeast48Dp(
            compose.onNodeWithContentDescription("Settings"),
            "WorkoutLogTopBar settings button"
        )
    }

    @Test
    fun `bottom nav tabs meet 48dp minimum width and height`() {
        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    BottomNavBar(
                        selectedTab = BottomNavDestination.Log,
                        onTabClick = {},
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
        compose.waitForIdle()

        bottomNavItems.forEach { destination ->
            assertTouchTargetAtLeast48Dp(
                compose.onNodeWithText(destination.label),
                "BottomNav tab ${destination.label}"
            )
        }
    }
}
