package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The expandable card and the quiet disclosure line. */
@RunWith(RobolectricTestRunner::class)
class WeaveAccordionTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun expandables() = compose.weaveSnapshot("WeaveAccordion", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveAccordion("Week 1", expanded = true, onExpandedChange = {}, subtitle = "3 of 6", progress = 0.5f) { WeaveText("Read chapter 1") }
            WeaveAccordion("Week 2", expanded = false, onExpandedChange = {}) { WeaveText("Hidden") }
            WeaveDisclosureRow("Ran 4 commands", expanded = true, onExpandedChange = {}) { WeaveText("git status", style = Weave.type.mono) }
        }
    }

    @Test
    fun accordionOpensItsBody() {
        var open by mutableStateOf(false)
        compose.setContent {
            NorthstarTheme(reduceMotion = true) { WeaveAccordion("Week 1", open, { open = it }) { WeaveText("Body") } }
        }
        compose.onNodeWithText("Body").assertDoesNotExist()
        compose.onNodeWithText("Week 1").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Body").assertExists()
    }

    @Test
    fun headerWashStartsOnPressAndEndsOnRelease() {
        compose.mainClock.autoAdvance = false
        compose.setCrossfadeContent()
        compose.mainClock.advanceTimeBy(100)
        compose.mainClock.advanceTimeByFrame()
        val root = compose.onNodeWithTag("card")
        val bounds = root.fetchSemanticsNode().boundsInRoot
        val density = compose.onNodeWithTag("card").fetchSemanticsNode().layoutInfo.density.density
        val px = bounds.width * 0.55f
        val py = 28f * density
        fun color(): Color {
            val p = root.captureToImage().toPixelMap()
            return p[px.toInt().coerceIn(0, p.width - 1), py.toInt().coerceIn(0, p.height - 1)]
        }
        val before = color()
        compose.onNodeWithText("Week 1", useUnmergedTree = true).performTouchInput { down(center) }
        compose.mainClock.advanceTimeBy(160)
        compose.mainClock.advanceTimeByFrame()
        val pressed = color()
        assertTrue("pressing washes the header inside its shape: " + before + " -> " + pressed, abs(before.red - pressed.red) + abs(before.green - pressed.green) + abs(before.blue - pressed.blue) > 0.02f)
        compose.onNodeWithText("Week 1", useUnmergedTree = true).performTouchInput { up() }
        compose.mainClock.advanceTimeBy(600)
        compose.mainClock.advanceTimeByFrame()
        val after = color()
        assertTrue("the wash ends after release: " + pressed + " -> " + after, abs(after.red - before.red) + abs(after.green - before.green) + abs(after.blue - before.blue) < 0.01f)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.setCrossfadeContent() {
        setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveAccordion("Week 1", expanded = false, onExpandedChange = {}, modifier = Modifier.testTag("card")) { WeaveText("Body") }
            }
        }
    }

    @Test
    fun reversingAnExpansionMidwayNeverJumps() {
        var open by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveAccordion("Week 1", open, { open = it }, Modifier.testTag("card")) { WeaveText("Body") }
            }
        }
        compose.mainClock.advanceTimeBy(100)
        compose.mainClock.advanceTimeByFrame()
        fun height() = compose.onNodeWithTag("card").fetchSemanticsNode().size.height
        val closed = height()
        open = true
        Snapshot.sendApplyNotifications()
        var peak = closed
        repeat(12) {
            compose.mainClock.advanceTimeByFrame()
            peak = maxOf(peak, height())
        }
        assertTrue("the body has started opening: " + closed + " -> " + peak, peak > closed + 2)
        val midway = height()
        open = false
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        val reversed = height()
        assertTrue("reversing midway starts from where it was, not from the open or closed end (" + midway + " -> " + reversed + ", closed " + closed + ", peak " + peak + ")", abs(midway - reversed) < (peak - closed) * 0.4f)
        var previous = reversed
        var openingTail = 0
        repeat(90) {
            compose.mainClock.advanceTimeByFrame()
            val h = height()
            assertTrue("no frame jumps: " + previous + " -> " + h, abs(h - previous) < 12)
            if (h > peak) peak = h
            if (h > previous) openingTail++
            previous = h
        }
        assertTrue("any carried opening velocity fades within a few frames: " + openingTail, openingTail <= 4)
        assertTrue("and returns to its closed height: " + previous + " vs " + closed, abs(previous - closed) <= 1)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun theDisclosureRowExpandsFromItsHeaderWithACollapseAction() {
        var open by mutableStateOf(false)
        compose.setWeaveContent(reduceMotion = true) {
            WeaveDisclosureRow("Ran 4 commands", expanded = open, onExpandedChange = { open = it }, modifier = Modifier.testTag("row")) {
                WeaveText("git status")
            }
        }
        val header = compose.onNodeWithText("Ran 4 commands")
        val config = header.fetchSemanticsNode().config
        assertEquals("Collapsed", config.getOrNull(SemanticsProperties.StateDescription))
        assertTrue("offers an expand action", config.getOrNull(SemanticsCustomExpand) != null)
        header.performClick()
        compose.waitForIdle()
        assertTrue(open)
        compose.onNodeWithText("git status").assertExists()
        assertEquals("Expanded", compose.onNodeWithText("Ran 4 commands").fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription))
        compose.assertWeaveA11y()
    }

    private val SemanticsCustomExpand = SemanticsActions.Expand
}
