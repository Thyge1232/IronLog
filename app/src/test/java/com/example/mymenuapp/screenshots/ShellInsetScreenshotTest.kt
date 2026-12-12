package com.example.mymenuapp.screenshots

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.domain.ActualRepPr
import com.example.mymenuapp.domain.TrainingFrequency
import com.example.mymenuapp.nav.BottomNavBar
import com.example.mymenuapp.nav.BottomNavDestination
import com.example.mymenuapp.ui.components.LocalBottomBarPadding
import com.example.mymenuapp.ui.screens.analytics.AiExportScreenContent
import com.example.mymenuapp.ui.screens.analytics.AiExportUiState
import com.example.mymenuapp.ui.screens.analytics.AnalyticsUiState
import com.example.mymenuapp.ui.screens.analytics.ChartPeriod
import com.example.mymenuapp.ui.screens.analytics.KeyLiftRow
import com.example.mymenuapp.ui.screens.analytics.ProgressContent
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/** L35 + R4:A11Y-008: bottom-bar inset and 2.0x goldens for the core surfaces. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class ShellInsetScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val today = LocalDate.of(2026, 10, 28)

    // 3-knaps bundnavigation tager 48dp; gestenavigation 24dp. Værste inset skal med.
    private val standaloneNavInset = 48.dp
    private val bottomNavHeight = 80.dp

    private val progressState = AnalyticsUiState(
        selectedPeriod = ChartPeriod.LAST_12_WEEKS,
        today = today,
        keyLifts = listOf(
            KeyLiftRow(
                exerciseId = 1L,
                exerciseName = "Bench Press",
                topSet = ActualRepPr(
                    exerciseId = 1L,
                    exerciseName = "Bench Press",
                    weightKg = 100.0,
                    reps = 8,
                    rpe = 8f,
                    date = today.minusDays(4)
                )
            ),
            KeyLiftRow(
                exerciseId = 2L,
                exerciseName = "Back Squat",
                topSet = ActualRepPr(
                    exerciseId = 2L,
                    exerciseName = "Back Squat",
                    weightKg = 130.0,
                    reps = 6,
                    rpe = 8f,
                    date = today.minusDays(2)
                )
            )
        ),
        hardSets = 412,
        frequency = TrainingFrequency(
            sessionsPerWeek = 2.6f,
            restDaysPerWeek = 4.4f,
            sessions = 31,
            trainingDays = 28,
            restDays = 56,
            daysElapsed = 84
        )
    )

    @Test
    fun `progress with bottom bar inset light`() =
        capture("shell-progress-inset80-light", dark = false, showNavBar = true) {
            ProgressSample()
        }

    @Test
    fun `progress with bottom bar inset dark`() =
        capture("shell-progress-inset80-dark", dark = true, showNavBar = true) {
            ProgressSample()
        }

    @Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 2.0f)
    @Test
    fun `progress large font 2x light`() =
        capture("shell-progress-2x-light", dark = false, showNavBar = true) {
            ProgressSample()
        }

    @Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 2.0f)
    @Test
    fun `progress large font 2x dark`() =
        capture("shell-progress-2x-dark", dark = true, showNavBar = true) {
            ProgressSample()
        }

    @Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 2.0f)
    @Test
    fun `ai export large font 2x light`() =
        capture("shell-ai-export-2x-light", dark = false, showNavBar = false) {
            AiExportSample()
        }

    @Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 2.0f)
    @Test
    fun `ai export large font 2x dark`() =
        capture("shell-ai-export-2x-dark", dark = true, showNavBar = false) {
            AiExportSample()
        }

    private val emptyProgressState = AnalyticsUiState(
        selectedPeriod = ChartPeriod.LAST_12_WEEKS,
        today = today
    )

    @Test
    fun `progress empty with bottom bar inset light`() =
        capture("shell-progress-empty-inset80-light", dark = false, showNavBar = true) {
            EmptyProgressSample()
        }

    @Test
    fun `progress empty with bottom bar inset dark`() =
        capture("shell-progress-empty-inset80-dark", dark = true, showNavBar = true) {
            EmptyProgressSample()
        }

    @Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 1.3f)
    @Test
    fun `progress empty large font light`() =
        capture("shell-progress-empty-large-font-light", dark = false, showNavBar = true) {
            EmptyProgressSample()
        }

    @Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 1.3f)
    @Test
    fun `progress empty large font dark`() =
        capture("shell-progress-empty-large-font-dark", dark = true, showNavBar = true) {
            EmptyProgressSample()
        }

    @Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 2.0f)
    @Test
    fun `progress empty 2x light`() =
        capture("shell-progress-empty-2x-light", dark = false, showNavBar = true) {
            EmptyProgressSample()
        }

    @Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 2.0f)
    @Test
    fun `progress empty 2x dark`() =
        capture("shell-progress-empty-2x-dark", dark = true, showNavBar = true) {
            EmptyProgressSample()
        }

    @Test
    fun `log bodyweight ends above the bottom bar`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    CompositionLocalProvider(LocalBottomBarPadding provides bottomNavHeight) {
                        EmptyProgressSample()
                    }
                }
            }
        }
        val root = compose.onRoot().getUnclippedBoundsInRoot()
        val button = compose.onNodeWithText("Log bodyweight").getUnclippedBoundsInRoot()
        assertTrue(
            "Log bodyweight ender ved ${button.bottom}; barens top er ${root.bottom - bottomNavHeight}",
            button.bottom <= root.bottom - bottomNavHeight
        )
    }

    @Test
    fun `ai export footer clears the standalone navigation inset`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    CompositionLocalProvider(LocalBottomBarPadding provides standaloneNavInset) {
                        AiExportSample()
                    }
                }
            }
        }
        compose.waitForIdle()
        val root = compose.onRoot().getUnclippedBoundsInRoot()
        val copyPrompt = compose.onNodeWithText("Share prompt…").getUnclippedBoundsInRoot()
        assertTrue(
            "Share prompt… ender ved ${copyPrompt.bottom}; systeminset'en på " +
                "${standaloneNavInset.value}dp skal være fri",
            copyPrompt.bottom <= root.bottom - standaloneNavInset
        )
    }

    private fun capture(
        name: String,
        dark: Boolean,
        showNavBar: Boolean,
        content: @Composable () -> Unit
    ) {
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    // Standalone-skærme (AI export) har ikke bundnavigation, men arver systeminset'en.
                    CompositionLocalProvider(
                        LocalBottomBarPadding provides if (showNavBar) bottomNavHeight else standaloneNavInset
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            content()
                            if (showNavBar) {
                                BottomNavBar(
                                    selectedTab = BottomNavDestination.Analytics,
                                    onTabClick = {},
                                    modifier = Modifier.align(Alignment.BottomCenter)
                                )
                            }
                        }
                    }
                }
            }
        }
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    @Composable
    private fun ProgressSample() {
        ProgressContent(
            uiState = progressState,
            onSelectPeriod = {},
            onNavigateToAiExport = { _, _, _ -> }
        )
    }

    @Composable
    private fun AiExportSample() {
        AiExportScreenContent(
            uiState = AiExportUiState(today = today),
            initialTab = 0
        )
    }

    @Composable
    private fun EmptyProgressSample() {
        ProgressContent(
            uiState = emptyProgressState,
            onSelectPeriod = {},
            onNavigateToAiExport = { _, _, _ -> },
            onOpenBodyweightSheet = {}
        )
    }
}
