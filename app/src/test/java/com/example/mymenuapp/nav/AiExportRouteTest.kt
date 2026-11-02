package com.example.mymenuapp.nav

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.navigation.NavHostController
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
        var nav: NavHostController? = null

        compose.setContent {
            val controller = rememberNavController()
            nav = controller
            NavHost(navController = controller, startDestination = Screen.Analytics) {
                composable<Screen.Analytics> { }
                composable<Screen.AiExport> { }
            }
            LaunchedEffect(Unit) { controller.navigate(route) }
        }
        compose.waitForIdle()

        // Ruten læses fra backstack-posten: det er den, der bærer argumenterne, ikke skærmens tegning.
        val entry = nav?.currentBackStackEntry
        assertNotNull("ruten nåede aldrig AiExport-skærmen", entry)
        val received: Screen.AiExport = entry!!.toRoute()
        assertEquals(route, received)
    }
}
