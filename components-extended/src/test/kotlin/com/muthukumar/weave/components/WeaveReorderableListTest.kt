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
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.testing.WeaveRoborazziOptions
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
                    Box(Modifier.fillMaxSize().background(Weave.colors.background)) {
                        Box(Modifier.padding(Weave.space.space4).testTag("frame")) {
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
            compose.onNodeWithTag("frame").captureRoboImage(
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
