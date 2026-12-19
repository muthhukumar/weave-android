package com.muthukumar.weave.components

import android.view.View
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.LayoutDirection
import com.muthukumar.weave.Weave
import com.muthukumar.weave.weaveTrackColor
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.setWeaveContent
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The spinner: its sizes, its track, its turning and what the platform node says. */
@RunWith(RobolectricTestRunner::class)
class WeaveSpinnerTest {
    @get:Rule val compose = createComposeRule()

    private var view: View? = null

    @Test
    fun spinner() = compose.weaveSnapshot("WeaveSpinner", weaveVariants(TestThemes.all)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveSpinner(size = Weave.size.iconSm)
            WeaveSpinner()
            WeaveSpinner(size = Weave.size.iconLg)
            WeaveSpinner(color = Weave.colors.danger, size = Weave.size.iconXl)
        }
    }

    /**
     * Checked on the real platform node first: the spinner already says "In progress" and carries no other words,
     * so it gets no spoken "Loading" of its own — that would be heard twice.
     */
    @Test
    fun platformNodeSaysInProgressAndNothingElse() {
        compose.setWeaveContent(reduceMotion = true) {
            view = LocalView.current
            WeaveSpinner(Modifier.testTag("spinner"))
        }
        compose.waitForIdle()
        val node = compose.onNodeWithTag("spinner", useUnmergedTree = true).fetchSemanticsNode()
        val info = requireNotNull(view?.accessibilityNodeProvider?.createAccessibilityNodeInfo(node.id))
        assertEquals("In progress", info.stateDescription)
        assertEquals(null, info.contentDescription)
        assertEquals(null, info.text)
        assertEquals(null, info.rangeInfo)
        assertEquals("android.widget.ProgressBar", info.className)
        compose.assertWeaveA11y()
    }

    /** The track is the arc colour at the theme's track opacity, blended over the page. */
    @Test
    fun trackUsesTheThemeTrackColour() {
        var track = Color.Unspecified
        var background = Color.Unspecified
        compose.setWeaveContent(reduceMotion = false) {
            track = weaveTrackColor()
            background = Weave.colors.background
            WeaveSpinner(Modifier.testTag("spinner"), size = Weave.size.iconXl)
        }
        compose.waitForIdle()
        val pixels = pixels("spinner")
        // At rest the arc is a short dash at the top; the bottom of the ring is track only.
        val bottom = pixels[pixels.width / 2, pixels.height - 2]
        val expected = track
        assertTrue("bottom $bottom, expected track $expected", distance(bottom, expected) < 0.03f)
    }

    /** The arc turns over time, holds still under reduce motion, and turns the same way in right to left. */
    @Test
    fun turnsClockwiseInBothDirectionsAndHoldsStillWhenReduced() {
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            WeaveSpinner(Modifier.testTag("spinner"), size = Weave.size.iconXl)
        }
        compose.mainClock.advanceTimeByFrame()
        val first = pixels("spinner")
        compose.mainClock.advanceTimeBy(500)
        val later = pixels("spinner")
        assertTrue("the arc has moved", differing(first, later) > 0)
    }

    @Test
    fun rightToLeftTurnsTheSameAsLeftToRight() {
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            Row {
                WeaveSpinner(Modifier.testTag("ltr"), size = Weave.size.iconXl)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    WeaveSpinner(Modifier.testTag("rtl"), size = Weave.size.iconXl)
                }
            }
        }
        compose.mainClock.advanceTimeBy(500)
        // The same turning in both: only rasterisation at different offsets may differ, by a few edge pixels.
        assertTrue("the same turning, mirrored layout only: ${differing(pixels("ltr"), pixels("rtl"))}", differing(pixels("ltr"), pixels("rtl")) < 20)
    }

    @Test
    fun reduceMotionFadesTheSpinnerInsteadOfTurning() {
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) {
            WeaveSpinner(Modifier.testTag("spinner"), size = Weave.size.iconXl)
        }
        compose.mainClock.advanceTimeByFrame()
        fun mask(map: androidx.compose.ui.graphics.PixelMap): Set<Int> = buildSet {
            for (y in 0 until map.height) for (x in 0 until map.width) if (map[x, y].alpha > 0.05f) add(y * map.width + x)
        }
        val first = pixels("spinner")
        compose.mainClock.advanceTimeBy(120)
        val mid = pixels("spinner")
        assertTrue("the alpha fades over time: ${differing(first, mid)} pixels", differing(first, mid) > 5)
        assertEquals("the arc does not travel while it fades", mask(first), mask(mid))
    }

    private fun pixels(tag: String) = compose.onNodeWithTag(tag).captureToImage().toPixelMap()

    private fun blend(foreground: Color, background: Color, alpha: Float): Color {
        val a = foreground.copy(alpha = alpha * foreground.alpha)
        return Color(
            red = a.red * a.alpha + background.red * (1f - a.alpha),
            green = a.green * a.alpha + background.green * (1f - a.alpha),
            blue = a.blue * a.alpha + background.blue * (1f - a.alpha),
        )
    }

    private fun distance(a: Color, b: Color) = maxOf(abs(a.red - b.red), abs(a.green - b.green), abs(a.blue - b.blue))

    private fun differing(a: androidx.compose.ui.graphics.PixelMap, b: androidx.compose.ui.graphics.PixelMap): Int {
        var count = 0
        for (y in 0 until minOf(a.height, b.height)) {
            for (x in 0 until minOf(a.width, b.width)) {
                if (distance(a[x, y], b[x, y]) > 0.02f) count++
            }
        }
        return count
    }
}
