package com.example.mymenuapp.ui.screens.analytics

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.ui.theme.IronLogTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class LogBodyweightSheetTest {

    @get:Rule
    val compose = createComposeRule()

    private val today = LocalDate.of(2026, 10, 20)

    private fun showSheet(
        latestBodyweight: Float? = 82.4f,
        onSave: (Double, LocalDate) -> Unit = { _, _ -> }
    ) {
        compose.setContent {
            IronLogTheme {
                LogBodyweightSheet(
                    latestBodyweight = latestBodyweight,
                    today = today,
                    onDismiss = {},
                    onSave = onSave
                )
            }
        }
    }

    @Test
    fun `sheet says not logged today and names the last weigh-in`() {
        showSheet()
        compose.onNodeWithText("Not logged today · last 82.4 kg").assertIsDisplayed()
    }

    @Test
    fun `sheet does not prefill the last weigh-in as today's weight`() {
        showSheet()
        compose.onNodeWithText("80.0").assertIsDisplayed()
        compose.onNodeWithText("82.4").assertDoesNotExist()
    }

    @Test
    fun `steppers use a true minus`() {
        showSheet()
        compose.onNodeWithText("−1.0").assertIsDisplayed()
        compose.onNodeWithText("−0.1").assertIsDisplayed()
        compose.onNodeWithText("-1.0").assertDoesNotExist()
    }

    @Test
    fun `save stores the stepped weight, not the last weigh-in`() {
        var saved: Double? = null
        showSheet { weight, _ -> saved = weight }

        compose.onNodeWithContentDescription("Increase bodyweight by 1.0 kg").performClick()
        compose.onNodeWithText("Save").performClick()

        assertEquals(81.0, saved ?: 0.0, 0.0001)
    }
}
