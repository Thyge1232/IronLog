package com.example.mymenuapp.ui.components

import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.example.mymenuapp.ui.theme.findActivity
import com.example.mymenuapp.ui.theme.footerTopEdge
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class SharedUiComponentsOptimizationTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `findActivity unwraps nested ContextWrapper and returns null for non-Activity`() {
        var activityFromCompose: android.app.Activity? = null
        compose.setContent {
            activityFromCompose = androidx.compose.ui.platform.LocalContext.current.findActivity()
        }
        compose.waitForIdle()

        val activity = requireNotNull(activityFromCompose)
        assertSame(activity, activity.findActivity())
        assertSame(activity, ContextWrapper(ContextWrapper(activity)).findActivity())

        val appContext: Context = ApplicationProvider.getApplicationContext()
        assertNull(appContext.findActivity())
        assertNull(object : ContextWrapper(null) {}.findActivity())
    }

    @Test
    fun `buttonLabelMinFontSize clamps to labelLarge at small fontScale`() {
        var minSize: TextUnit? = null
        var maxSize: TextUnit? = null
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = density.density, fontScale = 0.5f)
            ) {
                IronLogTheme {
                    minSize = buttonLabelMinFontSize()
                    maxSize = MaterialTheme.typography.labelLarge.fontSize
                }
            }
        }
        compose.waitForIdle()

        val min = requireNotNull(minSize)
        val max = requireNotNull(maxSize)
        assertTrue("minFontSize $min maa ikke overstige maxFontSize $max", min.value <= max.value)
        assertEquals(max, min)
    }

    @Test
    fun `scrollAwareFadeEdgesVertical lambda overload reads scroll flags in draw phase`() {
        val canScrollUp = mutableStateOf(false)
        val canScrollDown = mutableStateOf(false)
        var recompositions = 0

        compose.setContent {
            recompositions++
            Box(
                Modifier
                    .size(100.dp)
                    .scrollAwareFadeEdgesVertical(
                        color = Color.Black,
                        canScrollUp = { canScrollUp.value },
                        canScrollDown = { canScrollDown.value }
                    )
            )
        }
        compose.waitForIdle()
        assertEquals(1, recompositions)

        canScrollUp.value = true
        canScrollDown.value = true
        compose.waitForIdle()
        assertEquals("scroll-flag aendring maa ikke rekomponere hosten", 1, recompositions)
    }

    @Test
    fun `scrollAwareFadeEdgesHorizontal lambda overload reads scroll flags in draw phase`() {
        val canScrollStart = mutableStateOf(false)
        val canScrollEnd = mutableStateOf(false)
        var recompositions = 0

        compose.setContent {
            recompositions++
            Box(
                Modifier
                    .size(100.dp)
                    .scrollAwareFadeEdgesHorizontal(
                        color = Color.Black,
                        canScrollStart = { canScrollStart.value },
                        canScrollEnd = { canScrollEnd.value }
                    )
            )
        }
        compose.waitForIdle()
        assertEquals(1, recompositions)

        canScrollStart.value = true
        canScrollEnd.value = true
        compose.waitForIdle()
        assertEquals("scroll-flag aendring maa ikke rekomponere hosten", 1, recompositions)
    }

    @Test
    fun `footerTopEdge and RowChevron render cleanly across state changes`() {
        val expanded = mutableStateOf(false)
        compose.setContent {
            IronLogTheme {
                Box(Modifier.size(64.dp).footerTopEdge()) {
                    RowChevron(expanded = expanded.value, targetName = "Day 1")
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Expand Day 1").assertIsDisplayed()

        expanded.value = true
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Collapse Day 1").assertIsDisplayed()
    }
}
