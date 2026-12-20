package com.muthukumar.weave.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.testing.WeaveRoborazziOptions
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarMode
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import kotlin.math.abs
import kotlin.math.roundToInt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Reordering a lazy list: lift, glide, exact settle and screen-reader move actions. */
@RunWith(RobolectricTestRunner::class)
class WeaveReorderableListTest {
    @get:Rule val compose = createComposeRule()

    private val haptics = RecordingHaptics()

    @Test
    fun reorderableListRealState() = compose.weaveSnapshot("WeaveReorderableList", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Column {
            WeaveReorderableList(
                items = listOf("Plan the launch", "Review the budget", "Call the printer", "Ship the invites"),
                key = { it },
                onMove = { _, _ -> },
                modifier = Modifier.fillMaxWidth().height(280.dp),
            ) { item, _ -> WeaveListRow(item) }
        }
    }

    @Test
    fun reorderableListLiftedRealState() {
        val modes = TestThemes.default.modes
        var mode by mutableStateOf(modes.first())
        var generation by mutableIntStateOf(0)
        var items by mutableStateOf(listOf("Plan the launch", "Review the budget", "Call the printer", "Ship the invites"))
        compose.mainClock.autoAdvance = false
        compose.setContent {
            WeaveTheme(TestThemes.default, mode = mode, reduceMotion = false) {
                key(generation) {
                    Box(Modifier.fillMaxSize().background(Weave.colors.background).testTag("screen")) {
                        Box(Modifier.padding(Weave.space.space4)) {
                            WeaveReorderableList(
                                items = items,
                                key = { it },
                                onMove = { from, to ->
                                    items = items.toMutableList().also { it.add(to, it.removeAt(from)) }
                                },
                                modifier = Modifier.fillMaxWidth().height(320.dp).testTag("list"),
                            ) { item, _ -> WeaveListRow(item, Modifier.testTag("row-" + item)) }
                        }
                    }
                }
            }
        }
        for (m in modes) {
            mode = m
            items = listOf("Plan the launch", "Review the budget", "Call the printer", "Ship the invites")
            generation++
            Snapshot.sendApplyNotifications()
            compose.mainClock.advanceTimeBy(300)
            repeat(5) { compose.mainClock.advanceTimeByFrame() }
            val list = compose.onNodeWithTag("list").fetchSemanticsNode().boundsInRoot
            val first = compose.onNodeWithTag("row-Plan the launch", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            val second = compose.onNodeWithTag("row-Review the budget", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            val rowHeight = second.height
            val x = (list.left + list.right) / 2f - list.left
            val y = (first.top + first.bottom) / 2f - list.top
            compose.onNodeWithTag("list").performTouchInput { down(Offset(x, y)) }
            compose.mainClock.advanceTimeBy(650)
            compose.mainClock.advanceTimeByFrame()
            compose.onNodeWithTag("list").performTouchInput {
                moveTo(Offset(x, y + rowHeight * 1.25f), delayMillis = 16)
            }
            repeat(12) { compose.mainClock.advanceTimeByFrame() }
            compose.onNodeWithTag("screen").captureRoboImage(
                "src/test/snapshots/WeaveReorderableList_lifted/northstar_" + m.key + "_font1.0.png",
                WeaveRoborazziOptions,
            )
            compose.onNodeWithTag("list").performTouchInput { up() }
            repeat(90) { compose.mainClock.advanceTimeByFrame() }
        }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun longPressLiftsAndDraggingReordersThenTheSettleGlidesWithoutAJump() {
        var items by mutableStateOf(listOf("Alpha", "Beta", "Gamma", "Delta"))
        var draggedItem: String? = null
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CompositionLocalProvider(LocalHapticFeedback provides haptics) {
                com.muthukumar.weave.theme.northstar.NorthstarTheme(reduceMotion = false) {
                    Box(Modifier.fillMaxSize()) {
                        WeaveReorderableList(
                            items = items,
                            key = { it },
                            onMove = { from, to ->
                                items = items.toMutableList().also { it.add(to, it.removeAt(from)) }
                            },
                            modifier = Modifier.fillMaxWidth().height(320.dp).testTag("list"),
                        ) { item, dragging ->
                            if (dragging) draggedItem = item else if (draggedItem == item) draggedItem = null
                            WeaveListRow(item, Modifier.testTag("row-" + item))
                        }
                    }
                }
            }
        }
        repeat(20) { compose.mainClock.advanceTimeByFrame() }
        fun rowBounds(name: String) = compose.onNodeWithTag("row-" + name, useUnmergedTree = true).getBoundsInRoot()
        val list = compose.onNodeWithTag("list").getBoundsInRoot()
        val alpha = rowBounds("Alpha")
        val beta = rowBounds("Beta")
        val rowHeight = beta.top.value - alpha.top.value
        val midX = (list.left.value + list.right.value) / 2f
        val alphaY = (alpha.top.value + alpha.bottom.value) / 2f

        // Hold still for the long press.
        compose.onNodeWithTag("list").performTouchInput { down(Offset(midX, alphaY)) }
        compose.mainClock.advanceTimeBy(650)
        compose.mainClock.advanceTimeByFrame()
        assertEquals("Alpha is lifted", "Alpha", draggedItem)
        assertEquals("the long press haptic played once", listOf(HapticFeedbackType.LongPress), haptics.played.toList())

        // Drag down by one row: Alpha passes Beta.
        compose.onNodeWithTag("list").performTouchInput { moveTo(Offset(midX, alphaY + rowHeight), delayMillis = 8) }
        repeat(4) { compose.mainClock.advanceTimeByFrame() }
        assertEquals(listOf("Beta", "Alpha", "Gamma", "Delta"), items)
        assertTrue("a tick plays as the row passes another", haptics.played.contains(HapticFeedbackType.SegmentTick))

        // Drag a little further, then release: the residual offset must glide home, not jump.
        compose.onNodeWithTag("list").performTouchInput { moveTo(Offset(midX, alphaY + rowHeight + 16f * 0.7f), delayMillis = 8) }
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        val beforeRelease = rowBounds("Alpha").top.value
        compose.onNodeWithTag("list").performTouchInput { up() }
        val path = mutableListOf<Float>()
        repeat(90) {
            compose.mainClock.advanceTimeByFrame()
            val top = rowBounds("Alpha").top.value
            path += top
        }
        val settled = path.last()
        val slot = rowBounds("Beta") // Alpha is index 1 now; row-Beta is index 0
        assertTrue("the first settle frame does not jump: " + beforeRelease + " -> " + path.first(), kotlin.math.abs(path.first() - beforeRelease) < rowHeight * 0.5f)
        assertTrue("the settle travels over more than two frames: " + path.take(12), path.take(10).distinct().size >= 3)
        assertEquals("Alpha settles exactly on its slot and is no longer lifted", list.top.value + rowHeight, settled, 1.5f)
        assertEquals("lift ends", null, draggedItem)
        assertEquals("the drag end haptic plays", HapticFeedbackType.GestureEnd, haptics.played.last())
        assertTrue(slot.right > slot.left)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        compose.assertWeaveA11y()
    }

    @Test
    fun scaleGroundAndKeySettleTogetherFrameByFrame() {
        var items by mutableStateOf(listOf("Alpha", "Beta", "Gamma", "Delta"))
        var draggedItem: String? = null
        var accent = Color.Unspecified
        var background = Color.Unspecified
        var surfaceOverlay = Color.Unspecified
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CompositionLocalProvider(LocalHapticFeedback provides haptics) {
                com.muthukumar.weave.theme.northstar.NorthstarTheme(reduceMotion = false) {
                    accent = Weave.colors.accent
                    background = Weave.colors.background
                    surfaceOverlay = Weave.colors.surfaceOverlay
                    Box(Modifier.fillMaxSize().background(background)) {
                        WeaveReorderableList(
                            items = items,
                            key = { it },
                            onMove = { from, to ->
                                items = items.toMutableList().also { it.add(to, it.removeAt(from)) }
                            },
                            modifier = Modifier.fillMaxWidth().height(320.dp).testTag("list"),
                        ) { item, dragging ->
                            if (dragging) draggedItem = item else if (draggedItem == item) draggedItem = null
                            Box(Modifier.testTag("row-" + item).fillMaxWidth().height(64.dp), contentAlignment = Alignment.Center) {
                                Box(Modifier.padding(horizontal = 8.dp).fillMaxWidth().height(8.dp).background(accent))
                            }
                        }
                    }
                }
            }
        }
        repeat(20) { compose.mainClock.advanceTimeByFrame() }
        val listBounds = compose.onNodeWithTag("list").fetchSemanticsNode().boundsInRoot
        fun capture(): PixelMap = compose.onNodeWithTag("list").captureToImage().toPixelMap()
        fun drawnWidth(map: PixelMap, rowCentreY: Float): Int {
            val y = rowCentreY.roundToInt().coerceIn(0, map.height - 1)
            var first = -1
            var last = -1
            for (x in 0 until map.width) {
                val p = map[x, y]
                if (kotlin.math.abs(p.red - accent.red) + kotlin.math.abs(p.green - accent.green) + kotlin.math.abs(p.blue - accent.blue) < 0.12f) {
                    if (first < 0) first = x
                    last = x
                }
            }
            return if (first >= 0) last - first + 1 else 0
        }
        fun groundBlend(map: PixelMap, rowCentreY: Float): Float {
            val y = rowCentreY.roundToInt().coerceIn(0, map.height - 1)
            val p = map[3.coerceIn(0, map.width - 1), y]
            val dr = surfaceOverlay.red - background.red
            val dg = surfaceOverlay.green - background.green
            val db = surfaceOverlay.blue - background.blue
            val denom = dr * dr + dg * dg + db * db
            if (denom <= 0.0001f) return 0f
            return ((p.red - background.red) * dr + (p.green - background.green) * dg + (p.blue - background.blue) * db) / denom
        }
        fun rowCentreInList(): Float {
            val row = compose.onNodeWithTag("row-Alpha", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            return (row.top + row.bottom) / 2f - listBounds.top
        }
        val restMap = capture()
        val restWidth = drawnWidth(restMap, rowCentreInList())
        assertTrue("the resting row is drawn: $restWidth", restWidth > 10)
        assertEquals("the resting row has no lifted ground", 0f, groundBlend(restMap, rowCentreInList()), 0.02f)

        val x = listBounds.width / 2f
        val y = listBounds.top + 32f
        compose.onNodeWithTag("list").performTouchInput { down(Offset(x, y)) }
        compose.mainClock.advanceTimeBy(650)
        repeat(20) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("Alpha is lifted", "Alpha", draggedItem)
        val liftedMap = capture()
        val liftedWidth = drawnWidth(liftedMap, rowCentreInList())
        val liftedGround = groundBlend(liftedMap, rowCentreInList())
        assertTrue("lifting scales the row wider: $restWidth -> $liftedWidth", liftedWidth >= restWidth + 3)
        assertTrue("lifting draws the raised ground: $liftedGround", liftedGround > 0.05f)

        compose.onNodeWithTag("list").performTouchInput { moveTo(Offset(x, y + 16f), delayMillis = 8) }
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        compose.onNodeWithTag("list").performTouchInput { up() }
        val widths = mutableListOf<Int>()
        val grounds = mutableListOf<Float>()
        val stillDragging = mutableListOf<Boolean>()
        var framesUntilRelease = -1
        for (frame in 0 until 120) {
            compose.mainClock.advanceTimeByFrame()
            val dragging = draggedItem != null
            if (!dragging && framesUntilRelease < 0) framesUntilRelease = frame
            val map = capture()
            val centre = rowCentreInList()
            widths += drawnWidth(map, centre)
            grounds += groundBlend(map, centre)
            stillDragging += dragging
            if (!dragging && frame > framesUntilRelease) break
        }
        assertTrue("the key was not released at the first settle frame: $framesUntilRelease", framesUntilRelease >= 4)
        val settling = widths.take(framesUntilRelease)
        val settlingGrounds = grounds.take(framesUntilRelease)
        assertTrue("the scale comes down over several frames: $settling", settling.filter { it > restWidth + 1 && it < liftedWidth - 1 }.distinct().size >= 1)
        assertTrue("the ground blends down with the settle: $settlingGrounds", settlingGrounds.any { it > liftedGround * 0.15f && it < liftedGround * 0.85f })
        assertTrue("the row does not snap to rest while still lifted: $settling", settling.drop(1).any { it > restWidth + 1 })
        assertEquals("the last frame before the key is released has settled", restWidth.toFloat(), settling.last().toFloat(), 1f)
        assertEquals("and its ground is gone", 0f, settlingGrounds.last(), 0.03f)
        assertEquals("the next frame stays at rest", restWidth.toFloat(), widths[framesUntilRelease].toFloat(), 1f)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun onlyTheLiftedRowGetsTheLiftedGroundAndEdges() {
        var items by mutableStateOf(listOf("Alpha", "Beta", "Gamma", "Delta"))
        var draggedItem: String? = null
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CompositionLocalProvider(LocalHapticFeedback provides haptics) {
                com.muthukumar.weave.theme.northstar.NorthstarTheme(reduceMotion = false) {
                    Box(Modifier.fillMaxSize()) {
                        WeaveReorderableList(
                            items = items,
                            key = { it },
                            onMove = { from, to ->
                                items = items.toMutableList().also { it.add(to, it.removeAt(from)) }
                            },
                            modifier = Modifier.fillMaxWidth().height(320.dp).testTag("list"),
                        ) { item, dragging ->
                            if (dragging) draggedItem = item else if (draggedItem == item) draggedItem = null
                            Box(Modifier.padding(vertical = Weave.space.space1)) {
                                WeaveListRow(item, Modifier.testTag("row-" + item))
                            }
                        }
                    }
                }
            }
        }
        repeat(20) { compose.mainClock.advanceTimeByFrame() }
        fun neighbour(): PixelMap = compose.onNodeWithTag("row-Beta", useUnmergedTree = true).captureToImage().toPixelMap()
        fun differing(a: PixelMap, b: PixelMap): Int {
            assertEquals(a.width, b.width)
            assertEquals(a.height, b.height)
            var count = 0
            // The lifted row's own shadow can cross the neighbour's top edge; its ground and edges below that are its own.
            for (y in a.height / 2 until a.height) for (x in 0 until a.width) {
                val p = a[x, y]
                val q = b[x, y]
                if (maxOf(abs(p.red - q.red), abs(p.green - q.green), abs(p.blue - q.blue), abs(p.alpha - q.alpha)) > 0.002f) count++
            }
            return count
        }
        val before = neighbour()
        val listBounds = compose.onNodeWithTag("list").fetchSemanticsNode().boundsInRoot
        val alpha = compose.onNodeWithTag("row-Alpha", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        compose.onNodeWithTag("list").performTouchInput { down(Offset(listBounds.center.x, alpha.center.y)) }
        compose.mainClock.advanceTimeBy(650)
        repeat(20) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("Alpha is lifted", "Alpha", draggedItem)
        val during = neighbour()
        compose.onNodeWithTag("list").performTouchInput { up() }
        repeat(120) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("the lifted row is released", null, draggedItem)
        val after = neighbour()
        assertEquals("the neighbour keeps its resting ground and edges while another row is lifted", 0, differing(before, during))
        assertEquals("the neighbour keeps its resting ground and edges after the lift settles", 0, differing(before, after))
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    /**
     * Lift and settle in light mode: inside the row's outline every pixel stays at least as light as the darker of
     * the resting page and the lifted ground. A platform shadow under translucent ground breaks this.
     */
    @Test
    fun liftAndSettleNeverLetTheShadowShowThroughTheLiftedGround() {
        var items by mutableStateOf(listOf("Alpha", "Beta", "Gamma", "Delta"))
        var dragged by mutableStateOf<String?>(null)
        var pageLeft = 0f
        var pageTop = 0f
        var pageWidth = 0f
        var pageHeight = 0f
        var cornerPx = 0f
        var insetPx = 0f
        var floorLuminance = 0f
        compose.mainClock.autoAdvance = false
        compose.setContent {
            com.muthukumar.weave.theme.northstar.NorthstarTheme(
                mode = com.muthukumar.weave.theme.northstar.NorthstarMode.GeistLight,
                reduceMotion = false,
            ) {
                val density = LocalDensity.current
                cornerPx = Weave.shapes.control.topStart.toPx(Size(64f, 64f), density)
                insetPx = with(density) { 2.dp.toPx() }
                floorLuminance = minOf(Weave.colors.background.luminance(), Weave.colors.surfaceOverlay.luminance())
                Box(Modifier.fillMaxSize().background(Weave.colors.background).testTag("page")) {
                    WeaveReorderableList(
                        items = items,
                        key = { it },
                        onMove = { from, to ->
                            items = items.toMutableList().also { it.add(to, it.removeAt(from)) }
                        },
                        modifier = Modifier.fillMaxWidth().height(320.dp).testTag("list"),
                    ) { item, isDragging ->
                        if (isDragging) dragged = item else if (dragged == item) dragged = null
                        Box(Modifier.fillMaxWidth().height(64.dp).testTag("row-" + item))
                    }
                }
            }
        }
        repeat(20) { compose.mainClock.advanceTimeByFrame() }
        val page = compose.onNodeWithTag("page")
        val pageBounds = page.fetchSemanticsNode().boundsInRoot
        pageLeft = pageBounds.left
        pageTop = pageBounds.top
        pageWidth = pageBounds.width
        pageHeight = pageBounds.height
        var framesChecked = 0
        fun checkFrame(stage: String) {
            if (dragged == null) return
            val map = page.captureToImage().toPixelMap()
            val row = compose.onNodeWithTag("row-Alpha", useUnmergedTree = true).getBoundsInRoot()
            val sx = map.width / pageWidth
            val sy = map.height / pageHeight
            val left = ((row.left.value - pageLeft) * sx).toInt()
            val right = ((row.right.value - pageLeft) * sx).toInt()
            val top = ((row.top.value - pageTop) * sy).toInt()
            val bottom = ((row.bottom.value - pageTop) * sy).toInt()
            val inset = kotlin.math.ceil(insetPx * sx).toInt().coerceAtLeast(1)
            val corner = kotlin.math.ceil(cornerPx * sx).toInt() + 1
            val tolerance = 0.015f
            for (y in (top + inset).coerceAtLeast(0) until (bottom - inset).coerceAtMost(map.height)) {
                for (x in (left + inset).coerceAtLeast(0) until (right - inset).coerceAtMost(map.width)) {
                    val inMiddleX = x in (left + corner)..(right - corner)
                    val inMiddleY = y in (top + corner)..(bottom - corner)
                    if (!inMiddleX && !inMiddleY) continue
                    val pixel = map[x, y]
                    if (pixel.luminance() < floorLuminance - tolerance) {
                        throw AssertionError(
                            stage + " frame " + framesChecked + ": pixel (" + x + "," + y + ") inside the row is darker (" +
                                pixel.luminance() + ") than the page/ground floor " + floorLuminance +
                                "; row=[" + left + "," + top + "]-[" + right + "," + bottom + "]",
                        )
                    }
                }
            }
            framesChecked++
        }
        val list = compose.onNodeWithTag("list")
        val listBounds = list.fetchSemanticsNode().boundsInRoot
        list.performTouchInput { down(Offset(listBounds.width / 2f, 32f)) }
        compose.mainClock.advanceTimeBy(650)
        repeat(40) {
            compose.mainClock.advanceTimeByFrame()
            if (dragged != null) checkFrame("lift")
        }
        assertEquals("the long press lifted Alpha", "Alpha", dragged)
        list.performTouchInput { up() }
        var settleGuard = 0
        while (dragged != null && settleGuard++ < 150) {
            compose.mainClock.advanceTimeByFrame()
            checkFrame("settle")
        }
        assertTrue("the settle finished", settleGuard < 150)
        assertTrue("checked lift and settle frames: " + framesChecked, framesChecked > 12)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun aScreenReaderMovesRowsThroughCustomActions() {
        var items by mutableStateOf(listOf("Alpha", "Beta", "Gamma"))
        compose.setWeaveContent(reduceMotion = true) {
            WeaveReorderableList(
                items = items,
                key = { it },
                onMove = { from, to ->
                    items = items.toMutableList().also { it.add(to, it.removeAt(from)) }
                },
                modifier = Modifier.fillMaxWidth().height(280.dp),
            ) { item, _ -> WeaveListRow(item, Modifier.testTag("row-" + item)) }
        }
        compose.waitForIdle()
        fun actionNodes() = compose.onAllNodes(
            SemanticsMatcher("row move actions") { it.config.getOrNull(SemanticsActions.CustomActions).orEmpty().isNotEmpty() },
            useUnmergedTree = true,
        ).fetchSemanticsNodes().sortedBy { it.boundsInRoot.top }
        val rows = actionNodes()
        assertEquals("one move-action node per row: " + rows.map { it.config.getOrNull(SemanticsActions.CustomActions)?.map { a -> a.label } }, 3, rows.size)
        assertEquals("the first row cannot move up", listOf("Move down"), rows[0].config[SemanticsActions.CustomActions].map { it.label })
        assertEquals("the middle row moves both ways", listOf("Move up", "Move down"), rows[1].config[SemanticsActions.CustomActions].map { it.label })
        assertEquals("the last row cannot move down", listOf("Move up"), rows[2].config[SemanticsActions.CustomActions].map { it.label })
        assertTrue(rows[1].config[SemanticsActions.CustomActions].first { it.label == "Move up" }.action())
        compose.waitForIdle()
        assertEquals(listOf("Beta", "Alpha", "Gamma"), items)
        val after = actionNodes()
        assertEquals(listOf("Move down"), after[0].config[SemanticsActions.CustomActions].map { it.label })
        assertEquals(listOf("Move up", "Move down"), after[1].config[SemanticsActions.CustomActions].map { it.label })
        assertEquals(listOf("Move up"), after[2].config[SemanticsActions.CustomActions].map { it.label })
        assertTrue(after[2].config[SemanticsActions.CustomActions].first().action())
        compose.waitForIdle()
        assertEquals(listOf("Beta", "Gamma", "Alpha"), items)
        compose.assertWeaveA11y()
    }

    private fun colorNear(a: Color, b: Color, tolerance: Float): Boolean =
        abs(a.red - b.red) <= tolerance && abs(a.green - b.green) <= tolerance &&
            abs(a.blue - b.blue) <= tolerance && abs(a.alpha - b.alpha) <= tolerance

    /** A first (or last) row, lifted at the list's edge (also RTL, dark and scrolled): its edge, corners and shadow are whole. */
    private fun assertEdgeRowIsDrawnWhole(
        first: Boolean,
        mode: NorthstarMode,
        rtl: Boolean = false,
        scrolled: Boolean = false,
    ) {
        compose.mainClock.autoAdvance = false
        val names = if (scrolled) {
            listOf("Alpha", "Beta", "Gamma", "Delta", "Epsilon", "Zeta", "Eta", "Theta")
        } else {
            listOf("Alpha", "Beta", "Gamma", "Delta")
        }
        val listRows = if (scrolled) 4 else names.size
        val rowHeight = 64.dp
        var items by mutableStateOf(names)
        var dragged by mutableStateOf<String?>(null)
        var pageColor = Color.Unspecified
        var groundColor = Color.Unspecified
        var borderColor = Color.Unspecified
        var cornerPx = 0f
        compose.setContent {
            CompositionLocalProvider(
                LocalHapticFeedback provides haptics,
                LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
            ) {
                NorthstarTheme(mode = mode, reduceMotion = false) {
                    val density = LocalDensity.current
                    pageColor = Weave.colors.background
                    groundColor = Weave.colors.surfaceOverlay
                    borderColor = Weave.colors.borderStrong
                    cornerPx = with(density) { Weave.shapes.control.topStart.toPx(Size(100f, 100f), density) }
                    Box(Modifier.fillMaxSize().background(pageColor).testTag("page")) {
                        WeaveReorderableList(
                            items = items,
                            key = { it },
                            onMove = { from, to ->
                                items = items.toMutableList().also { it.add(to, it.removeAt(from)) }
                            },
                            modifier = Modifier
                                .align(Alignment.Center)
                                .fillMaxWidth(0.86f)
                                .height(rowHeight * listRows)
                                .testTag("list"),
                        ) { item, isDragging ->
                            if (isDragging) dragged = item else if (dragged == item) dragged = null
                            Box(Modifier.fillMaxWidth().height(rowHeight).testTag("row-" + item))
                        }
                    }
                }
            }
        }
        repeat(20) { compose.mainClock.advanceTimeByFrame() }
        if (scrolled) {
            compose.onNodeWithTag("list").performScrollToIndex(2)
            repeat(8) { compose.mainClock.advanceTimeByFrame() }
        }
        val target = if (scrolled) "Gamma" else if (first) names.first() else names.last()
        val pageRect = compose.onNodeWithTag("page").fetchSemanticsNode().boundsInRoot
        val listRect = compose.onNodeWithTag("list").fetchSemanticsNode().boundsInRoot
        fun rowRect(name: String): Rect =
            compose.onNodeWithTag("row-" + name, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        fun presentRect(name: String): Rect? = runCatching { rowRect(name) }.getOrNull()
        val resting = names.mapNotNull { name -> presentRect(name)?.let { name to it } }.toMap()
        assertTrue("target row is present: $target", resting.containsKey(target))
        fun capture(): PixelMap = compose.onNodeWithTag("page").captureToImage().toPixelMap()
        val firstMap = capture()
        val sx = firstMap.width / pageRect.width
        val sy = firstMap.height / pageRect.height
        fun mapX(rootX: Float) = (rootX - pageRect.left) * sx
        fun mapY(rootY: Float) = (rootY - pageRect.top) * sy
        val targetRest = rowRect(target)
        val localDown = Offset(targetRest.center.x - listRect.left, targetRest.center.y - listRect.top)
        val list = compose.onNodeWithTag("list")
        list.performTouchInput { down(localDown) }
        compose.mainClock.advanceTimeBy(650)
        var guard = 0
        while (dragged != target && guard++ < 30) compose.mainClock.advanceTimeByFrame()
        assertEquals("the long press lifted $target", target, dragged)
        var opaqueFrames = 0
        var shadowFrames = 0
        var lastMap = firstMap
        val restW = targetRest.width * sx
        val restH = targetRest.height * sy
        val centerX = mapX(targetRest.center.x)
        val centerY = mapY(targetRest.center.y)
        val cx = centerX.roundToInt().coerceIn(0, firstMap.width - 1)
        val cy = centerY.roundToInt().coerceIn(0, firstMap.height - 1)
        fun lum(c: Color): Float = (c.red + c.green + c.blue) / 3f
        val brightBorder = lum(borderColor) > maxOf(lum(groundColor), lum(pageColor))
        val borderReference = if (brightBorder) maxOf(lum(groundColor), lum(pageColor)) else minOf(lum(groundColor), lum(pageColor))
        val maxBorderSignal = abs(lum(borderColor) - borderReference)
        fun borderSignal(p: Color): Float =
            (if (brightBorder) lum(p) - borderReference else borderReference - lum(p)).coerceAtLeast(0f)
        fun isBorderTone(p: Color): Boolean = borderSignal(p) >= 0.25f * maxBorderSignal
        fun PixelMap.hasBorderNear(x: Float, y: Float, radius: Int = 2): Boolean {
            val xi = x.roundToInt()
            val yi = y.roundToInt()
            for (yy in (yi - radius).coerceAtLeast(0)..(yi + radius).coerceAtMost(height - 1)) {
                for (xx in (xi - radius).coerceAtLeast(0)..(xi + radius).coerceAtMost(width - 1)) {
                    if (isBorderTone(this[xx, yy])) return true
                }
            }
            return false
        }
        // Finds a straight border line's centre from the strong edge signal, so the geometry follows
        // the spring's scale each frame without trusting the item's layout bounds.
        fun lineCentre(map: PixelMap, alongX: Boolean, scanStart: Int, scanEnd: Int, fixedStart: Int, fixedEnd: Int): Pair<Float, Float> {
            var total = 0f
            var hits = 0
            for (fixed in fixedStart..fixedEnd) {
                var peak = 0f
                var peakPos = -1
                for (pos in scanStart..scanEnd) {
                    val xx = if (alongX) pos else fixed
                    val yy = if (alongX) fixed else pos
                    if (xx !in 0 until map.width || yy !in 0 until map.height) continue
                    val s = borderSignal(map[xx, yy])
                    if (s > peak) {
                        peak = s
                        peakPos = pos
                    }
                }
                if (peakPos < 0 || peak < 0.25f * maxBorderSignal) continue
                val cut = maxOf(0.25f * maxBorderSignal, 0.5f * peak)
                var sum = 0f
                var weighted = 0f
                for (pos in (peakPos - 2)..(peakPos + 2)) {
                    val xx = if (alongX) pos else fixed
                    val yy = if (alongX) fixed else pos
                    if (xx !in 0 until map.width || yy !in 0 until map.height) continue
                    val s = borderSignal(map[xx, yy])
                    if (s >= cut) {
                        sum += s
                        weighted += (pos + 0.5f) * s
                    }
                }
                total += weighted / sum
                hits++
            }
            return (if (hits > 0) total / hits else Float.NaN) to hits.toFloat()
        }
        fun checkOpaque(stage: String) {
            if (dragged != target) return
            val map = lastMap
            if (!colorNear(map[cx, cy], groundColor, 0.004f)) return
            opaqueFrames++
            val restLeft = mapX(targetRest.left)
            val restRight = mapX(targetRest.right)
            val restTop = mapY(targetRest.top)
            val restBottom = mapY(targetRest.bottom)
            val (left, leftSum) = lineCentre(map, true, (restLeft - 10f).toInt(), (restLeft + 10f).toInt(), cy - 4, cy + 4)
            val (right, rightSum) = lineCentre(map, true, (restRight - 10f).toInt(), (restRight + 10f).toInt(), cy - 4, cy + 4)
            val (top, topSum) = lineCentre(map, false, (restTop - 10f).toInt(), (restTop + 10f).toInt(), cx - 4, cx + 4)
            val (bottom, bottomSum) = lineCentre(map, false, (restBottom - 10f).toInt(), (restBottom + 10f).toInt(), cx - 4, cx + 4)
            assertTrue(
                "$stage: the border at the middle of the ${if (first) "top" else "bottom"} edge is missing; hits=${listOf(leftSum, rightSum, topSum, bottomSum)}",
                leftSum >= 5f && rightSum >= 5f && topSum >= 5f && bottomSum >= 5f,
            )
            val scaleX = (right - left) / restW
            val scaleY = (bottom - top) / restH
            val scale = (scaleX + scaleY) / 2f
            assertTrue("$stage: scale is the lifted scale: $scaleX, $scaleY", scale > 1.005f && scale < 1.03f)
            assertTrue("$stage: the lifted row is square to the list: $scaleX vs $scaleY", abs(scaleX - scaleY) < 0.02f)
            val r = cornerPx * sx * scale
            val inset = r * (1f - 0.70710677f)
            val cornerY = if (first) top + inset else bottom - inset
            for ((index, x) in listOf(left + inset, right - inset).withIndex()) {
                assertTrue(
                    "$stage: rounded corner $index on the ${if (first) "top" else "bottom"} edge is missing at (${x.roundToInt()},${cornerY.roundToInt()}); drawn=[$left,$top]-[$right,$bottom] scale=$scale",
                    map.hasBorderNear(x, cornerY, 2),
                )
            }
            val outsideX = (left + 1f).roundToInt().coerceIn(0, map.width - 1)
            val outsideY = (if (first) top + 1f else bottom - 1f).roundToInt().coerceIn(0, map.height - 1)
            assertTrue(
                "$stage: the corner is square, not rounded (pixel ${map[outsideX, outsideY]})",
                !colorNear(map[outsideX, outsideY], groundColor, 0.01f),
            )
            val centerX = mapX(listRect.center.x).roundToInt().coerceIn(0, map.width - 1)
            fun darkerThanPage(p: Color): Boolean =
                maxOf(pageColor.red - p.red, pageColor.green - p.green, pageColor.blue - p.blue) > 0.0015f
            // The shadow grows over the second part of the lift; in dark mode a black shadow over the near-black
            // page is below one 8-bit step, so the shadow cut is measured in light mode.
            if (mode == NorthstarMode.GeistLight && scale >= 1.016f) {
                shadowFrames++
                if (first) {
                    val listTop = mapY(listRect.top)
                    val yStart = (listTop - 18f).roundToInt().coerceAtLeast(0)
                    val yEnd = (top - 2.5f).toInt().coerceIn(yStart, (listTop - 1f).roundToInt())
                    assertTrue(
                        "$stage: the lifted shadow is cut at the list's top edge (listTop=$listTop rowTop=$top y=$yStart..$yEnd)",
                        (yStart..yEnd).any { yy -> darkerThanPage(map[centerX, yy]) },
                    )
                } else {
                    val listBottom = mapY(listRect.bottom)
                    val yStart = (bottom + 2.5f).toInt().coerceAtLeast((listBottom + 1f).roundToInt()).coerceAtMost(map.height - 1)
                    val yEnd = (listBottom + 18f).roundToInt().coerceIn(yStart, map.height - 1)
                    assertTrue(
                        "$stage: the lifted shadow is cut at the list's bottom edge (listBottom=$listBottom rowBottom=$bottom y=$yStart..$yEnd)",
                        (yStart..yEnd).any { yy -> darkerThanPage(map[centerX, yy]) },
                    )
                }
            }
            for ((name, before) in resting) {
                if (name == target) continue
                val now = presentRect(name) ?: continue
                assertTrue(
                    "$stage: resting row $name moved: $before -> $now",
                    abs(now.left - before.left) < 0.01f && abs(now.top - before.top) < 0.01f &&
                        abs(now.right - before.right) < 0.01f && abs(now.bottom - before.bottom) < 0.01f,
                )
            }
        }
        repeat(30) { frame ->
            compose.mainClock.advanceTimeByFrame()
            lastMap = capture()
            checkOpaque("lift/hold frame $frame")
        }
        assertTrue("checked opaque frames: $opaqueFrames", opaqueFrames >= 8)
        if (mode == NorthstarMode.GeistLight) {
            assertTrue("checked lifted shadow frames: $shadowFrames", shadowFrames >= 3)
        }
        list.performTouchInput { up() }
        var settleGuard = 0
        while (dragged != null && settleGuard++ < 120) compose.mainClock.advanceTimeByFrame()
        assertTrue("the settle finished", settleGuard < 120)
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        for ((name, before) in resting) {
            val after = rowRect(name)
            assertTrue(
                "row $name did not return to its exact place: $before -> $after",
                abs(after.left - before.left) < 0.01f && abs(after.top - before.top) < 0.01f &&
                    abs(after.right - before.right) < 0.01f && abs(after.bottom - before.bottom) < 0.01f,
            )
        }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test fun firstRowLiftedIsDrawnWholeAboveTheListEdge() =
        assertEdgeRowIsDrawnWhole(first = true, mode = NorthstarMode.GeistLight)

    @Test fun lastRowLiftedIsDrawnWholeBelowTheListEdge() =
        assertEdgeRowIsDrawnWhole(first = false, mode = NorthstarMode.GeistLight)

    @Test fun firstRowLiftedInRtlIsDrawnWholeAboveTheListEdge() =
        assertEdgeRowIsDrawnWhole(first = true, mode = NorthstarMode.GeistLight, rtl = true)

    @Test fun firstRowLiftedInDarkModeIsDrawnWholeAboveTheListEdge() =
        assertEdgeRowIsDrawnWhole(first = true, mode = NorthstarMode.GeistDark)

    @Test fun firstVisibleRowOfAScrolledListIsDrawnWholeAboveTheListEdge() =
        assertEdgeRowIsDrawnWhole(first = true, mode = NorthstarMode.GeistLight, scrolled = true)

    @Test
    fun aRestingListDrawsNoRowPixelOutsideItsBounds() {
        compose.mainClock.autoAdvance = false
        var pageColor = Color.Unspecified
        var ink = Color.Unspecified
        val rowHeight = 64.dp
        compose.setContent {
            NorthstarTheme(mode = NorthstarMode.GeistLight, reduceMotion = false) {
                pageColor = Weave.colors.background
                ink = Weave.colors.danger
                Box(Modifier.fillMaxSize().background(pageColor).testTag("page")) {
                    WeaveReorderableList(
                        items = listOf("Alpha", "Beta", "Gamma", "Delta"),
                        key = { it },
                        onMove = { _, _ -> },
                        modifier = Modifier
                            .align(Alignment.Center)
                            .fillMaxWidth()
                            .height(rowHeight * 4)
                            .testTag("list"),
                    ) { item, _ ->
                        Box(Modifier.fillMaxWidth().height(rowHeight).background(ink).testTag("row-" + item))
                    }
                }
            }
        }
        repeat(12) { compose.mainClock.advanceTimeByFrame() }
        val pageRect = compose.onNodeWithTag("page").fetchSemanticsNode().boundsInRoot
        val listRect = compose.onNodeWithTag("list").fetchSemanticsNode().boundsInRoot
        val map = compose.onNodeWithTag("page").captureToImage().toPixelMap()
        val sx = map.width / pageRect.width
        val sy = map.height / pageRect.height
        val left = ((listRect.left - pageRect.left) * sx).roundToInt()
        val right = ((listRect.right - pageRect.left) * sx).roundToInt()
        val top = ((listRect.top - pageRect.top) * sy).roundToInt()
        val bottom = ((listRect.bottom - pageRect.top) * sy).roundToInt()
        var outside = 0
        for (y in 0 until map.height) for (x in 0 until map.width) {
            if (x in (left - 1)..(right + 1) && y in (top - 1)..(bottom + 1)) continue
            outside++
            val p = map[x, y]
            assertTrue(
                "a resting row leaked outside the list at ($x,$y): $p; list=[$left,$top]-[$right,$bottom]",
                colorNear(p, pageColor, 0.01f),
            )
        }
        assertTrue("checked pixels outside the list: $outside", outside > 1000)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun switchingBetweenItemAndLayerDrawingNeverDropsOrDoublesAFrame() {
        compose.mainClock.autoAdvance = false
        val names = listOf("Alpha", "Beta", "Gamma", "Delta")
        val rowHeight = 64.dp
        var items by mutableStateOf(names)
        var dragged by mutableStateOf<String?>(null)
        var pageColor = Color.Unspecified
        var groundColor = Color.Unspecified
        var marker = Color.Unspecified
        compose.setContent {
            NorthstarTheme(mode = NorthstarMode.GeistLight, reduceMotion = false) {
                pageColor = Weave.colors.background
                groundColor = Weave.colors.surfaceOverlay
                marker = Weave.colors.danger
                val colors = mapOf(
                    "Alpha" to Weave.colors.danger,
                    "Beta" to Weave.colors.success,
                    "Gamma" to Weave.colors.warning,
                    "Delta" to Weave.colors.info,
                )
                Box(Modifier.fillMaxSize().background(pageColor).testTag("page")) {
                    WeaveReorderableList(
                        items = items,
                        key = { it },
                        onMove = { from, to ->
                            items = items.toMutableList().also { it.add(to, it.removeAt(from)) }
                        },
                        modifier = Modifier
                            .align(Alignment.Center)
                            .fillMaxWidth()
                            .height(rowHeight * 4)
                            .testTag("list"),
                    ) { item, isDragging ->
                        if (isDragging) dragged = item else if (dragged == item) dragged = null
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(rowHeight)
                                .background(colors.getValue(item).copy(alpha = 0.5f))
                                .testTag("row-" + item),
                        )
                    }
                }
            }
        }
        repeat(20) { compose.mainClock.advanceTimeByFrame() }
        val pageRect = compose.onNodeWithTag("page").fetchSemanticsNode().boundsInRoot
        val listRect = compose.onNodeWithTag("list").fetchSemanticsNode().boundsInRoot
        fun rowRect(name: String): Rect =
            compose.onNodeWithTag("row-" + name, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        fun capture(): PixelMap = compose.onNodeWithTag("page").captureToImage().toPixelMap()
        val baseMap = capture()
        val sx = baseMap.width / pageRect.width
        val sy = baseMap.height / pageRect.height
        fun pixelAt(map: PixelMap, root: Offset): Color {
            val x = ((root.x - pageRect.left) * sx).roundToInt().coerceIn(0, map.width - 1)
            val y = ((root.y - pageRect.top) * sy).roundToInt().coerceIn(0, map.height - 1)
            return map[x, y]
        }
        fun markerIsPresent(p: Color, stage: String) {
            assertTrue("$stage: the row's marker vanished (pixel $p)", p.red - p.blue > 0.12f)
        }
        val onceOverPage = marker.copy(alpha = 0.5f).compositeOver(pageColor)
        val twiceOverPage = marker.copy(alpha = 0.5f).compositeOver(onceOverPage)
        val restPixel = pixelAt(baseMap, rowRect("Alpha").center)
        assertTrue("at rest the marker is drawn once: $restPixel", colorNear(restPixel, onceOverPage, 0.025f))
        assertTrue("at rest the marker is not doubled: $restPixel", !colorNear(restPixel, twiceOverPage, 0.025f))
        // Transition from the item drawing itself to the layer.
        val list = compose.onNodeWithTag("list")
        val alphaLocal = Offset(rowRect("Alpha").center.x - listRect.left, rowRect("Alpha").center.y - listRect.top)
        list.performTouchInput { down(alphaLocal) }
        compose.mainClock.advanceTimeBy(650)
        var guard = 0
        while (dragged != "Alpha" && guard++ < 30) {
            compose.mainClock.advanceTimeByFrame()
            markerIsPresent(pixelAt(capture(), rowRect("Alpha").center), "lifting frame $guard")
        }
        assertEquals("Alpha lifted", "Alpha", dragged)
        repeat(18) {
            compose.mainClock.advanceTimeByFrame()
            markerIsPresent(pixelAt(capture(), rowRect("Alpha").center), "lifted frame $it")
        }
        val onceOverGround = marker.copy(alpha = 0.5f).compositeOver(groundColor)
        val twiceOverGround = marker.copy(alpha = 0.5f).compositeOver(onceOverGround)
        val liftedPixel = pixelAt(capture(), rowRect("Alpha").center)
        assertTrue("while lifted through the layer the marker is drawn once: $liftedPixel", colorNear(liftedPixel, onceOverGround, 0.025f))
        assertTrue("while lifted the marker is not doubled: $liftedPixel", !colorNear(liftedPixel, twiceOverGround, 0.025f))
        // The row under the finger changes its index: no frame drops it or draws it twice.
        val rowHeightPx = rowRect("Beta").top - rowRect("Alpha").top
        list.performTouchInput { moveTo(Offset(listRect.width / 2f, alphaLocal.y + rowHeightPx * 1.25f), delayMillis = 8) }
        repeat(10) { frame ->
            compose.mainClock.advanceTimeByFrame()
            assertTrue("the drag crossed Beta by frame $frame: $items", items.indexOf("Alpha") == 1)
            val map = capture()
            val center = rowRect("Alpha").center
            val p = pixelAt(map, center)
            markerIsPresent(p, "index-change frame $frame")
            assertTrue("after crossing, Alpha is drawn once: $p", colorNear(p, onceOverGround, 0.025f))
            assertTrue("after crossing, Alpha is not doubled: $p", !colorNear(p, twiceOverGround, 0.025f))
        }
        // Release: the layer settles back to the item drawing itself without a missing or doubled frame.
        list.performTouchInput { up() }
        var settleGuard = 0
        while (dragged != null && settleGuard++ < 150) {
            compose.mainClock.advanceTimeByFrame()
            val p = pixelAt(capture(), rowRect("Alpha").center)
            markerIsPresent(p, "settle frame $settleGuard")
        }
        assertTrue("the settle finished", settleGuard < 150)
        compose.mainClock.advanceTimeByFrame()
        val finalOnce = marker.copy(alpha = 0.5f).compositeOver(pageColor)
        val finalTwice = marker.copy(alpha = 0.5f).compositeOver(finalOnce)
        val finalPixel = pixelAt(capture(), rowRect("Alpha").center)
        assertTrue("back on the item the marker is drawn once: $finalPixel", colorNear(finalPixel, finalOnce, 0.025f))
        assertTrue("back on the item the marker is not doubled: $finalPixel", !colorNear(finalPixel, finalTwice, 0.025f))
        assertEquals(listOf("Beta", "Alpha", "Gamma", "Delta"), items)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }
}
