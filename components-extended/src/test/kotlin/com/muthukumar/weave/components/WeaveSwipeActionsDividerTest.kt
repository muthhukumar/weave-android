package com.muthukumar.weave.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveGroupSeparator
import com.muthukumar.weave.WeaveTextStartLine
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * A row inside [WeaveSwipeActions] still provides its text start at rest, so the group's divider aligns with its
 * text. While the row is dragged, staged, springs back or leaves, the divider stays where it rests, and the swipe
 * never measures the group item again.
 */
@RunWith(RobolectricTestRunner::class)
class WeaveSwipeActionsDividerTest {
    @get:Rule val compose = createComposeRule()

    private fun close(a: Color, b: Color): Boolean =
        abs(a.red - b.red) <= 2.5f / 255f && abs(a.green - b.green) <= 2.5f / 255f && abs(a.blue - b.blue) <= 2.5f / 255f

    private fun bounds(tag: String): Rect =
        compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

    private fun titleLeftInRoot(): Float =
        compose.onNodeWithText("Swiped row", useUnmergedTree = true).fetchSemanticsNode().layoutInfo.coordinates.positionInRoot().x

    private fun titleWidth(): Float =
        compose.onNodeWithText("Swiped row", useUnmergedTree = true).fetchSemanticsNode().layoutInfo.coordinates.size.width.toFloat()

    /**
     * The divider pixel at the text-start end between the top row and the swiped row: the left edge in LTR, the
     * right edge in RTL (where it runs towards the left end).
     */
    private fun dividerStart(groupTag: String, aboveTag: String, belowTag: String, divider: Color, rtl: Boolean): Int {
        val image = compose.onNodeWithTag(groupTag).captureToImage().toPixelMap()
        val group = bounds(groupTag)
        val above = bounds(aboveTag)
        val top = (above.bottom - group.top).toInt().coerceIn(0, image.height - 1)
        val y = (top..minOf(top + 3, image.height - 1)).firstOrNull { yy ->
            close(divider, image[image.width / 2, yy])
        } ?: error("no divider below $aboveTag in $groupTag (top=$top image=${image.width}x${image.height})")
        return if (rtl) {
            (image.width - 1 downTo 0).firstOrNull { close(divider, image[it, y]) } ?: error("no RTL divider pixel")
        } else {
            (0 until image.width).firstOrNull { close(divider, image[it, y]) } ?: error("no LTR divider pixel")
        }
    }

    @Test
    fun aRowInsideSwipeActionsLinesTheDividerAboveItUpWithItsText() {
        var divider = Color.Unspecified
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                divider = Weave.colors.divider
                Box(Modifier.fillMaxWidth().testTag("group")) {
                    WeaveGroup(Modifier.fillMaxWidth(), separator = WeaveGroupSeparator.Divider) {
                        item { WeaveListRow("Top row", Modifier.testTag("row-1"), onClick = {}) }
                        item {
                            WeaveSwipeActions(endActions = listOf(WeaveSwipeAction(Weave.icons.delete, "Delete") {})) {
                                WeaveListRow(
                                    "Swiped row",
                                    Modifier.testTag("row-2"),
                                    leading = { WeaveIcon(Weave.icons.bell, null) },
                                    onClick = {},
                                )
                            }
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        val group = bounds("group")
        val expected = titleLeftInRoot() - group.left
        val actual = dividerStart("group", "row-1", "row-2", divider, rtl = false)
        assertEquals("divider starts at the swipe row's text start", expected, actual.toFloat(), 2f)
    }

    @Test
    fun theDividerStaysPutWhileTheRowIsSwipedInLtr() = swipeKeepsDividerConstant(rtl = false)

    @Test
    fun theDividerStaysPutWhileTheRowIsSwipedInRtl() = swipeKeepsDividerConstant(rtl = true)

    private fun swipeKeepsDividerConstant(rtl: Boolean) {
        var divider = Color.Unspecified
        var triggered = 0
        val measures = intArrayOf(0)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                CompositionLocalProvider(LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                    divider = Weave.colors.divider
                    val counter = remember { measures }
                    val counting = remember<(MeasureScope.(Measurable, Constraints) -> MeasureResult)> {
                        { measurable, constraints ->
                            counter[0]++
                            val placeable = measurable.measure(constraints)
                            val line = placeable[WeaveTextStartLine]
                            val lines = if (line != AlignmentLine.Unspecified) mapOf<AlignmentLine, Int>(WeaveTextStartLine to line) else emptyMap()
                            layout(placeable.width, placeable.height, lines) { placeable.place(0, 0) }
                        }
                    }
                    Box(Modifier.fillMaxWidth().background(Weave.colors.background).testTag("group")) {
                        WeaveGroup(Modifier.fillMaxWidth(), separator = WeaveGroupSeparator.Divider) {
                            item { WeaveListRow("Top row", Modifier.testTag("row-1"), onClick = {}) }
                            item {
                                WeaveSwipeActions(
                                    Modifier.testTag("swipe"),
                                    endActions = listOf(
                                        WeaveSwipeAction(Weave.icons.clock, "Schedule", WeaveTone.Warning) { triggered++ },
                                        WeaveSwipeAction(Weave.icons.delete, "Delete") { triggered++ },
                                    ),
                                ) {
                                    WeaveListRow(
                                        "Swiped row",
                                        Modifier.testTag("row-2").layout(counting),
                                        leading = { WeaveIcon(Weave.icons.bell, null) },
                                        onClick = {},
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        repeat(8) { compose.mainClock.advanceTimeByFrame() }

        val restStart = dividerStart("group", "row-1", "row-2", divider, rtl)
        val restTitle = titleLeftInRoot()
        val width = bounds("swipe").width
        val height = bounds("swipe").height
        val density = compose.onNodeWithTag("group").fetchSemanticsNode().layoutInfo.density.density
        val group = bounds("group")
        val expectedStart = (if (rtl) titleLeftInRoot() + titleWidth() - group.left else titleLeftInRoot() - group.left).toInt()
        assertTrue("the resting divider follows the row's leading-inset text: $restStart vs $expectedStart", abs(restStart - expectedStart) <= 2)
        val restMeasures = measures[0]
        assertTrue("the row was measured at rest", restMeasures > 0)

        fun assertFrame(phase: String) {
            val now = dividerStart("group", "row-1", "row-2", divider, rtl)
            assertEquals("$phase: divider moved in ${if (rtl) "RTL" else "LTR"}", restStart.toFloat(), now.toFloat(), 1f)
        }
        fun titleLeft() = titleLeftInRoot()
        fun displacement() = abs(titleLeft() - restTitle)

        val startX = (if (rtl) 0.05f else 0.95f) * width
        val move = if (rtl) 1f else -1f
        fun xAt(fraction: Float) = startX + move * fraction * width
        val node = compose.onNodeWithTag("swipe")
        node.performTouchInput { down(androidx.compose.ui.geometry.Offset(startX, height / 2f)) }

        // Dragging, still below the first stage.
        node.performTouchInput { moveTo(androidx.compose.ui.geometry.Offset(xAt(0.20f), height / 2f), delayMillis = 16) }
        repeat(5) {
            compose.mainClock.advanceTimeByFrame()
            assertFrame("dragging")
        }
        assertTrue("the row followed the first drag: ${displacement()}", displacement() > 2f * density)

        // First stage.
        node.performTouchInput { moveTo(androidx.compose.ui.geometry.Offset(xAt(0.45f), height / 2f), delayMillis = 16) }
        repeat(8) {
            compose.mainClock.advanceTimeByFrame()
            assertFrame("first stage")
        }
        assertTrue("the row followed to the first stage: ${displacement()}", displacement() > 0.25f * width)

        // Past the second stage.
        node.performTouchInput { moveTo(androidx.compose.ui.geometry.Offset(xAt(0.80f), height / 2f), delayMillis = 16) }
        repeat(8) {
            compose.mainClock.advanceTimeByFrame()
            assertFrame("past second stage")
        }
        assertTrue("the row followed past the second stage: ${displacement()}", displacement() > 0.55f * width)
        assertEquals("still dragging, nothing triggered", 0, triggered)

        // Back below the threshold, then let go: it springs back without triggering.
        node.performTouchInput { moveTo(androidx.compose.ui.geometry.Offset(xAt(0.20f), height / 2f), delayMillis = 16) }
        repeat(5) {
            compose.mainClock.advanceTimeByFrame()
            assertFrame("before spring back")
        }
        node.performTouchInput { up() }
        var springFrames = 0
        repeat(90) {
            compose.mainClock.advanceTimeByFrame()
            assertFrame("springing back")
            springFrames++
        }
        assertEquals("springing back settles at rest", restTitle, titleLeft(), 1f)
        assertEquals("an early release triggers nothing", 0, triggered)
        assertEquals("spring back measured the group item again", restMeasures, measures[0])

        // Drag to the first stage and let go: the row leaves towards the edge and triggers its action.
        node.performTouchInput { down(androidx.compose.ui.geometry.Offset(startX, height / 2f)) }
        node.performTouchInput { moveTo(androidx.compose.ui.geometry.Offset(xAt(0.45f), height / 2f), delayMillis = 16) }
        repeat(6) {
            compose.mainClock.advanceTimeByFrame()
            assertFrame("second drag")
        }
        node.performTouchInput { up() }
        var furthest = 0f
        var movedFrames = 0
        repeat(45) {
            compose.mainClock.advanceTimeByFrame()
            assertFrame("leaving")
            val moved = displacement()
            if (moved > 0.5f * width) movedFrames++
            furthest = maxOf(furthest, moved)
        }
        assertEquals("the swipe triggered once", 1, triggered)
        assertTrue("the row left the edge: ${furthest / width}", furthest > 0.75f * width)
        assertTrue("leaving was checked over several frames ($movedFrames)", movedFrames >= 2)
        assertEquals("the swipe never measured the group item again", restMeasures, measures[0])
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }
}
