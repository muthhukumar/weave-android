package com.muthukumar.weave.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveFrames
import com.muthukumar.weave.testing.weaveProbe
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import kotlin.math.abs
import kotlin.math.roundToInt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The PIN dots: display-only, clamped, animated fill, error shake and one polite spoken sentence. */
@RunWith(RobolectricTestRunner::class)
class WeavePinDotsTest {
    @get:Rule val compose = createComposeRule()

    private val haptics = RecordingHaptics()
    private var view: View? = null
    private var density = 1f

    private fun show(reduceMotion: Boolean = true, content: @Composable () -> Unit) {
        compose.setContent {
            CompositionLocalProvider(LocalHapticFeedback provides haptics) {
                WeaveTheme(TestThemes.default, mode = TestThemes.default.defaultLight, reduceMotion = reduceMotion) {
                    Box(Modifier.fillMaxSize().background(Weave.colors.background)) {
                        view = LocalView.current
                        density = LocalDensity.current.density
                        content()
                    }
                }
            }
        }
    }

    private fun bounds(tag: String) = compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

    private fun size(tag: String) = compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().size

    private fun spoken(): String =
        compose.onNodeWithTag(PIN_DOTS_TAG, useUnmergedTree = true).fetchSemanticsNode()
            .config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString().orEmpty()

    private fun nodeInfo(): AccessibilityNodeInfo {
        val node = compose.onNodeWithTag(PIN_DOTS_TAG, useUnmergedTree = true).fetchSemanticsNode()
        val provider = requireNotNull(view?.accessibilityNodeProvider) { "the view has no accessibility provider" }
        return requireNotNull(provider.createAccessibilityNodeInfo(node.id)) { "the dots are not in the tree" }
    }

    private fun colorDiff(a: Color, b: Color): Float =
        maxOf(abs(a.red - b.red), abs(a.green - b.green), abs(a.blue - b.blue))

    @Test
    fun pinDots() = compose.weaveSnapshot("WeavePinDots", weaveVariants(TestThemes.all)) {
        WeavePinDots(length = 6, filled = 3)
    }

    @Test
    fun pinDotsEmpty() = compose.weaveSnapshot("WeavePinDots_empty", weaveVariants(TestThemes.all)) {
        WeavePinDots(length = 6, filled = 0)
    }

    @Test
    fun pinDotsFull() = compose.weaveSnapshot("WeavePinDots_full", weaveVariants(TestThemes.all)) {
        WeavePinDots(length = 6, filled = 6)
    }

    @Test
    fun pinDotsError() = compose.weaveSnapshot("WeavePinDots_error", weaveVariants(TestThemes.all)) {
        WeavePinDots(length = 6, filled = 2, error = true)
    }

    @Test
    fun pinDotsNarrow() = compose.weaveSnapshot("WeavePinDots_narrow", weaveVariants(TestThemes.all)) {
        Box(Modifier.width(320.dp)) {
            WeavePinDots(length = 24, filled = 10)
        }
    }

    @Test
    fun filledClampsAndOnePoliteSentenceIncludesError() {
        var length by mutableStateOf(4)
        var filled by mutableStateOf(-3)
        var error by mutableStateOf(false)
        show {
            WeavePinDots(length = length, filled = filled, error = error, label = "PIN")
        }
        compose.waitForIdle()
        assertEquals("PIN, 0 of 4 entered", spoken())
        assertTrue(compose.onNodeWithTag(PIN_DOTS_TAG, useUnmergedTree = true).fetchSemanticsNode().config.getOrNull(SemanticsProperties.LiveRegion) == LiveRegionMode.Polite)
        compose.assertWeaveA11y()
        filled = 99
        compose.waitForIdle()
        assertEquals("PIN, 4 of 4 entered", spoken())
        error = true
        compose.waitForIdle()
        assertEquals("PIN, 4 of 4 entered, error", spoken())
        val info = nodeInfo()
        assertEquals("PIN, 4 of 4 entered, error", info.contentDescription.toString())
        assertEquals("the dots say one sentence and nothing else", null, info.text)
        assertEquals("the dots are one accessibility node", 0, info.childCount)
        val probe = compose.weaveProbe()
        val dotLines = probe.lines().filter { it.contains("tag=$PIN_DOT_TAG-") }
        assertTrue("the dots are cleared from TalkBack:\n$probe", dotLines.isNotEmpty() && dotLines.all { it.contains("NOT OFFERED") })
        assertTrue("the whole row is spoken once:\n$probe", probe.lines().count { it.contains("description=PIN, 4 of 4 entered, error") } == 1)
        compose.assertWeaveA11y()
        length = 0
        filled = 2
        compose.waitForIdle()
        assertEquals("PIN, 0 of 0 entered, error", spoken())
        assertEquals(0, compose.onAllNodesWithTag("$PIN_DOT_TAG-0", useUnmergedTree = true).fetchSemanticsNodes().size)
        compose.assertWeaveA11y()
    }

    @Test
    fun dotFillsWithColorAndScaleMotionWithoutMovingNeighbours() {
        var filled by mutableStateOf(0)
        show(reduceMotion = false) {
            Column(Modifier.padding(Weave.space.space3).background(Weave.colors.background)) {
                WeavePinDots(length = 3, filled = filled, modifier = Modifier.testTag("dots"))
            }
        }
        compose.waitForIdle()
        val dot0 = compose.onNodeWithTag("$PIN_DOT_TAG-0", useUnmergedTree = true)
        val rest0 = size("$PIN_DOT_TAG-0")
        val rest1 = size("$PIN_DOT_TAG-1")
        val rest2 = size("$PIN_DOT_TAG-2")
        val restBounds1 = bounds("$PIN_DOT_TAG-1")
        val restBounds2 = bounds("$PIN_DOT_TAG-2")
        compose.mainClock.autoAdvance = false
        filled = 1
        val frames = compose.weaveFrames(40) { dot0.captureToImage() }
        val colors = frames.map { image ->
            val p = image.toPixelMap()
            val c = p[p.width / 2, p.height / 2]
            Triple((c.red * 255).roundToInt(), (c.green * 255).roundToInt(), (c.blue * 255).roundToInt())
        }
        assertTrue("the filled dot changes colour through more than four steps: ${colors.distinct().size}", colors.distinct().size > 4)
        val bg = frames.last().toPixelMap().let { it[0, 0] }
        val centerFirst = frames.indexOfFirst { im ->
            val p = im.toPixelMap()
            colorDiff(p[p.width / 2, p.height / 2], bg) > 0.01f
        }
        assertTrue("the dot starts filling", centerFirst >= 0)
        val start = frames[centerFirst].toPixelMap()
        val centerStart = colorDiff(start[start.width / 2, start.height / 2], bg)
        val topStart = colorDiff(start[start.width / 2, 0], bg)
        val settled = frames.last().toPixelMap()
        val centerEnd = colorDiff(settled[settled.width / 2, settled.height / 2], bg)
        val topEnd = colorDiff(settled[settled.width / 2, 0], bg)
        assertTrue(
            "the dot grows from a smaller scale: at the start the top edge is $topStart against the centre $centerStart; settled $topEnd vs $centerEnd",
            topStart < centerStart * 0.7f && topEnd > topStart,
        )
        assertTrue("the dot fades in as it grows (start $centerStart, settled $centerEnd)", centerStart < centerEnd * 0.85f)
        assertEquals("the dot keeps its layout size", rest0, size("$PIN_DOT_TAG-0"))
        assertEquals("neighbours do not move", restBounds1, bounds("$PIN_DOT_TAG-1"))
        assertEquals("neighbours do not move", restBounds2, bounds("$PIN_DOT_TAG-2"))
        assertEquals(rest1, size("$PIN_DOT_TAG-1"))
        assertEquals(rest2, size("$PIN_DOT_TAG-2"))
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun pinDotStartScaleIsTheSharedSixtyPercent() {
        assertEquals(0.6f, Weave.metrics.pinDotStartScale, 0.0001f)
    }

    @Test
    fun theVeryFirstDrawnFrameOfAFilledDotStartsSmallAndFaded() {
        var filled by mutableStateOf(0)
        var captureFirstFrame = false
        var firstFrame: Pair<Int, Float>? = null
        var box = androidx.compose.ui.geometry.Rect.Zero
        fun drawnDot(): Pair<Int, Float> {
            val bmp = Bitmap.createBitmap(view!!.width, view!!.height, Bitmap.Config.ARGB_8888)
            view!!.draw(Canvas(bmp))
            val left = box.left.toInt() + 2
            val right = box.right.toInt() - 2
            val top = box.top.toInt() + 2
            val bottom = box.bottom.toInt() - 2
            var min = 1f
            var firstX = Int.MAX_VALUE
            var last = -1
            for (y in top until bottom) for (x in left until right) {
                val pixel = bmp.getPixel(x, y)
                val l = (android.graphics.Color.red(pixel) + android.graphics.Color.green(pixel) + android.graphics.Color.blue(pixel)) / (3f * 255f)
                if (l < min) min = l
                if (l < 0.8f) {
                    if (x < firstX) firstX = x
                    if (x > last) last = x
                }
            }
            return (if (firstX <= last) last - firstX + 1 else 0) to min
        }
        compose.setContent {
            CompositionLocalProvider(LocalHapticFeedback provides haptics) {
                WeaveTheme(TestThemes.default, mode = TestThemes.default.defaultLight, reduceMotion = false) {
                    Box(Modifier.fillMaxSize().background(Weave.colors.background)) {
                        view = LocalView.current
                        // Runs as soon as the state change has been composed, before the frame's effects animate it:
                        // the very first frame the new dot can be drawn in.
                        androidx.compose.runtime.SideEffect {
                            if (captureFirstFrame) {
                                captureFirstFrame = false
                                firstFrame = drawnDot()
                            }
                        }
                        Box(Modifier.background(Weave.colors.background)) {
                            WeavePinDots(length = 3, filled = filled, modifier = Modifier.testTag("dots"))
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        box = bounds("$PIN_DOT_TAG-0")
        compose.mainClock.autoAdvance = false
        repeat(4) { compose.mainClock.advanceTimeByFrame() }
        filled = 1
        captureFirstFrame = true
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        val first = requireNotNull(firstFrame) { "the first frame after the change was not drawn" }
        compose.mainClock.advanceTimeBy(2_000)
        compose.waitForIdle()
        val settled = drawnDot()
        assertTrue("the settled dot is drawn: " + settled, settled.first > 2)
        assertTrue("the very first drawn frame is not full ink: first=" + first + " settled=" + settled, first.second > settled.second + 0.05f)
        assertTrue("and it starts smaller than its settled width: first=" + first + " settled=" + settled, first.first < settled.first)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun reduceMotionFillSkipsTheScaleTravel() {
        var filled by mutableStateOf(0)
        show(reduceMotion = true) {
            Box(Modifier.background(Weave.colors.background)) {
                WeavePinDots(length = 3, filled = filled, modifier = Modifier.testTag("dots"))
            }
        }
        compose.waitForIdle()
        val dot0 = compose.onNodeWithTag("$PIN_DOT_TAG-0", useUnmergedTree = true)
        val restSize = size("$PIN_DOT_TAG-0")
        compose.mainClock.autoAdvance = false
        filled = 1
        val frames = compose.weaveFrames(20) { dot0.captureToImage() }
        val bg = frames.last().toPixelMap().let { it[0, 0] }
        val centerFirst = frames.indexOfFirst { im ->
            val p = im.toPixelMap()
            colorDiff(p[p.width / 2, p.height / 2], bg) > 0.01f
        }
        assertTrue("the dot is coloured", centerFirst >= 0)
        val start = frames[centerFirst].toPixelMap()
        val centerStart = colorDiff(start[start.width / 2, start.height / 2], bg)
        val topStart = colorDiff(start[start.width / 2, 0], bg)
        assertTrue(
            "under reduce motion the dot is already full size: top $topStart against centre $centerStart",
            topStart > centerStart * 0.7f,
        )
        assertEquals(restSize, size("$PIN_DOT_TAG-0"))
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun errorShakesDrawingOnlyAndRejectsOnceOnArrival() {
        var error by mutableStateOf(false)
        var generation by mutableStateOf(0)
        show(reduceMotion = false) {
            Box(
                Modifier
                    .testTag("wrap")
                    .background(Weave.colors.background)
                    .padding(Weave.space.space3),
            ) {
                key(generation) {
                    WeavePinDots(length = 6, filled = 2, error = error, modifier = Modifier.testTag("dots"))
                }
            }
        }
        compose.waitForIdle()
        assertEquals("no haptic at the start", emptyList<HapticFeedbackType>(), haptics.played)
        val restDots = size("dots")
        val restFirst = bounds("$PIN_DOT_TAG-0")
        compose.mainClock.autoAdvance = false
        error = true
        val edges = compose.weaveFrames(50) {
            leftMostContent(compose.onNodeWithTag("wrap").captureToImage())
        }
        assertTrue("the dots travel sideways through several places: $edges", edges.distinct().size > 4)
        assertEquals("and come to rest", 1, edges.takeLast(4).distinct().size)
        assertEquals("one reject haptic when error arrives", listOf(HapticFeedbackType.Reject), haptics.played)
        assertEquals("the row's layout size is unchanged", restDots, size("dots"))
        assertEquals("a dot's size is unchanged", restFirst.width, bounds("$PIN_DOT_TAG-0").width)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()

        haptics.clear()
        generation++
        compose.waitForIdle()
        assertEquals("a new composition with the same error does not repeat it", emptyList<HapticFeedbackType>(), haptics.played)
        error = false
        compose.waitForIdle()
        assertEquals("clearing is silent", emptyList<HapticFeedbackType>(), haptics.played)
        error = true
        compose.waitForIdle()
        assertEquals("the error arriving again rejects once", listOf(HapticFeedbackType.Reject), haptics.played)
        compose.assertWeaveA11y()
    }

    @Test
    fun errorPresentAtTheStartNeitherShakesNorRejects() {
        show(reduceMotion = false) {
            Box(
                Modifier
                    .testTag("wrap")
                    .background(Weave.colors.background)
                    .padding(Weave.space.space3),
            ) {
                WeavePinDots(length = 6, filled = 2, error = true)
            }
        }
        compose.waitForIdle()
        assertEquals(emptyList<HapticFeedbackType>(), haptics.played)
        compose.mainClock.autoAdvance = false
        val edges = compose.weaveFrames(20) { leftMostContent(compose.onNodeWithTag("wrap").captureToImage()) }
        assertEquals("it never moves: $edges", 1, edges.distinct().size)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun reduceMotionErrorSkipsTravelButKeepsTheRejectHaptic() {
        var error by mutableStateOf(false)
        show(reduceMotion = true) {
            Box(
                Modifier
                    .testTag("wrap")
                    .background(Weave.colors.background)
                    .padding(Weave.space.space3),
            ) {
                WeavePinDots(length = 6, filled = 2, error = error)
            }
        }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        error = true
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        assertEquals("the haptic still plays", listOf(HapticFeedbackType.Reject), haptics.played)
        val edges = compose.weaveFrames(20) { leftMostContent(compose.onNodeWithTag("wrap").captureToImage()) }
        assertEquals("the dots never travel sideways: $edges", 1, edges.distinct().size)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun manyDotsShrinkGapsFirstThenDotsAndStayInside320dp() {
        var length by mutableStateOf(24)
        show {
            Box(Modifier.width(320.dp).testTag("box")) {
                WeavePinDots(length = length, filled = 4, modifier = Modifier.testTag("dots"))
            }
        }
        compose.waitForIdle()
        val first = bounds("$PIN_DOT_TAG-0")
        val second = bounds("$PIN_DOT_TAG-1")
        assertEquals("dots keep 12dp while only the gaps shrink", 12f * density, first.width, 0.25f)
        val gap = (second.left - first.right) / density
        assertTrue("the gap shrinks below the 8dp rest gap but stays open: $gap", gap > 0.5f && gap < 7.5f)
        val last = bounds("$PIN_DOT_TAG-23")
        assertTrue("the row fits 320dp: ${(last.right - bounds("dots").left) / density}", (last.right - bounds("dots").left) / density <= 320.5f)

        length = 40
        compose.waitForIdle()
        val shrunk = bounds("$PIN_DOT_TAG-0")
        val shrunkGap = (bounds("$PIN_DOT_TAG-1").left - shrunk.right) / density
        assertTrue("forty dots shrink the dots too: ${shrunk.width / density}", shrunk.width / density in 2f..11.5f)
        assertTrue("and their gaps close: $shrunkGap", shrunkGap < 0.5f)
        val last40 = bounds("$PIN_DOT_TAG-39")
        assertTrue("the forty dots fit in 320dp: ${(last40.right - bounds("dots").left) / density}", (last40.right - bounds("dots").left) / density <= 320.5f)
        compose.assertWeaveA11y()
    }

    @Test
    fun intrinsicHeightMatchesPlainDotsAndRtlKeepsTheRowInside() {
        show {
            Column(Modifier.width(240.dp)) {
                WeavePinDots(length = 6, filled = 3, modifier = Modifier.testTag("plain"))
                Row(Modifier.height(IntrinsicSize.Min).testTag("row")) {
                    WeavePinDots(length = 6, filled = 3)
                }
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    WeavePinDots(length = 6, filled = 3, modifier = Modifier.testTag("rtl"))
                }
            }
        }
        compose.waitForIdle()
        val plain = bounds("plain")
        val row = bounds("row")
        assertTrue("plain dots are wider than zero", plain.width > 0f)
        assertEquals("the dots are the same height in an intrinsic row", plain.height, row.height, 0f)
        assertEquals("the width is its intrinsic width", plain.width, row.width, 0f)
        val rtl = bounds("rtl")
        assertEquals(plain.width, rtl.width, 1f)
        assertEquals(plain.height, rtl.height, 1f)
        val rtlDots = compose.onAllNodesWithTag("$PIN_DOT_TAG-0", useUnmergedTree = true).fetchSemanticsNodes()
        assertEquals(
            "the RTL row has its first dot inside it",
            1,
            rtlDots.count {
                val b = it.boundsInRoot
                b.left >= rtl.left - 1f && b.right <= rtl.right + 1f && b.top >= rtl.top - 1f && b.bottom <= rtl.bottom + 1f
            },
        )
    }
}
