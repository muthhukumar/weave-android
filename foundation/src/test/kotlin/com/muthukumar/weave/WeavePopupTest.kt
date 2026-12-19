package com.muthukumar.weave

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.preview.TemplateTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * The popup's placement: one table of every position and alignment, then the real popup at the window's edges.
 *
 * A popup is a window of its own, and Robolectric reports the bounds of what is inside it in that window's own
 * coordinates, never the screen's. So the window offset a real popup is given is checked through the corner it decides
 * to grow from, which its placement comes from, and the table proves that corner and the offset are one answer.
 */
@RunWith(RobolectricTestRunner::class)
class WeavePopupTest {
    @get:Rule val compose = createComposeRule()

    private val theme = TemplateTheme.definition
    private val light = theme.defaultLight

    @Composable
    private fun Themed(
        direction: LayoutDirection = LayoutDirection.Ltr,
        reduce: Boolean = true,
        content: @Composable () -> Unit,
    ) {
        WeaveTheme(theme, mode = light, reduceMotion = reduce) {
            CompositionLocalProvider(LocalLayoutDirection provides direction, content = content)
        }
    }

    /** A 360 × 640 window at one pixel per dp, an anchor 100 × 40 at (100, 300), a popup 120 × 100. */
    private fun place(
        anchor: IntRect = IntRect(100, 300, 200, 340),
        popup: IntSize = IntSize(120, 100),
        position: WeavePopupPosition = WeavePopupPosition.Auto,
        alignment: Alignment.Horizontal = Alignment.Start,
        direction: LayoutDirection = LayoutDirection.Ltr,
        window: IntSize = IntSize(360, 640),
    ): WeavePopupPlacement = weavePopupPlacement(anchor, window, popup, position, alignment, direction)

    @Test
    fun autoGoesBelowWhenThereIsRoomAndAboveWhenThereIsNot() {
        assertEquals(WeavePopupPlacement(IntOffset(100, 340), TransformOrigin(0f, 0f)), place())
        val flipped = place(anchor = IntRect(100, 560, 200, 600))
        assertEquals(IntOffset(100, 460), flipped.offset)
        assertEquals("grows up out of the edge that points at the anchor", 1f, flipped.origin.pivotFractionY, 0f)
    }

    @Test
    fun belowFallsBackToAboveAndAboveFallsBackToBelow() {
        assertEquals(IntOffset(100, 460), place(anchor = IntRect(100, 560, 200, 600), position = WeavePopupPosition.Below).offset)
        assertEquals(IntOffset(100, 50), place(anchor = IntRect(100, 10, 200, 50), position = WeavePopupPosition.Above).offset)
        val above = place(position = WeavePopupPosition.Above)
        assertEquals(IntOffset(100, 200), above.offset)
        assertEquals(1f, above.origin.pivotFractionY, 0f)
    }

    @Test
    fun startAndEndLineUpWithTheAnchorsOwnEdges() {
        assertEquals(100, place(alignment = Alignment.Start).offset.x)
        assertEquals(80, place(alignment = Alignment.End).offset.x)
        assertEquals(0f, place(alignment = Alignment.Start).origin.pivotFractionX, 0f)
        assertEquals(1f, place(alignment = Alignment.End).origin.pivotFractionX, 0f)
    }

    @Test
    fun anEdgeWithNoRoomSwitchesToTheOtherOne() {
        // Start would reach past the end of the window: the popup moves to the anchor's other edge instead.
        val switched = place(anchor = IntRect(280, 300, 340, 340), alignment = Alignment.Start)
        assertEquals(220, switched.offset.x)
        assertEquals(1f, switched.origin.pivotFractionX, 0f)
        // End would reach past the start of the window.
        val back = place(anchor = IntRect(10, 300, 100, 340), alignment = Alignment.End)
        assertEquals(10, back.offset.x)
        assertEquals(0f, back.origin.pivotFractionX, 0f)
    }

    @Test
    fun centreLinesUpWithTheMiddleOfTheAnchor() {
        val centred = place(alignment = Alignment.CenterHorizontally)
        assertEquals(90, centred.offset.x)
        assertEquals(0.5f, centred.origin.pivotFractionX, 0f)
    }

    @Test
    fun rightToLeftMirrorsStartAndEnd() {
        val start = place(alignment = Alignment.Start, direction = LayoutDirection.Rtl)
        assertEquals("start is the right edge", 80, start.offset.x)
        assertEquals(1f, start.origin.pivotFractionX, 0f)
        val end = place(alignment = Alignment.End, direction = LayoutDirection.Rtl)
        assertEquals("end is the left edge", 100, end.offset.x)
        assertEquals(0f, end.origin.pivotFractionX, 0f)
        // Start is the right edge here: with no room past the start of the window it moves to the other edge.
        val switched = place(anchor = IntRect(10, 300, 100, 340), alignment = Alignment.Start, direction = LayoutDirection.Rtl)
        assertEquals(10, switched.offset.x)
        assertEquals(0f, switched.origin.pivotFractionX, 0f)
    }

    @Test
    fun atOffsetIsMeasuredFromTheAnchorsCornerAndFlipsAtTheEdge() {
        val inside = place(position = WeavePopupPosition.AtOffset(IntOffset(10, 20)))
        assertEquals(IntOffset(110, 320), inside.offset)
        assertEquals(0f, inside.origin.pivotFractionX, 0f)
        assertEquals(0f, inside.origin.pivotFractionY, 0f)
        // Near the end and the bottom: the popup goes to the other side of the pointer.
        val flipped = place(position = WeavePopupPosition.AtOffset(IntOffset(240, 330)))
        assertEquals(IntOffset(220, 530), flipped.offset)
        assertEquals(1f, flipped.origin.pivotFractionX, 0f)
        assertEquals(1f, flipped.origin.pivotFractionY, 0f)
        // A pointer position never mirrors.
        val rtl = place(position = WeavePopupPosition.AtOffset(IntOffset(10, 20)), direction = LayoutDirection.Rtl)
        assertEquals(IntOffset(110, 320), rtl.offset)
    }

    @Test
    fun aPopupWiderOrTallerThanTheWindowStaysInsideIt() {
        assertEquals(0, place(popup = IntSize(500, 100)).offset.x)
        assertEquals("kept at the top edge", 0, place(popup = IntSize(120, 700)).offset.y)
        assertEquals(0, place(anchor = IntRect(100, 560, 200, 600), popup = IntSize(120, 700)).offset.y)
    }

    /** At the bottom of the window there is no room below, so the real popup grows up out of its bottom edge. */
    @Test
    fun aPopupAtTheBottomEdgeOpensAboveItsAnchor() {
        var transition: WeaveOverlayTransition? = null
        compose.setContent {
            Themed {
                Box(Modifier.fillMaxSize()) {
                    Box(Modifier.align(Alignment.BottomStart).size(100.dp, 40.dp).testTag("anchor")) {
                        WeavePopup(expanded = true, onDismissRequest = {}) { it ->
                            transition = it
                            WeavePopupPanel(it, modifier = Modifier.testTag("panel")) {
                                Box(Modifier.size(120.dp, 80.dp)) {}
                            }
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        assertTrue("it grows up out of its bottom edge, which only an above placement does (${transition!!.origin.pivotFractionY})", transition!!.origin.pivotFractionY > 0.9f)
        assertTrue("and the panel is on screen", compose.onAllNodesWithTag("panel", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun aPopupWithRoomBelowGrowsOutOfItsTopEdge() {
        var transition: WeaveOverlayTransition? = null
        compose.setContent {
            Themed {
                Box(Modifier.fillMaxSize()) {
                    Box(Modifier.align(Alignment.TopStart).size(100.dp, 40.dp)) {
                        WeavePopup(expanded = true, onDismissRequest = {}) { it ->
                            transition = it
                            WeavePopupPanel(it, modifier = Modifier.testTag("panel")) {
                                Box(Modifier.size(120.dp, 80.dp)) {}
                            }
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        assertTrue("it grows down out of its top edge (${transition!!.origin.pivotFractionY})", transition!!.origin.pivotFractionY < 0.1f)
    }

    @Test
    fun matchAnchorWidthHasTheRightWidthInItsFirstFrame() {
        compose.setContent {
            Themed {
                Box(Modifier.size(300.dp, 48.dp)) {
                    WeavePopup(expanded = true, onDismissRequest = {}, matchAnchorWidth = true) { transition ->
                        WeavePopupPanel(transition, modifier = Modifier.testTag("panel")) {
                            Box(Modifier.size(1.dp)) {}
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        assertEquals(300, compose.onNodeWithTag("panel", useUnmergedTree = true).fetchSemanticsNode().size.width)
    }

    /**
     * The corner that touches the anchor is known in the frame the popup appears in, not one frame later: it is set
     * while the popup is measured, and the panel's motion reads it. (Robolectric neither draws a popup window on a
     * test frame nor applies the popover's scale to a popup's bounds, so the frame itself cannot be looked at.)
     */
    @Test
    fun theFirstFrameAlreadyKnowsTheCornerThatTouchesTheAnchor() {
        var transition: WeaveOverlayTransition? = null
        compose.setContent {
            Themed {
                Box(Modifier.fillMaxSize()) {
                    Box(Modifier.align(Alignment.BottomStart).size(100.dp, 40.dp)) {
                        WeavePopup(expanded = true, onDismissRequest = {}) { it ->
                            transition = it
                            WeavePopupPanel(it, modifier = Modifier.testTag("panel")) {
                                Box(Modifier.size(120.dp, 80.dp)) {}
                            }
                        }
                    }
                }
            }
        }
        compose.mainClock.autoAdvance = false
        compose.mainClock.advanceTimeByFrame()
        assertTrue("the popup is on screen", compose.onAllNodesWithTag("panel", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())
        assertTrue("it grows up out of its bottom edge from the first frame (${transition!!.origin.pivotFractionY})", transition!!.origin.pivotFractionY > 0.9f)
    }
}
