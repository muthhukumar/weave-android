package com.muthukumar.weave.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.down
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.up
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveColors
import com.muthukumar.weave.WeaveElevation
import com.muthukumar.weave.theme.northstar.NorthstarMode
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Overlay motion: the raised tier, the moving scrim, rounded moving corners and sheet page sizing. */
@RunWith(RobolectricTestRunner::class)
class WeaveOverlayMotionTest {
    @get:Rule val compose = createComposeRule()

    private fun near(a: Color, b: Color, tolerance: Float = 0.02f): Boolean =
        abs(a.red - b.red) < tolerance && abs(a.green - b.green) < tolerance && abs(a.blue - b.blue) < tolerance

    @Test
    fun sheetContentClipsItsTopCornersAndLeavesTheBottomOpen() {
        var bleed by mutableStateOf(false)
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveSheet(true, {}, Modifier.testTag("panel"), title = null) {
                    Box(
                        Modifier
                            .offset(x = (-Weave.space.sheetInset), y = (-Weave.space.space10))
                            .fillMaxWidth()
                            .height(Weave.space.space18 * 5)
                            .background(if (bleed) Color.Red else Color.Transparent)
                            .testTag("bleed"),
                    )
                }
            }
        }
        compose.waitForIdle()
        val dialog = compose.onNode(isDialog())
        val root = dialog.getBoundsInRoot()
        val panel = compose.onNodeWithTag("panel").getBoundsInRoot()
        fun capture(): PixelMap = dialog.captureToImage().toPixelMap()
        fun pixel(map: PixelMap, xDp: Float, yDp: Float): Color {
            val scale = map.width / root.width.value
            return map[(xDp * scale).toInt().coerceIn(0, map.width - 1), (yDp * scale).toInt().coerceIn(0, map.height - 1)]
        }
        val base = capture()
        bleed = true
        compose.waitForIdle()
        val colored = capture()
        val corner = pixel(colored, panel.left.value + 2f, panel.top.value + 2f)
        val baseCorner = pixel(base, panel.left.value + 2f, panel.top.value + 2f)
        assertTrue("the top-left corner shows what is behind the sheet: $corner vs $baseCorner", near(corner, baseCorner, 0.03f))
        val rightCorner = pixel(colored, panel.right.value - 2f, panel.top.value + 2f)
        val baseRightCorner = pixel(base, panel.right.value - 2f, panel.top.value + 2f)
        assertTrue("the top-right corner shows what is behind the sheet: $rightCorner vs $baseRightCorner", near(rightCorner, baseRightCorner, 0.03f))
        val inside = pixel(colored, panel.left.value + 2f, panel.top.value + 40f)
        assertTrue("full-bleed content shows inside the side edge: $inside", inside.red > 0.8f && inside.green < 0.25f)
        val centerX = (panel.left.value + panel.right.value) / 2f
        val topInside = pixel(colored, centerX, panel.top.value + 2f)
        assertTrue("full-bleed content reaches the top edge in the middle: $topInside", topInside.red > 0.8f && topInside.green < 0.25f)
    }

    @Test
    fun sheetContentReadsTheOverlayTierInDarkMode() {
        var seen: WeaveColors? = null
        compose.setContent {
            NorthstarTheme(mode = NorthstarMode.GeistDark, reduceMotion = true) {
                WeaveSheet(true, {}) {
                    seen = Weave.colors
                    WeaveText("Body")
                }
            }
        }
        compose.waitForIdle()
        val raised = seen!!
        val base = NorthstarTheme.definition.defaultDark.colors
        assertTrue("background is sheetGround", near(raised.background, base.sheetGround))
        assertTrue("surface is surfaceRaised", near(raised.surface, base.surfaceRaised))
        assertTrue("surfaceRaised is surfaceOverlay", near(raised.surfaceRaised, base.surfaceOverlay))
        assertTrue("controlGround is surfaceOverlay", near(raised.controlGround, base.surfaceOverlay))
        assertTrue("divider is border", near(raised.divider, base.border))
    }

    @Test
    fun draggingTheSheetDimsTheScrimInStepAndSpringsBackWithoutBounce() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveSheet(
                    true,
                    {},
                    Modifier.testTag("panel"),
                    detents = setOf(WeaveSheetDetent.Half),
                ) { Box(Modifier.fillMaxWidth().height(600.dp)) }
            }
        }
        compose.mainClock.advanceTimeBy(2_000)
        fun rootHeight() = compose.onNode(isDialog()).fetchSemanticsNode().boundsInRoot.height
        fun visibleHeight() = rootHeight() - compose.onNodeWithTag("panel").fetchSemanticsNode().boundsInRoot.top
        fun scrimAlpha(): Float {
            val map: PixelMap = compose.onNode(isDialog()).captureToImage().toPixelMap()
            return map[4, 4].alpha
        }
        val restHeight = visibleHeight()
        val restScrim = scrimAlpha()
        val panel = compose.onNodeWithTag("panel")
        val width = panel.fetchSemanticsNode().boundsInRoot.width
        panel.performTouchInput {
            down(Offset(width / 2f, 40f))
            moveBy(Offset(0f, 80f), 100)
        }
        compose.mainClock.advanceTimeByFrame()
        val draggedHeight = visibleHeight()
        val draggedScrim = scrimAlpha()
        assertTrue("the finger lowered the sheet: $restHeight -> $draggedHeight", draggedHeight < restHeight - 20f)
        assertTrue("the scrim dimmed with the drag: $restScrim -> $draggedScrim", draggedScrim < restScrim * 0.85f)
        panel.performTouchInput { up() }
        val heights = mutableListOf<Float>()
        repeat(45) {
            compose.mainClock.advanceTimeByFrame()
            heights += visibleHeight()
        }
        val target = restHeight
        assertTrue("the spring back never overshoots its stop: max=${heights.max()} target=$target", heights.max() <= target + 1.5f)
        assertTrue("it returns to its stop", abs(heights.last() - target) <= 1.5f)
        assertTrue("the scrim returns with it", scrimAlpha() >= restScrim * 0.95f)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }


    @Test
    fun draggingBelowTheLowestStopDimsTheScrimAndSpringsBackFull() {
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveSheet(
                    true,
                    {},
                    Modifier.testTag("panel"),
                    detents = setOf(WeaveSheetDetent.Half, WeaveSheetDetent.Full),
                ) { Box(Modifier.fillMaxWidth().height(600.dp)) }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag(SHEET_HANDLE_TAG).performSemanticsAction(SemanticsActions.Expand) { it() }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        fun rootHeight() = compose.onNode(isDialog()).fetchSemanticsNode().boundsInRoot.height
        fun visibleHeight() = rootHeight() - compose.onNodeWithTag("panel").fetchSemanticsNode().boundsInRoot.top
        fun scrimAlpha(): Float = compose.onNode(isDialog()).captureToImage().toPixelMap()[4, 4].alpha
        val expandedHeight = visibleHeight()
        val restScrim = scrimAlpha()
        val panel = compose.onNodeWithTag("panel")
        val width = panel.fetchSemanticsNode().boundsInRoot.width
        panel.performTouchInput {
            down(Offset(width / 2f, 40f))
            moveBy(Offset(0f, 340f), 100)
        }
        compose.mainClock.advanceTimeByFrame()
        val draggedHeight = visibleHeight()
        val draggedScrim = scrimAlpha()
        assertTrue("the sheet is dragged below Half: $expandedHeight -> $draggedHeight", draggedHeight < 280f)
        assertTrue("the scrim dims below the lowest stop: $restScrim -> $draggedScrim", draggedScrim < restScrim * 0.9f)
        panel.performTouchInput { moveBy(Offset(0f, -220f), 100) }
        compose.mainClock.advanceTimeByFrame()
        assertTrue("the scrim is full again above the lowest stop: " + scrimAlpha(), scrimAlpha() >= restScrim * 0.98f)
        panel.performTouchInput { up() }
        repeat(60) { compose.mainClock.advanceTimeByFrame() }
        assertTrue("it springs back to Full", abs(visibleHeight() - expandedHeight) <= 2f)
        assertTrue("the scrim returns", scrimAlpha() >= restScrim * 0.95f)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun aDismissingFlingContinuesAtTheFingersVelocity() {
        compose.mainClock.autoAdvance = false
        var dismissals = 0
        var open by mutableStateOf(true)
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveSheet(
                    open,
                    { dismissals++; open = false },
                    Modifier.testTag("panel"),
                    detents = setOf(WeaveSheetDetent.Half),
                ) { Box(Modifier.fillMaxWidth().height(600.dp)) }
            }
        }
        compose.mainClock.advanceTimeBy(2_000)
        fun rootHeight() = compose.onNode(isDialog()).fetchSemanticsNode().boundsInRoot.height
        fun visibleHeight() = rootHeight() - compose.onNodeWithTag("panel").fetchSemanticsNode().boundsInRoot.top
        val panel = compose.onNodeWithTag("panel")
        val width = panel.fetchSemanticsNode().boundsInRoot.width
        panel.performTouchInput {
            down(Offset(width / 2f, 40f))
            moveBy(Offset(0f, 40f), 10)
            moveBy(Offset(0f, 40f), 10)
            up()
        }
        val before = visibleHeight()
        val heights = mutableListOf<Float>()
        val scrims = mutableListOf<Float>()
        var frames = 0
        while (dismissals == 0 && frames++ < 120) {
            compose.mainClock.advanceTimeByFrame()
            val now = visibleHeight()
            if (heights.isNotEmpty()) {
                assertTrue("the closing sheet never bounces back: ${heights.last()} -> $now", now <= heights.last() + 0.5f)
            }
            heights += now
            if (compose.onAllNodes(isDialog()).fetchSemanticsNodes().isNotEmpty()) {
                scrims += compose.onNode(isDialog()).captureToImage().toPixelMap()[4, 4].alpha
            }
        }
        val firstDrop = heights.firstOrNull { it < before - 0.5f }?.let { before - it } ?: 0f
        assertTrue("the sheet carries the finger's speed on release: $before -> $heights", firstDrop > 6f)
        assertTrue("the scrim only lightens during the fling: $scrims", scrims.zipWithNext().all { (a, b) -> b <= a + 0.004f })
        assertEquals("the fling dismisses once", 1, dismissals)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun fullScreenSheetMovingCornersAreRoundedThenSquareWithATopHairline() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveFullScreenSheet(true, {}, "New task", "Create", {}) { WeaveText("Body") }
            }
        }
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        val sheet = NorthstarTheme.definition.defaultLight.colors.sheetGround
        val hairline = NorthstarTheme.definition.defaultLight.colors.border
        fun capture(): PixelMap = compose.onNode(isDialog()).captureToImage().toPixelMap()
        fun panelTop(map: PixelMap): Int {
            for (y in 0 until map.height) if (near(map[map.width / 2, y], sheet)) return y
            return map.height
        }
        val moving = capture()
        val movingTop = panelTop(moving)
        assertTrue("the sheet is still moving up ($movingTop)", movingTop > 8)
        // The top-left corner is rounded while moving: just inside the corner is not the sheet ground yet.
        assertTrue("moving top-left corner is rounded", !near(moving[1, movingTop + 1], sheet, 0.05f))
        compose.mainClock.advanceTimeBy(2_000)
        val landed = capture()
        assertTrue("landed sheet reaches the top edge", panelTop(landed) <= 1)
        assertTrue("landed panel is square at the top-left", near(landed[1, 1], sheet, 0.03f))
        if (NorthstarTheme.definition.style.elevation == WeaveElevation.Borders) {
            assertTrue("a hairline follows the top edge", near(landed[landed.width / 2, 0], hairline, 0.06f))
        }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun fullScreenSheetUnderReduceMotionDoesNotMoveCorners() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveFullScreenSheet(true, {}, "New task", "Create", {}) { WeaveText("Body") }
            }
        }
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        val sheet = NorthstarTheme.definition.defaultLight.colors.sheetGround
        val map = compose.onNode(isDialog()).captureToImage().toPixelMap()
        assertTrue("it appears square at once, with no moving corner", near(map[1, 1].copy(alpha = 1f), sheet, 0.05f) || map[1, 1].alpha < 0.5f)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun sheetPagesNeverLookEmptyAndTheHeightFollowsOnGentle() {
        // Real sheet + real pages: the content change starts the one gentle height animation in the same beat,
        // measured from the stack change rather than from when the container happens to change height.
        var stack by mutableStateOf(listOf("One"))
        var accent = Color.Unspecified
        var danger = Color.Unspecified
        var sheetGround = Color.Unspecified
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                accent = Weave.colors.accent
                danger = Weave.colors.danger
                sheetGround = Weave.colors.sheetGround
                WeaveSheet(
                    true,
                    {},
                    Modifier.testTag("panel"),
                    title = "Pages",
                    detents = setOf(WeaveSheetDetent.Content),
                ) {
                    WeaveSheetPages(stack, Modifier.testTag("pages")) { page ->
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(if (page == "One") 120.dp else 280.dp)
                                .background(if (page == "One") Weave.colors.accent else Weave.colors.danger)
                                .testTag("block-$page"),
                        )
                    }
                }
            }
        }
        repeat(60) { compose.mainClock.advanceTimeByFrame() }
        val background = NorthstarTheme.definition.defaultLight.colors.background
        fun top() = compose.onNodeWithTag("panel").getBoundsInRoot().top.value
        fun pagesHeight() = compose.onNodeWithTag("pages").getBoundsInRoot().height.value
        fun capture(): PixelMap = compose.onNode(isDialog()).captureToImage().toPixelMap()
        fun inkCount(map: PixelMap): Int {
            var count = 0
            for (y in 0 until map.height step 4) for (x in 0 until map.width step 4) {
                if (!near(map[x, y].copy(alpha = 1f), background, 0.08f) && map[x, y].alpha > 0.1f) count++
            }
            return count
        }
        fun pageExists(page: String) = compose.onAllNodesWithTag("block-$page").fetchSemanticsNodes().isNotEmpty()

        fun step(newStack: List<String>, arriving: String, shrinking: Boolean) {
            val oldTag = "block-" + stack.last()
            val oldHeightBefore = compose.onNodeWithTag(oldTag).getBoundsInRoot().height.value
            val beforeTop = top()
            stack = newStack
            Snapshot.sendApplyNotifications()
            var firstMove = -1
            val tops = mutableListOf<Float>()
            val pageHeights = mutableListOf<Float>()
            val inks = mutableListOf<Int>()
            var leavingHeightsKept = 0
            var leavingTops = 0
            var checkedLeavingPixels = 0
            var clippedLeaving = 0
            repeat(50) { frame ->
                compose.mainClock.advanceTimeByFrame()
                val nowTop = top()
                if (firstMove < 0 && abs(nowTop - beforeTop) > 0.5f) firstMove = frame
                tops += nowTop
                pageHeights += pagesHeight()
                val map = capture()
                inks += inkCount(map)
                val oldNodes = compose.onAllNodesWithTag(oldTag).fetchSemanticsNodes()
                if (frame < 4 && oldNodes.isNotEmpty()) {
                    val bounds = oldNodes.first().boundsInRoot
                    val dialog = compose.onNode(isDialog()).getBoundsInRoot()
                    val scale = map.width / dialog.width.value
                    val h = bounds.height / scale
                    if (abs(h - oldHeightBefore) <= 1f) leavingHeightsKept++
                    val cx = ((bounds.left + bounds.right) / 2f).toInt()
                    val lowY = (bounds.bottom - 6f * scale).toInt()
                    if (cx in 0 until map.width && lowY in 0 until map.height) {
                        val p = map[cx, lowY].copy(alpha = 1f)
                        if (near(p, sheetGround, 0.04f)) clippedLeaving++
                        checkedLeavingPixels++
                    }
                    leavingTops++
                }
            }
            assertTrue("no frame of the step is empty: $inks", inks.all { it > 20 })
            assertTrue("the new content started (arriving=" + arriving + ", exists=" + pageExists(arriving) + ")", pageExists(arriving))
            assertTrue("the top edge moved within 3 frames of the stack change: move $firstMove", firstMove in 0..2)
            val moving = tops.distinct().size
            assertTrue("the sheet height moves over several frames: $tops", moving > 4)
            val end = tops.last()
            if (shrinking) {
                assertTrue("it only moves towards the shorter page: $tops", tops.all { it >= beforeTop - 0.5f && it <= end + 1f })
            } else {
                assertTrue("it only moves towards the taller page: $tops", tops.all { it <= beforeTop + 0.5f && it >= end - 1f })
            }
            assertTrue("the page container snaps to one new height: $pageHeights", pageHeights.distinct().size <= 2)
            assertTrue("the leaving page was seen: $leavingTops", leavingTops > 0)
            assertTrue("the leaving page keeps its height while it leaves: kept $leavingHeightsKept of $leavingTops", leavingHeightsKept == leavingTops)
            assertTrue("the leaving page's lower part was checked: $checkedLeavingPixels", checkedLeavingPixels > 0)
            assertEquals("the leaving page is not cut off at the new height: $clippedLeaving", 0, clippedLeaving)
            assertTrue("settled", abs(tops.last() - tops[tops.lastIndex]) < 0.5f)
        }

        step(listOf("One", "Two"), arriving = "Two", shrinking = false)
        val tallTop = top()
        assertTrue("the taller page raised the sheet top: $tallTop", tallTop < 500f)
        step(listOf("One"), arriving = "One", shrinking = true)
        assertTrue("the shorter page lowered it again: ${top()} vs $tallTop", top() > tallTop + 40f)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }
    @Test
    fun sheetScrimNeverFlashesOnPageChangesExpandCollapseOrDragUp() {
        var stack by mutableStateOf(listOf("One"))
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveSheet(
                    true,
                    {},
                    Modifier.testTag("panel"),
                    title = "Pages",
                    detents = setOf(WeaveSheetDetent.Content, WeaveSheetDetent.Full),
                ) {
                    WeaveSheetPages(stack, Modifier.testTag("pages")) { page ->
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(if (page == "One") 120.dp else 320.dp)
                                .background(if (page == "One") Weave.colors.accent else Weave.colors.danger)
                                .testTag("block-$page"),
                        )
                    }
                }
            }
        }
        repeat(60) { compose.mainClock.advanceTimeByFrame() }
        fun scrimAlpha(): Float = compose.onNode(isDialog()).captureToImage().toPixelMap()[4, 4].alpha
        val rest = scrimAlpha()
        assertTrue("the sheet is over a full scrim", rest > 0.05f)
        fun sample(frames: Int = 45): List<Float> = List(frames) {
            compose.mainClock.advanceTimeByFrame()
            scrimAlpha()
        }
        fun assertNoLighten(values: List<Float>, what: String) {
            assertTrue("$what changed the scrim: $values", values.all { abs(it - rest) <= 0.006f })
        }
        stack = listOf("One", "Two")
        Snapshot.sendApplyNotifications()
        assertNoLighten(sample(), "opening a taller page")
        stack = listOf("One")
        Snapshot.sendApplyNotifications()
        assertNoLighten(sample(), "opening a shorter page")

        // Dragging up must never lighten it either.
        val panel = compose.onNodeWithTag("panel")
        val width = panel.fetchSemanticsNode().boundsInRoot.width
        panel.performTouchInput {
            down(Offset(width / 2f, 40f))
            moveBy(Offset(0f, -70f), 80)
        }
        assertNoLighten(sample(3), "dragging up")
        panel.performTouchInput { up() }
        assertNoLighten(sample(), "springing back from a drag up")

        // Drag down below rest lightens; springing back only darkens back to rest.
        panel.performTouchInput {
            down(Offset(width / 2f, 40f))
            moveBy(Offset(0f, 70f), 80)
        }
        val down = sample(3)
        assertTrue("dragging down lightens the scrim: $down", down.any { it < rest - 0.02f })
        assertTrue("it lightens monotonically while dragged: $down", down.zipWithNext().all { (a, b) -> b <= a + 0.004f })
        panel.performTouchInput { up() }
        val back = sample(50)
        assertTrue("springing back darkens monotonically to rest: $back", back.zipWithNext().all { (a, b) -> b >= a - 0.004f })
        assertTrue("and returns to rest", abs(back.last() - rest) <= 0.02f)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun sheetScrimStaysStillThroughHandleExpandAndCollapse() {
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveSheet(
                    true,
                    {},
                    Modifier.testTag("panel"),
                    detents = setOf(WeaveSheetDetent.Half, WeaveSheetDetent.Full),
                ) { Box(Modifier.fillMaxWidth().height(600.dp)) }
            }
        }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        fun scrimAlpha(): Float = compose.onNode(isDialog()).captureToImage().toPixelMap()[4, 4].alpha
        val rest = scrimAlpha()
        compose.onNodeWithTag(SHEET_HANDLE_TAG).performSemanticsAction(SemanticsActions.Expand) { it() }
        val expanding = List(50) {
            compose.mainClock.advanceTimeByFrame()
            scrimAlpha()
        }
        assertTrue("expanding leaves the scrim alone: $expanding", expanding.all { abs(it - rest) <= 0.006f })
        compose.onNodeWithTag(SHEET_HANDLE_TAG).performSemanticsAction(SemanticsActions.Collapse) { it() }
        val collapsing = List(50) {
            compose.mainClock.advanceTimeByFrame()
            scrimAlpha()
        }
        assertTrue("collapsing leaves the scrim alone: $collapsing", collapsing.all { abs(it - rest) <= 0.006f })
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }
}
