package com.example.mymenuapp.ui.theme

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.core.AnimationConstants
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

val SpatialFastSpring: SpringSpec<Float> = spring(dampingRatio = 0.9f, stiffness = 1400f)

/** Langsommere fjeder til fejring (PR-burst, cookie-morph); stadig under ~500 ms. */
val CelebrationSpring: SpringSpec<Float> = spring(dampingRatio = 0.55f, stiffness = 380f)

val LocalMotionEnabled = compositionLocalOf<Boolean?> { null }

internal fun readAnimatorDurationScale(context: Context): Float =
    Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f
    )

@Composable
internal fun rememberMotionEnabled(): Boolean {
    if (LocalInspectionMode.current) return false
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var enabled by remember(context) { mutableStateOf(readAnimatorDurationScale(context) > 0f) }

    DisposableEffect(context, lifecycleOwner) {
        val refresh = { enabled = readAnimatorDurationScale(context) > 0f }
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refresh()
        }
        val contentObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) = refresh()
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
        val uri = Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE)
        if (uri != null) {
            context.contentResolver.registerContentObserver(uri, false, contentObserver)
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            context.contentResolver.unregisterContentObserver(contentObserver)
        }
    }
    return enabled
}

/** Systemets "fjern animationer" sætter skalaen til 0 (DESIGN.md §Motion). Previews får false. */
@Composable
fun motionEnabled(): Boolean {
    if (LocalInspectionMode.current) return false
    return LocalMotionEnabled.current ?: (readAnimatorDurationScale(LocalContext.current) > 0f)
}

/** Returnerer [millis] når motion er aktivt, ellers `0` ved reduceret bevægelse. */
internal fun motionDurationMillis(millis: Int, enabled: Boolean): Int =
    if (enabled) millis.coerceAtLeast(0) else 0

/** Returnerer [millis] når [motionEnabled] er sand, ellers `0` ms. */
@Composable
fun motionDurationMillis(millis: Int): Int =
    motionDurationMillis(millis = millis, enabled = motionEnabled())

/** Tween der falder tilbage til `snap()` (0 ms) når bevægelse er slået fra. */
internal fun <T> motionTween(
    durationMillis: Int = AnimationConstants.DefaultDurationMillis,
    delayMillis: Int = 0,
    easing: Easing = FastOutSlowInEasing,
    enabled: Boolean
): FiniteAnimationSpec<T> =
    if (enabled) tween(durationMillis = durationMillis, delayMillis = delayMillis, easing = easing)
    else snap()

/** Tween der automatisk følger [motionEnabled] og falder tilbage til `snap()` (0 ms). */
@Composable
fun <T> motionTween(
    durationMillis: Int = AnimationConstants.DefaultDurationMillis,
    delayMillis: Int = 0,
    easing: Easing = FastOutSlowInEasing
): FiniteAnimationSpec<T> = motionTween(
    durationMillis = durationMillis,
    delayMillis = delayMillis,
    easing = easing,
    enabled = motionEnabled()
)

/** Spring der falder tilbage til `snap()` (0 ms) når bevægelse er slået fra. */
internal fun <T> motionSpring(
    dampingRatio: Float = Spring.DampingRatioNoBouncy,
    stiffness: Float = Spring.StiffnessMedium,
    visibilityThreshold: T? = null,
    enabled: Boolean
): FiniteAnimationSpec<T> =
    if (enabled) spring(dampingRatio = dampingRatio, stiffness = stiffness, visibilityThreshold = visibilityThreshold)
    else snap()

/** Spring der automatisk følger [motionEnabled] og falder tilbage til `snap()` (0 ms). */
@Composable
fun <T> motionSpring(
    dampingRatio: Float = Spring.DampingRatioNoBouncy,
    stiffness: Float = Spring.StiffnessMedium,
    visibilityThreshold: T? = null
): FiniteAnimationSpec<T> = motionSpring(
    dampingRatio = dampingRatio,
    stiffness = stiffness,
    visibilityThreshold = visibilityThreshold,
    enabled = motionEnabled()
)
