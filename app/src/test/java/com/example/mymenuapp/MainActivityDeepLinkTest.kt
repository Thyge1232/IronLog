package com.example.mymenuapp

import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.repository.ThemeMode
import com.example.mymenuapp.data.repository.UserPreferences
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.annotation.Config
import org.xmlpull.v1.XmlPullParser

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class MainActivityDeepLinkTest {

    private val context: Context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun `manifest configures singleTop MainActivity, AiCoachImportAlias without raw SEND on MainActivity, and shortcuts`() {
        val pm = context.packageManager
        @Suppress("DEPRECATION")
        val pkgInfo = pm.getPackageInfo(
            context.packageName,
            PackageManager.GET_ACTIVITIES or PackageManager.GET_META_DATA
        )
        val mainInfo = pkgInfo.activities?.firstOrNull { it.name == MainActivity::class.java.name }
        requireNotNull(mainInfo)
        assertEquals(ActivityInfo.LAUNCH_SINGLE_TOP, mainInfo.launchMode)
        assertEquals(R.xml.shortcuts, mainInfo.metaData?.getInt("android.app.shortcuts"))

        val sendIntent = Intent(Intent.ACTION_SEND).apply { type = "text/plain" }
        @Suppress("DEPRECATION")
        val sendTargets = pm.queryIntentActivities(sendIntent, PackageManager.MATCH_DEFAULT_ONLY)
        assertFalse(
            "MainActivity must not expose ACTION_SEND directly",
            sendTargets.any { it.activityInfo.name == MainActivity::class.java.name }
        )
        val alias = sendTargets.firstOrNull {
            it.activityInfo.name == "com.example.mymenuapp.AiCoachImportAlias"
        }
        requireNotNull(alias) { "AiCoachImportAlias must handle ACTION_SEND text/plain" }
        assertEquals(MainActivity::class.java.name, alias.activityInfo.targetActivity)
    }

    @Test
    fun `shortcuts xml defines today, log_bodyweight, and ai_coach with ACTION_VIEW and explicit MainActivity target`() {
        data class ParsedShortcut(
            val id: String?,
            val action: String?,
            val targetPackage: String?,
            val targetClass: String?,
            val targetExtra: String?,
        )

        val shortcuts = mutableListOf<ParsedShortcut>()
        val parser = context.resources.getXml(R.xml.shortcuts)
        val ns = "http://schemas.android.com/apk/res/android"
        var currentId: String? = null
        var currentAction: String? = null
        var currentPackage: String? = null
        var currentClass: String? = null
        var currentExtra: String? = null

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "shortcut" -> {
                        currentId = parser.getAttributeValue(ns, "shortcutId")
                        currentAction = null
                        currentPackage = null
                        currentClass = null
                        currentExtra = null
                    }
                    "intent" -> {
                        currentAction = parser.getAttributeValue(ns, "action")
                        currentPackage = parser.getAttributeValue(ns, "targetPackage")
                        currentClass = parser.getAttributeValue(ns, "targetClass")
                    }
                    "extra" -> {
                        if (parser.getAttributeValue(ns, "name") == MainActivity.EXTRA_SHORTCUT_TARGET) {
                            currentExtra = parser.getAttributeValue(ns, "value")
                        }
                    }
                }
                XmlPullParser.END_TAG -> if (parser.name == "shortcut") {
                    shortcuts += ParsedShortcut(
                        id = currentId,
                        action = currentAction,
                        targetPackage = currentPackage,
                        targetClass = currentClass,
                        targetExtra = currentExtra,
                    )
                }
            }
            event = parser.next()
        }

        assertEquals(listOf("today", "log_bodyweight", "ai_coach"), shortcuts.map { it.id })
        shortcuts.forEach { shortcut ->
            assertEquals(Intent.ACTION_VIEW, shortcut.action)
            assertEquals("com.example.ironlog", shortcut.targetPackage)
            assertEquals(MainActivity::class.java.name, shortcut.targetClass)
            assertEquals(shortcut.id, shortcut.targetExtra)
        }
    }

    @Test
    fun `MainActivity onNewIntent routes notification focus, all three shortcuts, and AiCoachImportAlias text`() {
        val controller = Robolectric.buildActivity(MainActivity::class.java)
        val activity = controller.get()
        activity.pendingDeepLinkHolder = PendingDeepLinkHolder()

        controller.newIntent(
            Intent(context, MainActivity::class.java).apply {
                putExtra(MainActivity.EXTRA_FOCUS_ACTIVE_WORKOUT, true)
            }
        )
        assertEquals(PendingDeepLink.FocusActiveWorkout, activity.pendingDeepLink.value)
        activity.consumePendingDeepLink(PendingDeepLink.FocusActiveWorkout)
        assertNull(activity.pendingDeepLink.value)

        listOf(
            "today" to ShortcutTarget.TODAY,
            "log_bodyweight" to ShortcutTarget.LOG_BODYWEIGHT,
            "ai_coach" to ShortcutTarget.AI_COACH,
        ).forEach { (extraValue, expectedTarget) ->
            controller.newIntent(
                Intent(Intent.ACTION_VIEW).apply {
                    putExtra(MainActivity.EXTRA_SHORTCUT_TARGET, extraValue)
                }
            )
            assertEquals(PendingDeepLink.Shortcut(expectedTarget), activity.pendingDeepLink.value)
            activity.consumePendingDeepLink()
            assertNull(activity.pendingDeepLink.value)
        }

        controller.newIntent(
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, """{"actions":[]}""")
            }
        )
        assertEquals(
            PendingDeepLink.AiCoachImport("""{"actions":[]}"""),
            activity.pendingDeepLink.value
        )
    }

    @Test
    fun `parsePendingDeepLink ignores blank SEND text and unknown shortcut values`() {
        assertNull(parsePendingDeepLink(null))
        assertNull(
            parsePendingDeepLink(
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, "   ")
                }
            )
        )
        assertNull(
            parsePendingDeepLink(
                Intent(Intent.ACTION_VIEW).apply {
                    putExtra(MainActivity.EXTRA_SHORTCUT_TARGET, "unknown_route")
                }
            )
        )
    }

    @Test
    fun `resolveInitialThemeMode falls back to SYSTEM after 250ms when DataStore stalls`() = runTest {
        val stalledPrefs = mockk<UserPreferencesRepository>()
        every { stalledPrefs.userPreferencesFlow } returns flow { awaitCancellation() }

        val resolved = resolveInitialThemeMode(stalledPrefs)

        assertEquals(ThemeMode.SYSTEM, resolved)
        assertTrue(testScheduler.currentTime <= SPLASH_THEME_TIMEOUT_MS)
    }

    @Test
    fun `resolveInitialThemeMode returns persisted preference immediately when available`() = runTest {
        val prefs = mockk<UserPreferencesRepository>()
        every { prefs.userPreferencesFlow } returns flowOf(
            UserPreferences(
                startDate = null,
                nextWorkoutIndex = 0,
                hasSeenAiDisclaimer = false,
                themeMode = ThemeMode.DARK
            )
        )

        assertEquals(ThemeMode.DARK, resolveInitialThemeMode(prefs))
    }
}
