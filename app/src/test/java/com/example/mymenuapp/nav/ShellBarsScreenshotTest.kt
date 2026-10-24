package com.example.mymenuapp.nav

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.ui.components.CompactIndustrialTopBar
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class ShellBarsScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `bottom nav holds four root tabs`() {
        assertEquals(
            listOf("Today", "Program", "Exercises", "Progress"),
            bottomNavItems.map { it.label }
        )
        assertEquals(
            listOf<Any>(
                Screen.WorkoutUnified,
                Screen.ProgramList,
                Screen.ExerciseLibrary(isSelectionMode = false),
                Screen.Analytics
            ),
            bottomNavItems.map { it.route }
        )
    }

    @Test
    fun `bottom nav log light`() = capture("nav-bottom-light", dark = false) {
        BottomNavSample(selectedTab = BottomNavDestination.Log)
    }

    @Test
    fun `bottom nav log dark`() = capture("nav-bottom-dark", dark = true) {
        BottomNavSample(selectedTab = BottomNavDestination.Log)
    }

    @Test
    fun `bottom nav settings light`() = capture("nav-bottom-none-light", dark = false) {
        BottomNavSample(selectedTab = null)
    }

    @Test
    fun `root top bar light`() = capture("nav-topbar-light", dark = false) {
        RootTopBarSample()
    }

    @Test
    fun `root top bar dark`() = capture("nav-topbar-dark", dark = true) {
        RootTopBarSample()
    }

    private fun capture(name: String, dark: Boolean, content: @Composable () -> Unit) {
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) { content() }
            }
        }
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    @Composable
    private fun BottomNavSample(selectedTab: BottomNavDestination?) {
        Column(modifier = Modifier.fillMaxSize()) {
            Spacer(Modifier.weight(1f))
            BottomNavBar(
                selectedTab = selectedTab,
                onTabClick = {},
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    @Composable
    private fun RootTopBarSample() {
        CompactIndustrialTopBar(
            title = "Today",
            actions = { SettingsTopBarAction(onClick = {}) }
        )
    }
}
