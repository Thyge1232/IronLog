package com.example.mymenuapp.data.health

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

enum class HealthConnectAvailability {
    AVAILABLE_FRAMEWORK,
    AVAILABLE_APK,
    UNAVAILABLE
}

/** Local-only Health Connect availability and permission/settings intent helper (0 network calls). */
@Singleton
class HealthConnectSyncManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    val isLocalOnly: Boolean = true

    fun checkAvailability(sdkInt: Int = Build.VERSION.SDK_INT): HealthConnectAvailability =
        resolveAvailability(sdkInt) { isHealthConnectApkInstalled() }

    fun buildPermissionsSettingsIntent(
        availability: HealthConnectAvailability = checkAvailability()
    ): Intent = when (availability) {
        HealthConnectAvailability.AVAILABLE_FRAMEWORK -> Intent(ACTION_MANAGE_HEALTH_PERMISSIONS).apply {
            putExtra(Intent.EXTRA_PACKAGE_NAME, context.packageName)
        }
        HealthConnectAvailability.AVAILABLE_APK -> Intent(ACTION_HEALTH_CONNECT_SETTINGS)
        HealthConnectAvailability.UNAVAILABLE -> Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)
        )
    }

    private fun isHealthConnectApkInstalled(): Boolean = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(
                HEALTH_CONNECT_PACKAGE,
                PackageManager.PackageInfoFlags.of(0)
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(HEALTH_CONNECT_PACKAGE, 0)
        }
        true
    }.getOrDefault(false)

    companion object {
        internal const val HEALTH_CONNECT_PACKAGE = "com.google.android.apps.healthdata"
        internal const val ACTION_MANAGE_HEALTH_PERMISSIONS =
            "android.health.connect.action.MANAGE_HEALTH_PERMISSIONS"
        internal const val ACTION_HEALTH_CONNECT_SETTINGS =
            "androidx.health.ACTION_HEALTH_CONNECT_SETTINGS"

        internal fun resolveAvailability(
            sdkInt: Int,
            isApkInstalled: () -> Boolean
        ): HealthConnectAvailability = when {
            sdkInt >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> HealthConnectAvailability.AVAILABLE_FRAMEWORK
            isApkInstalled() -> HealthConnectAvailability.AVAILABLE_APK
            else -> HealthConnectAvailability.UNAVAILABLE
        }
    }
}
