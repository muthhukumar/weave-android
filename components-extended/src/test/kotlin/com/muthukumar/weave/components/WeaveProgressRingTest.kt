package com.muthukumar.weave.components

import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import com.muthukumar.weave.Weave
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

/** The progress ring and the thinking indicator. */
@RunWith(RobolectricTestRunner::class)
class WeaveProgressRingTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun progressExtras() = compose.weaveSnapshot("WeaveProgressRing", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
                WeaveProgressRing(0.42f)
                WeaveProgressRing(0.8f, size = Weave.size.iconLg, showNumber = false)
                WeaveProgressRing(0.6f, center = { WeaveIcon(Weave.icons.check, null, tint = Weave.colors.accentText) })
                WeaveProgressRing(0.6f, center = { WeaveText("3/5", style = Weave.type.caption) })
            }
            WeaveThinking(verbs = listOf("Thinking"))
        }
    }

    /** The unknown ring: a spinning arc, no centre number, and "In progress" on the platform node. */
    @Test
    fun indeterminateRingSpinsAndSaysInProgressWithoutANumber() {
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            view = LocalView.current
            WeaveProgressRing(null, Modifier.testTag("ring"))
        }
        compose.mainClock.advanceTimeByFrame()
        val info = nodeInfo("ring")
        assertEquals("In progress", info.stateDescription)
        assertEquals(null, info.rangeInfo)
        assertEquals(0, compose.onAllNodesWithText("%", substring = true, useUnmergedTree = true).fetchSemanticsNodes().size)
        val first = pixels("ring")
        compose.mainClock.advanceTimeBy(600)
        assertTrue("the arc has turned", differing(pixels("ring"), first) > 0)
        compose.assertWeaveA11y()
    }

    /** A custom centre is the caller's to show, unknown or known; only the percentage number is hidden. */
    @Test
    fun customCentreStillShowsWhenIndeterminate() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveProgressRing(null, Modifier.testTag("ring"), center = { WeaveText("3/5", style = Weave.type.caption) })
        }
        compose.waitForIdle()
        assertEquals(1, compose.onAllNodesWithText("3/5", useUnmergedTree = true).fetchSemanticsNodes().size)
    }

    /** 99.4% is "99%" in the centre and spoken; odd values clamp or turn unknown instead of crashing. */
    @Test
    fun ninetyNineIs99AndOddValuesAreSafe() {
        var progress by mutableStateOf<Float?>(0.994f)
        compose.setWeaveContent(reduceMotion = true) {
            view = LocalView.current
            WeaveProgressRing(progress, Modifier.testTag("ring"))
        }
        compose.waitForIdle()
        assertEquals("99 percent.", nodeInfo("ring").stateDescription)
        assertEquals("99%", centreText())
        progress = 1.7f
        compose.waitForIdle()
        assertEquals("100 percent.", nodeInfo("ring").stateDescription)
        assertEquals("100%", centreText())
        progress = Float.NaN
        compose.waitForIdle()
        assertEquals("NaN turns unknown", "In progress", nodeInfo("ring").stateDescription)
        assertEquals("", centreText())
        progress = -0.2f
        compose.waitForIdle()
        assertEquals("0 percent.", nodeInfo("ring").stateDescription)
    }

    /** Known ↔ unknown ends in the right state, with the determinate ring at rest asking for no frames. */
    @Test
    fun switchingEndsInTheRightStateAndRestAsksForNoFrames() {
        var progress by mutableStateOf<Float?>(0.4f)
        var compositions = 0
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            view = LocalView.current
            compositions++
            WeaveProgressRing(progress, Modifier.testTag("ring"))
        }
        compose.mainClock.advanceTimeBy(1_000)
        assertEquals(0.4f, nodeInfo("ring").rangeInfo.current)
        val settled = compositions
        val first = pixels("ring")
        repeat(30) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("at rest it does not recompose", settled, compositions)
        assertEquals("at rest it does not redraw", 0, differing(pixels("ring"), first))
        progress = null
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeBy(300)
        assertEquals("unknown now", "In progress", nodeInfo("ring").stateDescription)
        val spinning = pixels("ring")
        compose.mainClock.advanceTimeBy(600)
        assertTrue("and it is turning", differing(pixels("ring"), spinning) > 0)
        progress = 0.75f
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeBy(1_000)
        assertEquals(0.75f, nodeInfo("ring").rangeInfo.current)
        assertEquals("75%", centreText())
    }

    /** Under reduce motion the unknown arc is a still arc and a known ring is at its value at once. */
    @Test
    fun reduceMotionHoldsTheRingStill() {
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) {
            Row {
                WeaveProgressRing(null, Modifier.testTag("unknown"))
                WeaveProgressRing(0.42f, Modifier.testTag("known"))
            }
        }
        compose.mainClock.advanceTimeByFrame()
        val unknown = pixels("unknown")
        val known = pixels("known")
        repeat(24) { compose.mainClock.advanceTimeByFrame() }
        assertEquals(0, differing(pixels("unknown"), unknown))
        assertEquals(0, differing(pixels("known"), known))
    }

    /** The ring turns clockwise in right to left too: the picture is the same, only the layout mirrors. */
    @Test
    fun rightToLeftTurnsTheSameClockwiseWay() {
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            Row {
                WeaveProgressRing(0.42f, Modifier.testTag("ltr"))
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    WeaveProgressRing(0.42f, Modifier.testTag("rtl"))
                }
            }
        }
        compose.mainClock.advanceTimeBy(1_000)
        // The same clockwise arc in both: only rasterisation at different offsets may differ, by a few edge pixels.
        assertTrue("the same turning, mirrored layout only: ${differing(pixels("ltr"), pixels("rtl"))}", differing(pixels("ltr"), pixels("rtl")) < 20)
    }

    @Test
    fun unknown() = compose.weaveSnapshot("WeaveProgressRing_indeterminate", weaveVariants(TestThemes.all)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveProgressRing(null)
            WeaveProgressRing(null, size = Weave.size.iconLg, showNumber = false)
            WeaveProgressRing(null, color = Weave.colors.danger, center = { WeaveText("3/5", style = Weave.type.caption) })
            WeaveProgressRing(0.994f)
        }
    }

    /** The centre words as drawn, digit by digit in their left-to-right order. */
    private fun centreText(): String {
        val texts = mutableListOf<Pair<Float, String>>()
        fun walk(node: SemanticsNode) {
            node.config.getOrNull(SemanticsProperties.Text)?.forEach { texts.add(node.boundsInRoot.left to it.text) }
            node.children.forEach(::walk)
        }
        walk(compose.onRoot(useUnmergedTree = true).fetchSemanticsNode())
        return texts.sortedBy { it.first }.joinToString("") { it.second }
    }

    private var view: View? = null

    private fun nodeInfo(tag: String): AccessibilityNodeInfo {
        val node = compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode()
        val provider = requireNotNull(view?.accessibilityNodeProvider) { "the window has no accessibility provider" }
        return requireNotNull(provider.createAccessibilityNodeInfo(node.id)) { "the ring node is not in the tree" }
    }

    private fun pixels(tag: String) = compose.onNodeWithTag(tag).captureToImage().toPixelMap()

    private fun differing(a: androidx.compose.ui.graphics.PixelMap, b: androidx.compose.ui.graphics.PixelMap): Int {
        var count = 0
        for (y in 0 until minOf(a.height, b.height)) {
            for (x in 0 until minOf(a.width, b.width)) {
                val p = a[x, y]
                val q = b[x, y]
                if (maxOf(abs(p.red - q.red), abs(p.green - q.green), abs(p.blue - q.blue)) > 0.02f) count++
            }
        }
        return count
    }
}
