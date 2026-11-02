package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.ui.screens.training.volume.DELOAD_NOT_COUNTED
import com.example.mymenuapp.ui.theme.IronLogTheme
import kotlinx.collections.immutable.persistentListOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** LOGIC-004/#76: Todays muskelbar bærer cockpittets deload-forklaring. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class RotationVolumeBarTest {

    @get:Rule
    val compose = createComposeRule()

    private val volumes = persistentListOf(
        MuscleVolume(MuscleGroup.CHEST, hardSetsDone = 0, weeklyTarget = 8)
    )

    private fun show(isDeloadWeek: Boolean) {
        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    RotationVolumeBar(muscleVolumes = volumes, isDeloadWeek = isDeloadWeek)
                }
            }
        }
    }

    @Test
    fun `a deload week explains the zero instead of only showing it`() {
        show(isDeloadWeek = true)

        compose.onNodeWithText("Chest 0/8").assertIsDisplayed()
        compose.onNodeWithText(DELOAD_NOT_COUNTED).assertIsDisplayed()
    }

    @Test
    fun `a normal week keeps the bar to one line`() {
        show(isDeloadWeek = false)

        compose.onNodeWithText("Chest 0/8").assertIsDisplayed()
        compose.onNodeWithText(DELOAD_NOT_COUNTED).assertDoesNotExist()
    }

    @Test
    fun `the note exists only in a deload week`() {
        assertEquals(DELOAD_NOT_COUNTED, rotationVolumeNote(isDeloadWeek = true))
        assertNull(rotationVolumeNote(isDeloadWeek = false))
    }
}
