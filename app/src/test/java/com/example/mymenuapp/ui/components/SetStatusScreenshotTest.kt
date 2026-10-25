package com.example.mymenuapp.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalRoborazziApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class SetStatusScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun capture(name: String, dark: Boolean, content: @Composable () -> Unit) {
        compose.setContent {
            IronLogTheme(darkTheme = dark) { content() }
        }
        compose.waitForIdle()
        captureScreenRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun `set status light`() = capture("set-status-light", dark = false) { SetStatusSample() }

    @Test
    fun `set status dark`() = capture("set-status-dark", dark = true) { SetStatusSample() }

    @Test
    fun `undo snackbar light`() = capture("undo-snackbar-light", dark = false) { SnackbarSample() }

    @Test
    fun `undo snackbar dark`() = capture("undo-snackbar-dark", dark = true) { SnackbarSample() }

    @Composable
    private fun SetStatusSample() {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                SetStatus.entries.forEach { status ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(Modifier.size(56.dp)) {
                            SetStatusShape(status = status, modifier = Modifier.fillMaxSize())
                        }
                        Text(
                            text = status.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }

    @Composable
    private fun SnackbarSample() {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Box(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                IronLogSnackbar(TestSnackbarData("Set deleted", "Undo"))
            }
        }
    }
}

private class TestSnackbarData(sampleMessage: String, sampleActionLabel: String?) : SnackbarData {
    override val visuals: SnackbarVisuals = object : SnackbarVisuals {
        override val message = sampleMessage
        override val actionLabel = sampleActionLabel
        override val withDismissAction = false
        override val duration = SnackbarDuration.Short
    }

    override fun performAction() = Unit

    override fun dismiss() = Unit
}
