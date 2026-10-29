package com.example.mymenuapp.nav

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** The route is the only channel from the Progress chip to the export's date range (R5:LOGIC-017). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class AiExportRouteTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `the export route carries the chip's dates and the pinned key lifts`() {
        val route = Screen.AiExport(
            programId = -1L,
            fromDate = "2025-09-02",
            toDate = "2026-03-02",
            keyLiftIds = listOf(3L, 5L)
        )
        var received: Screen.AiExport? = null

        compose.setContent {
            val nav = rememberNavController()
            NavHost(navController = nav, startDestination = Screen.Analytics) {
                composable<Screen.Analytics> { }
                composable<Screen.AiExport> { entry -> received = entry.toRoute() }
            }
            LaunchedEffect(Unit) { nav.navigate(route) }
        }
        compose.waitForIdle()

        assertNotNull("ruten nåede aldrig AiExport-skærmen", received)
        assertEquals(route, received)
    }
}
