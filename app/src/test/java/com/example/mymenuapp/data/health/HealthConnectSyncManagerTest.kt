package com.example.mymenuapp.data.health

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.R
import com.example.mymenuapp.ui.common.UiText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class HealthConnectSyncManagerTest {

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    private fun repoFile(relativePath: String): File {
        var dir: File? = File(System.getProperty("user.dir") ?: ".").absoluteFile
        while (dir != null) {
            val candidate = File(dir, relativePath)
            if (candidate.isFile) return candidate
            dir = dir.parentFile
        }
        error("Could not locate $relativePath from ${System.getProperty("user.dir")}")
    }

    private fun parseXml(relativePath: String): Element = DocumentBuilderFactory.newInstance()
        .newDocumentBuilder()
        .parse(repoFile(relativePath))
        .documentElement

    private fun Element.elements(tagName: String): List<Element> {
        val nodes = getElementsByTagName(tagName)
        return (0 until nodes.length).map { nodes.item(it) as Element }
    }

    @Test
    fun `manifest declares Health Connect permissions, rationale, VIEW_PERMISSION_USAGE, localeConfig and zero INTERNET`() {
        val manifest = parseXml("app/src/main/AndroidManifest.xml")

        val permissions = manifest.elements("uses-permission")
            .map { it.getAttribute("android:name") }
        assertFalse(
            "App must remain 100% offline with 0 INTERNET permissions",
            "android.permission.INTERNET" in permissions
        )
        assertTrue("android.permission.health.READ_EXERCISE" in permissions)
        assertTrue("android.permission.health.WRITE_EXERCISE" in permissions)
        assertTrue("android.permission.health.READ_WEIGHT" in permissions)
        assertTrue("android.permission.health.WRITE_WEIGHT" in permissions)

        val queriedPackages = manifest.elements("queries")
            .flatMap { it.elements("package") }
            .map { it.getAttribute("android:name") }
        assertTrue(HealthConnectSyncManager.HEALTH_CONNECT_PACKAGE in queriedPackages)

        val application = manifest.elements("application").single()
        assertEquals("@xml/locales_config", application.getAttribute("android:localeConfig"))

        val mainActivity = application.elements("activity")
            .single { it.getAttribute("android:name") == ".MainActivity" }
        val activityActions = mainActivity.elements("intent-filter")
            .flatMap { it.elements("action") }
            .map { it.getAttribute("android:name") }
        assertTrue("androidx.health.ACTION_SHOW_PERMISSIONS_RATIONALE" in activityActions)

        val permissionAlias = application.elements("activity-alias")
            .single { it.getAttribute("android:name") == ".ViewPermissionUsageAlias" }
        assertEquals("true", permissionAlias.getAttribute("android:exported"))
        assertEquals(".MainActivity", permissionAlias.getAttribute("android:targetActivity"))
        assertEquals(
            "android.permission.START_VIEW_PERMISSION_USAGE",
            permissionAlias.getAttribute("android:permission")
        )
        val aliasActions = permissionAlias.elements("intent-filter")
            .flatMap { it.elements("action") }
            .map { it.getAttribute("android:name") }
        val aliasCategories = permissionAlias.elements("intent-filter")
            .flatMap { it.elements("category") }
            .map { it.getAttribute("android:name") }
        assertTrue("android.intent.action.VIEW_PERMISSION_USAGE" in aliasActions)
        assertTrue("android.intent.category.HEALTH_PERMISSIONS" in aliasCategories)
    }

    @Test
    fun `locales_config declares en and da`() {
        val root = parseXml("app/src/main/res/xml/locales_config.xml")
        assertEquals("locale-config", root.tagName)

        val locales = root.elements("locale").map { it.getAttribute("android:name") }
        assertEquals(listOf("en", "da"), locales)
    }

    @Test
    fun `resolveAvailability handles SDK 34+ framework and pre-34 APK vs unavailable`() {
        assertEquals(
            HealthConnectAvailability.AVAILABLE_FRAMEWORK,
            HealthConnectSyncManager.resolveAvailability(Build.VERSION_CODES.UPSIDE_DOWN_CAKE) { false }
        )
        assertEquals(
            HealthConnectAvailability.AVAILABLE_FRAMEWORK,
            HealthConnectSyncManager.resolveAvailability(35) { false }
        )
        assertEquals(
            HealthConnectAvailability.AVAILABLE_APK,
            HealthConnectSyncManager.resolveAvailability(Build.VERSION_CODES.TIRAMISU) { true }
        )
        assertEquals(
            HealthConnectAvailability.UNAVAILABLE,
            HealthConnectSyncManager.resolveAvailability(Build.VERSION_CODES.TIRAMISU) { false }
        )
    }

    @Test
    fun `HealthConnectSyncManager reports local-only and builds expected intents`() {
        val manager = HealthConnectSyncManager(context)
        assertTrue(manager.isLocalOnly)
        assertEquals(
            HealthConnectAvailability.AVAILABLE_FRAMEWORK,
            manager.checkAvailability(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
        )
        assertEquals(
            HealthConnectAvailability.UNAVAILABLE,
            manager.checkAvailability(Build.VERSION_CODES.TIRAMISU)
        )

        val frameworkIntent = manager.buildPermissionsSettingsIntent(HealthConnectAvailability.AVAILABLE_FRAMEWORK)
        assertEquals(HealthConnectSyncManager.ACTION_MANAGE_HEALTH_PERMISSIONS, frameworkIntent.action)
        assertEquals(context.packageName, frameworkIntent.getStringExtra(Intent.EXTRA_PACKAGE_NAME))

        val apkIntent = manager.buildPermissionsSettingsIntent(HealthConnectAvailability.AVAILABLE_APK)
        assertEquals(HealthConnectSyncManager.ACTION_HEALTH_CONNECT_SETTINGS, apkIntent.action)

        val fallbackIntent = manager.buildPermissionsSettingsIntent(HealthConnectAvailability.UNAVAILABLE)
        assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, fallbackIntent.action)
        assertEquals("package:${context.packageName}", fallbackIntent.dataString)
    }

    @Test
    fun `UiText resolves DynamicString and StringResource with Context`() {
        val dynamic = UiText.DynamicString("Custom label")
        val resource = UiText.StringResource(R.string.app_name)
        val resourceWithArgs = UiText.StringResource(R.string.app_name, "extra")

        assertEquals("Custom label", dynamic.asString(context))
        assertEquals("IronLog", resource.asString(context))
        assertEquals(UiText.StringResource(R.string.app_name), resource)
        assertEquals(UiText.StringResource(R.string.app_name).hashCode(), resource.hashCode())
        assertNotEquals(resource, resourceWithArgs)
    }
}
