package com.example.mymenuapp.ui.screens.analytics

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.ui.theme.IronLogTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class AnalyticsAccessibilityTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `bodyweight sheet steppers expose descriptive accessibility content descriptions`() {
        compose.setContent {
            IronLogTheme {
                LogBodyweightSheet(
                    latestBodyweight = 80.0f,
                    onDismiss = {},
                    onSave = { _, _ -> },
                    initialDate = LocalDate.of(2026, 3, 4)
                )
            }
        }

        compose.onNodeWithContentDescription("Decrease bodyweight by 1.0 kg").assertIsDisplayed()
        compose.onNodeWithContentDescription("Decrease bodyweight by 0.1 kg").assertIsDisplayed()
        compose.onNodeWithContentDescription("Increase bodyweight by 0.1 kg").assertIsDisplayed()
        compose.onNodeWithContentDescription("Increase bodyweight by 1.0 kg").assertIsDisplayed()
    }
}
