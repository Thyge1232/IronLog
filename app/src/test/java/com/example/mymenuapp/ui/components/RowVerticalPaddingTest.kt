package com.example.mymenuapp.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.ui.theme.IronLogTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** UI-001: en række, hvis tekst ombrydes, skal have lodret luft — også over 48dp-gulvet. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class RowVerticalPaddingTest {

    @get:Rule
    val compose = createComposeRule()

    private val longLabel = "Bench press med meget langt øvelsesnavn der ombrydes"

    private fun assertBottomGap(tag: String, label: String) {
        val row = compose.onNodeWithTag(tag).getUnclippedBoundsInRoot()
        val text = compose.onNodeWithText(label, useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        val gap = row.bottom - text.bottom
        assertTrue(
            "teksten klistrer til rækkens underkant (målt ${gap.value}dp luft)",
            gap >= 7.5.dp
        )
    }

    @Test
    fun `indstillingsraekken har lodret luft ved ombrud`() {
        compose.setContent {
            IronLogTheme {
                Box(Modifier.width(140.dp)) {
                    IronLogSettingRow(
                        label = longLabel,
                        modifier = Modifier.testTag("row"),
                        titleStyle = MaterialTheme.typography.bodyLarge,
                        trailing = {}
                    )
                }
            }
        }

        assertBottomGap(tag = "row", label = longLabel)
    }

    @Test
    fun `liste-raekken har lodret luft ved ombrud`() {
        compose.setContent {
            IronLogTheme {
                Box(Modifier.width(140.dp)) {
                    IronLogRow(modifier = Modifier.testTag("row")) {
                        Text(
                            text = longLabel,
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 2
                        )
                    }
                }
            }
        }

        assertBottomGap(tag = "row", label = longLabel)
    }
}
