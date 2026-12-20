package com.muthukumar.weave.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.testing.WeaveRoborazziOptions
import com.muthukumar.weave.testing.assertWeaveA11y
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
}
