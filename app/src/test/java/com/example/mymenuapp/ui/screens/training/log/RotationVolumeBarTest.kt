package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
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

    @Test
    fun `scrolling muscle bar reveals long last item without ellipsis`() {
        val many = persistentListOf(
            MuscleVolume(MuscleGroup.CHEST, hardSetsDone = 2, weeklyTarget = 8),
            MuscleVolume(MuscleGroup.TRICEPS, hardSetsDone = 4, weeklyTarget = 4),
            MuscleVolume(MuscleGroup.BACK, hardSetsDone = 6, weeklyTarget = 12),
            MuscleVolume(MuscleGroup.SHOULDERS, hardSetsDone = 8, weeklyTarget = 8),
            MuscleVolume(MuscleGroup.QUADS, hardSetsDone = 10, weeklyTarget = 10)
        )
        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    RotationVolumeBar(muscleVolumes = many, isDeloadWeek = false)
                }
            }
        }

        compose.onNodeWithText("Chest 2/8").assertIsDisplayed()
        compose.onNodeWithText("Quads 10/10").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `week advance reminder formats Peak week button and triggers click`() {
        var clicked = false
        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    WeekAdvanceReminder(
                        label = "Advance to Peak week 1",
                        onClick = { clicked = true }
                    )
                }
            }
        }

        compose.onNodeWithText("Week complete").assertIsDisplayed()
        compose.onNodeWithText("Peak week 1 →").assertIsDisplayed().performClick()
        assertEquals(true, clicked)
        assertEquals("Week 2 →", weekAdvanceButtonLabel("Advance to week 2"))
    }
}
