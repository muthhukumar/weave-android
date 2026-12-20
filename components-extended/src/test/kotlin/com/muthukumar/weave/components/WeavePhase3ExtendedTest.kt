package com.muthukumar.weave.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.down
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.up
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.width
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveColors
import com.muthukumar.weave.theme.northstar.NorthstarMode
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Phase 3 extended surfaces: drawer tier and drag, and quiet tone colours for sync rows. */
@RunWith(RobolectricTestRunner::class)
class WeavePhase3ExtendedTest {
    @get:Rule val compose = createComposeRule()

    private fun near(a: Color, b: Color, tolerance: Float = 0.02f): Boolean =
        abs(a.red - b.red) < tolerance && abs(a.green - b.green) < tolerance && abs(a.blue - b.blue) < tolerance

    private fun leans(map: PixelMap, ink: Color, ground: Color, fromX: Int = 0, toX: Int = map.width): Float {
        val vr = ink.red - ground.red
        val vg = ink.green - ground.green
        val vb = ink.blue - ground.blue
        val len = vr * vr + vg * vg + vb * vb
        if (len < 1e-4f) return 1f
        var best = 0f
        for (y in 0 until map.height) for (x in fromX until toX) {
            val p = map[x, y]
            val along = ((p.red - ground.red) * vr + (p.green - ground.green) * vg + (p.blue - ground.blue) * vb) / len
            if (along > best) best = along
        }
        return best
    }

    @Test
    fun drawerUsesSheetGroundAndTheRaisedTier() {
        var seen: WeaveColors? = null
        compose.setContent {
            NorthstarTheme(mode = NorthstarMode.GeistDark, reduceMotion = true) {
                Box(Modifier.fillMaxSize().background(Weave.colors.background).testTag("page")) {
                    WeaveDrawer(
                        open = true,
                        onOpenChange = {},
                        drawerContent = {
                            seen = Weave.colors
                            WeaveText("Menu")
                        },
                    ) { WeaveText("Screen") }
                }
            }
        }
        compose.waitForIdle()
        val raised = seen!!
        val base = NorthstarTheme.definition.defaultDark.colors
        assertTrue("background is sheetGround", near(raised.background, base.sheetGround))
        assertTrue("surface is surfaceRaised", near(raised.surface, base.surfaceRaised))
        assertTrue("surfaceRaised is surfaceOverlay", near(raised.surfaceRaised, base.surfaceOverlay))
        val map = compose.onNodeWithTag("page").captureToImage().toPixelMap()
        assertTrue("the drawer panel paints sheetGround", near(map[2, map.height / 2], base.sheetGround, 0.04f))
    }

    @Test
    fun draggingTheDrawerMovesPanelAndScrimTogether() {
        compose.mainClock.autoAdvance = false
        var open by mutableStateOf(true)
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                Box(Modifier.fillMaxSize().background(Weave.colors.background).testTag("page")) {
                    WeaveDrawer(
                        open = open,
                        onOpenChange = { open = it },
                        drawerContent = { WeaveText("Menu") },
                    ) { Box(Modifier.fillMaxSize().background(Weave.colors.background)) }
                }
            }
        }
        compose.mainClock.advanceTimeBy(500)
        fun rightPixel(): Color {
            val map = compose.onNodeWithTag("page").captureToImage().toPixelMap()
            return map[map.width - 4, map.height / 2]
        }
        val rest = rightPixel()
        val panel = compose.onNodeWithTag(DRAWER_PANEL_TAG)
        panel.performTouchInput {
            down(center)
            advanceEventTime(500)
            moveBy(Offset(-width * 0.15f, 0f))
        }
        compose.mainClock.advanceTimeByFrame()
        val dragged = rightPixel()
        assertTrue("the scrim lightens while the drawer slides away: $rest -> $dragged", dragged.luminance() > rest.luminance() + 0.02f)
        panel.performTouchInput { up() }
        repeat(70) { compose.mainClock.advanceTimeByFrame() }
        assertTrue("a slow partial drag settles open again", open)
        assertTrue("the scrim returns with the panel", near(rightPixel(), rest, 0.04f))
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    /** A flick closed drawer: the drawn page only ever gets lighter on every frame until the panel leaves composition. */
    @Test
    fun aFlickedClosedDrawerOnlyLightensThePageUntilThePanelLeaves() {
        compose.mainClock.autoAdvance = false
        var open by mutableStateOf(true)
        compose.setContent {
            NorthstarTheme(mode = NorthstarMode.GeistLight, reduceMotion = false) {
                Box(Modifier.fillMaxSize().background(Weave.colors.background).testTag("page")) {
                    WeaveDrawer(
                        open = open,
                        onOpenChange = { open = it },
                        drawerContent = { WeaveText("Menu") },
                    ) { Box(Modifier.fillMaxSize().background(Weave.colors.background)) }
                }
            }
        }
        repeat(40) { compose.mainClock.advanceTimeByFrame() }
        val page = compose.onNodeWithTag("page")
        val panel = compose.onNodeWithTag(DRAWER_PANEL_TAG)
        val width = panel.fetchSemanticsNode().boundsInRoot.width
        val step = width * 0.08f
        panel.performTouchInput {
            down(center)
            moveBy(Offset(-step, 0f), 30)
            moveBy(Offset(-step, 0f), 30)
        }
        panel.performTouchInput { up() }
        val panelPresent = { compose.onAllNodesWithTag(DRAWER_PANEL_TAG).fetchSemanticsNodes().isNotEmpty() }
        val luminances = mutableListOf<Float>()
        fun sample() {
            if (!panelPresent()) return
            val map = page.captureToImage().toPixelMap()
            luminances += map[map.width - 4, map.height / 2].luminance()
        }
        sample()
        var guard = 0
        while (panelPresent() && guard++ < 200) {
            compose.mainClock.advanceTimeByFrame()
            sample()
        }
        assertTrue("the drawer panel left composition within 200 frames", guard < 200)
        assertTrue("sampled frames: " + luminances, luminances.size >= 2)
        luminances.zipWithNext().forEachIndexed { index, (before, after) ->
            assertTrue(
                "frame " + (index + 1) + " got darker (" + before + " -> " + after + "): " + luminances,
                after >= before - 0.004f,
            )
        }
        assertTrue("the page got lighter as the drawer closed: " + luminances, luminances.last() > luminances.first() + 0.02f)
        assertTrue("the drawer closed", !open)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun syncIndicatorPillUsesSubtleGroundToneIconAndTextInk() {
        var ground = Color.Unspecified
        var iconInk = Color.Unspecified
        var textInk = Color.Unspecified
        compose.setContent {
            NorthstarTheme(mode = NorthstarMode.GeistLight, reduceMotion = true) {
                val tone = WeaveTone.Info.colors()
                ground = tone.ground
                iconInk = tone.content
                textInk = Weave.colors.text
                Box(Modifier.background(Weave.colors.background)) {
                    WeaveSyncIndicator(WeaveSyncState.Syncing, Modifier.testTag("sync"))
                }
            }
        }
        compose.waitForIdle()
        val map = compose.onNodeWithTag("sync").captureToImage().toPixelMap()
        var groundPixels = 0
        for (y in 0 until map.height) for (x in 0 until map.width) if (near(map[x, y], ground, 0.03f)) groundPixels++
        assertTrue("the pill takes the subtle tone ground ($groundPixels pixels)", groundPixels > 30)
        assertTrue("the icon takes the tone ink", leans(map, iconInk, ground, 0, map.width / 3) > 0.3f)
        assertTrue("the words take the text ink", leans(map, textInk, ground, map.width / 3, map.width) > 0.35f)
    }

    @Test
    fun connectionRowHasNoGroundAndTheDotAndStateWordCarryTone() {
        var page = Color.Unspecified
        var textInk = Color.Unspecified
        var statusInk = Color.Unspecified
        var dotInk = Color.Unspecified
        compose.setContent {
            NorthstarTheme(mode = NorthstarMode.GeistLight, reduceMotion = true) {
                page = Weave.colors.background
                textInk = Weave.colors.text
                statusInk = WeaveTone.Warning.colors().content
                dotInk = Weave.colors.warning
                Box(Modifier.fillMaxSize().background(page).testTag("page")) {
                    WeaveConnectionRow(
                        name = "Storage",
                        state = WeaveConnectionState.NeedsAttention,
                        onAction = {},
                        modifier = Modifier.testTag("row"),
                        detail = "Storage is full",
                    )
                }
            }
        }
        compose.waitForIdle()
        val row = compose.onNodeWithTag("row").fetchSemanticsNode().boundsInRoot
        val pageNode = compose.onNodeWithTag("page")
        val origin = pageNode.fetchSemanticsNode().boundsInRoot
        val map = pageNode.captureToImage().toPixelMap()
        val left = (row.left - origin.left).toInt().coerceIn(0, map.width)
        val top = (row.top - origin.top).toInt().coerceIn(0, map.height)
        val right = (row.right - origin.left).toInt().coerceIn(0, map.width)
        val bottom = (row.bottom - origin.top).toInt().coerceIn(0, map.height)
        // No coloured ground: most of the row is the page behind it.
        var pagePixels = 0
        var total = 0
        for (y in top until bottom) for (x in left until right) {
            total++
            if (near(map[x, y], page, 0.03f)) pagePixels++
        }
        assertTrue("the row stays quiet on the page ($pagePixels of $total pixels)", pagePixels > total * 0.7f)
        fun leansIn(ink: Color, minY: Int, maxY: Int): Float {
            var best = 0f
            for (y in minY.coerceAtLeast(top) until maxY.coerceAtMost(bottom)) for (x in left until right) {
                val p = map[x, y]
                val vr = ink.red - page.red; val vg = ink.green - page.green; val vb = ink.blue - page.blue
                val len = vr * vr + vg * vg + vb * vb
                if (len < 1e-4f) return 1f
                val along = ((p.red - page.red) * vr + (p.green - page.green) * vg + (p.blue - page.blue) * vb) / len
                if (along > best) best = along
            }
            return best
        }
        val middle = (top + bottom) / 2
        assertTrue("the title takes text ink", leansIn(textInk, top, middle) > 0.4f)
        assertTrue("the state word takes the tone's readable ink", leansIn(statusInk, top, bottom) > 0.35f)
        assertTrue("the status dot keeps the strong warning tone", leansIn(dotInk, top, bottom) > 0.35f)
    }

    @Test
    fun syncIndicatorInlineKeepsTheToneInItsWordsAndIsQuietAtRest() {
        val expected = mutableMapOf<String, Pair<Color, Color>>()
        compose.setContent {
            NorthstarTheme(mode = NorthstarMode.GeistLight, reduceMotion = true) {
                val page = Weave.colors.background
                Column(Modifier.background(page)) {
                    for (state in WeaveSyncState.entries) {
                        val tag = "inline-${state.name}"
                        val expectedInk = when (state) {
                            WeaveSyncState.Synced, WeaveSyncState.Offline -> Weave.colors.textSecondary
                            WeaveSyncState.Failed -> WeaveTone.Danger.colors().content
                            WeaveSyncState.Syncing, WeaveSyncState.Pending -> WeaveTone.Info.colors().content
                        }
                        expected[state.name] = expectedInk to page
                        Box(Modifier.background(page).testTag(tag)) {
                            WeaveSyncIndicator(state, style = WeaveSyncStyle.Inline)
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        for (state in WeaveSyncState.entries) {
            val (ink, page) = expected.getValue(state.name)
            val map = compose.onNodeWithTag("inline-${state.name}").captureToImage().toPixelMap()
            assertTrue("${state.name}: words use $ink", leans(map, ink, page) > 0.35f)
        }
    }

    @Test
    fun underReduceMotionTheDrawerOnlyFadesIntoPlace() {
        compose.mainClock.autoAdvance = false
        var page = Color.Unspecified
        var panel = Color.Unspecified
        compose.setContent {
            NorthstarTheme(mode = NorthstarMode.GeistDark, reduceMotion = true) {
                page = Weave.colors.background
                panel = Weave.colors.sheetGround
                Box(Modifier.fillMaxSize().background(page).testTag("page")) {
                    WeaveDrawer(
                        open = true,
                        onOpenChange = {},
                        drawerContent = { WeaveText("Menu") },
                    ) { Box(Modifier.fillMaxSize().background(page)) }
                }
            }
        }
        val alphas = mutableListOf<Float>()
        repeat(10) {
            compose.mainClock.advanceTimeByFrame()
            val map = compose.onNodeWithTag("page").captureToImage().toPixelMap()
            alphas += map[8, map.height / 2].let { c ->
                val a = page.red; val b = panel.red
                if (abs(a - b) < 0.01f) 0f else ((c.red - a) / (b - a)).coerceIn(0f, 1f)
            }
        }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertTrue("the drawer fades through intermediate opacities: $alphas", alphas.any { it > 0.05f && it < 0.95f })
        assertTrue("and ends opaque", alphas.last() > 0.9f)
    }

    private fun panelEdge(tag: String, ground: Color, fromRight: Boolean): Int {
        val map = compose.onNodeWithTag(tag).captureToImage().toPixelMap()
        val y = map.height / 2
        if (fromRight) {
            for (x in map.width - 1 downTo 0) if (near(map[x, y], ground, 0.04f)) return x
        } else {
            for (x in 0 until map.width) if (near(map[x, y], ground, 0.04f)) return x
        }
        return -1
    }

    @Test
    fun aQuickFlickClosesFromWhereItWouldEndAndKeepsTheFingerVelocity() {
        compose.mainClock.autoAdvance = false
        var open by mutableStateOf(true)
        var ground = Color.Unspecified
        val requested = mutableListOf<Boolean>()
        compose.setContent {
            NorthstarTheme(mode = NorthstarMode.GeistDark, reduceMotion = false) {
                ground = Weave.colors.sheetGround
                Box(Modifier.fillMaxSize().background(Weave.colors.background).testTag("page")) {
                    WeaveDrawer(
                        open = open,
                        onOpenChange = { requested += it; open = it },
                        drawerContent = { WeaveText("Menu") },
                    ) { Box(Modifier.fillMaxSize().background(Weave.colors.background)) }
                }
            }
        }
        repeat(40) { compose.mainClock.advanceTimeByFrame() }
        val panel = compose.onNodeWithTag(DRAWER_PANEL_TAG)
        val width = panel.fetchSemanticsNode().boundsInRoot.width
        assertTrue("drawer has a width", width > 100f)
        // About 830 px/s to the left: under the old four-widths threshold, but projected far enough to close.
        val step = width * 0.08f
        panel.performTouchInput {
            down(center)
            moveBy(Offset(-step, 0f), 30)
            moveBy(Offset(-step, 0f), 30)
            up()
        }
        repeat(60) { compose.mainClock.advanceTimeByFrame() }
        assertTrue("the flick asks to close: $requested", requested.lastOrNull() == false)
        assertTrue("and the library closes", !open)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun draggingOnTheScrimMovesTheDrawer() {
        compose.mainClock.autoAdvance = false
        var open by mutableStateOf(true)
        var ground = Color.Unspecified
        compose.setContent {
            NorthstarTheme(mode = NorthstarMode.GeistDark, reduceMotion = false) {
                ground = Weave.colors.sheetGround
                Box(Modifier.fillMaxSize().background(Weave.colors.background).testTag("page")) {
                    WeaveDrawer(
                        open = open,
                        onOpenChange = { open = it },
                        drawerContent = { WeaveText("Menu") },
                    ) { Box(Modifier.fillMaxSize().background(Weave.colors.background)) }
                }
            }
        }
        repeat(40) { compose.mainClock.advanceTimeByFrame() }
        val startEdge = panelEdge("page", ground, fromRight = true)
        assertTrue("the panel is open at the start: $startEdge", startEdge > 200)
        val page = compose.onNodeWithTag("page")
        val pageWidth = page.fetchSemanticsNode().boundsInRoot.width
        // Start on the scrim, clear of the open panel on the start side.
        page.performTouchInput {
            down(Offset(pageWidth * 0.94f, pageWidth))
            moveBy(Offset(-60f, 0f), 300)
        }
        compose.mainClock.advanceTimeByFrame()
        val draggedEdge = panelEdge("page", ground, fromRight = true)
        assertTrue("dragging the scrim moved the panel with it: $startEdge -> $draggedEdge", draggedEdge < startEdge - 15)
        page.performTouchInput { up() }
        repeat(60) { compose.mainClock.advanceTimeByFrame() }
        assertTrue("a slow partial drag settles open again", open)
        assertTrue("and returns to its place", abs(panelEdge("page", ground, fromRight = true) - startEdge) <= 2)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun inRtlTheDrawerComesFromTheRightAndMirrorsTheDrag() {
        compose.mainClock.autoAdvance = false
        var open by mutableStateOf(true)
        var ground = Color.Unspecified
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                NorthstarTheme(mode = NorthstarMode.GeistDark, reduceMotion = false) {
                    ground = Weave.colors.sheetGround
                    Box(Modifier.fillMaxSize().background(Weave.colors.background).testTag("page")) {
                        WeaveDrawer(
                            open = open,
                            onOpenChange = { open = it },
                            drawerContent = { WeaveText("Menu") },
                        ) { Box(Modifier.fillMaxSize().background(Weave.colors.background)) }
                    }
                }
            }
        }
        repeat(40) { compose.mainClock.advanceTimeByFrame() }
        val page = compose.onNodeWithTag("page")
        val panel = compose.onNodeWithTag(DRAWER_PANEL_TAG)
        val pageBounds = page.getBoundsInRoot()
        val bounds = panel.getBoundsInRoot()
        assertEquals("the drawer docks at the right edge", pageBounds.right.value, bounds.right.value, 1.5f)
        val startEdge = panelEdge("page", ground, fromRight = false)
        assertTrue("the panel starts at the right: $startEdge", startEdge > 20)
        val width = bounds.width.value
        val step = width * 0.08f
        panel.performTouchInput {
            down(center)
            moveBy(Offset(step, 0f), 30)
            moveBy(Offset(step, 0f), 30)
        }
        compose.mainClock.advanceTimeByFrame()
        val draggedEdge = panelEdge("page", ground, fromRight = false)
        assertTrue("dragging toward the end moves the panel right in RTL: $startEdge -> $draggedEdge", draggedEdge > startEdge + 15)
        panel.performTouchInput { up() }
        repeat(60) { compose.mainClock.advanceTimeByFrame() }
        assertTrue("a quick flick to the end closes in RTL too", !open)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    /** An owner that refuses the drag's request leaves the drawer open; it springs back and forgets the release. */
    @Test
    fun aRefusedDragSpringsBackToTheOwnersState() {
        compose.mainClock.autoAdvance = false
        var open by mutableStateOf(true)
        var accept by mutableStateOf(false)
        var ground = Color.Unspecified
        val requested = mutableListOf<Boolean>()
        compose.setContent {
            NorthstarTheme(mode = NorthstarMode.GeistDark, reduceMotion = false) {
                ground = Weave.colors.sheetGround
                Box(Modifier.fillMaxSize().background(Weave.colors.background).testTag("page")) {
                    WeaveDrawer(
                        open = open,
                        onOpenChange = { requested += it; if (accept) open = it },
                        drawerContent = { WeaveText("Menu") },
                    ) { Box(Modifier.fillMaxSize().background(Weave.colors.background)) }
                }
            }
        }
        repeat(40) { compose.mainClock.advanceTimeByFrame() }
        val page = compose.onNodeWithTag("page")
        val pageHeight = page.fetchSemanticsNode().boundsInRoot.height
        val width = compose.onNodeWithTag(DRAWER_PANEL_TAG).fetchSemanticsNode().boundsInRoot.width
        val openedLeft = panelEdge("page", ground, fromRight = false)
        assertTrue("the drawer is open at the start edge: $openedLeft", openedLeft in 0..1)
        page.performTouchInput {
            down(Offset(width * 0.4f, pageHeight / 2f))
            moveBy(Offset(-width * 0.15f, 0f), 30)
            moveBy(Offset(-width * 0.15f, 0f), 30)
            up()
        }
        repeat(4) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("it asks once to close", listOf(false), requested)
        repeat(120) { compose.mainClock.advanceTimeByFrame() }
        val restoredLeft = panelEdge("page", ground, fromRight = false)
        val restoredRight = panelEdge("page", ground, fromRight = true)
        assertTrue("the refused drawer springs back open: left $restoredLeft", restoredLeft in 0..1)
        assertTrue("and reaches its full width: right $restoredRight vs $width", restoredRight >= width - 2f)
        assertTrue("the owner kept it open", open)
        // A later accepted change closes normally, without the refused release's velocity.
        accept = true
        compose.runOnIdle { open = false; Snapshot.sendApplyNotifications() }
        repeat(120) { compose.mainClock.advanceTimeByFrame() }
        assertTrue("the closed drawer leaves no panel", compose.onAllNodesWithTag(DRAWER_PANEL_TAG).fetchSemanticsNodes().isEmpty())
        compose.runOnIdle { open = true; Snapshot.sendApplyNotifications() }
        repeat(120) { compose.mainClock.advanceTimeByFrame() }
        val laterLeft = panelEdge("page", ground, fromRight = false)
        assertTrue("a later opening still lands at the window edge: $laterLeft", laterLeft in 0..1)
        compose.mainClock.autoAdvance = true
    }

    /** Flicking back open before the drawer finishes closing never crosses full progress or leaves a gap at the edge. */
    @Test
    fun aFastFlickBackOpenNeverLeavesAGapAtTheWindowEdge() {
        compose.mainClock.autoAdvance = false
        var open by mutableStateOf(true)
        var ground = Color.Unspecified
        compose.setContent {
            NorthstarTheme(mode = NorthstarMode.GeistDark, reduceMotion = false) {
                ground = Weave.colors.sheetGround
                Box(Modifier.fillMaxSize().background(Weave.colors.background).testTag("page")) {
                    WeaveDrawer(
                        open = open,
                        onOpenChange = { open = it },
                        drawerContent = { WeaveText("Menu") },
                    ) { Box(Modifier.fillMaxSize().background(Weave.colors.background)) }
                }
            }
        }
        repeat(40) { compose.mainClock.advanceTimeByFrame() }
        val page = compose.onNodeWithTag("page")
        val pageHeight = page.fetchSemanticsNode().boundsInRoot.height
        val width = compose.onNodeWithTag(DRAWER_PANEL_TAG).fetchSemanticsNode().boundsInRoot.width
        // Flick the open drawer closed.
        page.performTouchInput {
            down(Offset(width * 0.5f, pageHeight / 2f))
            moveBy(Offset(-width * 0.15f, 0f), 30)
            moveBy(Offset(-width * 0.15f, 0f), 30)
            up()
        }
        var rightEdge = width.toInt()
        var frames = 0
        while (frames++ < 80) {
            compose.mainClock.advanceTimeByFrame()
            rightEdge = panelEdge("page", ground, fromRight = true)
            if (rightEdge < 0 || rightEdge <= (width * 0.45f).toInt()) break
        }
        assertTrue("the drawer is on its way closed: right edge $rightEdge of $width", rightEdge in 1..(width * 0.45f).toInt())
        // Flick it back open quickly while it is still leaving.
        page.performTouchInput {
            down(Offset(maxOf(8f, rightEdge * 0.4f), pageHeight / 2f))
            moveBy(Offset(width * 0.35f, 0f), 12)
            up()
        }
        val leftEdges = mutableListOf<Int>()
        repeat(120) {
            compose.mainClock.advanceTimeByFrame()
            val left = panelEdge("page", ground, fromRight = false)
            if (left >= 0) leftEdges += left
        }
        assertTrue("the flick reopened the drawer", open)
        assertTrue("no frame leaves a gap at the window's start edge: $leftEdges", leftEdges.isNotEmpty() && leftEdges.all { it <= 1 })
        val finalLeft = panelEdge("page", ground, fromRight = false)
        assertTrue("and it settles docked: $finalLeft", finalLeft in 0..1)
        compose.mainClock.autoAdvance = true
    }

    /** The drawer owner answers [lateFrames] frames after the release: the page only lightens and the panel never reopens. */
    private fun drawerLateOwnerOnlyLightens(lateFrames: Int, label: String) {
        compose.mainClock.autoAdvance = false
        var open by mutableStateOf(true)
        var requests = 0
        compose.setContent {
            NorthstarTheme(mode = NorthstarMode.GeistLight, reduceMotion = false) {
                Box(Modifier.fillMaxSize().background(Weave.colors.background).testTag("page")) {
                    WeaveDrawer(
                        open = open,
                        onOpenChange = { requests++ },
                        drawerContent = { WeaveText("Menu") },
                    ) { Box(Modifier.fillMaxSize().background(Weave.colors.background)) }
                }
            }
        }
        repeat(40) { compose.mainClock.advanceTimeByFrame() }
        val page = compose.onNodeWithTag("page")
        val panel = compose.onNodeWithTag(DRAWER_PANEL_TAG)
        val width = panel.fetchSemanticsNode().boundsInRoot.width
        val step = width * 0.08f
        panel.performTouchInput {
            down(center)
            moveBy(Offset(-step, 0f), 30)
            moveBy(Offset(-step, 0f), 30)
            up()
        }
        val panelPresent = { compose.onAllNodesWithTag(DRAWER_PANEL_TAG).fetchSemanticsNodes().isNotEmpty() }
        val luminances = mutableListOf<Float>()
        fun sample() {
            if (!panelPresent()) return
            val map = page.captureToImage().toPixelMap()
            luminances += map[map.width - 4, map.height / 2].luminance()
        }
        sample()
        var framesAfterRequest = -1
        var answered = false
        var guard = 0
        while (panelPresent() && guard++ < 200) {
            compose.mainClock.advanceTimeByFrame()
            if (requests > 0) {
                framesAfterRequest = if (framesAfterRequest < 0) 0 else framesAfterRequest + 1
                if (!answered && framesAfterRequest == lateFrames) {
                    open = false
                    Snapshot.sendApplyNotifications()
                    answered = true
                }
            }
            sample()
        }
        assertTrue("$label: drawer panel left within 200 frames", guard < 200)
        assertEquals("$label: the drag asked once", 1, requests)
        assertTrue("$label: owner answered after $lateFrames frames", answered)
        assertTrue("$label: sampled frames: $luminances", luminances.size >= 2)
        luminances.zipWithNext().forEachIndexed { index, (before, after) ->
            assertTrue(
                "$label: frame " + (index + 1) + " got darker (" + before + " -> " + after + "): " + luminances,
                after >= before - 0.004f,
            )
        }
        assertTrue("$label: the page got lighter as the drawer closed: $luminances", luminances.last() > luminances.first() + 0.02f)
        assertTrue("$label: the drawer closed", !open)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test fun anOwnerAnsweringOneFrameLateAfterADrawerFlickOnlyLightensThePage() =
        drawerLateOwnerOnlyLightens(1, "drawer flick, answer after 1 frame")

    @Test fun anOwnerAnsweringThreeFramesLateAfterADrawerFlickOnlyLightensThePage() =
        drawerLateOwnerOnlyLightens(3, "drawer flick, answer after 3 frames")

    @Test fun anOwnerAnsweringFiveFramesLateAfterADrawerFlickOnlyLightensThePage() =
        drawerLateOwnerOnlyLightens(5, "drawer flick, answer after 5 frames")

    @Test
    fun aRefusedDrawerFlickStaysStillForTheInstantThenSpringsBack() {
        compose.mainClock.autoAdvance = false
        var open by mutableStateOf(true)
        var ground = Color.Unspecified
        val requested = mutableListOf<Boolean>()
        compose.setContent {
            NorthstarTheme(mode = NorthstarMode.GeistDark, reduceMotion = false) {
                ground = Weave.colors.sheetGround
                Box(Modifier.fillMaxSize().background(Weave.colors.background).testTag("page")) {
                    WeaveDrawer(
                        open = open,
                        onOpenChange = { requested += it },
                        drawerContent = { WeaveText("Menu") },
                    ) { Box(Modifier.fillMaxSize().background(Weave.colors.background)) }
                }
            }
        }
        repeat(40) { compose.mainClock.advanceTimeByFrame() }
        val page = compose.onNodeWithTag("page")
        val pageHeight = page.fetchSemanticsNode().boundsInRoot.height
        val width = compose.onNodeWithTag(DRAWER_PANEL_TAG).fetchSemanticsNode().boundsInRoot.width
        page.performTouchInput {
            down(Offset(width * 0.4f, pageHeight / 2f))
            moveBy(Offset(-width * 0.15f, 0f), 30)
            moveBy(Offset(-width * 0.15f, 0f), 30)
            up()
        }
        assertEquals("the flick asks once to close", listOf(false), requested)
        val edges = mutableListOf<Int>()
        fun sample() {
            val edge = panelEdge("page", ground, fromRight = true)
            if (edge >= 0) edges += edge
        }
        sample()
        var frames = 0
        while (frames++ < 5) {
            compose.mainClock.advanceTimeByFrame()
            sample()
        }
        assertEquals("the panel stayed still while waiting: $edges", 1, edges.distinct().size)
        repeat(120) { compose.mainClock.advanceTimeByFrame() }
        val restored = panelEdge("page", ground, fromRight = true)
        assertTrue("the refused drawer springs back open: right edge $restored of $width", restored >= width - 2f)
        assertTrue("the owner kept it open", open)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }
}
