package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.ui.components.SetStatus
import com.example.mymenuapp.ui.theme.IronLogTheme
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class NextSetMarkerTest {

    @get:Rule
    val compose = createComposeRule()

    private val nextSet = SetInput(
        id = 10L,
        plannedExerciseId = 1L,
        setNumber = 2,
        weight = 100.0,
        reps = 5,
        isCompleted = false,
        volume = 0.0,
        estimated1RM = 0.0
    )

    private val loggedSet = nextSet.copy(id = 11L, setNumber = 1, isCompleted = true, volume = 500.0)

    private fun render(
        dark: Boolean,
        rows: List<Pair<SetInput, Boolean>>,
        activeInput: MutableStateFlow<ActiveInputTarget?> = MutableStateFlow<ActiveInputTarget?>(null)
    ) {
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    Column {
                        rows.forEach { (row, isNextSet) ->
                            UnifiedSetRow(
                                set = row,
                                isNextSet = isNextSet,
                                activeInputFlow = activeInput,
                                onToggleCompleted = {},
                                onUpdateSet = { _, _, _ -> },
                                onCellTap = { _, _ -> },
                                onDelete = {}
                            )
                        }
                    }
                }
            }
        }
    }

    private fun assertMarkerSurvivesClosedNumpad(dark: Boolean) {
        val input = MutableStateFlow<ActiveInputTarget?>(null)
        render(dark = dark, rows = listOf(nextSet to true), activeInput = input)
        compose.onAllNodesWithContentDescription(NextSetMarkerDescription).assertCountEquals(1)

        compose.runOnIdle {
            input.value = ActiveInputTarget(
                exerciseId = 1L,
                setId = nextSet.id,
                type = AdjustType.WEIGHT,
                currentValue = "100"
            )
        }
        compose.onAllNodesWithContentDescription(NextSetMarkerDescription).assertCountEquals(1)

        compose.runOnIdle { input.value = null }
        compose.onAllNodesWithContentDescription(NextSetMarkerDescription).assertCountEquals(1)
    }

    @Test
    fun `naeste saet er markeret naar numpad er lukket i lyst tema`() =
        assertMarkerSurvivesClosedNumpad(dark = false)

    @Test
    fun `naeste saet er markeret naar numpad er lukket i moerkt tema`() =
        assertMarkerSurvivesClosedNumpad(dark = true)

    @Test
    fun `gennemfoert saet faar aldrig naeste-markeringen`() {
        render(dark = false, rows = listOf(loggedSet to true))
        compose.onAllNodesWithContentDescription(NextSetMarkerDescription).assertCountEquals(0)
    }

    @Test
    fun `naeste-markeringen er ikke aktiv-felt-tilstanden`() {
        assertEquals(SetStatus.Planned, setRowStatus(isCompleted = false, isEditing = false))
        assertEquals(SetStatus.Active, setRowStatus(isCompleted = false, isEditing = true))
        assertEquals(SetStatus.Done, setRowStatus(isCompleted = true, isEditing = true))
    }
}
