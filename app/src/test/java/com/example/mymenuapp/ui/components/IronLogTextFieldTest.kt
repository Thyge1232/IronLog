package com.example.mymenuapp.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.ui.theme.IronLogTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** UI-011: forklaringen står fast under feltet i stedet for at forsvinde med en placeholder. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class IronLogTextFieldTest {

    @get:Rule
    val compose = createComposeRule()

    private fun show(dark: Boolean, supportingText: String?) {
        val supporting: (@Composable () -> Unit)? = supportingText?.let { text -> { Text(text) } }
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    IronLogTextField(
                        value = "Cap",
                        onValueChange = {},
                        label = { Text("Brand") },
                        supportingText = supporting
                    )
                }
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun `supportingText staar under feltet i lyst tema`() {
        show(dark = false, supportingText = "One brand per exercise")
        compose.onNodeWithText("One brand per exercise", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("Cap").assertIsDisplayed()
    }

    @Test
    fun `supportingText staar under feltet i moerkt tema`() {
        show(dark = true, supportingText = "One brand per exercise")
        compose.onNodeWithText("One brand per exercise", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `uden supportingText er der ingen forklaring`() {
        show(dark = false, supportingText = null)
        compose.onAllNodesWithText("One brand per exercise", useUnmergedTree = true).assertCountEquals(0)
    }
}
