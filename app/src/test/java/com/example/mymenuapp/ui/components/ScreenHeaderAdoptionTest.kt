package com.example.mymenuapp.ui.components

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenHeaderAdoptionTest {

    private data class Screen(
        val path: String,
        val title: String,
        val hasBack: Boolean,
        // Own flag: a root tab can own a conditional back (Exercises in batch-add), so hasBack
        // must not decide root-ness; a renamed title must not either (#K3-11).
        val isRoot: Boolean = false
    )

    private val screens = listOf(
        Screen(".../analytics/ProgressScreen.kt", "Progress", hasBack = false, isRoot = true),
        Screen(".../training/exercises/library/ExerciseLibraryScreen.kt", "Exercises", hasBack = true, isRoot = true),
        Screen(".../training/program/create/TrainingProgramListScreen.kt", "Programs", hasBack = false, isRoot = true),
        Screen(".../training/volume/VolumeCockpitScreen.kt", "Volume cockpit", hasBack = true),
        Screen(".../settings/SettingsScreen.kt", "Settings", hasBack = true)
    )

    @Test
    fun `all five screens route their header through the shared component`() {
        screens.forEach { screen ->
            val call = headerCall(source(screen), screen.path)
                ?: error("${screen.path} mangler IronLogScreenHeader")
            assertTrue(
                "${screen.path} mangler titlen '${screen.title}'",
                call.contains("title = \"${screen.title}\"")
            )
        }
    }

    @Test
    fun `screens with a back route pass onBack to the shared header`() {
        screens.forEach { screen ->
            val call = headerCall(source(screen), screen.path)
                ?: error("${screen.path} mangler IronLogScreenHeader")
            if (screen.hasBack) {
                assertTrue("${screen.path} mangler onBack", call.contains("onBack ="))
            } else {
                assertFalse("${screen.path} er en fanerod og skal ikke have onBack", call.contains("onBack"))
            }
        }
    }

    @Test
    fun `screens do not give the shared header their own padding`() {
        screens.forEach { screen ->
            val text = source(screen)
            val call = headerCall(text, screen.path) ?: error("${screen.path} mangler IronLogScreenHeader")
            val marker = headerMarker(text) ?: error("${screen.path} mangler header-markør")
            val ownArgs = call.substringBefore("actions =")
            assertFalse("${screen.path} sender egen modifier til header", ownArgs.contains("modifier"))
            assertFalse("${screen.path} padder header-området selv", ownArgs.contains("padding"))
            assertFalse(
                "${screen.path} padder omkring header-kaldet",
                text.substring(0, text.indexOf(marker))
                    .lines()
                    .takeLast(3)
                    .any { it.contains("padding") }
            )
            assertFalse(
                "${screen.path} genindfører egen header-padding",
                text.contains("if (onBack == null)")
            )
            assertEquals(
                "${screen.path} gentager skærmtitlen uden for det fælles header-kald",
                1,
                Regex("\"${Regex.escape(screen.title)}\"").findAll(text).count()
            )
        }
    }

    @Test
    fun `root tabs use the root header with the shared Settings action`() {
        // Roots are the screens flagged as roots, so a renamed title cannot drop one (#K3-11).
        screens.filter { it.isRoot }.forEach { screen ->
            val text = source(screen)
            val call = headerCall(text, screen.path)
                ?: error("${screen.path} mangler IronLogRootHeader")
            assertEquals(
                "${screen.path} skal bruge IronLogRootHeader",
                "IronLogRootHeader(",
                call.take("IronLogRootHeader(".length)
            )
            assertTrue(
                "${screen.path} mangler den fælles Settings-indgang",
                call.contains("onOpenSettings =")
            )
        }
    }

    private fun headerCall(text: String, path: String): String? {
        val marker = headerMarker(text) ?: return null
        val start = text.indexOf(marker)
        val open = start + marker.length - 1
        var depth = 0
        for (index in open until text.length) {
            when (text[index]) {
                '(' -> depth++
                ')' -> {
                    depth--
                    if (depth == 0) return text.substring(start, index + 1)
                }
            }
        }
        error("Ubalanceret header-kald i $path")
    }

    private fun headerMarker(text: String): String? = when {
        text.contains("IronLogRootHeader(") -> "IronLogRootHeader("
        text.contains("IronLogScreenHeader(") -> "IronLogScreenHeader("
        else -> null
    }

    private fun source(screen: Screen): String = sourceFile(screen.path.replace("...", SCREENS_ROOT)).readText()

    private fun sourceFile(relative: String): File {
        val roots = generateSequence(File("").absoluteFile) { it.parentFile }.toList()
        return roots.map { File(it, relative) }.firstOrNull { it.isFile }
            ?: error("Kan ikke finde $relative fra ${File("").absolutePath}")
    }

    private companion object {
        const val SCREENS_ROOT = "app/src/main/java/com/example/mymenuapp/ui/screens"
    }
}
