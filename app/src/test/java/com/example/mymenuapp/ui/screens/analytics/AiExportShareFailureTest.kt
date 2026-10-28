package com.example.mymenuapp.ui.screens.analytics

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.ui.theme.IronLogTheme
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

/** BUG-05: a share that cannot open must say so instead of failing silently. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class AiExportShareFailureTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `a share sheet that cannot open shows a visible error`() {
        render(RecordingContext(ApplicationProvider.getApplicationContext<Context>(), fail = true))

        compose.waitUntil {
            compose.onAllNodesWithText(SHARE_SHEET_FAILED).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText(SHARE_SHEET_FAILED).assertExists()
    }

    @Test
    fun `an opening share sheet stays quiet`() {
        val context = RecordingContext(ApplicationProvider.getApplicationContext<Context>(), fail = false)
        render(context)

        compose.waitUntil { context.started.isNotEmpty() }

        assertEquals(Intent.ACTION_CHOOSER, context.started.single().action)
        compose.onAllNodesWithText(SHARE_SHEET_FAILED).assertCountEquals(0)
    }

    private fun render(context: Context) {
        val viewModel = mockk<AiExportViewModel>(relaxed = true)
        every { viewModel.uiState } returns MutableStateFlow(
            AiExportUiState(today = LocalDate.of(2026, 10, 28), generatedPrompt = PROMPT)
        )
        every { viewModel.events } returns flowOf(ExportEvent.SharePrompt(PROMPT))

        compose.setContent {
            CompositionLocalProvider(LocalContext provides context) {
                IronLogTheme {
                    Surface(color = MaterialTheme.colorScheme.background) {
                        AiExportScreen(onBack = {}, viewModel = viewModel)
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    /** Records a successful share; a failing one throws the way a missing share target does. */
    private class RecordingContext(base: Context, private val fail: Boolean) : ContextWrapper(base) {
        val started = mutableListOf<Intent>()

        override fun startActivity(intent: Intent) {
            if (fail) throw ActivityNotFoundException("No share sheet")
            started += intent
        }
    }

    private companion object {
        const val PROMPT = "Bench Press 100 kg x 5"
    }
}
