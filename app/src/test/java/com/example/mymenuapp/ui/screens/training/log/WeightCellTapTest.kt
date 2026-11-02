package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.ui.theme.IronLogTheme
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** LOGIC-001: numpad'en skal åbne på den vægt, cellen viser. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class WeightCellTapTest {

    @get:Rule
    val compose = createComposeRule()

    private val set = SetInput(
        id = 1L,
        plannedExerciseId = 1L,
        setNumber = 1,
        weight = 0.0,
        reps = 5,
        rpe = 8.0f,
        isCompleted = false,
        volume = 0.0,
        estimated1RM = 0.0
    )

    private fun tapWeight(
        set: SetInput,
        targetWeight: Double?,
        shown: String,
        onTap: (String) -> Unit
    ) {
        val activeInput = MutableStateFlow<ActiveInputTarget?>(null)
        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    Column {
                        UnifiedSetRow(
                            set = set,
                            activeInputFlow = activeInput,
                            onToggleCompleted = {},
                            onUpdateSet = { _, _, _ -> },
                            onCellTap = { type, value ->
                                if (type == AdjustType.WEIGHT) onTap(value)
                            },
                            onDelete = {},
                            targetWeight = targetWeight
                        )
                    }
                }
            }
        }
        compose.onNodeWithContentDescription("Edit weight, currently $shown", substring = true).performClick()
    }

    @Test
    fun `ulogget saet aabner paa pladsholdervaegten`() {
        var tapped = ""
        tapWeight(set, targetWeight = 140.0, shown = "140") { tapped = it }
        assertEquals("140", tapped)
    }

    @Test
    fun `logget saet aabner paa saettets egen vaegt`() {
        var tapped = ""
        tapWeight(
            set.copy(weight = 100.0, isCompleted = true),
            targetWeight = 140.0,
            shown = "100"
        ) { tapped = it }
        assertEquals("100", tapped)
    }

    @Test
    fun `et logget saet paa 1000 kg aabner uden tusindseparator`() {
        var tapped = ""
        tapWeight(
            set.copy(weight = 1000.0, isCompleted = true),
            targetWeight = null,
            shown = "1,000"
        ) { tapped = it }
        assertEquals("1000", tapped)
    }

    @Test
    fun `et logget saet paa 1000 komma 5 aabner uden tusindseparator`() {
        var tapped = ""
        tapWeight(
            set.copy(weight = 1000.5, isCompleted = true),
            targetWeight = null,
            shown = "1,000.5"
        ) { tapped = it }
        assertEquals("1000.5", tapped)
    }

    @Test
    fun `999 komma 5 vises og aabner uden separator`() {
        var tapped = ""
        tapWeight(
            set.copy(weight = 999.5, isCompleted = true),
            targetWeight = null,
            shown = "999.5"
        ) { tapped = it }
        assertEquals("999.5", tapped)
    }
}
