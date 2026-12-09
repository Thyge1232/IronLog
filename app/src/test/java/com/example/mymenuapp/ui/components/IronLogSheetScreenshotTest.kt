package com.example.mymenuapp.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.composables.icons.lucide.ArrowLeftRight
import com.composables.icons.lucide.CalendarX2
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Trash2
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Fællesflader i begge temaer; sheet og dialog ligger i egne vinduer. */
@OptIn(ExperimentalRoborazziApi::class, ExperimentalMaterial3Api::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class IronLogSheetScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun capture(name: String, dark: Boolean, content: @Composable () -> Unit) {
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    content()
                }
            }
        }
        compose.waitForIdle()
        captureScreenRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun `sheet light`() = capture("sl-sheet-light", dark = false) { SheetSample() }

    @Test
    fun `sheet dark`() = capture("sl-sheet-dark", dark = true) { SheetSample() }

    @Test
    fun `confirm dialog light`() = capture("sl-confirm-dialog-light", dark = false) { DialogSample() }

    @Test
    fun `confirm dialog dark`() = capture("sl-confirm-dialog-dark", dark = true) { DialogSample() }

    @Test
    fun `chips light`() = capture("sl-chips-light", dark = false) { ChipsSample() }

    @Test
    fun `chips dark`() = capture("sl-chips-dark", dark = true) { ChipsSample() }

    @Test
    fun `empty state light`() = capture("sl-empty-light", dark = false) { EmptySample() }

    @Test
    fun `empty state dark`() = capture("sl-empty-dark", dark = true) { EmptySample() }

    @Test
    fun `skeleton light`() = capture("sl-skeleton-light", dark = false) { SkeletonSample() }

    @Test
    fun `skeleton dark`() = capture("sl-skeleton-dark", dark = true) { SkeletonSample() }

    // K3: den valgte rækkes flade er secondaryContainer + 1dp SelectedOutline (DESIGN.md §Grundregler 8).
    @Test
    fun `selected row carries the selection surface`() {
        compose.setContent { IronLogTheme(darkTheme = false) { SheetSample() } }
        compose.waitForIdle()

        compose.onNode(hasText("Bench Press") and hasText("Chest · Barbell")).assertIsSelected()
        compose.onNodeWithText("Incline Bench Press").assertIsNotSelected()
    }

    @Composable
    private fun ChipsSample() {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IronLogFilterChip(selected = true, onClick = {}, label = { Text("Chest") })
                IronLogFilterChip(selected = false, onClick = {}, label = { Text("Barbell") })
            }
        }
    }

    @Composable
    private fun EmptySample() {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            EmptyStateCompact(
                title = "Nothing logged",
                subtitle = "Legs A was planned for this day. No sets were recorded.",
                icon = Lucide.CalendarX2,
                actionLabel = "Log it now",
                onAction = {},
                modifier = Modifier.fillMaxSize()
            )
        }
    }

    @Composable
    private fun SkeletonSample() {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            ExerciseListSkeleton(
                modifier = Modifier.padding(vertical = 16.dp),
                groups = 1,
                rowsPerGroup = 2
            )
        }
    }

    @Composable
    private fun SheetSample() {
        IronLogBottomSheet(
            onDismissRequest = {},
            header = {
                IronLogSheetHeader(
                    onClose = {},
                    icon = Lucide.ArrowLeftRight,
                    subtitle = "Bench Press",
                    closeContentDescription = "Close replace exercise"
                ) { Text("Replace exercise") }
            },
            footer = {
                IronLogSheetFooter(
                    primaryText = "Replace",
                    onPrimaryClick = {},
                    secondaryText = "Cancel",
                    onSecondaryClick = {}
                )
            }
        ) {
            IronLogSheetSearchField(value = "bench", onValueChange = {})
            Spacer(Modifier.height(16.dp))
            IronLogSheetSection(title = "Replace with") {
                IronLogSelectableRow(
                    selected = true,
                    onClick = {},
                    supportingText = "Chest · Barbell",
                    leading = {
                        Icon(
                            imageVector = Lucide.ArrowLeftRight,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                ) { Text("Bench Press") }
                Spacer(Modifier.height(2.dp))
                IronLogSelectableRow(
                    selected = false,
                    onClick = {},
                    supportingText = "Chest · Barbell"
                ) { Text("Incline Bench Press") }
            }
        }
    }

    @Composable
    private fun DialogSample() {
        IronLogConfirmDialog(
            title = "Delete workout?",
            body = "This removes the workout and its sets. It cannot be undone.",
            confirmLabel = "Delete",
            onConfirm = {},
            onDismiss = {},
            icon = Lucide.Trash2
        )
    }
}
