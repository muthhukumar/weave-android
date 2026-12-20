package com.muthukumar.weave.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.height
import kotlin.math.abs
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveGroupSeparator
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** A group's rows grow in and out with motion, and one, two or three rows round the right corners. */
@RunWith(RobolectricTestRunner::class)
class WeaveGroupTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun animatedItemExpandsInAndCollapsesOut() {
        var on by mutableStateOf(false)
        compose.setContent {
            NorthstarTheme {
                WeaveGroup(Modifier.testTag("group")) {
                    item { WeaveListRow("Reminders") }
                    animatedItem(on, "quiet") { WeaveListRow("Quiet hours") }
                }
            }
        }
        compose.onNodeWithText("Quiet hours").assertDoesNotExist()
        val closed = compose.onNodeWithTag("group").getBoundsInRoot().height
        compose.mainClock.autoAdvance = false
        on = true
        Snapshot.sendApplyNotifications()
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        // Mid-expand the group is between its closed and open heights: the row grows in, it does not pop.
        val mid = compose.onNodeWithTag("group").getBoundsInRoot().height
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        val open = compose.onNodeWithTag("group").getBoundsInRoot().height
        assertTrue("closed $closed, mid $mid, open $open", mid > closed && mid < open)
        on = false
        compose.waitForIdle()
        compose.onNodeWithText("Quiet hours").assertDoesNotExist()
        assertEquals(closed, compose.onNodeWithTag("group").getBoundsInRoot().height)
    }

    @Test
    fun cornersOfOneTwoAndThreeRows() = compose.weaveSnapshot("WeaveGroup", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space4)) {
            WeaveGroup {
                item { WeaveListRow("One row", value = "1", onClick = {}) }
            }
            WeaveGroup {
                item { WeaveListRow("First of two", value = "2", onClick = {}) }
                item { WeaveListRow("Last of two", value = "2", onClick = {}) }
            }
            WeaveGroup {
                item { WeaveListRow("First of three", value = "3", onClick = {}) }
                item { WeaveListRow("Middle of three", value = "3", onClick = {}) }
                item { WeaveListRow("Last of three", value = "3", onClick = {}) }
            }
            WeaveGroup(separator = WeaveGroupSeparator.Gap) {
                item { WeaveListRow("First, separate", value = "3", onClick = {}) }
                item { WeaveListRow("Middle, separate", value = "3", onClick = {}) }
                item { WeaveListRow("Last, separate", value = "3", onClick = {}) }
            }
        }
    }

    @Test
    fun aDefaultGroupUnderBordersDrawsOneOutlineAndInsetDividers() {
        var bg = Color.Unspecified
        var surface = Color.Unspecified
        var border = Color.Unspecified
        var divider = Color.Unspecified
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                bg = Weave.colors.background
                surface = Weave.colors.surface
                border = Weave.colors.border
                divider = Weave.colors.divider
                Box(Modifier.fillMaxWidth().background(bg)) {
                    WeaveGroup(Modifier.fillMaxWidth().testTag("group")) {
                        item { WeaveListRow("First", Modifier.testTag("r1"), value = "1", onClick = {}) }
                        item { WeaveListRow("Second", Modifier.testTag("r2"), value = "2", onClick = {}) }
                        item { WeaveListRow("Third", Modifier.testTag("r3"), value = "3", onClick = {}) }
                    }
                }
            }
        }
        compose.waitForIdle()
        val image = compose.onNodeWithTag("group").captureToImage().toPixelMap()
        val group = bounds("group")
        val r1 = localBounds("r1", group)
        val r2 = localBounds("r2", group)
        val r3 = localBounds("r3", group)
        fun px(x: Int, y: Int): Color = image[x.coerceIn(0, image.width - 1), y.coerceIn(0, image.height - 1)]

        // One outline around the whole group, not one per row.
        val density = compose.onNodeWithTag("group").fetchSemanticsNode().layoutInfo.density.density
        val midRow = (r1.top + 20f * density).toInt()
        assertClose("left outline", border, px(0, midRow))
        assertClose("right outline", border, px(image.width - 1, midRow))
        assertClose("top outline", border, px(image.width / 2, 0))
        assertClose("bottom outline", border, px(image.width / 2, image.height - 1))
        for (x in 1 until (16f * density).toInt()) assertTrue("a second line inside the left outline at $x: " + px(x, midRow), !close(border, px(x, midRow)))

        // One inset divider between each pair of rows, starting space4 in.
        val inset = 16f * density
        for ((top, bottom) in listOf(r1.bottom to r2.top, r2.bottom to r3.top)) {
            var lineY = -1
            for (y in top.toInt() until bottom.toInt()) if (close(divider, px(image.width / 2, y))) lineY = y
            assertTrue("no divider between rows", lineY >= 0)
            assertTrue("divider starts inset", !close(divider, px((inset / 2f).toInt(), lineY)))
            assertClose("divider under the text", divider, px((inset + 8f).toInt(), lineY))
            assertClose("divider stretches to the end", divider, px(image.width - 8, lineY))
        }
    }

    @Test
    fun dividersFollowTheTextStartOfTheRowBelowInPlainLeadingAndMixedGroups() {
        var divider = Color.Unspecified
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                divider = Weave.colors.divider
                Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space4)) {
                    Box(Modifier.fillMaxWidth().testTag("plain")) {
                        WeaveGroup(Modifier.fillMaxWidth()) {
                            item { WeaveListRow("Plain one", Modifier.testTag("plain-1"), onClick = {}) }
                            item { WeaveListRow("Plain two", Modifier.testTag("plain-2"), onClick = {}) }
                        }
                    }
                    Box(Modifier.fillMaxWidth().testTag("leading")) {
                        WeaveGroup(Modifier.fillMaxWidth()) {
                            item {
                                WeaveListRow("Icon one", Modifier.testTag("leading-1"), leading = { WeaveIcon(Weave.icons.bell, null) }, onClick = {})
                            }
                            item {
                                WeaveListRow("Icon two", Modifier.testTag("leading-2"), leading = { WeaveIcon(Weave.icons.bell, null) }, onClick = {})
                            }
                        }
                    }
                    Box(Modifier.fillMaxWidth().testTag("mixed")) {
                        WeaveGroup(Modifier.fillMaxWidth()) {
                            item { WeaveListRow("Mix one", Modifier.testTag("mixed-1"), onClick = {}) }
                            item {
                                WeaveListRow("Mix two", Modifier.testTag("mixed-2"), leading = { WeaveIcon(Weave.icons.bell, null) }, onClick = {})
                            }
                            item { WeaveListRow("Mix three", Modifier.testTag("mixed-3"), onClick = {}) }
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        val density = compose.onNodeWithTag("plain").fetchSemanticsNode().layoutInfo.density.density
        val plain = dividerStart("plain", "Plain one", "plain-1", "plain-2", divider, density)
        val leading = dividerStart("leading", "Icon one", "leading-1", "leading-2", divider, density)
        val mixed1 = dividerStart("mixed", "Mix two", "mixed-1", "mixed-2", divider, density)
        val mixed2 = dividerStart("mixed", "Mix three", "mixed-2", "mixed-3", divider, density)
        assertEquals("plain rows keep the space4 start", 16f * density, plain, 1.5f)
        val leadingTitle = titleStart("leading", "Icon two", density)
        assertTrue("a leading slot moves text past space4", leadingTitle > 20f)
        assertEquals("a leading icon moves the divider under the row below's text", leadingTitle * density, leading, 1.5f)
        assertEquals("the mixed group's divider follows the leading row below it", leading, mixed1, 1.5f)
        assertEquals("the mixed group's next divider follows the plain row below it", plain, mixed2, 1.5f)
    }

    /** Where the divider above the second row starts inside [tag]'s picture, in pixels. */
    private fun dividerStart(
        tag: String,
        firstTitle: String,
        firstRow: String,
        secondRow: String,
        divider: Color,
        density: Float,
    ): Float {
        val image = compose.onNodeWithTag(tag).captureToImage().toPixelMap()
        val group = bounds(tag)
        val top = localBounds(firstRow, group).bottom.toInt()
        val bottom = localBounds(secondRow, group).top.toInt() + 1
        val y = (top until bottom).firstOrNull { yy ->
            close(divider, image[image.width / 2, yy.coerceIn(0, image.height - 1)])
        } ?: error("no divider between " + firstRow + " and " + secondRow)
        val title = compose.onNodeWithText(firstTitle, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val expected = (title.left - group.left).toInt()
        // The anti-aliased edge may start a pixel early; everything before the expected text start must be clear.
        for (x in 2 until expected - 2) {
            assertTrue("divider starts before the text at $x (expected $expected)", !close(divider, image[x, y]))
        }
        var actual = -1
        for (x in 0 until image.width) {
            if (close(divider, image[x, y])) { actual = x; break }
        }
        assertTrue("a divider pixel exists near the text start $expected, got $actual", actual in (expected - 2)..(expected + 2))
        return actual.toFloat()
    }

    /** Where [title]'s left edge sits inside [tag], in dp. */
    private fun titleStart(tag: String, title: String, density: Float): Float {
        val group = bounds(tag)
        val node = compose.onNodeWithText(title, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        return (node.left - group.left) / density
    }

    @Test
    fun anExplicitGapGroupDrawsSeparateCardsWithFullCornersAndOneOutlineEach() {
        var bg = Color.Unspecified
        var border = Color.Unspecified
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                bg = Weave.colors.background
                border = Weave.colors.border
                Box(Modifier.fillMaxWidth().background(bg)) {
                    WeaveGroup(Modifier.fillMaxWidth().testTag("group"), separator = WeaveGroupSeparator.Gap) {
                        item { WeaveListRow("First", Modifier.testTag("r1"), value = "1", onClick = {}) }
                        item { WeaveListRow("Second", Modifier.testTag("r2"), value = "2", onClick = {}) }
                        item { WeaveListRow("Third", Modifier.testTag("r3"), value = "3", onClick = {}) }
                    }
                }
            }
        }
        compose.waitForIdle()
        val image = compose.onNodeWithTag("group").captureToImage().toPixelMap()
        val group = bounds("group")
        val density = compose.onNodeWithTag("group").fetchSemanticsNode().layoutInfo.density.density
        val rows = listOf("r1", "r2", "r3").map { localBounds(it, group) }
        fun px(x: Int, y: Int): Color = image[x.coerceIn(0, image.width - 1), y.coerceIn(0, image.height - 1)]

        // space2 between separate cards; the page shows through the gap.
        for (i in 0 until rows.lastIndex) {
            val gap = rows[i + 1].top - rows[i].bottom
            assertEquals("gap after row $i", 8f * density, gap, 0.5f)
        }
        for ((top, bottom) in rows.zipWithNext().map { it.first.bottom to it.second.top }) {
            val y = ((top + bottom) / 2f).toInt()
            for (x in 0 until image.width) assertClose("page through the gap", bg, px(x, y))
        }
        // Every card, including a middle one, is round on all four corners and outlined once on all four sides.
        for (r in rows) {
            val left = r.left.toInt()
            val right = r.right.toInt() - 1
            val top = r.top.toInt()
            val bottom = r.bottom.toInt() - 1
            assertClose("top-left corner", bg, px(left, top))
            assertClose("top-right corner", bg, px(right, top))
            assertClose("bottom-left corner", bg, px(left, bottom))
            assertClose("bottom-right corner", bg, px(right, bottom))
            val cy = ((top + bottom) / 2f).toInt()
            val cx = ((left + right) / 2f).toInt()
            assertClose("left outline", border, px(left, cy))
            assertClose("right outline", border, px(right, cy))
            assertClose("top outline", border, px(cx, top))
            assertClose("bottom outline", border, px(cx, bottom))
        }
    }

    private fun bounds(tag: String): Rect = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    private fun localBounds(tag: String, group: Rect): Rect {
        val b = bounds(tag)
        return Rect(b.left - group.left, b.top - group.top, b.right - group.left, b.bottom - group.top)
    }

    private fun close(a: Color, b: Color): Boolean =
        abs(a.red - b.red) <= 2.5f / 255f && abs(a.green - b.green) <= 2.5f / 255f && abs(a.blue - b.blue) <= 2.5f / 255f

    private fun assertClose(what: String, expected: Color, actual: Color) =
        assertTrue(what + ": " + actual + ", expected " + expected, close(expected, actual))
}
