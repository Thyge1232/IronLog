package com.example.mymenuapp.ui.theme

import android.provider.Settings
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode

val SpatialFastSpring: SpringSpec<Float> = spring(dampingRatio = 0.9f, stiffness = 1400f)

/** Langsommere fjeder til fejring (PR-burst, cookie-morph); stadig under ~500 ms. */
val CelebrationSpring: SpringSpec<Float> = spring(dampingRatio = 0.55f, stiffness = 380f)

/**
 * Systemets "fjern animationer" sætter skalaen til 0 (DESIGN.md §Motion). Al pynt-bevægelse
 * spørger her og springer til sluttilstanden, når svaret er false. Previews (inspection mode)
 * får false; Roborazzi-goldens viser sluttilstanden, fordi testuret kører animationer færdige.
 */
@Composable
fun motionEnabled(): Boolean {
    if (LocalInspectionMode.current) return false
    val resolver = LocalContext.current.contentResolver
    return Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
}
