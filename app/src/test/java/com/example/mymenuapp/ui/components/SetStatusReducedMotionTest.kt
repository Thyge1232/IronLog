package com.example.mymenuapp.ui.components

import android.content.Context
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** FR-79b: "fjern animationer" i systemindstillingerne når hele vejen til morph-beslutningen. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class SetStatusReducedMotionTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun setAnimatorScale(scale: Float) {
        assertTrue(
            Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, scale)
        )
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
}
