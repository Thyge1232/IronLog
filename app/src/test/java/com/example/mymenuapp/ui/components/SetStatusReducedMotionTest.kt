package com.example.mymenuapp.ui.components

import android.content.Context
import android.provider.Settings
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.example.mymenuapp.ui.theme.LocalMotionEnabled
import com.example.mymenuapp.ui.theme.motionEnabled
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** FR-79b: "fjern animationer" i systemindstillingerne når hele vejen til morph-beslutningen. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class SetStatusReducedMotionTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun setAnimatorScale(scale: Float) {
        assertTrue(
            Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, scale)
        )
    }

    @After
    fun restoreAnimatorScale() {
        Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    }

    @Test
    fun `animator scale 0 in system settings turns the morph off`() {
        setAnimatorScale(0f)

        val scale = systemAnimationScale(context)
        assertEquals(0f, scale, 0f)
        assertFalse(statusAnimationEnabled(scale))
        val morph = statusMorph(SetStatus.Planned, SetStatus.Done, statusAnimationEnabled(scale))
        assertFalse("shape must switch in the same frame", morph?.animate ?: true)
    }

    @Test
    fun `animator scale 1 in system settings keeps the morph on`() {
        setAnimatorScale(1f)

        val scale = systemAnimationScale(context)
        assertTrue(statusAnimationEnabled(scale))
        val morph = statusMorph(SetStatus.Planned, SetStatus.Done, statusAnimationEnabled(scale))
        assertTrue(morph?.animate ?: false)
    }

    @Test
    fun `SetStatusShape renders at zero dimension without NaN or crash`() {
        compose.setContent {
            IronLogTheme {
                SetStatus.entries.forEach { status ->
                    SetStatusShape(status = status, modifier = Modifier.size(0.dp))
                }
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun `SetStatusShape transitions cleanly under reduced motion and full motion`() {
        val status = mutableStateOf(SetStatus.Planned)
        val motion = mutableStateOf(false)
        compose.setContent {
            IronLogTheme {
                CompositionLocalProvider(LocalMotionEnabled provides motion.value) {
                    SetStatusShape(status = status.value, modifier = Modifier.size(56.dp))
                }
            }
        }
        compose.waitForIdle()

        status.value = SetStatus.Active
        compose.waitForIdle()
        status.value = SetStatus.Done
        compose.waitForIdle()

        motion.value = true
        status.value = SetStatus.Planned
        compose.waitForIdle()
        status.value = SetStatus.Done
        compose.waitForIdle()
    }

    @Test
    fun `motionEnabled falls back to system setting without IronLogTheme`() {
        setAnimatorScale(0f)
        var measured: Boolean? = null
        compose.setContent {
            measured = motionEnabled()
        }
        compose.waitForIdle()
        assertEquals(false, measured)
    }

    @Test
    fun `IronLogTheme provides LocalMotionEnabled and respects override`() {
        setAnimatorScale(1f)
        var themeMotion: Boolean? = null
        var overriddenMotion: Boolean? = null
        compose.setContent {
            IronLogTheme {
                themeMotion = motionEnabled()
                CompositionLocalProvider(LocalMotionEnabled provides false) {
                    overriddenMotion = motionEnabled()
                }
            }
        }
        compose.waitForIdle()
        assertEquals(true, themeMotion)
        assertEquals(false, overriddenMotion)
    }
}
